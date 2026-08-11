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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.max

/**
 * ParallelBackgroundRemover
 *
 * Runs Google ML Kit Selfie Segmentation and MediaPipe Selfie Segmenter Square (TFLite)
 * simultaneously in parallel and combines their alpha segmentation masks using
 * logical OR (maximum alpha blend) for clean background removal.
 */
class ParallelBackgroundRemover(private val context: Context) {

    // Google ML Kit Selfie Segmenter Client
    private val mlKitSegmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        Segmentation.getClient(options)
    }

    // MediaPipe Selfie Segmenter Square TFLite Interpreter
    private var tfliteInterpreter: Interpreter? = null
    private val tfliteInputSize = 256

    init {
        initTfLiteInterpreter()
    }

    private fun initTfLiteInterpreter() {
        try {
            val fileDescriptor = context.assets.openFd("selfie_segmenter_square.tflite")
            val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
            val fileChannel = inputStream.channel
            val startOffset = fileDescriptor.startOffset
            val declaredLength = fileDescriptor.declaredLength
            val modelBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)

            val options = Interpreter.Options().apply {
                setNumThreads(4)
            }
            tfliteInterpreter = Interpreter(modelBuffer, options)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Executes ML Kit and MediaPipe TFLite concurrently, then merges their masks.
     */
    suspend fun removeBackgroundParallel(inputBitmap: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val origWidth = inputBitmap.width
        val origHeight = inputBitmap.height

        // Execute both models concurrently in parallel coroutines
        val (mlKitMask, tfLiteMask) = coroutineScope {
            val mlKitJob = async { runMLKitSegmentation(inputBitmap) }
            val tfLiteJob = async { runTfLiteSegmentation(inputBitmap) }
            Pair(mlKitJob.await(), tfLiteJob.await())
        }

        // Combine alpha masks using maximum alpha thresholding
        val combinedMask = mergeMasks(mlKitMask, tfLiteMask, origWidth, origHeight)

        // Cut out subject using combined mask
        applyMaskToBitmap(inputBitmap, combinedMask)
    }

    /**
     * Model 1: Google ML Kit Selfie Segmentation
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
     * Model 2: MediaPipe Selfie Segmenter Square TFLite (256x256)
     */
    private fun runTfLiteSegmentation(bitmap: Bitmap): Bitmap? = try {
        val interpreter = tfliteInterpreter ?: run {
            initTfLiteInterpreter()
            tfliteInterpreter ?: return null
        }

        val scaledInput = Bitmap.createScaledBitmap(bitmap, tfliteInputSize, tfliteInputSize, true)

        // Prepare ByteBuffer [1, 256, 256, 3] normalized [0.0f, 1.0f]
        val inputBuffer = ByteBuffer.allocateDirect(1 * tfliteInputSize * tfliteInputSize * 3 * 4).apply {
            order(ByteOrder.nativeOrder())
        }

        val intPixels = IntArray(tfliteInputSize * tfliteInputSize)
        scaledInput.getPixels(intPixels, 0, tfliteInputSize, 0, 0, tfliteInputSize, tfliteInputSize)

        for (pixel in intPixels) {
            val r = (pixel shr 16 and 0xFF) / 255.0f
            val g = (pixel shr 8 and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f

            inputBuffer.putFloat(r)
            inputBuffer.putFloat(g)
            inputBuffer.putFloat(b)
        }

        // Determine output tensor shape [1, 256, 256, 1] or [1, 256, 256, 2]
        val outputTensor = interpreter.getOutputTensor(0)
        val numChannels = if (outputTensor.shape().size >= 4) outputTensor.shape()[3] else 1

        val outputBuffer = ByteBuffer.allocateDirect(1 * tfliteInputSize * tfliteInputSize * numChannels * 4).apply {
            order(ByteOrder.nativeOrder())
        }

        synchronized(interpreter) {
            inputBuffer.rewind()
            outputBuffer.rewind()
            interpreter.run(inputBuffer, outputBuffer)
        }

        outputBuffer.rewind()
        val maskPixels = IntArray(tfliteInputSize * tfliteInputSize)

        for (i in 0 until tfliteInputSize * tfliteInputSize) {
            val confidence = if (numChannels > 1) {
                val bgConf = outputBuffer.float
                val fgConf = outputBuffer.float
                fgConf
            } else {
                outputBuffer.float
            }

            val alphaByte = (confidence * 255f).toInt().coerceIn(0, 255)
            maskPixels[i] = Color.argb(alphaByte, 255, 255, 255)
        }

        val rawMask = Bitmap.createBitmap(tfliteInputSize, tfliteInputSize, Bitmap.Config.ARGB_8888)
        rawMask.setPixels(maskPixels, 0, tfliteInputSize, 0, 0, tfliteInputSize, tfliteInputSize)

        if (scaledInput != bitmap && !scaledInput.isRecycled) {
            scaledInput.recycle()
        }

        val scaledMask = Bitmap.createScaledBitmap(rawMask, bitmap.width, bitmap.height, true)
        if (scaledMask != rawMask) rawMask.recycle()
        scaledMask
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }

    /**
     * Merges two mask bitmaps by taking the maximum alpha value at each pixel.
     */
    private fun mergeMasks(mask1: Bitmap?, mask2: Bitmap?, width: Int, height: Int): Bitmap {
        if (mask1 == null && mask2 == null) {
            val fallback = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            fallback.eraseColor(Color.WHITE)
            return fallback
        }
        if (mask1 == null) return mask2!!
        if (mask2 == null) return mask1

        val totalPixels = width * height
        val pixels1 = IntArray(totalPixels)
        val pixels2 = IntArray(totalPixels)
        val mergedPixels = IntArray(totalPixels)

        mask1.getPixels(pixels1, 0, width, 0, 0, width, height)
        mask2.getPixels(pixels2, 0, width, 0, 0, width, height)

        for (i in 0 until totalPixels) {
            val alpha1 = Color.alpha(pixels1[i])
            val alpha2 = Color.alpha(pixels2[i])
            val maxAlpha = max(alpha1, alpha2)
            mergedPixels[i] = Color.argb(maxAlpha, 255, 255, 255)
        }

        mask1.recycle()
        mask2.recycle()

        val mergedBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        mergedBitmap.setPixels(mergedPixels, 0, width, 0, 0, width, height)
        return mergedBitmap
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
            tfliteInterpreter?.close()
            tfliteInterpreter = null
            mlKitSegmenter.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
