package com.example.data.routing

import android.content.Context
import android.util.Log
import com.example.data.analyzer.ImageAnalyzer
import com.example.data.analyzer.ImageCategory
import com.example.data.api.EnhancedImageResult
import com.example.data.api.ImageEnhancerService
import com.example.data.api.ReplicateImageEnhancer
import com.example.data.api.ReplicateModelRunner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class RoutedImageEnhancer(
    private val context: Context,
    private val codeFormerEnhancer: ReplicateImageEnhancer = ReplicateImageEnhancer()
) : ImageEnhancerService {

    override val providerName: String = "AI Auto-Routed Pipeline"

    private val imageAnalyzer = ImageAnalyzer(context)
    private val modelRunner = ReplicateModelRunner()

    override suspend fun enhanceImage(
        imageFile: File,
        apiKey: String,
        fidelity: Float,
        progressCallback: ((Float, String) -> Unit)?
    ): Result<EnhancedImageResult> = enhanceImageWithCategory(
        imageFile = imageFile,
        apiKey = apiKey,
        fidelity = fidelity,
        preDetectedCategory = null,
        progressCallback = progressCallback
    )

    suspend fun enhanceImageWithCategory(
        imageFile: File,
        apiKey: String,
        fidelity: Float = 0.1f,
        preDetectedCategory: ImageCategory? = null,
        progressCallback: ((Float, String) -> Unit)? = null
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        try {
            // Step 1: Detect category if not pre-detected
            val category = preDetectedCategory ?: imageAnalyzer.analyzeImage(imageFile)
            Log.d("RoutedImageEnhancer", "Routing image ${imageFile.name} as category: ${category.name}")

            when (category) {
                ImageCategory.FACE -> {
                    // FACE ROUTE: Stage 1/2 CodeFormer -> Stage 2/2 Google Upscaler
                    progressCallback?.invoke(0.05f, "Stage 1/2: Face Restoration (CodeFormer)...")

                    val codeFormerResult = codeFormerEnhancer.enhanceImage(
                        imageFile = imageFile,
                        apiKey = apiKey,
                        fidelity = fidelity
                    ) { prog, msg ->
                        // Map CodeFormer progress to Stage 1 (0.05f to 0.50f)
                        val stageProgress = 0.05f + (prog * 0.45f)
                        progressCallback?.invoke(stageProgress, "Stage 1/2: $msg")
                    }

                    if (codeFormerResult.isFailure) {
                        return@withContext codeFormerResult
                    }

                    val codeFormerOutput = codeFormerResult.getOrThrow()
                    val stage1Bytes = codeFormerOutput.bytes

                    progressCallback?.invoke(0.50f, "Stage 2/2: HD Upscaling (Google Upscaler x4)...")

                    // Stage 2: Google Upscaler
                    val upscalerResult = modelRunner.runGoogleUpscaler(
                        imageBytes = stage1Bytes,
                        apiKey = apiKey,
                        stagePrefix = "Stage 2/2:",
                        progressCallback = progressCallback,
                        baseProgress = 0.50f,
                        maxProgressRange = 0.50f
                    )

                    if (upscalerResult.isSuccess) {
                        val finalRes = upscalerResult.getOrThrow()
                        Result.success(finalRes.copy(provider = "CodeFormer → Google Upscaler"))
                    } else {
                        Log.w("RoutedImageEnhancer", "Google Upscaler stage failed, failing route for Segmind fallback", upscalerResult.exceptionOrNull())
                        upscalerResult
                    }
                }

                ImageCategory.DOCUMENT -> {
                    // DOCUMENT ROUTE: Stage 1/1 Google Upscaler
                    progressCallback?.invoke(0.05f, "Stage 1/1: Document Enhancement (Google Upscaler x4)...")

                    val imageBytes = imageFile.readBytes()
                    val documentResult = modelRunner.runGoogleUpscaler(
                        imageBytes = imageBytes,
                        apiKey = apiKey,
                        stagePrefix = "Stage 1/1:",
                        progressCallback = progressCallback,
                        baseProgress = 0.05f,
                        maxProgressRange = 0.95f
                    )

                    if (documentResult.isSuccess) {
                        val res = documentResult.getOrThrow()
                        Result.success(res.copy(provider = "Google Upscaler Document AI"))
                    } else {
                        documentResult
                    }
                }

                ImageCategory.NORMAL_PHOTO -> {
                    // NORMAL PHOTO ROUTE: Stage 1/1 Google Upscaler
                    progressCallback?.invoke(0.05f, "Stage 1/1: HD Super-Resolution (Google Upscaler x4)...")

                    val imageBytes = imageFile.readBytes()
                    val upscalerResult = modelRunner.runGoogleUpscaler(
                        imageBytes = imageBytes,
                        apiKey = apiKey,
                        stagePrefix = "Stage 1/1:",
                        progressCallback = progressCallback,
                        baseProgress = 0.05f,
                        maxProgressRange = 0.95f
                    )

                    if (upscalerResult.isSuccess) {
                        val res = upscalerResult.getOrThrow()
                        Result.success(res.copy(provider = "Google Upscaler AI"))
                    } else {
                        upscalerResult
                    }
                }
            }

        } catch (e: Exception) {
            Log.e("RoutedImageEnhancer", "Error in auto-routing pipeline", e)
            Result.failure(e)
        }
    }
}
