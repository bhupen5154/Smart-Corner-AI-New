package com.example.data.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Url

interface ReplicateApi {

    @POST("v1/predictions")
    suspend fun createPrediction(
        @Header("Authorization") authorization: String,
        @Body request: ReplicatePredictionRequest
    ): Response<ReplicatePredictionResponse>

    @POST("v1/predictions")
    suspend fun createGenericPrediction(
        @Header("Authorization") authorization: String,
        @Body request: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ReplicatePredictionResponse>

    @POST("v1/models/{owner}/{name}/predictions")
    suspend fun createModelPrediction(
        @Header("Authorization") authorization: String,
        @Path("owner") owner: String,
        @Path("name") name: String,
        @Body request: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ReplicatePredictionResponse>

    @GET("v1/predictions/{id}")
    suspend fun getPrediction(
        @Header("Authorization") authorization: String,
        @Path("id") predictionId: String
    ): Response<ReplicatePredictionResponse>

    @GET
    suspend fun downloadOutputImage(
        @Url url: String
    ): Response<ResponseBody>

    companion object {
        const val BASE_URL = "https://api.replicate.com/"
        const val DEFAULT_MODEL_VERSION = "cc4956dd26fa5a7185d5660cc9100fab1b8070a1d1654a8bb5eb6d443b020bb2"
    }
}
