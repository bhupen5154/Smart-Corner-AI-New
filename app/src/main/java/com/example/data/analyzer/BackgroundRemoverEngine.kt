package com.example.data.analyzer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackgroundRemoverEngine(private val context: Context) {

    private val parallelRemover by lazy {
        ParallelBackgroundRemover(context)
    }

    /**
     * Processes an input bitmap using parallel dual-model inference
     * (Google ML Kit Selfie Segmentation + MediaPipe Selfie Segmenter Square TFLite).
     */
    suspend fun removeBackground(inputBitmap: Bitmap): Bitmap {
        return parallelRemover.removeBackgroundParallel(inputBitmap)
    }

    /**
     * Composes a transparent cutout bitmap over a solid color or background bitmap.
     */
    suspend fun composeWithBackground(
        cutoutBitmap: Bitmap,
        backgroundColorInt: Int?,
        backgroundImage: Bitmap? = null
    ): Bitmap = withContext(Dispatchers.Default) {
        val resultBitmap = Bitmap.createBitmap(
            cutoutBitmap.width,
            cutoutBitmap.height,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(resultBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Draw Background
        if (backgroundImage != null) {
            val srcRect = Rect(0, 0, backgroundImage.width, backgroundImage.height)
            val dstRect = Rect(0, 0, cutoutBitmap.width, cutoutBitmap.height)
            canvas.drawBitmap(backgroundImage, srcRect, dstRect, paint)
        } else if (backgroundColorInt != null) {
            canvas.drawColor(backgroundColorInt)
        }

        // Draw Cutout Foreground
        canvas.drawBitmap(cutoutBitmap, 0f, 0f, paint)

        resultBitmap
    }
}
