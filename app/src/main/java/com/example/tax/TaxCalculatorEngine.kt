package com.example.tax

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

data class ParsedIfhrmsResult(
    val empId: String?,
    val empName: String?,
    val panNo: String?,
    val dob: String?,
    val months: List<MonthData>,
    val detectedIncrementMonth: String,
    val includeJanToAprDA2Pct: Boolean,
    val includeJulToOctDA3Pct: Boolean,
    val activeMonthsParsed: Int
)

object TaxCalculatorEngine {

    const val STANDARD_DEDUCTION_NEW_REGIME = 75_000.0
    const val REBATE_87A_INCOME_LIMIT = 1_200_000.0
    const val REBATE_87A_MAX = 60_000.0

    fun apply3PctIncrement(basic: Double): Double {
        if (basic <= 0.0) return 0.0
        val inc = basic * 0.03
        return ceil((basic + inc) / 100.0) * 100.0
    }

    fun calculateEmpty(): TaxCalculationSummary = calculate(
        months = FY_MONTHS.map { MonthData(month = it) },
        includeJanToAprDA2Pct = true,
        includeJulToOctDA3Pct = true,
        includeSurrender = false,
        surrenderMonth = "DEC-26",
        bonusAmount = 0.0,
        otherArrearAmount = 0.0,
        otherArrearTds = 0.0,
        surrenderTds = 0.0,
        futureMonthlyIt = 0.0,
        futureMonthlyCess = 0.0,
        employerNps = 0.0
    )

    fun calculate(state: TaxUiState): TaxCalculationSummary = calculate(
        months = state.months,
        includeJanToAprDA2Pct = state.includeJanToAprDA2Pct,
        includeJulToOctDA3Pct = state.includeJulToOctDA3Pct,
        includeSurrender = state.includeSurrender,
        surrenderMonth = state.surrenderMonth,
        bonusAmount = state.bonusText.toDoubleOrNull() ?: 0.0,
        otherArrearAmount = state.otherArrearText.toDoubleOrNull() ?: 0.0,
        otherArrearTds = state.otherArrearTdsText.toDoubleOrNull() ?: 0.0,
        surrenderTds = state.surrenderTdsText.toDoubleOrNull() ?: 0.0,
        futureMonthlyIt = state.futureMonthlyItText.toDoubleOrNull() ?: 0.0,
        futureMonthlyCess = state.futureMonthlyCessText.toDoubleOrNull() ?: 0.0,
        employerNps = state.employerNpsText.toDoubleOrNull() ?: 0.0
    )

    fun calculate(
        months: List<MonthData>,
        includeJanToAprDA2Pct: Boolean,
        includeJulToOctDA3Pct: Boolean,
        includeSurrender: Boolean,
        surrenderMonth: String,
        bonusAmount: Double,
        otherArrearAmount: Double,
        otherArrearTds: Double,
        surrenderTds: Double,
        futureMonthlyIt: Double,
        futureMonthlyCess: Double,
        employerNps: Double
    ): TaxCalculationSummary {
        val total12MonthRegularGross = months.sumOf { it.gross }

        val janToAprDA2PctAmount = if (includeJanToAprDA2Pct && months.isNotEmpty()) {
            round(months[0].basic * 0.02 * 4.0)
        } else {
            0.0
        }

        val julToOctDA3PctAmount = if (includeJulToOctDA3Pct && months.size >= 8) {
            val sumJulToOctBasic = months[4].basic + months[5].basic + months[6].basic + months[7].basic
            round(sumJulToOctBasic * 0.03)
        } else {
            0.0
        }

        val surrenderAmount = if (includeSurrender && months.isNotEmpty()) {
            val m = months.firstOrNull { it.month == surrenderMonth } ?: months[0]
            round((m.basic + m.personalPay + m.da) / 2.0)
        } else {
            0.0
        }

        val safeBonus = max(0.0, bonusAmount)
        val safeOtherArrear = max(0.0, otherArrearAmount)
        val totalAllInclusiveDues = total12MonthRegularGross +
            janToAprDA2PctAmount +
            julToOctDA3PctAmount +
            surrenderAmount +
            safeBonus +
            safeOtherArrear

        val standardDeduction = min(STANDARD_DEDUCTION_NEW_REGIME, totalAllInclusiveDues)
        val safeEmployerNps = max(0.0, employerNps)
        val rawTaxable = max(0.0, totalAllInclusiveDues - standardDeduction - safeEmployerNps)
        // Section 288A: Round taxable income to nearest ₹10
        val netTaxableIncome = (round(rawTaxable / 10.0) * 10.0)

        // New Tax Regime u/s 115BAC(1A) — FY 2026-27 (AY 2027-28)
        val slabSpecs = listOf(
            Triple("Up to ₹4,00,000", 0.0..400_000.0, 0.00),
            Triple("₹4,00,001 – ₹8,00,000", 400_000.0..800_000.0, 0.05),
            Triple("₹8,00,001 – ₹12,00,000", 800_000.0..1_200_000.0, 0.10),
            Triple("₹12,00,001 – ₹16,00,000", 1_200_000.0..1_600_000.0, 0.15),
            Triple("₹16,00,001 – ₹20,00,000", 1_600_000.0..2_000_000.0, 0.20),
            Triple("₹20,00,001 – ₹24,00,000", 2_000_000.0..2_400_000.0, 0.25),
            Triple("Above ₹24,00,000", 2_400_000.0..Double.MAX_VALUE, 0.30)
        )

        val slabBreakdown = slabSpecs.map { (label, range, rate) ->
            val portion = if (netTaxableIncome > range.start) {
                min(netTaxableIncome, range.endInclusive) - range.start
            } else {
                0.0
            }
            val tax = round(portion * rate)
            TaxSlabLine(
                rangeLabel = label,
                rateLabel = "${(rate * 100).toInt()}%",
                taxableAmount = portion,
                taxAmount = tax
            )
        }

        val grossSlabTax = slabBreakdown.sumOf { it.taxAmount }

        // Section 87A Rebate & Marginal Relief (FY 2026-27 New Regime)
        val rebate87A = if (netTaxableIncome <= REBATE_87A_INCOME_LIMIT) {
            min(grossSlabTax, REBATE_87A_MAX)
        } else {
            0.0
        }

        val marginalRelief = if (netTaxableIncome > REBATE_87A_INCOME_LIMIT) {
            val excessIncome = netTaxableIncome - REBATE_87A_INCOME_LIMIT
            if (grossSlabTax > excessIncome) round(grossSlabTax - excessIncome) else 0.0
        } else {
            0.0
        }

        val taxAfterRebate = max(0.0, grossSlabTax - rebate87A - marginalRelief)
        val healthEducationCess = round(taxAfterRebate * 0.04)
        // Section 288B: Round total tax payable to nearest ₹10
        val totalTaxPayable = round((taxAfterRebate + healthEducationCess) / 10.0) * 10.0

        val actualItPaid = months.sumOf { it.itPaid }
        val actualCessPaid = months.sumOf { it.cessPaid }
        val projectedMonthsCount = months.count { it.isProjected }
        val plannedFutureIt = max(0.0, futureMonthlyIt) * projectedMonthsCount
        val plannedFutureCess = max(0.0, futureMonthlyCess) * projectedMonthsCount
        val safeSurrenderTds = max(0.0, surrenderTds)
        val safeOtherArrearTds = max(0.0, otherArrearTds)

        val totalTaxCredited = actualItPaid + actualCessPaid +
            plannedFutureIt + plannedFutureCess +
            safeSurrenderTds + safeOtherArrearTds

        val balanceTaxPayable = totalTaxPayable - totalTaxCredited

        val remainingDivisor = if (projectedMonthsCount > 0) projectedMonthsCount else 1
        val suggestedMonthlyTotal = if (balanceTaxPayable > 0) {
            ceil(balanceTaxPayable / remainingDivisor)
        } else {
            0.0
        }
        val suggestedMonthlyIt = if (suggestedMonthlyTotal > 0) {
            round(suggestedMonthlyTotal / 1.04)
        } else {
            0.0
        }
        val suggestedMonthlyCess = max(0.0, suggestedMonthlyTotal - suggestedMonthlyIt)

        return TaxCalculationSummary(
            total12MonthRegularGross = total12MonthRegularGross,
            janToAprDA2PctAmount = janToAprDA2PctAmount,
            julToOctDA3PctAmount = julToOctDA3PctAmount,
            surrenderAmount = surrenderAmount,
            bonusAmount = safeBonus,
            otherArrearAmount = safeOtherArrear,
            totalAllInclusiveDues = totalAllInclusiveDues,
            standardDeduction = standardDeduction,
            employerNpsDeduction = safeEmployerNps,
            netTaxableIncome = netTaxableIncome,
            slabBreakdown = slabBreakdown,
            grossSlabTax = grossSlabTax,
            rebate87A = rebate87A,
            marginalRelief = marginalRelief,
            taxAfterRebate = taxAfterRebate,
            healthEducationCess = healthEducationCess,
            totalTaxPayable = totalTaxPayable,
            actualItPaid = actualItPaid,
            actualCessPaid = actualCessPaid,
            projectedMonthsCount = projectedMonthsCount,
            plannedFutureIt = plannedFutureIt,
            plannedFutureCess = plannedFutureCess,
            surrenderTds = safeSurrenderTds,
            otherArrearTds = safeOtherArrearTds,
            totalTaxCredited = totalTaxCredited,
            balanceTaxPayable = balanceTaxPayable,
            suggestedMonthlyTotal = suggestedMonthlyTotal,
            suggestedMonthlyIt = suggestedMonthlyIt,
            suggestedMonthlyCess = suggestedMonthlyCess
        )
    }

    fun parseIFHRMSText(rawText: String): ParsedIfhrmsResult {
        val idExp = Regex("""Employee ID\s*:\s*(\S+)""")
        val nameExp = Regex("""Employee Name\s*:\s*([A-Za-z\s\.]+?)(?=\s*GBM ID|\n)""")
        val panExp = Regex("""PAN No\s*:\s*([A-Z0-9]{10})""")
        val dobExp = Regex("""Date of Birth\s*:\s*(\S+)""")

        val empId = idExp.find(rawText)?.groupValues?.getOrNull(1)?.trim()
        val empName = nameExp.find(rawText)?.groupValues?.getOrNull(1)?.trim()
        val panNo = panExp.find(rawText)?.groupValues?.getOrNull(1)?.trim()
        val dob = dobExp.find(rawText)?.groupValues?.getOrNull(1)?.trim()

        fun extractRowNumbers(labelRegex: String): List<Double> {
            val rowExp = Regex("""$labelRegex\s+([0-9,\s]+)""")
            val match = rowExp.find(rawText) ?: return emptyList()
            val numStr = match.groupValues[1].trim()
            val nums = numStr.split(Regex("""\s+"""))
                .mapNotNull { token -> token.replace(",", "").toDoubleOrNull() }
                .toMutableList()
            if (nums.size > 1) {
                nums.removeAt(nums.lastIndex) // Remove trailing Total column
            }
            return nums
        }

        val dutyPays = extractRowNumbers("Duty Pay")
        val pPays = extractRowNumbers("Personal Pay")
        val das = extractRowNumbers("Dearness Allowance(?! Arrear)")
        val hras = extractRowNumbers("House Rent Allowance")
        val meds = extractRowNumbers("Medical Allowance")
        val its = extractRowNumbers("Income Tax(?! Cess)")
        val cessList = extractRowNumbers("Income Tax Cess")

        // Extract ALL occurrences of Dearness Allowance Arrear across Regular & DA Arrear tables
        val combinedDaArrears = DoubleArray(12) { 0.0 }
        val daArrAllExp = Regex("""Dearness Allowance Arrear\s+([0-9,\s]+)""")
        for (m in daArrAllExp.findAll(rawText)) {
            val numStr = m.groupValues[1].trim()
            val nums = numStr.split(Regex("""\s+"""))
                .mapNotNull { token -> token.replace(",", "").toDoubleOrNull() }
                .toMutableList()
            if (nums.size > 1) {
                nums.removeAt(nums.lastIndex)
            }
            if (nums.size == 1 && nums[0] > 0.0) {
                val amtStr = nums[0].toLong().toString()
                val billDaExp = Regex("""DA Arrear\s+([A-Z]{3})-20(\d{2})\s+$amtStr""")
                val bMatch = billDaExp.find(rawText)
                if (bMatch != null) {
                    val mCode = "${bMatch.groupValues[1]}-${bMatch.groupValues[2]}"
                    val idx = FY_MONTHS.indexOf(mCode)
                    if (idx != -1) combinedDaArrears[idx] += nums[0]
                } else {
                    if (combinedDaArrears[2] == 0.0) {
                        combinedDaArrears[2] += nums[0] // MAY-26
                    } else {
                        combinedDaArrears[8] += nums[0] // NOV-26
                    }
                }
            } else {
                for (k in 0 until min(12, nums.size)) {
                    combinedDaArrears[k] += nums[k]
                }
            }
        }

        val activeCount = min(12, dutyPays.size)
        var detectedIncrementMonth = "None"
        for (i in 1 until activeCount) {
            if (dutyPays[i] > dutyPays[i - 1]) {
                detectedIncrementMonth = FY_MONTHS[i]
                break
            }
        }

        val months = List(12) { i ->
            val mCode = FY_MONTHS[i]
            if (i < activeCount) {
                MonthData(
                    month = mCode,
                    basic = dutyPays[i],
                    personalPay = pPays.getOrElse(i) { 0.0 },
                    da = das.getOrElse(i) { 0.0 },
                    hra = hras.getOrElse(i) { 0.0 },
                    med = meds.getOrElse(i) { 0.0 },
                    arrear = combinedDaArrears[i],
                    itPaid = its.getOrElse(i) { 0.0 },
                    cessPaid = cessList.getOrElse(i) { 0.0 },
                    isProjected = false
                )
            } else if (activeCount > 0) {
                val lastIdx = activeCount - 1
                MonthData(
                    month = mCode,
                    basic = dutyPays[lastIdx],
                    personalPay = pPays.getOrElse(lastIdx) { 0.0 },
                    da = das.getOrElse(lastIdx) { 0.0 },
                    hra = hras.getOrElse(lastIdx) { 0.0 },
                    med = meds.getOrElse(lastIdx) { 0.0 },
                    arrear = combinedDaArrears[i],
                    itPaid = 0.0,
                    cessPaid = 0.0,
                    isProjected = true
                )
            } else {
                MonthData(month = mCode)
            }
        }

        val firstHalfArrear = months[0].arrear + months[1].arrear + months[2].arrear + months[3].arrear
        val secondHalfArrear = months.subList(4, 12).sumOf { it.arrear }

        return ParsedIfhrmsResult(
            empId = empId,
            empName = empName,
            panNo = panNo,
            dob = dob,
            months = months,
            detectedIncrementMonth = detectedIncrementMonth,
            includeJanToAprDA2Pct = firstHalfArrear == 0.0,
            includeJulToOctDA3Pct = secondHalfArrear == 0.0,
            activeMonthsParsed = activeCount
        )
    }

    fun buildSampleIfhrmsState(): TaxUiState {
        // Realistic TN Govt employee: 8 actual months (MAR-26 to OCT-26) + 4 projected (NOV-26 to FEB-27)
        // July 2026 annual 3% increment: ₹59,500 -> ₹61,300
        val months = FY_MONTHS.mapIndexed { idx, mCode ->
            val basic = if (idx < 4) 59_500.0 else 61_300.0
            val daRate = DEFAULT_DA_PCT[mCode] ?: 60.0
            val da = round(basic * (daRate / 100.0))
            val projected = idx >= 8
            MonthData(
                month = mCode,
                basic = basic,
                personalPay = 0.0,
                da = da,
                hra = 4_800.0,
                med = 300.0,
                arrear = 0.0,
                itPaid = if (!projected) 3_500.0 else 0.0,
                cessPaid = if (!projected) 140.0 else 0.0,
                isProjected = projected
            )
        }
        val base = TaxUiState(
            empName = "R. SENTHIL KUMAR",
            empId = "41208934512",
            panNo = "ABCDE1234F",
            dob = "14-06-1984",
            pdfLoaded = true,
            sourceLabel = "Sample TN Govt Statement (8 Actual + 4 Projected)",
            months = months,
            selectedIncrementMonth = "JUL-26",
            includeJanToAprDA2Pct = true,
            includeJulToOctDA3Pct = true,
            bonusText = "0",
            otherArrearText = "0",
            otherArrearTdsText = "0",
            futureMonthlyItText = "3500",
            futureMonthlyCessText = "140",
            employerNpsText = "0",
            includeSurrender = false,
            surrenderMonth = "DEC-26",
            surrenderTdsText = "0"
        )
        return base.copy(summary = calculate(base))
    }
}
