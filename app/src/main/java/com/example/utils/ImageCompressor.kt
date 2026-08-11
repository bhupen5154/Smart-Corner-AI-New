package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImageCompressor {

    private const val MAX_FILE_SIZE_BYTES = 15 * 1024 * 1024L // 15 MB
    private const val MAX_DIMENSION = 4096 // 4096px

    data class CompressedResult(
        val file: File,
        val originalWidth: Int,
        val originalHeight: Int,
        val compressedWidth: Int,
        val compressedHeight: Int,
        val wasCompressed: Boolean
    )

    suspend fun compressIfNeeded(
        context: Context,
        inputFile: File,
        jpegQuality: Int = 95
    ): CompressedResult = withContext(Dispatchers.IO) {
        val originalSize = inputFile.length()

        // Decode bounds to check dimensions & EXIF orientation
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(inputFile.absolutePath, options)
        val origW = options.outWidth
        val origH = options.outHeight

        val exifRotation = getExifOrientationDegrees(inputFile.absolutePath)

        val needsSizeReduction = originalSize > MAX_FILE_SIZE_BYTES
        val needsDimensionReduction = origW > MAX_DIMENSION || origH > MAX_DIMENSION
        val needsRotation = exifRotation != 0

        if (!needsSizeReduction && !needsDimensionReduction && !needsRotation) {
            return@withContext CompressedResult(
                file = inputFile,
                originalWidth = origW,
                originalHeight = origH,
                compressedWidth = origW,
                compressedHeight = origH,
                wasCompressed = false
            )
        }

        // Decode bitmap with calculated sample size
        var sampleSize = 1
        while ((origW / sampleSize) > MAX_DIMENSION || (origH / sampleSize) > MAX_DIMENSION) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }

        val rawBitmap = BitmapFactory.decodeFile(inputFile.absolutePath, decodeOptions)
            ?: return@withContext CompressedResult(
                file = inputFile,
                originalWidth = origW,
                originalHeight = origH,
                compressedWidth = origW,
                compressedHeight = origH,
                wasCompressed = false
            )

        // Rotate bitmap if needed
        val rotatedBitmap = if (exifRotation != 0) {
            val matrix = Matrix().apply { postRotate(exifRotation.toFloat()) }
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
        } else {
            rawBitmap
        }

        // Scale bitmap down if still exceeds MAX_DIMENSION
        val finalBitmap = if (rotatedBitmap.width > MAX_DIMENSION || rotatedBitmap.height > MAX_DIMENSION) {
            val scale = MAX_DIMENSION.toFloat() / Math.max(rotatedBitmap.width, rotatedBitmap.height)
            val newW = (rotatedBitmap.width * scale).toInt()
            val newH = (rotatedBitmap.height * scale).toInt()
            Bitmap.createScaledBitmap(rotatedBitmap, newW, newH, true)
        } else {
            rotatedBitmap
        }

        val outputFile = File(
            context.cacheDir,
            "compressed_${System.currentTimeMillis()}_${inputFile.nameWithoutExtension}.jpg"
        )

        FileOutputStream(outputFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
        }

        CompressedResult(
            file = outputFile,
            originalWidth = origW,
            originalHeight = origH,
            compressedWidth = finalBitmap.width,
            compressedHeight = finalBitmap.height,
            wasCompressed = true
        )
    }

    private fun getExifOrientationDegrees(filePath: String): Int {
        return try {
            val exif = ExifInterface(filePath)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }
}
