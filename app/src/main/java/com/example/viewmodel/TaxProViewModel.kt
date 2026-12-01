package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tax.DEFAULT_DA_PCT
import com.example.tax.FY_MONTHS
import com.example.tax.IfhrmsPdfService
import com.example.tax.MonthData
import com.example.tax.TaxCalculatorEngine
import com.example.tax.TaxTab
import com.example.tax.TaxUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.round

class TaxProViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(TaxUiState())
    val uiState: StateFlow<TaxUiState> = _uiState.asStateFlow()

    fun selectTab(tab: TaxTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == TaxTab.REPORT) {
            regenerateStatementPdf()
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun importIfhrmsPdf(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "IFHRMS PDF வாசிக்கப்படுகிறது…") }
            try {
                val extractedText = IfhrmsPdfService.extractTextFromPdfUri(getApplication(), uri)
                val parsed = TaxCalculatorEngine.parseIFHRMSText(extractedText)
                updateAndRecalculate { state ->
                    state.copy(
                        empId = parsed.empId ?: state.empId,
                        empName = parsed.empName ?: state.empName,
                        panNo = parsed.panNo ?: state.panNo,
                        dob = parsed.dob ?: state.dob,
                        months = parsed.months,
                        selectedIncrementMonth = parsed.detectedIncrementMonth,
                        includeJanToAprDA2Pct = parsed.includeJanToAprDA2Pct,
                        includeJulToOctDA3Pct = parsed.includeJulToOctDA3Pct,
                        pdfLoaded = true,
                        sourceLabel = "IFHRMS PDF (${parsed.activeMonthsParsed} actual months)",
                        snackbarMessage = if (parsed.activeMonthsParsed > 0) {
                            "IFHRMS PDF loaded: ${parsed.activeMonthsParsed} months parsed, ${12 - parsed.activeMonthsParsed} projected."
                        } else {
                            "PDF opened, but IFHRMS pay rows were not found. You can edit months manually."
                        }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(snackbarMessage = "PDF வாசிப்பதில் பிழை: ${e.message ?: "Invalid PDF"}")
                }
            } finally {
                _uiState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun loadSampleStatement() {
        val sample = TaxCalculatorEngine.buildSampleIfhrmsState()
        _uiState.update {
            sample.copy(
                activeTab = it.activeTab,
                snackbarMessage = "Sample TN Govt FY 2026-27 pay statement loaded."
            )
        }
        if (_uiState.value.activeTab == TaxTab.REPORT) {
            regenerateStatementPdf()
        }
    }

    fun resetAll() {
        _uiState.value = TaxUiState(snackbarMessage = "All tax entries reset.")
    }

    fun updateEmployeeProfile(name: String, id: String, pan: String, dob: String) {
        updateAndRecalculate {
            it.copy(
                empName = name.ifBlank { "Employee Name" },
                empId = id.ifBlank { "Employee ID" },
                panNo = pan.uppercase().ifBlank { "PAN Number" },
                dob = dob.ifBlank { "DOB" }
            )
        }
    }

    fun onIncrementMonthChanged(newIncMonth: String) {
        updateAndRecalculate { state ->
            if (newIncMonth == "None" || state.months.isEmpty()) {
                return@updateAndRecalculate state.copy(selectedIncrementMonth = newIncMonth)
            }
            val incIdx = FY_MONTHS.indexOf(newIncMonth)
            if (incIdx <= 0) {
                return@updateAndRecalculate state.copy(selectedIncrementMonth = newIncMonth)
            }
            val preIncBasic = state.months[incIdx - 1].basic
            if (preIncBasic <= 0.0) {
                return@updateAndRecalculate state.copy(selectedIncrementMonth = newIncMonth)
            }
            val postIncBasic = TaxCalculatorEngine.apply3PctIncrement(preIncBasic)
            val updatedMonths = state.months.mapIndexed { i, m ->
                if (i >= incIdx && (m.isProjected || m.basic == preIncBasic)) {
                    val daRate = DEFAULT_DA_PCT[m.month] ?: 60.0
                    m.copy(
                        basic = postIncBasic,
                        da = round(postIncBasic * (daRate / 100.0))
                    )
                } else {
                    m
                }
            }
            state.copy(
                selectedIncrementMonth = newIncMonth,
                months = updatedMonths,
                snackbarMessage = "3% Increment applied from $newIncMonth (Basic → ₹${postIncBasic.toLong()})"
            )
        }
    }

    fun applyScheduledDaRatesToProjected() {
        updateAndRecalculate { state ->
            val updated = state.months.map { m ->
                if (m.isProjected && m.basic > 0.0) {
                    val rate = DEFAULT_DA_PCT[m.month] ?: 60.0
                    m.copy(da = round(m.basic * (rate / 100.0)))
                } else {
                    m
                }
            }
            state.copy(
                months = updated,
                snackbarMessage = "Applied TN Govt DA schedule (58% / 60% / 63%) to projected months."
            )
        }
    }

    fun updateMonthData(index: Int, updated: MonthData) {
        updateAndRecalculate { state ->
            if (index !in state.months.indices) return@updateAndRecalculate state
            val list = state.months.toMutableList()
            list[index] = updated
            state.copy(months = list, pdfLoaded = true)
        }
    }

    fun toggleJanToAprDA2Pct(enabled: Boolean) {
        updateAndRecalculate { it.copy(includeJanToAprDA2Pct = enabled) }
    }

    fun toggleJulToOctDA3Pct(enabled: Boolean) {
        updateAndRecalculate { it.copy(includeJulToOctDA3Pct = enabled) }
    }

    fun toggleSurrender(enabled: Boolean) {
        updateAndRecalculate { it.copy(includeSurrender = enabled) }
    }

    fun updateSurrenderMonth(month: String) {
        updateAndRecalculate { it.copy(surrenderMonth = month) }
    }

    fun updateNumericField(
        bonus: String? = null,
        otherArrear: String? = null,
        otherArrearTds: String? = null,
        surrenderTds: String? = null,
        futureMonthlyIt: String? = null,
        futureMonthlyCess: String? = null,
        employerNps: String? = null
    ) {
        fun clean(raw: String): String = raw.filter { it.isDigit() || it == '.' }.take(10)
        updateAndRecalculate { s ->
            s.copy(
                bonusText = bonus?.let(::clean) ?: s.bonusText,
                otherArrearText = otherArrear?.let(::clean) ?: s.otherArrearText,
                otherArrearTdsText = otherArrearTds?.let(::clean) ?: s.otherArrearTdsText,
                surrenderTdsText = surrenderTds?.let(::clean) ?: s.surrenderTdsText,
                futureMonthlyItText = futureMonthlyIt?.let(::clean) ?: s.futureMonthlyItText,
                futureMonthlyCessText = futureMonthlyCess?.let(::clean) ?: s.futureMonthlyCessText,
                employerNpsText = employerNps?.let(::clean) ?: s.employerNpsText
            )
        }
    }

    fun regenerateStatementPdf(onReady: ((File) -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Generating Income Tax PDF Statement…") }
            try {
                val file = IfhrmsPdfService.generateTaxStatementPdf(getApplication(), _uiState.value)
                _uiState.update {
                    it.copy(
                        generatedPdfFile = file,
                        generatedPdfVersion = System.currentTimeMillis()
                    )
                }
                onReady?.invoke(file)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(snackbarMessage = "PDF உருவாக்குவதில் பிழை: ${e.message ?: "Error"}")
                }
            } finally {
                _uiState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun exportStatementToUri(destUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Saving PDF Statement…") }
            try {
                val file = IfhrmsPdfService.generateTaxStatementPdf(getApplication(), _uiState.value)
                IfhrmsPdfService.exportPdfToUri(getApplication(), file, destUri)
                _uiState.update {
                    it.copy(
                        generatedPdfFile = file,
                        generatedPdfVersion = System.currentTimeMillis(),
                        snackbarMessage = "Tax Statement PDF saved to device."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(snackbarMessage = e.message ?: "Failed to save PDF.")
                }
            } finally {
                _uiState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    suspend fun renderStatementPage(file: File, pageIndex: Int, widthPx: Int): Bitmap? {
        return IfhrmsPdfService.renderPdfPageBitmap(file, pageIndex, widthPx)
    }

    private fun updateAndRecalculate(transform: (TaxUiState) -> TaxUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            updated.copy(summary = TaxCalculatorEngine.calculate(updated))
        }
    }
}
