package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.TextButton
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.MrecAdView
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Dark Theme Color Palette
private val DarkBg = Color(0xFF090D16)
private val CardBg = Color(0xFF131929)
private val CardBorder = Color(0xFF1E273A)
private val BottomNavBg = Color(0xFF0E1422)
private val DrawerBg = Color(0xFF0F1523)

// Category Number Colors
private val BadgeEfpsGreen = Color(0xFF16A34A)
private val BadgeBlue = Color(0xFF1E6FFF)
private val BadgeGreen = Color(0xFF10B981)
private val BadgePurple = Color(0xFF8B5CF6)
private val BadgeOrange = Color(0xFFF97316)
private val BadgeCyan = Color(0xFF06B6D4)
private val BadgeDeepBlue = Color(0xFF2563EB)
private val BadgeViolet = Color(0xFF7C3AED)
private val BadgeDarkOrange = Color(0xFFEA580C)
private val BadgeTeal = Color(0xFF0D9488)
private val BadgeIndigo = Color(0xFF6366F1)

@Composable
fun MainStudioHomeScreen(
    onNavigateToEfpsLite: () -> Unit = {},
    onNavigateToPhotoEnhancer: () -> Unit,
    onNavigateToBackgroundRemover: () -> Unit,
    onNavigateToPassportPhoto: () -> Unit = {},
    onNavigateToImageToPdf: () -> Unit = {},
    onNavigateToImageCompressor: () -> Unit = {},
    onNavigateToSmartCalculator: () -> Unit = {},
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var hasCheckedUpdateThisSession by remember { mutableStateOf(false) }

    val youtubeUrl = "https://youtube.com/@bgtechnicalboy-el3ih?si=NXWr1yybel7lIFU3"

    // Google Play In-App Updates (AppUpdateManager API: Immediate & Flexible)
    val appUpdateManager = remember(context) {
        runCatching { AppUpdateManagerFactory.create(context) }.getOrNull()
    }

    val updateFlowLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            // Update flow cancelled or failed; user can continue using the app
        }
    }

    val showCompleteUpdateSnackbar: () -> Unit = remember(appUpdateManager, snackbarHostState) {
        {
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "An update has just been downloaded.",
                    actionLabel = "RESTART",
                    duration = SnackbarDuration.Indefinite
                )
                if (result == SnackbarResult.ActionPerformed) {
                    appUpdateManager?.completeUpdate()
                }
            }
        }
    }

    DisposableEffect(appUpdateManager) {
        val installListener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                showCompleteUpdateSnackbar()
            }
        }
        appUpdateManager?.registerListener(installListener)
        onDispose {
            appUpdateManager?.unregisterListener(installListener)
        }
    }

    DisposableEffect(lifecycleOwner, appUpdateManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && appUpdateManager != null) {
                appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
                    when {
                        // Flexible update already downloaded and waiting to be installed
                        appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED -> {
                            showCompleteUpdateSnackbar()
                        }
                        // Immediate update was stalled in progress — resume it
                        appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                            runCatching {
                                appUpdateManager.startUpdateFlowForResult(
                                    appUpdateInfo,
                                    updateFlowLauncher,
                                    AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                                )
                            }
                        }
                        // New update available on Google Play
                        appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && !hasCheckedUpdateThisSession -> {
                            hasCheckedUpdateThisSession = true
                            val isHighPriorityOrStale = appUpdateInfo.updatePriority() >= 4 ||
                                (appUpdateInfo.clientVersionStalenessDays() ?: 0) >= 7

                            val updateType = when {
                                isHighPriorityOrStale && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) ->
                                    AppUpdateType.IMMEDIATE
                                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) ->
                                    AppUpdateType.FLEXIBLE
                                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) ->
                                    AppUpdateType.IMMEDIATE
                                else -> null
                            }

                            if (updateType != null) {
                                runCatching {
                                    appUpdateManager.startUpdateFlowForResult(
                                        appUpdateInfo,
                                        updateFlowLauncher,
                                        AppUpdateOptions.newBuilder(updateType).build()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Request Storage Permission on App Launch
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    LaunchedEffect(Unit) {
        val permissionsToRequest = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(android.Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        if (permissionsToRequest.isNotEmpty()) {
            storagePermissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    // Animate cards visibility on initial load
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    // Handle back press when drawer is open
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch {
            drawerState.close()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            StudioNavigationDrawerContent(
                onHomeClick = {
                    coroutineScope.launch { drawerState.close() }
                },
                onItemClick = { title ->
                    coroutineScope.launch { drawerState.close() }
                    when (title) {
                        "Rate Us" -> {
                            try {
                                val rateIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(rateIntent)
                            } catch (e: Exception) {
                                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(webIntent)
                            }
                        }
                        "My YouTube", "YouTube" -> {
                            try {
                                val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse(youtubeUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(ytIntent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Opening YouTube...", Toast.LENGTH_SHORT).show()
                            }
                        }
                        else -> {
                            Toast.makeText(context, "$title - Coming Soon", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }
    ) {
        Scaffold(
            containerColor = DarkBg,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                StudioTopAppBar(
                    onMenuClick = {
                        coroutineScope.launch {
                            drawerState.open()
                        }
                    },
                    onProClick = {
                        Toast.makeText(context, "Premium - Coming Soon", Toast.LENGTH_SHORT).show()
                    }
                )
            },
            bottomBar = {
                StudioBottomNavigation(
                    selectedTab = selectedTab,
                    onTabSelected = { index ->
                        selectedTab = index
                        when (index) {
                            0 -> { /* Home tab */ }
                            1 -> Toast.makeText(context, "AI Tools - Coming Soon", Toast.LENGTH_SHORT).show()
                            2 -> Toast.makeText(context, "History - Coming Soon", Toast.LENGTH_SHORT).show()
                            3 -> {
                                // My Files button action
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    try {
                                        val pickIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(pickIntent)
                                    } catch (ex: Exception) {
                                        Toast.makeText(context, "Opening My Files...", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            4 -> {
                                // Settings tab action
                                onNavigateToSettings()
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(DarkBg)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // CARD 00: eFPS Lite Auto Cliker
                AnimatedCardItem(visible = isVisible, delayMs = 0) {
                    StudioToolCardContainer(
                        numberBadge = "00",
                        badgeColor = BadgeEfpsGreen,
                        title = "eFPS Lite Auto Cliker",
                        subtitleAnnotated = buildAnnotatedString {
                            append("Gujarat eFPS Portal\n")
                            withStyle(SpanStyle(color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)) {
                                append("Smart Auto Clicker")
                            }
                        },
                        chips = listOf("AUTO", "MANTRA L1"),
                        testTag = "card_efps_lite",
                        onClick = onNavigateToEfpsLite,
                        previewContent = { EfpsLitePreviewGraphic() }
                    )
                }

                // CARD 01: AI Photo Enhancer
                AnimatedCardItem(visible = isVisible, delayMs = 50) {
                    StudioToolCardContainer(
                        numberBadge = "01",
                        badgeColor = BadgeBlue,
                        title = "AI Photo Enhancer",
                        subtitleAnnotated = buildAnnotatedString {
                            append("One Click Upscale\nin ")
                            withStyle(SpanStyle(color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)) {
                                append("HD, 8K")
                            }
                            append(" Photo")
                        },
                        chips = listOf("HD", "4K", "8K"),
                        testTag = "card_photo_enhancer",
                        onClick = onNavigateToPhotoEnhancer,
                        previewContent = { EnhancerPreviewGraphic() }
                    )
                }

                // CARD 02: Background Remover
                AnimatedCardItem(visible = isVisible, delayMs = 100) {
                    StudioToolCardContainer(
                        numberBadge = "02",
                        badgeColor = BadgeGreen,
                        title = "Background Remover",
                        subtitleAnnotated = buildAnnotatedString {
                            append("One Click ")
                            withStyle(SpanStyle(color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)) {
                                append("Change\nBackground Colour")
                            }
                        },
                        colorDots = listOf(
                            Color.White,
                            Color(0xFFF43F5E),
                            Color(0xFF3B82F6),
                            Color(0xFF10B981),
                            Color(0xFFFFB800)
                        ),
                        testTag = "card_background_remover",
                        onClick = onNavigateToBackgroundRemover,
                        previewContent = { BackgroundRemoverPreviewGraphic() }
                    )
                }

                // CARD 03: Passport Size Photo
                AnimatedCardItem(visible = isVisible, delayMs = 150) {
                    StudioToolCardContainer(
                        numberBadge = "03",
                        badgeColor = BadgePurple,
                        title = "Passport Size Photo",
                        subtitleAnnotated = buildAnnotatedString {
                            append("8 Passport in\n")
                            withStyle(SpanStyle(color = Color(0xFFA78BFA), fontWeight = FontWeight.Bold)) {
                                append("4×6")
                            }
                            append(" Paper Size\nwith Black Border")
                        },
                        testTag = "card_passport_photo",
                        onClick = onNavigateToPassportPhoto,
                        previewContent = { PassportPhotoPreviewGraphic() }
                    )
                }

                // CARD 04: Image to PDF
                AnimatedCardItem(visible = isVisible, delayMs = 200) {
                    StudioToolCardContainer(
                        numberBadge = "04",
                        badgeColor = BadgeOrange,
                        title = "Image to PDF",
                        subtitleAnnotated = buildAnnotatedString {
                            append("Make PDF &\n")
                            withStyle(SpanStyle(color = Color(0xFFFB923C), fontWeight = FontWeight.Bold)) {
                                append("MB Compressor")
                            }
                        },
                        testTag = "card_image_to_pdf",
                        onClick = onNavigateToImageToPdf,
                        previewContent = { ImageToPdfPreviewGraphic() }
                    )
                }

                // CARD 05: Image MB Compressor
                AnimatedCardItem(visible = isVisible, delayMs = 250) {
                    StudioToolCardContainer(
                        numberBadge = "05",
                        badgeColor = BadgeCyan,
                        title = "Image MB Compressor",
                        subtitleAnnotated = buildAnnotatedString {
                            append("Reduce Image ")
                            withStyle(SpanStyle(color = Color(0xFF22D3EE), fontWeight = FontWeight.Bold)) {
                                append("Size")
                            }
                            append("\nWithout Losing Quality")
                        },
                        testTag = "card_image_compressor",
                        onClick = onNavigateToImageCompressor,
                        previewContent = { ImageCompressorPreviewGraphic() }
                    )
                }

                // CARD 06: Online Printing Order
                AnimatedCardItem(visible = isVisible, delayMs = 300) {
                    StudioToolCardContainer(
                        numberBadge = "06",
                        badgeColor = BadgeDarkOrange,
                        title = "Online Printing Order",
                        subtitleAnnotated = buildAnnotatedString {
                            append("Home Delivery in\n")
                            withStyle(SpanStyle(color = Color(0xFFFB923C), fontWeight = FontWeight.Bold)) {
                                append("3 to 6 Day All India")
                            }
                        },
                        testTag = "card_online_printing",
                        onClick = { Toast.makeText(context, "Coming Soon", Toast.LENGTH_SHORT).show() },
                        previewContent = { OnlinePrintingPreviewGraphic() }
                    )
                }

                // CARD 07: Student Corner
                AnimatedCardItem(visible = isVisible, delayMs = 350) {
                    StudioToolCardContainer(
                        numberBadge = "07",
                        badgeColor = BadgeViolet,
                        title = "Student Corner",
                        subtitleAnnotated = buildAnnotatedString {
                            append("Short Speech, All Events,\nAll State Board\nExam Paper")
                        },
                        testTag = "card_student_corner",
                        onClick = { Toast.makeText(context, "Coming Soon", Toast.LENGTH_SHORT).show() },
                        previewContent = { StudentCornerPreviewGraphic() }
                    )
                }

                // CARD 08: Smart Calculator
                AnimatedCardItem(visible = isVisible, delayMs = 400) {
                    StudioToolCardContainer(
                        numberBadge = "08",
                        badgeColor = BadgeDeepBlue,
                        title = "Smart Calculator",
                        subtitleAnnotated = buildAnnotatedString {
                            append("Discount, Percentage,\nGST & More")
                        },
                        testTag = "card_smart_calculator",
                        onClick = onNavigateToSmartCalculator,
                        previewContent = { SmartCalculatorPreviewGraphic() }
                    )
                }

                // CARD 09: Logo Maker
                AnimatedCardItem(visible = isVisible, delayMs = 450) {
                    StudioToolCardContainer(
                        numberBadge = "09",
                        badgeColor = BadgeTeal,
                        title = "Logo Maker",
                        subtitleAnnotated = buildAnnotatedString {
                            append("Create Logo\nby ")
                            withStyle(SpanStyle(color = Color(0xFF2DD4BF), fontWeight = FontWeight.Bold)) {
                                append("Your Name")
                            }
                        },
                        testTag = "card_logo_maker",
                        onClick = { Toast.makeText(context, "Coming Soon", Toast.LENGTH_SHORT).show() },
                        previewContent = { LogoMakerPreviewGraphic() }
                    )
                }

                // CARD 10: More Tools
                AnimatedCardItem(visible = isVisible, delayMs = 500) {
                    StudioToolCardContainer(
                        numberBadge = "10",
                        badgeColor = BadgeIndigo,
                        title = "More Tools",
                        subtitleAnnotated = buildAnnotatedString {
                            append("More AI Powered\nTools ")
                            withStyle(SpanStyle(color = Color(0xFFA5B4FC), fontWeight = FontWeight.Bold)) {
                                append("Coming Soon")
                            }
                        },
                        testTag = "card_more_tools",
                        onClick = { Toast.makeText(context, "Coming Soon", Toast.LENGTH_SHORT).show() },
                        previewContent = { MoreToolsPreviewGraphic() }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// ANIMATED ITEM WRAPPER
@Composable
private fun AnimatedCardItem(
    visible: Boolean,
    delayMs: Int,
    content: @Composable () -> Unit
) {
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(delayMs.toLong())
            startAnim = true
        }
    }

    AnimatedVisibility(
        visible = startAnim,
        enter = fadeIn(animationSpec = tween(durationMillis = 350)) +
                slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = tween(durationMillis = 350)
                )
    ) {
        content()
    }
}

// TOP APP BAR (WITH STATUS BAR INSET FIX)
@Composable
private fun StudioTopAppBar(
    onMenuClick: () -> Unit,
    onProClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBg)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Menu Drawer",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_app_logo),
                contentDescription = "App Icon",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(8.dp))
            )

            Column {
                Text(
                    text = "Smart Corner AI",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 15.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Powered by BGs (Shipu)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { onProClick() }
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFFD700), Color(0xFFFF8C00))
                    ),
                    shape = RoundedCornerShape(20.dp)
                ),
            color = Color(0xFF1E1708)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = "Premium",
                    tint = Color(0xFFFFC107),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Premium",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFC107),
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

// BOTTOM NAVIGATION BAR (WITH NAVIGATION BAR INSET FIX)
@Composable
private fun StudioBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        color = BottomNavBg,
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        NavigationBar(
            containerColor = BottomNavBg,
            modifier = Modifier.height(60.dp)
        ) {
            val navItems = listOf(
                Triple("Home", Icons.Default.Home, 0),
                Triple("AI Tools", Icons.Default.AutoAwesome, 1),
                Triple("History", Icons.Default.History, 2),
                Triple("My Files", Icons.Default.Folder, 3),
                Triple("Settings", Icons.Default.Settings, 4)
            )

            navItems.forEach { (label, icon, index) ->
                val isSelected = selectedTab == index
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(index) },
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BadgeBlue,
                        selectedTextColor = BadgeBlue,
                        unselectedIconColor = Color(0xFF64748B),
                        unselectedTextColor = Color(0xFF64748B),
                        indicatorColor = BadgeBlue.copy(alpha = 0.15f)
                    )
                )
            }
        }
    }
}

// NAVIGATION DRAWER CONTENT
@Composable
private fun StudioNavigationDrawerContent(
    onHomeClick: () -> Unit,
    onItemClick: (String) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = DrawerBg,
        drawerContentColor = Color.White,
        modifier = Modifier
            .width(290.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // DRAWER HEADER CARD
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6))
                        ),
                        RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1E3A8A),
                                    Color(0xFF1E1B4B),
                                    Color(0xFF0F172A)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_app_logo),
                                contentDescription = "App Icon",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(12.dp))
                            )

                            Column {
                                Text(
                                    text = "Smart Corner AI",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        fontSize = 16.sp
                                    )
                                )
                                Text(
                                    text = "Powered by BGs (Shipu)",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFF60A5FA),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // MENU ITEMS LIST
            val menuItems = listOf(
                Triple("Home", Icons.Default.Home, onHomeClick),
                Triple("About Me", Icons.Default.Info) { onItemClick("About Me") },
                Triple("Contact Us", Icons.Default.Email) { onItemClick("Contact Us") },
                Triple("My YouTube", Icons.Default.PlayCircle) { onItemClick("My YouTube") },
                Triple("Remove Ads", Icons.Default.StarRate) { onItemClick("Remove Ads") },
                Triple("Rate Us", Icons.Default.ThumbUp) { onItemClick("Rate Us") }
            )

            menuItems.forEach { (title, icon, action) ->
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    selected = title == "Home",
                    onClick = action,
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = BadgeBlue.copy(alpha = 0.2f),
                        unselectedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Follow Us On",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SocialIconButton(
                    label = "Instagram",
                    bgGradient = listOf(Color(0xFF833AB4), Color(0xFFFD1D1D), Color(0xFFFCB045)),
                    icon = Icons.Default.CameraAlt,
                    onClick = { onItemClick("Instagram") }
                )

                SocialIconButton(
                    label = "YouTube",
                    bgGradient = listOf(Color(0xFFEF4444), Color(0xFFDC2626)),
                    icon = Icons.Default.PlayCircle,
                    onClick = { onItemClick("YouTube") }
                )

                SocialIconButton(
                    label = "Telegram",
                    bgGradient = listOf(Color(0xFF0284C7), Color(0xFF0369A1)),
                    icon = Icons.AutoMirrored.Filled.Send,
                    onClick = { onItemClick("Telegram") }
                )

                SocialIconButton(
                    label = "WhatsApp",
                    bgGradient = listOf(Color(0xFF16A34A), Color(0xFF15803D)),
                    icon = Icons.Default.Chat,
                    onClick = { onItemClick("WhatsApp") }
                )
            }
        }
    }
}

@Composable
private fun SocialIconButton(
    label: String,
    bgGradient: List<Color>,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(bgGradient)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// REUSABLE CARD CONTAINER (RESPONSIVE)
@Composable
private fun StudioToolCardContainer(
    numberBadge: String,
    badgeColor: Color,
    title: String,
    subtitleAnnotated: androidx.compose.ui.text.AnnotatedString,
    chips: List<String> = emptyList(),
    colorDots: List<Color> = emptyList(),
    testTag: String,
    onClick: () -> Unit,
    previewContent: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable { onClick() }
            .border(width = 1.dp, color = CardBorder, shape = RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // LEFT SECTION: Number Badge + Text Info
            Row(
                modifier = Modifier.weight(1.0f, fill = true),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = badgeColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = numberBadge,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1.0f, fill = true),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 17.sp
                        ),
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Clip
                    )

                    Text(
                        text = subtitleAnnotated,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        ),
                        maxLines = 3,
                        softWrap = true
                    )

                    if (chips.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            chips.forEach { chipText ->
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFF1E293B)
                                ) {
                                    Text(
                                        text = chipText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFF94A3B8),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (colorDots.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            colorDots.forEach { dotColor ->
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .border(0.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // RIGHT SECTION: Preview Graphic + Action Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(118.dp)
                        .height(76.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0B101D))
                        .border(0.5.dp, Color(0xFF222C42), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    previewContent()
                }

                Surface(
                    modifier = Modifier.size(26.dp),
                    shape = CircleShape,
                    color = badgeColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open $title",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------
// PREVIEW GRAPHICS COMPOSABLES
// -------------------------------------------------------------------

@Composable
private fun rememberSafeImageBitmap(resId: Int): ImageBitmap? {
    val context = LocalContext.current
    return remember(resId) {
        runCatching {
            com.example.utils.BitmapUtils.decodeSampledBitmapFromResource(context.resources, resId, 512, 512)?.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
private fun SafeDrawableImage(
    resId: Int,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF334155))
        )
    }
}

@Composable
private fun LowQualityColorImage(
    imageResId: Int,
    modifier: Modifier = Modifier
) {
    val imageBitmap = rememberSafeImageBitmap(imageResId) ?: return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Full color matrix with slightly reduced saturation & contrast (dull color, NOT black and white)
        val cm = ColorMatrix().apply {
            val saturation = 0.8f
            val invSat = 1f - saturation
            val r = 0.213f * invSat
            val g = 0.715f * invSat
            val b = 0.072f * invSat

            this[0, 0] = r + saturation; this[0, 1] = g;              this[0, 2] = b;              this[0, 3] = 0f; this[0, 4] = -4f
            this[1, 0] = r;              this[1, 1] = g + saturation; this[1, 2] = b;              this[1, 3] = 0f; this[1, 4] = -4f
            this[2, 0] = r;              this[2, 1] = g;              this[2, 2] = b + saturation; this[2, 3] = 0f; this[2, 4] = -4f
            this[3, 0] = 0f;             this[3, 1] = 0f;             this[3, 2] = 0f;             this[3, 3] = 1f; this[3, 4] = 0f
        }

        // Draw low filter quality downsampled base image
        drawImage(
            image = imageBitmap,
            dstSize = IntSize(w.toInt(), h.toInt()),
            colorFilter = ColorFilter.colorMatrix(cm),
            filterQuality = FilterQuality.Low
        )

        // Overlay 4-directional micro-offsets to simulate optical lens blur & softness
        val blurOffset = 2.5f
        val blurAlpha = 0.35f
        drawImage(
            image = imageBitmap,
            dstOffset = IntOffset(-blurOffset.toInt(), 0),
            dstSize = IntSize(w.toInt(), h.toInt()),
            alpha = blurAlpha,
            colorFilter = ColorFilter.colorMatrix(cm),
            filterQuality = FilterQuality.Low
        )
        drawImage(
            image = imageBitmap,
            dstOffset = IntOffset(blurOffset.toInt(), 0),
            dstSize = IntSize(w.toInt(), h.toInt()),
            alpha = blurAlpha,
            colorFilter = ColorFilter.colorMatrix(cm),
            filterQuality = FilterQuality.Low
        )
        drawImage(
            image = imageBitmap,
            dstOffset = IntOffset(0, -blurOffset.toInt()),
            dstSize = IntSize(w.toInt(), h.toInt()),
            alpha = blurAlpha,
            colorFilter = ColorFilter.colorMatrix(cm),
            filterQuality = FilterQuality.Low
        )
        drawImage(
            image = imageBitmap,
            dstOffset = IntOffset(0, blurOffset.toInt()),
            dstSize = IntSize(w.toInt(), h.toInt()),
            alpha = blurAlpha,
            colorFilter = ColorFilter.colorMatrix(cm),
            filterQuality = FilterQuality.Low
        )

        // Draw subtle pixelation grid overlay to emphasize low resolution / compression
        val step = 3.dp.toPx()
        var x = 0f
        while (x < w) {
            drawLine(
                color = Color.Black.copy(alpha = 0.08f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(
                color = Color.Black.copy(alpha = 0.08f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
            y += step
        }
    }
}

@Composable
private fun EfpsLitePreviewGraphic() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F2942), Color(0xFF0A1D2E))
                )
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF16A34A)
            ) {
                Text(
                    text = "⚡ Smart ON",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = "eFPS Mobile",
                color = Color(0xFF93C5FD),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EnhancerPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_01,
        contentDescription = "AI Photo Enhancer Before After Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun BackgroundRemoverPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_02,
        contentDescription = "Background Remover Before After Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun PassportPhotoPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_03,
        contentDescription = "8 Passport Photo Grid Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun PassportVectorThumbnail() {
    Box(
        modifier = Modifier
            .width(26.dp)
            .height(34.dp)
            .border(1.dp, Color.Black, RoundedCornerShape(1.dp))
            .background(Color.White)
    ) {
        SafeDrawableImage(
            resId = R.drawable.ic_card_03,
            contentDescription = "Passport Photo Tile",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ImageToPdfPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_04,
        contentDescription = "Image To PDF Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun ImageCompressorPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_05,
        contentDescription = "Image MB Compressor Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun SmartCalculatorPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_08,
        contentDescription = "Smart Calculator Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun StudentCornerPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_07,
        contentDescription = "Student Corner Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun OnlinePrintingPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_06,
        contentDescription = "Online Printing Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun LogoMakerPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_09,
        contentDescription = "Logo Maker Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun MoreToolsPreviewGraphic() {
    SafeDrawableImage(
        resId = R.drawable.ic_card_10,
        contentDescription = "More Tools Preview",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

private fun Modifier.checkerboardBg(
    squareSizeDp: Dp = 4.dp,
    color1: Color = Color(0xFF1E293B),
    color2: Color = Color(0xFF0F172A)
): Modifier = this.drawBehind {
    val squareSizePx = squareSizeDp.toPx()
    val numCols = (size.width / squareSizePx).toInt() + 1
    val numRows = (size.height / squareSizePx).toInt() + 1
    for (row in 0 until numRows) {
        for (col in 0 until numCols) {
            val sqColor = if ((row + col) % 2 == 0) color1 else color2
            drawRect(
                color = sqColor,
                topLeft = Offset(col * squareSizePx, row * squareSizePx),
                size = Size(squareSizePx, squareSizePx)
            )
        }
    }
}
