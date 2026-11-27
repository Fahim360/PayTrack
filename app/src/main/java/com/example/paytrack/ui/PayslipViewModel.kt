package com.example.paytrack.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.paytrack.BuildConfig
import com.example.paytrack.data.AppUpdateState
import com.example.paytrack.data.AttendanceDayEntity
import com.example.paytrack.data.BangladeshHolidayService
import com.example.paytrack.data.CategorySuggestion
import com.example.paytrack.data.CloudAttendanceDay
import com.example.paytrack.data.CloudBackupRepository
import com.example.paytrack.data.CloudPayrollConfig
import com.example.paytrack.data.CloudPayslip
import com.example.paytrack.data.CloudTransaction
import com.example.paytrack.data.CyclePayrollBreakdown
import com.example.paytrack.data.GitHubReleaseInfo
import com.example.paytrack.data.GitHubUpdateManager
import com.example.paytrack.data.GovtHoliday
import com.example.paytrack.data.PayCycleDateHelper
import com.example.paytrack.data.PayCycleInfo
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.data.PayslipRepository
import com.example.paytrack.data.TransactionCategorizer
import com.example.paytrack.data.TransactionEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class PayslipViewModel(
    private val repository: PayslipRepository,
    private val cloudRepository: CloudBackupRepository,
    private val categorizer: TransactionCategorizer,
    private val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    val config: StateFlow<PayrollConfigEntity> = repository.payrollConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PayrollConfigEntity(employeeName = defaultDisplayName)
        )

    val payslips: StateFlow<List<PayslipEntity>> = repository.allPayslips
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val attendanceDays: StateFlow<List<AttendanceDayEntity>> = repository.allAttendanceDays
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val transactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val cloudConfigState: StateFlow<UiState<CloudPayrollConfig?>> =
        cloudRepository.observeCloudConfig(currentUserId)
            .map<CloudPayrollConfig?, UiState<CloudPayrollConfig?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud config", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to observe cloud config"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = UiState.Loading
            )

    val cloudPayslipsState: StateFlow<UiState<List<CloudPayslip>>> =
        cloudRepository.observeCloudPayslips(currentUserId)
            .map<List<CloudPayslip>, UiState<List<CloudPayslip>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud payslips", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to observe cloud payslips"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = UiState.Loading
            )

    val cloudAttendanceState: StateFlow<UiState<List<CloudAttendanceDay>>> =
        cloudRepository.observeCloudAttendanceDays(currentUserId)
            .map<List<CloudAttendanceDay>, UiState<List<CloudAttendanceDay>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud attendance days", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to observe cloud attendance"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = UiState.Loading
            )

    val cloudTransactionsState: StateFlow<UiState<List<CloudTransaction>>> =
        cloudRepository.observeCloudTransactions(currentUserId)
            .map<List<CloudTransaction>, UiState<List<CloudTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud transactions", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to observe cloud transactions"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = UiState.Loading
            )

    private val _categorySuggestionState = MutableStateFlow<UiState<CategorySuggestion>?>(null)
    val categorySuggestionState: StateFlow<UiState<CategorySuggestion>?> = _categorySuggestionState.asStateFlow()

    private val _reclassifyingTxId = MutableStateFlow<Int?>(null)
    val reclassifyingTxId: StateFlow<Int?> = _reclassifyingTxId.asStateFlow()

    private var suggestionJob: Job? = null

    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var lastAutoCheckedRepo: String? = null
    private var downloadJob: Job? = null

    private val _autoSyncBdHolidays = MutableStateFlow(true)
    val autoSyncBdHolidays: StateFlow<Boolean> = _autoSyncBdHolidays.asStateFlow()

    private val _bdHolidays = MutableStateFlow<Map<String, GovtHoliday>>(emptyMap())
    val bdHolidays: StateFlow<Map<String, GovtHoliday>> = _bdHolidays.asStateFlow()

    private val _holidaySyncStatus = MutableStateFlow("Syncing Bangladesh Govt holidays...")
    val holidaySyncStatus: StateFlow<String> = _holidaySyncStatus.asStateFlow()

    private val syncedYears = mutableSetOf<Int>()

    private val _backupStatusMessage = MutableStateFlow<String?>(null)
    val backupStatusMessage: StateFlow<String?> = _backupStatusMessage.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeIfFirstLaunch(defaultDisplayName)
        }
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        ensureHolidaysSyncedForYear(currentYear, forceRefresh = false)
        ensureHolidaysSyncedForYear(currentYear + 1, forceRefresh = false)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // --- Automated AI Transaction Categorization (Firebase AI Logic) ---

    fun suggestCategoryForMerchant(merchant: String, amount: Double? = null) {
        val cleaned = merchant.trim()
        if (cleaned.length < 2) {
            _categorySuggestionState.value = null
            return
        }
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            _categorySuggestionState.value = UiState.Loading
            val symbol = config.value.currencySymbol
            val result = categorizer.suggestCategory(
                merchantDescription = cleaned,
                amount = amount,
                currencySymbol = symbol
            )
            result.fold(
                onSuccess = { suggestion ->
                    _categorySuggestionState.value = UiState.Success(suggestion)
                },
                onFailure = { err ->
                    _categorySuggestionState.value = UiState.Error(
                        err.message ?: "Unable to suggest a category right now."
                    )
                }
            )
        }
    }

    fun clearCategorySuggestion() {
        suggestionJob?.cancel()
        _categorySuggestionState.value = null
    }

    fun addTransaction(
        merchant: String,
        amount: Double,
        category: String,
        dateKey: String,
        suggestedByAi: Boolean,
        aiConfidence: Double,
        note: String
    ) {
        val cleanMerchant = merchant.trim()
        if (cleanMerchant.isEmpty() || amount <= 0.0) return
        viewModelScope.launch {
            repository.insertTransaction(
                TransactionEntity(
                    merchant = cleanMerchant,
                    amount = PayrollCalculator.round2(amount),
                    category = category.ifBlank { "Other" },
                    dateKey = dateKey.ifBlank { PayCycleDateHelper.todayKey() },
                    suggestedByAi = suggestedByAi,
                    aiConfidence = aiConfidence.coerceIn(0.0, 1.0),
                    note = note.trim()
                )
            )
            _snackbarMessage.value = "Saved '$cleanMerchant' under $category"
        }
    }

    fun updateTransactionCategory(
        tx: TransactionEntity,
        newCategory: String,
        suggestedByAi: Boolean = false,
        confidence: Double = 0.0
    ) {
        viewModelScope.launch {
            repository.insertTransaction(
                tx.copy(
                    category = newCategory,
                    suggestedByAi = suggestedByAi,
                    aiConfidence = confidence.coerceIn(0.0, 1.0)
                )
            )
            _snackbarMessage.value = "Updated '${tx.merchant}' to $newCategory"
        }
    }

    fun autoCategorizeTransaction(tx: TransactionEntity) {
        if (_reclassifyingTxId.value != null) return
        viewModelScope.launch {
            _reclassifyingTxId.value = tx.id
            val result = categorizer.suggestCategory(
                merchantDescription = tx.merchant,
                amount = tx.amount,
                currencySymbol = config.value.currencySymbol
            )
            _reclassifyingTxId.value = null
            result.fold(
                onSuccess = { suggestion ->
                    repository.insertTransaction(
                        tx.copy(
                            category = suggestion.primaryCategory,
                            suggestedByAi = true,
                            aiConfidence = suggestion.confidence
                        )
                    )
                    val pct = (suggestion.confidence * 100).toInt()
                    _snackbarMessage.value =
                        "AI labeled '${tx.merchant}' as ${suggestion.primaryCategory} ($pct%)"
                },
                onFailure = { err ->
                    _snackbarMessage.value = "AI categorize failed: ${err.message ?: "Check connection"}"
                }
            )
        }
    }

    fun deleteTransaction(id: Int) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _snackbarMessage.value = "Transaction deleted"
        }
    }

    // --- GitHub Release Auto-Updater ---

    fun checkForGitHubUpdate(
        context: Context,
        userInitiated: Boolean,
        overrideRepo: String? = null
    ) {
        val rawRepo = (overrideRepo ?: config.value.githubRepo).ifBlank { BuildConfig.GITHUB_RELEASE_REPO }
        val repoSlug = GitHubUpdateManager.normalizeRepoSlug(rawRepo)

        if (!userInitiated) {
            if (!config.value.autoCheckUpdates) return
            if (!GitHubUpdateManager.isValidRepoSlug(repoSlug)) return
            if (!GitHubUpdateManager.hasInternetConnection(context)) return
            if (lastAutoCheckedRepo == repoSlug) return
            lastAutoCheckedRepo = repoSlug
        } else {
            if (!GitHubUpdateManager.isValidRepoSlug(repoSlug)) {
                val msg = "Enter a valid GitHub repo (owner/repo) in Config first."
                _updateState.value = AppUpdateState.Error(msg)
                _snackbarMessage.value = msg
                return
            }
            if (!GitHubUpdateManager.hasInternetConnection(context)) {
                val msg = "No internet connection. Connect to check GitHub Releases."
                _updateState.value = AppUpdateState.Error(msg)
                _snackbarMessage.value = msg
                return
            }
        }

        // Don't interrupt an active download
        if (_updateState.value is AppUpdateState.Downloading) return

        viewModelScope.launch {
            _updateState.value = AppUpdateState.Checking
            val result = GitHubUpdateManager.checkLatestRelease(
                repoSlug = repoSlug,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            result.fold(
                onSuccess = { release ->
                    if (release != null) {
                        _updateState.value = AppUpdateState.UpdateAvailable(release)
                        _showUpdateDialog.value = true
                    } else {
                        _updateState.value = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                        if (userInitiated) {
                            _snackbarMessage.value = "PayTrack v${BuildConfig.VERSION_NAME} is up to date"
                        }
                    }
                },
                onFailure = { err ->
                    val message = err.message ?: "Failed to check GitHub Releases."
                    if (userInitiated) {
                        _updateState.value = AppUpdateState.Error(message)
                        _snackbarMessage.value = message
                    } else {
                        Log.w(TAG, "Silent auto-update check skipped: $message")
                        _updateState.value = AppUpdateState.Idle
                    }
                }
            )
        }
    }

    fun startApkDownloadAndInstall(context: Context, release: GitHubReleaseInfo) {
        if (!GitHubUpdateManager.hasInternetConnection(context)) {
            _updateState.value = AppUpdateState.Error("Internet connection lost before download started.")
            return
        }
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateState.value = AppUpdateState.Downloading(
                release = release,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )
            val result = GitHubUpdateManager.downloadApk(
                context = context.applicationContext,
                release = release,
                onProgress = { percent, downloaded, total ->
                    _updateState.value = AppUpdateState.Downloading(
                        release = release,
                        progressPercent = percent,
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                }
            )
            result.fold(
                onSuccess = { apkFile ->
                    val canInstall = GitHubUpdateManager.canInstallPackages(context)
                    _updateState.value = AppUpdateState.ReadyToInstall(
                        release = release,
                        apkFile = apkFile,
                        needsUnknownSourcesPermission = !canInstall
                    )
                    if (canInstall) {
                        val launchRes = GitHubUpdateManager.launchApkInstaller(context, apkFile)
                        if (launchRes.isFailure) {
                            _updateState.value = AppUpdateState.Error(
                                launchRes.exceptionOrNull()?.message ?: "Could not open Android package installer."
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _updateState.value = AppUpdateState.Error(
                        err.message ?: "APK download failed. Please retry."
                    )
                }
            )
        }
    }

    fun triggerPendingApkInstall(context: Context) {
        val current = _updateState.value
        if (current !is AppUpdateState.ReadyToInstall) return

        if (!GitHubUpdateManager.canInstallPackages(context)) {
            _updateState.value = current.copy(needsUnknownSourcesPermission = true)
            GitHubUpdateManager.openUnknownAppSourcesSettings(context)
            return
        }

        _updateState.value = current.copy(needsUnknownSourcesPermission = false)
        val launchRes = GitHubUpdateManager.launchApkInstaller(context, current.apkFile)
        if (launchRes.isFailure) {
            _updateState.value = AppUpdateState.Error(
                launchRes.exceptionOrNull()?.message ?: "Could not launch system installer."
            )
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun reopenUpdateDialog() {
        when (_updateState.value) {
            is AppUpdateState.UpdateAvailable,
            is AppUpdateState.Downloading,
            is AppUpdateState.ReadyToInstall -> _showUpdateDialog.value = true
            else -> Unit
        }
    }

    // --- Bangladesh Govt Holiday Sync ---

    fun setAutoSyncBdHolidays(enabled: Boolean) {
        _autoSyncBdHolidays.value = enabled
        if (enabled) {
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            ensureHolidaysSyncedForYear(currentYear, forceRefresh = true)
        } else {
            _holidaySyncStatus.value = "BD Govt holiday auto-sync paused"
        }
    }

    fun ensureHolidaysSyncedForYear(year: Int, forceRefresh: Boolean = false) {
        if (!_autoSyncBdHolidays.value && !forceRefresh) return
        if (!forceRefresh && year in syncedYears) return

        viewModelScope.launch {
            if (forceRefresh) {
                _holidaySyncStatus.value = "Syncing $year Bangladesh Govt holidays..."
            }
            val result = BangladeshHolidayService.syncHolidaysForYear(year)
            syncedYears.add(year)
            val updated = _bdHolidays.value.toMutableMap()
            updated.putAll(result.holidays)
            _bdHolidays.value = updated
            val sourceLabel = if (result.syncedFromNetwork) "Live API + Gazette" else "Official BD Gazette"
            _holidaySyncStatus.value = "Synced ${result.holidays.size} BD Govt holidays for $year ($sourceLabel)"
        }
    }

    // --- Config, Calendar & Payslips ---

    fun saveConfig(updatedConfig: PayrollConfigEntity) {
        viewModelScope.launch {
            val normalized = updatedConfig.copy(
                githubRepo = GitHubUpdateManager.normalizeRepoSlug(updatedConfig.githubRepo)
            )
            repository.savePayrollConfig(normalized)
            _snackbarMessage.value = "Payroll & app configuration saved"
            cloudRepository.backupConfigToCloud(currentUserId, normalized)
        }
    }

    fun applyPreset(preset: PayrollConfigEntity) {
        viewModelScope.launch {
            val current = repository.getPayrollConfigOnce()
            val merged = preset.copy(
                id = 1,
                employeeName = current.employeeName.ifBlank { defaultDisplayName },
                employeeId = current.employeeId,
                githubRepo = current.githubRepo,
                autoCheckUpdates = current.autoCheckUpdates
            )
            repository.savePayrollConfig(merged)
            _snackbarMessage.value = "Applied '${preset.companyName}' template"
            cloudRepository.backupConfigToCloud(currentUserId, merged)
        }
    }

    fun saveAttendanceDay(day: AttendanceDayEntity) {
        viewModelScope.launch {
            repository.upsertAttendanceDay(day)
            _snackbarMessage.value = "Updated ${day.dateKey}"
        }
    }

    fun saveCycleAsPayslip(
        cycle: PayCycleInfo,
        breakdown: CyclePayrollBreakdown,
        workingDays: Double,
        absentDays: Double,
        lateDays: Double,
        weeklyOffDays: Double,
        holidayDays: Double,
        cOffDays: Double,
        otHours: Double
    ) {
        viewModelScope.launch {
            val activeConfig = repository.getPayrollConfigOnce()
            val slip = PayslipEntity(
                slipNumber = "PAY/${cycle.monthOrder}",
                monthOrder = cycle.monthOrder,
                monthTitleEn = cycle.monthTitle,
                periodStart = cycle.periodStart,
                periodEnd = cycle.periodEnd,
                cycleCalendarDays = cycle.dates.size,
                workingDays = workingDays,
                totalAbsentDays = absentDays,
                basicAbsentDays = absentDays,
                lateDays = lateDays,
                fridayDays = weeklyOffDays,
                holidayDays = holidayDays,
                cOffDays = cOffDays,
                adjustmentDays = 0.0,
                otHours = otHours,
                payableDays = workingDays + weeklyOffDays + holidayDays + cOffDays,
                basicSalary = breakdown.basicSalary,
                houseRent = breakdown.houseRent,
                medicalAllowance = breakdown.medicalAllowance,
                otRate = breakdown.otRate,
                transportDailyRate = activeConfig.transportRate,
                foodDailyRate = activeConfig.foodRate,
                otherAllowance = breakdown.otherFixedAllowance,
                attendanceBonus = breakdown.attendanceBonusEarned,
                printedOvertimeAmount = breakdown.otAmount,
                printedTransportAllowance = breakdown.transportAmount,
                printedFoodAllowance = breakdown.foodAmount,
                printedGrossEarnings = breakdown.grossEarnings,
                printedAbsentDeduction = breakdown.absentDeduction,
                taxDeduction = breakdown.taxDeduction,
                fixedDeduction = breakdown.fixedDeduction,
                printedNetPayable = breakdown.netPayable,
                absentRule = activeConfig.absentRule,
                verified = true,
                note = "Synced from Calendar (${cycle.dates.size}d cycle)"
            )
            repository.upsertPayslipForMonth(slip)
            _snackbarMessage.value = "Saved ${cycle.monthTitle} payslip to Overview"
        }
    }

    fun addOrUpdateMonthlyPayslip(
        year: Int,
        month1Based: Int,
        slipNumber: String,
        workingDays: Double,
        absentDays: Double,
        lateDays: Double,
        weeklyOffDays: Double,
        holidayDays: Double,
        cOffDays: Double,
        otHours: Double,
        note: String
    ) {
        viewModelScope.launch {
            val activeConfig = repository.getPayrollConfigOnce()
            val cycle = PayCycleDateHelper.generateCycle(year, month1Based, activeConfig.cycleStartDay)
            val breakdown = PayrollCalculator.calculateCyclePayroll(
                config = activeConfig,
                cycleCalendarDays = cycle.dates.size,
                workingDays = workingDays,
                absentDays = absentDays,
                lateDays = lateDays,
                otHours = otHours
            )
            val slip = PayslipEntity(
                slipNumber = slipNumber.ifBlank { "PAY/${cycle.monthOrder}" },
                monthOrder = cycle.monthOrder,
                monthTitleEn = cycle.monthTitle,
                periodStart = cycle.periodStart,
                periodEnd = cycle.periodEnd,
                cycleCalendarDays = cycle.dates.size,
                workingDays = workingDays,
                totalAbsentDays = absentDays,
                basicAbsentDays = absentDays,
                lateDays = lateDays,
                fridayDays = weeklyOffDays,
                holidayDays = holidayDays,
                cOffDays = cOffDays,
                adjustmentDays = 0.0,
                otHours = otHours,
                payableDays = workingDays + weeklyOffDays + holidayDays + cOffDays,
                basicSalary = breakdown.basicSalary,
                houseRent = breakdown.houseRent,
                medicalAllowance = breakdown.medicalAllowance,
                otRate = breakdown.otRate,
                transportDailyRate = activeConfig.transportRate,
                foodDailyRate = activeConfig.foodRate,
                otherAllowance = breakdown.otherFixedAllowance,
                attendanceBonus = breakdown.attendanceBonusEarned,
                printedOvertimeAmount = breakdown.otAmount,
                printedTransportAllowance = breakdown.transportAmount,
                printedFoodAllowance = breakdown.foodAmount,
                printedGrossEarnings = breakdown.grossEarnings,
                printedAbsentDeduction = breakdown.absentDeduction,
                taxDeduction = breakdown.taxDeduction,
                fixedDeduction = breakdown.fixedDeduction,
                printedNetPayable = breakdown.netPayable,
                absentRule = activeConfig.absentRule,
                verified = true,
                note = note.ifBlank { "${cycle.dates.size}-day cycle" }
            )
            repository.upsertPayslipForMonth(slip)
            _snackbarMessage.value = "Saved ${cycle.monthTitle} payslip"
        }
    }

    fun deletePayslip(id: Int) {
        viewModelScope.launch {
            repository.deletePayslip(id)
            _snackbarMessage.value = "Payslip removed"
        }
    }

    fun clearAllLocalRecords() {
        viewModelScope.launch {
            repository.clearAllLocalRecords()
            _snackbarMessage.value = "Cleared local payslips, calendar & transactions"
        }
    }

    fun backupToCloud() {
        viewModelScope.launch {
            _backupStatusMessage.value = "Backing up config, payslips, calendar & transactions to Cloud..."
            val currentConfig = repository.getPayrollConfigOnce()
            val currentPayslips = repository.getAllPayslipsOnce()
            val currentDays = repository.getAllAttendanceDaysOnce()
            val currentTxs = repository.getAllTransactionsOnce()

            val configResult = cloudRepository.backupConfigToCloud(currentUserId, currentConfig)
            val slipsResult = cloudRepository.backupPayslipsToCloud(currentUserId, currentPayslips)
            val daysResult = cloudRepository.backupAttendanceDaysToCloud(currentUserId, currentDays)
            val txsResult = cloudRepository.backupTransactionsToCloud(currentUserId, currentTxs)

            if (configResult.isSuccess && slipsResult.isSuccess && daysResult.isSuccess && txsResult.isSuccess) {
                _backupStatusMessage.value =
                    "Backed up config, ${slipsResult.getOrDefault(0)} payslips, ${daysResult.getOrDefault(0)} calendar days & ${txsResult.getOrDefault(0)} transactions!"
            } else {
                val err = configResult.exceptionOrNull()?.message
                    ?: slipsResult.exceptionOrNull()?.message
                    ?: daysResult.exceptionOrNull()?.message
                    ?: txsResult.exceptionOrNull()?.message
                    ?: "Backup failed"
                _backupStatusMessage.value = "Backup error: $err"
            }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            val cloudCfg = (cloudConfigState.value as? UiState.Success)?.data
            val cloudSlips = (cloudPayslipsState.value as? UiState.Success)?.data.orEmpty()
            val cloudDays = (cloudAttendanceState.value as? UiState.Success)?.data.orEmpty()
            val cloudTxs = (cloudTransactionsState.value as? UiState.Success)?.data.orEmpty()

            if (cloudCfg == null && cloudSlips.isEmpty() && cloudDays.isEmpty() && cloudTxs.isEmpty()) {
                _backupStatusMessage.value = "No cloud backup found yet. Tap 'Backup Now' first."
                return@launch
            }
            if (cloudCfg != null) {
                repository.restoreConfigFromCloud(cloudCfg)
            }
            val activeConfig = repository.getPayrollConfigOnce()
            if (cloudSlips.isNotEmpty()) {
                repository.replacePayslipsFromCloud(cloudSlips, activeConfig)
            }
            if (cloudDays.isNotEmpty()) {
                repository.replaceAttendanceFromCloud(cloudDays)
            }
            if (cloudTxs.isNotEmpty()) {
                repository.replaceTransactionsFromCloud(cloudTxs)
            }
            val cfgLabel = if (cloudCfg != null) "config, " else ""
            _backupStatusMessage.value =
                "Restored ${cfgLabel}${cloudSlips.size} payslips, ${cloudDays.size} calendar days & ${cloudTxs.size} transactions!"
        }
    }

    class Factory(
        private val repository: PayslipRepository,
        private val cloudRepository: CloudBackupRepository,
        private val categorizer: TransactionCategorizer,
        private val currentUserId: String,
        private val defaultDisplayName: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PayslipViewModel(
                repository = repository,
                cloudRepository = cloudRepository,
                categorizer = categorizer,
                currentUserId = currentUserId,
                defaultDisplayName = defaultDisplayName
            ) as T
        }
    }

    private companion object {
        const val TAG = "PayslipViewModel"
    }
}
