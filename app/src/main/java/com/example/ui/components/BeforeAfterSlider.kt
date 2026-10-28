package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PrimaryViolet
import java.io.File
import kotlin.math.roundToInt

/**
 * Remini-style interactive Before & After image comparison slider.
 *
 * HOW IT WORKS:
 * - A single unified photo frame: the image NEVER squishes, moves, or stretches when sliding!
 * - The vertical divider cuts across the same image using GPU clipRect:
 *   Left half = Original (Before) photo.
 *   Right half = AI Enhanced (After) photo.
 * - Buttery-smooth drag & tap anywhere across the screen to glide the divider.
 * - Authentic Remini circular pill knob with `< | >` arrows.
 * - Fit / Fill toggle to view whole photo or full crop.
 * - Zoom & Pan inspection mode.
 */
@Composable
fun BeforeAfterSlider(
    beforeFile: File,
    afterFile: File,
    modifier: Modifier = Modifier,
    showBadges: Boolean = true
) {
    // Slider divider position: 0.0 (100% After) to 1.0 (100% Before), default 0.5 (Half & Half)
    var sliderPosition by remember { mutableFloatStateOf(0.5f) }
    var isHoldingOriginal by remember { mutableStateOf(false) }
    var isFillMode by remember { mutableStateOf(false) } // false = Fit (entire photo), true = Crop (fill card)
    var isZoomMode by remember { mutableStateOf(false) }

    // Zoom & Pan state
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val context = LocalContext.current
    val density = LocalDensity.current

    // Safely pre-decode bitmaps for smooth 60fps sliding
    val beforeBitmap = remember(beforeFile.absolutePath, beforeFile.lastModified()) {
        try {
            com.example.utils.BitmapUtils.decodeSampledBitmapFromFile(beforeFile.absolutePath, 1920, 1920)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    val afterBitmap = remember(afterFile.absolutePath, afterFile.lastModified()) {
        try {
            com.example.utils.BitmapUtils.decodeSampledBitmapFromFile(afterFile.absolutePath, 1920, 1920)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    val contentScale = if (isFillMode) ContentScale.Crop else ContentScale.Fit

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0C0C12))
            .clipToBounds()
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            // When user holds the "View Original" button, reveal 100% before image
            val effectiveFraction = if (isHoldingOriginal) 1.0f else sliderPosition
            val dividerX = containerWidthPx * effectiveFraction

            // Gesture modifier: Sliding Mode (default) vs Zoom Mode
            val gestureModifier = if (isZoomMode) {
                Modifier.pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        if (scale > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
            } else {
                Modifier
                    .pointerInput(containerWidthPx) {
                        detectTapGestures { tapOffset ->
                            sliderPosition = (tapOffset.x / containerWidthPx).coerceIn(0.01f, 0.99f)
                        }
                    }
                    .pointerInput(containerWidthPx) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                sliderPosition = (startOffset.x / containerWidthPx).coerceIn(0.01f, 0.99f)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val currentX = containerWidthPx * sliderPosition
                                val newX = (currentX + dragAmount.x).coerceIn(0f, containerWidthPx)
                                sliderPosition = (newX / containerWidthPx).coerceIn(0.01f, 0.99f)
                            }
                        )
                    }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(gestureModifier)
            ) {
                // Main Photo Display Layer (with Zoom & Pan transform)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                ) {
                    // BASE LAYER (UNDER): ENHANCED (AFTER) PHOTO - Full View
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (afterBitmap != null) {
                            Image(
                                bitmap = afterBitmap,
                                contentDescription = "Enhanced Photo",
                                contentScale = contentScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(afterFile)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Enhanced Photo",
                                contentScale = contentScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // TOP LAYER: ORIGINAL (BEFORE) PHOTO
                    // Clapped strictly to [0f .. dividerX] using drawWithContent clipRect!
                    // The photo does NOT move, resize, or stretch — it renders at exact identical position as Layer 1!
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                clipRect(
                                    left = 0f,
                                    top = 0f,
                                    right = dividerX,
                                    bottom = size.height
                                ) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (beforeBitmap != null) {
                            Image(
                                bitmap = beforeBitmap,
                                contentDescription = "Original Photo",
                                contentScale = contentScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(beforeFile)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Original Photo",
                                contentScale = contentScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // DIVIDER LINE & REMINI SLIDER HANDLE
                    if (!isHoldingOriginal) {
                        // 1. Crisp Vertical Line
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((dividerX - with(density) { 1.dp.toPx() }).roundToInt(), 0) }
                                .fillMaxHeight()
                                .width(2.5.dp)
                                .background(Color.White)
                        )

                        // 2. Remini-Style Circular Knob in Center
                        val knobDiameter = 44.dp
                        val knobDiameterPx = with(density) { knobDiameter.toPx() }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (dividerX - knobDiameterPx / 2).roundToInt(),
                                        ((containerHeightPx - knobDiameterPx) / 2).roundToInt()
                                    )
                                }
                                .size(knobDiameter)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.5.dp, PrimaryViolet, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Slide before and after",
                                tint = PrimaryViolet,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            // TOP FLOATING CONTROLS: Badges & View Options
            if (showBadges) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // BEFORE Badge
                    Surface(
                        color = Color.Black.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable {
                            if (!isZoomMode) sliderPosition = 0.98f
                        }
                    ) {
                        Text(
                            text = "BEFORE",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    // Center Control Pill (Fit/Fill + Zoom)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Fit / Fill Toggle
                        Surface(
                            color = Color.Black.copy(alpha = 0.70f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.clickable { isFillMode = !isFillMode }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isFillMode) Icons.Filled.FitScreen else Icons.Filled.CropFree,
                                    contentDescription = if (isFillMode) "Fit to frame" else "Fill frame",
                                    tint = CyanAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isFillMode) "Fit" else "Fill",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Zoom Toggle
                        Surface(
                            color = if (isZoomMode) CyanAccent else Color.Black.copy(alpha = 0.70f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.clickable {
                                isZoomMode = !isZoomMode
                                if (!isZoomMode) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isZoomMode) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                                    contentDescription = if (isZoomMode) "Exit Zoom" else "Zoom",
                                    tint = if (isZoomMode) Color.Black else CyanAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isZoomMode) "Sliding" else "Zoom",
                                    color = if (isZoomMode) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // AFTER Badge
                    Surface(
                        color = CyanAccent.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable {
                            if (!isZoomMode) sliderPosition = 0.02f
                        }
                    ) {
                        Text(
                            text = "AFTER (AI HD)",
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // BOTTOM FLOATING CONTROLS: Presets (Before, 50/50, After) & Hold to View Original
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Preset Split Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReminiPresetChip(label = "Original", active = sliderPosition >= 0.95f) {
                        sliderPosition = 0.98f
                    }
                    ReminiPresetChip(label = "50 / 50", active = sliderPosition in 0.45f..0.55f) {
                        sliderPosition = 0.5f
                    }
                    ReminiPresetChip(label = "Enhanced", active = sliderPosition <= 0.05f) {
                        sliderPosition = 0.02f
                    }
                }

                // Hold to Compare Original Button
                Surface(
                    color = if (isHoldingOriginal) GoldAccent else Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isHoldingOriginal = true
                                tryAwaitRelease()
                                isHoldingOriginal = false
                            }
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = "Hold to view original",
                            tint = if (isHoldingOriginal) Color.Black else CyanAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isHoldingOriginal) "Showing Original" else "Hold: Original",
                            color = if (isHoldingOriginal) Color.Black else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminiPresetChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) PrimaryViolet else Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (active) CyanAccent else Color.White.copy(alpha = 0.25f)
        ),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
