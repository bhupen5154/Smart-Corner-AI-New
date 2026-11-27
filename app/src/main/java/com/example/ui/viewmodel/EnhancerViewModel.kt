package com.example.ui.viewmodel

import android.app.Application
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.analyzer.ImageCategory
import com.example.data.db.EnhancementHistoryEntity
import com.example.data.pref.AppThemeMode
import com.example.data.repository.EnhancerRepository
import com.example.utils.ImageSaver
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ProcessingUiState(
    val isProcessing: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "Preparing AI engine...",
    val elapsedSeconds: Int = 0,
    val estimatedSeconds: Int = 8,
    val detectedCategory: ImageCategory? = null
)

data class ResultUiState(
    val originalFile: File? = null,
    val enhancedFile: File? = null,
    val historyEntity: EnhancementHistoryEntity? = null,
    val enhancedBytes: ByteArray? = null,
    val isSavedToGallery: Boolean = false
)

sealed class UiEvent {
    data class ShowToast(val message: String) : UiEvent()
    data object NavigateToProcessing : UiEvent()
    data object NavigateToResult : UiEvent()
    data object NavigateToHome : UiEvent()
}

class EnhancerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EnhancerRepository(application)

    val historyList: StateFlow<List<EnhancementHistoryEntity>> = repository.historyList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<AppThemeMode> = repository.settingsRepository.themeMode
    val apiKey: StateFlow<String> = repository.settingsRepository.apiKey
    val geminiApiKey: StateFlow<String> = repository.settingsRepository.geminiApiKey
    val engineMode: StateFlow<com.example.data.model.EnhanceEngineMode> = repository.settingsRepository.engineMode
    val jpegQuality: StateFlow<Int> = repository.settingsRepository.jpegQuality

    private val _selectedFile = MutableStateFlow<File?>(null)
    val selectedFile: StateFlow<File?> = _selectedFile.asStateFlow()

    private val _detectedCategory = MutableStateFlow<ImageCategory?>(null)
    val detectedCategory: StateFlow<ImageCategory?> = _detectedCategory.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _isSamplePhoto = MutableStateFlow(false)
    val isSamplePhoto: StateFlow<Boolean> = _isSamplePhoto.asStateFlow()

    private val _processingState = MutableStateFlow(ProcessingUiState())
    val processingState: StateFlow<ProcessingUiState> = _processingState.asStateFlow()

    private val _resultState = MutableStateFlow(ResultUiState())
    val resultState: StateFlow<ResultUiState> = _resultState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    private var enhancementJob: Job? = null
    private var timerJob: Job? = null

    init {
        // Prepare built-in sample photo if none selected initially
        prepareDefaultSample()
    }

    private fun prepareDefaultSample() {
        viewModelScope.launch {
            try {
                val sampleFile = getSampleBeforeFile()
                if (sampleFile.exists()) {
                    _selectedFile.value = sampleFile
                    _isSamplePhoto.value = true
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setSelectedFile(file: File, isSample: Boolean = false) {
        _selectedFile.value = file
        _isSamplePhoto.value = isSample
        analyzeSelectedImage(file)
    }

    private fun analyzeSelectedImage(file: File) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            val category = repository.analyzeImageCategory(file)
            _detectedCategory.value = category
            _isAnalyzing.value = false
        }
    }

    fun selectSamplePhoto() {
        viewModelScope.launch {
            val file = getSampleBeforeFile()
            setSelectedFile(file, isSample = true)
            _uiEvent.emit(UiEvent.ShowToast("Loaded sample photo for demo enhancement!"))
        }
    }

    fun startEnhancement(forceDemo: Boolean = false) {
        val fileToEnhance = _selectedFile.value
        if (fileToEnhance == null || !fileToEnhance.exists()) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Please select a photo first!"))
            }
            return
        }

        val category = _detectedCategory.value ?: ImageCategory.FACE

        _processingState.value = ProcessingUiState(
            isProcessing = true,
            progress = 0.05f,
            statusText = "Initializing ${category.selectedModelText}...",
            elapsedSeconds = 0,
            estimatedSeconds = if (category == ImageCategory.FACE) 12 else 8,
            detectedCategory = category
        )

        viewModelScope.launch {
            _uiEvent.emit(UiEvent.NavigateToProcessing)
        }

        // Start elapsed seconds timer
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var seconds = 0
            while (_processingState.value.isProcessing) {
                delay(1000)
                seconds++
                _processingState.value = _processingState.value.copy(elapsedSeconds = seconds)
            }
        }

        enhancementJob?.cancel()
        enhancementJob = viewModelScope.launch {
            val currentEngine = repository.settingsRepository.getEnhanceEngineMode()

            // Check if user selected built-in sample or explicitly forced demo
            if (_isSamplePhoto.value) {
                processBuiltInSampleEnhancement(category, currentEngine)
            } else {
                val result = repository.enhanceImage(
                    originalFile = fileToEnhance,
                    useDemoEngine = forceDemo,
                    engineMode = currentEngine,
                    preDetectedCategory = category,
                    onStatusToast = { msg ->
                        viewModelScope.launch {
                            _uiEvent.emit(UiEvent.ShowToast(msg))
                        }
                    }
                ) { progress, status ->
                    _processingState.value = _processingState.value.copy(
                        progress = progress,
                        statusText = status
                    )
                }

                if (result.isSuccess) {
                    val (history, enhancedFile) = result.getOrThrow()
                    val bytes = try { enhancedFile.readBytes() } catch (e: Exception) { null }

                    _resultState.value = ResultUiState(
                        originalFile = fileToEnhance,
                        enhancedFile = enhancedFile,
                        historyEntity = history,
                        enhancedBytes = bytes,
                        isSavedToGallery = false
                    )

                    _processingState.value = _processingState.value.copy(
                        isProcessing = false,
                        progress = 1.0f,
                        statusText = "Done!"
                    )

                    _uiEvent.emit(UiEvent.NavigateToResult)
                } else {
                    val err = result.exceptionOrNull()?.message ?: "Enhancement failed"
                    _processingState.value = _processingState.value.copy(isProcessing = false)
                    _uiEvent.emit(UiEvent.ShowToast(err))
                    _uiEvent.emit(UiEvent.NavigateToHome)
                }
            }
        }
    }

    private suspend fun processBuiltInSampleEnhancement(
        category: ImageCategory,
        engineMode: com.example.data.model.EnhanceEngineMode
    ) {
        val beforeFile = getSampleBeforeFile()
        val afterFile = getSampleAfterFile()

        if (engineMode == com.example.data.model.EnhanceEngineMode.GEMINI_STUDIO_PRO) {
            _processingState.value = _processingState.value.copy(progress = 0.20f, statusText = "Gemini Studio Pro: Calibrating studio lighting...")
            delay(700)
            _processingState.value = _processingState.value.copy(progress = 0.55f, statusText = "Gemini AI: Cleaning face & skin blemishes (Identity Preserved)...")
            delay(900)
            _processingState.value = _processingState.value.copy(progress = 0.85f, statusText = "Gemini AI: Clarifying eyes, lips & studio portrait depth...")
            delay(700)
        } else {
            when (category) {
                ImageCategory.FACE -> {
                    _processingState.value = _processingState.value.copy(progress = 0.15f, statusText = "Stage 1/2: Replicate CodeFormer Face Restoration...")
                    delay(600)
                    _processingState.value = _processingState.value.copy(progress = 0.45f, statusText = "Stage 1/2: Restoring eyes, lips & facial textures...")
                    delay(800)
                    _processingState.value = _processingState.value.copy(progress = 0.65f, statusText = "Stage 2/2: Gemini AI / Smart HD Super-Resolution Upscaling...")
                    delay(800)
                    _processingState.value = _processingState.value.copy(progress = 0.95f, statusText = "Stage 2/2: Finalizing 4K crystal-clear photo output...")
                    delay(400)
                }
                ImageCategory.DOCUMENT -> {
                    _processingState.value = _processingState.value.copy(progress = 0.20f, statusText = "Stage 1/1: Document Text & Layout Scanning...")
                    delay(600)
                    _processingState.value = _processingState.value.copy(progress = 0.60f, statusText = "Stage 1/1: Gemini AI / Smart HD Document Super-Resolution...")
                    delay(900)
                    _processingState.value = _processingState.value.copy(progress = 0.95f, statusText = "Stage 1/1: Deburring text lines & optimizing contrast...")
                    delay(400)
                }
                ImageCategory.NORMAL_PHOTO -> {
                    _processingState.value = _processingState.value.copy(progress = 0.20f, statusText = "Stage 1/1: Image Scene & Detail Scanning...")
                    delay(600)
                    _processingState.value = _processingState.value.copy(progress = 0.65f, statusText = "Stage 1/1: Gemini AI / Smart HD Deep Resolution Upscaling...")
                    delay(900)
                    _processingState.value = _processingState.value.copy(progress = 0.95f, statusText = "Stage 1/1: Polishing textures & detail synthesis...")
                    delay(400)
                }
            }
        }

        _processingState.value = _processingState.value.copy(progress = 1.0f, statusText = "Done!")

        val history = EnhancementHistoryEntity(
            originalImagePath = beforeFile.absolutePath,
            enhancedImagePath = afterFile.absolutePath,
            timestamp = System.currentTimeMillis(),
            originalWidth = 1024,
            originalHeight = 768,
            enhancedWidth = 2048,
            enhancedHeight = 1536,
            fileSize = afterFile.length(),
            provider = if (engineMode == com.example.data.model.EnhanceEngineMode.GEMINI_STUDIO_PRO) "Gemini Studio Pro AI (Demo)" else category.selectedModelText + " (Demo)"
        )

        val bytes = try { afterFile.readBytes() } catch (e: Exception) { null }

        _resultState.value = ResultUiState(
            originalFile = beforeFile,
            enhancedFile = afterFile,
            historyEntity = history,
            enhancedBytes = bytes,
            isSavedToGallery = false
        )

        _processingState.value = _processingState.value.copy(isProcessing = false)
        _uiEvent.emit(UiEvent.NavigateToResult)
    }

    fun cancelEnhancement() {
        enhancementJob?.cancel()
        timerJob?.cancel()
        _processingState.value = ProcessingUiState(isProcessing = false)
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowToast("Enhancement cancelled."))
            _uiEvent.emit(UiEvent.NavigateToHome)
        }
    }

    fun saveResultToGallery() {
        val result = _resultState.value
        val bytes = result.enhancedBytes ?: result.enhancedFile?.readBytes()

        if (bytes == null) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.ShowToast("No enhanced image to save!")) }
            return
        }

        viewModelScope.launch {
            val saveRes = repository.saveToGallery(bytes, "jpeg")
            if (saveRes.success) {
                _resultState.value = _resultState.value.copy(isSavedToGallery = true)
                _uiEvent.emit(UiEvent.ShowToast("Saved to Pictures/AI Photo Enhancer/"))
            } else {
                _uiEvent.emit(UiEvent.ShowToast(saveRes.message))
            }
        }
    }

    fun shareResult() {
        val result = _resultState.value
        val file = result.enhancedFile
        if (file == null || !file.exists()) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.ShowToast("File not available for sharing")) }
            return
        }
        ImageSaver.shareImage(getApplication(), file)
    }

    fun loadHistoryItem(item: EnhancementHistoryEntity) {
        val origFile = File(item.originalImagePath)
        val enhFile = File(item.enhancedImagePath)

        if (!origFile.exists() || !enhFile.exists()) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("History image file no longer exists on disk."))
            }
            return
        }

        _resultState.value = ResultUiState(
            originalFile = origFile,
            enhancedFile = enhFile,
            historyEntity = item,
            enhancedBytes = try { enhFile.readBytes() } catch (e: Exception) { null }
        )

        viewModelScope.launch {
            _uiEvent.emit(UiEvent.NavigateToResult)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistory(id)
            _uiEvent.emit(UiEvent.ShowToast("Removed from history"))
        }
    }

    fun updateApiKey(key: String) {
        repository.settingsRepository.setApiKey(key)
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowToast("Replicate API Token updated!"))
        }
    }

    fun updateGeminiApiKey(key: String) {
        repository.settingsRepository.setGeminiApiKey(key)
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowToast("Google Gemini API Key updated!"))
        }
    }

    fun updateEngineMode(mode: com.example.data.model.EnhanceEngineMode) {
        repository.settingsRepository.setEnhanceEngineMode(mode)
    }

    fun updateThemeMode(mode: AppThemeMode) {
        repository.settingsRepository.setThemeMode(mode)
    }

    fun updateJpegQuality(quality: Int) {
        repository.settingsRepository.setJpegQuality(quality)
    }

    private fun getSampleBeforeFile(): File {
        val app = getApplication<Application>()
        val file = File(app.cacheDir, "sample_before_demo.jpg")
        if (!file.exists()) {
            val drawableRes = findDrawableByName("ic_card_01")
            if (drawableRes != 0) {
                copyResourceToFile(drawableRes, file)
            } else {
                createDummyBitmapFile(file, "BLURRY VINTAGE PHOTO", false)
            }
        }
        return file
    }

    private fun getSampleAfterFile(): File {
        val app = getApplication<Application>()
        val file = File(app.cacheDir, "sample_after_demo.jpg")
        if (!file.exists()) {
            val drawableRes = findDrawableByName("ic_card_01")
            if (drawableRes != 0) {
                copyResourceToFile(drawableRes, file)
            } else {
                createDummyBitmapFile(file, "ENHANCED HD PHOTO", true)
            }
        }
        return file
    }

    private fun findDrawableByName(namePrefix: String): Int {
        val app = getApplication<Application>()
        val fields = R.drawable::class.java.fields
        for (field in fields) {
            if (field.name.startsWith(namePrefix)) {
                try {
                    return field.getInt(null)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        return 0
    }

    private fun copyResourceToFile(resId: Int, destFile: File) {
        try {
            val inputStream = getApplication<Application>().resources.openRawResource(resId)
            FileOutputStream(destFile).use { out ->
                inputStream.copyTo(out)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createDummyBitmapFile(destFile: File, title: String, isEnhanced: Boolean) {
        try {
            val width = 800
            val height = 600
            val bmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            canvas.drawColor(if (isEnhanced) android.graphics.Color.DKGRAY else android.graphics.Color.GRAY)

            paint.color = if (isEnhanced) android.graphics.Color.CYAN else android.graphics.Color.WHITE
            paint.textSize = 40f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(title, width / 2f, height / 2f, paint)

            FileOutputStream(destFile).use { out ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun reset() {
        enhancementJob?.cancel()
        timerJob?.cancel()
        _processingState.value = ProcessingUiState()
        _resultState.value = ResultUiState()
        _detectedCategory.value = null
        _isAnalyzing.value = false
        prepareDefaultSample()
    }
}
