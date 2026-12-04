package com.example.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import android.content.Intent
import com.example.efps.EfpsSmartActivity
import com.example.ui.screens.BackgroundRemoverScreen
import com.example.ui.screens.EfpsLauncherScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageCompressorScreen
import com.example.ui.screens.ImageToPdfScreen
import com.example.ui.screens.MainStudioHomeScreen
import com.example.ui.screens.PassportPhotoScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AIPhotoEnhancerTheme
import com.example.ui.viewmodel.BackgroundRemoverViewModel
import com.example.ui.viewmodel.EnhancerViewModel
import com.example.ui.viewmodel.ImageToPdfViewModel
import com.example.ui.viewmodel.PassportPhotoViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.flow.collectLatest

import com.example.ui.screens.DynamicCalculatorScreen
import com.example.ui.screens.SmartCalculatorHomeScreen
import com.example.ui.viewmodel.SmartCalculatorViewModel

object NavRoutes {
    const val MAIN_HOME = "main_home"
    const val EFPS_LAUNCHER = "efps_launcher"
    const val PHOTO_ENHANCER_HOME = "home"
    const val BACKGROUND_REMOVER = "background_remover"
    const val PASSPORT_PHOTO = "passport_photo"
    const val IMAGE_TO_PDF = "image_to_pdf"
    const val IMAGE_COMPRESSOR = "image_compressor"
    const val SMART_CALCULATOR_HOME = "smart_calculator_home"
    const val DYNAMIC_CALCULATOR = "dynamic_calculator"
    const val PROCESSING = "processing"
    const val RESULT = "result"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavigation(
    viewModel: EnhancerViewModel,
    bgViewModel: BackgroundRemoverViewModel = viewModel(),
    passportViewModel: PassportPhotoViewModel = viewModel(),
    pdfViewModel: ImageToPdfViewModel = viewModel(),
    calcViewModel: SmartCalculatorViewModel = viewModel(),
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val currentThemeMode by viewModel.themeMode.collectAsState()

    // Listen to ViewModel UI events (Toast messages & Navigation)
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is UiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
                UiEvent.NavigateToProcessing -> {
                    navController.navigate(NavRoutes.PROCESSING) {
                        launchSingleTop = true
                    }
                }
                UiEvent.NavigateToResult -> {
                    navController.navigate(NavRoutes.RESULT) {
                        popUpTo(NavRoutes.PHOTO_ENHANCER_HOME)
                    }
                }
                UiEvent.NavigateToHome -> {
                    navController.navigate(NavRoutes.PHOTO_ENHANCER_HOME) {
                        popUpTo(NavRoutes.PHOTO_ENHANCER_HOME) { inclusive = true }
                    }
                }
            }
        }
    }

    AIPhotoEnhancerTheme(themeMode = currentThemeMode) {
        NavHost(
            navController = navController,
            startDestination = NavRoutes.MAIN_HOME
        ) {
            composable(NavRoutes.MAIN_HOME) {
                val context = LocalContext.current
                MainStudioHomeScreen(
                    onNavigateToEfpsLite = {
                        val intent = Intent(context, EfpsSmartActivity::class.java)
                        context.startActivity(intent)
                    },
                    onNavigateToPhotoEnhancer = {
                        viewModel.reset()
                        navController.navigate(NavRoutes.PHOTO_ENHANCER_HOME)
                    },
                    onNavigateToBackgroundRemover = {
                        bgViewModel.reset()
                        navController.navigate(NavRoutes.BACKGROUND_REMOVER)
                    },
                    onNavigateToPassportPhoto = {
                        passportViewModel.reset()
                        navController.navigate(NavRoutes.PASSPORT_PHOTO)
                    },
                    onNavigateToImageToPdf = {
                        pdfViewModel.reset()
                        navController.navigate(NavRoutes.IMAGE_TO_PDF)
                    },
                    onNavigateToImageCompressor = { navController.navigate(NavRoutes.IMAGE_COMPRESSOR) },
                    onNavigateToSmartCalculator = { navController.navigate(NavRoutes.SMART_CALCULATOR_HOME) },
                    onNavigateToSettings = { navController.navigate(NavRoutes.SETTINGS) }
                )
            }

            composable(NavRoutes.EFPS_LAUNCHER) {
                EfpsLauncherScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(NavRoutes.SMART_CALCULATOR_HOME) {
                SmartCalculatorHomeScreen(
                    viewModel = calcViewModel,
                    onSelectCalculator = { _ ->
                        navController.navigate(NavRoutes.DYNAMIC_CALCULATOR)
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(NavRoutes.DYNAMIC_CALCULATOR) {
                DynamicCalculatorScreen(
                    viewModel = calcViewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(NavRoutes.PHOTO_ENHANCER_HOME) {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToSettings = { navController.navigate(NavRoutes.SETTINGS) },
                    onBackClick = {
                        viewModel.reset()
                        navController.popBackStack()
                    }
                )
            }

            composable(NavRoutes.BACKGROUND_REMOVER) {
                BackgroundRemoverScreen(
                    viewModel = bgViewModel,
                    onBackClick = {
                        bgViewModel.reset()
                        navController.popBackStack()
                    }
                )
            }

            composable(NavRoutes.PASSPORT_PHOTO) {
                PassportPhotoScreen(
                    viewModel = passportViewModel,
                    onBackClick = {
                        passportViewModel.reset()
                        navController.popBackStack()
                    }
                )
            }

            composable(NavRoutes.IMAGE_TO_PDF) {
                ImageToPdfScreen(
                    viewModel = pdfViewModel,
                    onBackClick = {
                        pdfViewModel.reset()
                        navController.popBackStack()
                    },
                    onSettingsClick = { navController.navigate(NavRoutes.SETTINGS) }
                )
            }

            composable(NavRoutes.IMAGE_COMPRESSOR) {
                ImageCompressorScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(NavRoutes.PROCESSING) {
                ProcessingScreen(
                    viewModel = viewModel,
                    onCancelClick = {
                        navController.popBackStack(NavRoutes.PHOTO_ENHANCER_HOME, false)
                    }
                )
            }

            composable(NavRoutes.RESULT) {
                ResultScreen(
                    viewModel = viewModel,
                    onBackClick = {
                        navController.popBackStack(NavRoutes.PHOTO_ENHANCER_HOME, false)
                    }
                )
            }

            composable(NavRoutes.SETTINGS) {
                SettingsScreen(
                    viewModel = viewModel,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
