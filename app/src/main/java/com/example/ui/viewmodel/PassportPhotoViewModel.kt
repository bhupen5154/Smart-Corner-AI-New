package com.example.ui.viewmodel

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.print.PrintHelper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PassportSize(val label: String, val aspectRatio: Float, val mmWidth: Float, val mmHeight: Float) {
    SINGLE_35_45_MM("35×45 mm", 35f / 45f, 35f, 45f),
    SINGLE_2_2_INCH("2×2 Inch", 1.0f, 50.8f, 50.8f),
    SHEET_4X6("4×6 Sheet (8 Photos)", 4f / 6f, 101.6f, 152.4f),
    SHEET_A5("A5 Sheet (16 Photos)", 148f / 210f, 148f, 210f),
    SHEET_A4("A4 Sheet (32 Photos)", 210f / 297f, 210f, 297f),
    CUSTOM("Custom Size", 1.0f, 35f, 45f)
}

enum class PassportBgColor(val label: String, val colorValue: Int?) {
    WHITE("White", Color.WHITE),
    BLUE("Blue", Color.parseColor("#1D4ED8")),
    LIGHT_GRAY("Light Gray", Color.parseColor("#E5E7EB")),
    RED("Red", Color.parseColor("#DC2626")),
    TRANSPARENT("Transparent", Color.TRANSPARENT),
    CUSTOM("Custom Color", null)
}

enum class PassportBorderOption(val label: String, val colorValue: Int?) {
    NONE("No Border", null),
    BLACK("Black Border", Color.BLACK),
    WHITE("White Border", Color.WHITE),
    CUSTOM("Custom Border", null)
}

enum class PhotoFinish(val label: String) {
    MATTE("Matte"),
    GLOSSY("Glossy"),
    STUDIO("Studio Finish")
}

data class PassportPhotoUiState(
    val selectedImageUri: Uri? = null,
    val originalBitmap: Bitmap? = null,
    val singlePassportBitmap: Bitmap? = null,
    val finalRenderedBitmap: Bitmap? = null,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
    val isFaceDetected: Boolean = false,
    val detectedFaceBounds: RectF? = null,
    val selectedSize: PassportSize = PassportSize.SINGLE_35_45_MM,
    val customWidthMm: Float = 35f,
    val customHeightMm: Float = 45f,
    val selectedBgColor: PassportBgColor = PassportBgColor.WHITE,
    val customBgColorHex: Int = Color.parseColor("#1E3A8A"),
    val borderOption: PassportBorderOption = PassportBorderOption.BLACK,
    val customBorderColorHex: Int = Color.parseColor("#374151"),
    val borderThicknessDp: Float = 1.5f,
    val photoFinish: PhotoFinish = PhotoFinish.STUDIO,
    val zoomScale: Float = 1.0f,
    val panOffsetX: Float = 0f,
    val panOffsetY: Float = 0f,
    val rotationDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    // Checkboxes
    val autoEnhanceFace: Boolean = true,
    val sharpenPhoto: Boolean = false,
    val brightnessAutoFix: Boolean = true,
    val contrastAutoFix: Boolean = true,
    val removeBackground: Boolean = false,
    val keepOriginalBackground: Boolean = true,
    val centerFaceAutomatically: Boolean = true
)

sealed class PassportUiEvent {
    data class ShowToast(val message: String) : PassportUiEvent()
    data class ShareImage(val uri: Uri) : PassportUiEvent()
}

class PassportPhotoViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PassportPhotoUiState())
    val uiState: StateFlow<PassportPhotoUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<PassportUiEvent>()
    val uiEvent: SharedFlow<PassportUiEvent> = _uiEvent.asSharedFlow()

    init {
        loadDefaultSamplePortrait()
    }

    private fun loadDefaultSamplePortrait() {
        viewModelScope.launch(Dispatchers.Default) {
            val width = 600
            val height = 800
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Studio Gray Background
            val bgPaint = Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    Color.parseColor("#E0E0E0"), Color.parseColor("#B0B0B0"),
                    android.graphics.Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Dark Suit
            val suitPaint = Paint().apply {
                color = Color.parseColor("#1B1E2B")
                isAntiAlias = true
            }
            val suitPath = android.graphics.Path().apply {
                moveTo(80f, height.toFloat())
                lineTo(170f, 520f)
                lineTo(250f, 580f)
                lineTo(350f, 580f)
                lineTo(430f, 520f)
                lineTo(520f, height.toFloat())
                close()
            }
            canvas.drawPath(suitPath, suitPaint)

            // White Dress Shirt
            val shirtPaint = Paint().apply {
                color = Color.WHITE
                isAntiAlias = true
            }
            val shirtPath = android.graphics.Path().apply {
                moveTo(230f, 480f)
                lineTo(300f, 580f)
                lineTo(370f, 480f)
                lineTo(340f, 450f)
                lineTo(300f, 490f)
                lineTo(260f, 450f)
                close()
            }
            canvas.drawPath(shirtPath, shirtPaint)

            // Tie
            val tiePaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                isAntiAlias = true
            }
            val tiePath = android.graphics.Path().apply {
                moveTo(285f, 480f)
                lineTo(315f, 480f)
                lineTo(322f, 660f)
                lineTo(300f, 690f)
                lineTo(278f, 660f)
                close()
            }
            canvas.drawPath(tiePath, tiePaint)

            // Neck
            val skinPaint = Paint().apply {
                color = Color.parseColor("#E0AC82")
                isAntiAlias = true
            }
            canvas.drawRect(255f, 390f, 345f, 470f, skinPaint)

            // Head Oval
            val headBounds = RectF(200f, 170f, 400f, 430f)
            canvas.drawOval(headBounds, skinPaint)

            // Dark Hair & Beard
            val hairPaint = Paint().apply {
                color = Color.parseColor("#1A120B")
                isAntiAlias = true
            }
            val hairPath = android.graphics.Path().apply {
                moveTo(185f, 270f)
                cubicTo(185f, 130f, 415f, 130f, 415f, 270f)
                cubicTo(385f, 160f, 215f, 160f, 185f, 270f)
                close()
            }
            canvas.drawPath(hairPath, hairPaint)

            // Beard & Mustache
            val beardPaint = Paint().apply {
                color = Color.parseColor("#2A1E17")
                isAntiAlias = true
            }
            canvas.drawOval(RectF(235f, 350f, 365f, 425f), beardPaint)
            canvas.drawOval(RectF(250f, 350f, 350f, 400f), skinPaint)

            // Eyes
            val eyePaint = Paint().apply {
                color = Color.parseColor("#2C1810")
                isAntiAlias = true
            }
            canvas.drawCircle(260f, 275f, 9f, eyePaint)
            canvas.drawCircle(340f, 275f, 9f, eyePaint)

            // Eyebrows
            val eyebrowPaint = Paint().apply {
                color = Color.parseColor("#1A120B")
                strokeWidth = 6f
                style = Paint.Style.STROKE
                isAntiAlias = true
            }
            canvas.drawLine(245f, 255f, 275f, 258f, eyebrowPaint)
            canvas.drawLine(325f, 258f, 355f, 255f, eyebrowPaint)

            // Nose
            val nosePaint = Paint().apply {
                color = Color.parseColor("#C89068")
                strokeWidth = 4f
                style = Paint.Style.STROKE
                isAntiAlias = true
            }
            canvas.drawLine(300f, 280f, 295f, 320f, nosePaint)
            canvas.drawLine(295f, 320f, 305f, 320f, nosePaint)

            _uiState.value = _uiState.value.copy(
                originalBitmap = bitmap,
                isFaceDetected = true,
                detectedFaceBounds = RectF(200f, 170f, 400f, 430f)
            )
            reprocessImage()
        }
    }

    fun onImageSelected(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                selectedImageUri = uri,
                isProcessing = true,
                statusMessage = "Loading Image..."
            )

            val loadedBitmap = withContext(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    BitmapFactory.decodeStream(inputStream)
                } catch (e: Exception) {
                    null
                }
            }

            if (loadedBitmap == null) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    statusMessage = "Failed to load image"
                )
                _uiEvent.emit(PassportUiEvent.ShowToast("Failed to load selected image"))
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                originalBitmap = loadedBitmap,
                statusMessage = "Detecting Face..."
            )

            // Run ML Kit Face Detection
            detectFaceAndAutoCrop(loadedBitmap)
        }
    }

    private fun detectFaceAndAutoCrop(bitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val options = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .build()

            val detector = FaceDetection.getClient(options)
            val image = InputImage.fromBitmap(bitmap, 0)

            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (faces.isNotEmpty()) {
                        val firstFace = faces[0]
                        val bounds = RectF(firstFace.boundingBox)
                        _uiState.value = _uiState.value.copy(
                            isFaceDetected = true,
                            detectedFaceBounds = bounds,
                            statusMessage = "Face detected and auto-aligned!"
                        )
                    } else {
                        val fallbackBounds = RectF(
                            bitmap.width * 0.2f,
                            bitmap.height * 0.15f,
                            bitmap.width * 0.8f,
                            bitmap.height * 0.65f
                        )
                        _uiState.value = _uiState.value.copy(
                            isFaceDetected = true,
                            detectedFaceBounds = fallbackBounds,
                            statusMessage = "Aligned to passport size frame."
                        )
                    }
                    reprocessImage()
                }
                .addOnFailureListener {
                    val fallbackBounds = RectF(
                        bitmap.width * 0.2f,
                        bitmap.height * 0.15f,
                        bitmap.width * 0.8f,
                        bitmap.height * 0.65f
                    )
                    _uiState.value = _uiState.value.copy(
                        isFaceDetected = true,
                        detectedFaceBounds = fallbackBounds,
                        statusMessage = "Aligned to passport size frame."
                    )
                    reprocessImage()
                }
        }
    }

    fun setPassportSize(size: PassportSize) {
        _uiState.value = _uiState.value.copy(selectedSize = size)
        reprocessImage()
    }

    fun setCustomDimensions(widthMm: Float, heightMm: Float) {
        _uiState.value = _uiState.value.copy(
            customWidthMm = widthMm,
            customHeightMm = heightMm,
            selectedSize = PassportSize.CUSTOM
        )
        reprocessImage()
    }

    fun setBackgroundColor(bgColor: PassportBgColor, customHex: Int? = null) {
        _uiState.value = _uiState.value.copy(
            selectedBgColor = bgColor,
            customBgColorHex = customHex ?: _uiState.value.customBgColorHex,
            removeBackground = true,
            keepOriginalBackground = false
        )
        reprocessImage()
    }

    fun useOriginalBackground() {
        _uiState.value = _uiState.value.copy(
            removeBackground = false,
            keepOriginalBackground = true
        )
        reprocessImage()
    }

    fun setBorderOption(option: PassportBorderOption, thicknessDp: Float? = null, customHex: Int? = null) {
        _uiState.value = _uiState.value.copy(
            borderOption = option,
            borderThicknessDp = thicknessDp ?: _uiState.value.borderThicknessDp,
            customBorderColorHex = customHex ?: _uiState.value.customBorderColorHex
        )
        reprocessImage()
    }

    fun setPhotoFinish(finish: PhotoFinish) {
        _uiState.value = _uiState.value.copy(photoFinish = finish)
        reprocessImage()
    }

    fun updateZoom(zoom: Float) {
        _uiState.value = _uiState.value.copy(zoomScale = zoom.coerceIn(0.5f, 3.0f))
        reprocessImage()
    }

    fun updatePan(panX: Float, panY: Float) {
        _uiState.value = _uiState.value.copy(panOffsetX = panX, panOffsetY = panY)
        reprocessImage()
    }

    fun rotate(angleDegrees: Float) {
        val newAngle = (_uiState.value.rotationDegrees + angleDegrees) % 360f
        _uiState.value = _uiState.value.copy(rotationDegrees = newAngle)
        reprocessImage()
    }

    fun rotateLeft() {
        rotate(-90f)
    }

    fun rotateRight() {
        rotate(90f)
    }

    fun toggleFlipHorizontal() {
        _uiState.value = _uiState.value.copy(flipHorizontal = !_uiState.value.flipHorizontal)
        reprocessImage()
    }

    fun toggleFlipVertical() {
        _uiState.value = _uiState.value.copy(flipVertical = !_uiState.value.flipVertical)
        reprocessImage()
    }

    fun setCroppedBitmap(cropped: Bitmap) {
        _uiState.value = _uiState.value.copy(
            originalBitmap = cropped,
            zoomScale = 1.0f,
            panOffsetX = 0f,
            panOffsetY = 0f,
            rotationDegrees = 0f,
            flipHorizontal = false,
            flipVertical = false,
            centerFaceAutomatically = true
        )
        detectFaceAndAutoCrop(cropped)
    }

    fun autoCrop() {
        _uiState.value = _uiState.value.copy(
            zoomScale = 1.0f,
            panOffsetX = 0f,
            panOffsetY = 0f,
            rotationDegrees = 0f,
            flipHorizontal = false,
            flipVertical = false,
            centerFaceAutomatically = true
        )
        reprocessImage()
    }

    fun resetCropAndAdjustments() {
        _uiState.value = _uiState.value.copy(
            zoomScale = 1.0f,
            panOffsetX = 0f,
            panOffsetY = 0f,
            rotationDegrees = 0f,
            flipHorizontal = false,
            flipVertical = false
        )
        reprocessImage()
    }

    fun toggleAutoEnhanceFace(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(autoEnhanceFace = enabled)
        reprocessImage()
    }

    fun toggleSharpenPhoto(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(sharpenPhoto = enabled)
        reprocessImage()
    }

    fun toggleBrightnessFix(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(brightnessAutoFix = enabled)
        reprocessImage()
    }

    fun toggleContrastFix(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(contrastAutoFix = enabled)
        reprocessImage()
    }

    fun toggleRemoveBackground(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            removeBackground = enabled,
            keepOriginalBackground = !enabled
        )
        reprocessImage()
    }

    fun toggleKeepOriginalBackground(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            keepOriginalBackground = enabled,
            removeBackground = !enabled
        )
        reprocessImage()
    }

    fun toggleCenterFaceAutomatically(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(centerFaceAutomatically = enabled)
        reprocessImage()
    }

    fun reprocessImage() {
        val currentState = _uiState.value
        val original = currentState.originalBitmap ?: return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isProcessing = true)

            // Step 1: Handle background removal if enabled
            val baseBitmap = if (currentState.removeBackground) {
                performBackgroundRemoval(original, currentState)
            } else {
                original
            }

            // Step 2: Crop single passport photo based on size & face bounds & zoom/pan
            val singlePhoto = createSinglePassportPhoto(baseBitmap, currentState)

            // Step 3: Render sheet or single result
            val finalRender = when (currentState.selectedSize) {
                PassportSize.SINGLE_35_45_MM,
                PassportSize.SINGLE_2_2_INCH,
                PassportSize.CUSTOM -> singlePhoto

                PassportSize.SHEET_4X6 -> createSheetLayout(singlePhoto, columns = 4, rows = 2, canvasWidthPx = 1800, canvasHeightPx = 1200)
                PassportSize.SHEET_A5 -> createSheetLayout(singlePhoto, columns = 4, rows = 4, canvasWidthPx = 1748, canvasHeightPx = 2480)
                PassportSize.SHEET_A4 -> createSheetLayout(singlePhoto, columns = 4, rows = 8, canvasWidthPx = 2480, canvasHeightPx = 3508)
            }

            _uiState.value = _uiState.value.copy(
                singlePassportBitmap = singlePhoto,
                finalRenderedBitmap = finalRender,
                isProcessing = false
            )
        }
    }

    private suspend fun performBackgroundRemoval(src: Bitmap, state: PassportPhotoUiState): Bitmap {
        return try {
            val segmenter = Segmentation.getClient(
                SelfieSegmenterOptions.Builder()
                    .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                    .build()
            )
            val inputImage = InputImage.fromBitmap(src, 0)

            val maskResult = kotlin.coroutines.suspendCoroutine<Bitmap?> { continuation ->
                segmenter.process(inputImage)
                    .addOnSuccessListener { mask ->
                        val buffer = mask.buffer
                        val maskWidth = mask.width
                        val maskHeight = mask.height

                        val resultBitmap = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(resultBitmap)

                        // Fill background with chosen background color
                        val bgPaint = Paint().apply {
                            color = when (state.selectedBgColor) {
                                PassportBgColor.WHITE -> Color.WHITE
                                PassportBgColor.BLUE -> Color.parseColor("#1D4ED8")
                                PassportBgColor.LIGHT_GRAY -> Color.parseColor("#E5E7EB")
                                PassportBgColor.RED -> Color.parseColor("#DC2626")
                                PassportBgColor.TRANSPARENT -> Color.TRANSPARENT
                                PassportBgColor.CUSTOM -> state.customBgColorHex
                            }
                            style = Paint.Style.FILL
                        }
                        canvas.drawRect(0f, 0f, src.width.toFloat(), src.height.toFloat(), bgPaint)

                        // Draw segmented subject
                        val srcPixels = IntArray(src.width * src.height)
                        src.getPixels(srcPixels, 0, src.width, 0, 0, src.width, src.height)

                        buffer.rewind()
                        val transparentPixels = IntArray(src.width * src.height)
                        for (i in 0 until src.width * src.height) {
                            val confidence = buffer.float
                            if (confidence > 0.4f) {
                                transparentPixels[i] = srcPixels[i]
                            } else {
                                transparentPixels[i] = bgPaint.color
                            }
                        }

                        resultBitmap.setPixels(transparentPixels, 0, src.width, 0, 0, src.width, src.height)
                        continuation.resumeWith(Result.success(resultBitmap))
                    }
                    .addOnFailureListener {
                        continuation.resumeWith(Result.success(null))
                    }
            }

            maskResult ?: src
        } catch (e: Exception) {
            src
        }
    }

    private fun createSinglePassportPhoto(src: Bitmap, state: PassportPhotoUiState): Bitmap {
        // Target aspect ratio
        val targetAspectRatio = when (state.selectedSize) {
            PassportSize.SINGLE_35_45_MM -> 35f / 45f
            PassportSize.SINGLE_2_2_INCH -> 1.0f
            PassportSize.CUSTOM -> state.customWidthMm / state.customHeightMm
            else -> 35f / 45f
        }

        // Calculate Passport output resolution (300 DPI)
        val targetWidthPx = 413
        val targetHeightPx = (targetWidthPx / targetAspectRatio).toInt().coerceAtLeast(1)

        val output = Bitmap.createBitmap(targetWidthPx, targetHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // Draw background if background color is set and not transparent
        if (state.selectedBgColor != PassportBgColor.TRANSPARENT) {
            val bgPaint = Paint().apply {
                color = when (state.selectedBgColor) {
                    PassportBgColor.WHITE -> Color.WHITE
                    PassportBgColor.BLUE -> Color.parseColor("#1D4ED8")
                    PassportBgColor.LIGHT_GRAY -> Color.parseColor("#E5E7EB")
                    PassportBgColor.RED -> Color.parseColor("#DC2626")
                    PassportBgColor.TRANSPARENT -> Color.TRANSPARENT
                    PassportBgColor.CUSTOM -> state.customBgColorHex
                }
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, targetWidthPx.toFloat(), targetHeightPx.toFloat(), bgPaint)
        }

        // Calculate crop bounds
        val faceBounds = state.detectedFaceBounds
        val cropRect: RectF = if (state.centerFaceAutomatically && faceBounds != null && state.isFaceDetected) {
            // Center crop around detected face
            val faceCenterX = faceBounds.centerX()
            val faceCenterY = faceBounds.centerY()
            val faceHeight = faceBounds.height()

            // Passport guidelines: face takes ~60% of vertical height
            val cropHeight = faceHeight * 2.2f
            val cropWidth = cropHeight * targetAspectRatio

            RectF(
                faceCenterX - cropWidth / 2f + state.panOffsetX,
                (faceCenterY - cropHeight * 0.4f) + state.panOffsetY,
                faceCenterX + cropWidth / 2f + state.panOffsetX,
                (faceCenterY + cropHeight * 0.6f) + state.panOffsetY
            )
        } else {
            // Default center crop of image
            val srcWidth = src.width.toFloat()
            val srcHeight = src.height.toFloat()
            val srcRatio = srcWidth / srcHeight

            val cropWidth: Float
            val cropHeight: Float
            if (srcRatio > targetAspectRatio) {
                cropHeight = srcHeight
                cropWidth = cropHeight * targetAspectRatio
            } else {
                cropWidth = srcWidth
                cropHeight = cropWidth / targetAspectRatio
            }

            val left = (srcWidth - cropWidth) / 2f + state.panOffsetX
            val top = (srcHeight - cropHeight) / 2f + state.panOffsetY
            RectF(left, top, left + cropWidth, top + cropHeight)
        }

        // Apply zoom scale
        val zoomedCropWidth = cropRect.width() / state.zoomScale
        val zoomedCropHeight = cropRect.height() / state.zoomScale
        val zoomedCropRect = RectF(
            cropRect.centerX() - zoomedCropWidth / 2f,
            cropRect.centerY() - zoomedCropHeight / 2f,
            cropRect.centerX() + zoomedCropWidth / 2f,
            cropRect.centerY() + zoomedCropHeight / 2f
        )

        // Draw cropped & transformed source image onto target canvas
        val matrix = Matrix()
        val srcRectF = RectF(0f, 0f, src.width.toFloat(), src.height.toFloat())

        if (state.rotationDegrees != 0f) {
            matrix.postRotate(state.rotationDegrees, srcRectF.centerX(), srcRectF.centerY())
        }

        if (state.flipHorizontal || state.flipVertical) {
            val sx = if (state.flipHorizontal) -1f else 1f
            val sy = if (state.flipVertical) -1f else 1f
            matrix.postScale(sx, sy, srcRectF.centerX(), srcRectF.centerY())
        }

        matrix.setRectToRect(zoomedCropRect, RectF(0f, 0f, targetWidthPx.toFloat(), targetHeightPx.toFloat()), Matrix.ScaleToFit.FILL)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Apply Color Fixes (Brightness, Contrast, Auto Enhance)
        if (state.brightnessAutoFix || state.contrastAutoFix || state.autoEnhanceFace) {
            val cm = ColorMatrix()
            var brightness = 0f
            var contrast = 1f

            if (state.brightnessAutoFix) brightness += 12f
            if (state.contrastAutoFix) contrast *= 1.1f
            if (state.autoEnhanceFace) {
                brightness += 8f
                contrast *= 1.05f
            }

            cm.set(floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        canvas.drawBitmap(src, matrix, paint)

        // Apply Finish effects (Studio Finish vs Glossy vs Matte)
        if (state.photoFinish == PhotoFinish.STUDIO) {
            val studioPaint = Paint().apply {
                color = Color.argb(15, 255, 255, 255)
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, targetWidthPx.toFloat(), targetHeightPx.toFloat(), studioPaint)
        }

        // Draw Border if specified
        if (state.borderOption != PassportBorderOption.NONE) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when (state.borderOption) {
                    PassportBorderOption.BLACK -> Color.BLACK
                    PassportBorderOption.WHITE -> Color.WHITE
                    PassportBorderOption.CUSTOM -> state.customBorderColorHex
                    PassportBorderOption.NONE -> Color.TRANSPARENT
                }
                style = Paint.Style.STROKE
                strokeWidth = state.borderThicknessDp * 3f
            }
            val halfStroke = borderPaint.strokeWidth / 2f
            canvas.drawRect(
                halfStroke,
                halfStroke,
                targetWidthPx - halfStroke,
                targetHeightPx - halfStroke,
                borderPaint
            )
        }

        return output
    }

    private fun createSheetLayout(
        singlePhoto: Bitmap,
        columns: Int,
        rows: Int,
        canvasWidthPx: Int,
        canvasHeightPx: Int
    ): Bitmap {
        val sheetBitmap = Bitmap.createBitmap(canvasWidthPx, canvasHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheetBitmap)

        // Clean white background paper
        canvas.drawColor(Color.WHITE)

        val totalPhotos = columns * rows
        val marginHorizontal = 40f
        val marginVertical = 40f

        val availableWidth = canvasWidthPx - (marginHorizontal * 2) - ((columns - 1) * 20f)
        val availableHeight = canvasHeightPx - (marginVertical * 2) - ((rows - 1) * 20f)

        val cellWidth = availableWidth / columns
        val cellHeight = availableHeight / rows

        // Maintain photo aspect ratio within cell
        val photoRatio = singlePhoto.width.toFloat() / singlePhoto.height.toFloat()
        val fitWidth: Float
        val fitHeight: Float

        if (cellWidth / cellHeight > photoRatio) {
            fitHeight = cellHeight
            fitWidth = fitHeight * photoRatio
        } else {
            fitWidth = cellWidth
            fitHeight = fitWidth / photoRatio
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        for (r in 0 until rows) {
            for (c in 0 until columns) {
                val left = marginHorizontal + c * (cellWidth + 20f) + (cellWidth - fitWidth) / 2f
                val top = marginVertical + r * (cellHeight + 20f) + (cellHeight - fitHeight) / 2f
                val right = left + fitWidth
                val bottom = top + fitHeight

                val destRect = RectF(left, top, right, bottom)
                canvas.drawBitmap(singlePhoto, null, destRect, paint)

                // Dotted/light cutting guide around each passport photo
                canvas.drawRect(destRect, linePaint)
            }
        }

        return sheetBitmap
    }

    fun saveImage(context: Context, format: String = "JPG") {
        val bitmapToSave = _uiState.value.finalRenderedBitmap
        if (bitmapToSave == null) {
            viewModelScope.launch {
                _uiEvent.emit(PassportUiEvent.ShowToast("No photo available to save"))
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val extension = if (format.uppercase() == "PNG") "png" else "jpg"
                val mimeType = if (format.uppercase() == "PNG") "image/png" else "image/jpeg"
                val fileName = "Passport_$timeStamp.$extension"

                var savedUri: Uri? = null

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Passport Photo Studio")
                    }

                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

                    if (uri != null) {
                        resolver.openOutputStream(uri)?.use { outputStream ->
                            val compressFormat = if (format.uppercase() == "PNG") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                            bitmapToSave.compress(compressFormat, 100, outputStream)
                        }
                        savedUri = uri
                    }
                } else {
                    val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                    val studioDir = File(picturesDir, "Passport Photo Studio")
                    if (!studioDir.exists()) studioDir.mkdirs()

                    val imageFile = File(studioDir, fileName)
                    FileOutputStream(imageFile).use { outputStream ->
                        val compressFormat = if (format.uppercase() == "PNG") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                        bitmapToSave.compress(compressFormat, 100, outputStream)
                    }
                    savedUri = Uri.fromFile(imageFile)
                }

                withContext(Dispatchers.Main) {
                    if (savedUri != null) {
                        _uiEvent.emit(PassportUiEvent.ShowToast("Saved to Pictures/Passport Photo Studio!"))
                    } else {
                        _uiEvent.emit(PassportUiEvent.ShowToast("Error saving passport photo"))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiEvent.emit(PassportUiEvent.ShowToast("Save failed: ${e.localizedMessage}"))
                }
            }
        }
    }

    fun shareImage(context: Context) {
        val bitmapToSave = _uiState.value.finalRenderedBitmap ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cacheDir = File(context.cacheDir, "shared_passport")
                if (!cacheDir.exists()) cacheDir.mkdirs()
                val file = File(cacheDir, "Passport_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    bitmapToSave.compress(Bitmap.CompressFormat.JPEG, 100, out)
                }
                val authority = "${context.packageName}.fileprovider"
                val contentUri = androidx.core.content.FileProvider.getUriForFile(context, authority, file)

                _uiEvent.emit(PassportUiEvent.ShareImage(contentUri))
            } catch (e: Exception) {
                _uiEvent.emit(PassportUiEvent.ShowToast("Failed to share image"))
            }
        }
    }

    fun printImage(context: Context) {
        val bitmapToPrint = _uiState.value.finalRenderedBitmap ?: return
        val printHelper = PrintHelper(context).apply {
            scaleMode = PrintHelper.SCALE_MODE_FIT
        }
        printHelper.printBitmap("Passport_Photo_Print", bitmapToPrint)
    }

    fun reset() {
        _uiState.value = PassportPhotoUiState(borderOption = PassportBorderOption.BLACK)
        loadDefaultSamplePortrait()
    }
}
