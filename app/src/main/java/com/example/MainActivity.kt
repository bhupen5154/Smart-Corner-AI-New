package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efps.EfpsSmartActivity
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

    override fun onResume() {
        super.onResume()
        if (EfpsSmartActivity.isEfpsSessionOpen) {
            startActivity(
                Intent(this, EfpsSmartActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                }
            )
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            com.example.efps.SmartSettingsManager.resetSession()
        }
        super.onDestroy()
    }
}

