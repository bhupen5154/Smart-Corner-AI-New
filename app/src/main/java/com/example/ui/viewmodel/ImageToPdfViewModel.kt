package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.utils.ImageFilterType
import com.example.utils.ImagePdfFilterUtils
import com.example.utils.PdfGenerator
import com.example.utils.PdfMargin
import com.example.utils.PdfOrientation
import com.example.utils.PdfPageSize
import com.example.utils.PdfQuality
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AdjustScope {
    ALL, CURRENT
}

data class SelectedPdfImage(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val rawBitmap: Bitmap,
    val processedBitmap: Bitmap,
    val filter: ImageFilterType = ImageFilterType.ENHANCE,
    val brightness: Float = 0f,
    val contrast: Float = 1.0f,
    val details: Float = 0f
)

class ImageToPdfViewModel : ViewModel() {

    private val _selectedImages = MutableStateFlow<List<SelectedPdfImage>>(emptyList())
    val selectedImages: StateFlow<List<SelectedPdfImage>> = _selectedImages.asStateFlow()

    private val _selectedPreviewIndex = MutableStateFlow(0)
    val selectedPreviewIndex: StateFlow<Int> = _selectedPreviewIndex.asStateFlow()

    private val _adjustScope = MutableStateFlow(AdjustScope.ALL)
    val adjustScope: StateFlow<AdjustScope> = _adjustScope.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ImageFilterType.ENHANCE)
    val selectedFilter: StateFlow<ImageFilterType> = _selectedFilter.asStateFlow()

    private val _brightness = MutableStateFlow(0f) // -50f to +50f
    val brightness: StateFlow<Float> = _brightness.asStateFlow()

    private val _contrast = MutableStateFlow(1.0f) // 0.5f to 2.0f
    val contrast: StateFlow<Float> = _contrast.asStateFlow()

    private val _details = MutableStateFlow(0f) // 0f to 50f
    val details: StateFlow<Float> = _details.asStateFlow()

    private val _orientation = MutableStateFlow(PdfOrientation.AUTO)
    val orientation: StateFlow<PdfOrientation> = _orientation.asStateFlow()

    private val _pageSize = MutableStateFlow(PdfPageSize.A4)
    val pageSize: StateFlow<PdfPageSize> = _pageSize.asStateFlow()

    private val _margin = MutableStateFlow(PdfMargin.MEDIUM)
    val margin: StateFlow<PdfMargin> = _margin.asStateFlow()

    private val _quality = MutableStateFlow(PdfQuality.HIGH)
    val quality: StateFlow<PdfQuality> = _quality.asStateFlow()

    private val _filename = MutableStateFlow(generateDefaultFilename())
    val filename: StateFlow<String> = _filename.asStateFlow()

    private val _isPasswordProtected = MutableStateFlow(false)
    val isPasswordProtected: StateFlow<Boolean> = _isPasswordProtected.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _confirmPassword = MutableStateFlow("")
    val confirmPassword: StateFlow<String> = _confirmPassword.asStateFlow()

    private val _autoRotate = MutableStateFlow(true)
    val autoRotate: StateFlow<Boolean> = _autoRotate.asStateFlow()

    private val _fitToPage = MutableStateFlow(true)
    val fitToPage: StateFlow<Boolean> = _fitToPage.asStateFlow()

    private val _livePreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val livePreviewBitmap: StateFlow<Bitmap?> = _livePreviewBitmap.asStateFlow()

    private val _isGeneratingPreview = MutableStateFlow(false)
    val isGeneratingPreview: StateFlow<Boolean> = _isGeneratingPreview.asStateFlow()

    private val _isSaveConfirmDialogVisible = MutableStateFlow(false)
    val isSaveConfirmDialogVisible: StateFlow<Boolean> = _isSaveConfirmDialogVisible.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    private val _isSuccessDialogVisible = MutableStateFlow(false)
    val isSuccessDialogVisible: StateFlow<Boolean> = _isSuccessDialogVisible.asStateFlow()

    private val _savedResult = MutableStateFlow<PdfGenerator.PdfSaveResult?>(null)
    val savedResult: StateFlow<PdfGenerator.PdfSaveResult?> = _savedResult.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private fun generateDefaultFilename(): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())
        return "Document_${sdf.format(Date())}"
    }

    fun addImages(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return

        viewModelScope.launch {
            _isGeneratingPreview.value = true
            withContext(Dispatchers.IO) {
                val newImages = mutableListOf<SelectedPdfImage>()
                val filter = _selectedFilter.value
                val b = _brightness.value
                val c = _contrast.value
                val d = _details.value

                for (uri in uris) {
                    try {
                        val bitmap = decodeSampledBitmapFromUri(context, uri, 1200, 1200)
                        if (bitmap != null) {
                            val filtered = ImagePdfFilterUtils.applyFilterAndAdjustments(bitmap, filter, b, c, d)
                            newImages.add(SelectedPdfImage(uri = uri, rawBitmap = bitmap, processedBitmap = filtered))
                        }
                    } catch (e: Exception) {
                        Log.e("ImageToPdfVM", "Error loading image $uri", e)
                    }
                }

                if (newImages.isNotEmpty()) {
                    _selectedImages.value = _selectedImages.value + newImages
                    updatePreviewInternal()
                } else {
                    _toastEvent.emit("Failed to load selected image(s)")
                }
            }
            _isGeneratingPreview.value = false
        }
    }

    fun setSelectedPreviewIndex(index: Int) {
        val list = _selectedImages.value
        if (list.isEmpty()) {
            _selectedPreviewIndex.value = 0
            return
        }
        val safeIdx = index.coerceIn(0, list.size - 1)
        _selectedPreviewIndex.value = safeIdx

        if (_adjustScope.value == AdjustScope.CURRENT && safeIdx in list.indices) {
            val img = list[safeIdx]
            _selectedFilter.value = img.filter
            _brightness.value = img.brightness
            _contrast.value = img.contrast
            _details.value = img.details
        }
        updatePreview()
    }

    fun setAdjustScope(scope: AdjustScope) {
        _adjustScope.value = scope
        val list = _selectedImages.value
        val safeIdx = _selectedPreviewIndex.value.coerceIn(0, (list.size - 1).coerceAtLeast(0))
        if (scope == AdjustScope.CURRENT && list.isNotEmpty() && safeIdx in list.indices) {
            val img = list[safeIdx]
            _selectedFilter.value = img.filter
            _brightness.value = img.brightness
            _contrast.value = img.contrast
            _details.value = img.details
        }
    }

    fun removeImage(index: Int) {
        val current = _selectedImages.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _selectedImages.value = current
            val newMax = (current.size - 1).coerceAtLeast(0)
            if (_selectedPreviewIndex.value > newMax) {
                _selectedPreviewIndex.value = newMax
            }
            updatePreview()
        }
    }

    fun moveImageLeft(index: Int) {
        if (index <= 0) return
        reorderImage(index, index - 1)
    }

    fun moveImageRight(index: Int) {
        val current = _selectedImages.value
        if (index >= current.size - 1) return
        reorderImage(index, index + 1)
    }

    fun reorderImage(fromIndex: Int, toIndex: Int) {
        val current = _selectedImages.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        _selectedImages.value = current

        val currPreview = _selectedPreviewIndex.value
        if (currPreview == fromIndex) {
            _selectedPreviewIndex.value = toIndex
        } else if (fromIndex < toIndex && currPreview in (fromIndex + 1)..toIndex) {
            _selectedPreviewIndex.value = currPreview - 1
        } else if (fromIndex > toIndex && currPreview in toIndex..<fromIndex) {
            _selectedPreviewIndex.value = currPreview + 1
        }
        updatePreview()
    }

    fun setFilter(filterType: ImageFilterType) {
        _selectedFilter.value = filterType
        reprocessImages()
    }

    fun setBrightness(value: Float) {
        _brightness.value = value
        reprocessImages()
    }

    fun setContrast(value: Float) {
        _contrast.value = value
        reprocessImages()
    }

    fun setDetails(value: Float) {
        _details.value = value
        reprocessImages()
    }

    fun updateCroppedImage(index: Int, croppedBitmap: Bitmap) {
        val currentList = _selectedImages.value.toMutableList()
        if (index in currentList.indices) {
            viewModelScope.launch {
                _isGeneratingPreview.value = true
                withContext(Dispatchers.IO) {
                    val img = currentList[index]
                    val filtered = ImagePdfFilterUtils.applyFilterAndAdjustments(
                        croppedBitmap, img.filter, img.brightness, img.contrast, img.details
                    )
                    val updated = img.copy(rawBitmap = croppedBitmap, processedBitmap = filtered)
                    currentList[index] = updated
                    _selectedImages.value = currentList
                    updatePreviewInternal()
                }
                _isGeneratingPreview.value = false
            }
        }
    }

    private fun reprocessImages() {
        viewModelScope.launch {
            _isGeneratingPreview.value = true
            withContext(Dispatchers.IO) {
                val currentList = _selectedImages.value.toMutableList()
                if (currentList.isEmpty()) {
                    _isGeneratingPreview.value = false
                    return@withContext
                }

                val filter = _selectedFilter.value
                val b = _brightness.value
                val c = _contrast.value
                val d = _details.value
                val scope = _adjustScope.value

                if (scope == AdjustScope.ALL) {
                    val updatedList = currentList.map { img ->
                        val newFiltered = ImagePdfFilterUtils.applyFilterAndAdjustments(img.rawBitmap, filter, b, c, d)
                        img.copy(filter = filter, brightness = b, contrast = c, details = d, processedBitmap = newFiltered)
                    }
                    _selectedImages.value = updatedList
                } else {
                    val safeIndex = _selectedPreviewIndex.value.coerceIn(0, currentList.size - 1)
                    val targetImg = currentList[safeIndex]
                    val newFiltered = ImagePdfFilterUtils.applyFilterAndAdjustments(targetImg.rawBitmap, filter, b, c, d)
                    currentList[safeIndex] = targetImg.copy(
                        filter = filter,
                        brightness = b,
                        contrast = c,
                        details = d,
                        processedBitmap = newFiltered
                    )
                    _selectedImages.value = currentList
                }
                updatePreviewInternal()
            }
            _isGeneratingPreview.value = false
        }
    }

    fun setOrientation(or: PdfOrientation) {
        _orientation.value = or
        updatePreview()
    }

    fun setPageSize(ps: PdfPageSize) {
        _pageSize.value = ps
        updatePreview()
    }

    fun setMargin(m: PdfMargin) {
        _margin.value = m
        updatePreview()
    }

    fun setQuality(q: PdfQuality) {
        _quality.value = q
    }

    fun setFilename(name: String) {
        _filename.value = name
    }

    fun setPasswordProtected(enabled: Boolean) {
        _isPasswordProtected.value = enabled
    }

    fun setPassword(p: String) {
        _password.value = p
    }

    fun setConfirmPassword(p: String) {
        _confirmPassword.value = p
    }

    fun setAutoRotate(enabled: Boolean) {
        _autoRotate.value = enabled
        updatePreview()
    }

    fun setFitToPage(enabled: Boolean) {
        _fitToPage.value = enabled
        updatePreview()
    }

    fun showSaveConfirmDialog() {
        if (_selectedImages.value.isEmpty()) {
            viewModelScope.launch { _toastEvent.emit("No image selected") }
            return
        }
        _isSaveConfirmDialogVisible.value = true
    }

    fun hideSaveConfirmDialog() {
        _isSaveConfirmDialogVisible.value = false
    }

    fun validateAndSavePdf(context: Context) {
        if (_isPasswordProtected.value) {
            if (_password.value.isBlank()) {
                viewModelScope.launch { _toastEvent.emit("Password cannot be empty") }
                return
            }
            if (_password.value != _confirmPassword.value) {
                viewModelScope.launch { _toastEvent.emit("Password mismatch") }
                return
            }
        }

        _isSaveConfirmDialogVisible.value = false
        _isGeneratingPdf.value = true

        viewModelScope.launch {
            val bitmaps = _selectedImages.value.map { it.processedBitmap }
            val result = PdfGenerator.createAndSavePdf(
                context = context,
                bitmaps = bitmaps,
                pageSize = _pageSize.value,
                orientation = _orientation.value,
                margin = _margin.value,
                quality = _quality.value,
                fitToPage = _fitToPage.value,
                autoRotate = _autoRotate.value,
                fileName = _filename.value,
                isPasswordProtected = _isPasswordProtected.value
            )

            _isGeneratingPdf.value = false
            _savedResult.value = result

            if (result.success) {
                _isSuccessDialogVisible.value = true
            } else {
                _toastEvent.emit(result.errorMessage ?: "PDF generation failed")
            }
        }
    }

    fun hideSuccessDialog() {
        _isSuccessDialogVisible.value = false
    }

    private fun updatePreview() {
        viewModelScope.launch {
            updatePreviewInternal()
        }
    }

    private suspend fun updatePreviewInternal() = withContext(Dispatchers.Default) {
        val list = _selectedImages.value
        if (list.isEmpty()) {
            _livePreviewBitmap.value = null
            return@withContext
        }

        val targetIndex = _selectedPreviewIndex.value.coerceIn(0, list.size - 1)
        val targetImg = list.getOrNull(targetIndex) ?: list.first()

        val preview = PdfGenerator.generatePreviewBitmap(
            bitmap = targetImg.processedBitmap,
            pageSize = _pageSize.value,
            orientation = _orientation.value,
            margin = _margin.value,
            fitToPage = _fitToPage.value,
            autoRotate = _autoRotate.value
        )
        _livePreviewBitmap.value = preview
    }

    fun getEstimatedSizeMb(): String {
        val count = _selectedImages.value.size
        if (count == 0) return "~0.0 MB"
        val factor = when (_quality.value) {
            PdfQuality.LOW -> 0.15f
            PdfQuality.MEDIUM -> 0.35f
            PdfQuality.HIGH -> 0.65f
        }
        val estimated = count * factor
        return String.format(Locale.getDefault(), "~%.1f MB", estimated)
    }

    private fun decodeSampledBitmapFromUri(context: Context, uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        var inputStream: InputStream? = null
        return try {
            inputStream = context.contentResolver.openInputStream(uri)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(inputStream, null, options)
            inputStream?.close()

            var sampleSize = 1
            val (height: Int, width: Int) = options.outHeight to options.outWidth
            if (height > reqHeight || width > reqWidth) {
                val halfHeight: Int = height / 2
                val halfWidth: Int = width / 2
                while (halfHeight / sampleSize >= reqHeight && halfWidth / sampleSize >= reqWidth) {
                    sampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            inputStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream, null, decodeOptions)
        } catch (e: Exception) {
            null
        } finally {
            inputStream?.close()
        }
    }

    fun reset() {
        _selectedImages.value = emptyList()
        _selectedPreviewIndex.value = 0
        _adjustScope.value = AdjustScope.ALL
        _selectedFilter.value = ImageFilterType.ENHANCE
        _brightness.value = 0f
        _contrast.value = 1.0f
        _details.value = 0f
        _orientation.value = PdfOrientation.AUTO
        _pageSize.value = PdfPageSize.A4
        _margin.value = PdfMargin.MEDIUM
        _quality.value = PdfQuality.HIGH
        _filename.value = generateDefaultFilename()
        _isPasswordProtected.value = false
        _password.value = ""
        _confirmPassword.value = ""
        _autoRotate.value = true
        _fitToPage.value = true
        _livePreviewBitmap.value = null
        _isGeneratingPreview.value = false
        _isSaveConfirmDialogVisible.value = false
        _isGeneratingPdf.value = false
        _isSuccessDialogVisible.value = false
        _savedResult.value = null
    }
}
