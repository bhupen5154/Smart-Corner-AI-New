package com.example.data.api

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.data.analyzer.ImageCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * SegmindImageEnhancer
 *
 * Fallback AI pipeline using Segmind API (https://api.segmind.com).
 * Key: SG_422bca1d7d8bb361
 * - FACE Route: Stage 1 CodeFormer (`/v1/codeformer`) -> Stage 2 ESRGAN (`/v1/esrgan`)
 * - DOCUMENT / PHOTO Route: Stage 1 Real-ESRGAN (`/v1/esrgan`)
 */
class SegmindImageEnhancer(
    private val defaultApiKey: String = "SG_422bca1d7d8bb361"
) : ImageEnhancerService {

    override val providerName: String = "Segmind AI"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    override suspend fun enhanceImage(
        imageFile: File,
        apiKey: String,
        fidelity: Float,
        progressCallback: ((Float, String) -> Unit)?
    ): Result<EnhancedImageResult> = enhanceWithCategory(
        imageFile = imageFile,
        apiKey = apiKey,
        fidelity = fidelity,
        preDetectedCategory = null,
        progressCallback = progressCallback
    )

    private fun getSegmindKey(apiKey: String): String {
        return if (apiKey.isNotBlank() && apiKey.startsWith("SG_")) apiKey else defaultApiKey
    }

    private fun prepareSegmindImageBytes(file: File): ByteArray {
        val maxDim = 2048
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            val w = options.outWidth
            val h = options.outHeight

            if (w in 1..maxDim && h in 1..maxDim && file.length() <= 3 * 1024 * 1024L) {
                return file.readBytes()
            }

            var sampleSize = 1
            while ((w / sampleSize) > maxDim || (h / sampleSize) > maxDim) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
                ?: return file.readBytes()

            val scaledBitmap = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val scale = maxDim.toFloat() / Math.max(bitmap.width, bitmap.height)
                val newW = (bitmap.width * scale).toInt()
                val newH = (bitmap.height * scale).toInt()
                Bitmap.createScaledBitmap(bitmap, newW, newH, true)
            } else {
                bitmap
            }

            val stream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
            stream.toByteArray()
        } catch (e: Exception) {
            Log.e("SegmindImageEnhancer", "Failed to resize image for Segmind", e)
            file.readBytes()
        }
    }

    suspend fun enhanceWithCategory(
        imageFile: File,
        apiKey: String,
        fidelity: Float = 0.5f,
        preDetectedCategory: ImageCategory? = null,
        progressCallback: ((Float, String) -> Unit)? = null
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        try {
            val segmindKey = getSegmindKey(apiKey)
            val category = preDetectedCategory ?: ImageCategory.FACE
            val preparedBytes = prepareSegmindImageBytes(imageFile)

            when (category) {
                ImageCategory.FACE -> {
                    // FACE ROUTE: Stage 1 CodeFormer -> Stage 2 ESRGAN
                    progressCallback?.invoke(0.20f, "Segmind Stage 1/2: CodeFormer Face Restoration...")
                    var faceResult = runSegmindCodeFormer(preparedBytes, segmindKey, fidelity)

                    if (faceResult.isFailure) {
                        Log.w("SegmindImageEnhancer", "CodeFormer failed on Segmind (${faceResult.exceptionOrNull()?.message}). Switching to Segmind ESRGAN...")
                        progressCallback?.invoke(0.35f, "Segmind CodeFormer busy, switching to Real-ESRGAN...")
                        val esrganFallback = runSegmindEsrgan(preparedBytes, segmindKey)
                        if (esrganFallback.isSuccess) {
                            return@withContext Result.success(esrganFallback.getOrThrow().copy(provider = "Segmind Real-ESRGAN"))
                        }
                        return@withContext faceResult
                    }

                    val codeFormerBytes = faceResult.getOrThrow().bytes
                    progressCallback?.invoke(0.60f, "Segmind Stage 2/2: ESRGAN Super-Resolution...")
                    val esrganResult = runSegmindEsrgan(codeFormerBytes, segmindKey)

                    if (esrganResult.isSuccess) {
                        val res = esrganResult.getOrThrow()
                        Result.success(res.copy(provider = "Segmind CodeFormer + ESRGAN"))
                    } else {
                        // If ESRGAN fails, return CodeFormer output
                        val res = faceResult.getOrThrow()
                        Result.success(res.copy(provider = "Segmind CodeFormer AI"))
                    }
                }

                ImageCategory.DOCUMENT, ImageCategory.NORMAL_PHOTO -> {
                    // DOCUMENT / NON-FACE ROUTE: Real-ESRGAN
                    progressCallback?.invoke(0.20f, "Segmind Stage 1/1: Real-ESRGAN Photo Upscaling...")
                    val esrganResult = runSegmindEsrgan(preparedBytes, segmindKey)

                    if (esrganResult.isSuccess) {
                        val res = esrganResult.getOrThrow()
                        Result.success(res.copy(provider = "Segmind Real-ESRGAN"))
                    } else {
                        esrganResult
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SegmindImageEnhancer", "Segmind pipeline error", e)
            Result.failure(e)
        }
    }

    suspend fun runSegmindCodeFormer(
        imageBytes: ByteArray,
        apiKey: String,
        fidelity: Float = 0.5f
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        try {
            val base64Img = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$base64Img"

            var res = executeCodeFormerApi(dataUri, apiKey, fidelity)
            if (res.isFailure) {
                // Retry with clean base64
                res = executeCodeFormerApi(base64Img, apiKey, fidelity)
            }
            res
        } catch (e: Exception) {
            Log.e("SegmindImageEnhancer", "CodeFormer failed", e)
            Result.failure(e)
        }
    }

    private fun executeCodeFormerApi(
        imageInput: String,
        apiKey: String,
        fidelity: Float
    ): Result<EnhancedImageResult> {
        val segmindKey = getSegmindKey(apiKey)
        val jsonBody = JSONObject().apply {
            put("image", imageInput)
            put("scale", 1)
            put("fidelity", fidelity.toDouble().coerceIn(0.0, 1.0))
            put("bg", true)
            put("face", true)
        }

        // Try v1 first
        val resV1 = trySegmindPostUrl("https://api.segmind.com/v1/codeformer", jsonBody, segmindKey, "Segmind CodeFormer (v1)")
        if (resV1.isSuccess) return resV1

        Log.w("SegmindImageEnhancer", "CodeFormer v1 failed: ${resV1.exceptionOrNull()?.message}. Trying v2 async...")
        // Fallback to v2 async endpoint
        return trySegmindPostUrl("https://api.segmind.com/v2/codeformer", jsonBody, segmindKey, "Segmind CodeFormer (v2)")
    }

    suspend fun runSegmindEsrgan(
        imageBytes: ByteArray,
        apiKey: String
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        try {
            val base64Img = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$base64Img"

            var res = executeEsrganApi(dataUri, apiKey)
            if (res.isFailure) {
                res = executeEsrganApi(base64Img, apiKey)
            }
            res
        } catch (e: Exception) {
            Log.e("SegmindImageEnhancer", "ESRGAN failed", e)
            Result.failure(e)
        }
    }

    private fun executeEsrganApi(
        imageInput: String,
        apiKey: String
    ): Result<EnhancedImageResult> {
        val segmindKey = getSegmindKey(apiKey)
        val jsonBody = JSONObject().apply {
            put("image", imageInput)
            put("scale", "2")
            put("output_format", "jpeg")
            put("quality", 95)
        }

        // Try v1 first
        val resV1 = trySegmindPostUrl("https://api.segmind.com/v1/esrgan", jsonBody, segmindKey, "Segmind Real-ESRGAN (v1)")
        if (resV1.isSuccess) return resV1

        Log.w("SegmindImageEnhancer", "ESRGAN v1 failed: ${resV1.exceptionOrNull()?.message}. Trying v2 async...")
        // Fallback to v2 async endpoint
        return trySegmindPostUrl("https://api.segmind.com/v2/esrgan", jsonBody, segmindKey, "Segmind Real-ESRGAN (v2)")
    }

    private fun trySegmindPostUrl(
        url: String,
        jsonBody: JSONObject,
        apiKey: String,
        modelName: String
    ): Result<EnhancedImageResult> {
        return try {
            val request = Request.Builder()
                .url(url)
                .addHeader("x-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            parseSegmindResponse(response, apiKey, modelName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseSegmindResponse(
        response: okhttp3.Response,
        apiKey: String,
        modelName: String
    ): Result<EnhancedImageResult> {
        val contentType = response.header("Content-Type", "") ?: ""
        val responseBody = response.body ?: return Result.failure(Exception("$modelName empty response body"))
        val rawBytes = responseBody.bytes()

        if (!response.isSuccessful) {
            val bodyStr = String(rawBytes, Charsets.UTF_8)
            val parsedMsg = try {
                val json = JSONObject(bodyStr)
                json.optString("detail", json.optString("error", json.optString("message", bodyStr)))
            } catch (e: Exception) {
                bodyStr
            }
            return Result.failure(Exception("$modelName Error (HTTP ${response.code}): $parsedMsg"))
        }

        if (contentType.startsWith("image/")) {
            return createResultFromBytes(rawBytes, modelName)
        }

        val bodyStr = String(rawBytes, Charsets.UTF_8)
        return try {
            val json = JSONObject(bodyStr)

            if (json.has("error") || json.has("detail")) {
                val err = json.optString("detail", json.optString("error", ""))
                if (err.isNotBlank() && !json.has("request_id")) {
                    return Result.failure(Exception("$modelName Error: $err"))
                }
            }

            val requestId = json.optString("request_id", "")
            if (requestId.isNotBlank()) {
                return pollSegmindRequestId(requestId, apiKey, modelName)
            }

            val status = json.optString("status", "").uppercase()
            if (status == "FAILED") {
                val err = json.optString("error", json.optString("detail", "Job failed"))
                return Result.failure(Exception("$modelName Error: $err"))
            }

            val outputVal = json.optString("output", json.optString("image", ""))

            if (outputVal.startsWith("data:image/") || (outputVal.length > 100 && !outputVal.startsWith("http"))) {
                val cleanBase64 = if (outputVal.contains(",")) outputVal.substringAfter(",") else outputVal
                val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                createResultFromBytes(bytes, modelName)
            } else if (outputVal.startsWith("http://") || outputVal.startsWith("https://")) {
                downloadImageUrl(outputVal, modelName)
            } else {
                Result.failure(Exception("Unrecognized output format from $modelName: $bodyStr"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Failed to parse $modelName output: ${e.message}"))
        }
    }

    private fun pollSegmindRequestId(
        requestId: String,
        apiKey: String,
        modelName: String
    ): Result<EnhancedImageResult> {
        var attempts = 0
        while (attempts < 45) {
            try {
                Thread.sleep(1000)
            } catch (e: Exception) {}
            attempts++

            // Try polling status via v2 status endpoint first
            val statusUrl = "https://api.segmind.com/v2/requests/$requestId/status"
            val req = Request.Builder()
                .url(statusUrl)
                .addHeader("x-api-key", apiKey)
                .get()
                .build()

            val response = try {
                client.newCall(req).execute()
            } catch (e: Exception) {
                null
            }

            if (response != null && response.isSuccessful) {
                val bodyStr = response.body?.string() ?: ""
                val json = try { JSONObject(bodyStr) } catch (e: Exception) { null }
                val status = json?.optString("status", "")?.uppercase() ?: ""

                if (status == "COMPLETED" || status == "SUCCESS") {
                    // Fetch result from v2 request result endpoint
                    return fetchSegmindResult(requestId, apiKey, modelName)
                } else if (status == "FAILED") {
                    val err = json?.optString("error", json.optString("detail", "Job failed")) ?: "Job failed"
                    return Result.failure(Exception("$modelName job failed on Segmind: $err"))
                }
            } else {
                // Fallback: direct check on v1 request endpoint
                val v1Req = Request.Builder()
                    .url("https://api.segmind.com/v1/requests/$requestId")
                    .addHeader("x-api-key", apiKey)
                    .get()
                    .build()
                val v1Res = try { client.newCall(v1Req).execute() } catch (e: Exception) { null }
                if (v1Res != null && v1Res.isSuccessful) {
                    val bodyBytes = v1Res.body?.bytes()
                    if (bodyBytes != null) {
                        val contentType = v1Res.header("Content-Type", "") ?: ""
                        if (contentType.startsWith("image/")) {
                            return createResultFromBytes(bodyBytes, modelName)
                        }
                        val bodyStr = String(bodyBytes, Charsets.UTF_8)
                        val json = try { JSONObject(bodyStr) } catch (e: Exception) { null }
                        val status = json?.optString("status", "")?.uppercase() ?: ""
                        if (status == "COMPLETED" || status == "SUCCESS") {
                            val url = json?.optString("output", json.optString("image", "")) ?: ""
                            if (url.startsWith("http")) {
                                return downloadImageUrl(url, modelName)
                            } else if (url.length > 100) {
                                val cleanBase64 = if (url.contains(",")) url.substringAfter(",") else url
                                val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                                return createResultFromBytes(bytes, modelName)
                            }
                        }
                    }
                }
            }
        }
        return Result.failure(Exception("Timed out waiting for $modelName output from Segmind ($requestId)"))
    }

    private fun fetchSegmindResult(
        requestId: String,
        apiKey: String,
        modelName: String
    ): Result<EnhancedImageResult> {
        return try {
            val req = Request.Builder()
                .url("https://api.segmind.com/v2/requests/$requestId")
                .addHeader("x-api-key", apiKey)
                .get()
                .build()

            val res = client.newCall(req).execute()
            val contentType = res.header("Content-Type", "") ?: ""
            val body = res.body ?: return Result.failure(Exception("Empty Segmind result body"))
            val bytes = body.bytes()

            if (contentType.startsWith("image/")) {
                return createResultFromBytes(bytes, modelName)
            }

            val bodyStr = String(bytes, Charsets.UTF_8)
            val json = JSONObject(bodyStr)
            val outputVal = json.optString("output", json.optString("image", ""))

            if (outputVal.startsWith("http://") || outputVal.startsWith("https://")) {
                downloadImageUrl(outputVal, modelName)
            } else if (outputVal.length > 100) {
                val cleanBase64 = if (outputVal.contains(",")) outputVal.substringAfter(",") else outputVal
                val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                createResultFromBytes(decodedBytes, modelName)
            } else {
                createResultFromBytes(bytes, modelName)
            }
        } catch (e: Exception) {
            Result.failure(Exception("Failed to fetch Segmind result ($requestId): ${e.message}"))
        }
    }

    private fun downloadImageUrl(url: String, modelName: String): Result<EnhancedImageResult> {
        return try {
            val req = Request.Builder().url(url).get().build()
            val res = client.newCall(req).execute()
            if (res.isSuccessful) {
                val bytes = res.body?.bytes() ?: return Result.failure(Exception("Empty downloaded image body"))
                createResultFromBytes(bytes, modelName)
            } else {
                Result.failure(Exception("Failed to download Segmind output image from $url"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun createResultFromBytes(bytes: ByteArray, providerName: String): Result<EnhancedImageResult> {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)
        val width = if (boundsOptions.outWidth > 0) boundsOptions.outWidth else 1024
        val height = if (boundsOptions.outHeight > 0) boundsOptions.outHeight else 1024

        return Result.success(
            EnhancedImageResult(
                bytes = bytes,
                width = width,
                height = height,
                format = "jpeg",
                provider = providerName
            )
        )
    }
}
