package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ImageSaver {

    private const val DIRECTORY_NAME = "Smart Corner"

    data class SaveResult(
        val uri: Uri?,
        val file: File?,
        val success: Boolean,
        val message: String
    )

    suspend fun saveImageToGallery(
        context: Context,
        imageBytes: ByteArray,
        format: String = "jpeg",
        filePrefix: String = "PHOTO_STUDIO"
    ): SaveResult = withContext(Dispatchers.IO) {
        try {
            val extension = if (format.lowercase().contains("png")) "png" else "jpg"
            val mimeType = if (extension == "png") "image/png" else "image/jpeg"
            val timestamp = System.currentTimeMillis()
            val fileName = "${filePrefix}_${timestamp}.${extension}"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$DIRECTORY_NAME"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return@withContext SaveResult(null, null, false, "Failed to create MediaStore entry")

                resolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(imageBytes)
                }

                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)

                // Also save a local cache file for quick app sharing
                val cacheFile = File(context.cacheDir, fileName).apply {
                    FileOutputStream(this).use { it.write(imageBytes) }
                }

                SaveResult(uri, cacheFile, true, "Saved to Pictures/$DIRECTORY_NAME/")
            } else {
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(picturesDir, DIRECTORY_NAME).apply { if (!exists()) mkdirs() }
                val targetFile = File(targetDir, fileName)

                FileOutputStream(targetFile).use { it.write(imageBytes) }

                val uri = Uri.fromFile(targetFile)

                // Notify MediaScanner
                val mediaScanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, uri)
                context.sendBroadcast(mediaScanIntent)

                SaveResult(uri, targetFile, true, "Saved to Pictures/$DIRECTORY_NAME/")
            }
        } catch (e: Exception) {
            SaveResult(null, null, false, "Error saving image: ${e.localizedMessage}")
        }
    }

    fun shareImage(context: Context, file: File) {
        try {
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share Enhanced Photo")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun saveTempImage(context: Context, bitmap: Bitmap, prefix: String = "temp"): File =
        withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            file
        }

    suspend fun saveBytesToCache(context: Context, bytes: ByteArray, prefix: String = "cached"): File =
        withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                out.write(bytes)
            }
            file
        }
}
