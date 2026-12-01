package com.example

import com.example.tax.TaxCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaxCalculatorEngineTest {

    @Test
    fun testApply3PctIncrementRoundsUpToNext100() {
        assertEquals(61_300.0, TaxCalculatorEngine.apply3PctIncrement(59_500.0), 0.01)
        assertEquals(57_800.0, TaxCalculatorEngine.apply3PctIncrement(56_100.0), 0.01)
    }

    @Test
    fun testNewRegime87ARebateAndMarginalRelief() {
        // Gross 12,75,000 -> Std Ded 75,000 -> Net Taxable 12,00,000 -> 87A Rebate makes Tax = 0
        val sampleZero = TaxCalculatorEngine.calculate(
            months = listOf(com.example.tax.MonthData(month = "MAR-26", basic = 1_275_000.0)),
            includeJanToAprDA2Pct = false,
            includeJulToOctDA3Pct = false,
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
        assertEquals(1_200_000.0, sampleZero.netTaxableIncome, 0.01)
        assertEquals(60_000.0, sampleZero.rebate87A, 0.01)
        assertEquals(0.0, sampleZero.totalTaxPayable, 0.01)

        // Gross 12,85,000 -> Net Taxable 12,10,000 -> Excess over 12L = 10,000 -> Marginal relief caps tax before cess at 10,000
        val marginal = TaxCalculatorEngine.calculate(
            months = listOf(com.example.tax.MonthData(month = "MAR-26", basic = 1_285_000.0)),
            includeJanToAprDA2Pct = false,
            includeJulToOctDA3Pct = false,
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
        assertEquals(10_000.0, marginal.taxAfterRebate, 0.01)
        assertEquals(10_400.0, marginal.totalTaxPayable, 0.01)
    }

    @Test
    fun testParseIfhrmsSampleText() {
        val rawIfhrms = """
            Employee ID : 41208934512
            Employee Name : K. ARUN PRASAD GBM ID : 99123
            PAN No : ABCDE1234F
            Date of Birth : 10-05-1985
            Duty Pay 56100 56100 56100 56100 57800 282200
            Personal Pay 0 0 0 0 0 0
            Dearness Allowance 32538 32538 33660 33660 34680 167076
            House Rent Allowance 4800 4800 4800 4800 4800 24000
            Medical Allowance 300 300 300 300 300 1500
            Income Tax 2000 2000 2000 2000 2500 10500
            Income Tax Cess 80 80 80 80 100 420
            Dearness Allowance Arrear 4488 4488
        """.trimIndent()

        val parsed = TaxCalculatorEngine.parseIFHRMSText(rawIfhrms)
        assertEquals("41208934512", parsed.empId)
        assertEquals("K. ARUN PRASAD", parsed.empName)
        assertEquals("ABCDE1234F", parsed.panNo)
        assertEquals("JUL-26", parsed.detectedIncrementMonth)
        assertEquals(5, parsed.activeMonthsParsed)
        assertEquals(57_800.0, parsed.months[4].basic, 0.01)
        assertTrue(parsed.months[5].isProjected)
        assertEquals(4_488.0, parsed.months[2].arrear, 0.01)
        assertFalse(parsed.includeJanToAprDA2Pct)
        assertTrue(parsed.includeJulToOctDA3Pct)
    }
}
