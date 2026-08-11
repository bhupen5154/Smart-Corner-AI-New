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

class ReplicateImageEnhancer : ImageEnhancerService {

    override val providerName: String = "Replicate CodeFormer AI"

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

    override suspend fun enhanceImage(
        imageFile: File,
        apiKey: String,
        fidelity: Float,
        progressCallback: ((Float, String) -> Unit)?
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = apiKey.trim()
            if (cleanToken.isBlank() || cleanToken == "YOUR_REPLICATE_API_TOKEN") {
                return@withContext Result.failure(
                    IllegalArgumentException("Missing Replicate API Token. Please set your token in Settings or .env file.")
                )
            }

            val bearerToken = if (cleanToken.startsWith("Bearer ", ignoreCase = true)) {
                cleanToken
            } else {
                "Bearer $cleanToken"
            }

            progressCallback?.invoke(0.15f, "Preparing image and encoding base64...")

            val mimeType = when (imageFile.extension.lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "bmp" -> "image/bmp"
                else -> "image/jpeg"
            }

            val imageBytes = imageFile.readBytes()
            val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val dataUri = "data:$mimeType;base64,$base64Image"

            progressCallback?.invoke(0.30f, "Submitting prediction to Replicate CodeFormer AI...")

            val request = ReplicatePredictionRequest(
                version = ReplicateApi.DEFAULT_MODEL_VERSION,
                input = ReplicateInput(
                    image = dataUri,
                    codeformerFidelity = fidelity
                )
            )

            val createResponse = replicateApi.createPrediction(
                authorization = bearerToken,
                request = request
            )

            if (!createResponse.isSuccessful) {
                val errorBodyStr = createResponse.errorBody()?.string() ?: ""
                val errorMessage = parseApiError(errorBodyStr, createResponse.code())
                return@withContext Result.failure(Exception(errorMessage))
            }

            val prediction = createResponse.body()
                ?: return@withContext Result.failure(Exception("Empty response received from Replicate API."))

            val predictionId = prediction.id
                ?: return@withContext Result.failure(Exception("No prediction ID returned from Replicate API."))

            progressCallback?.invoke(0.45f, "Replicate prediction created (ID: $predictionId). Waiting for GPU processing...")

            // Poll for completion (Max 60 attempts = 60 seconds)
            var attempts = 0
            val maxAttempts = 60
            var finalOutputUrl: String? = null

            while (attempts < maxAttempts) {
                delay(1000)
                attempts++

                val progressValue = 0.45f + (attempts.toFloat() / maxAttempts.toFloat()) * 0.45f
                progressCallback?.invoke(progressValue, "Processing CodeFormer face restoration... ($attempts s)")

                val pollResponse = replicateApi.getPrediction(
                    authorization = bearerToken,
                    predictionId = predictionId
                )

                if (!pollResponse.isSuccessful) {
                    val errorStr = pollResponse.errorBody()?.string() ?: ""
                    val errorMsg = parseApiError(errorStr, pollResponse.code())
                    return@withContext Result.failure(Exception(errorMsg))
                }

                val pollBody = pollResponse.body() ?: continue
                val status = pollBody.status?.lowercase() ?: "processing"

                when (status) {
                    "succeeded" -> {
                        finalOutputUrl = extractOutputUrl(pollBody.output)
                        break
                    }
                    "failed" -> {
                        val errorDetail = pollBody.error?.toString() ?: "CodeFormer enhancement failed on Replicate."
                        return@withContext Result.failure(Exception(errorDetail))
                    }
                    "canceled" -> {
                        return@withContext Result.failure(Exception("Replicate processing was canceled."))
                    }
                }
            }

            val urlToDownload = finalOutputUrl
            if (urlToDownload.isNullOrBlank()) {
                return@withContext Result.failure(Exception("Timed out waiting for Replicate response or output URL is null."))
            }

            progressCallback?.invoke(0.92f, "Downloading enhanced HD photo...")

            val downloadResponse = replicateApi.downloadOutputImage(urlToDownload)
            if (!downloadResponse.isSuccessful) {
                return@withContext Result.failure(Exception("Failed to download enhanced photo from Replicate server."))
            }

            val downloadedBytes = downloadResponse.body()?.bytes()
                ?: return@withContext Result.failure(Exception("Downloaded image body is empty."))

            progressCallback?.invoke(0.98f, "Decoding enhanced image details...")

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(downloadedBytes, 0, downloadedBytes.size, boundsOptions)
            val width = if (boundsOptions.outWidth > 0) boundsOptions.outWidth else 1024
            val height = if (boundsOptions.outHeight > 0) boundsOptions.outHeight else 1024

            progressCallback?.invoke(1.0f, "Photo enhancement completed!")

            Result.success(
                EnhancedImageResult(
                    bytes = downloadedBytes,
                    width = width,
                    height = height,
                    format = "jpeg",
                    provider = providerName
                )
            )

        } catch (e: Exception) {
            Log.e("ReplicateEnhancer", "Error enhancing image with Replicate", e)
            val userFriendlyMessage = when (e) {
                is UnknownHostException -> "No Internet Connection. Please check your network connection and try again."
                is SocketTimeoutException -> "Server connection timed out. Replicate took too long to process."
                else -> e.localizedMessage ?: "Failed to enhance photo. Please verify your Replicate token in Settings."
            }
            Result.failure(Exception(userFriendlyMessage))
        }
    }

    private fun extractOutputUrl(output: Any?): String? {
        if (output == null) return null
        return when (output) {
            is String -> output
            is List<*> -> output.firstOrNull()?.toString()
            is Array<*> -> output.firstOrNull()?.toString()
            else -> {
                val str = output.toString()
                if (str.startsWith("[") && str.endsWith("]")) {
                    try {
                        val jsonArray = JSONArray(str)
                        if (jsonArray.length() > 0) jsonArray.getString(0) else null
                    } catch (e: Exception) {
                        str
                    }
                } else {
                    str
                }
            }
        }
    }

    private fun parseApiError(jsonOrText: String, httpCode: Int): String {
        return try {
            val json = JSONObject(jsonOrText)
            val detail = json.optString("detail", json.optString("error", json.optString("message", "")))

            when {
                httpCode == 401 || detail.contains("unauthorized", ignoreCase = true) || detail.contains("invalid token", ignoreCase = true) ->
                    "Invalid Replicate API Token. Please check your Replicate token in Settings."
                httpCode == 402 || detail.contains("payment", ignoreCase = true) || detail.contains("credit", ignoreCase = true) || detail.contains("unpaid", ignoreCase = true) ->
                    "Insufficient Replicate credits or unpaid balance. Please check your Replicate account billing."
                httpCode == 422 ->
                    "Unprocessable image or parameters sent to Replicate: $detail"
                detail.isNotBlank() -> detail
                else -> "Replicate API Error (HTTP $httpCode)"
            }
        } catch (e: Exception) {
            when (httpCode) {
                401, 403 -> "Unauthorized: Please verify your Replicate API Token."
                402, 429 -> "Insufficient credits or rate limit exceeded on Replicate."
                500, 502, 503 -> "Replicate server is temporarily unavailable. Please try again later."
                else -> if (jsonOrText.isNotBlank()) jsonOrText else "Replicate API Error (HTTP $httpCode)"
            }
        }
    }
}
