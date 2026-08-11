package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.model.CalculationOutput
import com.example.data.model.CalculatorType
import com.example.data.model.SmartCalculatorEngine
import com.example.data.repository.CalculatorRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class CalculatorUiEvent {
    data class ShowToast(val message: String) : CalculatorUiEvent()
    data class CopyToClipboard(val text: String) : CalculatorUiEvent()
    data class ShareResult(val text: String) : CalculatorUiEvent()
}

class SmartCalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CalculatorRepository

    init {
        val dao = AppDatabase.getInstance(application).calculatorHistoryDao()
        repository = CalculatorRepository(dao)
    }

    val historyList: StateFlow<List<CalculatorHistoryEntity>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _currentType = MutableStateFlow(CalculatorType.PERCENTAGE)
    val currentType: StateFlow<CalculatorType> = _currentType.asStateFlow()

    private val _inputs = MutableStateFlow<Map<String, String>>(emptyMap())
    val inputs: StateFlow<Map<String, String>> = _inputs.asStateFlow()

    private val _calculationOutput = MutableStateFlow<CalculationOutput?>(null)
    val calculationOutput: StateFlow<CalculationOutput?> = _calculationOutput.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Specific mode toggles
    private val _isAddGst = MutableStateFlow(true)
    val isAddGst: StateFlow<Boolean> = _isAddGst.asStateFlow()

    private val _isTenureInYears = MutableStateFlow(true)
    val isTenureInYears: StateFlow<Boolean> = _isTenureInYears.asStateFlow()

    private val _uiEvents = MutableSharedFlow<CalculatorUiEvent>()
    val uiEvents: SharedFlow<CalculatorUiEvent> = _uiEvents.asSharedFlow()

    fun selectCalculator(type: CalculatorType) {
        _currentType.value = type
        when (type) {
            CalculatorType.UNIT_CONVERTER -> {
                _inputs.value = mapOf(
                    "category" to "Length",
                    "from" to "Meter",
                    "to" to "Feet"
                )
            }
            CalculatorType.BODY_FAT -> {
                _inputs.value = mapOf("gender" to "male")
            }
            CalculatorType.SALARY -> {
                _inputs.value = mapOf("isAnnual" to "false")
            }
            CalculatorType.TIME -> {
                _inputs.value = mapOf("isWorkMode" to "false")
            }
            else -> {
                _inputs.value = emptyMap()
            }
        }
        _calculationOutput.value = null
        _errorMessage.value = null
    }

    fun updateInput(key: String, value: String) {
        val newInputs = _inputs.value.toMutableMap()
        newInputs[key] = value
        _inputs.value = newInputs
        _errorMessage.value = null
        recalculate()
    }

    fun setAddGst(addGst: Boolean) {
        _isAddGst.value = addGst
        recalculate()
    }

    fun setTenureInYears(inYears: Boolean) {
        _isTenureInYears.value = inYears
        recalculate()
    }

    fun recalculate() {
        val map = _inputs.value
        val type = _currentType.value

        val output = when (type) {
            CalculatorType.PERCENTAGE -> {
                SmartCalculatorEngine.calculatePercentage(
                    map["total"] ?: "",
                    map["obtained"] ?: ""
                )
            }
            CalculatorType.DISCOUNT -> {
                SmartCalculatorEngine.calculateDiscount(
                    map["original"] ?: "",
                    map["discount"] ?: ""
                )
            }
            CalculatorType.GST -> {
                SmartCalculatorEngine.calculateGst(
                    map["amount"] ?: "",
                    map["gst"] ?: "",
                    _isAddGst.value
                )
            }
            CalculatorType.SIP -> {
                SmartCalculatorEngine.calculateSip(
                    map["monthly"] ?: "",
                    map["rate"] ?: "",
                    map["years"] ?: ""
                )
            }
            CalculatorType.LOAN_EMI -> {
                SmartCalculatorEngine.calculateLoanEmi(
                    map["amount"] ?: "",
                    map["rate"] ?: "",
                    map["tenure"] ?: "",
                    _isTenureInYears.value
                )
            }
            CalculatorType.SIMPLE_INTEREST -> {
                SmartCalculatorEngine.calculateSimpleInterest(
                    map["principal"] ?: "",
                    map["rate"] ?: "",
                    map["time"] ?: ""
                )
            }
            CalculatorType.FD -> {
                SmartCalculatorEngine.calculateFd(
                    map["deposit"] ?: "",
                    map["rate"] ?: "",
                    map["duration"] ?: ""
                )
            }
            CalculatorType.RD -> {
                SmartCalculatorEngine.calculateRd(
                    map["deposit"] ?: "",
                    map["rate"] ?: "",
                    map["duration"] ?: ""
                )
            }
            CalculatorType.AGE -> {
                val year = map["year"]?.toIntOrNull()
                val month = map["month"]?.toIntOrNull()
                val day = map["day"]?.toIntOrNull()
                if (year != null && month != null && day != null) {
                    SmartCalculatorEngine.calculateAge(year, month, day)
                } else null
            }
            CalculatorType.PROFIT_LOSS -> {
                SmartCalculatorEngine.calculateProfitLoss(
                    map["cp"] ?: "",
                    map["sp"] ?: ""
                )
            }
            CalculatorType.FUEL_COST -> {
                SmartCalculatorEngine.calculateFuelCost(
                    map["distance"] ?: "",
                    map["mileage"] ?: "",
                    map["price"] ?: ""
                )
            }
            CalculatorType.BMI -> {
                SmartCalculatorEngine.calculateBmi(
                    map["height"] ?: "",
                    map["weight"] ?: ""
                )
            }
            CalculatorType.PROFIT_MARGIN -> {
                SmartCalculatorEngine.calculateProfitMargin(
                    map["cp"] ?: "",
                    map["sp"] ?: ""
                )
            }
            CalculatorType.ELECTRICITY_BILL -> {
                SmartCalculatorEngine.calculateElectricityBill(
                    map["units"] ?: "",
                    map["rate"] ?: "",
                    map["fixed"] ?: ""
                )
            }
            CalculatorType.GOLD_PRICE -> {
                SmartCalculatorEngine.calculateGoldPrice(
                    map["weight"] ?: "",
                    map["rate"] ?: ""
                )
            }
            CalculatorType.UNIT_CONVERTER -> {
                SmartCalculatorEngine.calculateUnitConverter(
                    map["value"] ?: "",
                    map["category"] ?: "Length",
                    map["from"] ?: "Meter",
                    map["to"] ?: "Feet"
                )
            }
            CalculatorType.PPF -> {
                SmartCalculatorEngine.calculatePpf(
                    map["annual"] ?: "",
                    map["rate"] ?: "7.1",
                    map["years"] ?: ""
                )
            }
            CalculatorType.CREDIT_CARD_EMI -> {
                SmartCalculatorEngine.calculateCreditCardEmi(
                    map["amount"] ?: "",
                    map["rate"] ?: "",
                    map["months"] ?: ""
                )
            }
            CalculatorType.PROPERTY_COST -> {
                SmartCalculatorEngine.calculatePropertyCost(
                    map["value"] ?: "",
                    map["stamp"] ?: "",
                    map["reg"] ?: ""
                )
            }
            CalculatorType.CONSTRUCTION_MATERIAL -> {
                SmartCalculatorEngine.calculateConstructionMaterial(
                    map["length"] ?: "",
                    map["width"] ?: "",
                    map["height"] ?: ""
                )
            }
            CalculatorType.SALARY -> {
                SmartCalculatorEngine.calculateSalary(
                    map["gross"] ?: "",
                    map["pf"] ?: "12",
                    map["other"] ?: "0",
                    map["isAnnual"]?.toBoolean() ?: false
                )
            }
            CalculatorType.HOME_LOAN_ELIGIBILITY -> {
                SmartCalculatorEngine.calculateHomeLoanEligibility(
                    map["income"] ?: "",
                    map["existingEmi"] ?: "0",
                    map["rate"] ?: "",
                    map["years"] ?: ""
                )
            }
            CalculatorType.CAR_LOAN -> {
                SmartCalculatorEngine.calculateCarLoan(
                    map["price"] ?: "",
                    map["down"] ?: "0",
                    map["rate"] ?: "",
                    map["years"] ?: ""
                )
            }
            CalculatorType.CAGR -> {
                SmartCalculatorEngine.calculateCagr(
                    map["initial"] ?: "",
                    map["final"] ?: "",
                    map["years"] ?: ""
                )
            }
            CalculatorType.GOAL_SIP -> {
                SmartCalculatorEngine.calculateGoalSip(
                    map["target"] ?: "",
                    map["rate"] ?: "",
                    map["years"] ?: ""
                )
            }
            CalculatorType.BREAK_EVEN -> {
                SmartCalculatorEngine.calculateBreakEven(
                    map["fixed"] ?: "",
                    map["sp"] ?: "",
                    map["cp"] ?: ""
                )
            }
            CalculatorType.INDIA_TAX -> {
                SmartCalculatorEngine.calculateIndiaTax(
                    map["income"] ?: ""
                )
            }
            CalculatorType.TIME -> {
                SmartCalculatorEngine.calculateTime(
                    map["isWorkMode"]?.toBoolean() ?: false,
                    map["h1"] ?: "",
                    map["m1"] ?: "",
                    map["h2"] ?: "",
                    map["m2"] ?: "",
                    map["break"] ?: "0"
                )
            }
            CalculatorType.BODY_FAT -> {
                SmartCalculatorEngine.calculateBodyFat(
                    map["gender"] ?: "male",
                    map["age"] ?: "",
                    map["height"] ?: "",
                    map["weight"] ?: "",
                    map["waist"] ?: "",
                    map["neck"] ?: "",
                    map["hip"] ?: ""
                )
            }
        }

        _calculationOutput.value = output
    }

    fun triggerCalculateExplicit() {
        recalculate()
        if (_calculationOutput.value == null) {
            _errorMessage.value = "Please enter valid values for all required fields."
        } else {
            _errorMessage.value = null
        }
    }

    fun saveCurrentCalculation() {
        val output = _calculationOutput.value
        if (output == null) {
            viewModelScope.launch {
                _uiEvents.emit(CalculatorUiEvent.ShowToast("Please enter values to calculate first"))
            }
            return
        }

        viewModelScope.launch {
            repository.saveCalculation(
                type = _currentType.value.id,
                title = _currentType.value.title,
                inputsSummary = output.inputsSummary,
                resultSummary = output.resultSummary
            )
            _uiEvents.emit(CalculatorUiEvent.ShowToast("Calculation saved to history!"))
        }
    }

    fun copyCurrentResult() {
        val output = _calculationOutput.value ?: return
        val builder = StringBuilder()
        builder.append("=== ${output.title} ===\n")
        builder.append("Inputs: ${output.inputsSummary}\n")
        output.items.forEach { item ->
            builder.append("${item.label}: ${item.value}\n")
        }
        builder.append("Calculated via Smart Calculator App")

        viewModelScope.launch {
            _uiEvents.emit(CalculatorUiEvent.CopyToClipboard(builder.toString()))
            _uiEvents.emit(CalculatorUiEvent.ShowToast("Result copied to clipboard!"))
        }
    }

    fun shareCurrentResult() {
        val output = _calculationOutput.value ?: return
        val builder = StringBuilder()
        builder.append("📊 *${output.title}*\n\n")
        output.items.forEach { item ->
            builder.append("• *${item.label}*: ${item.value}\n")
        }
        builder.append("\n📌 _Calculated using Smart Calculator App_")

        viewModelScope.launch {
            _uiEvents.emit(CalculatorUiEvent.ShareResult(builder.toString()))
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistory(id)
            _uiEvents.emit(CalculatorUiEvent.ShowToast("History item deleted"))
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _uiEvents.emit(CalculatorUiEvent.ShowToast("All history cleared"))
        }
    }
}
