package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pdf.PdfPrintHelper
import com.example.tax.TaxTab
import com.example.ui.screens.AdjustmentsScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.theme.TnTaxProTheme
import com.example.viewmodel.TaxProViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TnTaxProTheme {
                TnGovtTaxProRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TnGovtTaxProRoot(viewModel: TaxProViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = state.activeTab != TaxTab.SUMMARY) {
        viewModel.selectTab(TaxTab.SUMMARY)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Native SAF PDF Picker for IFHRMS Annual Salary Statement PDF
    val pickIfhrmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importIfhrmsPdf(uri)
        }
    }

    // Native SAF Save-As Launcher for Exported Income Tax Statement PDF
    val saveStatementLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportStatementToUri(uri)
        }
    }

    val triggerPrint: () -> Unit = {
        viewModel.regenerateStatementPdf { file ->
            val ok = PdfPrintHelper.printPdf(
                context = context,
                file = file,
                jobTitle = "TN_Tax_FY2026_27_${state.empName.replace(' ', '_')}",
                pageCount = 2
            )
            if (!ok) {
                viewModel.showMessage("Print service is not available on this device.")
            }
        }
    }

    val triggerShare: () -> Unit = {
        viewModel.regenerateStatementPdf { file ->
            val ok = PdfPrintHelper.sharePdf(
                context = context,
                file = file,
                title = "TN Govt Income Tax Statement FY 2026-27"
            )
            if (!ok) {
                viewModel.showMessage("Unable to share PDF statement.")
            }
        }
    }

    val triggerSaveAs: () -> Unit = {
        val cleanName = state.empName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Employee" }
        saveStatementLauncher.launch("TN_Govt_Tax_FY2026_27_${cleanName}.pdf")
    }

    val navItems = listOf(
        Triple(TaxTab.SUMMARY, stringResource(R.string.tab_overview), Pair(Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance)),
        Triple(TaxTab.SCHEDULE, stringResource(R.string.tab_schedule), Pair(Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth)),
        Triple(TaxTab.ADJUSTMENTS, stringResource(R.string.tab_adjustments), Pair(Icons.Filled.Tune, Icons.Outlined.Tune)),
        Triple(TaxTab.REPORT, stringResource(R.string.tab_statement), Pair(Icons.Filled.PictureAsPdf, Icons.Outlined.PictureAsPdf))
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        IconButton(
                            onClick = { pickIfhrmsLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier
                                .testTag("topbar_import_pdf")
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = stringResource(R.string.cd_import_pdf),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = triggerPrint,
                            modifier = Modifier
                                .testTag("topbar_print_pdf")
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Print,
                                contentDescription = stringResource(R.string.cd_print_statement),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = viewModel::resetAll,
                            modifier = Modifier
                                .testTag("topbar_reset")
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.cd_reset_data),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.activeTab) {
                        TaxTab.SUMMARY -> SummaryScreen(
                            state = state,
                            onImportPdf = { pickIfhrmsLauncher.launch(arrayOf("application/pdf")) },
                            onLoadSample = viewModel::loadSampleStatement,
                            onUpdateEmployee = viewModel::updateEmployeeProfile,
                            onOpenReport = { viewModel.selectTab(TaxTab.REPORT) },
                            onPrintStatement = triggerPrint
                        )

                        TaxTab.SCHEDULE -> ScheduleScreen(
                            state = state,
                            onIncrementMonthChanged = viewModel::onIncrementMonthChanged,
                            onApplyScheduledDa = viewModel::applyScheduledDaRatesToProjected,
                            onUpdateMonth = viewModel::updateMonthData
                        )

                        TaxTab.ADJUSTMENTS -> AdjustmentsScreen(
                            state = state,
                            onToggleJanToAprDA = viewModel::toggleJanToAprDA2Pct,
                            onToggleJulToOctDA = viewModel::toggleJulToOctDA3Pct,
                            onToggleSurrender = viewModel::toggleSurrender,
                            onSelectSurrenderMonth = viewModel::updateSurrenderMonth,
                            onUpdateNumeric = viewModel::updateNumericField
                        )

                        TaxTab.REPORT -> ReportScreen(
                            pdfFile = state.generatedPdfFile,
                            pdfVersion = state.generatedPdfVersion,
                            renderPage = viewModel::renderStatementPage,
                            onRefreshPdf = { viewModel.regenerateStatementPdf() },
                            onPrint = triggerPrint,
                            onSaveAs = triggerSaveAs,
                            onShare = triggerShare
                        )
                    }

                    if (state.isBusy) {
                        TaxBusyOverlay(message = state.busyMessage)
                    }
                }
            }
        }
    }
}

@Composable
private fun TaxBusyOverlay(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = message.ifBlank { "Calculating…" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
