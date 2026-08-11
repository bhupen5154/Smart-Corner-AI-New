package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MrecAdView
import com.example.ui.viewmodel.PassportBgColor
import com.example.ui.viewmodel.PassportBorderOption
import com.example.ui.viewmodel.PassportPhotoUiState
import com.example.ui.viewmodel.PassportPhotoViewModel
import com.example.ui.viewmodel.PassportSize
import com.example.ui.viewmodel.PassportUiEvent
import com.example.ui.viewmodel.PhotoFinish
import kotlinx.coroutines.flow.collectLatest
import java.io.File
import java.io.FileOutputStream

// Dark Premium Theme Colors
private val BackgroundDark = Color(0xFF090A1A)
private val CardBackground = Color(0xFF13152E)
private val CardBorder = Color(0xFF21244A)
private val AccentPurple = Color(0xFF7C3AED)
private val AccentPurpleGlow = Color(0xFFA78BFA)
private val CyanAccent = Color(0xFF0284C7)
private val GreenSuccess = Color(0xFF10B981)
private val GoldAccent = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassportPhotoScreen(
    viewModel: PassportPhotoViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var showHelpDialog by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }

    // Launchers for Gallery and Camera
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.onImageSelected(context, it)
            showCropDialog = true
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            try {
                val tempFile = File.createTempFile("passport_cam_", ".jpg", context.cacheDir)
                FileOutputStream(tempFile).use { out ->
                    it.compress(Bitmap.CompressFormat.JPEG, 100, out)
                }
                viewModel.onImageSelected(context, Uri.fromFile(tempFile))
                showCropDialog = true
            } catch (e: Exception) {
                Toast.makeText(context, "Error reading camera image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Camera permission required to take photo", Toast.LENGTH_SHORT).show()
        }
    }

    // Handle Toast & Share events
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is PassportUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is PassportUiEvent.ShareImage -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Passport Photo"))
                }
            }
        }
    }

    // MAIN ROOT LAYOUT (Matches reference screenshot layout)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        // 1. Top App Bar
        TopAppBarSection(
            onBackClick = onBackClick,
            onHelpClick = { showHelpDialog = true }
        )

        // 2. Main Content Area (Scrollable to fit comfortably on any screen height)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Source Selection Cards (Select Photo / Open Camera)
            UploadSourceSection(
                onSelectGallery = { galleryLauncher.launch("image/*") },
                onOpenCamera = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
            )

            // Main Content Row (Left Crop Preview & Toolbar + Right Settings Cards)
            CropAndRightOptionsSection(
                uiState = uiState,
                viewModel = viewModel,
                onCropClick = { showCropDialog = true }
            )

            // Print Layout Preview Section
            PrintLayoutSelectionSection(
                uiState = uiState,
                onSelectSize = { viewModel.setPassportSize(it) }
            )

            // Bottom Action Buttons (Save Photo, Share, Print)
            ExportActionButtonsSection(
                onSave = { viewModel.saveImage(context, "JPG") },
                onShare = { viewModel.shareImage(context) },
                onPrint = { viewModel.printImage(context) }
            )

            Spacer(modifier = Modifier.height(4.dp))
        }

        // 3. Fixed MREC Ad at bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF070814))
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            MrecAdView()
        }
    }

    // Help Dialog
    if (showHelpDialog) {
        HelpDialog(onDismiss = { showHelpDialog = false })
    }

    // Interactive Crop Dialog (Reused unified crop engine)
    if (showCropDialog && uiState.originalBitmap != null) {
        CropPageDialog(
            pageIndex = 0,
            rawBitmap = uiState.originalBitmap!!,
            onDismiss = { showCropDialog = false },
            onApplyCrop = { cropped ->
                viewModel.setCroppedBitmap(cropped)
                showCropDialog = false
            }
        )
    }
}

@Composable
private fun TopAppBarSection(
    onBackClick: () -> Unit,
    onHelpClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = "Passport Photo",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Professional Passport Photo Maker",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }
        }

        TextButton(onClick = onHelpClick) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.HelpOutline,
                    contentDescription = "Help",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Help", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun UploadSourceSection(
    onSelectGallery: () -> Unit,
    onOpenCamera: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Select Photo Card
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clickable { onSelectGallery() },
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF6D28D9), Color(0xFF4C1D95))
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Select Photo",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Select Photo",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choose from gallery",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        // Open Camera Card
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clickable { onOpenCamera() },
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0284C7), Color(0xFF0369A1))
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = "Open Camera",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Open Camera",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Take new photo",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStatePlaceholderCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Studio Ready",
                tint = AccentPurpleGlow,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Professional Passport Photo Studio",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Select or capture a photo above to automatically frame, enhance, and generate 300 DPI print-ready passport sheets.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun CropAndRightOptionsSection(
    uiState: PassportPhotoUiState,
    viewModel: PassportPhotoViewModel,
    onCropClick: () -> Unit
) {
    var bgMenuExpanded by remember { mutableStateOf(false) }
    var borderMenuExpanded by remember { mutableStateOf(false) }

    var currentZoom by remember { mutableFloatStateOf(1f) }
    var currentPanX by remember { mutableFloatStateOf(0f) }
    var currentPanY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(uiState.zoomScale, uiState.panOffsetX, uiState.panOffsetY) {
        currentZoom = uiState.zoomScale
        currentPanX = uiState.panOffsetX
        currentPanY = uiState.panOffsetY
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // LEFT COLUMN: Photo Preview Box with 2-finger zoom and pan
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0A0B18))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (uiState.zoomScale > 1.1f) {
                                        viewModel.resetCropAndAdjustments()
                                    } else {
                                        viewModel.updateZoom(1.5f)
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newZoom = (currentZoom * zoom).coerceIn(0.5f, 3.5f)
                                val newPanX = currentPanX + pan.x
                                val newPanY = currentPanY + pan.y
                                currentZoom = newZoom
                                currentPanX = newPanX
                                currentPanY = newPanY
                                viewModel.updateZoom(newZoom)
                                viewModel.updatePan(newPanX, newPanY)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isProcessing) {
                        CircularProgressIndicator(color = AccentPurple, modifier = Modifier.size(28.dp))
                    } else if (uiState.finalRenderedBitmap != null) {
                        Image(
                            bitmap = uiState.finalRenderedBitmap.asImageBitmap(),
                            contentDescription = "Cropped Preview",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = if (uiState.flipHorizontal) -1f else 1f
                                    scaleY = if (uiState.flipVertical) -1f else 1f
                                }
                        )

                        // Fixed Crop Frame Guidelines Overlay
                        CropFrameOverlay()

                        // Face Detected Badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        ) {
                            Surface(
                                color = if (uiState.isFaceDetected) GreenSuccess.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(20.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (uiState.isFaceDetected) GreenSuccess else Color.Gray
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = if (uiState.isFaceDetected) GreenSuccess else Color.Gray,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (uiState.isFaceDetected) "Face Detected" else "Manual Adjust",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // RIGHT COLUMN: Background, Border Cards
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // BACKGROUND CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Background",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Box {
                            val isOriginal = !uiState.removeBackground
                            val bgLabel = when {
                                isOriginal -> "Original Photo"
                                uiState.selectedBgColor == PassportBgColor.WHITE -> "White"
                                uiState.selectedBgColor == PassportBgColor.LIGHT_GRAY -> "Light Gray"
                                uiState.selectedBgColor == PassportBgColor.BLUE -> "Sky Blue"
                                uiState.selectedBgColor == PassportBgColor.RED -> "Red"
                                else -> "White"
                            }

                            DropdownSelectorRow(
                                leadingComposable = {
                                    if (isOriginal) {
                                        Icon(
                                            imageVector = Icons.Filled.AddPhotoAlternate,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        val circleColor = when (uiState.selectedBgColor) {
                                            PassportBgColor.WHITE -> Color.White
                                            PassportBgColor.LIGHT_GRAY -> Color(0xFFE5E7EB)
                                            PassportBgColor.BLUE -> Color(0xFF1D4ED8)
                                            PassportBgColor.RED -> Color(0xFFDC2626)
                                            else -> Color.White
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(circleColor)
                                                .border(0.5.dp, Color.Gray, CircleShape)
                                        )
                                    }
                                },
                                text = bgLabel,
                                onClick = { bgMenuExpanded = true }
                            )

                            DropdownMenu(
                                expanded = bgMenuExpanded,
                                onDismissRequest = { bgMenuExpanded = false },
                                modifier = Modifier.background(Color(0xFF1C1E3A))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Original Photo", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.AddPhotoAlternate,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    onClick = {
                                        viewModel.useOriginalBackground()
                                        bgMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("White", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .border(0.5.dp, Color.Gray, CircleShape)
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBackgroundColor(PassportBgColor.WHITE)
                                        bgMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Light Gray", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFE5E7EB))
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBackgroundColor(PassportBgColor.LIGHT_GRAY)
                                        bgMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sky Blue", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1D4ED8))
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBackgroundColor(PassportBgColor.BLUE)
                                        bgMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Red", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFDC2626))
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBackgroundColor(PassportBgColor.RED)
                                        bgMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // BORDER CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Border",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Box {
                            val (borderLabel, borderBoxColor) = when (uiState.borderOption) {
                                PassportBorderOption.WHITE -> Pair("White Border", Color.White)
                                PassportBorderOption.BLACK -> Pair("Black Border", Color.Black)
                                PassportBorderOption.NONE -> Pair("No Border", Color.Transparent)
                                PassportBorderOption.CUSTOM -> Pair("Custom Border", Color.Gray)
                            }

                            DropdownSelectorRow(
                                leadingComposable = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(borderBoxColor)
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                                    )
                                },
                                text = borderLabel,
                                onClick = { borderMenuExpanded = true }
                            )

                            DropdownMenu(
                                expanded = borderMenuExpanded,
                                onDismissRequest = { borderMenuExpanded = false },
                                modifier = Modifier.background(Color(0xFF1C1E3A))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("White Border", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color.White)
                                                .border(1.dp, Color.Gray, RoundedCornerShape(3.dp))
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBorderOption(PassportBorderOption.WHITE)
                                        borderMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Black Border", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color.Black)
                                                .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBorderOption(PassportBorderOption.BLACK)
                                        borderMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("No Border", color = Color.White, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .border(1.dp, Color.Gray, RoundedCornerShape(3.dp))
                                        )
                                    },
                                    onClick = {
                                        viewModel.setBorderOption(PassportBorderOption.NONE)
                                        borderMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // TOOLBAR UNDER PHOTO PREVIEW (5 Tool Buttons in Horizontal Row)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HorizontalToolButton(
                icon = Icons.Filled.Crop,
                label = "Crop",
                isSelected = true,
                onClick = onCropClick,
                modifier = Modifier.weight(1f)
            )
            HorizontalToolButton(
                icon = Icons.Filled.RotateRight,
                label = "Rotate",
                isSelected = false,
                onClick = { viewModel.rotateRight() },
                modifier = Modifier.weight(1f)
            )
            HorizontalToolButton(
                icon = Icons.Filled.Flip,
                label = "Flip",
                isSelected = false,
                onClick = { viewModel.toggleFlipHorizontal() },
                modifier = Modifier.weight(1f)
            )
            HorizontalToolButton(
                icon = Icons.Filled.AutoAwesome,
                label = "Auto",
                isSelected = false,
                onClick = { viewModel.autoCrop() },
                modifier = Modifier.weight(1f)
            )
            HorizontalToolButton(
                icon = Icons.Filled.Refresh,
                label = "Reset",
                isSelected = false,
                onClick = { viewModel.resetCropAndAdjustments() },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PassportSizeOptionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    isCustom: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AccentPurple.copy(alpha = 0.25f) else Color(0xFF1E203B),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) AccentPurpleGlow else Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isCustom) {
                Icon(
                    imageVector = Icons.Filled.Crop,
                    contentDescription = "Custom",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Custom",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 8.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun DropdownSelectorRow(
    leadingComposable: @Composable () -> Unit,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF1E203B),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                leadingComposable()
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "v",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HorizontalToolButton(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AccentPurple.copy(alpha = 0.3f) else Color(0xFF1C1E3A),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) AccentPurpleGlow else Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CropFrameOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 3x3 Dashed Guide Lines
        val strokeWidth = 1.dp.toPx()
        val pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

        // Vertical lines
        drawLine(
            color = Color.White.copy(alpha = 0.4f),
            start = Offset(w / 3f, 0f),
            end = Offset(w / 3f, h),
            strokeWidth = strokeWidth,
            pathEffect = pathEffect
        )
        drawLine(
            color = Color.White.copy(alpha = 0.4f),
            start = Offset(w * 2f / 3f, 0f),
            end = Offset(w * 2f / 3f, h),
            strokeWidth = strokeWidth,
            pathEffect = pathEffect
        )

        // Horizontal lines
        drawLine(
            color = Color.White.copy(alpha = 0.4f),
            start = Offset(0f, h / 3f),
            end = Offset(w, h / 3f),
            strokeWidth = strokeWidth,
            pathEffect = pathEffect
        )
        drawLine(
            color = Color.White.copy(alpha = 0.4f),
            start = Offset(0f, h * 2f / 3f),
            end = Offset(w, h * 2f / 3f),
            strokeWidth = strokeWidth,
            pathEffect = pathEffect
        )

        // White Corner Brackets
        val cornerLen = 20.dp.toPx()
        val cornerStroke = 3.dp.toPx()
        val cornerColor = Color.White

        // Top-Left
        drawLine(cornerColor, Offset(0f, 0f), Offset(cornerLen, 0f), cornerStroke)
        drawLine(cornerColor, Offset(0f, 0f), Offset(0f, cornerLen), cornerStroke)

        // Top-Right
        drawLine(cornerColor, Offset(w, 0f), Offset(w - cornerLen, 0f), cornerStroke)
        drawLine(cornerColor, Offset(w, 0f), Offset(w, cornerLen), cornerStroke)

        // Bottom-Left
        drawLine(cornerColor, Offset(0f, h), Offset(cornerLen, h), cornerStroke)
        drawLine(cornerColor, Offset(0f, h), Offset(0f, h - cornerLen), cornerStroke)

        // Bottom-Right
        drawLine(cornerColor, Offset(w, h), Offset(w - cornerLen, h), cornerStroke)
        drawLine(cornerColor, Offset(w, h), Offset(w, h - cornerLen), cornerStroke)
    }
}

@Composable
private fun CropToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1C1E3A),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PassportSizeChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) AccentPurple else Color(0xFF1E203B),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) AccentPurpleGlow else Color.Transparent
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BackgroundColorCircle(
    color: Color,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    isMore: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isMore) Brush.sweepGradient(
                        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                    ) else Brush.linearGradient(listOf(color, color))
                )
                .border(
                    if (isSelected) 2.5.dp else 1.dp,
                    if (isSelected) AccentPurpleGlow else Color.Gray.copy(alpha = 0.4f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (color == Color.White && !isMore) Color.Black else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun BorderChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AccentPurple else Color(0xFF1E203B),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) AccentPurpleGlow else Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ThicknessDropdownSelector(
    currentThickness: Float,
    onThicknessSelected: (Float) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val thicknessOptions = listOf(0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f)

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF1E203B),
            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thickness: ${String.format("%.1f", currentThickness)} mm",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp
                )
                Text(
                    text = "▼",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.sp
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(CardBackground)
        ) {
            thicknessOptions.forEach { thickness ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${thickness} mm",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    },
                    onClick = {
                        onThicknessSelected(thickness)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PrintLayoutSelectionSection(
    uiState: PassportPhotoUiState,
    onSelectSize: (PassportSize) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Text(
                text = "Print Layout Preview",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Single (1 Photo)
                PrintLayoutPreviewCard(
                    title = "Single",
                    subtitle = "1 Photo",
                    cols = 1,
                    rows = 1,
                    isSelected = uiState.selectedSize == PassportSize.SINGLE_35_45_MM || uiState.selectedSize == PassportSize.SINGLE_2_2_INCH,
                    onClick = { onSelectSize(PassportSize.SINGLE_35_45_MM) },
                    sampleBitmap = uiState.singlePassportBitmap
                )

                // 2. 4 x 6 in (8 Photos) -> 4 columns x 2 rows
                PrintLayoutPreviewCard(
                    title = "4 × 6 in",
                    subtitle = "8 Photos",
                    cols = 4,
                    rows = 2,
                    isSelected = uiState.selectedSize == PassportSize.SHEET_4X6,
                    onClick = { onSelectSize(PassportSize.SHEET_4X6) },
                    sampleBitmap = uiState.singlePassportBitmap
                )

                // 3. A5 Size (16 Photos) -> 4 columns x 4 rows
                PrintLayoutPreviewCard(
                    title = "A5 Size",
                    subtitle = "16 Photos",
                    cols = 4,
                    rows = 4,
                    isSelected = uiState.selectedSize == PassportSize.SHEET_A5,
                    onClick = { onSelectSize(PassportSize.SHEET_A5) },
                    sampleBitmap = uiState.singlePassportBitmap
                )

                // 4. A4 Size (32 Photos) -> 4 columns x 8 rows
                PrintLayoutPreviewCard(
                    title = "A4 Size",
                    subtitle = "32 Photos",
                    cols = 4,
                    rows = 8,
                    isSelected = uiState.selectedSize == PassportSize.SHEET_A4,
                    onClick = { onSelectSize(PassportSize.SHEET_A4) },
                    sampleBitmap = uiState.singlePassportBitmap
                )
            }
        }
    }
}

@Composable
private fun PrintLayoutPreviewCard(
    title: String,
    subtitle: String,
    cols: Int,
    rows: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    sampleBitmap: Bitmap?
) {
    Surface(
        modifier = Modifier
            .width(100.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF181A38),
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp,
            if (isSelected) AccentPurpleGlow else Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier.padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "($subtitle)",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 7.5.sp,
                        maxLines = 1
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(AccentPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Sheet Thumbnail Graphic Representation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Color.White, RoundedCornerShape(4.dp))
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    repeat(rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            repeat(cols) {
                                if (sampleBitmap != null) {
                                    Image(
                                        bitmap = sampleBitmap.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(0.5.dp)
                                            .aspectRatio(35f / 45f)
                                            .border(0.2.dp, Color.LightGray)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(0.5.dp)
                                            .aspectRatio(35f / 45f)
                                            .background(Color.LightGray)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoOptionsSection(
    uiState: PassportPhotoUiState,
    viewModel: PassportPhotoViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = "Photo Options",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptionChip(
                    label = "Auto Enhance",
                    checked = uiState.autoEnhanceFace,
                    onToggle = { viewModel.toggleAutoEnhanceFace(it) }
                )
                OptionChip(
                    label = "Sharpen",
                    checked = uiState.sharpenPhoto,
                    onToggle = { viewModel.toggleSharpenPhoto(it) }
                )
                OptionChip(
                    label = "Brightness Auto",
                    checked = uiState.brightnessAutoFix,
                    onToggle = { viewModel.toggleBrightnessFix(it) }
                )
                OptionChip(
                    label = "Center Face",
                    checked = uiState.centerFaceAutomatically,
                    onToggle = { viewModel.toggleCenterFaceAutomatically(it) }
                )
                OptionChip(
                    label = "Remove Background",
                    checked = uiState.removeBackground,
                    onToggle = { viewModel.toggleRemoveBackground(it) }
                )
            }
        }
    }
}

@Composable
private fun OptionChip(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onToggle(!checked) },
        shape = RoundedCornerShape(20.dp),
        color = if (checked) AccentPurple.copy(alpha = 0.2f) else Color(0xFF1E203B),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (checked) AccentPurpleGlow else Color.Gray.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (checked) AccentPurple else Color.Gray),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun OutputInfoSection(uiState: PassportPhotoUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = "Output Information",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            val bitmap = uiState.finalRenderedBitmap
            val widthPx = bitmap?.width ?: 413
            val heightPx = bitmap?.height ?: 531

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Photo Size", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                    Text("${uiState.selectedSize.mmWidth} × ${uiState.selectedSize.mmHeight} mm", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("Print Sheet", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                    Text(uiState.selectedSize.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("Resolution", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                    Text("300 DPI", color = GreenSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("Format", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                    Text("JPG / PNG", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ExportActionButtonsSection(
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // SAVE PHOTO (Primary Large Green Button)
        Button(
            onClick = onSave,
            modifier = Modifier
                .weight(1.3f)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(listOf(GreenSuccess, Color(0xFF047857))),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Save Photo",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Save Photo",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "High Quality (No Compression)",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }

        // SHARE PHOTO
        Button(
            onClick = onShare,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26284D)),
            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "Share Photo",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share Photo", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // PRINT PHOTO
        Button(
            onClick = onPrint,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1B4B)),
            border = androidx.compose.foundation.BorderStroke(1.dp, AccentPurpleGlow.copy(alpha = 0.5f))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Print,
                    contentDescription = "Print Photo",
                    tint = AccentPurpleGlow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Print Photo", color = AccentPurpleGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        title = {
            Text(
                text = "Passport Photo Maker Guide",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• Select or take a high-resolution photo with clear lighting.", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                Text("• ML Kit automatically centers your face to meet official guidelines (~60% head height).", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                Text("• Pinch to zoom, drag to move, and double tap to reset or fit.", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                Text("• Choose 35x45mm (EU/UK/Asia) or 2x2 Inch (US/Visa).", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                Text("• Select 4x6 (8 photos), A5 (16 photos), or A4 (32 photos) sheets to print multiple copies easily.", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it", color = AccentPurpleGlow, fontWeight = FontWeight.Bold)
            }
        }
    )
}
