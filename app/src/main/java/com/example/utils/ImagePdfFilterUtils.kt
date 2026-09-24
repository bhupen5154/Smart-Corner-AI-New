package com.example.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

enum class ImageFilterType(val label: String, val badge: String? = null) {
    ORIGINAL("Original", null),
    ENHANCE("Enhance", "BEST"),
    DOCS("Docs", null),
    BW_ENHANCED("Docs2 B&W", null),
    GRAYSCALE("Grayscale", null)
}

object ImagePdfFilterUtils {

    /**
     * Apply filter and optional manual brightness, contrast, detail adjustments to a bitmap.
     */
    fun applyFilterAndAdjustments(
        src: Bitmap,
        filterType: ImageFilterType,
        brightnessOffset: Float = 0f, // -50 to +50
        contrastFactor: Float = 1.0f,  // 0.5 to 2.0
        detailsFactor: Float = 0f     // 0 to 50
    ): Bitmap {
        val base = when (filterType) {
            ImageFilterType.DOCS -> applyDocsFilter(src)
            ImageFilterType.ENHANCE -> applyEnhanceFilter(src)
            ImageFilterType.BW_ENHANCED -> applyBwEnhancedFilter(src)
            ImageFilterType.GRAYSCALE -> applyGrayscaleFilter(src)
            ImageFilterType.ORIGINAL -> src
        }

        if (brightnessOffset == 0f && contrastFactor == 1.0f && detailsFactor == 0f) {
            return base
        }

        return applyManualAdjustments(base, brightnessOffset, contrastFactor, detailsFactor)
    }

    private fun applyDocsFilter(src: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Clear scan docs enhancement: boost contrast, auto brighten background, slight saturation retain
        val contrast = 1.45f
        val brightness = 25f

        val cmClear = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )

        paint.colorFilter = ColorMatrixColorFilter(cmClear)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return result
    }

    private fun applyEnhanceFilter(src: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val contrast = 1.25f
        val brightness = 15f

        val cm = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return result
    }

    private fun applyBwEnhancedFilter(src: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(0f)

        // Ultra crisp document scan B&W: whitens background and darkens ink
        val contrast = 2.8f
        val brightness = 35f
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
        val cmContrast = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )

        cm.postConcat(cmContrast)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return result
    }

    private fun applyGrayscaleFilter(src: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = ColorMatrix()
        cm.setSaturation(0f)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return result
    }

    private fun applyManualAdjustments(src: Bitmap, brightness: Float, contrast: Float, details: Float): Bitmap {
        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Detail boost adds clarity/sharpening by increasing micro-contrast
        val adjustedContrast = contrast + (details * 0.012f)
        val translate = (-0.5f * adjustedContrast + 0.5f) * 255f + brightness

        val cm = ColorMatrix(
            floatArrayOf(
                adjustedContrast, 0f, 0f, 0f, translate,
                0f, adjustedContrast, 0f, 0f, translate,
                0f, 0f, adjustedContrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return result
    }
}
