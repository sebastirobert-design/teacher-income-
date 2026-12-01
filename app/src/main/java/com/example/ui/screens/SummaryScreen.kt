package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.tax.TaxUiState
import com.example.tax.formatInr
import com.example.ui.theme.TaxDueCrimson
import com.example.ui.theme.TaxRefundGreen
import kotlin.math.abs

@Composable
fun SummaryScreen(
    state: TaxUiState,
    onImportPdf: () -> Unit,
    onLoadSample: () -> Unit,
    onUpdateEmployee: (name: String, id: String, pan: String, dob: String) -> Unit,
    onOpenReport: () -> Unit,
    onPrintStatement: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditEmployee by remember { mutableStateOf(false) }
    val summary = state.summary

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Official Employee Banner & IFHRMS Import Card
            item {
                EmployeeHeroCard(
                    state = state,
                    onImportPdf = onImportPdf,
                    onLoadSample = onLoadSample,
                    onEditClick = { showEditEmployee = true }
                )
            }

            // 2. Hero Tax Liability / Balance Card
            item {
                val isPayable = summary.balanceTaxPayable > 0.0
                val isRefund = summary.balanceTaxPayable < 0.0
                val statusLabel = when {
                    isPayable -> "BALANCE TAX PAYABLE"
                    isRefund -> "EXCESS PAID / REFUND DUE"
                    summary.rebate87A > 0.0 -> "NIL TAX (u/s 87A REBATE)"
                    else -> "TAX FULLY SETTLED"
                }
                val accentColor = when {
                    isPayable -> TaxDueCrimson
                    else -> TaxRefundGreen
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = accentColor.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "AY 2027-28 • NEW REGIME",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = formatInr(abs(summary.balanceTaxPayable)),
                            style = MaterialTheme.typography.displaySmall,
                            color = accentColor,
                            modifier = Modifier.testTag("balance_tax_amount")
                        )

                        if (isPayable && summary.projectedMonthsCount > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Suggested Recovery (${summary.projectedMonthsCount} remaining months)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "${formatInr(summary.suggestedMonthlyTotal)} / mo  (IT ${formatInr(summary.suggestedMonthlyIt)} + Cess ${formatInr(summary.suggestedMonthlyCess)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            KpiMetric(
                                label = "ALL-INCLUSIVE GROSS",
                                value = formatInr(summary.totalAllInclusiveDues),
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetric(
                                label = "NET TAXABLE",
                                value = formatInr(summary.netTaxableIncome),
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetric(
                                label = "TOTAL TAX",
                                value = formatInr(summary.totalTaxPayable),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Complete Income & Deductions Ledger
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Gross Income & Deductions",
                            style = MaterialTheme.typography.titleLarge
                        )
                        LedgerRow("12-Month Regular Gross", formatInr(summary.total12MonthRegularGross))
                        if (summary.janToAprDA2PctAmount > 0) {
                            LedgerRow("Jan–Apr 2026 DA Arrear (2%)", formatInr(summary.janToAprDA2PctAmount))
                        }
                        if (summary.julToOctDA3PctAmount > 0) {
                            LedgerRow("Jul–Oct 2026 DA Arrear (3%)", formatInr(summary.julToOctDA3PctAmount))
                        }
                        if (summary.surrenderAmount > 0) {
                            LedgerRow("15-Day EL Surrender (${state.surrenderMonth})", formatInr(summary.surrenderAmount))
                        }
                        if (summary.bonusAmount > 0) {
                            LedgerRow("Pongal / Adhoc Bonus", formatInr(summary.bonusAmount))
                        }
                        if (summary.otherArrearAmount > 0) {
                            LedgerRow("Other Pay Arrears", formatInr(summary.otherArrearAmount))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LedgerRow("Total All-Inclusive Dues", formatInr(summary.totalAllInclusiveDues), bold = true)
                        LedgerRow("Less: Standard Deduction u/s 16(ia)", "- ${formatInr(summary.standardDeduction)}")
                        if (summary.employerNpsDeduction > 0) {
                            LedgerRow("Less: Employer CPS/NPS u/s 80CCD(2)", "- ${formatInr(summary.employerNpsDeduction)}")
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        LedgerRow("Net Taxable Income (u/s 288A)", formatInr(summary.netTaxableIncome), bold = true, highlight = true)
                    }
                }
            }

            // 4. New Tax Regime FY 2026-27 Slab Breakdown
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text(
                            text = "New Regime Slabs (FY 2026-27)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        summary.slabBreakdown.forEach { slab ->
                            if (slab.taxableAmount > 0 || slab.rangeLabel.startsWith("Up to")) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = slab.rangeLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Taxable: ${formatInr(slab.taxableAmount)} @ ${slab.rateLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formatInr(slab.taxAmount),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LedgerRow("Gross Slab Tax", formatInr(summary.grossSlabTax), bold = true)
                        if (summary.rebate87A > 0) {
                            LedgerRow("Less: Rebate u/s 87A (≤ ₹12L)", "- ${formatInr(summary.rebate87A)}")
                        }
                        if (summary.marginalRelief > 0) {
                            LedgerRow("Less: Marginal Relief u/s 87A", "- ${formatInr(summary.marginalRelief)}")
                        }
                        LedgerRow("Add: Health & Education Cess (4%)", formatInr(summary.healthEducationCess))
                        LedgerRow("Total Tax Payable (u/s 288B)", formatInr(summary.totalTaxPayable), bold = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LedgerRow("Actual Salary TDS (IT + Cess)", formatInr(summary.actualItPaid + summary.actualCessPaid))
                        if (summary.plannedFutureIt + summary.plannedFutureCess > 0) {
                            LedgerRow(
                                "Planned TDS (${summary.projectedMonthsCount} projected mos)",
                                formatInr(summary.plannedFutureIt + summary.plannedFutureCess)
                            )
                        }
                        if (summary.surrenderTds + summary.otherArrearTds > 0) {
                            LedgerRow("TDS on Surrender & Arrears", formatInr(summary.surrenderTds + summary.otherArrearTds))
                        }
                        LedgerRow("Total Tax Credited / Planned", formatInr(summary.totalTaxCredited), bold = true, highlight = true)
                    }
                }
            }

            // 5. Quick PDF Statement Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPrintStatement,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("summary_print_statement_btn")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_print_statement))
                    }
                    OutlinedButton(
                        onClick = onOpenReport,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("summary_preview_pdf_btn")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Preview PDF")
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showEditEmployee) {
        EditEmployeeDialog(
            state = state,
            onDismiss = { showEditEmployee = false },
            onSave = { name, id, pan, dob ->
                showEditEmployee = false
                onUpdateEmployee(name, id, pan, dob)
            }
        )
    }
}

@Composable
private fun EmployeeHeroCard(
    state: TaxUiState,
    onImportPdf: () -> Unit,
    onLoadSample: () -> Unit,
    onEditClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A4739),
                        Color(0xFF136854),
                        Color(0xFF1A4B42)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "TN GOVT • FY 2026-27 (AY 2027-28)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF3D598)
                    )
                    Text(
                        text = state.empName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ID: ${state.empId}  •  PAN: ${state.panNo}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                    Text(
                        text = "DOB: ${state.dob}  •  ${state.sourceLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .testTag("edit_employee_button")
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.cd_edit_employee),
                        tint = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onImportPdf,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF6F2E8),
                        contentColor = Color(0xFF0A4739)
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("import_ifhrms_pdf_button")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_import_ifhrms), maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onLoadSample,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("load_sample_pay_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Sample", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun KpiMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun LedgerRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (bold) {
                MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EditEmployeeDialog(
    state: TaxUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(state.empName) }
    var empId by remember { mutableStateOf(state.empId) }
    var pan by remember { mutableStateOf(state.panNo) }
    var dob by remember { mutableStateOf(state.dob) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Employee Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Employee Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = empId,
                    onValueChange = { empId = it },
                    label = { Text("IFHRMS Employee ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pan,
                    onValueChange = { pan = it.uppercase().take(10) },
                    label = { Text("PAN Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = { Text("Date of Birth (DD-MM-YYYY)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, empId, pan, dob) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
