package com.example.data.analyzer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * ParallelBackgroundRemover
 *
 * Runs Google Play Services ML Kit Subject Segmentation with automatic Play Services
 * module installation, memory-safe inference scaling, and smooth alpha mask refinement.
 */
class ParallelBackgroundRemover(private val context: Context) {

    data class RemovalResult(
        val bitmap: Bitmap,
        val backgroundRemoved: Boolean,
        val errorMessage: String? = null
    )

    companion object {
        private const val INFERENCE_MAX_DIM = 1280
    }

    // Play Services Subject Segmenter Client (unbundled model, keeps APK small)
    private val mlKitSegmenter by lazy {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .build()
        SubjectSegmentation.getClient(options)
    }

    /**
     * Proactively triggers Google Play Services to download the Subject Segmentation module
     * in the background when the screen opens so it is ready when the user picks a photo.
     */
    fun prewarmModule() {
        try {
            val moduleInstallClient = ModuleInstall.getClient(context.applicationContext)
            moduleInstallClient.areModulesAvailable(mlKitSegmenter)
                .addOnSuccessListener { response ->
                    if (!response.areModulesAvailable()) {
                        val request = ModuleInstallRequest.newBuilder()
                            .addApi(mlKitSegmenter)
                            .build()
                        moduleInstallClient.installModules(request)
                    }
                }
        } catch (_: Throwable) {
            // Ignore prewarm errors; actual run handles installation and reporting
        }
    }

    /**
     * Ensures the Play Services subject segmentation module is downloaded before inference.
     */
    private suspend fun ensureModuleAvailable(timeoutMs: Long = 25_000L): Boolean {
        return try {
            val moduleInstallClient = ModuleInstall.getClient(context.applicationContext)
            val availability = moduleInstallClient.areModulesAvailable(mlKitSegmenter).await()
            if (availability.areModulesAvailable()) {
                return true
            }

            withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    var listener: InstallStatusListener? = null
                    listener = InstallStatusListener { update ->
                        when (update.installState) {
                            ModuleInstallStatusUpdate.InstallState.STATE_COMPLETED -> {
                                listener?.let { moduleInstallClient.unregisterListener(it) }
                                if (cont.isActive) cont.resume(true)
                            }
                            ModuleInstallStatusUpdate.InstallState.STATE_FAILED,
                            ModuleInstallStatusUpdate.InstallState.STATE_CANCELED -> {
                                listener?.let { moduleInstallClient.unregisterListener(it) }
                                if (cont.isActive) cont.resume(false)
                            }
                        }
                    }

                    val request = ModuleInstallRequest.newBuilder()
                        .addApi(mlKitSegmenter)
                        .setListener(listener)
                        .build()

                    moduleInstallClient.installModules(request)
                        .addOnSuccessListener { response ->
                            if (response.areModulesAlreadyInstalled()) {
                                listener?.let { moduleInstallClient.unregisterListener(it) }
                                if (cont.isActive) cont.resume(true)
                            }
                        }
                        .addOnFailureListener {
                            listener?.let { moduleInstallClient.unregisterListener(it) }
                            if (cont.isActive) cont.resume(false)
                        }

                    cont.invokeOnCancellation {
                        listener?.let {
                            try {
                                moduleInstallClient.unregisterListener(it)
                            } catch (_: Throwable) {}
                        }
                    }
                }
            } ?: run {
                // Timeout reached: check one final time if module finished installing
                try {
                    moduleInstallClient.areModulesAvailable(mlKitSegmenter).await().areModulesAvailable()
                } catch (_: Throwable) {
                    false
                }
            }
        } catch (_: Throwable) {
            // Fall through and let direct ML Kit call attempt execution
            true
        }
    }

    /**
     * Executes ML Kit Subject Segmentation and returns both the bitmap and success status.
     */
    suspend fun removeBackgroundWithResult(inputBitmap: Bitmap): RemovalResult = withContext(Dispatchers.Default) {
        if (inputBitmap.isRecycled || inputBitmap.width <= 0 || inputBitmap.height <= 0) {
            return@withContext RemovalResult(
                bitmap = inputBitmap,
                backgroundRemoved = false,
                errorMessage = "Invalid image. Please select another photo."
            )
        }

        val moduleReady = ensureModuleAvailable(timeoutMs = 25_000L)

        var lastError: Throwable? = null
        var maskBitmap = try {
            runMLKitSegmentation(inputBitmap)
        } catch (t: Throwable) {
            lastError = t
            null
        }

        // If first call failed because Play Services just triggered model download, wait & retry once
        if (maskBitmap == null) {
            val msg = lastError?.message.orEmpty()
            if (!moduleReady || msg.contains("Waiting", ignoreCase = true) || msg.contains("download", ignoreCase = true) || msg.contains("unavailable", ignoreCase = true)) {
                ensureModuleAvailable(timeoutMs = 20_000L)
                maskBitmap = try {
                    runMLKitSegmentation(inputBitmap)
                } catch (t: Throwable) {
                    lastError = t
                    null
                }
            }
        }

        if (maskBitmap == null) {
            val friendlyMessage = if (!moduleReady || lastError?.message?.contains("download", ignoreCase = true) == true || lastError?.message?.contains("Waiting", ignoreCase = true) == true) {
                "AI background model is downloading via Google Play Services. Please connect to the internet and try again in a few seconds."
            } else {
                "Could not remove background. Please ensure Google Play Services is updated and try again."
            }
            return@withContext RemovalResult(
                bitmap = inputBitmap,
                backgroundRemoved = false,
                errorMessage = friendlyMessage
            )
        }

        return@withContext try {
            val cutout = applyMaskToBitmap(inputBitmap, maskBitmap)
            RemovalResult(bitmap = cutout, backgroundRemoved = true)
        } catch (t: Throwable) {
            if (!maskBitmap.isRecycled) maskBitmap.recycle()
            RemovalResult(
                bitmap = inputBitmap,
                backgroundRemoved = false,
                errorMessage = "Not enough memory to process this photo. Try cropping or selecting a smaller image."
            )
        }
    }

    /**
     * Removes background and composites onto a solid background color (used by Passport Photo).
     */
    suspend fun removeBackgroundWithColor(inputBitmap: Bitmap, bgColor: Int): RemovalResult = withContext(Dispatchers.Default) {
        val cutoutResult = removeBackgroundWithResult(inputBitmap)
        if (!cutoutResult.backgroundRemoved) {
            return@withContext cutoutResult
        }

        if (bgColor == Color.TRANSPARENT) {
            return@withContext cutoutResult
        }

        return@withContext try {
            val cutout = cutoutResult.bitmap
            val composed = Bitmap.createBitmap(cutout.width, cutout.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(composed)
            canvas.drawColor(bgColor)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(cutout, 0f, 0f, paint)
            if (cutout != inputBitmap && !cutout.isRecycled) {
                cutout.recycle()
            }
            RemovalResult(bitmap = composed, backgroundRemoved = true)
        } catch (_: Throwable) {
            cutoutResult
        }
    }

    /**
     * Backwards-compatible wrapper returning cutout bitmap.
     */
    suspend fun removeBackgroundParallel(inputBitmap: Bitmap): Bitmap {
        return removeBackgroundWithResult(inputBitmap).bitmap
    }

    /**
     * Google Play Services Subject Segmentation on a memory-safe scaled copy
     * to prevent Binder IPC / OOM failures on high-megapixel camera photos.
     */
    private suspend fun runMLKitSegmentation(bitmap: Bitmap): Bitmap? {
        val origWidth = bitmap.width
        val origHeight = bitmap.height
        val maxSide = max(origWidth, origHeight)

        var scaledCopy: Bitmap? = null
        val workBitmap = if (maxSide > INFERENCE_MAX_DIM) {
            val scale = INFERENCE_MAX_DIM.toFloat() / maxSide.toFloat()
            val w = (origWidth * scale).roundToInt().coerceAtLeast(1)
            val h = (origHeight * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, w, h, true).also { scaledCopy = it }
        } else {
            bitmap
        }

        return try {
            val inputImage = InputImage.fromBitmap(workBitmap, 0)
            val result = mlKitSegmenter.process(inputImage).await()
            val buffer = result.foregroundConfidenceMask ?: return null

            val maskWidth = workBitmap.width
            val maskHeight = workBitmap.height
            val totalPixels = maskWidth * maskHeight
            buffer.rewind()
            val limit = minOf(totalPixels, buffer.remaining())
            if (limit <= 0) return null

            val maskPixels = IntArray(totalPixels)
            var fgCount = 0
            for (i in 0 until limit) {
                val confidence = buffer.get()
                val alphaByte = when {
                    confidence <= 0.12f -> 0
                    confidence >= 0.85f -> 255
                    else -> (((confidence - 0.12f) / 0.73f) * 255f).toInt().coerceIn(0, 255)
                }
                if (alphaByte > 128) fgCount++
                maskPixels[i] = Color.argb(alphaByte, 255, 255, 255)
            }

            // If ML Kit detected virtually no subject at all (blank mask), treat as failure
            if (fgCount == 0) return null

            val maskBitmap = Bitmap.createBitmap(maskWidth, maskHeight, Bitmap.Config.ARGB_8888)
            maskBitmap.setPixels(maskPixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)
            maskBitmap
        } finally {
            scaledCopy?.let {
                if (it != bitmap && !it.isRecycled) {
                    it.recycle()
                }
            }
        }
    }

    /**
     * Applies the alpha mask (smoothly upscaled if needed) to the full-resolution bitmap.
     */
    private fun applyMaskToBitmap(original: Bitmap, mask: Bitmap): Bitmap {
        val origWidth = original.width
        val origHeight = original.height
        val result = Bitmap.createBitmap(origWidth, origHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val dstRect = Rect(0, 0, origWidth, origHeight)
        canvas.drawBitmap(mask, null, dstRect, paint)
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
        } catch (_: Throwable) {
        }
    }
}
