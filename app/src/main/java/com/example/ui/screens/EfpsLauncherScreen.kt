package com.example.ui.screens

import android.content.Intent
import android.webkit.CookieManager
import android.webkit.WebSettings
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.efps.EfpsSmartActivity
import com.example.efps.EfpsSubscriptionManager
import com.example.ui.components.BannerAdView
import com.example.ui.components.MrecAdView
import com.example.ui.icons.AppIcons

private val LauncherBg = Color(0xFF090D16)
private val LauncherButtonGreen = Color(0xFF16A34A)
private val PremiumPillBg = Color(0xFF14532D)
private val PremiumGold = Color(0xFFFACC15)

@Composable
fun EfpsLauncherScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val isEfpsPremium by EfpsSubscriptionManager.isPremiumFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        EfpsSubscriptionManager.initAndSync(context) { active ->
            if (!active) {
                com.example.utils.RewardedAdManager.loadAd(context)
            }
        }
        withContext(Dispatchers.IO) {
            runCatching { InetAddress.getAllByName("efps.gujarat.gov.in") }
            runCatching { CookieManager.getInstance() }
            runCatching { WebSettings.getDefaultUserAgent(context) }
        }
    }

    Scaffold(
        containerColor = LauncherBg,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("efps_launcher_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LauncherBg)
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Center Button (+ Premium status pill when subscribed)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isEfpsPremium) {
                    Surface(
                        color = PremiumPillBg,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.padding(bottom = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.StarRate,
                                contentDescription = null,
                                tint = PremiumGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "eFPS 6-Month Premium • Ad-Free & Smart ON",
                                color = PremiumGold,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val intent = Intent(context, EfpsSmartActivity::class.java)
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("open_efps_mobile_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LauncherButtonGreen,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "open eFPS in Mobile",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    )
                }
            }

            // Bottom Ads: Shown ONLY when Card 00 6-Month Subscription is NOT active
            if (!isEfpsPremium) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MrecAdView()
                    BannerAdView()
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
