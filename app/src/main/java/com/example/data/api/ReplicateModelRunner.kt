package com.example.data.api

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class ReplicateModelRunner {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val replicateApi: ReplicateApi = Retrofit.Builder()
        .baseUrl(ReplicateApi.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(ReplicateApi::class.java)

    /**
     * Run Google Upscaler model (google/upscaler) with upscale_factor = x4
     */
    suspend fun runGoogleUpscaler(
        imageBytes: ByteArray,
        apiKey: String,
        stagePrefix: String = "",
        progressCallback: ((Float, String) -> Unit)? = null,
        baseProgress: Float = 0.0f,
        maxProgressRange: Float = 1.0f
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        try {
            val bearerToken = getBearerToken(apiKey) ?: return@withContext Result.failure(
                IllegalArgumentException("Missing Replicate API Token.")
            )

            progressCallback?.invoke(baseProgress + maxProgressRange * 0.1f, "$stagePrefix Encoding photo for Google Upscaler...")

            val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$base64Image"

            progressCallback?.invoke(baseProgress + maxProgressRange * 0.2f, "$stagePrefix Requesting Google Upscaler (x4)...")

            // Replicate model google/upscaler endpoint request body
            val requestBody = mapOf(
                "model" to "google/upscaler",
                "input" to mapOf(
                    "image" to dataUri,
                    "upscale_factor" to "x4"
                )
            )

            // Try createModelPrediction first or createGenericPrediction fallback
            var createResponse = replicateApi.createModelPrediction(
                authorization = bearerToken,
                owner = "google",
                name = "upscaler",
                request = mapOf("input" to mapOf("image" to dataUri, "upscale_factor" to "x4"))
            )

            if (!createResponse.isSuccessful) {
                createResponse = replicateApi.createGenericPrediction(
                    authorization = bearerToken,
                    request = requestBody
                )
            }

            if (!createResponse.isSuccessful) {
                val errorBodyStr = createResponse.errorBody()?.string() ?: ""
                val errorMessage = parseApiError(errorBodyStr, createResponse.code(), "Google Upscaler")
                return@withContext Result.failure(Exception(errorMessage))
            }

            val prediction = createResponse.body()
                ?: return@withContext Result.failure(Exception("Empty response from Google Upscaler API."))

            val predictionId = prediction.id
                ?: return@withContext Result.failure(Exception("No prediction ID returned from Google Upscaler."))

            return@withContext pollAndDownloadResult(
                bearerToken = bearerToken,
                predictionId = predictionId,
                modelName = "Google Upscaler",
                providerDisplayName = "Google Upscaler AI",
                stagePrefix = stagePrefix,
                progressCallback = progressCallback,
                baseProgress = baseProgress,
                maxProgressRange = maxProgressRange
            )

        } catch (e: Exception) {
            Log.e("ReplicateModelRunner", "Google Upscaler error", e)
            Result.failure(e)
        }
    }

    /**
     * Run Real-ESRGAN model (cjwbw/real-esrgan) for Document enhancement
     */
    suspend fun runRealEsrgan(
        imageFile: File,
        apiKey: String,
        stagePrefix: String = "",
        progressCallback: ((Float, String) -> Unit)? = null,
        baseProgress: Float = 0.0f,
        maxProgressRange: Float = 1.0f
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        try {
            val bearerToken = getBearerToken(apiKey) ?: return@withContext Result.failure(
                IllegalArgumentException("Missing Replicate API Token.")
            )

            progressCallback?.invoke(baseProgress + maxProgressRange * 0.1f, "$stagePrefix Encoding document for Real-ESRGAN...")

            val imageBytes = imageFile.readBytes()
            val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$base64Image"

            progressCallback?.invoke(baseProgress + maxProgressRange * 0.2f, "$stagePrefix Submitting document to Real-ESRGAN...")

            val requestBody = mapOf(
                "version" to "d0ee3d708c9b911f122a4ad90046c5d26a0293b99476d697f6bb7f2e251ce2d4",
                "input" to mapOf(
                    "image" to dataUri,
                    "scale" to 4
                )
            )

            val createResponse = replicateApi.createGenericPrediction(
                authorization = bearerToken,
                request = requestBody
            )

            if (!createResponse.isSuccessful) {
                val errorBodyStr = createResponse.errorBody()?.string() ?: ""
                val errorMessage = parseApiError(errorBodyStr, createResponse.code(), "Real-ESRGAN")
                return@withContext Result.failure(Exception(errorMessage))
            }

            val prediction = createResponse.body()
                ?: return@withContext Result.failure(Exception("Empty response from Real-ESRGAN API."))

            val predictionId = prediction.id
                ?: return@withContext Result.failure(Exception("No prediction ID returned from Real-ESRGAN."))

            return@withContext pollAndDownloadResult(
                bearerToken = bearerToken,
                predictionId = predictionId,
                modelName = "Real-ESRGAN Document AI",
                providerDisplayName = "Real-ESRGAN",
                stagePrefix = stagePrefix,
                progressCallback = progressCallback,
                baseProgress = baseProgress,
                maxProgressRange = maxProgressRange
            )

        } catch (e: Exception) {
            Log.e("ReplicateModelRunner", "Real-ESRGAN error", e)
            Result.failure(e)
        }
    }

    private suspend fun pollAndDownloadResult(
        bearerToken: String,
        predictionId: String,
        modelName: String,
        providerDisplayName: String,
        stagePrefix: String,
        progressCallback: ((Float, String) -> Unit)?,
        baseProgress: Float,
        maxProgressRange: Float
    ): Result<EnhancedImageResult> {
        var attempts = 0
        val maxAttempts = 60
        var finalOutputUrl: String? = null

        while (attempts < maxAttempts) {
            delay(1000)
            attempts++

            val progressFraction = 0.2f + (attempts.toFloat() / maxAttempts.toFloat()) * 0.7f
            val currentProgress = baseProgress + maxProgressRange * progressFraction
            progressCallback?.invoke(currentProgress, "$stagePrefix Processing $modelName... ($attempts s)")

            val pollResponse = replicateApi.getPrediction(
                authorization = bearerToken,
                predictionId = predictionId
            )

            if (!pollResponse.isSuccessful) {
                val errorStr = pollResponse.errorBody()?.string() ?: ""
                val errorMsg = parseApiError(errorStr, pollResponse.code(), modelName)
                return Result.failure(Exception(errorMsg))
            }

            val pollBody = pollResponse.body() ?: continue
            val status = pollBody.status?.lowercase() ?: "processing"

            when (status) {
                "succeeded" -> {
                    finalOutputUrl = extractOutputUrl(pollBody.output)
                    break
                }
                "failed" -> {
                    val errorDetail = pollBody.error?.toString() ?: "$modelName processing failed on Replicate."
                    return Result.failure(Exception(errorDetail))
                }
                "canceled" -> {
                    return Result.failure(Exception("Processing was canceled."))
                }
            }
        }

        val urlToDownload = finalOutputUrl
        if (urlToDownload.isNullOrBlank()) {
            return Result.failure(Exception("Timed out waiting for $modelName output from Replicate."))
        }

        progressCallback?.invoke(baseProgress + maxProgressRange * 0.95f, "$stagePrefix Downloading enhanced photo...")

        val downloadResponse = replicateApi.downloadOutputImage(urlToDownload)
        if (!downloadResponse.isSuccessful) {
            return Result.failure(Exception("Failed to download output image from $modelName."))
        }

        val downloadedBytes = downloadResponse.body()?.bytes()
            ?: return Result.failure(Exception("Downloaded image body is empty from $modelName."))

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(downloadedBytes, 0, downloadedBytes.size, boundsOptions)
        val width = if (boundsOptions.outWidth > 0) boundsOptions.outWidth else 1024
        val height = if (boundsOptions.outHeight > 0) boundsOptions.outHeight else 1024

        progressCallback?.invoke(baseProgress + maxProgressRange, "$stagePrefix Completed $modelName!")

        return Result.success(
            EnhancedImageResult(
                bytes = downloadedBytes,
                width = width,
                height = height,
                format = "jpeg",
                provider = providerDisplayName
            )
        )
    }

    private fun getBearerToken(apiKey: String): String? {
        val cleanToken = apiKey.trim()
        if (cleanToken.isBlank() || cleanToken == "YOUR_REPLICATE_API_TOKEN") {
            return null
        }
        return if (cleanToken.startsWith("Bearer ", ignoreCase = true)) {
            cleanToken
        } else {
            "Bearer $cleanToken"
        }
    }

    private fun extractOutputUrl(output: Any?): String? {
        if (output == null) return null
        return when (output) {
            is String -> output
            is List<*> -> output.firstOrNull()?.toString()
            is Array<*> -> output.firstOrNull()?.toString()
            else -> output.toString()
        }
    }

    private fun parseApiError(jsonOrText: String, httpCode: Int, modelName: String): String {
        return try {
            val json = JSONObject(jsonOrText)
            val detail = json.optString("detail", json.optString("error", json.optString("message", "")))
            if (detail.isNotBlank()) "$modelName error: $detail" else "$modelName Error (HTTP $httpCode)"
        } catch (e: Exception) {
            "$modelName Error (HTTP $httpCode)"
        }
    }
}
