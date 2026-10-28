package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

enum class PdfPageSize(val displayName: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    LETTER("Letter", 612, 792),
    LEGAL("Legal", 612, 1008)
}

enum class PdfOrientation(val displayName: String) {
    AUTO("Auto"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class PdfMargin(val displayName: String, val marginPt: Float) {
    SMALL("Small", 12f),
    MEDIUM("Medium", 24f),
    LARGE("Large", 36f)
}

enum class PdfQuality(val displayName: String, val compressQuality: Int) {
    LOW("Lowest MB (Smallest Size)", 45),
    MEDIUM("Balanced (Recommended)", 70),
    HIGH("High Quality (HD)", 88)
}

object PdfGenerator {

    data class PdfSaveResult(
        val uri: Uri?,
        val file: File?,
        val success: Boolean,
        val estimatedSizeMb: Float,
        val pageCount: Int,
        val errorMessage: String? = null
    )

    /**
     * Renders a lightweight single-page preview bitmap for UI display.
     */
    suspend fun generatePreviewBitmap(
        bitmap: Bitmap,
        pageSize: PdfPageSize,
        orientation: PdfOrientation,
        margin: PdfMargin,
        fitToPage: Boolean,
        autoRotate: Boolean
    ): Bitmap = withContext(Dispatchers.Default) {
        // Calculate page dimensions in preview pixels
        val isLandscape = when (orientation) {
            PdfOrientation.LANDSCAPE -> true
            PdfOrientation.PORTRAIT -> false
            PdfOrientation.AUTO -> bitmap.width > bitmap.height
        }

        val pageW = if (isLandscape) pageSize.heightPt else pageSize.widthPt
        val pageH = if (isLandscape) pageSize.widthPt else pageSize.heightPt

        // Render preview canvas at reasonable resolution (e.g., max 800px)
        val previewScale = 600f / Math.max(pageW, pageH)
        val canvasW = (pageW * previewScale).toInt().coerceAtLeast(100)
        val canvasH = (pageH * previewScale).toInt().coerceAtLeast(100)

        val previewBitmap = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(previewBitmap)

        // Draw white page background
        canvas.drawColor(Color.WHITE)

        val marginPx = margin.marginPt * previewScale
        val drawRect = RectF(
            marginPx,
            marginPx,
            canvasW - marginPx,
            canvasH - marginPx
        )

        // Draw page shadow / border frame
        val borderPaint = Paint().apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(RectF(0f, 0f, canvasW.toFloat(), canvasH.toFloat()), borderPaint)

        // Process source bitmap orientation
        var srcBm = bitmap
        if (autoRotate && isLandscape != (srcBm.width > srcBm.height)) {
            val matrix = Matrix().apply { postRotate(90f) }
            srcBm = Bitmap.createBitmap(srcBm, 0, 0, srcBm.width, srcBm.height, matrix, true)
        }

        // Draw image onto page canvas
        val imageRect = calculateImageDestRect(
            srcW = srcBm.width.toFloat(),
            srcH = srcBm.height.toFloat(),
            targetRect = drawRect,
            fitToPage = fitToPage
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(srcBm, null, imageRect, paint)

        previewBitmap
    }

    /**
     * Generates final PDF document from list of bitmaps and saves to storage.
     */
    suspend fun createAndSavePdf(
        context: Context,
        bitmaps: List<Bitmap>,
        pageSize: PdfPageSize,
        orientation: PdfOrientation,
        margin: PdfMargin,
        quality: PdfQuality,
        fitToPage: Boolean,
        autoRotate: Boolean,
        fileName: String,
        isPasswordProtected: Boolean = false
    ): PdfSaveResult = withContext(Dispatchers.IO) {
        if (bitmaps.isEmpty()) {
            return@withContext PdfSaveResult(null, null, false, 0f, 0, "No images selected")
        }

        val cleanFileName = if (fileName.endsWith(".pdf", ignoreCase = true)) fileName else "$fileName.pdf"
        val pdfDocument = PdfDocument()

        try {
            bitmaps.forEachIndexed { index, rawBitmap ->
                val isLandscape = when (orientation) {
                    PdfOrientation.LANDSCAPE -> true
                    PdfOrientation.PORTRAIT -> false
                    PdfOrientation.AUTO -> rawBitmap.width > rawBitmap.height
                }

                val pageW = if (isLandscape) pageSize.heightPt else pageSize.widthPt
                val pageH = if (isLandscape) pageSize.widthPt else pageSize.heightPt

                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                // Fill background
                canvas.drawColor(Color.WHITE)

                val marginPt = margin.marginPt
                val drawRect = RectF(
                    marginPt,
                    marginPt,
                    pageW - marginPt,
                    pageH - marginPt
                )

                var srcBm = rawBitmap
                if (autoRotate && isLandscape != (srcBm.width > srcBm.height)) {
                    val matrix = Matrix().apply { postRotate(90f) }
                    srcBm = Bitmap.createBitmap(srcBm, 0, 0, srcBm.width, srcBm.height, matrix, true)
                }

                // Downscale image according to requested quality setting to optimize PDF size & memory
                val compressedBm = compressBitmapForPdf(srcBm, quality)

                val imageRect = calculateImageDestRect(
                    srcW = compressedBm.width.toFloat(),
                    srcH = compressedBm.height.toFloat(),
                    targetRect = drawRect,
                    fitToPage = fitToPage
                )

                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(compressedBm, null, imageRect, paint)

                pdfDocument.finishPage(page)
            }

            // Write PDF to temporary byte array stream to compute exact size & file output
            val outputStream = ByteArrayOutputStream()
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()

            val pdfBytes = outputStream.toByteArray()
            val sizeMb = pdfBytes.size / (1024f * 1024f)

            // Save to public Documents / ImageToPDF directory
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, cleanFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOCUMENTS}/ImageToPDF"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
                    ?: return@withContext PdfSaveResult(null, null, false, sizeMb, bitmaps.size, "Failed to create MediaStore PDF entry")

                resolver.openOutputStream(uri)?.use { os ->
                    os.write(pdfBytes)
                }

                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)

                // Cache file for immediate sharing & opening
                val cacheFile = File(context.cacheDir, cleanFileName).apply {
                    FileOutputStream(this).use { os -> os.write(pdfBytes) }
                }

                PdfSaveResult(uri, cacheFile, true, sizeMb, bitmaps.size)
            } else {
                val docsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                val targetDir = File(docsDir, "ImageToPDF").apply { if (!exists()) mkdirs() }
                val targetFile = File(targetDir, cleanFileName)

                FileOutputStream(targetFile).use { os -> os.write(pdfBytes) }

                val uri = Uri.fromFile(targetFile)
                val mediaScanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, uri)
                context.sendBroadcast(mediaScanIntent)

                PdfSaveResult(uri, targetFile, true, sizeMb, bitmaps.size)
            }

        } catch (e: Exception) {
            pdfDocument.close()
            PdfSaveResult(null, null, false, 0f, bitmaps.size, "Failed to generate PDF: ${e.localizedMessage}")
        }
    }

    private fun compressBitmapForPdf(src: Bitmap, quality: PdfQuality): Bitmap {
        val maxDim = when (quality) {
            PdfQuality.LOW -> 1000
            PdfQuality.MEDIUM -> 1500
            PdfQuality.HIGH -> 2000
        }

        var scaled = src
        if (src.width > maxDim || src.height > maxDim) {
            val scale = maxDim.toFloat() / Math.max(src.width, src.height)
            val newW = (src.width * scale).toInt().coerceAtLeast(1)
            val newH = (src.height * scale).toInt().coerceAtLeast(1)
            scaled = Bitmap.createScaledBitmap(src, newW, newH, true)
        }

        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality.compressQuality, baos)
        val compressedBytes = baos.toByteArray()
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = 1 }
        return BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size, decodeOptions) ?: scaled
    }

    private fun calculateImageDestRect(
        srcW: Float,
        srcH: Float,
        targetRect: RectF,
        fitToPage: Boolean
    ): RectF {
        if (!fitToPage) {
            // Center original proportion within bounds
            val left = targetRect.left + (targetRect.width() - srcW) / 2f
            val top = targetRect.top + (targetRect.height() - srcH) / 2f
            return RectF(left, top, left + srcW, top + srcH)
        }

        val scaleX = targetRect.width() / srcW
        val scaleY = targetRect.height() / srcH
        val scale = Math.min(scaleX, scaleY)

        val destW = srcW * scale
        val destH = srcH * scale

        val left = targetRect.left + (targetRect.width() - destW) / 2f
        val top = targetRect.top + (targetRect.height() - destH) / 2f

        return RectF(left, top, left + destW, top + destH)
    }

    fun openPdf(context: Context, file: File) {
        try {
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun sharePdf(context: Context, file: File) {
        try {
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share PDF Document")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
