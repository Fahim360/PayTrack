package com.example.paytrack.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.AttendanceDayEntity
import com.example.paytrack.data.BiometricAvailability
import com.example.paytrack.data.CompanyDirectoryHelper
import com.example.paytrack.data.CompanyProfile
import com.example.paytrack.data.CompanyRequestStatus
import com.example.paytrack.data.CyclePayrollBreakdown
import com.example.paytrack.data.GovtHoliday
import com.example.paytrack.data.MonthlyAdjustmentEntity
import com.example.paytrack.data.PayCycleDateHelper
import com.example.paytrack.data.PayCycleInfo
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.data.SalaryRevisionEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay
import java.util.Calendar

private data class LiveOverviewSnapshot(
    val cycle: PayCycleInfo,
    val effectiveConfig: PayrollConfigEntity,
    val adjustment: MonthlyAdjustmentEntity?,
    val breakdown: CyclePayrollBreakdown,
    val stats: LiveCycleAttendanceStats,
    val hasSavedPayslip: Boolean,
    val isUnconfigured: Boolean
)

@Composable
fun PayTrackScreen(
    viewModel: PayslipViewModel,
    isSignedIn: Boolean,
    lang: AppLanguage,
    onToggleLanguage: () -> Unit,
    privacyHidden: Boolean,
    onTogglePrivacyHidden: () -> Unit,
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    biometricLockEnabled: Boolean,
    biometricAvailability: BiometricAvailability,
    onToggleBiometricLock: (Boolean) -> Unit,
    onOpenBiometricSettings: () -> Unit,
    onLockNow: () -> Unit,
    onAuthSuccess: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val payslips by viewModel.payslips.collectAsStateWithLifecycle()
    val attendanceDays by viewModel.attendanceDays.collectAsStateWithLifecycle()
    val salaryRevisions by viewModel.salaryRevisions.collectAsStateWithLifecycle()
    val monthlyAdjustments by viewModel.monthlyAdjustments.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val syncUiState by viewModel.syncUiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val bdHolidays by viewModel.bdHolidays.collectAsStateWithLifecycle()
    val autoSyncBdHolidays by viewModel.autoSyncBdHolidays.collectAsStateWithLifecycle()
    val holidaySyncStatus by viewModel.holidaySyncStatus.collectAsStateWithLifecycle()
    val cloudConfigState by viewModel.cloudConfigState.collectAsStateWithLifecycle()
    val cloudPayslipsState by viewModel.cloudPayslipsState.collectAsStateWithLifecycle()
    val cloudAttendanceState by viewModel.cloudAttendanceState.collectAsStateWithLifecycle()
    val cloudRevisionsState by viewModel.cloudSalaryRevisionsState.collectAsStateWithLifecycle()
    val backupStatusMessage by viewModel.backupStatusMessage.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val companies by viewModel.companies.collectAsStateWithLifecycle()
    val companyRequests by viewModel.companyRequests.collectAsStateWithLifecycle()
    val companiesLoading by viewModel.companiesLoading.collectAsStateWithLifecycle()
    val linkedCompany by viewModel.linkedCompany.collectAsStateWithLifecycle()
    val needsOnboarding by viewModel.needsOnboarding.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddPayslipDialog by remember { mutableStateOf(false) }
    var showCompanyPicker by remember { mutableStateOf(false) }
    var showRequestCompany by remember { mutableStateOf(false) }
    var calendarNavYear by remember { mutableStateOf<Int?>(null) }
    var calendarNavMonth by remember { mutableStateOf<Int?>(null) }
    var calendarNavSeq by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val pendingRequestCount = remember(companyRequests) {
        companyRequests.count { it.status == CompanyRequestStatus.PENDING }
    }

    LaunchedEffect(isAdmin) {
        if (!isAdmin && selectedTab == 4) {
            selectedTab = 0
        }
    }

    // Defer GitHub Release check by 2.5s so app cold-start & offline launch stay instant
    LaunchedEffect(config.autoCheckUpdates) {
        if (config.autoCheckUpdates) {
            delay(2500L)
            viewModel.checkForGitHubUpdate(context = context, userInitiated = false)
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearSnackbar()
        }
    }

    if (needsOnboarding) {
        OnboardingGateScreen(
            config = config,
            companies = companies,
            companyRequests = companyRequests,
            companiesLoading = companiesLoading,
            lang = lang,
            isDarkTheme = isDarkTheme,
            onToggleLanguage = onToggleLanguage,
            onToggleDarkTheme = onToggleDarkTheme,
            onCompleteRegistration = { payload -> viewModel.completeOnboarding(payload) },
            onSignedOut = onSignedOut
        )
        return
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    fun t(key: String) = PayTrackI18n.tr(lang, key)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                            contentDescription = t("nav.overview")
                        )
                    },
                    label = { Text(t("nav.overview"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_tab_dashboard")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = t("nav.calendar")
                        )
                    },
                    label = { Text(t("nav.calendar"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_tab_calendar")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = t("nav.config")
                        )
                    },
                    label = { Text(t("nav.config"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_tab_config")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = t("nav.cloud")
                        )
                    },
                    label = { Text(t("nav.cloud"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_tab_backup")
                )
                if (isAdmin) {
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = {
                            if (pendingRequestCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(pendingRequestCount.toString())
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = t("nav.admin")
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = t("nav.admin")
                                )
                            }
                        },
                        label = { Text(t("nav.admin"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("nav_tab_admin")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            SimpleTopHeader(
                syncUiState = syncUiState,
                lang = lang,
                privacyHidden = privacyHidden,
                isDarkTheme = isDarkTheme,
                biometricLockEnabled = biometricLockEnabled,
                onTapBrand = { selectedTab = 0 },
                onTapSyncStatus = { selectedTab = 3 },
                onTogglePrivacyHidden = onTogglePrivacyHidden,
                onToggleLanguage = onToggleLanguage,
                onToggleDarkTheme = onToggleDarkTheme,
                onLockNow = onLockNow
            )

            if (!isOnline) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_mode_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = t("sync.offline"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = t("offline.banner"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> OverviewHomeTab(
                    config = config,
                    linkedCompany = linkedCompany,
                    payslips = payslips,
                    attendanceDays = attendanceDays,
                    salaryRevisions = salaryRevisions,
                    monthlyAdjustments = monthlyAdjustments,
                    bdHolidays = bdHolidays,
                    autoSyncBdHolidays = autoSyncBdHolidays,
                    lang = lang,
                    privacyHidden = privacyHidden,
                    onOpenCompanyPicker = { showCompanyPicker = true },
                    onSaveConfig = { updated -> viewModel.saveConfig(updated) },
                    onApplyPreset = { preset -> viewModel.applyPreset(preset) },
                    onQuickSaveToday = { day -> viewModel.saveAttendanceDay(day, silent = true) },
                    onSaveMonthlyAdjustment = { mOrder, bAmt, bLbl, aAmt, aLbl ->
                        viewModel.saveMonthlyAdjustment(mOrder, bAmt, bLbl, aAmt, aLbl)
                    },
                    onClearMonthlyAdjustment = { mOrder -> viewModel.clearMonthlyAdjustment(mOrder) },
                    onOpenCalendar = { selectedTab = 1 },
                    onOpenMonthInCalendar = { y, m ->
                        calendarNavYear = y
                        calendarNavMonth = m
                        calendarNavSeq++
                        selectedTab = 1
                    },
                    onOpenConfig = { selectedTab = 2 },
                    onOpenLogPayslip = { showAddPayslipDialog = true },
                    onDeletePayslip = { id -> viewModel.deletePayslip(id) },
                    modifier = Modifier.weight(1f)
                )
                1 -> CalendarTab(
                    config = config,
                    salaryRevisions = salaryRevisions,
                    attendanceDays = attendanceDays,
                    payslips = payslips,
                    monthlyAdjustments = monthlyAdjustments,
                    bdHolidays = bdHolidays,
                    autoSyncBdHolidays = autoSyncBdHolidays,
                    holidaySyncStatus = holidaySyncStatus,
                    lang = lang,
                    privacyHidden = privacyHidden,
                    navYear = calendarNavYear,
                    navMonth = calendarNavMonth,
                    navSeq = calendarNavSeq,
                    onEnsureYearHolidaysSynced = { year -> viewModel.ensureHolidaysSyncedForYear(year) },
                    onSaveDay = { day -> viewModel.saveAttendanceDay(day) },
                    onBatchSaveDays = { days -> viewModel.batchSaveAttendanceDays(days) },
                    onSaveMonthlyAdjustment = { mOrder, bAmt, bLbl, aAmt, aLbl ->
                        viewModel.saveMonthlyAdjustment(mOrder, bAmt, bLbl, aAmt, aLbl)
                    },
                    onClearMonthlyAdjustment = { mOrder -> viewModel.clearMonthlyAdjustment(mOrder) },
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
                2 -> ConfigTab(
                    config = config,
                    linkedCompany = linkedCompany,
                    onOpenCompanyPicker = { showCompanyPicker = true },
                    onOpenRequestCompany = { showRequestCompany = true },
                    salaryRevisions = salaryRevisions,
                    biometricLockEnabled = biometricLockEnabled,
                    biometricAvailability = biometricAvailability,
                    onToggleBiometricLock = onToggleBiometricLock,
                    onOpenBiometricSettings = onOpenBiometricSettings,
                    autoSyncBdHolidays = autoSyncBdHolidays,
                    holidaySyncStatus = holidaySyncStatus,
                    onToggleAutoSyncBdHolidays = { enabled -> viewModel.setAutoSyncBdHolidays(enabled) },
                    onForceSyncHolidays = {
                        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                        viewModel.ensureHolidaysSyncedForYear(currentYear, forceRefresh = true)
                    },
                    onSaveConfig = { updated -> viewModel.saveConfig(updated) },
                    onScheduleSalaryChange = { y, m, basic, rent, med, other, otDiv, customOt, trans, food, note ->
                        viewModel.scheduleSalaryChange(
                            year = y,
                            month1Based = m,
                            basicSalary = basic,
                            houseRent = rent,
                            medicalAllowance = med,
                            otherFixedAllowance = other,
                            otDivisor = otDiv,
                            customOtRate = customOt,
                            transportRate = trans,
                            foodRate = food,
                            note = note
                        )
                    },
                    onDeleteSalaryRevision = { monthOrder -> viewModel.deleteSalaryRevision(monthOrder) },
                    onApplyPreset = { preset -> viewModel.applyPreset(preset) },
                    onClearAllRecords = { viewModel.clearAllLocalRecords() },
                    lang = lang,
                    modifier = Modifier.weight(1f)
                )
                3 -> BackupRestoreTab(
                    config = config,
                    isSignedIn = isSignedIn,
                    syncUiState = syncUiState,
                    localPayslipCount = payslips.size,
                    localAttendanceCount = attendanceDays.size,
                    localRevisionCount = salaryRevisions.size,
                    cloudConfigState = cloudConfigState,
                    cloudPayslipsState = cloudPayslipsState,
                    cloudAttendanceState = cloudAttendanceState,
                    cloudRevisionsState = cloudRevisionsState,
                    backupStatusMessage = backupStatusMessage,
                    updateState = updateState,
                    autoCheckUpdates = config.autoCheckUpdates,
                    onToggleAutoCheckUpdates = { enabled -> viewModel.setAutoCheckUpdates(enabled) },
                    onCheckForUpdateNow = {
                        viewModel.checkForGitHubUpdate(
                            context = context,
                            userInitiated = true
                        )
                    },
                    onOpenUpdateDialog = { viewModel.reopenUpdateDialog() },
                    onExportJson = { viewModel.buildExportBackupJson() },
                    onImportJson = { jsonText -> viewModel.importBackupJson(jsonText) },
                    onAuthSuccess = onAuthSuccess,
                    onBackupNow = { viewModel.backupToCloud() },
                    onRestoreNow = { viewModel.restoreFromCloud() },
                    onSignedOut = onSignedOut,
                    lang = lang,
                    modifier = Modifier.weight(1f)
                )
                4 -> if (isAdmin) {
                    AdminTab(
                        companies = companies,
                        companyRequests = companyRequests,
                        companiesLoading = companiesLoading,
                        lang = lang,
                        onRefresh = { viewModel.refreshCompaniesAndRequests() },
                        onSaveCompany = { draft, reqId, onDone ->
                            viewModel.adminSaveCompany(draft, reqId, onDone)
                        },
                        onToggleCompanyActive = { co -> viewModel.adminToggleCompanyActive(co) },
                        onDeclineRequest = { reqId -> viewModel.adminDeclineCompanyRequest(reqId) },
                        onDeleteRequest = { reqId -> viewModel.adminDeleteCompanyRequest(reqId) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showAddPayslipDialog) {
        LogPayslipDialog(
            config = config,
            salaryRevisions = salaryRevisions,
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

    if (showCompanyPicker) {
        CompanyPickerModal(
            companies = companies,
            companyRequests = companyRequests,
            currentCompanyId = config.companyId,
            currentCustomName = config.companyName,
            currentCycleStartDay = config.cycleStartDay,
            currentWeeklyOffDay = config.weeklyOffDay,
            lang = lang,
            onSelectCompany = { co -> viewModel.selectListedCompany(co) },
            onSelectCustomMode = { name, cycleStart, offDay, submitReq, note ->
                viewModel.switchToCustomCompanyMode(
                    customCompanyName = name,
                    suggestedCycleStartDay = cycleStart,
                    suggestedWeeklyOffDay = offDay,
                    submitRequest = submitReq,
                    requestNote = note
                )
            },
            onDismiss = { showCompanyPicker = false }
        )
    }

    if (showRequestCompany) {
        RequestCompanyModal(
            initialCompanyName = config.companyName,
            initialCycleStartDay = config.cycleStartDay,
            initialWeeklyOffDay = config.weeklyOffDay,
            companyRequests = companyRequests,
            companies = companies,
            lang = lang,
            onSubmitRequest = { name, cycleStart, offDay, note, onDone ->
                viewModel.submitCompanyRequest(
                    companyName = name,
                    suggestedCycleStartDay = cycleStart,
                    suggestedWeeklyOffDay = offDay,
                    note = note,
                    onComplete = onDone
                )
            },
            onSelectApprovedCompany = { co -> viewModel.selectListedCompany(co) },
            onDismiss = { showRequestCompany = false }
        )
    }
}

@Composable
private fun SimpleTopHeader(
    syncUiState: SyncUiState,
    lang: AppLanguage,
    privacyHidden: Boolean,
    isDarkTheme: Boolean,
    biometricLockEnabled: Boolean,
    onTapBrand: () -> Unit,
    onTapSyncStatus: () -> Unit,
    onTogglePrivacyHidden: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onLockNow: () -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("simple_top_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clickable { onTapBrand() }
                        .padding(vertical = 4.dp)
                        .testTag("top_brand_wordmark")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "P",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val (icon, label) = when (syncUiState) {
                        is SyncUiState.Synced -> Icons.Default.CloudDone to t("sync.synced")
                        is SyncUiState.Syncing -> Icons.Default.CloudSync to t("sync.syncing")
                        is SyncUiState.PendingSync -> Icons.Default.CloudSync to t("sync.queued")
                        is SyncUiState.OfflineCached -> Icons.Default.CloudOff to t("sync.offline")
                        is SyncUiState.LocalOnly -> Icons.Default.CloudOff to t("sync.local")
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .clickable { onTapSyncStatus() }
                            .testTag("top_sync_status_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (syncUiState is SyncUiState.Synced) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = onTogglePrivacyHidden,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("top_privacy_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (privacyHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (privacyHidden) t("header.showAmounts") else t("header.hideAmounts"),
                            tint = if (privacyHidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .clickable { onToggleLanguage() }
                            .testTag("top_language_toggle_button")
                    ) {
                        Text(
                            text = if (lang == AppLanguage.EN) "বাং" else "EN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleDarkTheme,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("top_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkTheme) t("header.switchToLight") else t("header.switchToDark"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    if (biometricLockEnabled) {
                        IconButton(
                            onClick = onLockNow,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("top_lock_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = t("header.lockNow"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverviewHomeTab(
    config: PayrollConfigEntity,
    linkedCompany: CompanyProfile?,
    payslips: List<PayslipEntity>,
    attendanceDays: List<AttendanceDayEntity>,
    salaryRevisions: List<SalaryRevisionEntity>,
    monthlyAdjustments: List<MonthlyAdjustmentEntity>,
    bdHolidays: Map<String, GovtHoliday>,
    autoSyncBdHolidays: Boolean,
    lang: AppLanguage,
    privacyHidden: Boolean,
    onOpenCompanyPicker: () -> Unit,
    onSaveConfig: (PayrollConfigEntity) -> Unit,
    onApplyPreset: (PayrollConfigEntity) -> Unit,
    onQuickSaveToday: (AttendanceDayEntity) -> Unit,
    onSaveMonthlyAdjustment: (
        monthOrder: Int,
        bonusAmount: Double,
        bonusLabel: String,
        advanceAmount: Double,
        advanceLabel: String
    ) -> Unit,
    onClearMonthlyAdjustment: (monthOrder: Int) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMonthInCalendar: (year: Int, month1Based: Int) -> Unit,
    onOpenConfig: () -> Unit,
    onOpenLogPayslip: () -> Unit,
    onDeletePayslip: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { PayCycleDateHelper.todayKey() }
    var showBreakdownSheet by rememberSaveable { mutableStateOf(false) }
    var breakdownInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var justSavedToday by remember { mutableStateOf(false) }

    LaunchedEffect(justSavedToday) {
        if (justSavedToday) {
            delay(1800L)
            justSavedToday = false
        }
    }

    val snapshot = remember(
        config,
        payslips,
        attendanceDays,
        salaryRevisions,
        monthlyAdjustments,
        bdHolidays,
        autoSyncBdHolidays
    ) {
        val (curYear, curMonth) = PayCycleDateHelper.currentCycleForToday(config.cycleStartDay)
        val curCycle = PayCycleDateHelper.generateCycle(curYear, curMonth, config.cycleStartDay)
        val activeConfig = PayrollCalculator.effectiveConfigForMonth(config, salaryRevisions, curCycle.monthOrder)
        val activeAdj = monthlyAdjustments.firstOrNull { it.monthOrder == curCycle.monthOrder }
        val dayMap = attendanceDays.associateBy { it.dateKey }
        val entries = curCycle.dates.map { dateKey ->
            dayMap[dateKey] ?: run {
                val govtHol = if (autoSyncBdHolidays) bdHolidays[dateKey] else null
                if (govtHol != null) {
                    AttendanceDayEntity(dateKey = dateKey, status = "HOLIDAY", otHours = 0.0, note = govtHol.name)
                } else {
                    AttendanceDayEntity(
                        dateKey = dateKey,
                        status = PayCycleDateHelper.defaultStatusForDate(dateKey, activeConfig.weeklyOffDay),
                        otHours = 0.0,
                        note = ""
                    )
                }
            }
        }
        val workingDays = entries.count { it.status == "PRESENT" || it.status == "LATE" }.toDouble()
        val lateDays = entries.count { it.status == "LATE" }.toDouble()
        val weeklyOffDays = entries.count { it.status == "FRIDAY" }.toDouble()
        val holidayDays = entries.count { it.status == "HOLIDAY" }.toDouble()
        val cOffDays = entries.count { it.status == "COFF" }.toDouble()
        val absentDays = entries.count { it.status == "BASIC_ABSENT" }.toDouble()
        val otHours = entries.sumOf { it.otHours }

        val breakdown = PayrollCalculator.calculateCyclePayroll(
            config = activeConfig,
            cycleCalendarDays = curCycle.dates.size,
            workingDays = workingDays,
            absentDays = absentDays,
            lateDays = lateDays,
            otHours = otHours,
            monthlyAdjustment = activeAdj
        )
        val hasSaved = payslips.any { it.monthOrder == curCycle.monthOrder }
        val unconfigured = config.basicSalary <= 0.0 &&
            config.houseRent <= 0.0 &&
            config.medicalAllowance <= 0.0 &&
            payslips.isEmpty()

        LiveOverviewSnapshot(
            cycle = curCycle,
            effectiveConfig = activeConfig,
            adjustment = activeAdj,
            breakdown = breakdown,
            stats = LiveCycleAttendanceStats(
                workingDays = workingDays,
                weeklyOffDays = weeklyOffDays,
                holidayDays = holidayDays,
                cOffDays = cOffDays,
                absentDays = absentDays,
                otHours = otHours
            ),
            hasSavedPayslip = hasSaved,
            isUnconfigured = unconfigured
        )
    }

    val symbol = snapshot.effectiveConfig.currencySymbol
    val localizedMonthTitle = PayTrackI18n.localizeMonthTitle(
        snapshot.cycle.year,
        snapshot.cycle.month1Based,
        lang
    )
    val countdownLine = remember(snapshot.cycle, todayKey, lang) {
        PayTrackI18n.formatCycleCountdownText(snapshot.cycle, todayKey, lang)
    }
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    val todayEntry = remember(attendanceDays, todayKey, bdHolidays, autoSyncBdHolidays, snapshot.effectiveConfig.weeklyOffDay) {
        attendanceDays.firstOrNull { it.dateKey == todayKey } ?: run {
            val hol = if (autoSyncBdHolidays) bdHolidays[todayKey] else null
            if (hol != null) {
                AttendanceDayEntity(dateKey = todayKey, status = "HOLIDAY", otHours = 0.0, note = hol.name)
            } else {
                AttendanceDayEntity(
                    dateKey = todayKey,
                    status = PayCycleDateHelper.defaultStatusForDate(todayKey, snapshot.effectiveConfig.weeklyOffDay),
                    otHours = 0.0,
                    note = ""
                )
            }
        }
    }
    val todayGovtHoliday = if (autoSyncBdHolidays) bdHolidays[todayKey] else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("overview_home_container"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Card matching PayTrack-Web OverviewTab.tsx
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("current_month_net_pay_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 26.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$localizedMonthTitle · ${t("overview.netPaySuffix")}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = PayTrackI18n.formatDisplayCurrency(
                            snapshot.breakdown.netPayable,
                            symbol,
                            privacyHidden
                        ),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("hero_net_pay_amount")
                    )

                    // Cycle countdown badge line
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = countdownLine,
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("overview_cycle_countdown")
                        )
                    }

                    Text(
                        text = when {
                            snapshot.isUnconfigured -> t("overview.hintUnconfigured")
                            snapshot.hasSavedPayslip -> t("overview.hintSynced")
                            else -> t("overview.hintLive")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    if (snapshot.isUnconfigured) {
                        Button(
                            onClick = onOpenConfig,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("quick_setup_salary_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = t("overview.openFullConfig"),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = t("overview.openFullConfig"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                breakdownInitialTab = 0
                                showBreakdownSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("quick_view_breakdown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = t("overview.viewBreakdown"),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = t("overview.viewBreakdown"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenCalendar,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("quick_action_calendar")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = t("overview.logAttendance"),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = t("overview.logAttendance"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }

        // Inline Quick-Start Salary Setup (when unconfigured) OR Today Quick-Log Card (when configured)
        if (snapshot.isUnconfigured) {
            QuickStartSalarySetupCard(
                existingConfig = config,
                linkedCompany = linkedCompany,
                lang = lang,
                onOpenCompanyPicker = onOpenCompanyPicker,
                onApplyPreset = onApplyPreset,
                onSaveQuickConfig = onSaveConfig
            )
        } else {
            TodayQuickLogCard(
                todayKey = todayKey,
                todayEntry = todayEntry,
                todayHoliday = todayGovtHoliday,
                otRate = snapshot.effectiveConfig.effectiveOtRate,
                currencySymbol = symbol,
                lang = lang,
                privacyHidden = privacyHidden,
                justSaved = justSavedToday,
                onQuickSave = { updated ->
                    onQuickSaveToday(updated)
                    justSavedToday = true
                }
            )
        }

        // Minimal footer strip matching PayTrack-Web OverviewTab.tsx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${payslips.size} ${
                    if (payslips.size == 1) t("overview.savedPayslipSingular") else t("overview.savedPayslipPlural")
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable {
                        breakdownInitialTab = 2
                        showBreakdownSheet = true
                    }
                    .padding(vertical = 8.dp)
                    .testTag("overview_saved_payslips_count")
            )
            TextButton(
                onClick = {
                    breakdownInitialTab = if (payslips.isNotEmpty()) 1 else 2
                    showBreakdownSheet = true
                },
                modifier = Modifier.testTag("quick_past_months_button")
            ) {
                Text(
                    text = t("overview.trendAndPayslips"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = t("overview.trendAndPayslips"),
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showBreakdownSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBreakdownSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            DetailedBreakdownSheetContent(
                initialTab = breakdownInitialTab,
                currentCycle = snapshot.cycle,
                currentBreakdown = snapshot.breakdown,
                currentStats = snapshot.stats,
                currentConfig = snapshot.effectiveConfig,
                currentAdjustment = snapshot.adjustment,
                payslips = payslips,
                lang = lang,
                privacyHidden = privacyHidden,
                onSaveMonthlyAdjustment = onSaveMonthlyAdjustment,
                onClearMonthlyAdjustment = onClearMonthlyAdjustment,
                onOpenMonthInCalendar = { y, m ->
                    showBreakdownSheet = false
                    onOpenMonthInCalendar(y, m)
                },
                onOpenLogPayslip = {
                    showBreakdownSheet = false
                    onOpenLogPayslip()
                },
                onDeletePayslip = onDeletePayslip
            )
        }
    }
}

@Composable
private fun QuickStartSalarySetupCard(
    existingConfig: PayrollConfigEntity,
    linkedCompany: CompanyProfile?,
    lang: AppLanguage,
    onOpenCompanyPicker: () -> Unit,
    onApplyPreset: (PayrollConfigEntity) -> Unit,
    onSaveQuickConfig: (PayrollConfigEntity) -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    val isCompanyLocked = linkedCompany != null

    var currencySymbol by remember(linkedCompany, existingConfig.currencySymbol) {
        mutableStateOf((linkedCompany?.currencySymbol ?: existingConfig.currencySymbol).ifBlank { "৳" })
    }
    var basicText by remember { mutableStateOf("") }
    var houseRentText by remember { mutableStateOf("") }
    var medicalText by remember { mutableStateOf("") }
    var cycleStartDay by remember(linkedCompany, existingConfig.cycleStartDay) {
        mutableIntStateOf(linkedCompany?.cycleStartDay ?: existingConfig.cycleStartDay)
    }
    var weeklyOffDay by remember(linkedCompany, existingConfig.weeklyOffDay) {
        mutableStateOf(linkedCompany?.weeklyOffDay ?: existingConfig.weeklyOffDay)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val basic = basicText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val houseRent = houseRentText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val medical = medicalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val fixedGross = PayrollCalculator.round2(basic + houseRent + medical)
    val autoOt = if (linkedCompany != null) {
        if (linkedCompany.otDivisor > 0.0) {
            if (basic > 0.0) PayrollCalculator.round2(basic / linkedCompany.otDivisor) else 0.0
        } else {
            linkedCompany.customOtRate
        }
    } else {
        if (basic > 0.0) PayrollCalculator.round2(basic / 104.0) else 0.0
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overview_quick_start_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RocketLaunch,
                        contentDescription = t("quickStart.title"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("quickStart.title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = t("quickStart.subtitle"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Company context banner + Change Company button
            Surface(
                color = if (linkedCompany != null) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (linkedCompany != null) Icons.Default.Lock else Icons.Default.Business,
                            contentDescription = null,
                            tint = if (linkedCompany != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = linkedCompany?.name
                                    ?: existingConfig.companyName.ifBlank { t("co.customModeLabel") },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = linkedCompany?.let { CompanyDirectoryHelper.formatCompanyRuleSummary(it, lang) }
                                    ?: t("co.customModeTitle"),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(
                        onClick = onOpenCompanyPicker,
                        modifier = Modifier.testTag("quick_start_change_company_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = t("co.changeCompany"),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            if (!isCompanyLocked) {
                // Starter templates row (Custom Mode only)
                Text(
                    text = t("quickStart.orPreset"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onApplyPreset(PayrollCalculator.presetIndustrial26th(existingConfig.employeeName)) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Industrial (26th)")
                    }
                    OutlinedButton(
                        onClick = { onApplyPreset(PayrollCalculator.presetCorporateMonthly(existingConfig.employeeName)) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Corporate (1st)")
                    }
                    OutlinedButton(
                        onClick = { onApplyPreset(PayrollCalculator.presetRetailShift(existingConfig.employeeName)) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Shift / Retail")
                    }
                }

                HorizontalDivider()

                // Currency selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("৳", "$", "€", "£", "₹", "AED", "SAR").forEach { sym ->
                        FilterChip(
                            selected = currencySymbol == sym,
                            onClick = { currencySymbol = sym },
                            label = { Text(sym, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = basicText,
                onValueChange = {
                    basicText = it
                    validationError = null
                },
                label = { Text("${t("quickStart.basic")} ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("quick_start_basic_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = houseRentText,
                    onValueChange = {
                        houseRentText = it
                        validationError = null
                    },
                    label = { Text("${t("quickStart.houseRent")} ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = medicalText,
                    onValueChange = {
                        medicalText = it
                        validationError = null
                    },
                    label = { Text("${t("quickStart.medical")} ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!isCompanyLocked) {
                // Pay Cycle & Weekly Off (Custom Mode only)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = cycleStartDay == 1,
                        onClick = { cycleStartDay = 1 },
                        label = { Text("1st–End") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = cycleStartDay == 26,
                        onClick = { cycleStartDay = 26 },
                        label = { Text("26th–25th") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("FRIDAY", "SATURDAY", "SUNDAY").forEach { off ->
                        FilterChip(
                            selected = weeklyOffDay == off,
                            onClick = { weeklyOffDay = off },
                            label = {
                                Text(
                                    PayTrackI18n.weeklyOffLabel(off, lang),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = t("quickStart.fixedGross"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = PayrollCalculator.formatCurrency(fixedGross, currencySymbol),
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = t("quickStart.autoOt"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${PayrollCalculator.formatCurrency(autoOt, currencySymbol)}/hr",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    if (fixedGross <= 0.0) {
                        validationError = t("quickStart.enterAmount")
                    } else {
                        val updated = if (linkedCompany != null) {
                            CompanyDirectoryHelper.applyCompanyRulesToConfig(
                                existingConfig.copy(
                                    basicSalary = basic,
                                    houseRent = houseRent,
                                    medicalAllowance = medical
                                ),
                                linkedCompany
                            )
                        } else {
                            existingConfig.copy(
                                currencySymbol = currencySymbol,
                                basicSalary = basic,
                                houseRent = houseRent,
                                medicalAllowance = medical,
                                otDivisor = 104.0,
                                customOtRate = autoOt,
                                cycleStartDay = cycleStartDay,
                                weeklyOffDay = weeklyOffDay
                            )
                        }
                        onSaveQuickConfig(updated)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("quick_start_submit_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = t("quickStart.startTracking"), modifier = Modifier.size(18.dp))
                Text(
                    text = t("quickStart.startTracking"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun TodayQuickLogCard(
    todayKey: String,
    todayEntry: AttendanceDayEntity,
    todayHoliday: GovtHoliday?,
    otRate: Double,
    currencySymbol: String,
    lang: AppLanguage,
    privacyHidden: Boolean,
    justSaved: Boolean,
    onQuickSave: (AttendanceDayEntity) -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    val todayOtEarned = PayrollCalculator.round2(todayEntry.otHours * otRate)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overview_today_quick_log_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = t("today.title"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${t("today.title")} · ${PayTrackI18n.localizeShortDisplayDate(todayKey, lang)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when {
                    justSaved -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = t("today.savedLocally"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    todayEntry.otHours > 0.0 -> {
                        val otSummary = buildString {
                            append("${PayTrackI18n.trimZero(todayEntry.otHours)}${t("today.otUnit")}")
                            if (todayOtEarned > 0.0 && !privacyHidden) {
                                append(" · +${PayrollCalculator.formatCurrency(todayOtEarned, currencySymbol)}")
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = otSummary,
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (todayHoliday != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventAvailable,
                            contentDescription = "Holiday",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = todayHoliday.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // 1-tap 6-status grid (saves immediately)
            val statuses = listOf("PRESENT", "BASIC_ABSENT", "FRIDAY", "HOLIDAY", "COFF", "LATE")
            statuses.chunked(3).forEach { rowStatuses ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowStatuses.forEach { st ->
                        FilterChip(
                            selected = todayEntry.status == st,
                            onClick = {
                                val clearOt = st == "BASIC_ABSENT" || st == "FRIDAY" || st == "HOLIDAY"
                                onQuickSave(
                                    todayEntry.copy(
                                        status = st,
                                        otHours = if (clearOt) 0.0 else todayEntry.otHours
                                    )
                                )
                            },
                            label = {
                                Text(
                                    PayTrackI18n.attendanceStatusShort(st, lang),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("today_status_$st")
                        )
                    }
                }
            }

            // Instant OT quick steppers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("today.otLabel"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 2.dp)
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        val next = (todayEntry.otHours - 0.5).coerceAtLeast(0.0)
                        onQuickSave(todayEntry.copy(otHours = next))
                    },
                    label = { Text("-0.5", fontFamily = JetBrainsMono) },
                    modifier = Modifier.testTag("today_ot_minus_half")
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        val next = (todayEntry.otHours + 0.5).coerceAtMost(24.0)
                        onQuickSave(todayEntry.copy(otHours = next))
                    },
                    label = { Text("+0.5", fontFamily = JetBrainsMono) },
                    modifier = Modifier.testTag("today_ot_plus_half")
                )
                listOf(1.0, 2.0, 3.0).forEach { delta ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val next = (todayEntry.otHours + delta).coerceAtMost(24.0)
                            onQuickSave(todayEntry.copy(otHours = next))
                        },
                        label = { Text("+${delta.toInt()}h", fontFamily = JetBrainsMono) },
                        modifier = Modifier.testTag("today_ot_plus_${delta.toInt()}h")
                    )
                }
                if (todayEntry.otHours > 0.0) {
                    FilterChip(
                        selected = false,
                        onClick = { onQuickSave(todayEntry.copy(otHours = 0.0)) },
                        label = { Text(t("today.clearOt")) },
                        modifier = Modifier.testTag("today_ot_clear")
                    )
                }
            }
        }
    }
}

@Composable
private fun LogPayslipDialog(
    config: PayrollConfigEntity,
    salaryRevisions: List<SalaryRevisionEntity>,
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
    var workDaysText by remember { mutableStateOf("26") }
    var absentDaysText by remember { mutableStateOf("0") }
    var otHoursText by remember { mutableStateOf("0") }
    var noteText by remember { mutableStateOf("") }

    val parsedYear = (yearText.toIntOrNull() ?: defaultYear).coerceIn(2020, 2040)
    val parsedMonth = (monthText.toIntOrNull() ?: defaultMonth).coerceIn(1, 12)
    val cycle = remember(parsedYear, parsedMonth, config.cycleStartDay) {
        PayCycleDateHelper.generateCycle(parsedYear, parsedMonth, config.cycleStartDay)
    }
    val activeConfig = remember(config, salaryRevisions, cycle.monthOrder) {
        PayrollCalculator.effectiveConfigForMonth(config, salaryRevisions, cycle.monthOrder)
    }
    val preview = PayrollCalculator.calculateCyclePayroll(
        config = activeConfig,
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
                Text("Log Payslip", fontWeight = FontWeight.Bold)
                Text(
                    text = cycle.monthTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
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
                        value = otHoursText,
                        onValueChange = { otHoursText = it },
                        label = { Text("OT Hours") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = absentDaysText,
                        onValueChange = { absentDaysText = it },
                        label = { Text("Absent Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SlipRow(
                            "Estimated Net Pay",
                            PayrollCalculator.formatCurrency(preview.netPayable, activeConfig.currencySymbol),
                            bold = true
                        )
                        if (preview.totalDeductions > 0) {
                            SlipRow(
                                "Deductions",
                                "-${PayrollCalculator.formatCurrency(preview.totalDeductions, activeConfig.currencySymbol)}",
                                muted = true
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val workDays = workDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val absDays = absentDaysText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val remainingOff = (cycle.dates.size - workDays - absDays).coerceAtLeast(0.0)
                    onSave(
                        parsedYear,
                        parsedMonth,
                        "PAY/${cycle.monthOrder}",
                        workDays,
                        absDays,
                        0.0,
                        remainingOff,
                        0.0,
                        0.0,
                        otHoursText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        noteText.trim()
                    )
                },
                modifier = Modifier.testTag("save_log_payslip_button")
            ) {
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

@Composable
private fun SlipRow(
    label: String,
    value: String,
    bold: Boolean = false,
    muted: Boolean = false
) {
    val textColor = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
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
            color = textColor,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}
