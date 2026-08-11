package com.example.data.analyzer

enum class ImageCategory(
    val typeName: String,
    val selectedModelText: String,
    val iconResName: String,
    val description: String
) {
    FACE(
        typeName = "Face Photo",
        selectedModelText = "CodeFormer → Google Upscaler",
        iconResName = "ic_face",
        description = "Facial restoration followed by 4x HD super-resolution"
    ),
    DOCUMENT(
        typeName = "Document",
        selectedModelText = "Google Upscaler",
        iconResName = "ic_document",
        description = "Clean document text sharpening & 4x HD super-resolution"
    ),
    NORMAL_PHOTO(
        typeName = "Normal Photo",
        selectedModelText = "Google Upscaler",
        iconResName = "ic_photo",
        description = "4x Deep-learning super-resolution for general images & scenery"
    )
}
