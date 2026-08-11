package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowLeft
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.ui.components.MrecAdView
import com.example.ui.viewmodel.ImageToPdfViewModel
import com.example.utils.ImageFilterType
import com.example.utils.PdfGenerator
import com.example.utils.PdfMargin
import com.example.utils.PdfOrientation
import com.example.utils.PdfPageSize
import com.example.utils.PdfQuality
import com.example.utils.RewardedAdManager
import kotlinx.coroutines.flow.collectLatest

private val DarkBg = Color(0xFF090D16)
private val CardBg = Color(0xFF131929)
private val CardBorder = Color(0xFF1E273A)
private val AccentOrange = Color(0xFFF97316)

@Composable
fun ImageToPdfScreen(
    viewModel: ImageToPdfViewModel,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    // Preload Rewarded Ad
    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
    }

    // Collect Toast Messages
    LaunchedEffect(Unit) {
        viewModel.toastEvent.collectLatest { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val selectedImages by viewModel.selectedImages.collectAsState()
    val selectedPreviewIndex by viewModel.selectedPreviewIndex.collectAsState()
    val adjustScope by viewModel.adjustScope.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val brightness by viewModel.brightness.collectAsState()
    val contrast by viewModel.contrast.collectAsState()
    val details by viewModel.details.collectAsState()

    val orientation by viewModel.orientation.collectAsState()
    val pageSize by viewModel.pageSize.collectAsState()
    val margin by viewModel.margin.collectAsState()
    val quality by viewModel.quality.collectAsState()
    val filename by viewModel.filename.collectAsState()
    val isPasswordProtected by viewModel.isPasswordProtected.collectAsState()
    val password by viewModel.password.collectAsState()
    val confirmPassword by viewModel.confirmPassword.collectAsState()

    val livePreviewBitmap by viewModel.livePreviewBitmap.collectAsState()
    val isGeneratingPreview by viewModel.isGeneratingPreview.collectAsState()
    val isSaveConfirmDialogVisible by viewModel.isSaveConfirmDialogVisible.collectAsState()
    val isGeneratingPdf by viewModel.isGeneratingPdf.collectAsState()
    val isSuccessDialogVisible by viewModel.isSuccessDialogVisible.collectAsState()
    val savedResult by viewModel.savedResult.collectAsState()

    var showHelpDialog by remember { mutableStateOf(false) }
    var isAdjustSlidersVisible by remember { mutableStateOf(false) }
    var cropPageIndex by remember { mutableStateOf<Int?>(null) }

    // Image Picker Launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addImages(context, uris)
        }
    }

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            ImageToPdfCompactTopBar(
                onBackClick = onBackClick,
                onHelpClick = { showHelpDialog = true },
                onSettingsClick = onSettingsClick
            )
        }
    ) { paddingValues ->
        // Single Screen Root Layout (No Scroll View)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP SECTION: Add Images + Mini Thumbnails + Compact Preview & Filter / Adjust Sliders
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // 1. SELECT IMAGES BUTTON
                Button(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("select_images_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentOrange,
                        contentColor = Color.White
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "Select Images",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (selectedImages.isEmpty()) "Select Images" else "Add More Images (${selectedImages.size})",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        )
                    }
                }

                // MINI HORIZONTAL THUMBNAILS WITH DRAG & DROP REORDERING
                if (selectedImages.isNotEmpty()) {
                    DraggableThumbnailList(
                        selectedImages = selectedImages,
                        selectedPreviewIndex = selectedPreviewIndex,
                        onSelect = { viewModel.setSelectedPreviewIndex(it) },
                        onDelete = { viewModel.removeImage(it) },
                        onReorder = { from, to -> viewModel.reorderImage(from, to) }
                    )
                }

                // 2. LIVE PDF PREVIEW & FILTERS WITH ADJUST SCOPE & CROP BUTTON
                CompactPreviewAndFilterCard(
                    previewBitmap = livePreviewBitmap,
                    isLoading = isGeneratingPreview,
                    selectedFilter = selectedFilter,
                    onFilterSelected = { viewModel.setFilter(it) },
                    isAdjustVisible = isAdjustSlidersVisible,
                    onToggleAdjust = { isAdjustSlidersVisible = !isAdjustSlidersVisible },
                    brightness = brightness,
                    onBrightnessChange = { viewModel.setBrightness(it) },
                    contrast = contrast,
                    onContrastChange = { viewModel.setContrast(it) },
                    details = details,
                    onDetailsChange = { viewModel.setDetails(it) },
                    adjustScope = adjustScope,
                    onAdjustScopeChange = { viewModel.setAdjustScope(it) },
                    selectedPreviewIndex = selectedPreviewIndex,
                    totalCount = selectedImages.size,
                    onCropSelectedImage = { cropPageIndex = selectedPreviewIndex }
                )
            }

            // BOTTOM SECTION: SAVE PDF BUTTON (ABOVE) + MREC AD (BELOW)
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // SAVE PDF BUTTON (Placed ABOVE MREC Ad)
                Button(
                    onClick = { viewModel.showSaveConfirmDialog() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("save_pdf_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentOrange,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Save PDF",
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Save PDF (${selectedImages.size} Pages)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        )
                    }
                }

                // GOOGLE TEST MREC AD (Placed BELOW Save PDF Button)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                ) {
                    MrecAdView()
                }
            }
        }
    }

    // CROP PAGE DIALOG
    if (cropPageIndex != null && cropPageIndex!! in selectedImages.indices) {
        val idx = cropPageIndex!!
        val img = selectedImages[idx]
        CropPageDialog(
            pageIndex = idx,
            rawBitmap = img.rawBitmap,
            onDismiss = { cropPageIndex = null },
            onApplyCrop = { cropped ->
                viewModel.updateCroppedImage(idx, cropped)
                cropPageIndex = null
            }
        )
    }

    // SAVE POPUP (Includes Paper Size, Filename, Quality, Password Settings)
    if (isSaveConfirmDialogVisible) {
        SaveConfirmationDialog(
            previewBitmap = livePreviewBitmap,
            imageCount = selectedImages.size,
            pageSize = pageSize,
            onPageSizeChange = { viewModel.setPageSize(it) },
            orientation = orientation,
            onOrientationChange = { viewModel.setOrientation(it) },
            quality = quality,
            onQualityChange = { viewModel.setQuality(it) },
            fileName = filename,
            onFileNameChange = { viewModel.setFilename(it) },
            isPasswordProtected = isPasswordProtected,
            onPasswordProtectedChange = { viewModel.setPasswordProtected(it) },
            password = password,
            onPasswordChange = { viewModel.setPassword(it) },
            confirmPassword = confirmPassword,
            onConfirmPasswordChange = { viewModel.setConfirmPassword(it) },
            estimatedSize = viewModel.getEstimatedSizeMb(),
            onDismiss = { viewModel.hideSaveConfirmDialog() },
            onWatchAdAndSave = {
                if (activity != null) {
                    RewardedAdManager.showAd(activity) {
                        viewModel.validateAndSavePdf(context)
                    }
                } else {
                    viewModel.validateAndSavePdf(context)
                }
            }
        )
    }

    // GENERATING PDF LOADING DIALOG
    if (isGeneratingPdf) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBg,
                tonalElevation = 8.dp,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = AccentOrange, modifier = Modifier.size(32.dp))
                    Text(
                        text = "Generating PDF...",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    )
                }
            }
        }
    }

    // SUCCESS DIALOG
    if (isSuccessDialogVisible && savedResult != null) {
        val result = savedResult!!
        Dialog(onDismissRequest = { viewModel.hideSuccessDialog() }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Success",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(46.dp)
                    )

                    Text(
                        text = "PDF Saved Successfully!",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    )

                    Text(
                        text = "File: ${result.file?.name ?: filename}\nPages: ${result.pageCount} • Size: ${String.format("%.1f MB", result.estimatedSizeMb)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    HorizontalDivider(color = CardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                result.file?.let { PdfGenerator.openPdf(context, it) }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = "Open", modifier = Modifier.size(14.dp))
                                Text("Open", fontSize = 12.sp)
                            }
                        }

                        Button(
                            onClick = {
                                result.file?.let { PdfGenerator.sharePdf(context, it) }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(14.dp))
                                Text("Share", fontSize = 12.sp)
                            }
                        }
                    }

                    TextButton(
                        onClick = { viewModel.hideSuccessDialog() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Done", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // HELP DIALOG
    if (showHelpDialog) {
        Dialog(onDismissRequest = { showHelpDialog = false }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Image to PDF Guide",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Text(
                        text = "1. Tap 'Select Images' to choose photos.\n" +
                                "2. Apply Docs enhance or B&W document filter.\n" +
                                "3. Adjust brightness & contrast if needed.\n" +
                                "4. Tap 'Save PDF' to set paper size, name, password & export.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    )

                    Button(
                        onClick = { showHelpDialog = false },
                        modifier = Modifier.align(Alignment.End),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                    ) {
                        Text("OK", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageToPdfCompactTopBar(
    onBackClick: () -> Unit,
    onHelpClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBg)
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "Image to PDF",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 16.sp
                )
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onHelpClick, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.HelpOutline,
                    contentDescription = "Help",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onSettingsClick, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DraggableThumbnailList(
    selectedImages: List<com.example.ui.viewmodel.SelectedPdfImage>,
    selectedPreviewIndex: Int,
    onSelect: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onReorder: (Int, Int) -> Unit
) {
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val itemWidthPx = with(density) { 58.dp.toPx() }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pages (${selectedImages.size})",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = AccentOrange,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Hold & drag to reorder",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = AccentOrange,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(selectedImages, key = { _, item -> item.id }) { index, item ->
                val isBeingDragged = draggingIndex == index
                val itemOffsetX = if (isBeingDragged) dragOffsetX else 0f

                Box(
                    modifier = Modifier
                        .zIndex(if (isBeingDragged) 10f else 1f)
                        .graphicsLayer {
                            translationX = itemOffsetX
                            scaleX = if (isBeingDragged) 1.1f else 1.0f
                            scaleY = if (isBeingDragged) 1.1f else 1.0f
                            shadowElevation = if (isBeingDragged) 10f else 0f
                        }
                        .pointerInput(index, selectedImages.size) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingIndex = index
                                    dragOffsetX = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetX += dragAmount.x
                                    val currentIdx = draggingIndex ?: return@detectDragGesturesAfterLongPress

                                    if (dragOffsetX > itemWidthPx * 0.5f && currentIdx < selectedImages.size - 1) {
                                        onReorder(currentIdx, currentIdx + 1)
                                        draggingIndex = currentIdx + 1
                                        dragOffsetX -= itemWidthPx
                                    } else if (dragOffsetX < -itemWidthPx * 0.5f && currentIdx > 0) {
                                        onReorder(currentIdx, currentIdx - 1)
                                        draggingIndex = currentIdx - 1
                                        dragOffsetX += itemWidthPx
                                    }
                                },
                                onDragEnd = {
                                    draggingIndex = null
                                    dragOffsetX = 0f
                                },
                                onDragCancel = {
                                    draggingIndex = null
                                    dragOffsetX = 0f
                                }
                            )
                        }
                ) {
                    MiniImageThumbnail(
                        index = index,
                        image = item,
                        isSelected = index == selectedPreviewIndex,
                        isDragging = isBeingDragged,
                        onSelect = { onSelect(index) },
                        onDelete = { onDelete(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniImageThumbnail(
    index: Int,
    image: com.example.ui.viewmodel.SelectedPdfImage,
    isSelected: Boolean,
    isDragging: Boolean = false,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(52.dp)
            .height(66.dp)
            .border(
                width = if (isDragging) 2.dp else if (isSelected) 2.dp else 1.dp,
                color = if (isDragging || isSelected) AccentOrange else CardBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onSelect() },
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                bitmap = image.processedBitmap.asImageBitmap(),
                contentDescription = "Page ${index + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Page Number Badge (Top-Left)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(2.dp),
                shape = RoundedCornerShape(3.dp),
                color = if (isSelected) AccentOrange else Color.Black.copy(alpha = 0.75f)
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp
                    ),
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                )
            }

            // PROMINENT DELETE BUTTON (Top-Right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDC2626))
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Page ${index + 1}",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }

            // Bottom Drag Handle Bar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = "Drag Handle",
                    tint = if (isDragging) AccentOrange else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactPreviewAndFilterCard(
    previewBitmap: android.graphics.Bitmap?,
    isLoading: Boolean,
    selectedFilter: ImageFilterType,
    onFilterSelected: (ImageFilterType) -> Unit,
    isAdjustVisible: Boolean,
    onToggleAdjust: () -> Unit,
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
    contrast: Float,
    onContrastChange: (Float) -> Unit,
    details: Float,
    onDetailsChange: (Float) -> Unit,
    adjustScope: com.example.ui.viewmodel.AdjustScope,
    onAdjustScopeChange: (com.example.ui.viewmodel.AdjustScope) -> Unit,
    selectedPreviewIndex: Int,
    totalCount: Int,
    onCropSelectedImage: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CardBorder, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Live Preview Box (Enlarged)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0B101D))
                    .border(0.5.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.8f, 3f)
                            offsetX += pan.x
                            offsetY += pan.y
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = AccentOrange, modifier = Modifier.size(24.dp))
                } else if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Live PDF Preview",
                        modifier = Modifier
                            .fillMaxSize(0.95f)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )

                    // Page Indicator Badge
                    if (totalCount > 0) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = Color.Black.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "Page ${selectedPreviewIndex + 1} / $totalCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "No images",
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Document Preview Ready",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 11.sp)
                        )
                    }
                }
            }

            // FILTER CHIPS ROW
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ImageFilterType.values().forEach { filter ->
                    val isSelected = filter == selectedFilter && !isAdjustVisible
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onFilterSelected(filter)
                            }
                            .border(
                                1.dp,
                                if (isSelected) AccentOrange else CardBorder,
                                RoundedCornerShape(6.dp)
                            ),
                        color = if (isSelected) AccentOrange else Color(0xFF0F172A),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 8.5.sp
                                    )
                                )
                                if (filter.badge != null) {
                                    Surface(
                                        color = if (isSelected) Color.White else AccentOrange,
                                        shape = RoundedCornerShape(3.dp)
                                    ) {
                                        Text(
                                            text = filter.badge,
                                            fontSize = 6.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) AccentOrange else Color.White,
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SIDE-BY-SIDE CROP PAGE X & ADJUST BUTTONS ROW
            if (totalCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Crop Button Side-by-side
                    Button(
                        onClick = onCropSelectedImage,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0F172A),
                            contentColor = AccentOrange
                        ),
                        border = BorderStroke(1.dp, CardBorder),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Crop,
                                contentDescription = "Crop Page",
                                modifier = Modifier.size(13.dp),
                                tint = AccentOrange
                            )
                            Text(
                                text = "Crop Page ${selectedPreviewIndex + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }

                    // Adjust Button Side-by-side
                    Button(
                        onClick = onToggleAdjust,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAdjustVisible) AccentOrange else Color(0xFF0F172A),
                            contentColor = if (isAdjustVisible) Color.White else Color(0xFF94A3B8)
                        ),
                        border = BorderStroke(1.dp, if (isAdjustVisible) AccentOrange else CardBorder),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Adjust",
                                modifier = Modifier.size(13.dp),
                                tint = if (isAdjustVisible) Color.White else Color(0xFF94A3B8)
                            )
                            Text(
                                text = "Adjust",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }

            // EXPANDABLE ADJUST SLIDERS (Brightness, Contrast & Detailing + Scope Switch)
            AnimatedVisibility(
                visible = isAdjustVisible,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0B101D), RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Scope Buttons: Apply All vs Only This Image
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { onAdjustScopeChange(com.example.ui.viewmodel.AdjustScope.ALL) },
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (adjustScope == com.example.ui.viewmodel.AdjustScope.ALL) AccentOrange else Color(0xFF1E293B),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Apply All", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onAdjustScopeChange(com.example.ui.viewmodel.AdjustScope.CURRENT) },
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (adjustScope == com.example.ui.viewmodel.AdjustScope.CURRENT) AccentOrange else Color(0xFF1E293B),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Only This Image", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Brightness Line Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Brightness",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 9.sp),
                            modifier = Modifier.width(52.dp)
                        )
                        Slider(
                            value = brightness,
                            onValueChange = onBrightnessChange,
                            valueRange = -50f..50f,
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentOrange,
                                activeTrackColor = AccentOrange,
                                inactiveTrackColor = CardBorder
                            )
                        )
                        Text(
                            text = "${brightness.toInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 9.sp),
                            modifier = Modifier.width(22.dp),
                            textAlign = TextAlign.End
                        )
                    }

                    // Contrast Line Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Contrast",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 9.sp),
                            modifier = Modifier.width(52.dp)
                        )
                        Slider(
                            value = contrast,
                            onValueChange = onContrastChange,
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentOrange,
                                activeTrackColor = AccentOrange,
                                inactiveTrackColor = CardBorder
                            )
                        )
                        Text(
                            text = String.format("%.1f", contrast),
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 9.sp),
                            modifier = Modifier.width(22.dp),
                            textAlign = TextAlign.End
                        )
                    }

                    // Detailing Line Slider (3rd Option)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Detailing",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 9.sp),
                            modifier = Modifier.width(52.dp)
                        )
                        Slider(
                            value = details,
                            onValueChange = onDetailsChange,
                            valueRange = 0f..50f,
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentOrange,
                                activeTrackColor = AccentOrange,
                                inactiveTrackColor = CardBorder
                            )
                        )
                        Text(
                            text = "${details.toInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 9.sp),
                            modifier = Modifier.width(22.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveConfirmationDialog(
    previewBitmap: android.graphics.Bitmap?,
    imageCount: Int,
    pageSize: PdfPageSize,
    onPageSizeChange: (PdfPageSize) -> Unit,
    orientation: PdfOrientation,
    onOrientationChange: (PdfOrientation) -> Unit,
    quality: PdfQuality,
    onQualityChange: (PdfQuality) -> Unit,
    fileName: String,
    onFileNameChange: (String) -> Unit,
    isPasswordProtected: Boolean,
    onPasswordProtectedChange: (Boolean) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    estimatedSize: String,
    onDismiss: () -> Unit,
    onWatchAdAndSave: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Export PDF Options",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )

                // Filename Input
                OutlinedTextField(
                    value = fileName,
                    onValueChange = onFileNameChange,
                    label = { Text("Filename", color = Color(0xFF94A3B8), fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                // Paper Size Selection
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("Paper Size", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 10.sp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PdfPageSize.values().forEach { ps ->
                            val isSelected = ps == pageSize
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onPageSizeChange(ps) }
                                    .border(
                                        1.dp,
                                        if (isSelected) AccentOrange else CardBorder,
                                        RoundedCornerShape(6.dp)
                                    ),
                                color = if (isSelected) AccentOrange.copy(alpha = 0.25f) else Color(0xFF0F172A),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ps.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isSelected) AccentOrange else Color(0xFF94A3B8),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Quality Selection
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("Quality", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 10.sp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PdfQuality.values().forEach { q ->
                            val isSelected = q == quality
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onQualityChange(q) }
                                    .border(
                                        1.dp,
                                        if (isSelected) AccentOrange else CardBorder,
                                        RoundedCornerShape(6.dp)
                                    ),
                                color = if (isSelected) AccentOrange.copy(alpha = 0.25f) else Color(0xFF0F172A),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = q.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isSelected) AccentOrange else Color(0xFF94A3B8),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Password Protection Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Save with Password", style = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontSize = 11.sp))
                    Switch(
                        checked = isPasswordProtected,
                        onCheckedChange = onPasswordProtectedChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = AccentOrange, checkedTrackColor = AccentOrange.copy(0.3f)),
                        modifier = Modifier.size(32.dp)
                    )
                }

                if (isPasswordProtected) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = onPasswordChange,
                            label = { Text("Password", color = Color(0xFF94A3B8), fontSize = 9.sp) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentOrange, unfocusedBorderColor = CardBorder),
                            shape = RoundedCornerShape(6.dp)
                        )

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = onConfirmPasswordChange,
                            label = { Text("Confirm", color = Color(0xFF94A3B8), fontSize = 9.sp) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentOrange, unfocusedBorderColor = CardBorder),
                            shape = RoundedCornerShape(6.dp)
                        )
                    }
                }

                // Summary Note
                Text(
                    text = "Total: $imageCount Pages • Paper: ${pageSize.displayName} • $estimatedSize",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 10.sp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }

                    Button(
                        onClick = onWatchAdAndSave,
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Save", modifier = Modifier.size(14.dp))
                            Text("Watch Ad & Save", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

private data class CropState(
    val leftTrim: Float = 0f,
    val rightTrim: Float = 0f,
    val topTrim: Float = 0f,
    val bottomTrim: Float = 0f,
    val rotation: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false
)

private data class QuadTrims(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float
)

private fun detectDocumentTrims(bm: android.graphics.Bitmap): QuadTrims {
    val w = bm.width
    val h = bm.height
    if (w < 20 || h < 20) return QuadTrims(0.02f, 0.02f, 0.02f, 0.02f)

    // Corner luminance average
    val cornerPixels = intArrayOf(
        bm.getPixel(2, 2),
        bm.getPixel((w - 3).coerceAtLeast(0), 2),
        bm.getPixel(2, (h - 3).coerceAtLeast(0)),
        bm.getPixel((w - 3).coerceAtLeast(0), (h - 3).coerceAtLeast(0))
    )
    fun lum(c: Int): Float = 0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)
    val avgBg = cornerPixels.map { lum(it) }.average().toFloat()

    val yStep = (h / 60).coerceAtLeast(1)
    val xStep = (w / 60).coerceAtLeast(1)

    // Top
    var t = 0
    for (y in 0 until h / 2 step yStep) {
        var diff = 0f
        var count = 0
        for (x in 0 until w step xStep * 2) {
            diff += Math.abs(lum(bm.getPixel(x, y)) - avgBg)
            count++
        }
        if (count > 0 && diff / count > 16f) {
            t = y
            break
        }
    }

    // Bottom
    var b = h - 1
    for (y in h - 1 downTo h / 2 step yStep) {
        var diff = 0f
        var count = 0
        for (x in 0 until w step xStep * 2) {
            diff += Math.abs(lum(bm.getPixel(x, y)) - avgBg)
            count++
        }
        if (count > 0 && diff / count > 16f) {
            b = y
            break
        }
    }

    // Left
    var l = 0
    for (x in 0 until w / 2 step xStep) {
        var diff = 0f
        var count = 0
        for (y in 0 until h step yStep * 2) {
            diff += Math.abs(lum(bm.getPixel(x, y)) - avgBg)
            count++
        }
        if (count > 0 && diff / count > 16f) {
            l = x
            break
        }
    }

    // Right
    var r = w - 1
    for (x in w - 1 downTo w / 2 step xStep) {
        var diff = 0f
        var count = 0
        for (y in 0 until h step yStep * 2) {
            diff += Math.abs(lum(bm.getPixel(x, y)) - avgBg)
            count++
        }
        if (count > 0 && diff / count > 16f) {
            r = x
            break
        }
    }

    val lTrim = (l.toFloat() / w).coerceIn(0f, 0.38f)
    val rTrim = ((w - 1 - r).toFloat() / w).coerceIn(0f, 0.38f)
    val tTrim = (t.toFloat() / h).coerceIn(0f, 0.38f)
    val bTrim = ((h - 1 - b).toFloat() / h).coerceIn(0f, 0.38f)

    return QuadTrims(
        if (lTrim < 0.01f) 0.02f else lTrim,
        if (rTrim < 0.01f) 0.02f else rTrim,
        if (tTrim < 0.01f) 0.02f else tTrim,
        if (bTrim < 0.01f) 0.02f else bTrim
    )
}

@Composable
private fun InteractiveRectCropper(
    bitmap: android.graphics.Bitmap,
    leftTrim: Float,
    rightTrim: Float,
    topTrim: Float,
    bottomTrim: Float,
    showGrid: Boolean,
    zoomScale: Float,
    panOffset: androidx.compose.ui.geometry.Offset,
    onZoomChange: (zoom: Float, pan: androidx.compose.ui.geometry.Offset) -> Unit,
    onTrimChange: (l: Float, r: Float, t: Float, b: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val handleColor = Color.White // Crisp white matching video UI

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF070B14))
            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newZoom = (zoomScale * zoom).coerceIn(1f, 3.5f)
                    val newPan = if (newZoom > 1f) {
                        androidx.compose.ui.geometry.Offset(
                            x = (panOffset.x + pan.x).coerceIn(-200f, 200f),
                            y = (panOffset.y + pan.y).coerceIn(-200f, 200f)
                        )
                    } else {
                        androidx.compose.ui.geometry.Offset.Zero
                    }
                    onZoomChange(newZoom, newPan)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val containerWidthPx = constraints.maxWidth.toFloat()
        val containerHeightPx = constraints.maxHeight.toFloat()

        if (containerWidthPx <= 0f || containerHeightPx <= 0f) return@BoxWithConstraints

        val imgAspect = bitmap.width.toFloat() / bitmap.height.toFloat()
        val containerAspect = containerWidthPx / containerHeightPx

        val (imgWidthPx, imgHeightPx) = if (imgAspect > containerAspect) {
            containerWidthPx to (containerWidthPx / imgAspect)
        } else {
            (containerHeightPx * imgAspect) to containerHeightPx
        }

        val imgLeft = (containerWidthPx - imgWidthPx) / 2f
        val imgTop = (containerHeightPx - imgHeightPx) / 2f

        val selLeft = (imgLeft + imgWidthPx * leftTrim).coerceIn(imgLeft, imgLeft + imgWidthPx)
        val selRight = (imgLeft + imgWidthPx * (1f - rightTrim)).coerceIn(selLeft + 10f, imgLeft + imgWidthPx)
        val selTop = (imgTop + imgHeightPx * topTrim).coerceIn(imgTop, imgTop + imgHeightPx)
        val selBottom = (imgTop + imgHeightPx * (1f - bottomTrim)).coerceIn(selTop + 10f, imgTop + imgHeightPx)

        // Base Image with Zoom and Pan
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Crop Base Image",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(with(LocalDensity.current) { imgWidthPx.toDp() })
                .height(with(LocalDensity.current) { imgHeightPx.toDp() })
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
        )

        // Dimmed overlay, White crop border Canvas + 3x3 Grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top dim
            drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(containerWidthPx, selTop.coerceAtLeast(0f))
            )
            // Bottom dim
            drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = androidx.compose.ui.geometry.Offset(0f, selBottom),
                size = androidx.compose.ui.geometry.Size(containerWidthPx, (containerHeightPx - selBottom).coerceAtLeast(0f))
            )
            // Left dim
            drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = androidx.compose.ui.geometry.Offset(0f, selTop),
                size = androidx.compose.ui.geometry.Size(selLeft.coerceAtLeast(0f), (selBottom - selTop).coerceAtLeast(0f))
            )
            // Right dim
            drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = androidx.compose.ui.geometry.Offset(selRight, selTop),
                size = androidx.compose.ui.geometry.Size((containerWidthPx - selRight).coerceAtLeast(0f), (selBottom - selTop).coerceAtLeast(0f))
            )

            // Crop Outline (Clean White stroke)
            drawRect(
                color = handleColor,
                topLeft = androidx.compose.ui.geometry.Offset(selLeft, selTop),
                size = androidx.compose.ui.geometry.Size(selRight - selLeft, selBottom - selTop),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
            )

            // Corner L-Bracket Accents for Clean Box Appearance
            val cornerLen = 22.dp.toPx()
            val cornerStroke = 4.5.dp.toPx()
            val cColor = Color.White

            // Top-Left corner
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selLeft - cornerStroke/2f, selTop), androidx.compose.ui.geometry.Offset(selLeft + cornerLen, selTop), cornerStroke)
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selLeft, selTop - cornerStroke/2f), androidx.compose.ui.geometry.Offset(selLeft, selTop + cornerLen), cornerStroke)

            // Top-Right corner
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selRight + cornerStroke/2f, selTop), androidx.compose.ui.geometry.Offset(selRight - cornerLen, selTop), cornerStroke)
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selRight, selTop - cornerStroke/2f), androidx.compose.ui.geometry.Offset(selRight, selTop + cornerLen), cornerStroke)

            // Bottom-Left corner
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selLeft - cornerStroke/2f, selBottom), androidx.compose.ui.geometry.Offset(selLeft + cornerLen, selBottom), cornerStroke)
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selLeft, selBottom + cornerStroke/2f), androidx.compose.ui.geometry.Offset(selLeft, selBottom - cornerLen), cornerStroke)

            // Bottom-Right corner
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selRight + cornerStroke/2f, selBottom), androidx.compose.ui.geometry.Offset(selRight - cornerLen, selBottom), cornerStroke)
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selRight, selBottom + cornerStroke/2f), androidx.compose.ui.geometry.Offset(selRight, selBottom - cornerLen), cornerStroke)

            // Edge Center Handle Accents (Middle of top, bottom, left, right lines)
            val midBarLen = 18.dp.toPx()
            val midX = (selLeft + selRight) / 2f
            val midY = (selTop + selBottom) / 2f

            // Top edge center bar
            drawLine(cColor, androidx.compose.ui.geometry.Offset(midX - midBarLen / 2f, selTop), androidx.compose.ui.geometry.Offset(midX + midBarLen / 2f, selTop), cornerStroke)
            // Bottom edge center bar
            drawLine(cColor, androidx.compose.ui.geometry.Offset(midX - midBarLen / 2f, selBottom), androidx.compose.ui.geometry.Offset(midX + midBarLen / 2f, selBottom), cornerStroke)
            // Left edge center bar
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selLeft, midY - midBarLen / 2f), androidx.compose.ui.geometry.Offset(selLeft, midY + midBarLen / 2f), cornerStroke)
            // Right edge center bar
            drawLine(cColor, androidx.compose.ui.geometry.Offset(selRight, midY - midBarLen / 2f), androidx.compose.ui.geometry.Offset(selRight, midY + midBarLen / 2f), cornerStroke)

            // Rule of Thirds Grid (3x3 grid)
            if (showGrid) {
                val cropWidth = selRight - selLeft
                val cropHeight = selBottom - selTop
                val gridColor = Color.White.copy(alpha = 0.45f)
                val strokeW = 1.dp.toPx()

                // Vertical grid lines
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(selLeft + cropWidth / 3f, selTop),
                    end = androidx.compose.ui.geometry.Offset(selLeft + cropWidth / 3f, selBottom),
                    strokeWidth = strokeW
                )
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(selLeft + 2f * cropWidth / 3f, selTop),
                    end = androidx.compose.ui.geometry.Offset(selLeft + 2f * cropWidth / 3f, selBottom),
                    strokeWidth = strokeW
                )

                // Horizontal grid lines
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(selLeft, selTop + cropHeight / 3f),
                    end = androidx.compose.ui.geometry.Offset(selRight, selTop + cropHeight / 3f),
                    strokeWidth = strokeW
                )
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(selLeft, selTop + 2f * cropHeight / 3f),
                    end = androidx.compose.ui.geometry.Offset(selRight, selTop + 2f * cropHeight / 3f),
                    strokeWidth = strokeW
                )
            }
        }

        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current

        val curL by rememberUpdatedState(leftTrim)
        val curR by rememberUpdatedState(rightTrim)
        val curT by rememberUpdatedState(topTrim)
        val curB by rememberUpdatedState(bottomTrim)

        fun updateLeft(deltaPx: Float) {
            if (imgWidthPx <= 0f) return
            val dFrac = deltaPx / imgWidthPx
            val maxL = (1f - curR - 0.03f).coerceIn(0f, 0.97f)
            val newLeft = (curL + dFrac).coerceIn(0f, maxL)
            onTrimChange(newLeft, curR, curT, curB)
        }

        fun updateRight(deltaPx: Float) {
            if (imgWidthPx <= 0f) return
            val dFrac = deltaPx / imgWidthPx
            val maxR = (1f - curL - 0.03f).coerceIn(0f, 0.97f)
            val newRight = (curR - dFrac).coerceIn(0f, maxR)
            onTrimChange(curL, newRight, curT, curB)
        }

        fun updateTop(deltaPx: Float) {
            if (imgHeightPx <= 0f) return
            val dFrac = deltaPx / imgHeightPx
            val maxT = (1f - curB - 0.03f).coerceIn(0f, 0.97f)
            val newTop = (curT + dFrac).coerceIn(0f, maxT)
            onTrimChange(curL, curR, newTop, curB)
        }

        fun updateBottom(deltaPx: Float) {
            if (imgHeightPx <= 0f) return
            val dFrac = deltaPx / imgHeightPx
            val maxB = (1f - curT - 0.03f).coerceIn(0f, 0.97f)
            val newBottom = (curB - dFrac).coerceIn(0f, maxB)
            onTrimChange(curL, curR, curT, newBottom)
        }

        // UNIFIED SINGLE GESTURE DETECTOR OVERLAY (Zero gesture collisions, extremely fast & smooth)
        var activeDragTarget by remember { mutableStateOf<CropDragTarget?>(null) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val hitRadius = 54.dp.toPx()
                    detectDragGestures(
                        onDragStart = { pos ->
                            val touchX = pos.x
                            val touchY = pos.y

                            val dTopLeft = kotlin.math.hypot(touchX - selLeft, touchY - selTop)
                            val dTopRight = kotlin.math.hypot(touchX - selRight, touchY - selTop)
                            val dBottomLeft = kotlin.math.hypot(touchX - selLeft, touchY - selBottom)
                            val dBottomRight = kotlin.math.hypot(touchX - selRight, touchY - selBottom)

                            activeDragTarget = when {
                                // Corner Handles (highest priority)
                                dTopLeft < hitRadius -> CropDragTarget.TOP_LEFT
                                dTopRight < hitRadius -> CropDragTarget.TOP_RIGHT
                                dBottomLeft < hitRadius -> CropDragTarget.BOTTOM_LEFT
                                dBottomRight < hitRadius -> CropDragTarget.BOTTOM_RIGHT

                                // Edge Handles
                                kotlin.math.abs(touchY - selTop) < hitRadius && touchX in (selLeft - hitRadius)..(selRight + hitRadius) -> CropDragTarget.TOP_EDGE
                                kotlin.math.abs(touchY - selBottom) < hitRadius && touchX in (selLeft - hitRadius)..(selRight + hitRadius) -> CropDragTarget.BOTTOM_EDGE
                                kotlin.math.abs(touchX - selLeft) < hitRadius && touchY in (selTop - hitRadius)..(selBottom + hitRadius) -> CropDragTarget.LEFT_EDGE
                                kotlin.math.abs(touchX - selRight) < hitRadius && touchY in (selTop - hitRadius)..(selBottom + hitRadius) -> CropDragTarget.RIGHT_EDGE

                                // Center Move Box
                                touchX in selLeft..selRight && touchY in selTop..selBottom -> CropDragTarget.CENTER_MOVE

                                else -> null
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val target = activeDragTarget ?: return@detectDragGestures
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                            when (target) {
                                CropDragTarget.TOP_LEFT -> {
                                    updateLeft(dragAmount.x)
                                    updateTop(dragAmount.y)
                                }
                                CropDragTarget.TOP_RIGHT -> {
                                    updateRight(dragAmount.x)
                                    updateTop(dragAmount.y)
                                }
                                CropDragTarget.BOTTOM_LEFT -> {
                                    updateLeft(dragAmount.x)
                                    updateBottom(dragAmount.y)
                                }
                                CropDragTarget.BOTTOM_RIGHT -> {
                                    updateRight(dragAmount.x)
                                    updateBottom(dragAmount.y)
                                }
                                CropDragTarget.TOP_EDGE -> updateTop(dragAmount.y)
                                CropDragTarget.BOTTOM_EDGE -> updateBottom(dragAmount.y)
                                CropDragTarget.LEFT_EDGE -> updateLeft(dragAmount.x)
                                CropDragTarget.RIGHT_EDGE -> updateRight(dragAmount.x)
                                CropDragTarget.CENTER_MOVE -> {
                                    val dLeftFrac = dragAmount.x / imgWidthPx
                                    val dTopFrac = dragAmount.y / imgHeightPx

                                    val widthFrac = 1f - curL - curR
                                    val heightFrac = 1f - curT - curB

                                    val maxL = (1f - widthFrac).coerceAtLeast(0f)
                                    val maxT = (1f - heightFrac).coerceAtLeast(0f)

                                    val newL = (curL + dLeftFrac).coerceIn(0f, maxL)
                                    val newR = (1f - newL - widthFrac).coerceIn(0f, 1f - widthFrac)

                                    val newT = (curT + dTopFrac).coerceIn(0f, maxT)
                                    val newB = (1f - newT - heightFrac).coerceIn(0f, 1f - heightFrac)

                                    onTrimChange(newL, newR, newT, newB)
                                }
                            }
                        },
                        onDragEnd = { activeDragTarget = null },
                        onDragCancel = { activeDragTarget = null }
                    )
                }
        )
    }
}

private enum class CropDragTarget {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT,
    TOP_EDGE, BOTTOM_EDGE, LEFT_EDGE, RIGHT_EDGE,
    CENTER_MOVE
}

@Composable
private fun DegreeRotationRuler(
    rotationAngle: Float,
    onAngleChange: (Float) -> Unit,
    onRotateClick: () -> Unit,
    onAutoFitClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Degree label display (e.g. "1°")
        Text(
            text = "${rotationAngle.toInt()}°",
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            modifier = Modifier.padding(bottom = 2.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Quick Rotate Icon (↺)
            IconButton(
                onClick = onRotateClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RotateLeft,
                    contentDescription = "Rotate 90",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Center Ruler Wheel Dial Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .padding(horizontal = 4.dp)
                    .pointerInput(rotationAngle) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaAngle = -dragAmount.x * 0.25f
                            val newAngle = (rotationAngle + deltaAngle).coerceIn(-45f, 45f)
                            onAngleChange(newAngle)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val centerY = height / 2f
                    val centerX = width / 2f

                    // Draw ruler ticks
                    val totalTicks = 41
                    val tickSpacing = width / totalTicks.toFloat()

                    for (i in -20..20) {
                        val tickX = centerX + (i * tickSpacing)
                        if (tickX in 0f..width) {
                            val isMajor = i % 5 == 0
                            val tickH = if (isMajor) 14.dp.toPx() else 8.dp.toPx()
                            val alpha = 1f - (Math.abs(i) / 22f).coerceIn(0f, 0.8f)

                            drawLine(
                                color = Color.Gray.copy(alpha = alpha),
                                start = androidx.compose.ui.geometry.Offset(tickX, centerY - tickH / 2f),
                                end = androidx.compose.ui.geometry.Offset(tickX, centerY + tickH / 2f),
                                strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                            )
                        }
                    }

                    // Draw Center Blue Pointer Indicator Line
                    drawLine(
                        color = Color(0xFF3B82F6),
                        start = androidx.compose.ui.geometry.Offset(centerX, centerY - 12.dp.toPx()),
                        end = androidx.compose.ui.geometry.Offset(centerX, centerY + 12.dp.toPx()),
                        strokeWidth = 3.dp.toPx()
                    )
                }
            }

            // Right Auto Frame/Fit Icon (⛶)
            IconButton(
                onClick = onAutoFitClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CropRotate,
                    contentDescription = "Auto Fit Frame",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CropPageDialog(
    pageIndex: Int = 0,
    rawBitmap: android.graphics.Bitmap,
    onDismiss: () -> Unit,
    onApplyCrop: (android.graphics.Bitmap) -> Unit
) {
    var history by remember { mutableStateOf(listOf(CropState())) }
    var historyIndex by remember { mutableIntStateOf(0) }
    var selectedAspect by remember { mutableStateOf("Freestyle") }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    val curState = history[historyIndex]

    val transformedBitmap = remember(rawBitmap, curState.rotation, curState.flipX, curState.flipY) {
        if (curState.rotation == 0f && !curState.flipX && !curState.flipY) rawBitmap
        else {
            val matrix = android.graphics.Matrix().apply {
                if (curState.flipX || curState.flipY) {
                    postScale(if (curState.flipX) -1f else 1f, if (curState.flipY) -1f else 1f)
                }
                if (curState.rotation != 0f) {
                    postRotate(curState.rotation)
                }
            }
            android.graphics.Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
        }
    }

    LaunchedEffect(transformedBitmap) {
        if (history.size == 1 && history[0] == CropState()) {
            val auto = detectDocumentTrims(transformedBitmap)
            if (auto.left > 0.02f || auto.right > 0.02f || auto.top > 0.02f || auto.bottom > 0.02f) {
                val autoState = CropState(leftTrim = auto.left, rightTrim = auto.right, topTrim = auto.top, bottomTrim = auto.bottom)
                history = listOf(autoState)
            }
        }
    }

    fun pushState(newState: CropState) {
        if (newState == curState) return
        val newHistory = history.take(historyIndex + 1) + newState
        history = newHistory
        historyIndex = newHistory.size - 1
    }

    val currentCropped = remember(transformedBitmap, curState.leftTrim, curState.rightTrim, curState.topTrim, curState.bottomTrim) {
        val l = (transformedBitmap.width * curState.leftTrim).toInt().coerceIn(0, transformedBitmap.width - 1)
        val t = (transformedBitmap.height * curState.topTrim).toInt().coerceIn(0, transformedBitmap.height - 1)
        val w = (transformedBitmap.width * (1f - curState.leftTrim - curState.rightTrim)).toInt().coerceIn(1, transformedBitmap.width - l)
        val h = (transformedBitmap.height * (1f - curState.topTrim - curState.bottomTrim)).toInt().coerceIn(1, transformedBitmap.height - t)
        android.graphics.Bitmap.createBitmap(transformedBitmap, l, t, w, h)
    }

    val aspectRatios = listOf("Freestyle", "Original", "1:1", "4:3", "3:4", "16:9")

    fun applyAspectRatio(aspect: String) {
        selectedAspect = aspect
        val imgW = transformedBitmap.width.toFloat()
        val imgH = transformedBitmap.height.toFloat()
        val imgRatio = imgW / imgH

        val targetRatio = when (aspect) {
            "Original" -> imgRatio
            "1:1" -> 1.0f
            "4:3" -> 4f / 3f
            "3:4" -> 3f / 4f
            "16:9" -> 16f / 9f
            else -> null // Freestyle
        }

        if (targetRatio == null) {
            pushState(curState.copy(leftTrim = 0.02f, rightTrim = 0.02f, topTrim = 0.02f, bottomTrim = 0.02f))
            return
        }

        if (imgRatio > targetRatio) {
            // Image is wider than target ratio -> Trim left & right
            val newCropWidth = imgH * targetRatio
            val trimFrac = ((imgW - newCropWidth) / imgW) / 2f
            pushState(curState.copy(leftTrim = trimFrac.coerceIn(0f, 0.4f), rightTrim = trimFrac.coerceIn(0f, 0.4f), topTrim = 0.02f, bottomTrim = 0.02f))
        } else {
            // Image is taller than target ratio -> Trim top & bottom
            val newCropHeight = imgW / targetRatio
            val trimFrac = ((imgH - newCropHeight) / imgH) / 2f
            pushState(curState.copy(topTrim = trimFrac.coerceIn(0f, 0.4f), bottomTrim = trimFrac.coerceIn(0f, 0.4f), leftTrim = 0.02f, rightTrim = 0.02f))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .padding(6.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0D121F),
            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header Row (Adobe Scan / Microsoft Lens style)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Crop Page ${pageIndex + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        )
                        Text(
                            text = "Drag corners or edges to fit document",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Undo
                        IconButton(
                            onClick = { if (historyIndex > 0) historyIndex-- },
                            enabled = historyIndex > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                tint = if (historyIndex > 0) Color.White else Color(0xFF475569),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Redo
                        IconButton(
                            onClick = { if (historyIndex < history.size - 1) historyIndex++ },
                            enabled = historyIndex < history.size - 1,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (historyIndex < history.size - 1) Color.White else Color(0xFF475569),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Single Restore button at top
                        TextButton(
                            onClick = {
                                history = listOf(CropState())
                                historyIndex = 0
                                zoomScale = 1f
                                panOffset = androidx.compose.ui.geometry.Offset.Zero
                                selectedAspect = "Freestyle"
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "Restore",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color(0xFF60A5FA),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }
                    }
                }

                // Interactive Blue Crop Area Box
                InteractiveRectCropper(
                    bitmap = transformedBitmap,
                    leftTrim = curState.leftTrim,
                    rightTrim = curState.rightTrim,
                    topTrim = curState.topTrim,
                    bottomTrim = curState.bottomTrim,
                    showGrid = true,
                    zoomScale = zoomScale,
                    panOffset = panOffset,
                    onZoomChange = { z, p ->
                        zoomScale = z
                        panOffset = p
                    },
                    onTrimChange = { l, r, t, b ->
                        pushState(curState.copy(leftTrim = l, rightTrim = r, topTrim = t, bottomTrim = b))
                    }
                )

                // Easy Margin Sliders for Precise / Smooth Trimming
                var showSliders by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Easy Trim Sliders (Top / Bottom / Left / Right)",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF94A3B8), fontSize = 11.sp)
                    )
                    TextButton(
                        onClick = { showSliders = !showSliders },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (showSliders) "Hide Sliders" else "Show Sliders",
                            color = Color(0xFF60A5FA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (showSliders) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Top", color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                            Slider(
                                value = curState.topTrim,
                                onValueChange = { pushState(curState.copy(topTrim = it)) },
                                valueRange = 0f..0.45f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${(curState.topTrim * 100).toInt()}%", color = Color(0xFF60A5FA), fontSize = 11.sp, modifier = Modifier.width(36.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Bottom", color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                            Slider(
                                value = curState.bottomTrim,
                                onValueChange = { pushState(curState.copy(bottomTrim = it)) },
                                valueRange = 0f..0.45f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${(curState.bottomTrim * 100).toInt()}%", color = Color(0xFF60A5FA), fontSize = 11.sp, modifier = Modifier.width(36.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Left", color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                            Slider(
                                value = curState.leftTrim,
                                onValueChange = { pushState(curState.copy(leftTrim = it)) },
                                valueRange = 0f..0.45f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${(curState.leftTrim * 100).toInt()}%", color = Color(0xFF60A5FA), fontSize = 11.sp, modifier = Modifier.width(36.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Right", color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                            Slider(
                                value = curState.rightTrim,
                                onValueChange = { pushState(curState.copy(rightTrim = it)) },
                                valueRange = 0f..0.45f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${(curState.rightTrim * 100).toInt()}%", color = Color(0xFF60A5FA), fontSize = 11.sp, modifier = Modifier.width(36.dp))
                        }
                    }
                }

                // Rotation Angle Fine-Tune Ruler Wheel Dial
                DegreeRotationRuler(
                    rotationAngle = curState.rotation,
                    onAngleChange = { angle ->
                        pushState(curState.copy(rotation = angle))
                    },
                    onRotateClick = {
                        pushState(curState.copy(rotation = (curState.rotation + 90f) % 360f))
                    },
                    onAutoFitClick = {
                        val auto = detectDocumentTrims(transformedBitmap)
                        pushState(curState.copy(leftTrim = auto.left, rightTrim = auto.right, topTrim = auto.top, bottomTrim = auto.bottom))
                    }
                )

                HorizontalDivider(color = Color(0xFF1E293B), thickness = 1.dp)

                // Bottom Controls Row: Cancel (✕), Aspect Ratio Chips, Done (✓)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel button ✕
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(22.dp))
                    }

                    // Aspect Ratio Selector Chips Row
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        aspectRatios.forEach { aspect ->
                            val isSelected = selectedAspect == aspect
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { applyAspectRatio(aspect) }
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) Color(0xFF3B82F6) else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                color = if (isSelected) Color(0xFF1E293B) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Crop,
                                        contentDescription = aspect,
                                        tint = if (isSelected) Color(0xFF60A5FA) else Color(0xFF94A3B8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = aspect,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color(0xFF60A5FA) else Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }

                    // Apply / Done Checkmark button ✓
                    IconButton(
                        onClick = { onApplyCrop(currentCropped) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Apply",
                            tint = Color(0xFF3B82F6),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}
