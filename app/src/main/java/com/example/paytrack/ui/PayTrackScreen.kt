package com.example.paytrack.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.paytrack.R
import com.example.paytrack.data.PayCycleDateHelper
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import java.util.Calendar

@Composable
fun PayTrackScreen(
    viewModel: PayslipViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val payslips by viewModel.payslips.collectAsStateWithLifecycle()
    val attendanceDays by viewModel.attendanceDays.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val categorySuggestionState by viewModel.categorySuggestionState.collectAsStateWithLifecycle()
    val reclassifyingTxId by viewModel.reclassifyingTxId.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val bdHolidays by viewModel.bdHolidays.collectAsStateWithLifecycle()
    val autoSyncBdHolidays by viewModel.autoSyncBdHolidays.collectAsStateWithLifecycle()
    val holidaySyncStatus by viewModel.holidaySyncStatus.collectAsStateWithLifecycle()
    val cloudConfigState by viewModel.cloudConfigState.collectAsStateWithLifecycle()
    val cloudPayslipsState by viewModel.cloudPayslipsState.collectAsStateWithLifecycle()
    val cloudAttendanceState by viewModel.cloudAttendanceState.collectAsStateWithLifecycle()
    val cloudTransactionsState by viewModel.cloudTransactionsState.collectAsStateWithLifecycle()
    val backupStatusMessage by viewModel.backupStatusMessage.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddPayslipDialog by remember { mutableStateOf(false) }
    var showAddTransactionDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Automatically check GitHub Releases whenever user enters the app with internet connection
    LaunchedEffect(config.githubRepo, config.autoCheckUpdates) {
        if (config.autoCheckUpdates) {
            viewModel.checkForGitHubUpdate(context = context, userInitiated = false)
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            when (selectedTab) {
                0 -> ExtendedFloatingActionButton(
                    onClick = { showAddPayslipDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Log Payslip") },
                    text = { Text("Log Payslip") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_log_payslip")
                )
                1 -> ExtendedFloatingActionButton(
                    onClick = { showAddTransactionDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add Expense") },
                    text = { Text("Add Expense") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_transaction")
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Dashboard,
                            contentDescription = stringResource(R.string.nav_dashboard)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_dashboard)) },
                    modifier = Modifier.testTag("nav_tab_dashboard")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = stringResource(R.string.nav_spending)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_spending)) },
                    modifier = Modifier.testTag("nav_tab_spending")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.nav_calendar)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_calendar)) },
                    modifier = Modifier.testTag("nav_tab_calendar")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.nav_config)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_config)) },
                    modifier = Modifier.testTag("nav_tab_config")
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = stringResource(R.string.nav_backup)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_backup)) },
                    modifier = Modifier.testTag("nav_tab_backup")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            EmployeeHeaderBanner(
                config = config,
                payslips = payslips,
                onOpenConfig = { selectedTab = 3 }
            )

            when (selectedTab) {
                0 -> DashboardTab(
                    config = config,
                    payslips = payslips,
                    onDeletePayslip = { id -> viewModel.deletePayslip(id) },
                    onOpenCalendar = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )
                1 -> TransactionsTab(
                    config = config,
                    transactions = transactions,
                    reclassifyingTxId = reclassifyingTxId,
                    onRequestAddTransaction = { showAddTransactionDialog = true },
                    onAutoCategorizeExisting = { tx -> viewModel.autoCategorizeTransaction(tx) },
                    onChangeCategory = { tx, newCat -> viewModel.updateTransactionCategory(tx, newCat) },
                    onDeleteTransaction = { id -> viewModel.deleteTransaction(id) },
                    modifier = Modifier.weight(1f)
                )
                2 -> CalendarTab(
                    config = config,
                    attendanceDays = attendanceDays,
                    bdHolidays = bdHolidays,
                    autoSyncBdHolidays = autoSyncBdHolidays,
                    holidaySyncStatus = holidaySyncStatus,
                    onEnsureYearHolidaysSynced = { year -> viewModel.ensureHolidaysSyncedForYear(year) },
                    onSaveDay = { day -> viewModel.saveAttendanceDay(day) },
                    onSaveCycleAsPayslip = { cycle, breakdown, work, abs, late, off, hol, coff, ot ->
                        viewModel.saveCycleAsPayslip(
                            cycle = cycle,
                            breakdown = breakdown,
                            workingDays = work,
                            absentDays = abs,
                            lateDays = late,
                            weeklyOffDays = off,
                            holidayDays = hol,
                            cOffDays = coff,
                            otHours = ot
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                3 -> ConfigTab(
                    config = config,
                    autoSyncBdHolidays = autoSyncBdHolidays,
                    holidaySyncStatus = holidaySyncStatus,
                    updateState = updateState,
                    onToggleAutoSyncBdHolidays = { enabled -> viewModel.setAutoSyncBdHolidays(enabled) },
                    onForceSyncHolidays = {
                        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                        viewModel.ensureHolidaysSyncedForYear(currentYear, forceRefresh = true)
                    },
                    onCheckForUpdateNow = { repoSlug ->
                        viewModel.checkForGitHubUpdate(
                            context = context,
                            userInitiated = true,
                            overrideRepo = repoSlug
                        )
                    },
                    onOpenUpdateDialog = { viewModel.reopenUpdateDialog() },
                    onSaveConfig = { updated -> viewModel.saveConfig(updated) },
                    onApplyPreset = { preset -> viewModel.applyPreset(preset) },
                    onClearAllRecords = { viewModel.clearAllLocalRecords() },
                    modifier = Modifier.weight(1f)
                )
                4 -> BackupRestoreTab(
                    config = config,
                    localPayslipCount = payslips.size,
                    localAttendanceCount = attendanceDays.size,
                    localTransactionCount = transactions.size,
                    cloudConfigState = cloudConfigState,
                    cloudPayslipsState = cloudPayslipsState,
                    cloudAttendanceState = cloudAttendanceState,
                    cloudTransactionsState = cloudTransactionsState,
                    backupStatusMessage = backupStatusMessage,
                    onBackupNow = { viewModel.backupToCloud() },
                    onRestoreNow = { viewModel.restoreFromCloud() },
                    onSignedOut = onSignedOut,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showAddPayslipDialog) {
        LogPayslipDialog(
            config = config,
            onDismiss = { showAddPayslipDialog = false },
            onSave = { year, month1Based, slipNo, workDays, absDays, lateDays, offDays, holDays, cOffDays, otHrs, note ->
                viewModel.addOrUpdateMonthlyPayslip(
                    year = year,
                    month1Based = month1Based,
                    slipNumber = slipNo,
                    workingDays = workDays,
                    absentDays = absDays,
                    lateDays = lateDays,
                    weeklyOffDays = offDays,
                    holidayDays = holDays,
                    cOffDays = cOffDays,
                    otHours = otHrs,
                    note = note
                )
                showAddPayslipDialog = false
            }
        )
    }

    if (showAddTransactionDialog) {
        AddTransactionDialog(
            currencySymbol = config.currencySymbol,
            suggestionState = categorySuggestionState,
            onSuggestCategory = { merchant, amount ->
                viewModel.suggestCategoryForMerchant(merchant, amount)
            },
            onClearSuggestion = { viewModel.clearCategorySuggestion() },
            onDismiss = { showAddTransactionDialog = false },
            onSave = { merchant, amount, category, dateKey, suggestedByAi, aiConfidence, note ->
                viewModel.addTransaction(
                    merchant = merchant,
                    amount = amount,
                    category = category,
                    dateKey = dateKey,
                    suggestedByAi = suggestedByAi,
                    aiConfidence = aiConfidence,
                    note = note
                )
                showAddTransactionDialog = false
            }
        )
    }

    if (showUpdateDialog) {
        UpdateAvailableDialog(
            updateState = updateState,
            onDownloadAndInstall = { release ->
                viewModel.startApkDownloadAndInstall(context, release)
            },
            onInstallDownloadedApk = {
                viewModel.triggerPendingApkInstall(context)
            },
            onRetryCheck = {
                viewModel.checkForGitHubUpdate(context = context, userInitiated = true)
            },
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }
}

@Composable
private fun EmployeeHeaderBanner(
    config: PayrollConfigEntity,
    payslips: List<PayslipEntity>,
    onOpenConfig: () -> Unit
) {
    val totalNetAllMonths = payslips.sumOf { it.printedNetPayable }
    val totalOtHours = payslips.sumOf { it.otHours }
    val symbol = config.currencySymbol
    val profileSubtitle = listOfNotNull(
        config.employeeName.takeIf { it.isNotBlank() },
        config.employeeId.takeIf { it.isNotBlank() }?.let { "ID: $it" },
        config.designation.takeIf { it.isNotBlank() }
    ).joinToString(" • ").ifBlank { "Tap Config to set up your profile & salary" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable { onOpenConfig() }
            .padding(16.dp)
            .testTag("employee_header_banner")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = config.companyName.ifBlank { "PayTrack Workspace" },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (config.cycleStartDay == 1) "1st–End Cycle" else "${config.cycleStartDay}th–${config.cycleStartDay - 1}th Cycle",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = profileSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Fixed Gross",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                    )
                    Text(
                        text = PayrollCalculator.formatCurrency(config.fixedGross, symbol),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column {
                    Text(
                        text = "OT Rate",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                    )
                    Text(
                        text = "${PayrollCalculator.formatCurrency(config.effectiveOtRate, symbol)}/hr",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${payslips.size} Mo Net (${trimZero(totalOtHours)}h)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                    )
                    Text(
                        text = PayrollCalculator.formatCurrency(totalNetAllMonths, symbol),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardTab(
    config: PayrollConfigEntity,
    payslips: List<PayslipEntity>,
    onDeletePayslip: (Int) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedSlipOrder by rememberSaveable { mutableIntStateOf(-1) }
    var slipToDelete by remember { mutableStateOf<PayslipEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("dashboard_lazy_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SalaryTrendLineChartCard(
                payslips = payslips,
                currencySymbol = config.currencySymbol
            )
        }

        if (payslips.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "No payslips",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No Monthly Payslips Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap '+ Log Payslip' below or track daily attendance on the Calendar tab and save your pay cycle directly here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = onOpenCalendar) {
                            Text("Open Calendar")
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monthly Payslip Ledger",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${payslips.size} record${if (payslips.size == 1) "" else "s"}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(payslips, key = { "${it.id}_${it.monthOrder}" }) { slip ->
                val isExpanded = expandedSlipOrder == slip.monthOrder
                PayslipItemCard(
                    slip = slip,
                    currencySymbol = config.currencySymbol,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedSlipOrder = if (isExpanded) -1 else slip.monthOrder
                    },
                    onRequestDelete = { slipToDelete = slip }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }

    slipToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { slipToDelete = null },
            title = { Text("Remove ${target.monthTitleEn}?") },
            text = { Text("Delete payslip ${target.slipNumber} from your local ledger?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePayslip(target.id)
                        slipToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { slipToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PayslipItemCard(
    slip: PayslipEntity,
    currencySymbol: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val fixedGross = PayrollCalculator.round2(
        slip.basicSalary + slip.houseRent + slip.medicalAllowance + slip.otherAllowance
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleExpand() }
            .testTag("payslip_card_${slip.monthOrder}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = slip.monthTitleEn,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (slip.totalDeductions > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "-${PayrollCalculator.formatCurrency(slip.totalDeductions, currencySymbol)}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${slip.slipNumber} • ${slip.periodStart} to ${slip.periodEnd} (${slip.cycleCalendarDays}d)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = PayrollCalculator.formatCurrency(slip.printedNetPayable, currencySymbol),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Net Pay",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatPill("Work", "${trimZero(slip.workingDays)}d")
                StatPill("Payable", "${trimZero(slip.payableDays)}d")
                StatPill("OT", "${trimZero(slip.otHours)}h")
                StatPill("Off/Hol", "${trimZero(slip.fridayDays + slip.holidayDays)}d")
                StatPill("Absent", "${trimZero(slip.basicAbsentDays)}d")
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Earnings & Deductions Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onRequestDelete,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Payslip",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SlipRow("Basic Salary", PayrollCalculator.formatCurrency(slip.basicSalary, currencySymbol))
                    if (slip.houseRent > 0) {
                        SlipRow("House Rent Allowance", PayrollCalculator.formatCurrency(slip.houseRent, currencySymbol))
                    }
                    if (slip.medicalAllowance > 0) {
                        SlipRow("Medical Allowance", PayrollCalculator.formatCurrency(slip.medicalAllowance, currencySymbol))
                    }
                    if (slip.otherAllowance > 0) {
                        SlipRow("Other Fixed Allowance", PayrollCalculator.formatCurrency(slip.otherAllowance, currencySymbol))
                    }
                    if (slip.attendanceBonus > 0) {
                        SlipRow("Attendance Bonus", PayrollCalculator.formatCurrency(slip.attendanceBonus, currencySymbol))
                    }
                    if (slip.printedOvertimeAmount > 0 || slip.otHours > 0) {
                        SlipRow(
                            "Overtime (${trimZero(slip.otHours)}h × ${PayrollCalculator.formatCurrency(slip.otRate, currencySymbol)})",
                            PayrollCalculator.formatCurrency(slip.printedOvertimeAmount, currencySymbol)
                        )
                    }
                    if (slip.printedTransportAllowance > 0) {
                        SlipRow("Transport Allowance", PayrollCalculator.formatCurrency(slip.printedTransportAllowance, currencySymbol))
                    }
                    if (slip.printedFoodAllowance > 0) {
                        SlipRow("Food / Meal Allowance", PayrollCalculator.formatCurrency(slip.printedFoodAllowance, currencySymbol))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    SlipRow(
                        label = "Total Gross Earnings",
                        value = PayrollCalculator.formatCurrency(slip.printedGrossEarnings, currencySymbol),
                        bold = true
                    )
                    if (slip.printedAbsentDeduction > 0 || slip.basicAbsentDays > 0) {
                        val formulaText = PayrollCalculator.absentFormulaLabel(
                            basicSalary = slip.basicSalary,
                            fixedGross = fixedGross,
                            cycleCalendarDays = slip.cycleCalendarDays,
                            absentDays = slip.basicAbsentDays,
                            absentRule = slip.absentRule,
                            symbol = currencySymbol
                        )
                        SlipRow(
                            label = "Absent Deduction ($formulaText)",
                            value = "-${PayrollCalculator.formatCurrency(slip.printedAbsentDeduction, currencySymbol)}",
                            highlightError = slip.printedAbsentDeduction > 0
                        )
                    }
                    if (slip.taxDeduction > 0) {
                        SlipRow(
                            label = "Tax / Provident Fund",
                            value = "-${PayrollCalculator.formatCurrency(slip.taxDeduction, currencySymbol)}",
                            highlightError = true
                        )
                    }
                    if (slip.fixedDeduction > 0) {
                        SlipRow(
                            label = "Fixed Deductions",
                            value = "-${PayrollCalculator.formatCurrency(slip.fixedDeduction, currencySymbol)}",
                            highlightError = true
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    SlipRow(
                        label = "Net Payable",
                        value = PayrollCalculator.formatCurrency(slip.printedNetPayable, currencySymbol),
                        bold = true
                    )
                }
            }
        }
    }
}

@Composable
private fun LogPayslipDialog(
    config: PayrollConfigEntity,
    onDismiss: () -> Unit,
    onSave: (
        year: Int,
        month1Based: Int,
        slipNo: String,
        workDays: Double,
        absDays: Double,
        lateDays: Double,
        offDays: Double,
        holDays: Double,
        cOffDays: Double,
        otHrs: Double,
        note: String
    ) -> Unit
) {
    val (defaultYear, defaultMonth) = remember(config.cycleStartDay) {
        PayCycleDateHelper.currentCycleForToday(config.cycleStartDay)
    }
    var yearText by remember { mutableStateOf(defaultYear.toString()) }
    var monthText by remember { mutableStateOf(defaultMonth.toString()) }
    var slipNumber by remember { mutableStateOf("PAY/${defaultYear * 100 + defaultMonth}") }
    var workDaysText by remember { mutableStateOf("25") }
    var absentDaysText by remember { mutableStateOf("0") }
    var offDaysText by remember { mutableStateOf("4") }
    var holidayDaysText by remember { mutableStateOf("1") }
    var cOffDaysText by remember { mutableStateOf("0") }
    var otHoursText by remember { mutableStateOf("0") }
    var noteText by remember { mutableStateOf("") }

    val parsedYear = (yearText.toIntOrNull() ?: defaultYear).coerceIn(2020, 2040)
    val parsedMonth = (monthText.toIntOrNull() ?: defaultMonth).coerceIn(1, 12)
    val cycle = remember(parsedYear, parsedMonth, config.cycleStartDay) {
        PayCycleDateHelper.generateCycle(parsedYear, parsedMonth, config.cycleStartDay)
    }
    val preview = PayrollCalculator.calculateCyclePayroll(
        config = config,
        cycleCalendarDays = cycle.dates.size,
        workingDays = workDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        absentDays = absentDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        lateDays = 0.0,
        otHours = otHoursText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Log Monthly Payslip", fontWeight = FontWeight.Bold)
                Text(
                    text = "${cycle.monthTitle} (${cycle.periodStart} – ${cycle.periodEnd}, ${cycle.dates.size}d)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Year") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthText,
                        onValueChange = { monthText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Month (1–12)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = slipNumber,
                    onValueChange = { slipNumber = it },
                    label = { Text("Slip Reference No.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = workDaysText,
                        onValueChange = { workDaysText = it },
                        label = { Text("Work Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = absentDaysText,
                        onValueChange = { absentDaysText = it },
                        label = { Text("Absent Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = otHoursText,
                        onValueChange = { otHoursText = it },
                        label = { Text("OT Hours") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = offDaysText,
                        onValueChange = { offDaysText = it },
                        label = { Text("Off Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = holidayDaysText,
                        onValueChange = { holidayDaysText = it },
                        label = { Text("Holidays") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cOffDaysText,
                        onValueChange = { cOffDaysText = it },
                        label = { Text("C-Off") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Optional Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SlipRow(
                            "Gross Earnings",
                            PayrollCalculator.formatCurrency(preview.grossEarnings, config.currencySymbol)
                        )
                        SlipRow(
                            "Deductions",
                            "-${PayrollCalculator.formatCurrency(preview.totalDeductions, config.currencySymbol)}",
                            highlightError = preview.totalDeductions > 0
                        )
                        SlipRow(
                            "Net Payable",
                            PayrollCalculator.formatCurrency(preview.netPayable, config.currencySymbol),
                            bold = true
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        parsedYear,
                        parsedMonth,
                        slipNumber.trim(),
                        workDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        absentDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        0.0,
                        offDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        holidayDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        cOffDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        otHoursText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        noteText.trim()
                    )
                },
                modifier = Modifier.testTag("dialog_save_payslip_button")
            ) {
                Text("Save Payslip")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun trimZero(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SlipRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlightError: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold || highlightError) FontWeight.Bold else FontWeight.Medium,
            color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
