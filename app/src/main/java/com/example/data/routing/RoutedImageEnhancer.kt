package com.example.data.routing

import android.content.Context
import android.util.Log
import com.example.data.analyzer.ImageAnalyzer
import com.example.data.analyzer.ImageCategory
import com.example.data.api.EnhancedImageResult
import com.example.data.api.GeminiImageEnhancer
import com.example.data.api.ImageEnhancerService
import com.example.data.api.OfflineSuperResolutionEngine
import com.example.data.api.ReplicateImageEnhancer
import com.example.data.api.ReplicateModelRunner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class RoutedImageEnhancer(
    private val context: Context,
    private val codeFormerEnhancer: ReplicateImageEnhancer = ReplicateImageEnhancer(),
    private val geminiUpscaler: GeminiImageEnhancer = GeminiImageEnhancer(),
    private val offlineUpscaler: OfflineSuperResolutionEngine = OfflineSuperResolutionEngine()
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
            val category = preDetectedCategory ?: imageAnalyzer.analyzeImage(imageFile)
            Log.d("RoutedImageEnhancer", "Routing image ${imageFile.name} as category: ${category.name}")

            when (category) {
                ImageCategory.FACE -> {
                    // FACE ROUTE: Stage 1/2 CodeFormer (Replicate) -> Stage 2/2 HD Upscaling (Gemini / Offline)
                    progressCallback?.invoke(0.05f, "Stage 1/2: Replicate Face Restoration (CodeFormer)...")

                    val codeFormerResult = codeFormerEnhancer.enhanceImage(
                        imageFile = imageFile,
                        apiKey = apiKey,
                        fidelity = fidelity
                    ) { prog, msg ->
                        val stageProgress = 0.05f + (prog * 0.45f)
                        progressCallback?.invoke(stageProgress, "Stage 1/2: $msg")
                    }

                    val baseBytes: ByteArray
                    val isCodeFormerSuccess = codeFormerResult.isSuccess

                    if (isCodeFormerSuccess) {
                        baseBytes = codeFormerResult.getOrThrow().bytes
                    } else {
                        Log.w("RoutedImageEnhancer", "Replicate CodeFormer skipped/failed. Using original image for upscaling", codeFormerResult.exceptionOrNull())
                        baseBytes = imageFile.readBytes()
                    }

                    progressCallback?.invoke(0.55f, "Stage 2/2: HD Super-Resolution Upscaling...")

                    // Write temporary file for stage 2 upscaling
                    val tempStage1File = File(context.cacheDir, "stage1_output_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(tempStage1File).use { it.write(baseBytes) }

                    // Try Gemini AI Upscaler first
                    val geminiResult = geminiUpscaler.enhanceWithCategory(
                        imageFile = tempStage1File,
                        apiKey = apiKey,
                        fidelity = fidelity,
                        preDetectedCategory = category,
                        progressCallback = { prog, msg ->
                            val p = 0.55f + (prog * 0.40f)
                            progressCallback?.invoke(p, "Stage 2/2: $msg")
                        }
                    )

                    if (geminiResult.isSuccess) {
                        tempStage1File.delete()
                        val geminiData = geminiResult.getOrThrow()
                        val providerName = if (isCodeFormerSuccess) "Replicate CodeFormer → Gemini Upscaler" else "Gemini AI Upscaler"
                        return@withContext Result.success(geminiData.copy(provider = providerName))
                    }

                    // Try Replicate Google Upscaler if available
                    if (apiKey.isNotBlank() && apiKey.startsWith("r8_")) {
                        val googleUpscalerResult = modelRunner.runGoogleUpscaler(
                            imageBytes = baseBytes,
                            apiKey = apiKey,
                            stagePrefix = "Stage 2/2:",
                            progressCallback = progressCallback,
                            baseProgress = 0.55f,
                            maxProgressRange = 0.40f
                        )
                        if (googleUpscalerResult.isSuccess) {
                            tempStage1File.delete()
                            val gData = googleUpscalerResult.getOrThrow()
                            val providerName = if (isCodeFormerSuccess) "Replicate CodeFormer → Google Upscaler" else "Google Upscaler"
                            return@withContext Result.success(gData.copy(provider = providerName))
                        }
                    }

                    // Offline Smart HD Super-Resolution Engine fallback
                    progressCallback?.invoke(0.70f, "Stage 2/2: Applying Smart HD Super-Resolution...")
                    val offlineResult = offlineUpscaler.upscaleImage(
                        imageFile = tempStage1File,
                        upscaleFactor = 2,
                        progressCallback = { prog, msg ->
                            val p = 0.70f + (prog * 0.28f)
                            progressCallback?.invoke(p, "Stage 2/2: $msg")
                        }
                    )
                    tempStage1File.delete()

                    if (offlineResult.isSuccess) {
                        val offData = offlineResult.getOrThrow()
                        val providerName = if (isCodeFormerSuccess) "Replicate CodeFormer → Smart HD Upscaler" else "Smart HD Super-Resolution"
                        return@withContext Result.success(offData.copy(provider = providerName))
                    }

                    // If CodeFormer succeeded, return that
                    if (isCodeFormerSuccess) {
                        return@withContext codeFormerResult
                    }

                    return@withContext Result.failure(Exception("Image enhancement failed"))
                }

                ImageCategory.DOCUMENT, ImageCategory.NORMAL_PHOTO -> {
                    // DOCUMENT / SCENERY / NORMAL PHOTO ROUTE: Upscaling
                    progressCallback?.invoke(0.10f, "Initiating Gemini AI Upscaler...")

                    // 1. Try Gemini AI Upscaler
                    val geminiResult = geminiUpscaler.enhanceWithCategory(
                        imageFile = imageFile,
                        apiKey = apiKey,
                        fidelity = fidelity,
                        preDetectedCategory = category,
                        progressCallback = progressCallback
                    )

                    if (geminiResult.isSuccess) {
                        return@withContext geminiResult
                    }

                    // 2. Try Replicate Google Upscaler if Replicate token provided
                    if (apiKey.isNotBlank() && apiKey.startsWith("r8_")) {
                        progressCallback?.invoke(0.35f, "Connecting to Google Upscaler...")
                        val imageBytes = imageFile.readBytes()
                        val googleResult = modelRunner.runGoogleUpscaler(
                            imageBytes = imageBytes,
                            apiKey = apiKey,
                            stagePrefix = "HD Upscaling:",
                            progressCallback = progressCallback,
                            baseProgress = 0.35f,
                            maxProgressRange = 0.60f
                        )
                        if (googleResult.isSuccess) {
                            return@withContext googleResult
                        }
                    }

                    // 3. Smart Offline Super-Resolution Engine (100% reliable)
                    progressCallback?.invoke(0.50f, "Applying Smart HD Super-Resolution...")
                    return@withContext offlineUpscaler.upscaleImage(
                        imageFile = imageFile,
                        upscaleFactor = 2,
                        progressCallback = { prog, msg ->
                            val p = 0.50f + (prog * 0.45f)
                            progressCallback?.invoke(p, msg)
                        }
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("RoutedImageEnhancer", "Error in auto-routing pipeline", e)
            Result.failure(e)
        }
    }
}
