package com.example.data.repository

import android.content.Context
import com.example.data.analyzer.ImageAnalyzer
import com.example.data.analyzer.ImageCategory
import com.example.data.api.DemoEnhancerService
import com.example.data.api.EnhancedImageResult
import com.example.data.api.GeminiImageEnhancer
import com.example.data.api.HuggingFaceImageEnhancer
import com.example.data.api.ImageEnhancerService
import com.example.data.api.ReplicateImageEnhancer
import com.example.data.api.SegmindImageEnhancer
import com.example.data.db.AppDatabase
import com.example.data.db.EnhancementHistoryEntity
import com.example.data.pref.SettingsRepository
import com.example.data.routing.RoutedImageEnhancer
import com.example.utils.ImageCompressor
import com.example.utils.ImageSaver
import kotlinx.coroutines.flow.Flow
import java.io.File

class EnhancerRepository(private val context: Context) {

    private val geminiService: GeminiImageEnhancer = GeminiImageEnhancer()
    private val replicateService: ReplicateImageEnhancer = ReplicateImageEnhancer()
    private val routedService: RoutedImageEnhancer = RoutedImageEnhancer(context, replicateService)
    private val segmindService: SegmindImageEnhancer = SegmindImageEnhancer()
    private val huggingFaceService: HuggingFaceImageEnhancer = HuggingFaceImageEnhancer()
    private val demoService: ImageEnhancerService = DemoEnhancerService(context)
    private val analyzer = ImageAnalyzer(context)

    private val historyDao = AppDatabase.getInstance(context).enhancementHistoryDao()
    val settingsRepository = SettingsRepository(context)

    val historyList: Flow<List<EnhancementHistoryEntity>> = historyDao.getAllHistory()

    suspend fun analyzeImageCategory(file: File): ImageCategory {
        return analyzer.analyzeImage(file)
    }

    suspend fun enhanceImage(
        originalFile: File,
        useDemoEngine: Boolean = false,
        preDetectedCategory: ImageCategory? = null,
        onStatusToast: ((String) -> Unit)? = null,
        progressCallback: ((Float, String) -> Unit)? = null
    ): Result<Pair<EnhancementHistoryEntity, File>> {
        return try {
            progressCallback?.invoke(0.05f, "Compressing photo if required...")

            // 1. Compress photo if file size > 15MB or dimensions > 4096px
            val jpegQuality = settingsRepository.getJpegQuality()
            val compressedResult = ImageCompressor.compressIfNeeded(context, originalFile, jpegQuality)
            val fileToUpload = compressedResult.file

            val apiKey = settingsRepository.getApiKey()
            val fidelity = settingsRepository.getFidelity()

            val enhancementResult = if (useDemoEngine) {
                progressCallback?.invoke(0.10f, "Processing sample image...")
                demoService.enhanceImage(
                    imageFile = fileToUpload,
                    apiKey = apiKey,
                    fidelity = fidelity,
                    progressCallback = progressCallback
                )
            } else {
                // Priority 1: Hugging Face AI Pipeline (Uses User Token & Hugging Face Models)
                progressCallback?.invoke(0.08f, "Connecting to Hugging Face AI Engine...")
                val hfRes = huggingFaceService.enhanceWithCategory(
                    imageFile = fileToUpload,
                    apiKey = apiKey,
                    fidelity = fidelity,
                    preDetectedCategory = preDetectedCategory,
                    progressCallback = progressCallback
                )

                if (hfRes.isSuccess) {
                    hfRes
                } else {
                    val hfError = hfRes.exceptionOrNull()?.message ?: "Hugging Face error"
                    progressCallback?.invoke(0.35f, "Hugging Face busy ($hfError). Trying Gemini AI Engine...")

                    // Priority 2: Gemini AI Image Enhancement Engine
                    val geminiRes = geminiService.enhanceWithCategory(
                        imageFile = fileToUpload,
                        apiKey = apiKey,
                        fidelity = fidelity,
                        preDetectedCategory = preDetectedCategory,
                        progressCallback = progressCallback
                    )

                    if (geminiRes.isSuccess) {
                        geminiRes
                    } else {
                        val geminiError = geminiRes.exceptionOrNull()?.message ?: "Gemini error"
                        progressCallback?.invoke(0.50f, "Gemini offline ($geminiError). Connecting to Replicate...")

                        // Priority 3: Replicate CodeFormer AI Pipeline
                        val replicateRes = routedService.enhanceImageWithCategory(
                            imageFile = fileToUpload,
                            apiKey = apiKey,
                            fidelity = fidelity,
                            preDetectedCategory = preDetectedCategory,
                            progressCallback = progressCallback
                        )

                        if (replicateRes.isSuccess) {
                            replicateRes
                        } else {
                            val repError = replicateRes.exceptionOrNull()?.message ?: "Replicate error"
                            progressCallback?.invoke(0.65f, "Replicate failed ($repError). Connecting to Segmind...")

                            // Priority 4: Segmind AI Pipeline
                            val segmindRes = segmindService.enhanceWithCategory(
                                imageFile = fileToUpload,
                                apiKey = apiKey,
                                fidelity = fidelity,
                                preDetectedCategory = preDetectedCategory,
                                progressCallback = progressCallback
                            )

                            if (segmindRes.isSuccess) {
                                segmindRes
                            } else {
                                val segError = segmindRes.exceptionOrNull()?.message ?: "Segmind error"
                                Result.failure(Exception("HF: $hfError | Gemini: $geminiError | Replicate: $repError | Segmind: $segError"))
                            }
                        }
                    }
                }
            }

            if (enhancementResult.isFailure) {
                val error = enhancementResult.exceptionOrNull()
                return Result.failure(error ?: Exception("Enhancement failed"))
            }

            val enhancedData = enhancementResult.getOrThrow()

            // Save enhanced result bytes into cache file
            progressCallback?.invoke(0.95f, "Saving enhanced output...")
            val enhancedCacheFile = ImageSaver.saveBytesToCache(context, enhancedData.bytes, "enhanced")

            // Store entry in Room DB history
            val historyEntity = EnhancementHistoryEntity(
                originalImagePath = originalFile.absolutePath,
                enhancedImagePath = enhancedCacheFile.absolutePath,
                timestamp = System.currentTimeMillis(),
                originalWidth = compressedResult.originalWidth,
                originalHeight = compressedResult.originalHeight,
                enhancedWidth = enhancedData.width,
                enhancedHeight = enhancedData.height,
                fileSize = enhancedData.bytes.size.toLong(),
                provider = enhancedData.provider
            )

            val id = historyDao.insertHistory(historyEntity)
            val savedEntity = historyEntity.copy(id = id)

            Result.success(Pair(savedEntity, enhancedCacheFile))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveToGallery(enhancedBytes: ByteArray, format: String): ImageSaver.SaveResult {
        return ImageSaver.saveImageToGallery(context, enhancedBytes, format)
    }

    suspend fun deleteHistory(id: Long) {
        historyDao.deleteHistoryById(id)
    }

    suspend fun clearAllHistory() {
        historyDao.clearAllHistory()
    }
}
