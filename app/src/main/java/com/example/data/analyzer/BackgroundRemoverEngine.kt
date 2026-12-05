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

    fun prewarm() {
        parallelRemover.prewarmModule()
    }

    /**
     * Processes an input bitmap using Google Play Services ML Kit Subject Segmentation
     * and returns a structured result indicating whether background removal succeeded.
     */
    suspend fun removeBackgroundWithResult(inputBitmap: Bitmap): ParallelBackgroundRemover.RemovalResult {
        return parallelRemover.removeBackgroundWithResult(inputBitmap)
    }

    /**
     * Processes an input bitmap and returns the resulting bitmap.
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
        if (cutoutBitmap.isRecycled) return@withContext cutoutBitmap
        try {
            val resultBitmap = Bitmap.createBitmap(
                cutoutBitmap.width,
                cutoutBitmap.height,
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(resultBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            // Draw Background
            if (backgroundImage != null && !backgroundImage.isRecycled) {
                val srcRect = Rect(0, 0, backgroundImage.width, backgroundImage.height)
                val dstRect = Rect(0, 0, cutoutBitmap.width, cutoutBitmap.height)
                canvas.drawBitmap(backgroundImage, srcRect, dstRect, paint)
            } else if (backgroundColorInt != null) {
                canvas.drawColor(backgroundColorInt)
            }

            // Draw Cutout Foreground
            canvas.drawBitmap(cutoutBitmap, 0f, 0f, paint)

            resultBitmap
        } catch (_: Throwable) {
            cutoutBitmap
        }
    }

    fun close() {
        parallelRemover.close()
    }
}
