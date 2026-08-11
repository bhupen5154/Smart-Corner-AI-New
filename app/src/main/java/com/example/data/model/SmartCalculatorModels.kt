package com.example.data.model

import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow

enum class CalculatorType(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val badgeColorHex: Long,
    val iconType: String
) {
    PERCENTAGE(
        id = "percentage",
        title = "Percentage Calculator",
        subtitle = "Total marks & percentage",
        description = "Calculate percentage, grade, and pass/fail status easily.",
        badgeColorHex = 0xFF7C3AED, // Purple
        iconType = "percentage"
    ),
    DISCOUNT(
        id = "discount",
        title = "Discount Calculator",
        subtitle = "Get discount & final price",
        description = "Calculate discount amount, final price after savings.",
        badgeColorHex = 0xFFEC4899, // Pink/Red
        iconType = "discount"
    ),
    GST(
        id = "gst",
        title = "GST Calculator",
        subtitle = "Add / Remove GST amount",
        description = "Add or remove GST with quick 5%, 12%, 18%, 28% tax presets.",
        badgeColorHex = 0xFF10B981, // Green
        iconType = "gst"
    ),
    SIP(
        id = "sip",
        title = "SIP Calculator",
        subtitle = "Plan your SIP investments",
        description = "Calculate future wealth value and estimated returns on monthly SIP.",
        badgeColorHex = 0xFF3B82F6, // Blue
        iconType = "sip"
    ),
    LOAN_EMI(
        id = "loan_emi",
        title = "Loan EMI Calculator",
        subtitle = "Calculate your loan EMI",
        description = "Compute monthly EMI, total interest, and full repayment amount.",
        badgeColorHex = 0xFFF97316, // Orange
        iconType = "emi"
    ),
    SIMPLE_INTEREST(
        id = "simple_interest",
        title = "Simple Interest Calculator",
        subtitle = "Calculate simple interest easily",
        description = "Quickly find interest earned and total accumulated amount.",
        badgeColorHex = 0xFF14B8A6, // Teal
        iconType = "interest"
    ),
    FD(
        id = "fd",
        title = "FD Calculator",
        subtitle = "Fixed Deposit maturity amount",
        description = "Calculate Fixed Deposit maturity value and interest earnings.",
        badgeColorHex = 0xFF059669, // Green
        iconType = "fd"
    ),
    RD(
        id = "rd",
        title = "RD Calculator",
        subtitle = "Recurring Deposit maturity amount",
        description = "Determine total wealth generated through Recurring Deposits.",
        badgeColorHex = 0xFFE11D48, // Rose Pink
        iconType = "rd"
    ),
    AGE(
        id = "age",
        title = "Age Calculator",
        subtitle = "Calculate your age in years, months, days",
        description = "Exact age in years, months, days and next birthday countdown.",
        badgeColorHex = 0xFF8B5CF6, // Purple
        iconType = "age"
    ),
    PROFIT_LOSS(
        id = "profit_loss",
        title = "Profit & Loss Calculator",
        subtitle = "Calculate profit, loss & percentage",
        description = "Find margin, profit or loss amount and percentage.",
        badgeColorHex = 0xFFD97706, // Amber/Orange
        iconType = "profit_loss"
    ),
    FUEL_COST(
        id = "fuel_cost",
        title = "Fuel Cost Calculator",
        subtitle = "Calculate fuel cost for your trip",
        description = "Calculate fuel required in liters and total trip expense.",
        badgeColorHex = 0xFF2563EB, // Royal Blue
        iconType = "fuel"
    ),
    BMI(
        id = "bmi",
        title = "BMI Calculator",
        subtitle = "Check your body mass index",
        description = "Check your Body Mass Index score and health category.",
        badgeColorHex = 0xFF10B981, // Emerald Green
        iconType = "bmi"
    ),
    PROFIT_MARGIN(
        id = "profit_margin",
        title = "Profit Margin Calculator",
        subtitle = "Margin & markup percentage",
        description = "Calculate profit margin percentage, profit amount, and markup rate.",
        badgeColorHex = 0xFF059669, // Emerald
        iconType = "margin"
    ),
    ELECTRICITY_BILL(
        id = "electricity_bill",
        title = "Electricity Bill Calculator",
        subtitle = "Calculate energy bill amount",
        description = "Compute energy charges based on units consumed and unit tariff.",
        badgeColorHex = 0xFFEAB308, // Amber Yellow
        iconType = "electricity"
    ),
    GOLD_PRICE(
        id = "gold_price",
        title = "Gold Price Calculator",
        subtitle = "Gold value by weight & rate",
        description = "Calculate total gold cost based on grams and rate per gram.",
        badgeColorHex = 0xFFD97706, // Amber Gold
        iconType = "gold"
    ),
    UNIT_CONVERTER(
        id = "unit_converter",
        title = "Unit Converter",
        subtitle = "Length, Weight, Area & Volume",
        description = "Convert units instantly across Length, Weight, Area, and Volume.",
        badgeColorHex = 0xFF0284C7, // Sky Blue
        iconType = "converter"
    ),
    PPF(
        id = "ppf",
        title = "PPF Calculator",
        subtitle = "Public Provident Fund returns",
        description = "Calculate PPF maturity value, total investment, and interest earned.",
        badgeColorHex = 0xFF7C3AED, // Violet
        iconType = "ppf"
    ),
    CREDIT_CARD_EMI(
        id = "credit_card_emi",
        title = "Credit Card EMI Calculator",
        subtitle = "Calculate card purchase EMI",
        description = "Compute credit card EMI, total interest, and full repayment.",
        badgeColorHex = 0xFFDC2626, // Red
        iconType = "card_emi"
    ),
    PROPERTY_COST(
        id = "property_cost",
        title = "Property Cost Calculator",
        subtitle = "Stamp duty & registration",
        description = "Calculate stamp duty amount, registration fees, and total property cost.",
        badgeColorHex = 0xFF0D9488, // Teal
        iconType = "property"
    ),
    CONSTRUCTION_MATERIAL(
        id = "construction_material",
        title = "Construction Material Calculator",
        subtitle = "Bricks, cement & sand estimate",
        description = "Estimate bricks, cement bags, and sand required for wall construction.",
        badgeColorHex = 0xFFC2410C, // Burnt Orange
        iconType = "construction"
    ),
    SALARY(
        id = "salary",
        title = "Salary Calculator",
        subtitle = "Gross to Net in-hand salary",
        description = "Calculate PF deductions, total deductions, and net in-hand salary.",
        badgeColorHex = 0xFF16A34A, // Green
        iconType = "salary"
    ),
    HOME_LOAN_ELIGIBILITY(
        id = "home_loan_eligibility",
        title = "Home Loan Eligibility",
        subtitle = "Calculate loan eligibility",
        description = "Estimate eligible loan amount and maximum monthly EMI capacity.",
        badgeColorHex = 0xFF2563EB, // Royal Blue
        iconType = "home_eligibility"
    ),
    CAR_LOAN(
        id = "car_loan",
        title = "Car Loan Calculator",
        subtitle = "Vehicle loan EMI & total cost",
        description = "Compute monthly car loan EMI, down payment balance, and total interest.",
        badgeColorHex = 0xFFEA580C, // Burnt Orange
        iconType = "car_loan"
    ),
    CAGR(
        id = "cagr",
        title = "CAGR Calculator",
        subtitle = "Compound Annual Growth Rate",
        description = "Find annual return percentage and total investment growth rate.",
        badgeColorHex = 0xFF0D9488, // Teal
        iconType = "cagr"
    ),
    GOAL_SIP(
        id = "goal_sip",
        title = "Goal SIP Calculator",
        subtitle = "Monthly SIP needed for target",
        description = "Determine monthly SIP needed to reach your target future wealth goal.",
        badgeColorHex = 0xFF8B5CF6, // Purple
        iconType = "goal_sip"
    ),
    BREAK_EVEN(
        id = "break_even",
        title = "Break-Even Calculator",
        subtitle = "Units & revenue for breakeven",
        description = "Calculate break-even units, break-even revenue, and profit start point.",
        badgeColorHex = 0xFFD97706, // Amber
        iconType = "break_even"
    ),
    INDIA_TAX(
        id = "india_tax",
        title = "India Tax Calculator",
        subtitle = "Old vs New Regime comparison",
        description = "Estimate income tax for Old and New regimes with smart savings comparison.",
        badgeColorHex = 0xFFDC2626, // Red
        iconType = "india_tax"
    ),
    TIME(
        id = "time",
        title = "Time Calculator",
        subtitle = "Add duration & working hours",
        description = "Add time durations or compute exact net working hours and minutes.",
        badgeColorHex = 0xFF0284C7, // Sky Blue
        iconType = "time"
    ),
    BODY_FAT(
        id = "body_fat",
        title = "Body Fat Calculator",
        subtitle = "Body fat % & fitness category",
        description = "Estimate body fat percentage, health category, and body composition.",
        badgeColorHex = 0xFF059669, // Emerald
        iconType = "body_fat"
    );

    companion object {
        fun fromId(id: String): CalculatorType = entries.find { it.id == id } ?: PERCENTAGE
    }
}

data class CalculationResultItem(
    val label: String,
    val value: String,
    val highlight: Boolean = false,
    val badgeColor: Color? = null
)

object CurrencyUtils {
    fun formatRupee(amount: Double): String {
        return try {
            val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
            formatter.maximumFractionDigits = 2
            formatter.minimumFractionDigits = 0
            val formatted = formatter.format(amount)
            if (!formatted.contains("₹")) "₹$formatted" else formatted
        } catch (e: Exception) {
            String.format(Locale.US, "₹%.2f", amount)
        }
    }

    fun formatNumber(number: Double, decimals: Int = 2): String {
        return try {
            val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
            formatter.maximumFractionDigits = decimals
            formatter.minimumFractionDigits = 0
            formatter.format(number)
        } catch (e: Exception) {
            String.format(Locale.US, "%.${decimals}f", number)
        }
    }
}
