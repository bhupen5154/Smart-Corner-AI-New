package com.example.data.analyzer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * ParallelBackgroundRemover
 *
 * Runs Google ML Kit Selfie Segmentation with high-precision raw size mask
 * and edge smoothing for clean 16 KB page-size compliant background removal.
 */
class ParallelBackgroundRemover(private val context: Context) {

    // Google ML Kit Selfie Segmenter Client (fully 16 KB page size compatible)
    private val mlKitSegmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        Segmentation.getClient(options)
    }

    /**
     * Executes ML Kit Segmentation and applies the high-precision alpha mask.
     */
    suspend fun removeBackgroundParallel(inputBitmap: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val origWidth = inputBitmap.width
        val origHeight = inputBitmap.height

        val segmentationMask = runMLKitSegmentation(inputBitmap) ?: run {
            val fallback = Bitmap.createBitmap(origWidth, origHeight, Bitmap.Config.ARGB_8888)
            fallback.eraseColor(Color.WHITE)
            fallback
        }

        applyMaskToBitmap(inputBitmap, segmentationMask)
    }

    /**
     * Google ML Kit Selfie Segmentation with smooth alpha blending
     */
    private suspend fun runMLKitSegmentation(bitmap: Bitmap): Bitmap? = try {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val mask = mlKitSegmenter.process(inputImage).await()

        val maskWidth = mask.width
        val maskHeight = mask.height
        val buffer = mask.buffer
        buffer.rewind()

        val maskPixels = IntArray(maskWidth * maskHeight)
        for (i in 0 until maskWidth * maskHeight) {
            val confidence = buffer.float
            val alphaByte = (confidence * 255f).toInt().coerceIn(0, 255)
            maskPixels[i] = Color.argb(alphaByte, 255, 255, 255)
        }

        val maskBitmap = Bitmap.createBitmap(maskWidth, maskHeight, Bitmap.Config.ARGB_8888)
        maskBitmap.setPixels(maskPixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)

        if (maskWidth != bitmap.width || maskHeight != bitmap.height) {
            val scaled = Bitmap.createScaledBitmap(maskBitmap, bitmap.width, bitmap.height, true)
            if (scaled != maskBitmap) maskBitmap.recycle()
            scaled
        } else {
            maskBitmap
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }

    /**
     * Applies the alpha mask to the original input bitmap using Canvas SRC_IN.
     */
    private fun applyMaskToBitmap(original: Bitmap, mask: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(original.width, original.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        canvas.drawBitmap(mask, 0f, 0f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(original, 0f, 0f, paint)
        paint.xfermode = null

        if (!mask.isRecycled) {
            mask.recycle()
        }

        return result
    }

    fun close() {
        try {
            mlKitSegmenter.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
