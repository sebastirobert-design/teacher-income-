package com.example.tax

import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

val FY_MONTHS = listOf(
    "MAR-26", "APR-26", "MAY-26", "JUN-26", "JUL-26", "AUG-26",
    "SEP-26", "OCT-26", "NOV-26", "DEC-26", "JAN-27", "FEB-27"
)

// TN Govt DA % Schedule for FY 2026-27
val DEFAULT_DA_PCT: Map<String, Double> = mapOf(
    "MAR-26" to 58.0, "APR-26" to 58.0,
    "MAY-26" to 60.0, "JUN-26" to 60.0, "JUL-26" to 60.0,
    "AUG-26" to 60.0, "SEP-26" to 60.0, "OCT-26" to 60.0,
    "NOV-26" to 63.0, "DEC-26" to 63.0, "JAN-27" to 63.0, "FEB-27" to 63.0
)

enum class TaxTab {
    SUMMARY,
    SCHEDULE,
    ADJUSTMENTS,
    REPORT
}

data class MonthData(
    val month: String,
    val basic: Double = 0.0,
    val personalPay: Double = 0.0,
    val da: Double = 0.0,
    val hra: Double = 0.0,
    val med: Double = 0.0,
    val arrear: Double = 0.0,
    val itPaid: Double = 0.0,
    val cessPaid: Double = 0.0,
    val isProjected: Boolean = false
) {
    val gross: Double
        get() = basic + personalPay + da + hra + med + arrear
}

data class TaxSlabLine(
    val rangeLabel: String,
    val rateLabel: String,
    val taxableAmount: Double,
    val taxAmount: Double
)

data class TaxCalculationSummary(
    val total12MonthRegularGross: Double,
    val janToAprDA2PctAmount: Double,
    val julToOctDA3PctAmount: Double,
    val surrenderAmount: Double,
    val bonusAmount: Double,
    val otherArrearAmount: Double,
    val totalAllInclusiveDues: Double,
    val standardDeduction: Double,
    val employerNpsDeduction: Double,
    val netTaxableIncome: Double,
    val slabBreakdown: List<TaxSlabLine>,
    val grossSlabTax: Double,
    val rebate87A: Double,
    val marginalRelief: Double,
    val taxAfterRebate: Double,
    val healthEducationCess: Double,
    val totalTaxPayable: Double,
    val actualItPaid: Double,
    val actualCessPaid: Double,
    val projectedMonthsCount: Int,
    val plannedFutureIt: Double,
    val plannedFutureCess: Double,
    val surrenderTds: Double,
    val otherArrearTds: Double,
    val totalTaxCredited: Double,
    val balanceTaxPayable: Double,
    val suggestedMonthlyTotal: Double,
    val suggestedMonthlyIt: Double,
    val suggestedMonthlyCess: Double
)

data class TaxUiState(
    val activeTab: TaxTab = TaxTab.SUMMARY,
    val empName: String = "Employee Name",
    val empId: String = "Employee ID",
    val panNo: String = "PAN Number",
    val dob: String = "DOB",
    val pdfLoaded: Boolean = false,
    val sourceLabel: String = "Not imported yet",
    val months: List<MonthData> = FY_MONTHS.map { MonthData(month = it) },
    val selectedIncrementMonth: String = "None",
    val includeJanToAprDA2Pct: Boolean = true,
    val includeJulToOctDA3Pct: Boolean = true,
    val bonusText: String = "0",
    val otherArrearText: String = "0",
    val otherArrearTdsText: String = "0",
    val futureMonthlyItText: String = "0",
    val futureMonthlyCessText: String = "0",
    val employerNpsText: String = "0",
    val includeSurrender: Boolean = false,
    val surrenderMonth: String = "DEC-26",
    val surrenderTdsText: String = "0",
    val summary: TaxCalculationSummary = TaxCalculatorEngine.calculateEmpty(),
    val generatedPdfFile: File? = null,
    val generatedPdfVersion: Long = 0L,
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val snackbarMessage: String? = null
)

fun formatInr(value: Double): String {
    val rounded = value.roundToLong()
    val sign = if (rounded < 0) "-" else ""
    val absStr = abs(rounded).toString()
    if (absStr.length <= 3) return "${sign}₹$absStr"

    val last3 = absStr.takeLast(3)
    val rest = absStr.dropLast(3)
    val grouped = StringBuilder()
    var i = rest.length
    while (i > 0) {
        val start = (i - 2).coerceAtLeast(0)
        if (grouped.isNotEmpty()) grouped.insert(0, ',')
        grouped.insert(0, rest.substring(start, i))
        i = start
    }
    return "${sign}₹$grouped,$last3"
}

fun formatPlainNumber(value: Double): String {
    val rounded = value.roundToLong()
    val symbols = DecimalFormatSymbols(Locale.US)
    return DecimalFormat("#,##0", symbols).format(rounded)
}
