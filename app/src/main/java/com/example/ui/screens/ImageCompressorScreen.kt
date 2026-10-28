package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.ui.components.MrecAdView
import com.example.utils.ImageSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

// Dark Color Palette for Image Compressor UI
private val PageBg = Color(0xFF090D16)
private val CardBg = Color(0xFF131929)
private val CardBorder = Color(0xFF1E273A)
private val SectionBg = Color(0xFF0E1422)
private val AccentPurple = Color(0xFF7C3AED)
private val AccentPurpleGlow = Color(0xFF6366F1)
private val AccentGreen = Color(0xFF10B981)
private val AccentBlue = Color(0xFF2563EB)

@Composable
fun ImageCompressorScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Base Bitmaps State
    var rawOriginalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var activeBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var compressedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var compressedBytes by remember { mutableStateOf<ByteArray?>(null) }

    // Metadata Sizes
    var originalSizeBytes by remember { mutableLongStateOf(0L) }
    var compressedSizeBytes by remember { mutableLongStateOf(0L) }

    // Target KB settings
    val presetSizesKb = listOf(10, 20, 30, 40, 50, 60, 70, 80, 100, 150, 200, 300, 500)
    var selectedKbTarget by remember { mutableIntStateOf(50) }
    var manualKbText by remember { mutableStateOf("50") }
    var isCompressing by remember { mutableStateOf(false) }

    // Crop Dialog State
    var showCropDialog by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Camera Temp File State
    var cameraTempFile by remember { mutableStateOf<File?>(null) }

    // Compression function
    fun executeCompression(bitmapToCompress: Bitmap?, targetKb: Int) {
        if (bitmapToCompress == null) return
        coroutineScope.launch {
            isCompressing = true
            val (resultBitmap, bytes) = compressBitmapToTarget(bitmapToCompress, targetKb)
            compressedBitmap = resultBitmap
            compressedBytes = bytes
            compressedSizeBytes = bytes.size.toLong()
            isCompressing = false
        }
    }

    // Initialize with default demo photo if not already set
    LaunchedEffect(Unit) {
        if (rawOriginalBitmap == null) {
            val sampleBitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromResource(
                context.resources,
                R.drawable.ic_card_05,
                1024,
                1024
            ) ?: com.example.utils.BitmapUtils.decodeSampledBitmapFromResource(
                context.resources,
                R.drawable.ic_card_01,
                1024,
                1024
            )
            sampleBitmap?.let {
                rawOriginalBitmap = it
                activeBitmap = it
                val stream = ByteArrayOutputStream()
                it.compress(Bitmap.CompressFormat.JPEG, 95, stream)
                originalSizeBytes = stream.toByteArray().size.toLong()
                executeCompression(it, selectedKbTarget)
            }
        }
    }

    // Image Picker Launcher (Gallery)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch(Dispatchers.IO) {
                val file = copyUriToCache(context, it)
                if (file != null) {
                    val bitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromFile(file.absolutePath, 2048, 2048)
                    if (bitmap != null) {
                        withContext(Dispatchers.Main) {
                            pendingCropBitmap = bitmap
                            showCropDialog = true
                        }
                    }
                }
            }
        }
    }

    // Camera Preview Launcher (Direct Bitmap Capture)
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            pendingCropBitmap = bitmap
            showCropDialog = true
        }
    }

    // Camera Full Image File Launcher
    val cameraFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success && cameraTempFile != null) {
            coroutineScope.launch(Dispatchers.IO) {
                val bitmap = com.example.utils.BitmapUtils.decodeSampledBitmapFromFile(cameraTempFile!!.absolutePath, 2048, 2048)
                if (bitmap != null) {
                    withContext(Dispatchers.Main) {
                        pendingCropBitmap = bitmap
                        showCropDialog = true
                    }
                }
            }
        }
    }

    // Camera Permission Launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val file = File(context.cacheDir, "camera_compressor_${System.currentTimeMillis()}.jpg")
                cameraTempFile = file
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                cameraFileLauncher.launch(uri)
            } catch (e: Exception) {
                try {
                    cameraPreviewLauncher.launch(null)
                } catch (ex: Exception) {
                    Toast.makeText(context, "Cannot launch camera: ${ex.message}", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(context, "Camera permission is required to take photo", Toast.LENGTH_SHORT).show()
        }
    }

    // Camera function wrapper with full permission handling
    fun launchCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            try {
                val file = File(context.cacheDir, "camera_compressor_${System.currentTimeMillis()}.jpg")
                cameraTempFile = file
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                cameraFileLauncher.launch(uri)
            } catch (e: Exception) {
                try {
                    cameraPreviewLauncher.launch(null)
                } catch (ex: Exception) {
                    Toast.makeText(context, "Cannot open camera", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    // Apply new cropped bitmap
    fun onCroppedBitmapReceived(cropped: Bitmap) {
        activeBitmap = cropped
        rawOriginalBitmap = cropped
        val stream = ByteArrayOutputStream()
        cropped.compress(Bitmap.CompressFormat.JPEG, 95, stream)
        originalSizeBytes = stream.toByteArray().size.toLong()
        executeCompression(cropped, selectedKbTarget)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
            .statusBarsPadding()
    ) {
        // TOP APP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(34.dp)
                    .background(CardBg, CircleShape)
                    .border(1.dp, CardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Image MB Compressor",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            // Crop Button
            IconButton(
                onClick = {
                    if (activeBitmap != null) {
                        pendingCropBitmap = activeBitmap
                        showCropDialog = true
                    }
                },
                modifier = Modifier
                    .size(34.dp)
                    .background(CardBg, CircleShape)
                    .border(1.dp, CardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Crop,
                    contentDescription = "Crop Image",
                    tint = AccentPurpleGlow,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // SCROLLABLE CONTAINER (Optimized compact spacing for full MREC Banner Ad visibility)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // 1. TOP CARDS: Select Image From Gallery OR Open Camera
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Gallery Card Button
                Surface(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = CardBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentPurple.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(AccentPurple.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = AccentPurpleGlow,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Select Image",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "From Gallery",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 9.sp
                            )
                        }
                    }
                }

                // OR Badge
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(CardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "OR",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Camera Card Button
                Surface(
                    onClick = { launchCamera() },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = CardBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(Color(0xFF0284C7).copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Open Camera",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Take Photo",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            // 2. IMAGE PREVIEW CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = AccentPurpleGlow,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Image Preview",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Reset Button
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    rawOriginalBitmap?.let {
                                        activeBitmap = it
                                        executeCompression(it, selectedKbTarget)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset",
                                tint = AccentPurpleGlow,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Reset",
                                color = AccentPurpleGlow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Center Image Display Box (155dp height for clear view & fitting MREC ad)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .border(1.dp, CardBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val displayBm = compressedBitmap ?: activeBitmap
                        if (displayBm != null) {
                            Image(
                                bitmap = displayBm.asImageBitmap(),
                                contentDescription = "Preview Image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "No Image Selected",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 11.sp
                            )
                        }

                        if (isCompressing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = AccentPurpleGlow,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. COMPRESS TO SIZE (KB) PRESETS CARD - Header Removed, Tight Spacing
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    // Scrollable Compact Preset Buttons in Single Horizontal Line
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        presetSizesKb.forEach { kb ->
                            val isSelected = (selectedKbTarget == kb)
                            Surface(
                                onClick = {
                                    selectedKbTarget = kb
                                    manualKbText = kb.toString()
                                    executeCompression(activeBitmap, kb)
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) AccentPurple else SectionBg,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) AccentPurpleGlow else CardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$kb KB",
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Row with "Enter Size Manually (KB)" + Original Size + Result Size (Green)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Enter Size Manually (KB)",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Original: ${formatByteSize(originalSizeBytes)}",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Result: ${if (compressedSizeBytes > 0) formatByteSize(compressedSizeBytes) else "${selectedKbTarget} KB"}",
                                color = AccentGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Manual Input Row + Done Button (Fixed full visible text height & padding using BasicTextField)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BasicTextField(
                            value = manualKbText,
                            onValueChange = { manualKbText = it },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .background(SectionBg, RoundedCornerShape(8.dp))
                                .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp),
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    val target = manualKbText.toIntOrNull() ?: 50
                                    selectedKbTarget = target
                                    executeCompression(activeBitmap, target)
                                }
                            ),
                            decorationBox = { innerTextField ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (manualKbText.isEmpty()) {
                                            Text(
                                                text = "Enter KB (e.g. 15, 35, 120)",
                                                color = Color.White.copy(alpha = 0.35f),
                                                fontSize = 11.sp
                                            )
                                        }
                                        innerTextField()
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "KB",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        )

                        // Done Button
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                val target = manualKbText.toIntOrNull() ?: 50
                                selectedKbTarget = target
                                executeCompression(activeBitmap, target)
                            },
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Done",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4. ACTION BUTTONS: SAVE & SHARE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Save Compressed Image to Unified Public Pictures/PhotoStudio Directory
                Button(
                    onClick = {
                        val bytesToSave = compressedBytes
                        if (bytesToSave != null) {
                            coroutineScope.launch {
                                val result = ImageSaver.saveImageToGallery(
                                    context = context,
                                    imageBytes = bytesToSave,
                                    format = "jpeg",
                                    filePrefix = "COMPRESSED_${selectedKbTarget}KB"
                                )
                                withContext(Dispatchers.Main) {
                                    if (result.success) {
                                        Toast.makeText(
                                            context,
                                            "Saved to Pictures/Smart Corner (${formatByteSize(compressedSizeBytes)})",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "Save failed: ${result.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        } else {
                            Toast.makeText(context, "No compressed image to save", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Save Image",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Share Image
                Button(
                    onClick = {
                        val bmToShare = compressedBitmap ?: activeBitmap
                        if (bmToShare != null) {
                            coroutineScope.launch(Dispatchers.IO) {
                                val file = saveTempShareFile(context, bmToShare)
                                withContext(Dispatchers.Main) {
                                    if (file != null) {
                                        shareImageFile(context, file)
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share Image",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 5. MREC TEST AD CONTAINER (300 x 250 Banner Ad) - Fit completely without forced scrolling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 1.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Ad label bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            color = Color(0xFFF59E0B),
                            shape = RoundedCornerShape(3.dp)
                        ) {
                            Text(
                                text = "Ad",
                                color = Color.Black,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    // MREC Ad View
                    MrecAdView(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    // Interactive Crop Page Dialog
    if (showCropDialog && pendingCropBitmap != null) {
        CropPageDialog(
            rawBitmap = pendingCropBitmap!!,
            onDismiss = { showCropDialog = false },
            onApplyCrop = { croppedBm ->
                showCropDialog = false
                onCroppedBitmapReceived(croppedBm)
            }
        )
    }
}

// Accurate Compression Helper: Dynamically calculates scale & quality to fit within target KB
private suspend fun compressBitmapToTarget(
    sourceBitmap: Bitmap,
    targetKb: Int
): Pair<Bitmap, ByteArray> = withContext(Dispatchers.IO) {
    val targetMaxBytes = (targetKb * 1024L).coerceAtLeast(3 * 1024L)

    // Check high-quality test compression
    val testBaos = ByteArrayOutputStream()
    sourceBitmap.compress(Bitmap.CompressFormat.JPEG, 90, testBaos)
    val testBytes = testBaos.toByteArray()

    if (testBytes.size <= targetMaxBytes) {
        val decodedBm = com.example.utils.BitmapUtils.decodeSampledBitmapFromByteArray(testBytes, 0, testBytes.size) ?: sourceBitmap
        return@withContext Pair(decodedBm, testBytes)
    }

    // Calculate approximate initial scale based on byte ratio
    val sizeRatio = targetMaxBytes.toDouble() / testBytes.size.toDouble()
    var scale = Math.sqrt(sizeRatio).toFloat().coerceIn(0.08f, 1.0f)
    var quality = 85

    var bestBytes = testBytes
    var bestBm = sourceBitmap

    // Adaptive multi-step optimization loop
    for (step in 0..15) {
        val w = (sourceBitmap.width * scale).toInt().coerceAtLeast(40)
        val h = (sourceBitmap.height * scale).toInt().coerceAtLeast(40)

        val scaledBm = if (w != sourceBitmap.width || h != sourceBitmap.height) {
            Bitmap.createScaledBitmap(sourceBitmap, w, h, true)
        } else {
            sourceBitmap
        }

        val baos = ByteArrayOutputStream()
        scaledBm.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val currentBytes = baos.toByteArray()

        if (currentBytes.size <= targetMaxBytes) {
            bestBytes = currentBytes
            bestBm = scaledBm

            // If it's already within 82%-100% of target limit, we are done
            if (currentBytes.size >= targetMaxBytes * 0.82) {
                break
            }

            // If significantly smaller than target, try slightly higher quality or scale
            if (quality < 90) quality = (quality + 6).coerceAtMost(92)
            else scale = (scale * 1.08f).coerceAtMost(1.0f)
        } else {
            // Too large, step down quality or scale
            if (quality > 35) {
                quality -= 10
            } else {
                scale *= 0.85f
                quality = 75
            }
        }
    }

    // Fallback scaling to strictly guarantee size target
    if (bestBytes.size > targetMaxBytes) {
        var forcedScale = 0.5f
        var forcedQuality = 50
        while (forcedScale >= 0.04f) {
            val w = (sourceBitmap.width * forcedScale).toInt().coerceAtLeast(30)
            val h = (sourceBitmap.height * forcedScale).toInt().coerceAtLeast(30)
            val scaledBm = Bitmap.createScaledBitmap(sourceBitmap, w, h, true)
            val baos = ByteArrayOutputStream()
            scaledBm.compress(Bitmap.CompressFormat.JPEG, forcedQuality, baos)
            val bytes = baos.toByteArray()
            if (bytes.size <= targetMaxBytes || forcedScale <= 0.05f) {
                bestBytes = bytes
                bestBm = scaledBm
                break
            }
            forcedScale *= 0.7f
            if (forcedQuality > 20) forcedQuality -= 10
        }
    }

    Pair(bestBm, bestBytes)
}

// Utility: Format Byte Sizes
private fun formatByteSize(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.2f MB", mb)
    } else {
        String.format(Locale.US, "%.1f KB", kb)
    }
}

// Utility: Copy URI to cache
private fun copyUriToCache(context: Context, uri: Uri): File? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val tempFile = File(context.cacheDir, "picked_compressor_${System.currentTimeMillis()}.jpg")
        FileOutputStream(tempFile).use { out ->
            inputStream.copyTo(out)
        }
        tempFile
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Utility: Temp Share File
private fun saveTempShareFile(context: Context, bitmap: Bitmap): File? {
    return try {
        val file = File(context.cacheDir, "share_compressor_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        file
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Utility: Share File via Intent
private fun shareImageFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Compressed Image"))
    } catch (e: Exception) {
        Toast.makeText(context, "Sharing failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
