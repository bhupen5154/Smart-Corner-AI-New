package com.example.data.pref

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    SYSTEM, DARK, LIGHT
}

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("photo_enhancer_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(getThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _apiKey = MutableStateFlow(getApiKey())
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _fidelity = MutableStateFlow(getFidelity())
    val fidelity: StateFlow<Float> = _fidelity.asStateFlow()

    private val _jpegQuality = MutableStateFlow(getJpegQuality())
    val jpegQuality: StateFlow<Int> = _jpegQuality.asStateFlow()

    fun getThemeMode(): AppThemeMode {
        val modeStr = prefs.getString("theme_mode", AppThemeMode.DARK.name) ?: AppThemeMode.DARK.name
        return try {
            AppThemeMode.valueOf(modeStr)
        } catch (e: Exception) {
            AppThemeMode.DARK
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _themeMode.value = mode
    }

    fun getApiKey(): String {
        val saved = prefs.getString("replicate_api_token", "") ?: ""
        if (saved.isNotBlank()) {
            return saved
        }
        val buildConfigKey = try {
            BuildConfig.REPLICATE_API_TOKEN
        } catch (e: Exception) {
            ""
        }
        return if (buildConfigKey.isNotBlank() && buildConfigKey != "YOUR_REPLICATE_API_TOKEN") {
            buildConfigKey
        } else {
            ""
        }
    }

    fun setApiKey(key: String) {
        prefs.edit().putString("replicate_api_token", key.trim()).apply()
        _apiKey.value = key.trim()
    }

    fun getFidelity(): Float {
        return prefs.getFloat("codeformer_fidelity", 0.1f)
    }

    fun setFidelity(valFidelity: Float) {
        val clamped = valFidelity.coerceIn(0.0f, 1.0f)
        prefs.edit().putFloat("codeformer_fidelity", clamped).apply()
        _fidelity.value = clamped
    }

    fun getJpegQuality(): Int {
        return prefs.getInt("jpeg_quality", 95)
    }

    fun setJpegQuality(quality: Int) {
        val clamped = quality.coerceIn(70, 100)
        prefs.edit().putInt("jpeg_quality", clamped).apply()
        _jpegQuality.value = clamped
    }
}

