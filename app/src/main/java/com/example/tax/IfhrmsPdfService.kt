package com.example.tax

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object IfhrmsPdfService {

    @Volatile
    private var pdfBoxInitialized = false

    private fun ensurePdfBox(context: Context) {
        if (!pdfBoxInitialized) {
            synchronized(this) {
                if (!pdfBoxInitialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxInitialized = true
                }
            }
        }
    }

    suspend fun extractTextFromPdfUri(context: Context, uri: Uri): String =
        withContext(Dispatchers.IO) {
            ensurePdfBox(context)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    val stripper = PDFTextStripper().apply {
                        sortByPosition = true
                    }
                    stripper.getText(doc)
                }
            } ?: throw IllegalStateException("தேர்ந்தெடுக்கப்பட்ட PDF கோப்பை திறக்க முடியவில்லை.")
        }

    suspend fun generateTaxStatementPdf(context: Context, state: TaxUiState): File =
        withContext(Dispatchers.IO) {
            val outDir = File(context.filesDir, "folio_docs").apply { if (!exists()) mkdirs() }
            val safeId = state.empId.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "statement" }
            val outFile = File(outDir, "TN_Tax_FY2026_27_${safeId}.pdf")

            val pdf = PdfDocument()
            val pageW = 595
            val pageH = 842
            val margin = 34f
            val contentW = pageW - margin * 2f

            val emerald = Color.rgb(12, 86, 69)
            val darkInk = Color.rgb(24, 28, 26)
            val mutedInk = Color.rgb(92, 98, 94)
            val borderGray = Color.rgb(206, 202, 194)
            val tintBg = Color.rgb(241, 246, 244)
            val goldAccent = Color.rgb(160, 110, 27)
            val crimson = Color.rgb(179, 38, 30)

            val headerBandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald }
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintBg }
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(249, 248, 244) }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderGray
                strokeWidth = 0.7f
            }
            val strongLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = emerald
                strokeWidth = 1.2f
            }

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 15f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(230, 255, 255, 255)
                textSize = 9.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = emerald
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 8.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 9.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val boldValuePaint = Paint(valuePaint).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 8.4f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.RIGHT
            }
            val boldNumPaint = Paint(numPaint).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            val dateStr = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date())
            val summary = state.summary

            // ===================== PAGE 1: EMPLOYEE PROFILE + 12-MONTH SCHEDULE =====================
            val page1 = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val c1 = page1.canvas
            c1.drawColor(Color.WHITE)

            // Header Banner
            c1.drawRect(0f, 0f, pageW.toFloat(), 74f, headerBandPaint)
            c1.drawText("TAMIL NADU GOVERNMENT — INCOME TAX STATEMENT", margin, 29f, titlePaint)
            c1.drawText(
                "Financial Year 2026-27 (Assessment Year 2027-28)  •  New Tax Regime u/s 115BAC(1A)  •  Generated: $dateStr",
                margin,
                48f,
                subHeaderPaint
            )
            c1.drawText("Prepared with TN Govt Tax Pro 2027", margin, 62f, subHeaderPaint)

            // Employee Identity Card
            var y = 90f
            c1.drawRect(margin, y, margin + contentW, y + 54f, tintPaint)
            c1.drawLine(margin, y, margin + contentW, y, strongLinePaint)
            c1.drawLine(margin, y + 54f, margin + contentW, y + 54f, linePaint)

            val col2X = margin + contentW * 0.54f
            c1.drawText("EMPLOYEE NAME", margin + 10f, y + 16f, labelPaint)
            c1.drawText(state.empName.take(34), margin + 105f, y + 16f, boldValuePaint)
            c1.drawText("EMPLOYEE ID", col2X, y + 16f, labelPaint)
            c1.drawText(state.empId.take(22), col2X + 78f, y + 16f, boldValuePaint)

            c1.drawText("PAN NUMBER", margin + 10f, y + 38f, labelPaint)
            c1.drawText(state.panNo.take(16), margin + 105f, y + 38f, boldValuePaint)
            c1.drawText("DATE OF BIRTH", col2X, y + 38f, labelPaint)
            c1.drawText(state.dob.take(18), col2X + 78f, y + 38f, valuePaint)

            y += 74f
            c1.drawText("1. MONTHLY SALARY & TAX RECOVERY SCHEDULE (MAR-2026 TO FEB-2027)", margin, y, sectionPaint)
            y += 12f

            // Table columns (total = 527pt)
            val cols = floatArrayOf(
                margin,          // Month (0)
                margin + 56f,    // Basic right (1) -> actually start offsets
                margin + 106f,   // PP
                margin + 150f,   // DA
                margin + 202f,   // HRA
                margin + 248f,   // Med
                margin + 286f,   // Arrear
                margin + 340f,   // Gross
                margin + 404f,   // IT Paid
                margin + 466f,   // Cess Paid
                margin + contentW // end (527)
            )

            // Header row
            c1.drawRect(margin, y, margin + contentW, y + 22f, headerBandPaint)
            val headers = listOf("MONTH", "BASIC", "PP", "DA", "HRA", "MED", "ARREAR", "GROSS", "IT PAID", "CESS")
            c1.drawText(headers[0], cols[0] + 5f, y + 14f, thPaint)
            val thRight = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }
            for (hIdx in 1 until headers.size) {
                c1.drawText(headers[hIdx], cols[hIdx + 1] - 4f, y + 14f, thRight)
            }
            y += 22f

            var sumBasic = 0.0
            var sumPP = 0.0
            var sumDA = 0.0
            var sumHRA = 0.0
            var sumMed = 0.0
            var sumArr = 0.0
            var sumGross = 0.0
            var sumIt = 0.0
            var sumCess = 0.0

            state.months.forEachIndexed { idx, m ->
                sumBasic += m.basic
                sumPP += m.personalPay
                sumDA += m.da
                sumHRA += m.hra
                sumMed += m.med
                sumArr += m.arrear
                sumGross += m.gross
                sumIt += m.itPaid
                sumCess += m.cessPaid

                val rowH = 23f
                if (idx % 2 == 1) {
                    c1.drawRect(margin, y, margin + contentW, y + rowH, stripePaint)
                }
                val monthTag = if (m.isProjected) "${m.month}*" else m.month
                val rowTextPaint = if (m.isProjected) {
                    Paint(valuePaint).apply { color = goldAccent; textSize = 8.4f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
                } else {
                    Paint(valuePaint).apply { textSize = 8.4f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
                }
                val baseline = y + 15f
                c1.drawText(monthTag, cols[0] + 4f, baseline, rowTextPaint)
                c1.drawText(formatPlainNumber(m.basic), cols[2] - 4f, baseline, numPaint)
                c1.drawText(formatPlainNumber(m.personalPay), cols[3] - 4f, baseline, numPaint)
                c1.drawText(formatPlainNumber(m.da), cols[4] - 4f, baseline, numPaint)
                c1.drawText(formatPlainNumber(m.hra), cols[5] - 4f, baseline, numPaint)
                c1.drawText(formatPlainNumber(m.med), cols[6] - 4f, baseline, numPaint)
                c1.drawText(formatPlainNumber(m.arrear), cols[7] - 4f, baseline, numPaint)
                c1.drawText(formatPlainNumber(m.gross), cols[8] - 4f, baseline, boldNumPaint)
                c1.drawText(formatPlainNumber(m.itPaid), cols[9] - 4f, baseline, numPaint)
                c1.drawText(formatPlainNumber(m.cessPaid), cols[10] - 4f, baseline, numPaint)

                y += rowH
                c1.drawLine(margin, y, margin + contentW, y, linePaint)
            }

            // Totals Row
            c1.drawRect(margin, y, margin + contentW, y + 25f, tintPaint)
            val totBase = y + 16.5f
            c1.drawText("TOTAL", cols[0] + 4f, totBase, boldValuePaint)
            c1.drawText(formatPlainNumber(sumBasic), cols[2] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumPP), cols[3] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumDA), cols[4] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumHRA), cols[5] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumMed), cols[6] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumArr), cols[7] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumGross), cols[8] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumIt), cols[9] - 4f, totBase, boldNumPaint)
            c1.drawText(formatPlainNumber(sumCess), cols[10] - 4f, totBase, boldNumPaint)
            y += 25f
            c1.drawLine(margin, y, margin + contentW, y, strongLinePaint)

            y += 18f
            val notePaint = Paint(labelPaint).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC) }
            c1.drawText(
                "* Months marked with asterisk (*) are projected based on latest drawn pay, DA schedule (58%/60%/63%) and selected increment (${state.selectedIncrementMonth}).",
                margin,
                y,
                notePaint
            )

            // Quick Gross & Additional Dues Summary Box at bottom of Page 1
            y += 26f
            c1.drawText("2. ADDITIONAL DUES & ALL-INCLUSIVE GROSS SALARY", margin, y, sectionPaint)
            y += 12f

            fun drawKeyValueRow(canvas: Canvas, topY: Float, label: String, amount: String, bold: Boolean = false, shaded: Boolean = false): Float {
                val h = 22f
                if (shaded) canvas.drawRect(margin, topY, margin + contentW, topY + h, tintPaint)
                canvas.drawText(label, margin + 8f, topY + 14.5f, if (bold) boldValuePaint else valuePaint)
                canvas.drawText(amount, margin + contentW - 8f, topY + 14.5f, if (bold) boldNumPaint else numPaint)
                canvas.drawLine(margin, topY + h, margin + contentW, topY + h, if (bold) strongLinePaint else linePaint)
                return topY + h
            }

            c1.drawLine(margin, y, margin + contentW, y, strongLinePaint)
            y = drawKeyValueRow(c1, y, "A. 12-Month Regular Gross Salary (MAR-26 to FEB-27)", formatInr(summary.total12MonthRegularGross))
            y = drawKeyValueRow(c1, y, "B. Jan–Apr 2026 DA Arrear (2% × 4 Months)", formatInr(summary.janToAprDA2PctAmount))
            y = drawKeyValueRow(c1, y, "C. Jul–Oct 2026 DA Arrear (3% × 4 Months)", formatInr(summary.julToOctDA3PctAmount))
            y = drawKeyValueRow(c1, y, "D. 15-Day Earned Leave Surrender (${if (state.includeSurrender) state.surrenderMonth else "Not Claimed"})", formatInr(summary.surrenderAmount))
            y = drawKeyValueRow(c1, y, "E. Pongal / Adhoc Bonus", formatInr(summary.bonusAmount))
            y = drawKeyValueRow(c1, y, "F. Other Pay / Selection Grade Arrears", formatInr(summary.otherArrearAmount))
            y = drawKeyValueRow(c1, y, "TOTAL ALL-INCLUSIVE GROSS SALARY (A+B+C+D+E+F)", formatInr(summary.totalAllInclusiveDues), bold = true, shaded = true)

            c1.drawText("Page 1 of 2  •  TN Govt Tax Pro 2027", margin, pageH - 22f, labelPaint)
            pdf.finishPage(page1)

            // ===================== PAGE 2: DEDUCTIONS, SLABS, TAX PAID & BALANCE =====================
            val page2 = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 2).create())
            val c2 = page2.canvas
            c2.drawColor(Color.WHITE)

            c2.drawRect(0f, 0f, pageW.toFloat(), 52f, headerBandPaint)
            c2.drawText("INCOME TAX COMPUTATION — FY 2026-27 (AY 2027-28)", margin, 26f, titlePaint)
            c2.drawText("${state.empName}  •  ID: ${state.empId}  •  PAN: ${state.panNo}", margin, 42f, subHeaderPaint)

            var y2 = 74f
            c2.drawText("3. DEDUCTIONS & NET TAXABLE INCOME (NEW REGIME u/s 115BAC)", margin, y2, sectionPaint)
            y2 += 12f
            c2.drawLine(margin, y2, margin + contentW, y2, strongLinePaint)
            y2 = drawKeyValueRow(c2, y2, "Total All-Inclusive Gross Salary", formatInr(summary.totalAllInclusiveDues))
            y2 = drawKeyValueRow(c2, y2, "Less: Standard Deduction u/s 16(ia)", "- ${formatInr(summary.standardDeduction)}")
            y2 = drawKeyValueRow(c2, y2, "Less: Employer Contribution to CPS/NPS u/s 80CCD(2)", "- ${formatInr(summary.employerNpsDeduction)}")
            y2 = drawKeyValueRow(c2, y2, "NET TAXABLE INCOME (Rounded u/s 288A)", formatInr(summary.netTaxableIncome), bold = true, shaded = true)

            y2 += 22f
            c2.drawText("4. SLAB-WISE TAX COMPUTATION (NEW TAX REGIME FY 2026-27)", margin, y2, sectionPaint)
            y2 += 12f

            // Slab Table Header
            c2.drawRect(margin, y2, margin + contentW, y2 + 22f, headerBandPaint)
            c2.drawText("INCOME SLAB", margin + 8f, y2 + 14.5f, thPaint)
            c2.drawText("RATE", margin + contentW * 0.50f, y2 + 14.5f, thRight)
            c2.drawText("TAXABLE PORTION", margin + contentW * 0.76f, y2 + 14.5f, thRight)
            c2.drawText("TAX (₹)", margin + contentW - 8f, y2 + 14.5f, thRight)
            y2 += 22f

            summary.slabBreakdown.forEachIndexed { idx, slab ->
                if (idx % 2 == 1) c2.drawRect(margin, y2, margin + contentW, y2 + 20f, stripePaint)
                c2.drawText(slab.rangeLabel, margin + 8f, y2 + 13.5f, valuePaint)
                c2.drawText(slab.rateLabel, margin + contentW * 0.50f, y2 + 13.5f, numPaint)
                c2.drawText(formatInr(slab.taxableAmount), margin + contentW * 0.76f, y2 + 13.5f, numPaint)
                c2.drawText(formatInr(slab.taxAmount), margin + contentW - 8f, y2 + 13.5f, numPaint)
                y2 += 20f
                c2.drawLine(margin, y2, margin + contentW, y2, linePaint)
            }

            y2 = drawKeyValueRow(c2, y2, "Total Tax on Slab Rates", formatInr(summary.grossSlabTax), bold = true)
            if (summary.rebate87A > 0) {
                y2 = drawKeyValueRow(c2, y2, "Less: Rebate u/s 87A (Taxable Income ≤ ₹12,00,000)", "- ${formatInr(summary.rebate87A)}")
            }
            if (summary.marginalRelief > 0) {
                y2 = drawKeyValueRow(c2, y2, "Less: Marginal Relief u/s 87A", "- ${formatInr(summary.marginalRelief)}")
            }
            y2 = drawKeyValueRow(c2, y2, "Income Tax after Rebate / Relief", formatInr(summary.taxAfterRebate))
            y2 = drawKeyValueRow(c2, y2, "Add: Health & Education Cess @ 4%", formatInr(summary.healthEducationCess))
            y2 = drawKeyValueRow(c2, y2, "TOTAL TAX PAYABLE (Rounded u/s 288B)", formatInr(summary.totalTaxPayable), bold = true, shaded = true)

            y2 += 22f
            c2.drawText("5. TAX ALREADY PAID, PLANNED TDS & FINAL BALANCE", margin, y2, sectionPaint)
            y2 += 12f
            c2.drawLine(margin, y2, margin + contentW, y2, strongLinePaint)
            y2 = drawKeyValueRow(c2, y2, "Actual TDS Paid from Salary (IT + 4% Cess)", formatInr(summary.actualItPaid + summary.actualCessPaid))
            y2 = drawKeyValueRow(c2, y2, "Planned Monthly TDS (${summary.projectedMonthsCount} Projected Months)", formatInr(summary.plannedFutureIt + summary.plannedFutureCess))
            y2 = drawKeyValueRow(c2, y2, "TDS on EL Surrender & Other Arrears", formatInr(summary.surrenderTds + summary.otherArrearTds))
            y2 = drawKeyValueRow(c2, y2, "TOTAL TAX CREDITED / PLANNED", formatInr(summary.totalTaxCredited), bold = true)

            // Final Balance Highlight Box
            y2 += 12f
            val isDue = summary.balanceTaxPayable > 0
            val balanceLabel = when {
                summary.balanceTaxPayable > 0 -> "BALANCE TAX PAYABLE"
                summary.balanceTaxPayable < 0 -> "EXCESS TAX PAID / REFUND DUE"
                else -> "NIL BALANCE — FULLY SETTLED"
            }
            val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDue) Color.rgb(253, 237, 236) else Color.rgb(232, 245, 239)
            }
            val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDue) crimson else emerald
                strokeWidth = 1.4f
                style = Paint.Style.STROKE
            }
            val balValPaint = Paint(boldNumPaint).apply {
                color = if (isDue) crimson else emerald
                textSize = 13f
            }
            val balLblPaint = Paint(boldValuePaint).apply {
                color = if (isDue) crimson else emerald
                textSize = 11f
            }

            c2.drawRect(margin, y2, margin + contentW, y2 + 44f, boxBg)
            c2.drawRect(margin, y2, margin + contentW, y2 + 44f, boxBorder)
            c2.drawText(balanceLabel, margin + 12f, y2 + 21f, balLblPaint)
            c2.drawText(formatInr(kotlin.math.abs(summary.balanceTaxPayable)), margin + contentW - 12f, y2 + 22f, balValPaint)
            if (isDue && summary.projectedMonthsCount > 0) {
                c2.drawText(
                    "Suggested Recovery (${summary.projectedMonthsCount} mos): ${formatInr(summary.suggestedMonthlyTotal)}/mo (IT ${formatInr(summary.suggestedMonthlyIt)} + Cess ${formatInr(summary.suggestedMonthlyCess)})",
                    margin + 12f,
                    y2 + 36f,
                    labelPaint
                )
            }

            // Signature Footer
            val sigY = pageH - 64f
            c2.drawLine(margin, sigY, margin + 170f, sigY, linePaint)
            c2.drawText("Signature of the Employee", margin, sigY + 13f, labelPaint)

            c2.drawLine(margin + contentW - 190f, sigY, margin + contentW, sigY, linePaint)
            c2.drawText("Drawing & Disbursing Officer (DDO)", margin + contentW - 190f, sigY + 13f, labelPaint)

            c2.drawText("Page 2 of 2  •  TN Govt Tax Pro 2027", margin, pageH - 22f, labelPaint)
            pdf.finishPage(page2)

            FileOutputStream(outFile).use { pdf.writeTo(it) }
            pdf.close()
            outFile
        }

    suspend fun renderPdfPageBitmap(file: File, pageIndex: Int, targetWidthPx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext null
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val safeW = targetWidthPx.coerceIn(320, 1800)
                            val scale = safeW.toFloat() / max(1, page.width).toFloat()
                            val safeH = max(1, (page.height * scale).roundToInt())
                            val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun exportPdfToUri(context: Context, sourceFile: File, destUri: Uri) =
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("PDF கோப்பை சேமிக்க முடியவில்லை.")
        }
}
