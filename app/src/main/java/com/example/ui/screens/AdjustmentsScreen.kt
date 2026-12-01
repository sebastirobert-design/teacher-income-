package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tax.FY_MONTHS
import com.example.tax.TaxUiState
import com.example.tax.formatInr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdjustmentsScreen(
    state: TaxUiState,
    onToggleJanToAprDA: (Boolean) -> Unit,
    onToggleJulToOctDA: (Boolean) -> Unit,
    onToggleSurrender: (Boolean) -> Unit,
    onSelectSurrenderMonth: (String) -> Unit,
    onUpdateNumeric: (
        bonus: String?,
        otherArrear: String?,
        otherArrearTds: String?,
        surrenderTds: String?,
        futureMonthlyIt: String?,
        futureMonthlyCess: String?,
        employerNps: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var surrenderMenuExpanded by remember { mutableStateOf(false) }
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
            // 1. Fixed TN Govt DA Arrear Toggles
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Fixed DA Arrear Estimates (FY 2026-27)",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Jan–Apr 2026 DA Arrear (2%)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "MAR-26 Basic × 2% × 4 mos = ${formatInr(summary.janToAprDA2PctAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = state.includeJanToAprDA2Pct,
                                onCheckedChange = onToggleJanToAprDA,
                                modifier = Modifier.testTag("toggle_jan_apr_da")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Jul–Oct 2026 DA Arrear (3%)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "(JUL+AUG+SEP+OCT Basic) × 3% = ${formatInr(summary.julToOctDA3PctAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = state.includeJulToOctDA3Pct,
                                onCheckedChange = onToggleJulToOctDA,
                                modifier = Modifier.testTag("toggle_jul_oct_da")
                            )
                        }
                    }
                }
            }

            // 2. Earned Leave Surrender (15 Days)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("15-Day Earned Leave Surrender", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = if (state.includeSurrender) {
                                        "(Basic + PP + DA) ÷ 2 = ${formatInr(summary.surrenderAmount)}"
                                    } else {
                                        "Enable if encashing 15 days EL in FY 2026-27"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.includeSurrender,
                                onCheckedChange = onToggleSurrender,
                                modifier = Modifier.testTag("toggle_el_surrender")
                            )
                        }

                        if (state.includeSurrender) {
                            ExposedDropdownMenuBox(
                                expanded = surrenderMenuExpanded,
                                onExpandedChange = { surrenderMenuExpanded = !surrenderMenuExpanded }
                            ) {
                                OutlinedTextField(
                                    value = state.surrenderMonth,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Surrender Bill Month") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = surrenderMenuExpanded)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = surrenderMenuExpanded,
                                    onDismissRequest = { surrenderMenuExpanded = false }
                                ) {
                                    FY_MONTHS.forEach { m ->
                                        DropdownMenuItem(
                                            text = { Text(m) },
                                            onClick = {
                                                surrenderMenuExpanded = false
                                                onSelectSurrenderMonth(m)
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = state.surrenderTdsText,
                                onValueChange = { onUpdateNumeric(null, null, null, it, null, null, null) },
                                label = { Text("TDS Deducted on Surrender Bill (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 3. Bonus & Other Arrears
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Bonus & Other Arrears", style = MaterialTheme.typography.titleLarge)

                        OutlinedTextField(
                            value = state.bonusText,
                            onValueChange = { onUpdateNumeric(it, null, null, null, null, null, null) },
                            label = { Text("Pongal / Adhoc Bonus (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_bonus")
                        )

                        OutlinedTextField(
                            value = state.otherArrearText,
                            onValueChange = { onUpdateNumeric(null, it, null, null, null, null, null) },
                            label = { Text("Other Pay / Selection Grade Arrears (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = state.otherArrearTdsText,
                            onValueChange = { onUpdateNumeric(null, null, it, null, null, null, null) },
                            label = { Text("TDS Deducted on Other Arrears (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 4. Employer NPS & Planned Future Monthly TDS
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Deductions & Future Monthly TDS", style = MaterialTheme.typography.titleLarge)

                        OutlinedTextField(
                            value = state.employerNpsText,
                            onValueChange = { onUpdateNumeric(null, null, null, null, null, null, it) },
                            label = { Text("Employer CPS/NPS u/s 80CCD(2) (₹)") },
                            supportingText = {
                                Text("Allowed under New Regime (up to 14% of Basic + DA for Govt employees)")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_employer_nps")
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Planned Monthly TDS (${summary.projectedMonthsCount} projected months)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = state.futureMonthlyItText,
                                onValueChange = { onUpdateNumeric(null, null, null, null, it, null, null) },
                                label = { Text("Monthly IT (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.futureMonthlyCessText,
                                onValueChange = { onUpdateNumeric(null, null, null, null, null, it, null) },
                                label = { Text("Monthly Cess (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Total Planned Future TDS: ${formatInr(summary.plannedFutureIt + summary.plannedFutureCess)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
