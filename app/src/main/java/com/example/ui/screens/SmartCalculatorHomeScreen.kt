package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.model.CalculatorType
import com.example.ui.components.MrecAdView
import com.example.ui.viewmodel.CalculatorUiEvent
import com.example.ui.viewmodel.SmartCalculatorViewModel
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CalculatorCategory(val displayName: String) {
    ALL("⭐ All"),
    POPULAR("🔥 Popular"),
    FINANCE("💰 Finance"),
    LOANS_INVESTMENT("🏦 Loans & Investment"),
    BUSINESS_GST("🛒 Business & GST"),
    PROPERTY("🏠 Property"),
    DAILY_LIFE("⚡ Daily Life"),
    HEALTH("❤️ Health"),
    ADVANCED("📊 Advanced")
}

val ALL_CALCULATORS_ORDERED = listOf(
    CalculatorType.GST,
    CalculatorType.DISCOUNT,
    CalculatorType.PERCENTAGE,
    CalculatorType.AGE,
    CalculatorType.LOAN_EMI,
    CalculatorType.SIP,
    CalculatorType.SIMPLE_INTEREST,
    CalculatorType.PROFIT_LOSS,
    CalculatorType.FUEL_COST,
    CalculatorType.UNIT_CONVERTER,
    CalculatorType.FD,
    CalculatorType.RD,
    CalculatorType.SALARY,
    CalculatorType.ELECTRICITY_BILL,
    CalculatorType.BMI,
    CalculatorType.CREDIT_CARD_EMI,
    CalculatorType.HOME_LOAN_ELIGIBILITY,
    CalculatorType.PPF,
    CalculatorType.GOLD_PRICE,
    CalculatorType.INDIA_TAX,
    CalculatorType.CAR_LOAN,
    CalculatorType.GOAL_SIP,
    CalculatorType.PROFIT_MARGIN,
    CalculatorType.CAGR,
    CalculatorType.PROPERTY_COST,
    CalculatorType.TIME,
    CalculatorType.CONSTRUCTION_MATERIAL,
    CalculatorType.BODY_FAT,
    CalculatorType.BREAK_EVEN
)

fun getCalculatorsForCategory(category: CalculatorCategory): List<CalculatorType> {
    return when (category) {
        CalculatorCategory.ALL -> ALL_CALCULATORS_ORDERED
        CalculatorCategory.POPULAR -> listOf(
            CalculatorType.GST,
            CalculatorType.DISCOUNT,
            CalculatorType.PERCENTAGE,
            CalculatorType.AGE,
            CalculatorType.LOAN_EMI,
            CalculatorType.SIP,
            CalculatorType.SIMPLE_INTEREST,
            CalculatorType.PROFIT_LOSS,
            CalculatorType.FUEL_COST,
            CalculatorType.UNIT_CONVERTER
        )
        CalculatorCategory.FINANCE -> listOf(
            CalculatorType.FD,
            CalculatorType.RD,
            CalculatorType.PPF,
            CalculatorType.SIP,
            CalculatorType.GOAL_SIP,
            CalculatorType.CAGR,
            CalculatorType.SALARY,
            CalculatorType.INDIA_TAX
        )
        CalculatorCategory.LOANS_INVESTMENT -> listOf(
            CalculatorType.LOAN_EMI,
            CalculatorType.HOME_LOAN_ELIGIBILITY,
            CalculatorType.CAR_LOAN,
            CalculatorType.CREDIT_CARD_EMI,
            CalculatorType.SIP,
            CalculatorType.GOAL_SIP,
            CalculatorType.FD,
            CalculatorType.RD
        )
        CalculatorCategory.BUSINESS_GST -> listOf(
            CalculatorType.GST,
            CalculatorType.DISCOUNT,
            CalculatorType.PROFIT_LOSS,
            CalculatorType.PROFIT_MARGIN,
            CalculatorType.BREAK_EVEN,
            CalculatorType.SALARY
        )
        CalculatorCategory.PROPERTY -> listOf(
            CalculatorType.PROPERTY_COST,
            CalculatorType.CONSTRUCTION_MATERIAL,
            CalculatorType.HOME_LOAN_ELIGIBILITY
        )
        CalculatorCategory.DAILY_LIFE -> listOf(
            CalculatorType.AGE,
            CalculatorType.FUEL_COST,
            CalculatorType.ELECTRICITY_BILL,
            CalculatorType.UNIT_CONVERTER,
            CalculatorType.TIME,
            CalculatorType.GOLD_PRICE
        )
        CalculatorCategory.HEALTH -> listOf(
            CalculatorType.BMI,
            CalculatorType.BODY_FAT
        )
        CalculatorCategory.ADVANCED -> listOf(
            CalculatorType.CAGR,
            CalculatorType.GOAL_SIP,
            CalculatorType.INDIA_TAX,
            CalculatorType.PROFIT_MARGIN,
            CalculatorType.BREAK_EVEN
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartCalculatorHomeScreen(
    viewModel: SmartCalculatorViewModel,
    onSelectCalculator: (CalculatorType) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var showHistorySheet by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(CalculatorCategory.ALL) }
    val historyList by viewModel.historyList.collectAsState()

    val displayedCalculators = remember(selectedCategory) {
        getCalculatorsForCategory(selectedCategory)
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is CalculatorUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is CalculatorUiEvent.CopyToClipboard -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Calculator Result", event.text))
                }
                is CalculatorUiEvent.ShareResult -> {
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, event.text)
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Share Calculation Result")
                    context.startActivity(shareIntent)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            SmartCalculatorHeader(
                onBackClick = onBackClick,
                onHistoryClick = { showHistorySheet = true }
            )
        },
        containerColor = Color(0xFFF8FAFC) // Light clean background matching dashboard
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Horizontally Scrollable Category Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .testTag("category_bar")
            ) {
                items(CalculatorCategory.entries.toTypedArray()) { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) Color(0xFF0B2239) else Color(0xFFF1F5F9),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) Color(0xFF1E3A5F) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat.displayName,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 3-Column Calculator Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("calculator_grid")
            ) {
                items(
                    items = displayedCalculators,
                    key = { it.id }
                ) { type ->
                    CalculatorGridCard(
                        type = type,
                        onClick = {
                            viewModel.selectCalculator(type)
                            onSelectCalculator(type)
                        }
                    )
                }
            }

            // Fixed MREC Ad Container at Bottom (300x250)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                SmartCalculatorMrecAdBanner()
            }
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            CalculatorHistorySheetContent(
                historyList = historyList,
                onDeleteItem = { viewModel.deleteHistoryItem(it) },
                onClearAll = { viewModel.clearAllHistory() },
                onClose = { showHistorySheet = false }
            )
        }
    }
}

@Composable
fun SmartCalculatorHeader(
    onBackClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    Surface(
        color = Color(0xFF0B2239), // Deep dark navy bar matching screenshot
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF1E3A5F), RoundedCornerShape(8.dp))
                    .testTag("calculator_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Smart Calculator",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "All in One Calculation Tools",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            IconButton(
                onClick = onHistoryClick,
                modifier = Modifier.testTag("calculator_history_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Build, // Wrench / Tools icon matching screenshot
                    contentDescription = "History & Tools",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun CalculatorGridCard(
    type: CalculatorType,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("calc_card_${type.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon Badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(type.badgeColorHex)),
                contentAlignment = Alignment.Center
            ) {
                CalculatorCustomIcon(iconType = type.iconType)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title
            Text(
                text = type.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(type.badgeColorHex),
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 15.sp,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Subtitle
            Text(
                text = type.subtitle,
                fontSize = 10.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 12.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CalculatorCustomIcon(iconType: String) {
    val tint = Color.White
    when (iconType) {
        "percentage" -> {
            Text(text = "%", color = tint, fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
        "discount" -> {
            Box(contentAlignment = Alignment.Center) {
                Text(text = "%", color = tint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        "gst" -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "GST", color = tint, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.dp)
                        .background(tint)
                )
            }
        }
        "sip" -> {
            Icon(imageVector = Icons.Default.ShowChart, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        "emi" -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "₹", color = tint, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
        }
        "interest" -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "₹", color = tint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        "fd" -> {
            Text(text = "₹", color = tint, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        "rd" -> {
            Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        "age" -> {
            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        "profit_loss" -> {
            Icon(imageVector = Icons.Default.Timeline, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        "fuel" -> {
            Canvas(modifier = Modifier.size(24.dp)) {
                drawCircle(color = tint, radius = size.minDimension / 3, style = Stroke(width = 3.dp.toPx()))
            }
        }
        "bmi" -> {
            Text(text = "BMI", color = tint, fontSize = 11.sp, fontWeight = FontWeight.Black)
        }
        "margin" -> {
            Text(text = "M%", color = tint, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
        "electricity" -> {
            Text(text = "⚡", color = tint, fontSize = 18.sp)
        }
        "gold" -> {
            Text(text = "Au", color = tint, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
        "converter" -> {
            Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
        "ppf" -> {
            Text(text = "PPF", color = tint, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        "card_emi" -> {
            Text(text = "💳", color = tint, fontSize = 16.sp)
        }
        "property" -> {
            Text(text = "🏠", color = tint, fontSize = 16.sp)
        }
        "construction" -> {
            Text(text = "🧱", color = tint, fontSize = 16.sp)
        }
        "salary" -> {
            Text(text = "💼", color = tint, fontSize = 16.sp)
        }
        "home_eligibility" -> {
            Text(text = "🏠", color = tint, fontSize = 16.sp)
        }
        "car_loan" -> {
            Text(text = "🚗", color = tint, fontSize = 16.sp)
        }
        "cagr" -> {
            Text(text = "📈", color = tint, fontSize = 16.sp)
        }
        "goal_sip" -> {
            Text(text = "🎯", color = tint, fontSize = 16.sp)
        }
        "break_even" -> {
            Text(text = "⚖️", color = tint, fontSize = 16.sp)
        }
        "india_tax" -> {
            Text(text = "🧾", color = tint, fontSize = 16.sp)
        }
        "time" -> {
            Text(text = "⏱️", color = tint, fontSize = 16.sp)
        }
        "body_fat" -> {
            Text(text = "🏋️", color = tint, fontSize = 16.sp)
        }
        else -> {
            Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = tint)
        }
    }
}

@Composable
fun SmartCalculatorMrecAdBanner() {
    Box(
        modifier = Modifier
            .width(300.dp)
            .height(250.dp)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
            .background(Color.White)
            .testTag("mrec_ad_container"),
        contentAlignment = Alignment.Center
    ) {
        MrecAdView(
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun CalculatorHistorySheetContent(
    historyList: List<CalculatorHistoryEntity>,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Calculation History",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
            }

            if (historyList.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("clear_all_history_btn")
                ) {
                    Text(text = "Clear All", color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (historyList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved calculation history yet.",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.height(350.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyList, key = { it.id }) { item ->
                    HistoryItemCard(item = item, onDelete = { onDeleteItem(item.id) })
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    item: CalculatorHistoryEntity,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val dateString = remember(item.timestamp) { dateFormat.format(Date(item.timestamp)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.calculatorTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    Text(
                        text = dateString,
                        fontSize = 10.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.inputsSummary,
                    fontSize = 11.sp,
                    color = Color(0xFF475569)
                )

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.resultSummary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF2563EB)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = Color(0xFF94A3B8)
                )
            }
        }
    }
}
