package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ReplicatePredictionRequest(
    @Json(name = "version") val version: String = ReplicateApi.DEFAULT_MODEL_VERSION,
    @Json(name = "input") val input: ReplicateInput
)

@JsonClass(generateAdapter = true)
data class ReplicateInput(
    @Json(name = "image") val image: String,
    @Json(name = "codeformer_fidelity") val codeformerFidelity: Float = 0.1f
)

@JsonClass(generateAdapter = true)
data class ReplicatePredictionResponse(
    @Json(name = "id") val id: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "output") val output: Any? = null,
    @Json(name = "error") val error: Any? = null,
    @Json(name = "detail") val detail: String? = null
)
