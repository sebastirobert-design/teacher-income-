package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tax.DEFAULT_DA_PCT
import com.example.tax.FY_MONTHS
import com.example.tax.MonthData
import com.example.tax.TaxUiState
import com.example.tax.formatInr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    state: TaxUiState,
    onIncrementMonthChanged: (String) -> Unit,
    onApplyScheduledDa: () -> Unit,
    onUpdateMonth: (index: Int, MonthData) -> Unit,
    modifier: Modifier = Modifier
) {
    var incDropdownExpanded by remember { mutableStateOf(false) }
    var editingMonthIndex by remember { mutableStateOf<Int?>(null) }

    val incOptions = listOf("None") + FY_MONTHS

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Annual 3% Increment & DA Schedule",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        ExposedDropdownMenuBox(
                            expanded = incDropdownExpanded,
                            onExpandedChange = { incDropdownExpanded = !incDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = state.selectedIncrementMonth,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("3% Increment Month (Rounded to next ₹100)") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = incDropdownExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("increment_month_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = incDropdownExpanded,
                                onDismissRequest = { incDropdownExpanded = false }
                            ) {
                                incOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            incDropdownExpanded = false
                                            onIncrementMonthChanged(option)
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onApplyScheduledDa,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_da_schedule_button")
                        ) {
                            Text("Sync Projected Months to DA Schedule (58% / 60% / 63%)")
                        }
                    }
                }
            }

            // 12-Month Totals Strip
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("12-MO GROSS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatInr(state.summary.total12MonthRegularGross),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ACTUAL TDS (IT+CESS)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatInr(state.summary.actualItPaid + state.summary.actualCessPaid),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            itemsIndexed(state.months, key = { _, m -> m.month }) { index, month ->
                val daPct = DEFAULT_DA_PCT[month.month]?.toInt() ?: 60
                MonthPayCard(
                    month = month,
                    scheduledDaPct = daPct,
                    onClick = { editingMonthIndex = index }
                )
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    val editIdx = editingMonthIndex
    if (editIdx != null && editIdx in state.months.indices) {
        EditMonthDialog(
            month = state.months[editIdx],
            onDismiss = { editingMonthIndex = null },
            onSave = { updated ->
                editingMonthIndex = null
                onUpdateMonth(editIdx, updated)
            }
        )
    }
}

@Composable
private fun MonthPayCard(
    month: MonthData,
    scheduledDaPct: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (month.isProjected) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("month_card_${month.month}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = month.month,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (month.isProjected) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = if (month.isProjected) "PROJECTED" else "ACTUAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (month.isProjected) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "DA $scheduledDaPct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = formatInr(month.gross),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit ${month.month}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat("Basic", formatInr(month.basic))
                MiniStat("DA", formatInr(month.da))
                MiniStat("HRA", formatInr(month.hra))
                MiniStat("Med+PP", formatInr(month.med + month.personalPay))
            }

            if (month.arrear > 0 || month.itPaid > 0 || month.cessPaid > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Arrear: ${formatInr(month.arrear)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "IT: ${formatInr(month.itPaid)}  •  Cess: ${formatInr(month.cessPaid)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun EditMonthDialog(
    month: MonthData,
    onDismiss: () -> Unit,
    onSave: (MonthData) -> Unit
) {
    var basic by remember { mutableStateOf(month.basic.toLong().toString()) }
    var pp by remember { mutableStateOf(month.personalPay.toLong().toString()) }
    var da by remember { mutableStateOf(month.da.toLong().toString()) }
    var hra by remember { mutableStateOf(month.hra.toLong().toString()) }
    var med by remember { mutableStateOf(month.med.toLong().toString()) }
    var arrear by remember { mutableStateOf(month.arrear.toLong().toString()) }
    var itPaid by remember { mutableStateOf(month.itPaid.toLong().toString()) }
    var cessPaid by remember { mutableStateOf(month.cessPaid.toLong().toString()) }
    var projected by remember { mutableStateOf(month.isProjected) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${month.month} Pay") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Duty Pay", basic, { basic = it }, Modifier.weight(1f))
                    NumField("Personal Pay", pp, { pp = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("DA", da, { da = it }, Modifier.weight(1f))
                    NumField("HRA", hra, { hra = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Medical", med, { med = it }, Modifier.weight(1f))
                    NumField("DA Arrear", arrear, { arrear = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("IT Paid", itPaid, { itPaid = it }, Modifier.weight(1f))
                    NumField("Cess Paid", cessPaid, { cessPaid = it }, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark as Projected Month", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = projected, onCheckedChange = { projected = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    month.copy(
                        basic = basic.toDoubleOrNull() ?: 0.0,
                        personalPay = pp.toDoubleOrNull() ?: 0.0,
                        da = da.toDoubleOrNull() ?: 0.0,
                        hra = hra.toDoubleOrNull() ?: 0.0,
                        med = med.toDoubleOrNull() ?: 0.0,
                        arrear = arrear.toDoubleOrNull() ?: 0.0,
                        itPaid = itPaid.toDoubleOrNull() ?: 0.0,
                        cessPaid = cessPaid.toDoubleOrNull() ?: 0.0,
                        isProjected = projected
                    )
                )
            }) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun NumField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onChange(raw.filter { it.isDigit() || it == '.' }.take(9)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
