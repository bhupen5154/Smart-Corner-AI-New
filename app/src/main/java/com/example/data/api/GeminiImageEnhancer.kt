package com.example.data.api

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.analyzer.ImageCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class GeminiImageEnhancer {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun enhanceWithCategory(
        imageFile: File,
        apiKey: String,
        fidelity: Float,
        preDetectedCategory: ImageCategory?,
        progressCallback: ((Float, String) -> Unit)?
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        val geminiKey = if (apiKey.isNotBlank() && !apiKey.contains("hf_")) apiKey else BuildConfig.GEMINI_API_KEY
        if (geminiKey.isBlank() || geminiKey == "MY_GEMINI_API_KEY") {
            Log.w("GeminiImageEnhancer", "Gemini API key is missing or default placeholder")
            return@withContext Result.failure(Exception("Gemini API key not configured"))
        }

        val prompt = when (preDetectedCategory) {
            ImageCategory.FACE -> "Unblur, restore face features, clarify eyes, skin texture, sharpen facial details, crystal clear photorealistic 8k quality."
            ImageCategory.DOCUMENT -> "Unblur, sharpen all text, remove shadows, optimize contrast and readability, crystal clear document scan."
            else -> "Unblur, enhance photo details, remove noise, sharpen edges, crystal clear photorealistic HD quality."
        }

        val mimeType = when (imageFile.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }

        val imageBytes = imageFile.readBytes()
        val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)

        // Try Gemini image generation models
        val modelsToTry = listOf(
            "gemini-2.5-flash-image",
            "gemini-3.1-flash-image-preview"
        )

        for (model in modelsToTry) {
            try {
                progressCallback?.invoke(0.12f, "Processing image with Gemini AI ($model)...")
                Log.i("GeminiImageEnhancer", "Attempting Gemini API image enhancement using model: $model")

                val partsArray = JSONArray().apply {
                    put(JSONObject().apply { put("text", prompt) })
                    put(JSONObject().apply {
                        put("inlineData", JSONObject().apply {
                            put("mimeType", mimeType)
                            put("data", base64Image)
                        })
                    })
                }

                val contentsArray = JSONArray().apply {
                    put(JSONObject().apply { put("parts", partsArray) })
                }

                val generationConfig = JSONObject().apply {
                    put("responseModalities", JSONArray().apply {
                        put("TEXT")
                        put("IMAGE")
                    })
                    put("imageConfig", JSONObject().apply {
                        put("aspectRatio", "1:1")
                        put("imageSize", "1K")
                    })
                }

                val requestJson = JSONObject().apply {
                    put("contents", contentsArray)
                    put("generationConfig", generationConfig)
                }

                val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$geminiKey"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Content-Type", "application/json")
                    .post(requestJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                val response = client.newCall(request).execute()
                val responseBodyStr = response.body?.string() ?: ""

                if (response.isSuccessful && responseBodyStr.isNotBlank()) {
                    val rootObj = JSONObject(responseBodyStr)
                    val candidates = rootObj.optJSONArray("candidates")
                    if (candidates != null && candidates.length() > 0) {
                        val firstCandidate = candidates.getJSONObject(0)
                        val contentObj = firstCandidate.optJSONObject("content")
                        val parts = contentObj?.optJSONArray("parts")
                        if (parts != null) {
                            for (i in 0 until parts.length()) {
                                val part = parts.getJSONObject(i)
                                val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                                if (inlineData != null) {
                                    val b64Data = inlineData.optString("data", "")
                                    if (b64Data.isNotBlank()) {
                                        val decodedBytes = Base64.decode(b64Data, Base64.DEFAULT)
                                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size, options)

                                        Log.i("GeminiImageEnhancer", "Gemini AI returned enhanced image: ${options.outWidth}x${options.outHeight}")
                                        return@withContext Result.success(
                                            EnhancedImageResult(
                                                bytes = decodedBytes,
                                                width = if (options.outWidth > 0) options.outWidth else 1024,
                                                height = if (options.outHeight > 0) options.outHeight else 1024,
                                                provider = "Gemini AI ($model)"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Log.w("GeminiImageEnhancer", "Gemini model $model returned HTTP ${response.code}: $responseBodyStr")
                }
            } catch (e: Exception) {
                Log.w("GeminiImageEnhancer", "Gemini model $model call failed: ${e.message}")
            }
        }

        Result.failure(Exception("Gemini AI Image Enhancement failed or key invalid"))
    }
}
