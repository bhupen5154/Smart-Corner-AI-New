package com.example

import android.content.ComponentCallbacks2
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.Coil
import com.example.ui.AppNavigation
import com.example.ui.viewmodel.BackgroundRemoverViewModel
import com.example.ui.viewmodel.EnhancerViewModel
import com.google.android.gms.ads.MobileAds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!isTaskRoot &&
            intent?.hasCategory(Intent.CATEGORY_LAUNCHER) == true &&
            intent?.action == Intent.ACTION_MAIN
        ) {
            finish()
            return
        }
        enableEdgeToEdge()
        Thread {
            try {
                MobileAds.initialize(this) {}
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }.start()
        setContent {
            val viewModel: EnhancerViewModel = viewModel()
            val bgViewModel: BackgroundRemoverViewModel = viewModel()
            AppNavigation(viewModel = viewModel, bgViewModel = bgViewModel)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            runCatching {
                Coil.imageLoader(applicationContext).memoryCache?.clear()
            }
        }
    }
}

