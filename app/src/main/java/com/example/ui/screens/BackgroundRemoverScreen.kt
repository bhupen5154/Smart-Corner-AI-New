package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.graphics.Bitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.icons.AppIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.MrecAdView
import com.example.ui.components.PulseProgressRing
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.PrimaryViolet
import com.example.ui.viewmodel.BackgroundRemoverViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundRemoverScreen(
    viewModel: BackgroundRemoverViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val originalBitmap by viewModel.originalBitmap.collectAsState()
    val cutoutBitmap by viewModel.cutoutBitmap.collectAsState()
    val composedBitmap by viewModel.composedBitmap.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val selectedBgColor by viewModel.selectedBgColor.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var showOriginalPreview by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Prewarm Google Play Services subject segmentation module when screen opens
    LaunchedEffect(Unit) {
        viewModel.prewarm()
        viewModel.toastEvent.collectLatest { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Gallery Picker launcher (decodes off Main thread with EXIF orientation)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    com.example.utils.BitmapUtils.decodeSampledBitmapFromUri(
                        context = context,
                        uri = selectedUri,
                        reqWidth = 2048,
                        reqHeight = 2048,
                        applyExif = true
                    )
                }
                if (bitmap != null) {
                    pendingCropBitmap = bitmap
                    showCropDialog = true
                } else {
                    viewModel.processImageUri(context, selectedUri)
                }
            }
        }
    }

    // Custom Background Image picker launcher
    val bgImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            coroutineScope.launch {
                val bgBitmap = withContext(Dispatchers.IO) {
                    com.example.utils.BitmapUtils.decodeSampledBitmapFromUri(
                        context = context,
                        uri = selectedUri,
                        reqWidth = 2048,
                        reqHeight = 2048,
                        applyExif = true
                    )
                }
                viewModel.selectBackgroundImage(bgBitmap)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.ContentCut,
                            contentDescription = null,
                            tint = MagentaAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Background Remover",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("bg_remover_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (originalBitmap != null) {
                        IconButton(
                            onClick = {
                                pendingCropBitmap = originalBitmap
                                showCropDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.Crop,
                                contentDescription = "Crop Image",
                                tint = MagentaAccent
                            )
                        }
                    }
                    if (cutoutBitmap != null) {
                        IconButton(
                            onClick = { viewModel.reset() },
                            modifier = Modifier.testTag("bg_remover_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
            if (isProcessing) {
                // Processing State
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PulseProgressRing(
                        progress = 0.75f,
                        modifier = Modifier.size(120.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Removing Background...",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Processing locally using AI Subject Segmentation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            } else if (cutoutBitmap == null) {
                // Empty / Image Picker State
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("select_photo_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(72.dp),
                                shape = CircleShape,
                                color = MagentaAccent.copy(alpha = 0.15f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = MagentaAccent,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Upload Photo",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = "Select an image from your device to automatically detect subject and remove background.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
                            )

                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("pick_image_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MagentaAccent
                                )
                            ) {
                                Icon(
                                    imageVector = AppIcons.Image,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Choose Photo from Gallery",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Sample Photo Option
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sample_photo_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Try with Sample Image",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Test background removal immediately with built-in portrait sample.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            OutlinedButton(
                                onClick = {
                                    val sampleBitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromResource(
                                        context.resources,
                                        com.example.R.drawable.ic_card_02,
                                        1024,
                                        1024
                                    )
                                    if (sampleBitmap != null) {
                                        pendingCropBitmap = sampleBitmap
                                        showCropDialog = true
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Try Sample")
                            }
                        }
                    }
                }
            } else {
                // Processed Result State
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Preview Card (moderately sized so details are clear and buttons fit above MREC ad)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(225.dp)
                            .testTag("cutout_preview_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (selectedBgColor == null) Modifier.checkerboard() else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val activeBitmap = if (showOriginalPreview) originalBitmap else (composedBitmap ?: cutoutBitmap)
                            activeBitmap?.let { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Cutout Result",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            // View Toggle Button (Original vs Cutout)
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clickable { showOriginalPreview = !showOriginalPreview },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = if (showOriginalPreview) "Original" else "Cutout",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Background Options Palette
                    Text(
                        text = "Background Style",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 2.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Option 1: Transparent Checkerboard
                        ColorChoiceChip(
                            isTransparent = true,
                            isSelected = selectedBgColor == null,
                            onClick = { viewModel.selectBackgroundColor(null) }
                        )

                        // Option 2: White
                        ColorChoiceChip(
                            color = Color.White,
                            isSelected = selectedBgColor == Color.White.toArgb(),
                            onClick = { viewModel.selectBackgroundColor(Color.White.toArgb()) }
                        )

                        // Option 3: Studio Black
                        ColorChoiceChip(
                            color = Color(0xFF121212),
                            isSelected = selectedBgColor == Color(0xFF121212).toArgb(),
                            onClick = { viewModel.selectBackgroundColor(Color(0xFF121212).toArgb()) }
                        )

                        // Option 4: Soft Grey
                        ColorChoiceChip(
                            color = Color(0xFFE0E0E0),
                            isSelected = selectedBgColor == Color(0xFFE0E0E0).toArgb(),
                            onClick = { viewModel.selectBackgroundColor(Color(0xFFE0E0E0).toArgb()) }
                        )

                        // Option 5: Soft Blue
                        ColorChoiceChip(
                            color = Color(0xFFBBDEFB),
                            isSelected = selectedBgColor == Color(0xFFBBDEFB).toArgb(),
                            onClick = { viewModel.selectBackgroundColor(Color(0xFFBBDEFB).toArgb()) }
                        )

                        // Option 6: Violet Accent
                        ColorChoiceChip(
                            color = PrimaryViolet,
                            isSelected = selectedBgColor == PrimaryViolet.toArgb(),
                            onClick = { viewModel.selectBackgroundColor(PrimaryViolet.toArgb()) }
                        )

                        // Option 7: Custom Image Background
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { bgImageLauncher.launch("image/*") },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.AddPhotoAlternate,
                                    contentDescription = "Add custom background image",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Primary Actions Row: Both Buttons in a Single Line
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("select_another_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Select Another",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { viewModel.saveResultToGallery(context) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("save_cutout_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MagentaAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save PNG",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                fontSize = 12.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Persistent MREC Ad
        MrecAdView()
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
                viewModel.processCroppedBitmap(context, cropped)
                showCropDialog = false
                pendingCropBitmap = null
            }
        )
    }
}

}

@Composable
private fun ColorChoiceChip(
    color: Color = Color.Transparent,
    isTransparent: Boolean = false,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) MagentaAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = CircleShape
            )
            .clickable { onClick() }
            .then(
                if (isTransparent) Modifier.checkerboard(squareSizeDp = 6.dp) else Modifier.background(color)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = if (isTransparent || color == Color.White || color == Color(0xFFE0E0E0) || color == Color(0xFFBBDEFB)) Color.Black else Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun Modifier.checkerboard(
    squareSizeDp: Dp = 8.dp,
    color1: Color = Color(0xFFD0D0D0),
    color2: Color = Color(0xFFFFFFFF)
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
