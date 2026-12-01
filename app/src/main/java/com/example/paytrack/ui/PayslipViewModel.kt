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
import com.example.paytrack.data.CloudAttendanceDay
import com.example.paytrack.data.CloudBackupRepository
import com.example.paytrack.data.CloudPayrollConfig
import com.example.paytrack.data.CloudPayslip
import com.example.paytrack.data.CloudSalaryRevision
import com.example.paytrack.data.CompanyDirectoryHelper
import com.example.paytrack.data.CompanyProfile
import com.example.paytrack.data.CompanyRequest
import com.example.paytrack.data.CompanyRequestStatus
import com.example.paytrack.data.CyclePayrollBreakdown
import com.example.paytrack.data.GitHubReleaseInfo
import com.example.paytrack.data.GitHubUpdateManager
import com.example.paytrack.data.GovtHoliday
import com.example.paytrack.data.MonthlyAdjustmentEntity
import com.example.paytrack.data.NetworkMonitor
import com.example.paytrack.data.PayCycleDateHelper
import com.example.paytrack.data.PayCycleInfo
import com.example.paytrack.data.PayTrackJsonBackup
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.data.PayslipRepository
import com.example.paytrack.data.RegistrationPayload
import com.example.paytrack.data.SalaryRevisionEntity
import com.example.paytrack.data.SyncMetadataEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface SyncUiState {
    data object LocalOnly : SyncUiState
    data class OfflineCached(val hasPendingChanges: Boolean) : SyncUiState
    data object Syncing : SyncUiState
    data object PendingSync : SyncUiState
    data class Synced(val lastSyncedAtMillis: Long) : SyncUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class PayslipViewModel(
    private val appContext: Context,
    private val repository: PayslipRepository,
    private val cloudRepositoryProvider: () -> CloudBackupRepository,
    private val networkMonitor: NetworkMonitor,
    initialUserId: String?,
    private val initialDisplayName: String,
    initialUserEmail: String = "",
    initialEmailVerified: Boolean = false
) : ViewModel() {

    private val activeUserId = MutableStateFlow(initialUserId)
    private val activeUserEmail = MutableStateFlow(initialUserEmail)
    private val activeEmailVerified = MutableStateFlow(initialEmailVerified)
    private val isSyncingNow = MutableStateFlow(false)
    private val syncMutex = Mutex()
    private var scheduledSyncJob: Job? = null

    val isAdmin: StateFlow<Boolean> = combine(activeUserEmail, activeEmailVerified) { email, verified ->
        CompanyDirectoryHelper.isAdminUser(email, verified)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CompanyDirectoryHelper.isAdminUser(initialUserEmail, initialEmailVerified)
    )

    private val _companies = MutableStateFlow(CompanyDirectoryHelper.loadCachedCompanies(appContext))
    val companies: StateFlow<List<CompanyProfile>> = _companies.asStateFlow()

    private val _companyRequests = MutableStateFlow<List<CompanyRequest>>(emptyList())
    val companyRequests: StateFlow<List<CompanyRequest>> = _companyRequests.asStateFlow()

    private val _companiesLoading = MutableStateFlow(false)
    val companiesLoading: StateFlow<Boolean> = _companiesLoading.asStateFlow()

    private val _initialCloudReady = MutableStateFlow(initialUserId.isNullOrBlank() || !networkMonitor.isCurrentlyOnline())
    val initialCloudReady: StateFlow<Boolean> = _initialCloudReady.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = networkMonitor.isCurrentlyOnline()
        )

    // 100% Room-backed StateFlows: instant offline reads with zero network delay
    val config: StateFlow<PayrollConfigEntity> = repository.payrollConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PayrollConfigEntity(employeeName = initialDisplayName)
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

    val salaryRevisions: StateFlow<List<SalaryRevisionEntity>> = repository.allSalaryRevisions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val monthlyAdjustments: StateFlow<List<MonthlyAdjustmentEntity>> = repository.allMonthlyAdjustments
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val syncMetadata: StateFlow<SyncMetadataEntity> = repository.syncMetadata
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SyncMetadataEntity()
        )

    val linkedCompany: StateFlow<CompanyProfile?> = combine(config, _companies) { cfg, catalog ->
        CompanyDirectoryHelper.findLinkedCompany(cfg, catalog)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val needsOnboarding: StateFlow<Boolean> = combine(
        config,
        payslips,
        isAdmin,
        _initialCloudReady
    ) { cfg, slips, admin, ready ->
        if (!ready) false
        else CompanyDirectoryHelper.needsRegistrationCompletion(cfg, slips.size, admin)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val syncUiState: StateFlow<SyncUiState> = combine(
        activeUserId,
        isOnline,
        isSyncingNow,
        syncMetadata
    ) { uid, online, syncing, meta ->
        when {
            uid.isNullOrBlank() -> SyncUiState.LocalOnly
            syncing -> SyncUiState.Syncing
            !online -> SyncUiState.OfflineCached(meta.hasPendingChanges)
            meta.hasPendingChanges -> SyncUiState.PendingSync
            else -> SyncUiState.Synced(meta.lastSyncedAtMillis)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = if (initialUserId.isNullOrBlank()) SyncUiState.LocalOnly else SyncUiState.OfflineCached(false)
    )

    val cloudConfigState: StateFlow<UiState<CloudPayrollConfig?>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(UiState.Success(null))
            } else {
                cloudRepositoryProvider().observeCloudConfig(uid)
                    .map<CloudPayrollConfig?, UiState<CloudPayrollConfig?>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing cloud config", rootError)
                        emit(UiState.Error(rootError.message ?: "Offline or sync error"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (initialUserId == null) UiState.Success(null) else UiState.Loading
        )

    val cloudPayslipsState: StateFlow<UiState<List<CloudPayslip>>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                cloudRepositoryProvider().observeCloudPayslips(uid)
                    .map<List<CloudPayslip>, UiState<List<CloudPayslip>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing cloud payslips", rootError)
                        emit(UiState.Error(rootError.message ?: "Offline or sync error"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (initialUserId == null) UiState.Success(emptyList()) else UiState.Loading
        )

    val cloudAttendanceState: StateFlow<UiState<List<CloudAttendanceDay>>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                cloudRepositoryProvider().observeCloudAttendanceDays(uid)
                    .map<List<CloudAttendanceDay>, UiState<List<CloudAttendanceDay>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing cloud attendance days", rootError)
                        emit(UiState.Error(rootError.message ?: "Offline or sync error"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (initialUserId == null) UiState.Success(emptyList()) else UiState.Loading
        )

    val cloudSalaryRevisionsState: StateFlow<UiState<List<CloudSalaryRevision>>> = activeUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                cloudRepositoryProvider().observeCloudSalaryRevisions(uid)
                    .map<List<CloudSalaryRevision>, UiState<List<CloudSalaryRevision>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing cloud salary revisions", rootError)
                        emit(UiState.Error(rootError.message ?: "Offline or sync error"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (initialUserId == null) UiState.Success(emptyList()) else UiState.Loading
        )

    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var lastAutoCheckedRepo: String? = null
    private var downloadJob: Job? = null

    private val _autoSyncBdHolidays = MutableStateFlow(true)
    val autoSyncBdHolidays: StateFlow<Boolean> = _autoSyncBdHolidays.asStateFlow()

    // Instant 0ms offline Gazette holidays loaded upfront so Calendar is immediately ready offline
    private val initialYear = Calendar.getInstance().get(Calendar.YEAR)
    private val _bdHolidays = MutableStateFlow(
        BangladeshHolidayService.offlineGazetteMap(initialYear) +
            BangladeshHolidayService.offlineGazetteMap(initialYear + 1)
    )
    val bdHolidays: StateFlow<Map<String, GovtHoliday>> = _bdHolidays.asStateFlow()

    private val _holidaySyncStatus = MutableStateFlow("BD Govt holidays ready (offline Gazette)")
    val holidaySyncStatus: StateFlow<String> = _holidaySyncStatus.asStateFlow()

    private val networkSyncedYears = mutableSetOf<Int>()

    private val _backupStatusMessage = MutableStateFlow<String?>(null)
    val backupStatusMessage: StateFlow<String?> = _backupStatusMessage.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeIfFirstLaunch(initialDisplayName)
        }
        startBackgroundSyncObserver()
        startLiveWebSyncListener()
        startCompanyDirectoryObserver()
        // Defer optional online holiday refresh so app startup has zero network delay
        viewModelScope.launch {
            delay(1800L)
            if (isOnline.value) {
                ensureHolidaysSyncedForYear(initialYear, forceRefresh = false)
            }
        }
    }

    private fun startCompanyDirectoryObserver() {
        viewModelScope.launch {
            combine(activeUserId, isOnline, isAdmin) { uid, online, admin ->
                Triple(uid, online, admin)
            }.collect { (uid, online, admin) ->
                if (uid.isNullOrBlank() || !online) return@collect
                refreshCompaniesAndRequestsInternal(uid = uid, admin = admin)
            }
        }
        // Auto-sync Admin-updated company rules into the active PayrollConfig while preserving personal fields
        viewModelScope.launch {
            combine(config, _companies) { cfg, catalog ->
                Pair(cfg, catalog)
            }.collect { (cfg, catalog) ->
                val linked = CompanyDirectoryHelper.findLinkedCompany(cfg, catalog) ?: return@collect
                if (CompanyDirectoryHelper.hasCompanyRuleChanges(cfg, linked)) {
                    val updated = CompanyDirectoryHelper.applyCompanyRulesToConfig(cfg, linked)
                    repository.savePayrollConfig(updated, markDirty = true)
                    _autoSyncBdHolidays.value = linked.autoSyncBdHolidays
                    _snackbarMessage.value = "Company payroll rules updated automatically"
                } else {
                    if (_autoSyncBdHolidays.value != linked.autoSyncBdHolidays) {
                        _autoSyncBdHolidays.value = linked.autoSyncBdHolidays
                    }
                }
            }
        }
    }

    private data class LiveCloudBundle(
        val config: CloudPayrollConfig?,
        val payslips: List<CloudPayslip>,
        val attendanceDays: List<CloudAttendanceDay>,
        val salaryRevisions: List<CloudSalaryRevision>
    )

    /**
     * Automatically pushes pending Room edits to Firestore and pulls initial cloud state
     * whenever the user is signed in and online.
     */
    private fun startBackgroundSyncObserver() {
        viewModelScope.launch {
            combine(activeUserId, isOnline, syncMetadata) { uid, online, meta ->
                Triple(uid, online, meta)
            }.collect { (uid, online, meta) ->
                if (uid.isNullOrBlank() || !online) return@collect
                if (meta.hasPendingChanges) {
                    _initialCloudReady.value = true
                    scheduleDebouncedBackgroundPush(uid)
                } else if (meta.lastSyncedUserId != uid) {
                    pullCloudCacheInBackground(uid)
                } else {
                    _initialCloudReady.value = true
                }
            }
        }
    }

    /**
     * Listens to live Firestore snapshots while signed in & online so changes made on
     * PayTrack-Web (or another device) immediately update Android's local Room cache
     * without triggering write-back echo loops.
     */
    private fun startLiveWebSyncListener() {
        val cloudBundleFlow = combine(
            cloudConfigState,
            cloudPayslipsState,
            cloudAttendanceState,
            cloudSalaryRevisionsState
        ) { cfgState, slipsState, daysState, revState ->
            if (cfgState is UiState.Success &&
                slipsState is UiState.Success &&
                daysState is UiState.Success &&
                revState is UiState.Success
            ) {
                LiveCloudBundle(
                    config = cfgState.data,
                    payslips = slipsState.data,
                    attendanceDays = daysState.data,
                    salaryRevisions = revState.data
                )
            } else {
                null
            }
        }

        viewModelScope.launch {
            combine(activeUserId, isOnline, cloudBundleFlow) { uid, online, bundle ->
                Triple(uid, online, bundle)
            }.collect { (uid, online, bundle) ->
                if (uid.isNullOrBlank() || !online || bundle == null) return@collect
                if (isSyncingNow.value) return@collect

                syncMutex.withLock {
                    if (!isOnline.value || activeUserId.value != uid || isSyncingNow.value) return@withLock
                    val meta = repository.getSyncMetadataOnce()
                    if (meta.hasPendingChanges) return@withLock

                    val hasRemoteData = bundle.config != null ||
                        bundle.payslips.isNotEmpty() ||
                        bundle.attendanceDays.isNotEmpty() ||
                        bundle.salaryRevisions.isNotEmpty()
                    if (!hasRemoteData) return@withLock

                    val changed = repository.mergeCloudCacheIntoLocal(
                        cloudConfig = bundle.config,
                        cloudSlips = bundle.payslips,
                        cloudDays = bundle.attendanceDays,
                        cloudRevisions = bundle.salaryRevisions,
                        reconcileRemoteDeletions = meta.lastSyncedUserId == uid && bundle.config != null
                    )
                    if (changed || meta.lastSyncedUserId != uid) {
                        repository.markSynced(uid)
                    }
                }
            }
        }
    }

    private fun scheduleDebouncedBackgroundPush(uid: String) {
        scheduledSyncJob?.cancel()
        scheduledSyncJob = viewModelScope.launch {
            delay(800L)
            if (!isOnline.value || activeUserId.value != uid) return@launch
            pushLocalCacheToCloudInternal(uid = uid, userInitiated = false)
        }
    }

    private suspend fun pullCloudCacheInBackground(uid: String) {
        syncMutex.withLock {
            if (!isOnline.value || activeUserId.value != uid) return
            val meta = repository.getSyncMetadataOnce()
            if (meta.hasPendingChanges) return
            isSyncingNow.value = true
            try {
                val result = cloudRepositoryProvider().fetchCloudSnapshotOnce(uid)
                result.onSuccess { snapshot ->
                    val hasCloudData = snapshot.config != null ||
                        snapshot.payslips.isNotEmpty() ||
                        snapshot.attendanceDays.isNotEmpty() ||
                        snapshot.salaryRevisions.isNotEmpty()
                    if (hasCloudData) {
                        repository.mergeCloudCacheIntoLocal(
                            cloudConfig = snapshot.config,
                            cloudSlips = snapshot.payslips,
                            cloudDays = snapshot.attendanceDays,
                            cloudRevisions = snapshot.salaryRevisions,
                            reconcileRemoteDeletions = false
                        )
                        repository.markSynced(uid)
                    } else {
                        // Brand-new cloud account: upload local Room cache only if already configured
                        val localCfg = repository.getPayrollConfigOnce()
                        if (localCfg.basicSalary > 0.0 || localCfg.companyName.isNotBlank()) {
                            pushLocalCacheLocked(uid = uid, userInitiated = false)
                        }
                    }
                }
            } finally {
                isSyncingNow.value = false
                _initialCloudReady.value = true
            }
        }
    }

    private suspend fun pushLocalCacheToCloudInternal(
        uid: String,
        userInitiated: Boolean
    ) {
        syncMutex.withLock {
            if (!isOnline.value) {
                if (userInitiated) {
                    _backupStatusMessage.value = "Offline — changes stay cached locally and will sync automatically when connected."
                }
                return
            }
            if (activeUserId.value != uid) return

            isSyncingNow.value = true
            try {
                pushLocalCacheLocked(uid = uid, userInitiated = userInitiated)
            } finally {
                isSyncingNow.value = false
            }
        }
    }

    private suspend fun pushLocalCacheLocked(
        uid: String,
        userInitiated: Boolean
    ) {
        if (userInitiated) {
            _backupStatusMessage.value = "Syncing local cache with Cloud & PayTrack Web..."
        }
        val cloudRepo = cloudRepositoryProvider()
        val currentConfig = repository.getPayrollConfigOnce()
        val currentPayslips = repository.getAllPayslipsOnce()
        val currentDays = repository.getAllAttendanceDaysOnce()
        val currentRevisions = repository.getAllSalaryRevisionsOnce()
        val pendingDeletes = repository.getPendingDeletedMonthOrdersOnce()
        val pendingRevisionDeletes = repository.getPendingDeletedRevisionOrdersOnce()

        val configResult = cloudRepo.backupConfigToCloud(uid, currentConfig)
        val slipsResult = cloudRepo.backupPayslipsToCloud(uid, currentPayslips)
        val daysResult = cloudRepo.backupAttendanceDaysToCloud(uid, currentDays)
        val revisionsResult = cloudRepo.backupSalaryRevisionsToCloud(uid, currentRevisions)

        var allDeletesSucceeded = true
        for (deletedMonth in pendingDeletes) {
            val delRes = cloudRepo.deletePayslipFromCloud(uid, deletedMonth)
            if (delRes.isSuccess) {
                repository.clearPendingDeletedMonthOrder(deletedMonth)
            } else {
                allDeletesSucceeded = false
            }
        }
        for (deletedRevOrder in pendingRevisionDeletes) {
            val delRes = cloudRepo.deleteSalaryRevisionFromCloud(uid, deletedRevOrder)
            if (delRes.isSuccess) {
                repository.clearPendingDeletedRevisionOrder(deletedRevOrder)
            } else {
                allDeletesSucceeded = false
            }
        }

        if (configResult.isSuccess &&
            slipsResult.isSuccess &&
            daysResult.isSuccess &&
            revisionsResult.isSuccess &&
            allDeletesSucceeded
        ) {
            repository.markSynced(uid)
            if (userInitiated) {
                val slipsCount = slipsResult.getOrDefault(0)
                val daysCount = daysResult.getOrDefault(0)
                val revCount = revisionsResult.getOrDefault(0)
                _backupStatusMessage.value =
                    "Synced $slipsCount payslips, $daysCount calendar days & $revCount raises with Cloud & Web!"
            }
        } else {
            val err = configResult.exceptionOrNull()?.message
                ?: slipsResult.exceptionOrNull()?.message
                ?: daysResult.exceptionOrNull()?.message
                ?: revisionsResult.exceptionOrNull()?.message
                ?: "Check your internet connection"
            Log.w(TAG, "Background sync incomplete: $err")
            if (userInitiated) {
                _backupStatusMessage.value = "Sync failed: $err"
            }
        }
    }

    fun onAuthUserChanged(
        userId: String?,
        displayName: String,
        email: String = "",
        emailVerified: Boolean = false
    ) {
        activeUserEmail.value = email
        activeEmailVerified.value = emailVerified
        if (userId == null) {
            activeUserId.value = null
            _initialCloudReady.value = true
            return
        }
        viewModelScope.launch {
            syncMutex.withLock {
                val meta = repository.getSyncMetadataOnce()
                if (meta.lastSyncedUserId.isNotBlank() && meta.lastSyncedUserId != userId) {
                    _initialCloudReady.value = false
                    repository.resetForAccountSwitch(displayName)
                } else if (displayName.isNotBlank()) {
                    val cfg = repository.getPayrollConfigOnce()
                    if (cfg.employeeName.isBlank() || cfg.employeeName == "Employee") {
                        repository.savePayrollConfig(cfg.copy(employeeName = displayName), markDirty = false)
                    }
                }
            }
            activeUserId.value = userId
        }
    }

    // --- Company Directory, 2-Step Onboarding & Admin Console ---

    fun refreshCompaniesAndRequests() {
        val uid = activeUserId.value ?: return
        if (!isOnline.value) return
        viewModelScope.launch {
            refreshCompaniesAndRequestsInternal(uid = uid, admin = isAdmin.value)
        }
    }

    private suspend fun refreshCompaniesAndRequestsInternal(uid: String, admin: Boolean) {
        _companiesLoading.value = true
        try {
            val cloudRepo = cloudRepositoryProvider()
            cloudRepo.fetchCompanies(includeArchived = admin).onSuccess { list ->
                _companies.value = list
                CompanyDirectoryHelper.saveCachedCompanies(appContext, list)
            }
            cloudRepo.fetchCompanyRequests(isAdmin = admin, userId = uid).onSuccess { reqs ->
                _companyRequests.value = reqs
            }
        } finally {
            _companiesLoading.value = false
        }
    }

    fun completeOnboarding(payload: RegistrationPayload) {
        viewModelScope.launch {
            val current = repository.getPayrollConfigOnce()
            val updated = CompanyDirectoryHelper.buildConfigFromRegistration(current, payload)
                .copy(githubRepo = BuildConfig.GITHUB_RELEASE_REPO)
            repository.savePayrollConfig(updated, markDirty = true)
            if (payload.companyChoice.isListed && payload.companyChoice.company != null) {
                _autoSyncBdHolidays.value = payload.companyChoice.company.autoSyncBdHolidays
            }
            if (!payload.companyChoice.isListed && payload.companyChoice.submitRequest) {
                val uid = activeUserId.value
                if (!uid.isNullOrBlank() && isOnline.value) {
                    cloudRepositoryProvider().submitCompanyRequest(
                        companyName = payload.companyChoice.customCompanyName,
                        suggestedCycleStartDay = payload.companyChoice.suggestedCycleStartDay,
                        suggestedWeeklyOffDay = payload.companyChoice.suggestedWeeklyOffDay,
                        note = payload.companyChoice.requestNote,
                        requestedByUid = uid,
                        requestedByName = payload.employee.employeeName.ifBlank { initialDisplayName }
                    ).onSuccess { created ->
                        _companyRequests.value = listOf(created) + _companyRequests.value
                    }
                }
            }
            _snackbarMessage.value = "Profile saved"
        }
    }

    fun selectListedCompany(company: CompanyProfile) {
        viewModelScope.launch {
            val current = repository.getPayrollConfigOnce()
            val updated = CompanyDirectoryHelper.applyCompanyRulesToConfig(current, company)
                .copy(githubRepo = BuildConfig.GITHUB_RELEASE_REPO)
            repository.savePayrollConfig(updated, markDirty = true)
            _autoSyncBdHolidays.value = company.autoSyncBdHolidays
            _snackbarMessage.value = "Switched to ${company.name}"
        }
    }

    fun switchToCustomCompanyMode(
        customCompanyName: String,
        suggestedCycleStartDay: Int,
        suggestedWeeklyOffDay: String,
        submitRequest: Boolean,
        requestNote: String
    ) {
        viewModelScope.launch {
            val current = repository.getPayrollConfigOnce()
            val updated = current.copy(
                companyId = "",
                companyName = customCompanyName.trim().take(100),
                cycleStartDay = suggestedCycleStartDay.coerceIn(1, 28),
                weeklyOffDay = suggestedWeeklyOffDay,
                githubRepo = BuildConfig.GITHUB_RELEASE_REPO
            )
            repository.savePayrollConfig(updated, markDirty = true)
            if (submitRequest) {
                val uid = activeUserId.value
                if (!uid.isNullOrBlank() && isOnline.value) {
                    cloudRepositoryProvider().submitCompanyRequest(
                        companyName = customCompanyName,
                        suggestedCycleStartDay = suggestedCycleStartDay,
                        suggestedWeeklyOffDay = suggestedWeeklyOffDay,
                        note = requestNote,
                        requestedByUid = uid,
                        requestedByName = current.employeeName.ifBlank { initialDisplayName }
                    ).onSuccess { created ->
                        _companyRequests.value = listOf(created) + _companyRequests.value
                    }
                }
            }
            _snackbarMessage.value = "Custom Mode enabled"
        }
    }

    fun submitCompanyRequest(
        companyName: String,
        suggestedCycleStartDay: Int,
        suggestedWeeklyOffDay: String,
        note: String,
        onComplete: (Result<CompanyRequest>) -> Unit = {}
    ) {
        val uid = activeUserId.value
        if (uid.isNullOrBlank()) {
            onComplete(Result.failure(IllegalStateException("Sign in first.")))
            return
        }
        viewModelScope.launch {
            val current = repository.getPayrollConfigOnce()
            val res = cloudRepositoryProvider().submitCompanyRequest(
                companyName = companyName,
                suggestedCycleStartDay = suggestedCycleStartDay,
                suggestedWeeklyOffDay = suggestedWeeklyOffDay,
                note = note,
                requestedByUid = uid,
                requestedByName = current.employeeName.ifBlank { initialDisplayName }
            )
            res.onSuccess { created ->
                _companyRequests.value = listOf(created) + _companyRequests.value
                _snackbarMessage.value = "Company request submitted"
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Could not submit request"
            }
            onComplete(res)
        }
    }

    fun adminSaveCompany(
        company: CompanyProfile,
        approvingRequestId: String? = null,
        onComplete: (Result<CompanyProfile>) -> Unit = {}
    ) {
        if (!isAdmin.value) {
            onComplete(Result.failure(IllegalAccessException("Admin access required.")))
            return
        }
        viewModelScope.launch {
            val cloudRepo = cloudRepositoryProvider()
            val res = cloudRepo.saveCompany(company)
            res.onSuccess { saved ->
                val merged = (_companies.value.filterNot { it.id == saved.id } + saved)
                    .sortedBy { it.name.lowercase() }
                _companies.value = merged
                CompanyDirectoryHelper.saveCachedCompanies(appContext, merged)

                if (!approvingRequestId.isNullOrBlank()) {
                    cloudRepo.updateCompanyRequestStatus(
                        requestId = approvingRequestId,
                        status = CompanyRequestStatus.APPROVED,
                        linkedCompanyId = saved.id
                    ).onSuccess {
                        _companyRequests.value = _companyRequests.value.map { req ->
                            if (req.id == approvingRequestId) {
                                req.copy(status = CompanyRequestStatus.APPROVED, linkedCompanyId = saved.id)
                            } else req
                        }
                    }
                }
                _snackbarMessage.value = "Company saved"
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to save company"
            }
            onComplete(res)
        }
    }

    fun adminToggleCompanyActive(company: CompanyProfile) {
        if (!isAdmin.value) return
        adminSaveCompany(company.copy(isActive = !company.isActive))
    }

    fun adminDeclineCompanyRequest(requestId: String) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            cloudRepositoryProvider().updateCompanyRequestStatus(
                requestId = requestId,
                status = CompanyRequestStatus.REJECTED,
                linkedCompanyId = ""
            ).onSuccess {
                _companyRequests.value = _companyRequests.value.map { req ->
                    if (req.id == requestId) req.copy(status = CompanyRequestStatus.REJECTED) else req
                }
                _snackbarMessage.value = "Request declined"
            }
        }
    }

    fun adminDeleteCompanyRequest(requestId: String) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            cloudRepositoryProvider().deleteCompanyRequest(requestId).onSuccess {
                _companyRequests.value = _companyRequests.value.filterNot { it.id == requestId }
                _snackbarMessage.value = "Request removed"
            }
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getPayrollConfigOnce()
            repository.savePayrollConfig(current.copy(autoCheckUpdates = enabled), markDirty = false)
        }
    }

    suspend fun buildExportBackupJson(): String {
        val currentConfig = repository.getPayrollConfigOnce()
        val currentPayslips = repository.getAllPayslipsOnce()
        val currentDays = repository.getAllAttendanceDaysOnce()
        val currentRevisions = repository.getAllSalaryRevisionsOnce()
        val currentAdjustments = repository.getAllMonthlyAdjustmentsOnce()
        return PayTrackJsonBackup.exportToJson(
            config = currentConfig,
            payslips = currentPayslips,
            attendanceDays = currentDays,
            revisions = currentRevisions,
            monthlyAdjustments = currentAdjustments
        )
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            try {
                val currentConfig = repository.getPayrollConfigOnce()
                val bundle = PayTrackJsonBackup.parseFromJson(jsonText, currentConfig)
                if (bundle.config == null &&
                    bundle.payslips.isEmpty() &&
                    bundle.attendanceDays.isEmpty() &&
                    bundle.revisions.isEmpty() &&
                    bundle.monthlyAdjustments.isEmpty()
                ) {
                    val msg = "No PayTrack data found in selected JSON file."
                    _backupStatusMessage.value = msg
                    _snackbarMessage.value = msg
                    return@launch
                }
                repository.applyImportedBackup(bundle)
                val msg = "Imported ${bundle.payslips.size} payslips, ${bundle.attendanceDays.size} days & ${bundle.revisions.size} raises"
                _backupStatusMessage.value = msg
                _snackbarMessage.value = msg
            } catch (e: Exception) {
                Log.w(TAG, "Failed to import JSON backup", e)
                val msg = "Invalid backup file: ${e.localizedMessage ?: "could not parse JSON"}"
                _backupStatusMessage.value = msg
                _snackbarMessage.value = msg
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // --- Effective-Date Salary Changes / Raises ---

    fun scheduleSalaryChange(
        year: Int,
        month1Based: Int,
        basicSalary: Double,
        houseRent: Double,
        medicalAllowance: Double,
        otherFixedAllowance: Double,
        otDivisor: Double,
        customOtRate: Double,
        transportRate: Double,
        foodRate: Double,
        note: String
    ) {
        viewModelScope.launch {
            val cycle = PayCycleDateHelper.generateCycle(year, month1Based, config.value.cycleStartDay)
            val revision = SalaryRevisionEntity(
                effectiveMonthOrder = cycle.monthOrder,
                effectiveLabel = cycle.monthTitle,
                basicSalary = PayrollCalculator.round2(basicSalary),
                houseRent = PayrollCalculator.round2(houseRent),
                medicalAllowance = PayrollCalculator.round2(medicalAllowance),
                otherFixedAllowance = PayrollCalculator.round2(otherFixedAllowance),
                otDivisor = otDivisor,
                customOtRate = PayrollCalculator.round2(customOtRate),
                transportRate = PayrollCalculator.round2(transportRate),
                foodRate = PayrollCalculator.round2(foodRate),
                note = note.trim().ifEmpty { "Salary updated" }
            )
            repository.upsertSalaryRevision(revision)
            _snackbarMessage.value =
                "New salary set starting ${cycle.monthTitle} (past months unchanged)"
        }
    }

    fun deleteSalaryRevision(monthOrder: Int) {
        viewModelScope.launch {
            repository.deleteSalaryRevision(monthOrder)
            _snackbarMessage.value = "Removed scheduled salary change"
        }
    }

    // --- GitHub Release Auto-Updater ---

    fun checkForGitHubUpdate(
        context: Context,
        userInitiated: Boolean
    ) {
        val repoSlug = GitHubUpdateManager.normalizeRepoSlug(BuildConfig.GITHUB_RELEASE_REPO)

        if (!userInitiated) {
            if (!config.value.autoCheckUpdates) return
            if (!GitHubUpdateManager.isValidRepoSlug(repoSlug)) return
            if (!GitHubUpdateManager.hasInternetConnection(context)) return
            if (lastAutoCheckedRepo == repoSlug) return
            lastAutoCheckedRepo = repoSlug
        } else {
            if (!GitHubUpdateManager.hasInternetConnection(context)) {
                val msg = "You're offline. Connect to internet to check for updates."
                _updateState.value = AppUpdateState.Error(msg)
                _snackbarMessage.value = msg
                return
            }
        }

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
                    val signaturesMatch = GitHubUpdateManager.doApkSignaturesMatchInstalledApp(context, apkFile)
                    _updateState.value = AppUpdateState.ReadyToInstall(
                        release = release,
                        apkFile = apkFile,
                        needsUnknownSourcesPermission = !canInstall,
                        signatureMismatch = !signaturesMatch
                    )
                    if (canInstall && signaturesMatch) {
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

    // --- Bangladesh Govt Holiday Sync (Offline-first) ---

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

        // Always populate offline Gazette immediately (0ms)
        val offlineMap = BangladeshHolidayService.offlineGazetteMap(year)
        if (offlineMap.isNotEmpty()) {
            val merged = _bdHolidays.value.toMutableMap()
            offlineMap.forEach { (k, v) -> merged.putIfAbsent(k, v) }
            _bdHolidays.value = merged
        }

        if (!forceRefresh && year in networkSyncedYears) return
        if (!isOnline.value && !forceRefresh) return

        viewModelScope.launch {
            if (forceRefresh) {
                _holidaySyncStatus.value = "Refreshing $year BD Govt holidays..."
            }
            val result = BangladeshHolidayService.syncHolidaysForYear(year)
            networkSyncedYears.add(year)
            val updated = _bdHolidays.value.toMutableMap()
            updated.putAll(result.holidays)
            _bdHolidays.value = updated
            val sourceLabel = if (result.syncedFromNetwork) "Online + Gazette" else "Offline Gazette"
            _holidaySyncStatus.value = "${result.holidays.size} BD Govt holidays ($sourceLabel)"
        }
    }

    // --- Config, Calendar & Payslips (Room-first writes, automatic background Firestore sync) ---

    fun saveConfig(updatedConfig: PayrollConfigEntity) {
        viewModelScope.launch {
            val normalized = updatedConfig.copy(
                githubRepo = BuildConfig.GITHUB_RELEASE_REPO
            )
            repository.savePayrollConfig(normalized, markDirty = true)
            _snackbarMessage.value = "Settings saved locally"
        }
    }

    fun applyPreset(preset: PayrollConfigEntity) {
        viewModelScope.launch {
            val current = repository.getPayrollConfigOnce()
            val merged = preset.copy(
                id = 1,
                employeeName = current.employeeName.ifBlank { initialDisplayName },
                employeeId = current.employeeId,
                githubRepo = BuildConfig.GITHUB_RELEASE_REPO,
                autoCheckUpdates = current.autoCheckUpdates
            )
            repository.savePayrollConfig(merged, markDirty = true)
            _snackbarMessage.value = "Applied '${preset.companyName}' template"
        }
    }

    fun saveAttendanceDay(day: AttendanceDayEntity, silent: Boolean = false) {
        viewModelScope.launch {
            repository.upsertAttendanceDay(day, markDirty = true)
            if (!silent) {
                _snackbarMessage.value = "Saved ${day.dateKey}"
            }
        }
    }

    fun batchSaveAttendanceDays(days: List<AttendanceDayEntity>) {
        if (days.isEmpty()) return
        viewModelScope.launch {
            repository.batchUpsertAttendanceDays(days, markDirty = true)
            _snackbarMessage.value = "Updated ${days.size} day${if (days.size == 1) "" else "s"}"
        }
    }

    fun saveMonthlyAdjustment(
        monthOrder: Int,
        bonusAmount: Double,
        bonusLabel: String,
        advanceAmount: Double,
        advanceLabel: String
    ) {
        viewModelScope.launch {
            val cleanBonus = PayrollCalculator.round2(bonusAmount.coerceAtLeast(0.0))
            val cleanAdv = PayrollCalculator.round2(advanceAmount.coerceAtLeast(0.0))
            if (cleanBonus <= 0.0 && cleanAdv <= 0.0) {
                repository.deleteMonthlyAdjustment(monthOrder)
                _snackbarMessage.value = "Cleared monthly bonus & advance"
            } else {
                repository.upsertMonthlyAdjustment(
                    MonthlyAdjustmentEntity(
                        monthOrder = monthOrder,
                        bonusAmount = cleanBonus,
                        bonusLabel = bonusLabel.trim().take(80),
                        advanceAmount = cleanAdv,
                        advanceLabel = advanceLabel.trim().take(80),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                _snackbarMessage.value = "Saved monthly bonus & advance"
            }
        }
    }

    fun clearMonthlyAdjustment(monthOrder: Int) {
        viewModelScope.launch {
            repository.deleteMonthlyAdjustment(monthOrder)
            _snackbarMessage.value = "Cleared monthly bonus & advance"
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
            val baseConfig = repository.getPayrollConfigOnce()
            val revisions = repository.getAllSalaryRevisionsOnce()
            val activeConfig = PayrollCalculator.effectiveConfigForMonth(baseConfig, revisions, cycle.monthOrder)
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
                oneTimeBonus = breakdown.oneTimeBonus,
                oneTimeBonusLabel = breakdown.oneTimeBonusLabel,
                printedOvertimeAmount = breakdown.otAmount,
                printedTransportAllowance = breakdown.transportAmount,
                printedFoodAllowance = breakdown.foodAmount,
                printedGrossEarnings = breakdown.grossEarnings,
                printedAbsentDeduction = breakdown.absentDeduction,
                taxDeduction = breakdown.taxDeduction,
                fixedDeduction = breakdown.fixedDeduction,
                advanceDeduction = breakdown.advanceDeduction,
                advanceLabel = breakdown.advanceLabel,
                printedNetPayable = breakdown.netPayable,
                absentRule = activeConfig.absentRule,
                verified = true,
                note = "Saved from Calendar (${cycle.dates.size}d)"
            )
            repository.upsertPayslipForMonth(slip, markDirty = true)
            _snackbarMessage.value = "Saved ${cycle.monthTitle}"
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
            val baseConfig = repository.getPayrollConfigOnce()
            val revisions = repository.getAllSalaryRevisionsOnce()
            val cycle = PayCycleDateHelper.generateCycle(year, month1Based, baseConfig.cycleStartDay)
            val activeConfig = PayrollCalculator.effectiveConfigForMonth(baseConfig, revisions, cycle.monthOrder)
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
            repository.upsertPayslipForMonth(slip, markDirty = true)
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
            _snackbarMessage.value = "Cleared local payslips & calendar logs"
        }
    }

    fun backupToCloud() {
        val uid = activeUserId.value
        if (uid.isNullOrBlank()) {
            _backupStatusMessage.value = "Sign in with Google first to sync with Cloud."
            return
        }
        viewModelScope.launch {
            pushLocalCacheToCloudInternal(uid = uid, userInitiated = true)
        }
    }

    fun restoreFromCloud() {
        val uid = activeUserId.value
        if (uid.isNullOrBlank()) {
            _backupStatusMessage.value = "Sign in with Google first to restore from Cloud."
            return
        }
        if (!isOnline.value) {
            _backupStatusMessage.value = "You're offline. Connect to the internet to restore from Cloud."
            return
        }
        viewModelScope.launch {
            syncMutex.withLock {
                isSyncingNow.value = true
                _backupStatusMessage.value = "Restoring from Cloud..."
                try {
                    val result = cloudRepositoryProvider().fetchCloudSnapshotOnce(uid)
                    result.fold(
                        onSuccess = { snapshot ->
                            if (snapshot.config == null &&
                                snapshot.payslips.isEmpty() &&
                                snapshot.attendanceDays.isEmpty() &&
                                snapshot.salaryRevisions.isEmpty()
                            ) {
                                _backupStatusMessage.value = "No cloud backup found yet. Tap 'Sync Now' first."
                                return@fold
                            }
                            if (snapshot.config != null) {
                                repository.restoreConfigFromCloud(snapshot.config)
                            }
                            if (snapshot.salaryRevisions.isNotEmpty()) {
                                repository.replaceSalaryRevisionsFromCloud(snapshot.salaryRevisions)
                            }
                            val activeConfig = repository.getPayrollConfigOnce()
                            if (snapshot.payslips.isNotEmpty()) {
                                repository.replacePayslipsFromCloud(snapshot.payslips, activeConfig)
                            }
                            if (snapshot.attendanceDays.isNotEmpty()) {
                                repository.replaceAttendanceFromCloud(snapshot.attendanceDays)
                            }
                            repository.markSynced(uid)
                            val cfgLabel = if (snapshot.config != null) "config, " else ""
                            _backupStatusMessage.value =
                                "Restored ${cfgLabel}${snapshot.payslips.size} payslips, ${snapshot.attendanceDays.size} days & ${snapshot.salaryRevisions.size} raises!"
                        },
                        onFailure = { err ->
                            _backupStatusMessage.value = "Restore failed: ${err.message ?: "Check connection"}"
                        }
                    )
                } finally {
                    isSyncingNow.value = false
                }
            }
        }
    }

    class Factory(
        private val appContext: Context,
        private val repository: PayslipRepository,
        private val cloudRepositoryProvider: () -> CloudBackupRepository,
        private val networkMonitor: NetworkMonitor,
        private val initialUserId: String?,
        private val initialDisplayName: String,
        private val initialUserEmail: String = "",
        private val initialEmailVerified: Boolean = false
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PayslipViewModel(
                appContext = appContext.applicationContext,
                repository = repository,
                cloudRepositoryProvider = cloudRepositoryProvider,
                networkMonitor = networkMonitor,
                initialUserId = initialUserId,
                initialDisplayName = initialDisplayName,
                initialUserEmail = initialUserEmail,
                initialEmailVerified = initialEmailVerified
            ) as T
        }
    }

    private companion object {
        const val TAG = "PayslipViewModel"
    }
}
