package com.example.ui.screens

import android.app.Activity
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import com.example.data.model.EnhanceEngineMode
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.data.analyzer.ImageCategory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.db.EnhancementHistoryEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientToolbar
import com.example.ui.components.MrecAdView
import com.example.ui.components.WatchAdConfirmationDialog
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.PrimaryViolet
import com.example.ui.viewmodel.EnhancerViewModel
import com.example.utils.RewardedAdManager
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: EnhancerViewModel,
    onNavigateToSettings: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val selectedFile by viewModel.selectedFile.collectAsState()
    val isSamplePhoto by viewModel.isSamplePhoto.collectAsState()
    val detectedCategory by viewModel.detectedCategory.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()
    val historyList by viewModel.historyList.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()
    val currentEngineMode by viewModel.engineMode.collectAsState()

    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    var cameraTempFile by remember { mutableStateOf<File?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showEnhanceAdDialog by remember { mutableStateOf(false) }

    // Preload Rewarded Test Ad on screen launch
    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
    }

    // Launcher for Gallery Picker
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val file = copyUriToFile(context, it)
            if (file != null) {
                val bitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromFile(file.absolutePath, 2048, 2048)
                if (bitmap != null) {
                    pendingCropBitmap = bitmap
                    showCropDialog = true
                } else {
                    viewModel.setSelectedFile(file, isSample = false)
                }
            }
        }
    }

    // Launcher for Camera Photo
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success && cameraTempFile != null) {
            val bitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromFile(cameraTempFile!!.absolutePath, 2048, 2048)
            if (bitmap != null) {
                pendingCropBitmap = bitmap
                showCropDialog = true
            } else {
                viewModel.setSelectedFile(cameraTempFile!!, isSample = false)
            }
        }
    }

    // Permission Launcher for Camera
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            val tempFile = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
            cameraTempFile = tempFile
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, tempFile)
            cameraTempUri = uri
            cameraLauncher.launch(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Gradient Top Bar
        GradientToolbar(
            title = "AI Photo Enhancer",
            subtitle = "PRO STUDIO",
            onBackClick = onBackClick,
            onSettingsClick = onNavigateToSettings
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Photo Source Selector Header
            Text(
                text = "Choose Photo to Enhance",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Choose Image Buttons Row (Gallery & Camera & Sample Demo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Gallery Button
                PhotoSourceButton(
                    title = "Gallery",
                    subtitle = "Pick Photo",
                    icon = Icons.Filled.PhotoLibrary,
                    color = PrimaryViolet,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                // Camera Button
                PhotoSourceButton(
                    title = "Camera",
                    subtitle = "Snap Photo",
                    icon = Icons.Filled.CameraAlt,
                    color = CyanAccent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val hasCamPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED

                        if (hasCamPermission) {
                            val tempFile = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
                            cameraTempFile = tempFile
                            val authority = "${context.packageName}.fileprovider"
                            val uri = FileProvider.getUriForFile(context, authority, tempFile)
                            cameraTempUri = uri
                            cameraLauncher.launch(uri)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Sample Demo Chip
            Surface(
                color = GlassCardBackgroundColor(),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val sampleBitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromResource(
                            context.resources,
                            com.example.R.drawable.ic_card_01,
                            1024,
                            1024
                        )
                        if (sampleBitmap != null) {
                            pendingCropBitmap = sampleBitmap
                            showCropDialog = true
                        } else {
                            viewModel.selectSamplePhoto()
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Sample Photo",
                        tint = GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Try with Built-in Blurry Sample Photo",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Selected Photo Card Preview
            selectedFile?.let { file ->
                SelectedPhotoPreviewCard(
                    file = file,
                    isSample = isSamplePhoto,
                    detectedCategory = detectedCategory,
                    isAnalyzing = isAnalyzing,
                    onCropClick = {
                        if (file.exists()) {
                            val bitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromFile(file.absolutePath, 2048, 2048)
                            if (bitmap != null) {
                                pendingCropBitmap = bitmap
                                showCropDialog = true
                            }
                        }
                    },
                    onClearClick = { viewModel.setSelectedFile(File(""), false) }
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            // AI Editing Engine Selector Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI EDITING ENGINE",
                                color = CyanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Surface(
                            color = PrimaryViolet.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = currentEngineMode.badge,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Engine Selection Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EnhanceEngineMode.values().forEach { mode ->
                            val isSelected = mode == currentEngineMode
                            Surface(
                                color = if (isSelected) PrimaryViolet else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) CyanAccent else Color.White.copy(alpha = 0.15f)
                                ),
                                modifier = Modifier.clickable { viewModel.updateEngineMode(mode) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = mode.title,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.85f),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = mode.badge,
                                        color = if (isSelected) CyanAccent else Color.White.copy(alpha = 0.45f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = currentEngineMode.description,
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Enhance Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (selectedFile != null && selectedFile!!.exists()) {
                            showEnhanceAdDialog = true
                        }
                    },
                    enabled = selectedFile != null && selectedFile!!.exists(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("enhance_photo_now_button"),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (selectedFile != null) {
                                    Brush.horizontalGradient(
                                        listOf(PrimaryViolet, CyanAccent, MagentaAccent)
                                    )
                                } else {
                                    Brush.linearGradient(listOf(Color.Gray, Color.DarkGray))
                                },
                                shape = RoundedCornerShape(28.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Enhance",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (selectedFile != null) "ENHANCE PHOTO NOW" else "SELECT A PHOTO TO ENHANCE",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // MREC Banner Test Ad
            MrecAdView(
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showCropDialog && pendingCropBitmap != null) {
        CropPageDialog(
            pageIndex = 0,
            rawBitmap = pendingCropBitmap!!,
            onDismiss = {
                showCropDialog = false
                pendingCropBitmap = null
            },
            onApplyCrop = { cropped ->
                val croppedFile = saveBitmapToTempFile(context, cropped)
                viewModel.setSelectedFile(croppedFile, isSample = false)
                showCropDialog = false
                pendingCropBitmap = null
            }
        )
    }

    // Rewarded Test Ad Confirmation Popup to Enhance Image
    if (showEnhanceAdDialog) {
        WatchAdConfirmationDialog(
            title = "Watch Ad to Enhance Image",
            description = "AI Photo Enhancement will process in the background while you watch a short rewarded ad.",
            confirmButtonText = "Watch Ad & Enhance",
            icon = Icons.Filled.AutoAwesome,
            onDismiss = { showEnhanceAdDialog = false },
            onConfirm = {
                showEnhanceAdDialog = false
                // Start enhancement immediately in the background and navigate to processing screen
                viewModel.startEnhancement()
                // Simultaneously play the rewarded test ad
                if (activity != null) {
                    RewardedAdManager.showAd(activity)
                }
            }
        )
    }
}

@Composable
fun HeroBannerCard(onTryDemoClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF2A114D),
                            Color(0xFF13092B),
                            Color(0xFF003844)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.horizontalGradient(listOf(PrimaryViolet, CyanAccent)),
                    RoundedCornerShape(24.dp)
                )
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.7f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = CyanAccent.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "✨ REPLICATE CODEFORMER AI",
                        color = CyanAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Restore Blurry & Compressed Photos",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp
                )

                Text(
                    text = "One-click 4K super resolution for old, WhatsApp & pixelated portraits.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }

            // Decorative Sparkle Icon
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = CyanAccent.copy(alpha = 0.8f),
                    modifier = Modifier.size(64.dp)
                )
            }
        }
    }
}

@Composable
fun PhotoSourceButton(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
            .height(84.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun SelectedPhotoPreviewCard(
    file: File,
    isSample: Boolean,
    detectedCategory: ImageCategory?,
    isAnalyzing: Boolean,
    onCropClick: () -> Unit,
    onClearClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = file,
                    contentDescription = "Selected Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSample) "Sample Photo (Demo)" else file.name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val fileSizeMb = file.length() / (1024f * 1024f)
                    Text(
                        text = "Size: ${String.format(Locale.US, "%.2f MB", fileSizeMb)} ${if (fileSizeMb > 15f) "(Auto-compress)" else ""}",
                        color = if (fileSizeMb > 15f) GoldAccent else Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCropClick) {
                        Icon(
                            imageVector = Icons.Filled.Crop,
                            contentDescription = "Crop photo",
                            tint = CyanAccent
                        )
                    }
                    IconButton(onClick = onClearClick) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove photo",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

            Spacer(modifier = Modifier.height(12.dp))

            // AI Routing Analysis Box
            if (isAnalyzing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = CyanAccent,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "ML Kit analyzing photo type...",
                        color = CyanAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                val category = detectedCategory ?: ImageCategory.FACE
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimaryViolet.copy(alpha = 0.25f))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Detected Type",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val typeIcon = when (category) {
                                    ImageCategory.FACE -> Icons.Filled.Face
                                    ImageCategory.DOCUMENT -> Icons.Filled.Description
                                    ImageCategory.NORMAL_PHOTO -> Icons.Filled.Image
                                }
                                Icon(
                                    imageVector = typeIcon,
                                    contentDescription = category.typeName,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• ${category.typeName}",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            color = CyanAccent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "AUTO ROUTED",
                                color = CyanAccent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Selected AI Model",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = category.selectedModelText,
                        color = GoldAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = category.description,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun RecentHistoryCard(
    entity: EnhancementHistoryEntity,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(130.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column {
                AsyncImage(
                    model = File(entity.enhancedImagePath),
                    contentDescription = "History Item",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                )

                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = formatDate(entity.timestamp),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${entity.enhancedWidth} x ${entity.enhancedHeight}",
                        color = CyanAccent,
                        fontSize = 10.sp
                    )
                }
            }

            // Delete Button
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GlassCardBackgroundColor(): Color {
    return MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
}

private fun copyUriToFile(context: Context, uri: Uri): File? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val tempFile = File(context.cacheDir, "picked_${System.currentTimeMillis()}.jpg")
        FileOutputStream(tempFile).use { out ->
            inputStream.copyTo(out)
        }
        tempFile
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun saveBitmapToTempFile(context: Context, bitmap: Bitmap): File {
    val file = File(context.cacheDir, "cropped_enhancer_${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
    }
    return file
}
