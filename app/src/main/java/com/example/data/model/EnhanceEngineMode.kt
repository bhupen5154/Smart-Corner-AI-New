package com.example.data.model

enum class EnhanceEngineMode(
    val title: String,
    val subtitle: String,
    val badge: String,
    val description: String
) {
    GEMINI_STUDIO_PRO(
        title = "Gemini Studio Pro",
        subtitle = "Studio Lighting & Clean Face (Preserves Identity)",
        badge = "GOOGLE AI",
        description = "Professional photographic studio-grade enhancement. Cleans and polishes facial skin, balances studio lighting and colors, while keeping facial identity 100% authentic and recognizable."
    ),
    AUTO_ROUTED(
        title = "Auto-Routed AI",
        subtitle = "Replicate CodeFormer Face + Gemini Upscaler",
        badge = "SMART ROUTE",
        description = "Automatically detects image type (Face, Document, Scenery) and routes to CodeFormer or HD Upscaler."
    ),
    REPLICATE_FACE(
        title = "Replicate CodeFormer",
        subtitle = "Deep facial restoration & unblur",
        badge = "REPLICATE",
        description = "Restores eyes, eyebrows, lips, skin textures, and facial features for blurry portrait photos."
    ),
    SUPER_RESOLUTION(
        title = "4K Super-Resolution",
        subtitle = "Gemini / Smart HD Edge & Detail Upscaler",
        badge = "4K ULTRA HD",
        description = "Deep learning super-resolution for documents, scenery, landscape, and product photos."
    )
}
