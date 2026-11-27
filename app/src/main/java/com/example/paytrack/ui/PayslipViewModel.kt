package com.example.paytrack.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.paytrack.data.AttendanceDayEntity
import com.example.paytrack.data.CloudAttendanceDay
import com.example.paytrack.data.CloudBackupRepository
import com.example.paytrack.data.CloudPayslip
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.data.PayslipRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class PayslipViewModel(
    private val repository: PayslipRepository,
    private val cloudRepository: CloudBackupRepository,
    private val currentUserId: String
) : ViewModel() {

    val payslips: StateFlow<List<PayslipEntity>> = repository.allPayslips
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PayrollCalculator.initialTexFastenersPayslips()
        )

    val attendanceDays: StateFlow<List<AttendanceDayEntity>> = repository.allAttendanceDays
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PayrollCalculator.initialSeptemberAndOctoberAttendance()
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

    private val _backupStatusMessage = MutableStateFlow<String?>(null)
    val backupStatusMessage: StateFlow<String?> = _backupStatusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }

    fun saveAttendanceDay(day: AttendanceDayEntity) {
        viewModelScope.launch {
            repository.upsertAttendanceDay(day)
        }
    }

    fun backupToCloud() {
        viewModelScope.launch {
            _backupStatusMessage.value = "Backing up payslips and calendar to Cloud..."
            val currentPayslips = repository.getAllPayslipsOnce()
            val currentDays = repository.getAllAttendanceDaysOnce()

            val slipsResult = cloudRepository.backupPayslipsToCloud(currentUserId, currentPayslips)
            val daysResult = cloudRepository.backupAttendanceDaysToCloud(currentUserId, currentDays)

            if (slipsResult.isSuccess && daysResult.isSuccess) {
                _backupStatusMessage.value =
                    "Backed up ${slipsResult.getOrDefault(0)} payslips & ${daysResult.getOrDefault(0)} calendar days to Cloud!"
            } else {
                val err = slipsResult.exceptionOrNull()?.message
                    ?: daysResult.exceptionOrNull()?.message
                    ?: "Backup failed"
                _backupStatusMessage.value = "Backup error: $err"
            }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            val slipsState = cloudPayslipsState.value
            val daysState = cloudAttendanceState.value
            val cloudSlips = (slipsState as? UiState.Success)?.data.orEmpty()
            val cloudDays = (daysState as? UiState.Success)?.data.orEmpty()

            if (cloudSlips.isEmpty() && cloudDays.isEmpty()) {
                _backupStatusMessage.value = "No cloud backup found yet. Tap 'Backup Now' first."
                return@launch
            }
            if (cloudSlips.isNotEmpty()) {
                repository.replacePayslipsFromCloud(cloudSlips)
            }
            if (cloudDays.isNotEmpty()) {
                repository.replaceAttendanceFromCloud(cloudDays)
            }
            _backupStatusMessage.value =
                "Restored ${cloudSlips.size} payslips & ${cloudDays.size} calendar days from Cloud!"
        }
    }

    fun addCustomPayslip(
        monthTitleEn: String,
        monthTitleBn: String,
        slipNumber: String,
        periodStart: String,
        periodEnd: String,
        cycleCalendarDays: Int,
        workingDays: Double,
        basicAbsentDays: Double,
        fridayDays: Double,
        holidayDays: Double,
        cOffDays: Double,
        otHours: Double,
        basicSalary: Double,
        houseRent: Double,
        medicalAllowance: Double,
        otRate: Double,
        transportRate: Double,
        foodRate: Double
    ) {
        viewModelScope.launch {
            val otAmount = PayrollCalculator.round2(otHours * otRate)
            val transport = PayrollCalculator.round2(workingDays * transportRate)
            val food = PayrollCalculator.round2(workingDays * foodRate)
            val gross = PayrollCalculator.round2(
                basicSalary + houseRent + medicalAllowance + otAmount + transport + food
            )
            val absentDed = PayrollCalculator.calculateAbsentDeduction(
                basicSalary = basicSalary,
                cycleCalendarDays = cycleCalendarDays,
                basicAbsentDays = basicAbsentDays
            )
            val net = PayrollCalculator.round2(gross - absentDed)
            val payableDays = workingDays + fridayDays + holidayDays + cOffDays

            val entity = PayslipEntity(
                slipNumber = slipNumber.ifBlank { "SLIP/CUSTOM" },
                monthOrder = 202611,
                monthTitleBn = monthTitleBn.ifBlank { monthTitleEn },
                monthTitleEn = monthTitleEn,
                periodStart = periodStart,
                periodEnd = periodEnd,
                cycleCalendarDays = cycleCalendarDays,
                workingDays = workingDays,
                totalAbsentDays = basicAbsentDays,
                basicAbsentDays = basicAbsentDays,
                lateDays = 0.0,
                fridayDays = fridayDays,
                holidayDays = holidayDays,
                cOffDays = cOffDays,
                adjustmentDays = cOffDays,
                otHours = otHours,
                payableDays = payableDays,
                basicSalary = basicSalary,
                houseRent = houseRent,
                medicalAllowance = medicalAllowance,
                otRate = otRate,
                transportDailyRate = transportRate,
                foodDailyRate = foodRate,
                otherAllowance = 0.0,
                printedOvertimeAmount = otAmount,
                printedTransportAllowance = transport,
                printedFoodAllowance = food,
                printedGrossEarnings = gross,
                printedAbsentDeduction = absentDed,
                printedNetPayable = net,
                verified = true,
                note = "$cycleCalendarDays-day cycle"
            )
            repository.insertPayslip(entity)
        }
    }

    class Factory(
        private val repository: PayslipRepository,
        private val cloudRepository: CloudBackupRepository,
        private val currentUserId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PayslipViewModel(repository, cloudRepository, currentUserId) as T
        }
    }

    private companion object {
        const val TAG = "PayslipViewModel"
    }
}
