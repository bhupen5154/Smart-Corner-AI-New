package com.example.data.api

import java.io.File

data class EnhancedImageResult(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val format: String = "jpeg",
    val provider: String = "Replicate CodeFormer"
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as EnhancedImageResult
        return bytes.contentEquals(other.bytes) && width == other.width && height == other.height
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + width
        result = 31 * result + height
        return result
    }
}

interface ImageEnhancerService {
    val providerName: String

    suspend fun enhanceImage(
        imageFile: File,
        apiKey: String,
        fidelity: Float = 0.1f,
        progressCallback: ((Float, String) -> Unit)? = null
    ): Result<EnhancedImageResult>
}

