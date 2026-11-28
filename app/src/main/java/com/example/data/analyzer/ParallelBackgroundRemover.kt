package com.example.data.analyzer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * ParallelBackgroundRemover
 *
 * Runs Google Play Services ML Kit Subject Segmentation with foreground confidence mask
 * for clean, lightweight background removal without bundling large native models in the APK.
 */
class ParallelBackgroundRemover(private val context: Context) {

    // Play Services Subject Segmenter Client (unbundled model, keeps APK small)
    private val mlKitSegmenter by lazy {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .build()
        SubjectSegmentation.getClient(options)
    }

    /**
     * Executes ML Kit Subject Segmentation and applies the high-precision alpha mask.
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
     * Google Play Services Subject Segmentation with smooth alpha blending
     */
    private suspend fun runMLKitSegmentation(bitmap: Bitmap): Bitmap? = try {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val result = mlKitSegmenter.process(inputImage).await()
        val buffer = result.foregroundConfidenceMask ?: return null

        val maskWidth = bitmap.width
        val maskHeight = bitmap.height
        val totalPixels = maskWidth * maskHeight
        buffer.rewind()
        val limit = minOf(totalPixels, buffer.remaining())

        val maskPixels = IntArray(totalPixels)
        for (i in 0 until limit) {
            val confidence = buffer.get()
            val alphaByte = (confidence * 255f).toInt().coerceIn(0, 255)
            maskPixels[i] = Color.argb(alphaByte, 255, 255, 255)
        }

        val maskBitmap = Bitmap.createBitmap(maskWidth, maskHeight, Bitmap.Config.ARGB_8888)
        maskBitmap.setPixels(maskPixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)
        maskBitmap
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
