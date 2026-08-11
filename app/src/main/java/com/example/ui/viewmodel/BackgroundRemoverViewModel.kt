package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.analyzer.BackgroundRemoverEngine
import com.example.utils.ImageSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream

class BackgroundRemoverViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = BackgroundRemoverEngine(application)

    private val _originalBitmap = MutableStateFlow<Bitmap?>(null)
    val originalBitmap: StateFlow<Bitmap?> = _originalBitmap.asStateFlow()

    private val _cutoutBitmap = MutableStateFlow<Bitmap?>(null)
    val cutoutBitmap: StateFlow<Bitmap?> = _cutoutBitmap.asStateFlow()

    private val _composedBitmap = MutableStateFlow<Bitmap?>(null)
    val composedBitmap: StateFlow<Bitmap?> = _composedBitmap.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _selectedBgColor = MutableStateFlow<Int?>(null) // null = transparent
    val selectedBgColor: StateFlow<Int?> = _selectedBgColor.asStateFlow()

    private val _selectedBgImage = MutableStateFlow<Bitmap?>(null)
    val selectedBgImage: StateFlow<Bitmap?> = _selectedBgImage.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    fun processImageUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val bitmap = loadBitmapFromUri(context, uri)
                if (bitmap == null) {
                    _toastEvent.emit("Failed to load selected image")
                    _isProcessing.value = false
                    return@launch
                }

                _originalBitmap.value = bitmap
                val cutout = engine.removeBackground(bitmap)
                _cutoutBitmap.value = cutout

                updateComposition()
                _toastEvent.emit("Background removed successfully!")
            } catch (e: Exception) {
                e.printStackTrace()
                _toastEvent.emit("Background removal failed: ${e.localizedMessage}")
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun processSampleBitmap(context: Context, sampleBitmap: Bitmap) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                _originalBitmap.value = sampleBitmap
                val cutout = engine.removeBackground(sampleBitmap)
                _cutoutBitmap.value = cutout

                updateComposition()
                _toastEvent.emit("Sample background removed!")
            } catch (e: Exception) {
                e.printStackTrace()
                _toastEvent.emit("Error processing sample: ${e.localizedMessage}")
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun processCroppedBitmap(context: Context, bitmap: Bitmap) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                _originalBitmap.value = bitmap
                val cutout = engine.removeBackground(bitmap)
                _cutoutBitmap.value = cutout

                updateComposition()
                _toastEvent.emit("Background removed on cropped photo!")
            } catch (e: Exception) {
                e.printStackTrace()
                _toastEvent.emit("Background removal failed: ${e.localizedMessage}")
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun selectBackgroundColor(colorInt: Int?) {
        _selectedBgColor.value = colorInt
        _selectedBgImage.value = null
        updateComposition()
    }

    fun selectBackgroundImage(bitmap: Bitmap?) {
        _selectedBgImage.value = bitmap
        if (bitmap != null) {
            _selectedBgColor.value = null
        }
        updateComposition()
    }

    private fun updateComposition() {
        val cutout = _cutoutBitmap.value ?: return
        viewModelScope.launch {
            val result = engine.composeWithBackground(
                cutoutBitmap = cutout,
                backgroundColorInt = _selectedBgColor.value,
                backgroundImage = _selectedBgImage.value
            )
            _composedBitmap.value = result
        }
    }

    fun saveResultToGallery(context: Context) {
        val bitmapToSave = _composedBitmap.value ?: _cutoutBitmap.value ?: return
        viewModelScope.launch {
            try {
                val isTransparent = _selectedBgColor.value == null && _selectedBgImage.value == null
                val formatStr = if (isTransparent) "png" else "jpeg"
                val compressFormat = if (isTransparent) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG

                val baos = java.io.ByteArrayOutputStream()
                bitmapToSave.compress(compressFormat, 100, baos)
                val bytes = baos.toByteArray()

                val saveResult = ImageSaver.saveImageToGallery(
                    context = context,
                    imageBytes = bytes,
                    format = formatStr
                )

                if (saveResult.success) {
                    _toastEvent.emit("Saved to Pictures/AI Photo Studio/")
                } else {
                    _toastEvent.emit(saveResult.message)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _toastEvent.emit("Failed to save image: ${e.localizedMessage}")
            }
        }
    }

    fun reset() {
        _originalBitmap.value = null
        _cutoutBitmap.value = null
        _composedBitmap.value = null
        _selectedBgColor.value = null
        _selectedBgImage.value = null
        _isProcessing.value = false
    }

    private suspend fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            // First decode bounds only
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            val maxTargetDim = 2560
            var sampleSize = 1
            if (options.outWidth > maxTargetDim || options.outHeight > maxTargetDim) {
                val halfWidth = options.outWidth / 2
                val halfHeight = options.outHeight / 2
                while (halfWidth / sampleSize >= maxTargetDim || halfHeight / sampleSize >= maxTargetDim) {
                    sampleSize *= 2
                }
            }

            // Decode actual bitmap with safe sample size
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
