package com.example.data.analyzer

enum class ImageCategory(
    val typeName: String,
    val selectedModelText: String,
    val iconResName: String,
    val description: String
) {
    FACE(
        typeName = "Face Photo",
        selectedModelText = "Replicate CodeFormer → HD Upscaler",
        iconResName = "ic_face",
        description = "Replicate AI facial restoration followed by HD super-resolution"
    ),
    DOCUMENT(
        typeName = "Document",
        selectedModelText = "Gemini / HD Upscaler",
        iconResName = "ic_document",
        description = "Crisp text sharpening & HD super-resolution upscaling"
    ),
    NORMAL_PHOTO(
        typeName = "Normal Photo",
        selectedModelText = "Gemini / HD Upscaler",
        iconResName = "ic_photo",
        description = "Deep-learning HD super-resolution upscaling for general photos & scenery"
    )
}
