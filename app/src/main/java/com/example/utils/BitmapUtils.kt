package com.example.utils

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.InputStream

/**
 * BitmapUtils provides memory-efficient bitmap loading with downsampling via inSampleSize
 * and safe OutOfMemoryError recovery + EXIF orientation normalization.
 */
object BitmapUtils {

    const val DEFAULT_MAX_DIMENSION = 2048
    const val THUMBNAIL_MAX_DIMENSION = 1024

    /**
     * Calculate optimal power-of-2 inSampleSize so neither dimension exceeds the requested max.
     */
    fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        if (height <= 0 || width <= 0) return 1

        var inSampleSize = 1
        while ((height / inSampleSize) > reqHeight || (width / inSampleSize) > reqWidth) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    /**
     * Safely decodes a Bitmap from file path with downsampling and OOM fallback.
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

            try {
                BitmapFactory.decodeFile(path, options)
            } catch (_: OutOfMemoryError) {
                options.inSampleSize *= 2
                BitmapFactory.decodeFile(path, options)
            }
        } catch (t: Throwable) {
            t.printStackTrace()
            null
        }
    }

    /**
     * Safely decodes a Bitmap from Uri with downsampling, OOM fallback, and optional EXIF orientation fix.
     */
    fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        reqWidth: Int = DEFAULT_MAX_DIMENSION,
        reqHeight: Int = DEFAULT_MAX_DIMENSION,
        applyExif: Boolean = false
    ): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            var decoded = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
            } catch (_: OutOfMemoryError) {
                options.inSampleSize *= 2
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
            } ?: return null

            if (applyExif) {
                decoded = applyExifOrientation(context, uri, decoded)
            }
            decoded
        } catch (t: Throwable) {
            t.printStackTrace()
            null
        }
    }

    /**
     * Applies EXIF orientation transform safely without leaking or crashing on OOM.
     */
    fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> return bitmap
            }

            val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (oriented != bitmap && !bitmap.isRecycled) {
                bitmap.recycle()
            }
            oriented
        } catch (_: Throwable) {
            bitmap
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

            try {
                streamProvider()?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
            } catch (_: OutOfMemoryError) {
                options.inSampleSize *= 2
                streamProvider()?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
            }
        } catch (t: Throwable) {
            t.printStackTrace()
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

            try {
                BitmapFactory.decodeResource(res, resId, options)
            } catch (_: OutOfMemoryError) {
                options.inSampleSize *= 2
                BitmapFactory.decodeResource(res, resId, options)
            }
        } catch (t: Throwable) {
            t.printStackTrace()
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

            try {
                BitmapFactory.decodeByteArray(data, offset, length, options)
            } catch (_: OutOfMemoryError) {
                options.inSampleSize *= 2
                BitmapFactory.decodeByteArray(data, offset, length, options)
            }
        } catch (t: Throwable) {
            t.printStackTrace()
            null
        }
    }
}
