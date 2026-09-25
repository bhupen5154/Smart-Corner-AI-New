package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientToolbar
import com.example.ui.components.MrecAdView
import com.example.ui.components.WatchAdConfirmationDialog
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PrimaryViolet
import com.example.ui.viewmodel.EnhancerViewModel
import com.example.utils.RewardedAdManager
import java.io.File
import java.util.Locale

@Composable
fun ResultScreen(
    viewModel: EnhancerViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val resultState by viewModel.resultState.collectAsState()

    var showSaveAdDialog by remember { mutableStateOf(false) }
    var showShareAdDialog by remember { mutableStateOf(false) }

    // Preload Rewarded Test Ad on Result screen launch
    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
    }

    val origFile = resultState.originalFile
    val enhFile = resultState.enhancedFile
    val entity = resultState.historyEntity

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Gradient Top Bar
        GradientToolbar(
            title = "Enhancement Result",
            subtitle = entity?.provider ?: "Replicate CodeFormer",
            onBackClick = onBackClick
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (origFile != null && enhFile != null && origFile.exists() && enhFile.exists()) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(16.dp)
                    ) {
                        // Before/After Interactive Comparison Canvas
                        BeforeAfterSlider(
                            beforeFile = origFile,
                            afterFile = enhFile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Stats Comparison Card
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Original Stats
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "ORIGINAL",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${entity?.originalWidth ?: 0} x ${entity?.originalHeight ?: 0}",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                // Arrow Divider
                                Text(
                                    text = "➔",
                                    color = CyanAccent,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                // Enhanced Stats
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        color = CyanAccent.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "CODEFORMER AI",
                                            color = CyanAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${entity?.enhancedWidth ?: 0} x ${entity?.enhancedHeight ?: 0}",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Action Bar (Save, Share, Delete, Enhance Another)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Save Button
                            Button(
                                onClick = {
                                    if (resultState.isSavedToGallery) {
                                        viewModel.saveResultToGallery()
                                    } else {
                                        showSaveAdDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("save_result_button"),
                                shape = RoundedCornerShape(25.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (resultState.isSavedToGallery) Color(0xFF2E7D32) else PrimaryViolet
                                )
                            ) {
                                Icon(
                                    imageVector = if (resultState.isSavedToGallery) Icons.Filled.Check else Icons.Filled.Download,
                                    contentDescription = "Save",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (resultState.isSavedToGallery) "SAVED" else "SAVE",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Share Button
                            Button(
                                onClick = { showShareAdDialog = true },
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("share_result_button"),
                                shape = RoundedCornerShape(25.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "SHARE",
                                    color = Color.Black,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Enhance Another Button
                            OutlinedButton(
                                onClick = onBackClick,
                                modifier = Modifier.height(50.dp),
                                shape = RoundedCornerShape(25.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No enhanced image result available.",
                        color = Color.White
                    )
                }
            }
        }

        // Persistent AdMob MREC Banner at bottom
        MrecAdView()
    }

    // Rewarded Ad Confirmation Popup to Save Image
    if (showSaveAdDialog) {
        WatchAdConfirmationDialog(
            title = "Watch Ad to Save Image",
            description = "Watch a short rewarded ad to save your enhanced high-definition photo directly to your gallery.",
            confirmButtonText = "Watch Ad & Save",
            icon = Icons.Filled.Download,
            onDismiss = { showSaveAdDialog = false },
            onConfirm = {
                showSaveAdDialog = false
                if (activity != null) {
                    RewardedAdManager.showAd(activity) {
                        viewModel.saveResultToGallery()
                    }
                } else {
                    viewModel.saveResultToGallery()
                }
            }
        )
    }

    // Rewarded Ad Confirmation Popup to Share Image
    if (showShareAdDialog) {
        WatchAdConfirmationDialog(
            title = "Watch Ad to Share Image",
            description = "Watch a short rewarded ad to share your crystal-clear enhanced photo with friends and family.",
            confirmButtonText = "Watch Ad & Share",
            icon = Icons.Filled.Share,
            onDismiss = { showShareAdDialog = false },
            onConfirm = {
                showShareAdDialog = false
                if (activity != null) {
                    RewardedAdManager.showAd(activity) {
                        viewModel.shareResult()
                    }
                } else {
                    viewModel.shareResult()
                }
            }
        )
    }
}
