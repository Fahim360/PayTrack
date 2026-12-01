package com.example.paytrack.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PayslipRepository(private val dao: PayslipDao) {
    val payrollConfig: Flow<PayrollConfigEntity> = dao.observePayrollConfig()
        .map { it ?: PayrollConfigEntity() }

    val allPayslips: Flow<List<PayslipEntity>> = dao.observeAllPayslips()
    val allAttendanceDays: Flow<List<AttendanceDayEntity>> = dao.observeAllAttendanceDays()
    val allTransactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()
    val allSalaryRevisions: Flow<List<SalaryRevisionEntity>> = dao.observeAllSalaryRevisions()
    val allMonthlyAdjustments: Flow<List<MonthlyAdjustmentEntity>> = dao.observeAllMonthlyAdjustments()
    val syncMetadata: Flow<SyncMetadataEntity> = dao.observeSyncMetadata()
        .map { it ?: SyncMetadataEntity() }

    suspend fun initializeIfFirstLaunch(defaultEmployeeName: String) {
        if (dao.countPayrollConfig() == 0) {
            val cleanConfig = PayrollConfigEntity(
                employeeName = defaultEmployeeName.trim()
            )
            dao.upsertPayrollConfig(cleanConfig)
        }
        if (dao.getSyncMetadataOnce() == null) {
            dao.upsertSyncMetadata(SyncMetadataEntity())
        }
    }

    suspend fun resetForAccountSwitch(employeeName: String) {
        val currentCfg = dao.getPayrollConfigOnce()
        dao.clearAllPayslips()
        dao.clearAllAttendanceDays()
        dao.clearAllTransactions()
        dao.clearAllSalaryRevisions()
        dao.clearAllMonthlyAdjustments()
        dao.clearPendingDeletedPayslips()
        dao.clearPendingDeletedRevisions()
        dao.upsertPayrollConfig(
            PayrollConfigEntity(
                id = 1,
                employeeName = employeeName.trim(),
                autoCheckUpdates = currentCfg?.autoCheckUpdates ?: true
            )
        )
        dao.upsertSyncMetadata(SyncMetadataEntity())
    }

    suspend fun applyImportedBackup(bundle: ImportedBackupBundle) {
        if (bundle.config != null) {
            dao.upsertPayrollConfig(bundle.config.copy(id = 1))
        }
        if (bundle.revisions.isNotEmpty()) {
            dao.clearAllSalaryRevisions()
            dao.clearPendingDeletedRevisions()
            dao.insertAllSalaryRevisions(bundle.revisions)
        }
        if (bundle.payslips.isNotEmpty()) {
            dao.clearAllPayslips()
            dao.clearPendingDeletedPayslips()
            dao.insertAll(bundle.payslips)
        }
        if (bundle.attendanceDays.isNotEmpty()) {
            dao.clearAllAttendanceDays()
            dao.upsertAllAttendanceDays(bundle.attendanceDays)
        }
        if (bundle.monthlyAdjustments.isNotEmpty()) {
            dao.clearAllMonthlyAdjustments()
            dao.insertAllMonthlyAdjustments(bundle.monthlyAdjustments)
        }
        markPendingSync()
    }

    suspend fun getSyncMetadataOnce(): SyncMetadataEntity {
        return dao.getSyncMetadataOnce() ?: SyncMetadataEntity()
    }

    suspend fun markPendingSync() {
        val current = getSyncMetadataOnce()
        dao.upsertSyncMetadata(current.copy(id = 1, hasPendingChanges = true))
    }

    suspend fun markSynced(userId: String) {
        dao.upsertSyncMetadata(
            SyncMetadataEntity(
                id = 1,
                hasPendingChanges = false,
                lastSyncedAtMillis = System.currentTimeMillis(),
                lastSyncedUserId = userId
            )
        )
    }

    suspend fun getPendingDeletedMonthOrdersOnce(): List<Int> {
        return dao.getPendingDeletedPayslipsOnce().map { it.monthOrder }
    }

    suspend fun clearPendingDeletedMonthOrder(monthOrder: Int) {
        dao.removePendingDeletedPayslip(monthOrder)
    }

    suspend fun getPendingDeletedRevisionOrdersOnce(): List<Int> {
        return dao.getPendingDeletedRevisionsOnce().map { it.effectiveMonthOrder }
    }

    suspend fun clearPendingDeletedRevisionOrder(effectiveMonthOrder: Int) {
        dao.removePendingDeletedRevision(effectiveMonthOrder)
    }

    suspend fun getPayrollConfigOnce(): PayrollConfigEntity {
        return dao.getPayrollConfigOnce() ?: PayrollConfigEntity()
    }

    suspend fun savePayrollConfig(config: PayrollConfigEntity, markDirty: Boolean = true) {
        dao.upsertPayrollConfig(config.copy(id = 1))
        if (markDirty) markPendingSync()
    }

    suspend fun getAllPayslipsOnce(): List<PayslipEntity> = dao.getAllPayslipsOnce()

    suspend fun getAllAttendanceDaysOnce(): List<AttendanceDayEntity> = dao.getAllAttendanceDaysOnce()

    suspend fun getAllTransactionsOnce(): List<TransactionEntity> = dao.getAllTransactionsOnce()

    suspend fun upsertPayslipForMonth(payslip: PayslipEntity, markDirty: Boolean = true) {
        val existing = dao.getPayslipByMonthOrder(payslip.monthOrder)
        if (existing != null) {
            dao.insertPayslip(payslip.copy(id = existing.id))
        } else {
            dao.insertPayslip(payslip)
        }
        dao.removePendingDeletedPayslip(payslip.monthOrder)
        if (markDirty) markPendingSync()
    }

    suspend fun deletePayslip(id: Int): Int? {
        val existing = dao.getPayslipById(id)
        dao.deletePayslipById(id)
        if (existing != null) {
            dao.upsertPendingDeletedPayslip(PendingDeletedPayslipEntity(existing.monthOrder))
            markPendingSync()
        }
        return existing?.monthOrder
    }

    suspend fun insertTransaction(transaction: TransactionEntity) {
        dao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(id: Int) {
        dao.deleteTransactionById(id)
    }

    suspend fun getAllSalaryRevisionsOnce(): List<SalaryRevisionEntity> = dao.getAllSalaryRevisionsOnce()

    suspend fun upsertSalaryRevision(revision: SalaryRevisionEntity, markDirty: Boolean = true) {
        dao.upsertSalaryRevision(revision)
        dao.removePendingDeletedRevision(revision.effectiveMonthOrder)
        if (markDirty) markPendingSync()
    }

    suspend fun deleteSalaryRevision(monthOrder: Int) {
        dao.deleteSalaryRevision(monthOrder)
        dao.upsertPendingDeletedRevision(PendingDeletedRevisionEntity(monthOrder))
        markPendingSync()
    }

    suspend fun clearAllLocalRecords() {
        dao.clearAllPayslips()
        dao.clearAllAttendanceDays()
        dao.clearAllTransactions()
        dao.clearAllSalaryRevisions()
        dao.clearAllMonthlyAdjustments()
        dao.clearPendingDeletedPayslips()
        dao.clearPendingDeletedRevisions()
    }

    suspend fun getAllMonthlyAdjustmentsOnce(): List<MonthlyAdjustmentEntity> = dao.getAllMonthlyAdjustmentsOnce()

    suspend fun upsertMonthlyAdjustment(item: MonthlyAdjustmentEntity) {
        dao.upsertMonthlyAdjustment(item)
    }

    suspend fun deleteMonthlyAdjustment(monthOrder: Int) {
        dao.deleteMonthlyAdjustment(monthOrder)
    }

    suspend fun restoreConfigFromCloud(cloud: CloudPayrollConfig) {
        val currentLocal = dao.getPayrollConfigOnce()
        val modeParts = cloud.allowanceMode.split("|")
        val tMode = modeParts.getOrNull(0)?.takeIf { it == "MONTHLY" || it == "DAILY" } ?: "DAILY"
        val fMode = modeParts.getOrNull(1)?.takeIf { it == "MONTHLY" || it == "DAILY" } ?: "DAILY"
        dao.upsertPayrollConfig(
            PayrollConfigEntity(
                id = 1,
                companyId = cloud.companyId ?: "",
                companyName = cloud.companyName,
                employeeName = cloud.employeeName,
                employeeId = cloud.employeeId,
                section = cloud.section,
                designation = cloud.designation,
                payGroup = cloud.payGroup,
                currencySymbol = cloud.currencySymbol.ifBlank { "৳" },
                basicSalary = cloud.basicSalary,
                houseRent = cloud.houseRent,
                medicalAllowance = cloud.medicalAllowance,
                otherFixedAllowance = cloud.otherAllowance,
                attendanceBonus = cloud.attendanceBonus,
                otDivisor = cloud.otDivisor,
                customOtRate = cloud.otRate,
                transportMode = tMode,
                transportRate = cloud.transportRate,
                foodMode = fMode,
                foodRate = cloud.foodRate,
                cycleStartDay = cloud.cycleStartDay.toInt().coerceIn(1, 28),
                weeklyOffDay = cloud.weeklyOffDay,
                absentRule = cloud.absentRule,
                taxPercent = cloud.taxPercent,
                fixedDeduction = cloud.fixedDeduction,
                githubRepo = currentLocal?.githubRepo ?: com.example.paytrack.BuildConfig.GITHUB_RELEASE_REPO,
                autoCheckUpdates = currentLocal?.autoCheckUpdates ?: true
            )
        )
    }

    suspend fun replacePayslipsFromCloud(cloudSlips: List<CloudPayslip>, activeConfig: PayrollConfigEntity) {
        if (cloudSlips.isEmpty()) return
        dao.clearAllPayslips()
        val entities = cloudSlips.map { cloud -> mapCloudPayslipToEntity(cloud, activeConfig) }
        dao.insertAll(entities)
    }

    suspend fun replaceSalaryRevisionsFromCloud(cloudRevisions: List<CloudSalaryRevision>) {
        dao.clearAllSalaryRevisions()
        dao.clearPendingDeletedRevisions()
        if (cloudRevisions.isEmpty()) return
        val entities = cloudRevisions.map { mapCloudSalaryRevisionToEntity(it) }
        dao.insertAllSalaryRevisions(entities)
    }

    /**
     * Merges remote cloud records (e.g., from PayTrack-Web) into the local Room cache without
     * marking local changes dirty, preventing write-back echo loops.
     * Returns true if any local Room row was inserted, updated, or deleted.
     */
    suspend fun mergeCloudCacheIntoLocal(
        cloudConfig: CloudPayrollConfig?,
        cloudSlips: List<CloudPayslip>,
        cloudDays: List<CloudAttendanceDay>,
        cloudRevisions: List<CloudSalaryRevision> = emptyList(),
        reconcileRemoteDeletions: Boolean = false
    ): Boolean {
        var changed = false

        if (cloudConfig != null) {
            val currentLocal = dao.getPayrollConfigOnce()
            val mappedConfig = mapCloudConfigToEntity(cloudConfig, currentLocal)
            if (currentLocal != mappedConfig) {
                dao.upsertPayrollConfig(mappedConfig)
                changed = true
            }
        }

        val activeConfig = getPayrollConfigOnce()
        val pendingDeletedRevisions = getPendingDeletedRevisionOrdersOnce().toSet()
        val existingRevisionsByOrder = dao.getAllSalaryRevisionsOnce().associateBy { it.effectiveMonthOrder }
        val remoteRevisionOrders = mutableSetOf<Int>()
        for (cloudRev in cloudRevisions) {
            val order = cloudRev.effectiveMonthOrder.toInt()
            remoteRevisionOrders.add(order)
            if (order in pendingDeletedRevisions) continue
            val mapped = mapCloudSalaryRevisionToEntity(cloudRev)
            if (existingRevisionsByOrder[order] != mapped) {
                dao.upsertSalaryRevision(mapped)
                changed = true
            }
        }
        if (reconcileRemoteDeletions && cloudConfig != null) {
            for (localRev in existingRevisionsByOrder.values) {
                if (localRev.effectiveMonthOrder !in remoteRevisionOrders && localRev.effectiveMonthOrder !in pendingDeletedRevisions) {
                    dao.deleteSalaryRevision(localRev.effectiveMonthOrder)
                    changed = true
                }
            }
        }

        val currentRevisions = dao.getAllSalaryRevisionsOnce()
        val pendingDeletes = getPendingDeletedMonthOrdersOnce().toSet()
        val existingSlipsByOrder = dao.getAllPayslipsOnce().associateBy { it.monthOrder }
        val remoteSlipOrders = mutableSetOf<Int>()
        for (cloud in cloudSlips) {
            val order = cloud.monthOrder.toInt()
            remoteSlipOrders.add(order)
            if (order in pendingDeletes) continue
            val effectiveCfg = PayrollCalculator.effectiveConfigForMonth(activeConfig, currentRevisions, order)
            val mapped = mapCloudPayslipToEntity(cloud, effectiveCfg)
            val existing = existingSlipsByOrder[order]
            if (existing != null) {
                val merged = mapped.copy(
                    id = existing.id,
                    note = existing.note.ifBlank { mapped.note }
                )
                if (hasPayslipChanged(existing, merged)) {
                    dao.insertPayslip(merged)
                    changed = true
                }
            } else {
                dao.insertPayslip(mapped)
                changed = true
            }
        }
        if (reconcileRemoteDeletions && cloudConfig != null) {
            for (localSlip in existingSlipsByOrder.values) {
                if (localSlip.monthOrder !in remoteSlipOrders && localSlip.monthOrder !in pendingDeletes) {
                    dao.deletePayslipById(localSlip.id)
                    changed = true
                }
            }
        }

        if (cloudDays.isNotEmpty()) {
            val existingDaysByKey = dao.getAllAttendanceDaysOnce().associateBy { it.dateKey }
            val updatedDays = mutableListOf<AttendanceDayEntity>()
            for (cloudDay in cloudDays) {
                val mapped = AttendanceDayEntity(
                    dateKey = cloudDay.dateKey,
                    status = cloudDay.status,
                    otHours = cloudDay.otHours,
                    note = cloudDay.note
                )
                if (existingDaysByKey[cloudDay.dateKey] != mapped) {
                    updatedDays.add(mapped)
                }
            }
            if (updatedDays.isNotEmpty()) {
                dao.upsertAllAttendanceDays(updatedDays)
                changed = true
            }
        }

        return changed
    }

    private fun mapCloudConfigToEntity(
        cloud: CloudPayrollConfig,
        currentLocal: PayrollConfigEntity?
    ): PayrollConfigEntity {
        val modeParts = cloud.allowanceMode.split("|")
        val tMode = modeParts.getOrNull(0)?.takeIf { it == "MONTHLY" || it == "DAILY" } ?: "DAILY"
        val fMode = modeParts.getOrNull(1)?.takeIf { it == "MONTHLY" || it == "DAILY" } ?: "DAILY"
        return PayrollConfigEntity(
            id = 1,
            companyId = cloud.companyId ?: "",
            companyName = cloud.companyName,
            employeeName = cloud.employeeName,
            employeeId = cloud.employeeId,
            section = cloud.section,
            designation = cloud.designation,
            payGroup = cloud.payGroup,
            currencySymbol = cloud.currencySymbol.ifBlank { "৳" },
            basicSalary = cloud.basicSalary,
            houseRent = cloud.houseRent,
            medicalAllowance = cloud.medicalAllowance,
            otherFixedAllowance = cloud.otherAllowance,
            attendanceBonus = cloud.attendanceBonus,
            otDivisor = cloud.otDivisor,
            customOtRate = cloud.otRate,
            transportMode = tMode,
            transportRate = cloud.transportRate,
            foodMode = fMode,
            foodRate = cloud.foodRate,
            cycleStartDay = cloud.cycleStartDay.toInt().coerceIn(1, 28),
            weeklyOffDay = cloud.weeklyOffDay,
            absentRule = cloud.absentRule,
            taxPercent = cloud.taxPercent,
            fixedDeduction = cloud.fixedDeduction,
            githubRepo = currentLocal?.githubRepo ?: com.example.paytrack.BuildConfig.GITHUB_RELEASE_REPO,
            autoCheckUpdates = currentLocal?.autoCheckUpdates ?: true
        )
    }

    private fun mapCloudSalaryRevisionToEntity(cloud: CloudSalaryRevision): SalaryRevisionEntity {
        return SalaryRevisionEntity(
            effectiveMonthOrder = cloud.effectiveMonthOrder.toInt(),
            effectiveLabel = cloud.effectiveLabel,
            basicSalary = cloud.basicSalary,
            houseRent = cloud.houseRent,
            medicalAllowance = cloud.medicalAllowance,
            otherFixedAllowance = cloud.otherFixedAllowance,
            otDivisor = cloud.otDivisor,
            customOtRate = cloud.customOtRate,
            transportRate = cloud.transportRate,
            foodRate = cloud.foodRate,
            note = cloud.note
        )
    }

    private fun hasPayslipChanged(existing: PayslipEntity, incoming: PayslipEntity): Boolean {
        return existing.slipNumber != incoming.slipNumber ||
            existing.monthTitleEn != incoming.monthTitleEn ||
            existing.periodStart != incoming.periodStart ||
            existing.periodEnd != incoming.periodEnd ||
            existing.cycleCalendarDays != incoming.cycleCalendarDays ||
            existing.workingDays != incoming.workingDays ||
            existing.basicAbsentDays != incoming.basicAbsentDays ||
            existing.fridayDays != incoming.fridayDays ||
            existing.holidayDays != incoming.holidayDays ||
            existing.cOffDays != incoming.cOffDays ||
            existing.otHours != incoming.otHours ||
            existing.printedGrossEarnings != incoming.printedGrossEarnings ||
            existing.printedAbsentDeduction != incoming.printedAbsentDeduction ||
            existing.printedNetPayable != incoming.printedNetPayable
    }

    private fun mapCloudPayslipToEntity(
        cloud: CloudPayslip,
        activeConfig: PayrollConfigEntity
    ): PayslipEntity {
        val otRate = activeConfig.effectiveOtRate
        val otAmt = PayrollCalculator.round2(cloud.otHours * otRate)
        val transAmt = if (activeConfig.transportMode == "MONTHLY") {
            activeConfig.transportRate
        } else {
            PayrollCalculator.round2(cloud.workingDays * activeConfig.transportRate)
        }
        val foodAmt = if (activeConfig.foodMode == "MONTHLY") {
            activeConfig.foodRate
        } else {
            PayrollCalculator.round2(cloud.workingDays * activeConfig.foodRate)
        }
        return PayslipEntity(
            slipNumber = cloud.slipNumber,
            monthOrder = cloud.monthOrder.toInt(),
            monthTitleEn = cloud.monthLabel,
            periodStart = cloud.periodStart,
            periodEnd = cloud.periodEnd,
            cycleCalendarDays = cloud.cycleCalendarDays.toInt(),
            workingDays = cloud.workingDays,
            totalAbsentDays = cloud.basicAbsentDays,
            basicAbsentDays = cloud.basicAbsentDays,
            lateDays = 0.0,
            fridayDays = cloud.fridayDays,
            holidayDays = cloud.holidayDays,
            cOffDays = cloud.cOffDays,
            adjustmentDays = 0.0,
            otHours = cloud.otHours,
            payableDays = cloud.workingDays + cloud.fridayDays + cloud.holidayDays + cloud.cOffDays,
            basicSalary = activeConfig.basicSalary,
            houseRent = activeConfig.houseRent,
            medicalAllowance = activeConfig.medicalAllowance,
            otRate = otRate,
            transportDailyRate = activeConfig.transportRate,
            foodDailyRate = activeConfig.foodRate,
            otherAllowance = activeConfig.otherFixedAllowance,
            attendanceBonus = 0.0,
            printedOvertimeAmount = otAmt,
            printedTransportAllowance = transAmt,
            printedFoodAllowance = foodAmt,
            printedGrossEarnings = cloud.grossEarnings,
            printedAbsentDeduction = cloud.absentDeduction,
            printedNetPayable = cloud.netPayable,
            absentRule = activeConfig.absentRule,
            verified = true,
            note = "Synced from Cloud"
        )
    }

    suspend fun replaceAttendanceFromCloud(cloudDays: List<CloudAttendanceDay>) {
        if (cloudDays.isEmpty()) return
        val entities = cloudDays.map {
            AttendanceDayEntity(
                dateKey = it.dateKey,
                status = it.status,
                otHours = it.otHours,
                note = it.note
            )
        }
        dao.upsertAllAttendanceDays(entities)
    }

    suspend fun replaceTransactionsFromCloud(cloudTxs: List<CloudTransaction>) {
        if (cloudTxs.isEmpty()) return
        dao.clearAllTransactions()
        val entities = cloudTxs.map {
            TransactionEntity(
                merchant = it.merchant,
                amount = it.amount,
                category = it.category,
                dateKey = it.dateKey,
                suggestedByAi = it.suggestedByAi,
                aiConfidence = if (it.suggestedByAi) 0.9 else 0.0,
                note = it.note
            )
        }
        dao.insertAllTransactions(entities)
    }

    suspend fun upsertAttendanceDay(day: AttendanceDayEntity, markDirty: Boolean = true) {
        dao.upsertAttendanceDay(day)
        if (markDirty) markPendingSync()
    }

    suspend fun batchUpsertAttendanceDays(days: List<AttendanceDayEntity>, markDirty: Boolean = true) {
        if (days.isEmpty()) return
        dao.upsertAllAttendanceDays(days)
        if (markDirty) markPendingSync()
    }
}
