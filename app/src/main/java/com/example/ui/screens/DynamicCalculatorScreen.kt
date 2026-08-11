package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculationOutput
import com.example.data.model.CalculationResultItem
import com.example.data.model.CalculatorType
import com.example.ui.components.MrecAdView
import com.example.ui.viewmodel.CalculatorUiEvent
import com.example.ui.viewmodel.SmartCalculatorViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicCalculatorScreen(
    viewModel: SmartCalculatorViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val currentType by viewModel.currentType.collectAsState()
    val inputs by viewModel.inputs.collectAsState()
    val calculationOutput by viewModel.calculationOutput.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isAddGst by viewModel.isAddGst.collectAsState()
    val isTenureInYears by viewModel.isTenureInYears.collectAsState()
    val historyList by viewModel.historyList.collectAsState()

    var showHistorySheet by remember { mutableStateOf(false) }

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
            Surface(
                color = Color(0xFF0B2239),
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
                            .testTag("dynamic_calc_back_btn")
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
                            text = currentType.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = currentType.description,
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier.testTag("dynamic_calc_history_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "History",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Calculator Input Form Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Enter Calculation Details",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Dynamic Form Fields based on Type
                        DynamicFormFields(
                            type = currentType,
                            inputs = inputs,
                            isAddGst = isAddGst,
                            isTenureInYears = isTenureInYears,
                            onInputChange = { key, value -> viewModel.updateInput(key, value) },
                            onAddGstChange = { viewModel.setAddGst(it) },
                            onTenureInYearsChange = { viewModel.setTenureInYears(it) }
                        )

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = errorMessage ?: "",
                                color = Color(0xFFEF4444),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { viewModel.triggerCalculateExplicit() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("calculate_action_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(currentType.badgeColorHex)
                            )
                        ) {
                            Text(
                                text = "Calculate",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Result Card
                AnimatedVisibility(
                    visible = calculationOutput != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    calculationOutput?.let { output ->
                        CalculatorResultCard(
                            output = output,
                            type = currentType,
                            onCopy = { viewModel.copyCurrentResult() },
                            onShare = { viewModel.shareCurrentResult() },
                            onSave = { viewModel.saveCurrentCalculation() }
                        )
                    }
                }
            }

            // Fixed MREC Ad Container at Bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(vertical = 6.dp),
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
fun DynamicFormFields(
    type: CalculatorType,
    inputs: Map<String, String>,
    isAddGst: Boolean,
    isTenureInYears: Boolean,
    onInputChange: (String, String) -> Unit,
    onAddGstChange: (Boolean) -> Unit,
    onTenureInYearsChange: (Boolean) -> Unit
) {
    when (type) {
        CalculatorType.PERCENTAGE -> {
            CalculatorTextField(
                label = "Total Marks",
                value = inputs["total"] ?: "",
                onValueChange = { onInputChange("total", it) },
                placeholder = "e.g. 500",
                testTag = "input_total_marks"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Obtained Marks",
                value = inputs["obtained"] ?: "",
                onValueChange = { onInputChange("obtained", it) },
                placeholder = "e.g. 425",
                testTag = "input_obtained_marks"
            )
        }
        CalculatorType.DISCOUNT -> {
            CalculatorTextField(
                label = "Original Price (₹)",
                value = inputs["original"] ?: "",
                onValueChange = { onInputChange("original", it) },
                placeholder = "e.g. 1999",
                testTag = "input_original_price"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Discount Percentage (%)",
                value = inputs["discount"] ?: "",
                onValueChange = { onInputChange("discount", it) },
                placeholder = "e.g. 20",
                testTag = "input_discount_pct"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("10", "15", "20", "25", "50").forEach { pct ->
                    PresetChip(text = "$pct%", onClick = { onInputChange("discount", pct) })
                }
            }
        }
        CalculatorType.GST -> {
            // Add/Remove GST mode switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1F5F9))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isAddGst) Color(0xFF10B981) else Color.Transparent)
                        .clickable { onAddGstChange(true) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Add GST (+)",
                        color = if (isAddGst) Color.White else Color(0xFF64748B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!isAddGst) Color(0xFF10B981) else Color.Transparent)
                        .clickable { onAddGstChange(false) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Remove GST (-)",
                        color = if (!isAddGst) Color.White else Color(0xFF64748B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            CalculatorTextField(
                label = if (isAddGst) "Base Amount (₹)" else "Total Amount Including GST (₹)",
                value = inputs["amount"] ?: "",
                onValueChange = { onInputChange("amount", it) },
                placeholder = "e.g. 10000",
                testTag = "input_gst_amount"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "GST Percentage (%)",
                value = inputs["gst"] ?: "",
                onValueChange = { onInputChange("gst", it) },
                placeholder = "e.g. 18",
                testTag = "input_gst_pct"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("5", "12", "18", "28").forEach { pct ->
                    PresetChip(text = "$pct%", onClick = { onInputChange("gst", pct) })
                }
            }
        }
        CalculatorType.SIP -> {
            CalculatorTextField(
                label = "Monthly Investment (₹)",
                value = inputs["monthly"] ?: "",
                onValueChange = { onInputChange("monthly", it) },
                placeholder = "e.g. 5000",
                testTag = "input_sip_monthly"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Expected Annual Return Rate (%)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 12",
                testTag = "input_sip_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Tenure Period (Years)",
                value = inputs["years"] ?: "",
                onValueChange = { onInputChange("years", it) },
                placeholder = "e.g. 10",
                testTag = "input_sip_years"
            )
        }
        CalculatorType.LOAN_EMI -> {
            CalculatorTextField(
                label = "Loan Amount (₹)",
                value = inputs["amount"] ?: "",
                onValueChange = { onInputChange("amount", it) },
                placeholder = "e.g. 500000",
                testTag = "input_loan_amount"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Annual Interest Rate (%)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 8.5",
                testTag = "input_loan_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                CalculatorTextField(
                    label = if (isTenureInYears) "Tenure (Years)" else "Tenure (Months)",
                    value = inputs["tenure"] ?: "",
                    onValueChange = { onInputChange("tenure", it) },
                    placeholder = if (isTenureInYears) "e.g. 5" else "e.g. 60",
                    modifier = Modifier.weight(1f),
                    testTag = "input_loan_tenure"
                )
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .padding(top = 22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF1F5F9))
                ) {
                    Box(
                        modifier = Modifier
                            .clickable { onTenureInYearsChange(true) }
                            .background(if (isTenureInYears) Color(0xFFF97316) else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Text("Yr", color = if (isTenureInYears) Color.White else Color.DarkGray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clickable { onTenureInYearsChange(false) }
                            .background(if (!isTenureInYears) Color(0xFFF97316) else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Text("Mo", color = if (!isTenureInYears) Color.White else Color.DarkGray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        CalculatorType.SIMPLE_INTEREST -> {
            CalculatorTextField(
                label = "Principal Amount (₹)",
                value = inputs["principal"] ?: "",
                onValueChange = { onInputChange("principal", it) },
                placeholder = "e.g. 100000",
                testTag = "input_si_principal"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Interest Rate (% p.a.)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 7",
                testTag = "input_si_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Time Duration (Years)",
                value = inputs["time"] ?: "",
                onValueChange = { onInputChange("time", it) },
                placeholder = "e.g. 3",
                testTag = "input_si_time"
            )
        }
        CalculatorType.FD -> {
            CalculatorTextField(
                label = "Deposit Amount (₹)",
                value = inputs["deposit"] ?: "",
                onValueChange = { onInputChange("deposit", it) },
                placeholder = "e.g. 200000",
                testTag = "input_fd_deposit"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Interest Rate (% p.a.)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 6.8",
                testTag = "input_fd_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Duration (Years)",
                value = inputs["duration"] ?: "",
                onValueChange = { onInputChange("duration", it) },
                placeholder = "e.g. 2",
                testTag = "input_fd_duration"
            )
        }
        CalculatorType.RD -> {
            CalculatorTextField(
                label = "Monthly Deposit (₹)",
                value = inputs["deposit"] ?: "",
                onValueChange = { onInputChange("deposit", it) },
                placeholder = "e.g. 2000",
                testTag = "input_rd_deposit"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Interest Rate (% p.a.)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 7.1",
                testTag = "input_rd_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Duration (Months)",
                value = inputs["duration"] ?: "",
                onValueChange = { onInputChange("duration", it) },
                placeholder = "e.g. 24",
                testTag = "input_rd_duration"
            )
        }
        CalculatorType.AGE -> {
            Text(
                text = "Enter Date of Birth",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF475569)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalculatorTextField(
                    label = "Day",
                    value = inputs["day"] ?: "",
                    onValueChange = { onInputChange("day", it) },
                    placeholder = "DD",
                    modifier = Modifier.weight(1f),
                    testTag = "input_age_day"
                )
                CalculatorTextField(
                    label = "Month",
                    value = inputs["month"] ?: "",
                    onValueChange = { onInputChange("month", it) },
                    placeholder = "MM",
                    modifier = Modifier.weight(1f),
                    testTag = "input_age_month"
                )
                CalculatorTextField(
                    label = "Year",
                    value = inputs["year"] ?: "",
                    onValueChange = { onInputChange("year", it) },
                    placeholder = "YYYY",
                    modifier = Modifier.weight(1.2f),
                    testTag = "input_age_year"
                )
            }
        }
        CalculatorType.PROFIT_LOSS -> {
            CalculatorTextField(
                label = "Cost Price (₹)",
                value = inputs["cp"] ?: "",
                onValueChange = { onInputChange("cp", it) },
                placeholder = "e.g. 1500",
                testTag = "input_pl_cp"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Selling Price (₹)",
                value = inputs["sp"] ?: "",
                onValueChange = { onInputChange("sp", it) },
                placeholder = "e.g. 1850",
                testTag = "input_pl_sp"
            )
        }
        CalculatorType.FUEL_COST -> {
            CalculatorTextField(
                label = "Total Distance (km)",
                value = inputs["distance"] ?: "",
                onValueChange = { onInputChange("distance", it) },
                placeholder = "e.g. 250",
                testTag = "input_fuel_distance"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Vehicle Mileage (km/l)",
                value = inputs["mileage"] ?: "",
                onValueChange = { onInputChange("mileage", it) },
                placeholder = "e.g. 18",
                testTag = "input_fuel_mileage"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Fuel Price Per Liter (₹)",
                value = inputs["price"] ?: "",
                onValueChange = { onInputChange("price", it) },
                placeholder = "e.g. 96.5",
                testTag = "input_fuel_price"
            )
        }
        CalculatorType.BMI -> {
            CalculatorTextField(
                label = "Height (cm)",
                value = inputs["height"] ?: "",
                onValueChange = { onInputChange("height", it) },
                placeholder = "e.g. 175",
                testTag = "input_bmi_height"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Weight (kg)",
                value = inputs["weight"] ?: "",
                onValueChange = { onInputChange("weight", it) },
                placeholder = "e.g. 70",
                testTag = "input_bmi_weight"
            )
        }
        CalculatorType.PROFIT_MARGIN -> {
            CalculatorTextField(
                label = "Cost Price (₹)",
                value = inputs["cp"] ?: "",
                onValueChange = { onInputChange("cp", it) },
                placeholder = "e.g. 1000",
                testTag = "input_pm_cp"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Selling Price (₹)",
                value = inputs["sp"] ?: "",
                onValueChange = { onInputChange("sp", it) },
                placeholder = "e.g. 1250",
                testTag = "input_pm_sp"
            )
        }
        CalculatorType.ELECTRICITY_BILL -> {
            CalculatorTextField(
                label = "Units Consumed (kWh)",
                value = inputs["units"] ?: "",
                onValueChange = { onInputChange("units", it) },
                placeholder = "e.g. 250",
                testTag = "input_elec_units"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Cost Per Unit (₹)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 7.5",
                testTag = "input_elec_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Fixed Charges (₹) [Optional]",
                value = inputs["fixed"] ?: "",
                onValueChange = { onInputChange("fixed", it) },
                placeholder = "e.g. 100",
                testTag = "input_elec_fixed"
            )
        }
        CalculatorType.GOLD_PRICE -> {
            CalculatorTextField(
                label = "Gold Weight (Grams)",
                value = inputs["weight"] ?: "",
                onValueChange = { onInputChange("weight", it) },
                placeholder = "e.g. 10",
                testTag = "input_gold_weight"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Gold Rate Per Gram (₹)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 6850",
                testTag = "input_gold_rate"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1", "8", "10", "50", "100").forEach { g ->
                    PresetChip(text = "${g}g", onClick = { onInputChange("weight", g) })
                }
            }
        }
        CalculatorType.UNIT_CONVERTER -> {
            val selectedCat = inputs["category"] ?: "Length"
            val selectedFrom = inputs["from"] ?: "Meter"
            val selectedTo = inputs["to"] ?: "Feet"

            Text("Select Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Length", "Weight", "Area", "Volume").forEach { cat ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selectedCat == cat) Color(0xFF0284C7) else Color(0xFFF1F5F9))
                            .clickable {
                                onInputChange("category", cat)
                                val (defaultFrom, defaultTo) = when (cat) {
                                    "Length" -> "Meter" to "Feet"
                                    "Weight" -> "Gram" to "Kilogram"
                                    "Area" -> "Square Feet" to "Square Meter"
                                    "Volume" -> "Liter" to "Milliliter"
                                    else -> "Meter" to "Feet"
                                }
                                onInputChange("from", defaultFrom)
                                onInputChange("to", defaultTo)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(cat, color = if (selectedCat == cat) Color.White else Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val availableUnits = when (selectedCat) {
                "Length" -> listOf("Meter", "Kilometer", "Feet", "Inch", "Mile")
                "Weight" -> listOf("Gram", "Kilogram", "Pound")
                "Area" -> listOf("Square Feet", "Square Meter", "Acre", "Hectare")
                "Volume" -> listOf("Liter", "Milliliter")
                else -> listOf("Meter", "Feet")
            }

            Text("From Unit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                availableUnits.forEach { u ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selectedFrom == u) Color(0xFF0369A1) else Color(0xFFF8FAFC))
                            .border(1.dp, if (selectedFrom == u) Color(0xFF0284C7) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .clickable { onInputChange("from", u) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(u, color = if (selectedFrom == u) Color.White else Color(0xFF334155), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("To Unit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                availableUnits.forEach { u ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selectedTo == u) Color(0xFF0369A1) else Color(0xFFF8FAFC))
                            .border(1.dp, if (selectedTo == u) Color(0xFF0284C7) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .clickable { onInputChange("to", u) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(u, color = if (selectedTo == u) Color.White else Color(0xFF334155), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            CalculatorTextField(
                label = "Value to Convert",
                value = inputs["value"] ?: "",
                onValueChange = { onInputChange("value", it) },
                placeholder = "e.g. 10",
                testTag = "input_unit_value"
            )
        }
        CalculatorType.PPF -> {
            CalculatorTextField(
                label = "Annual Investment (₹)",
                value = inputs["annual"] ?: "",
                onValueChange = { onInputChange("annual", it) },
                placeholder = "e.g. 150000",
                testTag = "input_ppf_annual"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Interest Rate (% p.a.)",
                value = inputs["rate"] ?: "7.1",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "7.1",
                testTag = "input_ppf_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Investment Years",
                value = inputs["years"] ?: "15",
                onValueChange = { onInputChange("years", it) },
                placeholder = "e.g. 15",
                testTag = "input_ppf_years"
            )
        }
        CalculatorType.CREDIT_CARD_EMI -> {
            CalculatorTextField(
                label = "Purchase Amount (₹)",
                value = inputs["amount"] ?: "",
                onValueChange = { onInputChange("amount", it) },
                placeholder = "e.g. 45000",
                testTag = "input_cc_amount"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Annual Interest Rate (%)",
                value = inputs["rate"] ?: "",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 16",
                testTag = "input_cc_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "EMI Duration (Months)",
                value = inputs["months"] ?: "",
                onValueChange = { onInputChange("months", it) },
                placeholder = "e.g. 12",
                testTag = "input_cc_months"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("3", "6", "9", "12", "18", "24").forEach { m ->
                    PresetChip(text = "${m}m", onClick = { onInputChange("months", m) })
                }
            }
        }
        CalculatorType.PROPERTY_COST -> {
            CalculatorTextField(
                label = "Property Base Value (₹)",
                value = inputs["value"] ?: "",
                onValueChange = { onInputChange("value", it) },
                placeholder = "e.g. 5000000",
                testTag = "input_prop_value"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Stamp Duty Percentage (%)",
                value = inputs["stamp"] ?: "",
                onValueChange = { onInputChange("stamp", it) },
                placeholder = "e.g. 5",
                testTag = "input_prop_stamp"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Registration Charges Percentage (%)",
                value = inputs["reg"] ?: "",
                onValueChange = { onInputChange("reg", it) },
                placeholder = "e.g. 1",
                testTag = "input_prop_reg"
            )
        }
        CalculatorType.CONSTRUCTION_MATERIAL -> {
            CalculatorTextField(
                label = "Room Length (Feet)",
                value = inputs["length"] ?: "",
                onValueChange = { onInputChange("length", it) },
                placeholder = "e.g. 12",
                testTag = "input_mat_length"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Room Width (Feet)",
                value = inputs["width"] ?: "",
                onValueChange = { onInputChange("width", it) },
                placeholder = "e.g. 10",
                testTag = "input_mat_width"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Wall Height (Feet)",
                value = inputs["height"] ?: "",
                onValueChange = { onInputChange("height", it) },
                placeholder = "e.g. 10",
                testTag = "input_mat_height"
            )
        }
        CalculatorType.SALARY -> {
            val isAnnual = inputs["isAnnual"]?.toBoolean() ?: false
            Text("Salary Input Period", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isAnnual) Color(0xFF16A34A) else Color(0xFFF1F5F9))
                        .clickable { onInputChange("isAnnual", "false") }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Monthly Salary", color = if (!isAnnual) Color.White else Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isAnnual) Color(0xFF16A34A) else Color(0xFFF1F5F9))
                        .clickable { onInputChange("isAnnual", "true") }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Annual Salary", color = if (isAnnual) Color.White else Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = if (isAnnual) "Gross Annual Salary (₹)" else "Gross Monthly Salary (₹)",
                value = inputs["gross"] ?: "",
                onValueChange = { onInputChange("gross", it) },
                placeholder = if (isAnnual) "e.g. 1200000" else "e.g. 100000",
                testTag = "input_salary_gross"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "PF Contribution (%)",
                value = inputs["pf"] ?: "12",
                onValueChange = { onInputChange("pf", it) },
                placeholder = "e.g. 12",
                testTag = "input_salary_pf"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = if (isAnnual) "Other Annual Deductions (₹)" else "Other Monthly Deductions (₹)",
                value = inputs["other"] ?: "0",
                onValueChange = { onInputChange("other", it) },
                placeholder = "e.g. 2000",
                testTag = "input_salary_other"
            )
        }
        CalculatorType.HOME_LOAN_ELIGIBILITY -> {
            CalculatorTextField(
                label = "Monthly Income (₹)",
                value = inputs["income"] ?: "",
                onValueChange = { onInputChange("income", it) },
                placeholder = "e.g. 85000",
                testTag = "input_home_income"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Existing Monthly EMIs (₹) [Optional]",
                value = inputs["existingEmi"] ?: "0",
                onValueChange = { onInputChange("existingEmi", it) },
                placeholder = "e.g. 10000",
                testTag = "input_home_existing_emi"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Interest Rate (% p.a.)",
                value = inputs["rate"] ?: "8.5",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 8.5",
                testTag = "input_home_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Loan Tenure (Years)",
                value = inputs["years"] ?: "20",
                onValueChange = { onInputChange("years", it) },
                placeholder = "e.g. 20",
                testTag = "input_home_years"
            )
        }
        CalculatorType.CAR_LOAN -> {
            CalculatorTextField(
                label = "Vehicle On-Road Price (₹)",
                value = inputs["price"] ?: "",
                onValueChange = { onInputChange("price", it) },
                placeholder = "e.g. 850000",
                testTag = "input_car_price"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Down Payment Amount (₹)",
                value = inputs["down"] ?: "",
                onValueChange = { onInputChange("down", it) },
                placeholder = "e.g. 150000",
                testTag = "input_car_down"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Interest Rate (% p.a.)",
                value = inputs["rate"] ?: "9.5",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 9.5",
                testTag = "input_car_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Loan Tenure (Years)",
                value = inputs["years"] ?: "5",
                onValueChange = { onInputChange("years", it) },
                placeholder = "e.g. 5",
                testTag = "input_car_years"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1", "3", "5", "7").forEach { y ->
                    PresetChip(text = "$y Yrs", onClick = { onInputChange("years", y) })
                }
            }
        }
        CalculatorType.CAGR -> {
            CalculatorTextField(
                label = "Initial Investment Amount (₹)",
                value = inputs["initial"] ?: "",
                onValueChange = { onInputChange("initial", it) },
                placeholder = "e.g. 100000",
                testTag = "input_cagr_initial"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Final Investment Value (₹)",
                value = inputs["final"] ?: "",
                onValueChange = { onInputChange("final", it) },
                placeholder = "e.g. 250000",
                testTag = "input_cagr_final"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Investment Duration (Years)",
                value = inputs["years"] ?: "",
                onValueChange = { onInputChange("years", it) },
                placeholder = "e.g. 5",
                testTag = "input_cagr_years"
            )
        }
        CalculatorType.GOAL_SIP -> {
            CalculatorTextField(
                label = "Future Goal Target Amount (₹)",
                value = inputs["target"] ?: "",
                onValueChange = { onInputChange("target", it) },
                placeholder = "e.g. 5000000",
                testTag = "input_goal_target"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Expected Annual Return (% p.a.)",
                value = inputs["rate"] ?: "12",
                onValueChange = { onInputChange("rate", it) },
                placeholder = "e.g. 12",
                testTag = "input_goal_rate"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Investment Horizon (Years)",
                value = inputs["years"] ?: "10",
                onValueChange = { onInputChange("years", it) },
                placeholder = "e.g. 10",
                testTag = "input_goal_years"
            )
        }
        CalculatorType.BREAK_EVEN -> {
            CalculatorTextField(
                label = "Total Fixed Cost (₹)",
                value = inputs["fixed"] ?: "",
                onValueChange = { onInputChange("fixed", it) },
                placeholder = "e.g. 50000",
                testTag = "input_be_fixed"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Selling Price Per Unit (₹)",
                value = inputs["sp"] ?: "",
                onValueChange = { onInputChange("sp", it) },
                placeholder = "e.g. 100",
                testTag = "input_be_sp"
            )
            Spacer(modifier = Modifier.height(12.dp))
            CalculatorTextField(
                label = "Variable Cost Per Unit (₹)",
                value = inputs["cp"] ?: "",
                onValueChange = { onInputChange("cp", it) },
                placeholder = "e.g. 60",
                testTag = "input_be_cp"
            )
        }
        CalculatorType.INDIA_TAX -> {
            CalculatorTextField(
                label = "Gross Annual Income (₹)",
                value = inputs["income"] ?: "",
                onValueChange = { onInputChange("income", it) },
                placeholder = "e.g. 1200000",
                testTag = "input_tax_income"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("500000", "750000", "1000000", "1500000", "2000000").forEach { inc ->
                    PresetChip(text = "₹${inc.toInt() / 100000}L", onClick = { onInputChange("income", inc) })
                }
            }
        }
        CalculatorType.TIME -> {
            val isWorkMode = inputs["isWorkMode"]?.toBoolean() ?: false
            Text("Time Calculation Mode", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isWorkMode) Color(0xFF0284C7) else Color(0xFFF1F5F9))
                        .clickable { onInputChange("isWorkMode", "false") }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Add Time Durations", color = if (!isWorkMode) Color.White else Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isWorkMode) Color(0xFF0284C7) else Color(0xFFF1F5F9))
                        .clickable { onInputChange("isWorkMode", "true") }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Working Hours", color = if (isWorkMode) Color.White else Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (!isWorkMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalculatorTextField(
                        label = "Hours 1",
                        value = inputs["h1"] ?: "",
                        onValueChange = { onInputChange("h1", it) },
                        placeholder = "e.g. 2",
                        modifier = Modifier.weight(1f),
                        testTag = "input_time_h1"
                    )
                    CalculatorTextField(
                        label = "Minutes 1",
                        value = inputs["m1"] ?: "",
                        onValueChange = { onInputChange("m1", it) },
                        placeholder = "e.g. 45",
                        modifier = Modifier.weight(1f),
                        testTag = "input_time_m1"
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalculatorTextField(
                        label = "Hours 2",
                        value = inputs["h2"] ?: "",
                        onValueChange = { onInputChange("h2", it) },
                        placeholder = "e.g. 3",
                        modifier = Modifier.weight(1f),
                        testTag = "input_time_h2"
                    )
                    CalculatorTextField(
                        label = "Minutes 2",
                        value = inputs["m2"] ?: "",
                        onValueChange = { onInputChange("m2", it) },
                        placeholder = "e.g. 30",
                        modifier = Modifier.weight(1f),
                        testTag = "input_time_m2"
                    )
                }
            } else {
                Text("Start Time (24h format)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalculatorTextField(
                        label = "Hour (0-23)",
                        value = inputs["h1"] ?: "",
                        onValueChange = { onInputChange("h1", it) },
                        placeholder = "e.g. 9",
                        modifier = Modifier.weight(1f),
                        testTag = "input_work_sh"
                    )
                    CalculatorTextField(
                        label = "Minute (0-59)",
                        value = inputs["m1"] ?: "",
                        onValueChange = { onInputChange("m1", it) },
                        placeholder = "e.g. 0",
                        modifier = Modifier.weight(1f),
                        testTag = "input_work_sm"
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("End Time (24h format)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalculatorTextField(
                        label = "Hour (0-23)",
                        value = inputs["h2"] ?: "",
                        onValueChange = { onInputChange("h2", it) },
                        placeholder = "e.g. 17",
                        modifier = Modifier.weight(1f),
                        testTag = "input_work_eh"
                    )
                    CalculatorTextField(
                        label = "Minute (0-59)",
                        value = inputs["m2"] ?: "",
                        onValueChange = { onInputChange("m2", it) },
                        placeholder = "e.g. 30",
                        modifier = Modifier.weight(1f),
                        testTag = "input_work_em"
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                CalculatorTextField(
                    label = "Break Duration (Minutes)",
                    value = inputs["break"] ?: "0",
                    onValueChange = { onInputChange("break", it) },
                    placeholder = "e.g. 45",
                    testTag = "input_work_break"
                )
            }
        }
        CalculatorType.BODY_FAT -> {
            val gender = inputs["gender"] ?: "male"
            Text("Gender", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (gender == "male") Color(0xFF2563EB) else Color(0xFFF1F5F9))
                        .clickable { onInputChange("gender", "male") }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text("Male", color = if (gender == "male") Color.White else Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (gender == "female") Color(0xFFEC4899) else Color(0xFFF1F5F9))
                        .clickable { onInputChange("gender", "female") }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text("Female", color = if (gender == "female") Color.White else Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorTextField(
                    label = "Age (Years)",
                    value = inputs["age"] ?: "",
                    onValueChange = { onInputChange("age", it) },
                    placeholder = "e.g. 28",
                    modifier = Modifier.weight(1f),
                    testTag = "input_bf_age"
                )
                CalculatorTextField(
                    label = "Weight (kg)",
                    value = inputs["weight"] ?: "",
                    onValueChange = { onInputChange("weight", it) },
                    placeholder = "e.g. 70",
                    modifier = Modifier.weight(1f),
                    testTag = "input_bf_weight"
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorTextField(
                    label = "Height (cm)",
                    value = inputs["height"] ?: "",
                    onValueChange = { onInputChange("height", it) },
                    placeholder = "e.g. 175",
                    modifier = Modifier.weight(1f),
                    testTag = "input_bf_height"
                )
                CalculatorTextField(
                    label = "Waist (cm)",
                    value = inputs["waist"] ?: "",
                    onValueChange = { onInputChange("waist", it) },
                    placeholder = "e.g. 85",
                    modifier = Modifier.weight(1f),
                    testTag = "input_bf_waist"
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorTextField(
                    label = "Neck (cm)",
                    value = inputs["neck"] ?: "",
                    onValueChange = { onInputChange("neck", it) },
                    placeholder = "e.g. 38",
                    modifier = Modifier.weight(1f),
                    testTag = "input_bf_neck"
                )
                if (gender == "female") {
                    CalculatorTextField(
                        label = "Hip (cm)",
                        value = inputs["hip"] ?: "",
                        onValueChange = { onInputChange("hip", it) },
                        placeholder = "e.g. 95",
                        modifier = Modifier.weight(1f),
                        testTag = "input_bf_hip"
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF334155)
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color(0xFF94A3B8), fontSize = 14.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Color(0xFF0F172A),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFF0F172A),
                unfocusedTextColor = Color(0xFF0F172A),
                focusedBorderColor = Color(0xFF2563EB),
                unfocusedBorderColor = Color(0xFFE2E8F0),
                focusedContainerColor = Color(0xFFF8FAFC),
                unfocusedContainerColor = Color(0xFFF8FAFC)
            )
        )
    }
}

@Composable
fun PresetChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFEFF6FF))
            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = Color(0xFF1D4ED8),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CalculatorResultCard(
    output: CalculationOutput,
    type: CalculatorType,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Calculation Result",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Primary Highlight Item
            val primaryItem = output.items.firstOrNull { it.highlight } ?: output.items.firstOrNull()
            if (primaryItem != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(type.badgeColorHex).copy(alpha = 0.1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = primaryItem.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(type.badgeColorHex)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = primaryItem.value,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Other Breakdown items
            output.items.filter { it != primaryItem }.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.label,
                        fontSize = 13.sp,
                        color = Color(0xFF475569)
                    )

                    if (item.badgeColor != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = item.badgeColor
                        ) {
                            Text(
                                text = item.value,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = item.value,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons: Copy, Share, Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_copy_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_share_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", fontSize = 12.sp)
                }

                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_save_btn"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A))
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save", fontSize = 12.sp, color = Color.White)
                }
            }
        }
    }
}
