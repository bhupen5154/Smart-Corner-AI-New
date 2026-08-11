package com.example.data.model

import java.util.Calendar
import kotlin.math.pow

data class CalculationOutput(
    val title: String,
    val items: List<CalculationResultItem>,
    val inputsSummary: String,
    val resultSummary: String
)

object SmartCalculatorEngine {

    fun calculatePercentage(totalMarksStr: String, obtainedMarksStr: String): CalculationOutput? {
        val total = totalMarksStr.toDoubleOrNull() ?: return null
        val obtained = obtainedMarksStr.toDoubleOrNull() ?: return null
        if (total <= 0) return null

        val percentage = (obtained / total) * 100.0
        val isPass = percentage >= 33.0
        val grade = when {
            percentage >= 90.0 -> "A+ (Outstanding)"
            percentage >= 80.0 -> "A (Excellent)"
            percentage >= 70.0 -> "B (Very Good)"
            percentage >= 60.0 -> "C (Good)"
            percentage >= 33.0 -> "D (Pass)"
            else -> "F (Needs Improvement)"
        }

        val items = listOf(
            CalculationResultItem("Percentage", String.format("%.2f%%", percentage), highlight = true),
            CalculationResultItem("Grade", grade),
            CalculationResultItem(
                "Status",
                if (isPass) "PASS" else "FAIL",
                highlight = false,
                badgeColor = if (isPass) androidx.compose.ui.graphics.Color(0xFF10B981) else androidx.compose.ui.graphics.Color(0xFFEF4444)
            ),
            CalculationResultItem("Obtained / Total Marks", "${CurrencyUtils.formatNumber(obtained, 0)} / ${CurrencyUtils.formatNumber(total, 0)}")
        )

        val inputsSum = "Marks: ${CurrencyUtils.formatNumber(obtained, 0)} / ${CurrencyUtils.formatNumber(total, 0)}"
        val resultSum = "Percentage: ${String.format("%.2f%%", percentage)} ($grade)"

        return CalculationOutput("Percentage Calculation", items, inputsSum, resultSum)
    }

    fun calculateDiscount(originalPriceStr: String, discountPctStr: String): CalculationOutput? {
        val original = originalPriceStr.toDoubleOrNull() ?: return null
        val discount = discountPctStr.toDoubleOrNull() ?: return null
        if (original < 0 || discount < 0) return null

        val discountAmount = original * (discount / 100.0)
        val finalPrice = (original - discountAmount).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Final Price", CurrencyUtils.formatRupee(finalPrice), highlight = true),
            CalculationResultItem("Discount Amount", CurrencyUtils.formatRupee(discountAmount)),
            CalculationResultItem("Original Price", CurrencyUtils.formatRupee(original)),
            CalculationResultItem("Total Savings", CurrencyUtils.formatRupee(discountAmount))
        )

        val inputsSum = "Original: ${CurrencyUtils.formatRupee(original)}, Discount: ${CurrencyUtils.formatNumber(discount)}%"
        val resultSum = "Final Price: ${CurrencyUtils.formatRupee(finalPrice)} (Saved ${CurrencyUtils.formatRupee(discountAmount)})"

        return CalculationOutput("Discount Calculation", items, inputsSum, resultSum)
    }

    fun calculateGst(amountStr: String, gstPctStr: String, isAddGst: Boolean): CalculationOutput? {
        val amount = amountStr.toDoubleOrNull() ?: return null
        val gstPct = gstPctStr.toDoubleOrNull() ?: return null
        if (amount < 0 || gstPct < 0) return null

        val baseAmount: Double
        val gstAmount: Double
        val finalAmount: Double

        if (isAddGst) {
            baseAmount = amount
            gstAmount = amount * (gstPct / 100.0)
            finalAmount = amount + gstAmount
        } else {
            finalAmount = amount
            baseAmount = amount / (1.0 + (gstPct / 100.0))
            gstAmount = amount - baseAmount
        }

        val modeText = if (isAddGst) "Add GST" else "Remove GST"

        val items = listOf(
            CalculationResultItem("Final Amount", CurrencyUtils.formatRupee(finalAmount), highlight = true),
            CalculationResultItem("GST Amount (${CurrencyUtils.formatNumber(gstPct)}%)", CurrencyUtils.formatRupee(gstAmount)),
            CalculationResultItem("Net / Base Amount", CurrencyUtils.formatRupee(baseAmount)),
            CalculationResultItem("Calculation Mode", modeText)
        )

        val inputsSum = "Amount: ${CurrencyUtils.formatRupee(amount)}, GST: ${CurrencyUtils.formatNumber(gstPct)}% ($modeText)"
        val resultSum = "Final: ${CurrencyUtils.formatRupee(finalAmount)}, GST: ${CurrencyUtils.formatRupee(gstAmount)}"

        return CalculationOutput("GST Calculation", items, inputsSum, resultSum)
    }

    fun calculateSip(monthlyInvestStr: String, returnRateStr: String, yearsStr: String): CalculationOutput? {
        val p = monthlyInvestStr.toDoubleOrNull() ?: return null
        val rate = returnRateStr.toDoubleOrNull() ?: return null
        val years = yearsStr.toDoubleOrNull() ?: return null
        if (p <= 0 || rate < 0 || years <= 0) return null

        val totalMonths = (years * 12).toInt()
        val i = (rate / 12.0) / 100.0
        val totalInvested = p * totalMonths

        val totalValue = if (i > 0) {
            p * (((1 + i).pow(totalMonths.toDouble()) - 1) / i) * (1 + i)
        } else {
            totalInvested
        }
        val estimatedReturns = (totalValue - totalInvested).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Expected Total Value", CurrencyUtils.formatRupee(totalValue), highlight = true),
            CalculationResultItem("Total Invested Amount", CurrencyUtils.formatRupee(totalInvested)),
            CalculationResultItem("Estimated Returns", CurrencyUtils.formatRupee(estimatedReturns)),
            CalculationResultItem("Investment Duration", "$years Years (${totalMonths} Months)")
        )

        val inputsSum = "SIP: ${CurrencyUtils.formatRupee(p)}/mo @ ${CurrencyUtils.formatNumber(rate)}% for ${CurrencyUtils.formatNumber(years)} yrs"
        val resultSum = "Total Value: ${CurrencyUtils.formatRupee(totalValue)} (Returns: ${CurrencyUtils.formatRupee(estimatedReturns)})"

        return CalculationOutput("SIP Calculation", items, inputsSum, resultSum)
    }

    fun calculateLoanEmi(amountStr: String, rateStr: String, tenureStr: String, isTenureInYears: Boolean): CalculationOutput? {
        val loanAmount = amountStr.toDoubleOrNull() ?: return null
        val annualRate = rateStr.toDoubleOrNull() ?: return null
        val tenureInput = tenureStr.toDoubleOrNull() ?: return null
        if (loanAmount <= 0 || annualRate < 0 || tenureInput <= 0) return null

        val totalMonths = if (isTenureInYears) (tenureInput * 12).toInt() else tenureInput.toInt()
        if (totalMonths <= 0) return null

        val monthlyRate = (annualRate / 12.0) / 100.0

        val emi = if (monthlyRate > 0) {
            val factor = (1 + monthlyRate).pow(totalMonths.toDouble())
            loanAmount * monthlyRate * factor / (factor - 1)
        } else {
            loanAmount / totalMonths
        }

        val totalRepayment = emi * totalMonths
        val totalInterest = (totalRepayment - loanAmount).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Monthly EMI", CurrencyUtils.formatRupee(emi), highlight = true),
            CalculationResultItem("Total Interest Payable", CurrencyUtils.formatRupee(totalInterest)),
            CalculationResultItem("Total Principal Amount", CurrencyUtils.formatRupee(loanAmount)),
            CalculationResultItem("Total Repayment Amount", CurrencyUtils.formatRupee(totalRepayment))
        )

        val tenureText = if (isTenureInYears) "${CurrencyUtils.formatNumber(tenureInput)} Years" else "$totalMonths Months"
        val inputsSum = "Loan: ${CurrencyUtils.formatRupee(loanAmount)} @ ${CurrencyUtils.formatNumber(annualRate)}% for $tenureText"
        val resultSum = "EMI: ${CurrencyUtils.formatRupee(emi)}/mo (Interest: ${CurrencyUtils.formatRupee(totalInterest)})"

        return CalculationOutput("Loan EMI Calculation", items, inputsSum, resultSum)
    }

    fun calculateSimpleInterest(principalStr: String, rateStr: String, timeStr: String): CalculationOutput? {
        val p = principalStr.toDoubleOrNull() ?: return null
        val r = rateStr.toDoubleOrNull() ?: return null
        val t = timeStr.toDoubleOrNull() ?: return null
        if (p <= 0 || r < 0 || t <= 0) return null

        val interestEarned = (p * r * t) / 100.0
        val totalAmount = p + interestEarned

        val items = listOf(
            CalculationResultItem("Total Amount", CurrencyUtils.formatRupee(totalAmount), highlight = true),
            CalculationResultItem("Interest Earned", CurrencyUtils.formatRupee(interestEarned)),
            CalculationResultItem("Principal Amount", CurrencyUtils.formatRupee(p)),
            CalculationResultItem("Time Period", "${CurrencyUtils.formatNumber(t)} Years")
        )

        val inputsSum = "Principal: ${CurrencyUtils.formatRupee(p)} @ ${CurrencyUtils.formatNumber(r)}% for ${CurrencyUtils.formatNumber(t)} yrs"
        val resultSum = "Total: ${CurrencyUtils.formatRupee(totalAmount)} (Interest: ${CurrencyUtils.formatRupee(interestEarned)})"

        return CalculationOutput("Simple Interest Calculation", items, inputsSum, resultSum)
    }

    fun calculateFd(depositStr: String, rateStr: String, durationStr: String): CalculationOutput? {
        val p = depositStr.toDoubleOrNull() ?: return null
        val r = rateStr.toDoubleOrNull() ?: return null
        val t = durationStr.toDoubleOrNull() ?: return null
        if (p <= 0 || r < 0 || t <= 0) return null

        // FD quarterly compounding in Indian banks: A = P * (1 + r/400)^(4*t)
        val maturityAmount = p * (1.0 + (r / 400.0)).pow(4.0 * t)
        val totalInterest = (maturityAmount - p).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Maturity Amount", CurrencyUtils.formatRupee(maturityAmount), highlight = true),
            CalculationResultItem("Total Interest Earned", CurrencyUtils.formatRupee(totalInterest)),
            CalculationResultItem("Deposit Amount", CurrencyUtils.formatRupee(p)),
            CalculationResultItem("Interest Rate", "${CurrencyUtils.formatNumber(r)}% p.a. (Compounded Quarterly)")
        )

        val inputsSum = "FD Deposit: ${CurrencyUtils.formatRupee(p)} @ ${CurrencyUtils.formatNumber(r)}% for ${CurrencyUtils.formatNumber(t)} yrs"
        val resultSum = "Maturity: ${CurrencyUtils.formatRupee(maturityAmount)} (Interest: ${CurrencyUtils.formatRupee(totalInterest)})"

        return CalculationOutput("FD Calculation", items, inputsSum, resultSum)
    }

    fun calculateRd(monthlyDepositStr: String, rateStr: String, durationMonthsStr: String): CalculationOutput? {
        val rDeposit = monthlyDepositStr.toDoubleOrNull() ?: return null
        val rate = rateStr.toDoubleOrNull() ?: return null
        val nMonths = durationMonthsStr.toIntOrNull() ?: return null
        if (rDeposit <= 0 || rate < 0 || nMonths <= 0) return null

        val totalDeposit = rDeposit * nMonths
        // Standard RD compounding quarterly formula:
        // A = R * sum_{k=1..N} (1 + i/400)^(4k/12)
        var maturityAmount = 0.0
        val iQuarterly = rate / 400.0
        for (k in 1..nMonths) {
            val monthsRemaining = nMonths - k + 1
            maturityAmount += rDeposit * (1.0 + iQuarterly).pow((monthsRemaining / 3.0))
        }
        val interestEarned = (maturityAmount - totalDeposit).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Maturity Value", CurrencyUtils.formatRupee(maturityAmount), highlight = true),
            CalculationResultItem("Total Deposit Amount", CurrencyUtils.formatRupee(totalDeposit)),
            CalculationResultItem("Interest Earned", CurrencyUtils.formatRupee(interestEarned)),
            CalculationResultItem("Deposit Duration", "$nMonths Months")
        )

        val inputsSum = "RD Deposit: ${CurrencyUtils.formatRupee(rDeposit)}/mo @ ${CurrencyUtils.formatNumber(rate)}% for $nMonths months"
        val resultSum = "Maturity: ${CurrencyUtils.formatRupee(maturityAmount)} (Interest: ${CurrencyUtils.formatRupee(interestEarned)})"

        return CalculationOutput("RD Calculation", items, inputsSum, resultSum)
    }

    fun calculateAge(dobYear: Int, dobMonth: Int, dobDay: Int): CalculationOutput? {
        val today = Calendar.getInstance()
        val dob = Calendar.getInstance().apply {
            set(Calendar.YEAR, dobYear)
            set(Calendar.MONTH, dobMonth - 1)
            set(Calendar.DAY_OF_MONTH, dobDay)
        }

        if (dob.after(today)) return null

        var years = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        var months = today.get(Calendar.MONTH) - dob.get(Calendar.MONTH)
        var days = today.get(Calendar.DAY_OF_MONTH) - dob.get(Calendar.DAY_OF_MONTH)

        if (days < 0) {
            months--
            val prevMonth = (today.get(Calendar.MONTH) - 1 + 12) % 12
            val tempCal = Calendar.getInstance().apply { set(Calendar.MONTH, prevMonth) }
            days += tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) {
            years--
            months += 12
        }

        // Next birthday calculation
        val nextBday = Calendar.getInstance().apply {
            set(Calendar.YEAR, today.get(Calendar.YEAR))
            set(Calendar.MONTH, dobMonth - 1)
            set(Calendar.DAY_OF_MONTH, dobDay)
        }
        if (nextBday.before(today) || nextBday == today) {
            nextBday.add(Calendar.YEAR, 1)
        }
        val diffMillis = nextBday.timeInMillis - today.timeInMillis
        val daysToNextBday = (diffMillis / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)

        val items = listOf(
            CalculationResultItem("Exact Age", "$years Years, $months Months, $days Days", highlight = true),
            CalculationResultItem("Total Years", "$years Years"),
            CalculationResultItem("Next Birthday In", "$daysToNextBday Days"),
            CalculationResultItem("Date of Birth", String.format("%02d/%02d/%04d", dobDay, dobMonth, dobYear))
        )

        val inputsSum = "DOB: $dobDay/$dobMonth/$dobYear"
        val resultSum = "Age: $years Y $months M $days D (Next B'day in $daysToNextBday days)"

        return CalculationOutput("Age Calculation", items, inputsSum, resultSum)
    }

    fun calculateProfitLoss(costPriceStr: String, sellingPriceStr: String): CalculationOutput? {
        val cp = costPriceStr.toDoubleOrNull() ?: return null
        val sp = sellingPriceStr.toDoubleOrNull() ?: return null
        if (cp <= 0 || sp < 0) return null

        val diff = sp - cp
        val isProfit = diff >= 0
        val amount = kotlin.math.abs(diff)
        val percentage = (amount / cp) * 100.0

        val statusText = when {
            diff > 0 -> "PROFIT"
            diff < 0 -> "LOSS"
            else -> "NO PROFIT NO LOSS"
        }

        val items = listOf(
            CalculationResultItem(
                label = if (isProfit) "Profit Amount" else "Loss Amount",
                value = CurrencyUtils.formatRupee(amount),
                highlight = true
            ),
            CalculationResultItem(
                label = if (isProfit) "Profit Percentage" else "Loss Percentage",
                value = String.format("%.2f%%", percentage)
            ),
            CalculationResultItem(
                label = "Status",
                value = statusText,
                badgeColor = if (diff > 0) androidx.compose.ui.graphics.Color(0xFF10B981)
                else if (diff < 0) androidx.compose.ui.graphics.Color(0xFFEF4444)
                else androidx.compose.ui.graphics.Color(0xFF6B7280)
            ),
            CalculationResultItem("Cost Price / Selling Price", "${CurrencyUtils.formatRupee(cp)} / ${CurrencyUtils.formatRupee(sp)}")
        )

        val inputsSum = "CP: ${CurrencyUtils.formatRupee(cp)}, SP: ${CurrencyUtils.formatRupee(sp)}"
        val resultSum = "$statusText: ${CurrencyUtils.formatRupee(amount)} (${String.format("%.2f%%", percentage)})"

        return CalculationOutput("Profit & Loss Calculation", items, inputsSum, resultSum)
    }

    fun calculateFuelCost(distanceStr: String, mileageStr: String, priceStr: String): CalculationOutput? {
        val distance = distanceStr.toDoubleOrNull() ?: return null
        val mileage = mileageStr.toDoubleOrNull() ?: return null
        val price = priceStr.toDoubleOrNull() ?: return null
        if (distance <= 0 || mileage <= 0 || price <= 0) return null

        val fuelRequired = distance / mileage
        val totalCost = fuelRequired * price

        val items = listOf(
            CalculationResultItem("Total Fuel Cost", CurrencyUtils.formatRupee(totalCost), highlight = true),
            CalculationResultItem("Fuel Required", String.format("%.2f Liters", fuelRequired)),
            CalculationResultItem("Trip Distance", "${CurrencyUtils.formatNumber(distance)} km"),
            CalculationResultItem("Vehicle Mileage", "${CurrencyUtils.formatNumber(mileage)} km/l")
        )

        val inputsSum = "Dist: ${CurrencyUtils.formatNumber(distance)}km, Mileage: ${CurrencyUtils.formatNumber(mileage)}km/l, Fuel: ${CurrencyUtils.formatRupee(price)}/L"
        val resultSum = "Cost: ${CurrencyUtils.formatRupee(totalCost)} (${String.format("%.2f L", fuelRequired)} fuel)"

        return CalculationOutput("Fuel Cost Calculation", items, inputsSum, resultSum)
    }

    fun calculateBmi(heightCmStr: String, weightKgStr: String): CalculationOutput? {
        val heightCm = heightCmStr.toDoubleOrNull() ?: return null
        val weightKg = weightKgStr.toDoubleOrNull() ?: return null
        if (heightCm <= 0 || weightKg <= 0) return null

        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)

        val category = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal Weight"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }

        val badgeColor = when {
            bmi < 18.5 -> androidx.compose.ui.graphics.Color(0xFF3B82F6) // Blue
            bmi < 25.0 -> androidx.compose.ui.graphics.Color(0xFF10B981) // Green
            bmi < 30.0 -> androidx.compose.ui.graphics.Color(0xFFF59E0B) // Amber
            else -> androidx.compose.ui.graphics.Color(0xFFEF4444) // Red
        }

        val items = listOf(
            CalculationResultItem("BMI Score", String.format("%.1f", bmi), highlight = true),
            CalculationResultItem("BMI Category", category, badgeColor = badgeColor),
            CalculationResultItem("Height / Weight", "${CurrencyUtils.formatNumber(heightCm)} cm / ${CurrencyUtils.formatNumber(weightKg)} kg"),
            CalculationResultItem("Healthy Range", "18.5 - 24.9 BMI")
        )

        val inputsSum = "Height: ${CurrencyUtils.formatNumber(heightCm)} cm, Weight: ${CurrencyUtils.formatNumber(weightKg)} kg"
        val resultSum = "BMI: ${String.format("%.1f", bmi)} ($category)"

        return CalculationOutput("BMI Calculation", items, inputsSum, resultSum)
    }

    fun calculateProfitMargin(costPriceStr: String, sellingPriceStr: String): CalculationOutput? {
        val cp = costPriceStr.toDoubleOrNull() ?: return null
        val sp = sellingPriceStr.toDoubleOrNull() ?: return null
        if (cp <= 0 || sp <= 0) return null

        val profitAmount = sp - cp
        val marginPct = (profitAmount / sp) * 100.0
        val markupPct = (profitAmount / cp) * 100.0

        val items = listOf(
            CalculationResultItem("Profit Amount", CurrencyUtils.formatRupee(profitAmount), highlight = true),
            CalculationResultItem("Profit Margin", String.format("%.2f%%", marginPct)),
            CalculationResultItem("Markup Percentage", String.format("%.2f%%", markupPct)),
            CalculationResultItem("Cost / Selling Price", "${CurrencyUtils.formatRupee(cp)} / ${CurrencyUtils.formatRupee(sp)}")
        )

        val inputsSum = "CP: ${CurrencyUtils.formatRupee(cp)}, SP: ${CurrencyUtils.formatRupee(sp)}"
        val resultSum = "Profit: ${CurrencyUtils.formatRupee(profitAmount)} (Margin: ${String.format("%.2f%%", marginPct)})"

        return CalculationOutput("Profit Margin Calculation", items, inputsSum, resultSum)
    }

    fun calculateElectricityBill(unitsStr: String, costPerUnitStr: String, fixedChargesStr: String): CalculationOutput? {
        val units = unitsStr.toDoubleOrNull() ?: return null
        val rate = costPerUnitStr.toDoubleOrNull() ?: return null
        val fixed = fixedChargesStr.toDoubleOrNull() ?: 0.0
        if (units < 0 || rate < 0 || fixed < 0) return null

        val energyCharges = units * rate
        val totalBill = energyCharges + fixed

        val items = listOf(
            CalculationResultItem("Total Bill Amount", CurrencyUtils.formatRupee(totalBill), highlight = true),
            CalculationResultItem("Energy Charges", CurrencyUtils.formatRupee(energyCharges)),
            CalculationResultItem("Fixed Charges", CurrencyUtils.formatRupee(fixed)),
            CalculationResultItem("Units Consumed", "${CurrencyUtils.formatNumber(units)} Units @ ${CurrencyUtils.formatRupee(rate)}/unit")
        )

        val inputsSum = "Units: ${CurrencyUtils.formatNumber(units)}, Rate: ${CurrencyUtils.formatRupee(rate)}, Fixed: ${CurrencyUtils.formatRupee(fixed)}"
        val resultSum = "Total Bill: ${CurrencyUtils.formatRupee(totalBill)}"

        return CalculationOutput("Electricity Bill Calculation", items, inputsSum, resultSum)
    }

    fun calculateGoldPrice(weightStr: String, rateStr: String): CalculationOutput? {
        val weightGrams = weightStr.toDoubleOrNull() ?: return null
        val ratePerGram = rateStr.toDoubleOrNull() ?: return null
        if (weightGrams <= 0 || ratePerGram <= 0) return null

        val goldValue = weightGrams * ratePerGram
        val totalPrice = goldValue

        val items = listOf(
            CalculationResultItem("Total Gold Price", CurrencyUtils.formatRupee(totalPrice), highlight = true),
            CalculationResultItem("Gold Value", CurrencyUtils.formatRupee(goldValue)),
            CalculationResultItem("Gold Weight", "${CurrencyUtils.formatNumber(weightGrams, 2)} Grams"),
            CalculationResultItem("Rate Per Gram", "${CurrencyUtils.formatRupee(ratePerGram)} / gram")
        )

        val inputsSum = "Weight: ${CurrencyUtils.formatNumber(weightGrams, 2)}g @ ${CurrencyUtils.formatRupee(ratePerGram)}/g"
        val resultSum = "Total Price: ${CurrencyUtils.formatRupee(totalPrice)}"

        return CalculationOutput("Gold Price Calculation", items, inputsSum, resultSum)
    }

    fun calculateUnitConverter(valueStr: String, category: String, fromUnit: String, toUnit: String): CalculationOutput? {
        val valIn = valueStr.toDoubleOrNull() ?: return null

        val (convertedVal, fromLabel, toLabel) = convertUnits(valIn, category, fromUnit, toUnit) ?: return null

        val items = listOf(
            CalculationResultItem("Converted Result", "${CurrencyUtils.formatNumber(convertedVal, 4)} $toLabel", highlight = true),
            CalculationResultItem("Original Value", "${CurrencyUtils.formatNumber(valIn, 4)} $fromLabel"),
            CalculationResultItem("Category", category),
            CalculationResultItem("Conversion Factor", "1 $fromLabel = ${CurrencyUtils.formatNumber(getConversionFactor(category, fromUnit, toUnit), 4)} $toLabel")
        )

        val inputsSum = "${CurrencyUtils.formatNumber(valIn)} $fromLabel to $toLabel"
        val resultSum = "${CurrencyUtils.formatNumber(convertedVal, 4)} $toLabel"

        return CalculationOutput("Unit Conversion ($category)", items, inputsSum, resultSum)
    }

    private fun convertUnits(valIn: Double, category: String, fromUnit: String, toUnit: String): Triple<Double, String, String>? {
        return when (category) {
            "Length" -> {
                val fromFactor = getLengthFactor(fromUnit)
                val toFactor = getLengthFactor(toUnit)
                val meters = valIn * fromFactor
                val result = meters / toFactor
                Triple(result, fromUnit, toUnit)
            }
            "Weight" -> {
                val fromFactor = getWeightFactor(fromUnit)
                val toFactor = getWeightFactor(toUnit)
                val grams = valIn * fromFactor
                val result = grams / toFactor
                Triple(result, fromUnit, toUnit)
            }
            "Area" -> {
                val fromFactor = getAreaFactor(fromUnit)
                val toFactor = getAreaFactor(toUnit)
                val sqMeters = valIn * fromFactor
                val result = sqMeters / toFactor
                Triple(result, fromUnit, toUnit)
            }
            "Volume" -> {
                val fromFactor = getVolumeFactor(fromUnit)
                val toFactor = getVolumeFactor(toUnit)
                val mL = valIn * fromFactor
                val result = mL / toFactor
                Triple(result, fromUnit, toUnit)
            }
            else -> null
        }
    }

    private fun getLengthFactor(unit: String): Double = when (unit) {
        "Meter" -> 1.0
        "Kilometer" -> 1000.0
        "Feet" -> 0.3048
        "Inch" -> 0.0254
        "Mile" -> 1609.344
        else -> 1.0
    }

    private fun getWeightFactor(unit: String): Double = when (unit) {
        "Gram" -> 1.0
        "Kilogram" -> 1000.0
        "Pound" -> 453.59237
        else -> 1.0
    }

    private fun getAreaFactor(unit: String): Double = when (unit) {
        "Square Feet" -> 0.09290304
        "Square Meter" -> 1.0
        "Acre" -> 4046.8564224
        "Hectare" -> 10000.0
        else -> 1.0
    }

    private fun getVolumeFactor(unit: String): Double = when (unit) {
        "Liter" -> 1000.0
        "Milliliter" -> 1.0
        else -> 1.0
    }

    private fun getConversionFactor(category: String, fromUnit: String, toUnit: String): Double {
        val (factor, _, _) = convertUnits(1.0, category, fromUnit, toUnit) ?: return 1.0
        return factor
    }

    fun calculatePpf(annualInvestStr: String, rateStr: String, yearsStr: String): CalculationOutput? {
        val annualP = annualInvestStr.toDoubleOrNull() ?: return null
        val r = rateStr.toDoubleOrNull() ?: 7.1
        val n = yearsStr.toIntOrNull() ?: return null
        if (annualP <= 0 || r < 0 || n <= 0) return null

        val totalInvested = annualP * n
        val i = r / 100.0
        // PPF formula compounded annually (deposit at start of year): F = P * (((1+i)^n - 1) / i) * (1+i)
        val maturityValue = annualP * (((1.0 + i).pow(n.toDouble()) - 1.0) / i) * (1.0 + i)
        val interestEarned = (maturityValue - totalInvested).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Maturity Value", CurrencyUtils.formatRupee(maturityValue), highlight = true),
            CalculationResultItem("Total Invested Amount", CurrencyUtils.formatRupee(totalInvested)),
            CalculationResultItem("Total Interest Earned", CurrencyUtils.formatRupee(interestEarned)),
            CalculationResultItem("Investment Period", "$n Years @ ${CurrencyUtils.formatNumber(r)}% p.a.")
        )

        val inputsSum = "PPF: ${CurrencyUtils.formatRupee(annualP)}/yr @ ${CurrencyUtils.formatNumber(r)}% for $n yrs"
        val resultSum = "Maturity: ${CurrencyUtils.formatRupee(maturityValue)} (Interest: ${CurrencyUtils.formatRupee(interestEarned)})"

        return CalculationOutput("PPF Calculation", items, inputsSum, resultSum)
    }

    fun calculateCreditCardEmi(amountStr: String, rateStr: String, monthsStr: String): CalculationOutput? {
        val p = amountStr.toDoubleOrNull() ?: return null
        val rate = rateStr.toDoubleOrNull() ?: return null
        val months = monthsStr.toIntOrNull() ?: return null
        if (p <= 0 || rate < 0 || months <= 0) return null

        val monthlyRate = (rate / 12.0) / 100.0
        val emi = if (monthlyRate > 0) {
            val factor = (1 + monthlyRate).pow(months.toDouble())
            p * monthlyRate * factor / (factor - 1)
        } else {
            p / months
        }

        val totalRepayment = emi * months
        val totalInterest = (totalRepayment - p).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Monthly EMI", CurrencyUtils.formatRupee(emi), highlight = true),
            CalculationResultItem("Total Interest Payable", CurrencyUtils.formatRupee(totalInterest)),
            CalculationResultItem("Purchase Amount", CurrencyUtils.formatRupee(p)),
            CalculationResultItem("Total Repayment Amount", CurrencyUtils.formatRupee(totalRepayment))
        )

        val inputsSum = "Card Purchase: ${CurrencyUtils.formatRupee(p)} @ ${CurrencyUtils.formatNumber(rate)}% for $months mos"
        val resultSum = "EMI: ${CurrencyUtils.formatRupee(emi)}/mo (Interest: ${CurrencyUtils.formatRupee(totalInterest)})"

        return CalculationOutput("Credit Card EMI Calculation", items, inputsSum, resultSum)
    }

    fun calculatePropertyCost(valueStr: String, stampPctStr: String, regPctStr: String): CalculationOutput? {
        val propVal = valueStr.toDoubleOrNull() ?: return null
        val stampPct = stampPctStr.toDoubleOrNull() ?: return null
        val regPct = regPctStr.toDoubleOrNull() ?: return null
        if (propVal <= 0 || stampPct < 0 || regPct < 0) return null

        val stampAmount = propVal * (stampPct / 100.0)
        val regAmount = propVal * (regPct / 100.0)
        val totalCost = propVal + stampAmount + regAmount

        val items = listOf(
            CalculationResultItem("Total Property Cost", CurrencyUtils.formatRupee(totalCost), highlight = true),
            CalculationResultItem("Property Base Value", CurrencyUtils.formatRupee(propVal)),
            CalculationResultItem("Stamp Duty (${CurrencyUtils.formatNumber(stampPct)}%)", CurrencyUtils.formatRupee(stampAmount)),
            CalculationResultItem("Registration Charges (${CurrencyUtils.formatNumber(regPct)}%)", CurrencyUtils.formatRupee(regAmount))
        )

        val inputsSum = "Property: ${CurrencyUtils.formatRupee(propVal)}, Stamp: ${CurrencyUtils.formatNumber(stampPct)}%, Reg: ${CurrencyUtils.formatNumber(regPct)}%"
        val resultSum = "Total Cost: ${CurrencyUtils.formatRupee(totalCost)}"

        return CalculationOutput("Property Cost Calculation", items, inputsSum, resultSum)
    }

    fun calculateConstructionMaterial(lengthStr: String, widthStr: String, heightStr: String): CalculationOutput? {
        val length = lengthStr.toDoubleOrNull() ?: return null
        val width = widthStr.toDoubleOrNull() ?: return null
        val height = heightStr.toDoubleOrNull() ?: return null
        if (length <= 0 || width <= 0 || height <= 0) return null

        val perimeter = 2.0 * (length + width)
        val wallAreaSqFt = perimeter * height

        val bricksEst = (wallAreaSqFt * 12.5).toInt()
        val cementBagsEst = wallAreaSqFt * 0.04
        val sandCuFtEst = wallAreaSqFt * 0.12

        val items = listOf(
            CalculationResultItem("Estimated Bricks Required", "${CurrencyUtils.formatNumber(bricksEst.toDouble(), 0)} Bricks", highlight = true),
            CalculationResultItem("Estimated Cement Quantity", "${CurrencyUtils.formatNumber(cementBagsEst, 1)} Bags"),
            CalculationResultItem("Estimated Sand Quantity", "${CurrencyUtils.formatNumber(sandCuFtEst, 1)} Cu. Ft."),
            CalculationResultItem("Total Wall Area", "${CurrencyUtils.formatNumber(wallAreaSqFt, 1)} Sq. Ft. (Perimeter: ${CurrencyUtils.formatNumber(perimeter)} ft)")
        )

        val inputsSum = "Room: ${CurrencyUtils.formatNumber(length)}ft x ${CurrencyUtils.formatNumber(width)}ft x ${CurrencyUtils.formatNumber(height)}ft height"
        val resultSum = "Bricks: ${CurrencyUtils.formatNumber(bricksEst.toDouble(), 0)}, Cement: ${CurrencyUtils.formatNumber(cementBagsEst, 1)} bags, Sand: ${CurrencyUtils.formatNumber(sandCuFtEst, 1)} cu.ft."

        return CalculationOutput("Construction Material Calculation", items, inputsSum, resultSum)
    }

    fun calculateSalary(grossStr: String, pfPctStr: String, otherDeductionsStr: String, isAnnual: Boolean): CalculationOutput? {
        val gross = grossStr.toDoubleOrNull() ?: return null
        val pfPct = pfPctStr.toDoubleOrNull() ?: 12.0
        val otherDeductions = otherDeductionsStr.toDoubleOrNull() ?: 0.0
        if (gross <= 0 || pfPct < 0 || otherDeductions < 0) return null

        val grossMonthly = if (isAnnual) gross / 12.0 else gross
        val grossAnnual = if (isAnnual) gross else gross * 12.0

        val pfMonthly = grossMonthly * (pfPct / 100.0)
        val otherDeductionsMonthly = if (isAnnual) otherDeductions / 12.0 else otherDeductions
        val totalDeductionsMonthly = pfMonthly + otherDeductionsMonthly
        val netMonthly = grossMonthly - totalDeductionsMonthly
        val netAnnual = netMonthly * 12.0

        val items = listOf(
            CalculationResultItem("Net In-Hand Salary (Monthly)", CurrencyUtils.formatRupee(netMonthly), highlight = true),
            CalculationResultItem("Net In-Hand Salary (Annual)", CurrencyUtils.formatRupee(netAnnual)),
            CalculationResultItem("Monthly PF Deduction (${CurrencyUtils.formatNumber(pfPct)}%)", CurrencyUtils.formatRupee(pfMonthly)),
            CalculationResultItem("Other Monthly Deductions", CurrencyUtils.formatRupee(otherDeductionsMonthly)),
            CalculationResultItem("Total Monthly Deductions", CurrencyUtils.formatRupee(totalDeductionsMonthly)),
            CalculationResultItem("Gross Monthly Salary", CurrencyUtils.formatRupee(grossMonthly))
        )

        val inputsSum = "Gross: ${CurrencyUtils.formatRupee(gross)} (${if (isAnnual) "Annual" else "Monthly"}), PF: ${CurrencyUtils.formatNumber(pfPct)}%"
        val resultSum = "In-Hand: ${CurrencyUtils.formatRupee(netMonthly)}/mo (${CurrencyUtils.formatRupee(netAnnual)}/yr)"

        return CalculationOutput("Salary Calculation", items, inputsSum, resultSum)
    }

    fun calculateHomeLoanEligibility(incomeStr: String, existingEmiStr: String, rateStr: String, yearsStr: String): CalculationOutput? {
        val income = incomeStr.toDoubleOrNull() ?: return null
        val existingEmi = existingEmiStr.toDoubleOrNull() ?: 0.0
        val rate = rateStr.toDoubleOrNull() ?: return null
        val years = yearsStr.toIntOrNull() ?: return null
        if (income <= 0 || existingEmi < 0 || rate <= 0 || years <= 0) return null

        val netAvailableIncome = (income - existingEmi).coerceAtLeast(0.0)
        val maxEmiCapacity = netAvailableIncome * 0.50 // 50% FOIR
        val months = years * 12
        val r = (rate / 12.0) / 100.0

        val eligibleLoan = if (r > 0) {
            val factor = (1 + r).pow(months.toDouble())
            maxEmiCapacity * (factor - 1) / (r * factor)
        } else {
            maxEmiCapacity * months
        }

        val totalRepayment = maxEmiCapacity * months

        val items = listOf(
            CalculationResultItem("Estimated Eligible Loan Amount", CurrencyUtils.formatRupee(eligibleLoan), highlight = true),
            CalculationResultItem("Max Monthly EMI Capacity", CurrencyUtils.formatRupee(maxEmiCapacity)),
            CalculationResultItem("Estimated Total Repayment", CurrencyUtils.formatRupee(totalRepayment)),
            CalculationResultItem("Net Monthly Available Income", CurrencyUtils.formatRupee(netAvailableIncome)),
            CalculationResultItem("Tenure & Rate", "$years Years @ ${CurrencyUtils.formatNumber(rate)}% p.a.")
        )

        val inputsSum = "Income: ${CurrencyUtils.formatRupee(income)}/mo, Existing EMI: ${CurrencyUtils.formatRupee(existingEmi)}"
        val resultSum = "Eligible Loan: ${CurrencyUtils.formatRupee(eligibleLoan)} (Max EMI: ${CurrencyUtils.formatRupee(maxEmiCapacity)})"

        return CalculationOutput("Home Loan Eligibility", items, inputsSum, resultSum)
    }

    fun calculateCarLoan(priceStr: String, downPaymentStr: String, rateStr: String, yearsStr: String): CalculationOutput? {
        val price = priceStr.toDoubleOrNull() ?: return null
        val downPayment = downPaymentStr.toDoubleOrNull() ?: 0.0
        val rate = rateStr.toDoubleOrNull() ?: return null
        val years = yearsStr.toDoubleOrNull() ?: return null
        if (price <= 0 || downPayment < 0 || rate < 0 || years <= 0) return null

        val loanAmount = (price - downPayment).coerceAtLeast(0.0)
        val months = (years * 12).toInt()
        val r = (rate / 12.0) / 100.0

        val emi = if (r > 0 && months > 0) {
            val factor = (1 + r).pow(months.toDouble())
            loanAmount * r * factor / (factor - 1)
        } else if (months > 0) {
            loanAmount / months
        } else 0.0

        val totalRepayment = emi * months
        val totalInterest = (totalRepayment - loanAmount).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Monthly Car EMI", CurrencyUtils.formatRupee(emi), highlight = true),
            CalculationResultItem("Loan Amount Required", CurrencyUtils.formatRupee(loanAmount)),
            CalculationResultItem("Total Interest Payable", CurrencyUtils.formatRupee(totalInterest)),
            CalculationResultItem("Total Repayment Amount", CurrencyUtils.formatRupee(totalRepayment)),
            CalculationResultItem("Vehicle Price / Down Payment", "${CurrencyUtils.formatRupee(price)} / ${CurrencyUtils.formatRupee(downPayment)}")
        )

        val inputsSum = "Car Price: ${CurrencyUtils.formatRupee(price)}, Down Payment: ${CurrencyUtils.formatRupee(downPayment)}"
        val resultSum = "EMI: ${CurrencyUtils.formatRupee(emi)}/mo (Loan: ${CurrencyUtils.formatRupee(loanAmount)})"

        return CalculationOutput("Car Loan Calculation", items, inputsSum, resultSum)
    }

    fun calculateCagr(initialStr: String, finalStr: String, yearsStr: String): CalculationOutput? {
        val initial = initialStr.toDoubleOrNull() ?: return null
        val finalVal = finalStr.toDoubleOrNull() ?: return null
        val years = yearsStr.toDoubleOrNull() ?: return null
        if (initial <= 0 || finalVal <= 0 || years <= 0) return null

        val cagr = ((finalVal / initial).pow(1.0 / years) - 1.0) * 100.0
        val totalGrowthPct = ((finalVal - initial) / initial) * 100.0
        val profitAmount = finalVal - initial

        val items = listOf(
            CalculationResultItem("CAGR Percentage", String.format("%.2f%%", cagr), highlight = true),
            CalculationResultItem("Total Growth Percentage", String.format("%.2f%%", totalGrowthPct)),
            CalculationResultItem("Total Profit Earned", CurrencyUtils.formatRupee(profitAmount)),
            CalculationResultItem("Initial Investment", CurrencyUtils.formatRupee(initial)),
            CalculationResultItem("Final Investment Value", CurrencyUtils.formatRupee(finalVal)),
            CalculationResultItem("Investment Duration", "${CurrencyUtils.formatNumber(years, 1)} Years")
        )

        val inputsSum = "Initial: ${CurrencyUtils.formatRupee(initial)} to Final: ${CurrencyUtils.formatRupee(finalVal)} in ${CurrencyUtils.formatNumber(years)} yrs"
        val resultSum = "CAGR: ${String.format("%.2f%%", cagr)} (Total Growth: ${String.format("%.2f%%", totalGrowthPct)})"

        return CalculationOutput("CAGR Calculation", items, inputsSum, resultSum)
    }

    fun calculateGoalSip(targetGoalStr: String, rateStr: String, yearsStr: String): CalculationOutput? {
        val fv = targetGoalStr.toDoubleOrNull() ?: return null
        val rate = rateStr.toDoubleOrNull() ?: return null
        val years = yearsStr.toDoubleOrNull() ?: return null
        if (fv <= 0 || rate <= 0 || years <= 0) return null

        val months = years * 12.0
        val i = (rate / 12.0) / 100.0

        // FV = P * [ ((1+i)^n - 1) / i ] * (1+i)
        val factor = ((1.0 + i).pow(months) - 1.0) / i * (1.0 + i)
        val monthlySip = fv / factor
        val totalInvested = monthlySip * months
        val wealthGained = (fv - totalInvested).coerceAtLeast(0.0)

        val items = listOf(
            CalculationResultItem("Required Monthly SIP", CurrencyUtils.formatRupee(monthlySip), highlight = true),
            CalculationResultItem("Total Amount Invested", CurrencyUtils.formatRupee(totalInvested)),
            CalculationResultItem("Expected Wealth Generated", CurrencyUtils.formatRupee(wealthGained)),
            CalculationResultItem("Target Goal Amount", CurrencyUtils.formatRupee(fv)),
            CalculationResultItem("Investment Horizon", "${CurrencyUtils.formatNumber(years, 1)} Years @ ${CurrencyUtils.formatNumber(rate)}% p.a.")
        )

        val inputsSum = "Target Goal: ${CurrencyUtils.formatRupee(fv)} in ${CurrencyUtils.formatNumber(years)} yrs @ ${CurrencyUtils.formatNumber(rate)}%"
        val resultSum = "Required SIP: ${CurrencyUtils.formatRupee(monthlySip)}/mo"

        return CalculationOutput("Goal SIP Calculation", items, inputsSum, resultSum)
    }

    fun calculateBreakEven(fixedCostStr: String, spStr: String, cpStr: String): CalculationOutput? {
        val fixedCost = fixedCostStr.toDoubleOrNull() ?: return null
        val sp = spStr.toDoubleOrNull() ?: return null
        val cp = cpStr.toDoubleOrNull() ?: return null
        if (fixedCost <= 0 || sp <= 0 || cp <= 0 || sp <= cp) return null

        val contributionMargin = sp - cp
        val breakEvenUnits = kotlin.math.ceil(fixedCost / contributionMargin).toInt()
        val breakEvenRevenue = breakEvenUnits * sp

        val items = listOf(
            CalculationResultItem("Break-Even Units", "${CurrencyUtils.formatNumber(breakEvenUnits.toDouble(), 0)} Units", highlight = true),
            CalculationResultItem("Break-Even Revenue", CurrencyUtils.formatRupee(breakEvenRevenue)),
            CalculationResultItem("Contribution Margin Per Unit", CurrencyUtils.formatRupee(contributionMargin)),
            CalculationResultItem("Profit Start Point", "Unit #${breakEvenUnits + 1} onwards"),
            CalculationResultItem("Fixed Cost", CurrencyUtils.formatRupee(fixedCost)),
            CalculationResultItem("Selling / Cost Price", "${CurrencyUtils.formatRupee(sp)} / ${CurrencyUtils.formatRupee(cp)}")
        )

        val inputsSum = "Fixed Cost: ${CurrencyUtils.formatRupee(fixedCost)}, SP: ${CurrencyUtils.formatRupee(sp)}, CP: ${CurrencyUtils.formatRupee(cp)}"
        val resultSum = "Break-Even: ${CurrencyUtils.formatNumber(breakEvenUnits.toDouble(), 0)} units (${CurrencyUtils.formatRupee(breakEvenRevenue)})"

        return CalculationOutput("Break-Even Calculation", items, inputsSum, resultSum)
    }

    fun calculateIndiaTax(incomeStr: String): CalculationOutput? {
        val income = incomeStr.toDoubleOrNull() ?: return null
        if (income < 0) return null

        // New Tax Regime (FY 2024-25 / 2025-26 FY with ₹75k Standard Deduction)
        val taxableNew = (income - 75000.0).coerceAtLeast(0.0)
        var taxNewBase = 0.0
        if (taxableNew <= 700000.0) {
            taxNewBase = 0.0 // Rebate under Section 87A
        } else {
            // Slabs: 0-3L (0), 3-7L (5%), 7-10L (10%), 10-12L (15%), 12-15L (20%), >15L (30%)
            var rem = taxableNew
            if (rem > 1500000) { taxNewBase += (rem - 1500000) * 0.30; rem = 1500000.0 }
            if (rem > 1200000) { taxNewBase += (rem - 1200000) * 0.20; rem = 1200000.0 }
            if (rem > 1000000) { taxNewBase += (rem - 1000000) * 0.15; rem = 1000000.0 }
            if (rem > 700000) { taxNewBase += (rem - 700000) * 0.10; rem = 700000.0 }
            if (rem > 300000) { taxNewBase += (rem - 300000) * 0.05; rem = 300000.0 }
        }
        val taxNewTotal = taxNewBase * 1.04 // 4% Health & Education Cess

        // Old Tax Regime (Standard deduction ₹50k)
        val taxableOld = (income - 50000.0).coerceAtLeast(0.0)
        var taxOldBase = 0.0
        if (taxableOld <= 500000.0) {
            taxOldBase = 0.0 // Rebate under Section 87A
        } else {
            // Slabs: 0-2.5L (0), 2.5-5L (5%), 5-10L (20%), >10L (30%)
            var rem = taxableOld
            if (rem > 1000000) { taxOldBase += (rem - 1000000) * 0.30; rem = 1000000.0 }
            if (rem > 500000) { taxOldBase += (rem - 500000) * 0.20; rem = 500000.0 }
            if (rem > 250000) { taxOldBase += (rem - 250000) * 0.05; rem = 250000.0 }
        }
        val taxOldTotal = taxOldBase * 1.04

        val isNewBetter = taxNewTotal <= taxOldTotal
        val recommendedRegime = if (isNewBetter) "New Tax Regime" else "Old Tax Regime"
        val minTax = minOf(taxNewTotal, taxOldTotal)
        val taxSavings = kotlin.math.abs(taxNewTotal - taxOldTotal)

        val items = listOf(
            CalculationResultItem("Recommended: $recommendedRegime", CurrencyUtils.formatRupee(minTax), highlight = true),
            CalculationResultItem("Tax Savings Difference", CurrencyUtils.formatRupee(taxSavings)),
            CalculationResultItem("New Tax Regime Liability", CurrencyUtils.formatRupee(taxNewTotal)),
            CalculationResultItem("Old Tax Regime Liability", CurrencyUtils.formatRupee(taxOldTotal)),
            CalculationResultItem("Taxable Income (New Regime)", CurrencyUtils.formatRupee(taxableNew)),
            CalculationResultItem("Taxable Income (Old Regime)", CurrencyUtils.formatRupee(taxableOld)),
            CalculationResultItem("Gross Annual Income", CurrencyUtils.formatRupee(income))
        )

        val inputsSum = "Gross Annual Income: ${CurrencyUtils.formatRupee(income)}"
        val resultSum = "Best Option: $recommendedRegime (${CurrencyUtils.formatRupee(minTax)}, Savings: ${CurrencyUtils.formatRupee(taxSavings)})"

        return CalculationOutput("India Tax Calculation", items, inputsSum, resultSum)
    }

    fun calculateTime(isWorkMode: Boolean, h1Str: String, m1Str: String, h2Str: String, m2Str: String, breakMinsStr: String): CalculationOutput? {
        if (!isWorkMode) {
            val h1 = h1Str.toIntOrNull() ?: 0
            val m1 = m1Str.toIntOrNull() ?: 0
            val h2 = h2Str.toIntOrNull() ?: 0
            val m2 = m2Str.toIntOrNull() ?: 0

            val totalMinutes = (h1 * 60 + m1) + (h2 * 60 + m2)
            val resH = totalMinutes / 60
            val resM = totalMinutes % 60

            val items = listOf(
                CalculationResultItem("Total Time Duration", "${resH}h ${resM}m", highlight = true),
                CalculationResultItem("Total Duration in Minutes", "$totalMinutes Minutes"),
                CalculationResultItem("Duration 1", "${h1}h ${m1}m"),
                CalculationResultItem("Duration 2", "${h2}h ${m2}m")
            )

            val inputsSum = "Add Time: ${h1}h ${m1}m + ${h2}h ${m2}m"
            val resultSum = "Total: ${resH}h ${resM}m ($totalMinutes mins)"

            return CalculationOutput("Time Duration Calculation", items, inputsSum, resultSum)
        } else {
            val startH = h1Str.toIntOrNull() ?: return null
            val startM = m1Str.toIntOrNull() ?: 0
            val endH = h2Str.toIntOrNull() ?: return null
            val endM = m2Str.toIntOrNull() ?: 0
            val breakMins = breakMinsStr.toIntOrNull() ?: 0

            var startTotalMins = startH * 60 + startM
            var endTotalMins = endH * 60 + endM

            if (endTotalMins < startTotalMins) {
                endTotalMins += 24 * 60 // Overnight work
            }

            val grossMins = endTotalMins - startTotalMins
            val netMins = (grossMins - breakMins).coerceAtLeast(0)

            val resH = netMins / 60
            val resM = netMins % 60

            val items = listOf(
                CalculationResultItem("Net Working Time", "${resH}h ${resM}m", highlight = true),
                CalculationResultItem("Net Working Minutes", "$netMins Minutes"),
                CalculationResultItem("Gross Working Time", "${grossMins / 60}h ${grossMins % 60}m"),
                CalculationResultItem("Deducted Break Duration", "$breakMins Minutes"),
                CalculationResultItem("Start & End Time", String.format("%02d:%02d to %02d:%02d", startH, startM, endH, endM))
            )

            val inputsSum = "Work: ${String.format("%02d:%02d", startH, startM)} - ${String.format("%02d:%02d", endH, endM)}, Break: ${breakMins}m"
            val resultSum = "Net Working Hours: ${resH}h ${resM}m"

            return CalculationOutput("Working Hours Calculation", items, inputsSum, resultSum)
        }
    }

    fun calculateBodyFat(gender: String, ageStr: String, heightCmStr: String, weightKgStr: String, waistCmStr: String, neckCmStr: String, hipCmStr: String): CalculationOutput? {
        val age = ageStr.toIntOrNull() ?: return null
        val height = heightCmStr.toDoubleOrNull() ?: return null
        val weight = weightKgStr.toDoubleOrNull() ?: return null
        val waist = waistCmStr.toDoubleOrNull() ?: return null
        val neck = neckCmStr.toDoubleOrNull() ?: return null
        val hip = hipCmStr.toDoubleOrNull() ?: 0.0

        if (age <= 0 || height <= 0 || weight <= 0 || waist <= 0 || neck <= 0) return null

        val isFemale = gender.equals("female", ignoreCase = true)
        if (isFemale && hip <= 0) return null

        val bodyFatPct = if (!isFemale) {
            // Navy formula Male
            86.010 * kotlin.math.log10(waist - neck) - 70.041 * kotlin.math.log10(height) + 36.76
        } else {
            // Navy formula Female
            163.205 * kotlin.math.log10(waist + hip - neck) - 97.684 * kotlin.math.log10(height) - 78.387
        }

        if (bodyFatPct.isNaN() || bodyFatPct.isInfinite() || bodyFatPct <= 0) return null

        val (category, colorHex) = when {
            !isFemale -> when {
                bodyFatPct < 6 -> "Essential Fat" to 0xFF3B82F6
                bodyFatPct <= 13 -> "Athletic" to 0xFF10B981
                bodyFatPct <= 17 -> "Fitness" to 0xFF10B981
                bodyFatPct <= 24 -> "Average" to 0xFFF59E0B
                else -> "Obese" to 0xFFEF4444
            }
            else -> when {
                bodyFatPct < 14 -> "Essential Fat" to 0xFF3B82F6
                bodyFatPct <= 20 -> "Athletic" to 0xFF10B981
                bodyFatPct <= 24 -> "Fitness" to 0xFF10B981
                bodyFatPct <= 31 -> "Average" to 0xFFF59E0B
                else -> "Obese" to 0xFFEF4444
            }
        }

        val fatMassKg = weight * (bodyFatPct / 100.0)
        val leanMassKg = weight - fatMassKg

        val items = listOf(
            CalculationResultItem("Body Fat Percentage", String.format("%.1f%%", bodyFatPct), highlight = true),
            CalculationResultItem("Fitness Category", category),
            CalculationResultItem("Estimated Fat Mass", "${CurrencyUtils.formatNumber(fatMassKg, 1)} kg"),
            CalculationResultItem("Lean Body Mass", "${CurrencyUtils.formatNumber(leanMassKg, 1)} kg"),
            CalculationResultItem("Height / Weight", "${CurrencyUtils.formatNumber(height, 0)} cm / ${CurrencyUtils.formatNumber(weight, 1)} kg")
        )

        val inputsSum = "Gender: ${gender.capitalize()}, Age: $age, Height: ${height.toInt()}cm, Weight: ${weight.toInt()}kg"
        val resultSum = "Body Fat: ${String.format("%.1f%%", bodyFatPct)} ($category)"

        return CalculationOutput("Body Fat Calculation", items, inputsSum, resultSum)
    }
}
