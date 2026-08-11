package com.example.data.analyzer

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

class ImageAnalyzer(private val context: Context) {

    suspend fun analyzeImage(file: File): ImageCategory = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            return@withContext ImageCategory.NORMAL_PHOTO
        }

        try {
            val inputImage = InputImage.fromFilePath(context, Uri.fromFile(file))

            // 1. Check for Faces using ML Kit Face Detection
            val faceOptions = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .build()
            val faceDetector = FaceDetection.getClient(faceOptions)

            val detectedFaces = suspendCancellableCoroutine { cont ->
                faceDetector.process(inputImage)
                    .addOnSuccessListener { faces ->
                        if (cont.isActive) cont.resume(faces)
                    }
                    .addOnFailureListener { e ->
                        Log.e("ImageAnalyzer", "Face detection failed", e)
                        if (cont.isActive) cont.resume(emptyList())
                    }
            }
            faceDetector.close()

            if (detectedFaces.isNotEmpty()) {
                Log.d("ImageAnalyzer", "Detected ${detectedFaces.size} face(s) -> FACE")
                return@withContext ImageCategory.FACE
            }

            // 2. Check for Document / Text using ML Kit Text Recognition
            val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val visionText = suspendCancellableCoroutine { cont ->
                textRecognizer.process(inputImage)
                    .addOnSuccessListener { text ->
                        if (cont.isActive) cont.resume(text)
                    }
                    .addOnFailureListener { e ->
                        Log.e("ImageAnalyzer", "Text recognition failed", e)
                        if (cont.isActive) cont.resume(null)
                    }
            }
            textRecognizer.close()

            if (visionText != null) {
                val blocks = visionText.textBlocks
                val totalLines = blocks.sumOf { it.lines.size }
                val totalChars = visionText.text.length

                Log.d("ImageAnalyzer", "Text analysis: blocks=${blocks.size}, lines=$totalLines, chars=$totalChars")

                // Document heuristic: 3+ text blocks, or 5+ lines, or 40+ characters
                if (blocks.size >= 3 || totalLines >= 5 || totalChars >= 40) {
                    Log.d("ImageAnalyzer", "Classified as DOCUMENT")
                    return@withContext ImageCategory.DOCUMENT
                }
            }

            // 3. Fallback to NORMAL_PHOTO
            Log.d("ImageAnalyzer", "No faces or documents detected -> NORMAL_PHOTO")
            ImageCategory.NORMAL_PHOTO

        } catch (e: Exception) {
            Log.e("ImageAnalyzer", "Error analyzing image", e)
            ImageCategory.NORMAL_PHOTO
        }
    }
}
