package com.example.utils

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.InputStream

/**
 * BitmapUtils provides memory-efficient bitmap loading with downsampling via inSampleSize.
 * Prevents high memory consumption and OutOfMemoryError (OOM) as recommended by Google Play.
 */
object BitmapUtils {

    const val DEFAULT_MAX_DIMENSION = 2048
    const val THUMBNAIL_MAX_DIMENSION = 1024

    /**
     * Calculate optimal inSampleSize based on requested max dimensions.
     */
    fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.run { outHeight to outWidth }
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    /**
     * Safely decodes a Bitmap from file path with downsampling.
     */
    fun decodeSampledBitmapFromFile(
        path: String,
        reqWidth: Int = DEFAULT_MAX_DIMENSION,
        reqHeight: Int = DEFAULT_MAX_DIMENSION
    ): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null

        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, options)

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            BitmapFactory.decodeFile(path, options)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Safely decodes a Bitmap from Uri with downsampling.
     */
    fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        reqWidth: Int = DEFAULT_MAX_DIMENSION,
        reqHeight: Int = DEFAULT_MAX_DIMENSION
    ): Bitmap? {
        return try {
            // Read bounds first
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Safely decodes a Bitmap from InputStream with downsampling.
     */
    fun decodeSampledBitmapFromStream(
        streamProvider: () -> InputStream?,
        reqWidth: Int = DEFAULT_MAX_DIMENSION,
        reqHeight: Int = DEFAULT_MAX_DIMENSION
    ): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            streamProvider()?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            streamProvider()?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Safely decodes a Bitmap from app resources with downsampling.
     */
    fun decodeSampledBitmapFromResource(
        res: Resources,
        resId: Int,
        reqWidth: Int = THUMBNAIL_MAX_DIMENSION,
        reqHeight: Int = THUMBNAIL_MAX_DIMENSION
    ): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeResource(res, resId, options)

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            BitmapFactory.decodeResource(res, resId, options)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Safely decodes a Bitmap from byte array with downsampling.
     */
    fun decodeSampledBitmapFromByteArray(
        data: ByteArray,
        offset: Int = 0,
        length: Int = data.size,
        reqWidth: Int = DEFAULT_MAX_DIMENSION,
        reqHeight: Int = DEFAULT_MAX_DIMENSION
    ): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(data, offset, length, options)

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            BitmapFactory.decodeByteArray(data, offset, length, options)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
