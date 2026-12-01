package com.example.paytrack.data

import android.content.Context
import com.example.paytrack.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudBackupRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCloudConfig(userId: String): Flow<CloudPayrollConfig?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch" }
        val path = "users/$uid/config/default"
        emitAll(
            db.collection("users").document(uid).collection("config").document("default")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CloudPayrollConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudPayslips(userId: String): Flow<List<CloudPayslip>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch" }
        val path = "users/$uid/payslips"
        emitAll(
            db.collection("users").document(uid).collection("payslips")
                .snapshots()
                .map { snapshot ->
                    val allSlips = snapshot.toObjects(
                        CloudPayslip::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    // Prefer canonical slip_ doc if both slip_ and legacy web month_ exist
                    val deduped = linkedMapOf<Long, CloudPayslip>()
                    for (slip in allSlips) {
                        val existing = deduped[slip.monthOrder]
                        if (existing == null || slip.id.startsWith("slip_")) {
                            deduped[slip.monthOrder] = slip
                        }
                    }
                    deduped.values.sortedByDescending { it.monthOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudAttendanceDays(userId: String): Flow<List<CloudAttendanceDay>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch" }
        val path = "users/$uid/attendance_days"
        emitAll(
            db.collection("users").document(uid).collection("attendance_days")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudAttendanceDay::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dateKey }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun backupConfigToCloud(
        userId: String,
        config: PayrollConfigEntity
    ): Result<Unit> {
        var docPath = "users/$userId/config/default"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            val docRef = db.collection("users").document(uid)
                .collection("config").document("default")
            docPath = docRef.path

            val safeWeeklyOff = if (config.weeklyOffDay in setOf("FRIDAY", "SATURDAY", "SUNDAY")) {
                config.weeklyOffDay
            } else {
                "FRIDAY"
            }
            val safeAbsentRule = if (config.absentRule in setOf("BASIC_CYCLE_DAYS", "BASIC_30_DAYS", "GROSS_CYCLE_DAYS", "GROSS_30_DAYS")) {
                config.absentRule
            } else {
                "BASIC_CYCLE_DAYS"
            }
            val safeCurrency = config.currencySymbol.trim().ifEmpty { "৳" }.take(8)
            val existingSnap = docRef.get().await()

            val commonFields = mapOf(
                "companyId" to config.companyId.trim().take(100),
                "companyName" to config.companyName.take(100),
                "employeeName" to config.employeeName.take(100),
                "employeeId" to config.employeeId.take(60),
                "section" to config.section.take(80),
                "designation" to config.designation.take(100),
                "payGroup" to config.payGroup.take(80),
                "currencySymbol" to safeCurrency,
                "basicSalary" to config.basicSalary.coerceAtLeast(0.0),
                "houseRent" to config.houseRent.coerceAtLeast(0.0),
                "medicalAllowance" to config.medicalAllowance.coerceAtLeast(0.0),
                "otherAllowance" to config.otherFixedAllowance.coerceAtLeast(0.0),
                "attendanceBonus" to config.attendanceBonus.coerceAtLeast(0.0),
                "otRate" to config.effectiveOtRate.coerceAtLeast(0.0),
                "otDivisor" to config.otDivisor.coerceAtLeast(0.0),
                "transportRate" to config.transportRate.coerceAtLeast(0.0),
                "foodRate" to config.foodRate.coerceAtLeast(0.0),
                "allowanceMode" to config.allowanceModePacked,
                "cycleStartDay" to config.cycleStartDay.coerceIn(1, 28).toLong(),
                "weeklyOffDay" to safeWeeklyOff,
                "absentRule" to safeAbsentRule,
                "taxPercent" to config.taxPercent.coerceIn(0.0, 60.0),
                "fixedDeduction" to config.fixedDeduction.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            try {
                if (existingSnap.exists()) {
                    docRef.update(commonFields).await()
                } else {
                    val createPayload = commonFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
            } catch (writeErr: FirebaseFirestoreException) {
                if (writeErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    val legacyFields = commonFields - setOf("companyId", "section", "payGroup")
                    if (existingSnap.exists()) {
                        docRef.update(legacyFields).await()
                    } else {
                        val createPayload = legacyFields + mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        docRef.set(createPayload).await()
                    }
                } else {
                    throw writeErr
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun backupPayslipsToCloud(
        userId: String,
        payslips: List<PayslipEntity>
    ): Result<Int> {
        var docPath = "users/$userId/payslips"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            var count = 0
            for (slip in payslips) {
                val safeDocId = "slip_${slip.monthOrder}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val docRef = db.collection("users").document(uid)
                    .collection("payslips").document(safeDocId)
                docPath = docRef.path
                val existingSnap = docRef.get().await()
                if (existingSnap.exists()) {
                    val updatePayload = mapOf(
                        "slipNumber" to slip.slipNumber.take(60).ifBlank { "SLIP-${slip.monthOrder}" },
                        "monthOrder" to slip.monthOrder.toLong(),
                        "monthLabel" to slip.monthTitleEn.take(60),
                        "periodStart" to slip.periodStart.take(30),
                        "periodEnd" to slip.periodEnd.take(30),
                        "cycleCalendarDays" to slip.cycleCalendarDays.coerceIn(28, 31).toLong(),
                        "workingDays" to slip.workingDays.coerceAtLeast(0.0),
                        "basicAbsentDays" to slip.basicAbsentDays.coerceAtLeast(0.0),
                        "fridayDays" to slip.fridayDays.coerceAtLeast(0.0),
                        "holidayDays" to slip.holidayDays.coerceAtLeast(0.0),
                        "cOffDays" to slip.cOffDays.coerceAtLeast(0.0),
                        "otHours" to slip.otHours.coerceAtLeast(0.0),
                        "grossEarnings" to slip.printedGrossEarnings.coerceAtLeast(0.0),
                        "absentDeduction" to slip.totalDeductions.coerceAtLeast(0.0),
                        "netPayable" to slip.printedNetPayable.coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                } else {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "slipNumber" to slip.slipNumber.take(60).ifBlank { "SLIP-${slip.monthOrder}" },
                        "monthOrder" to slip.monthOrder.toLong(),
                        "monthLabel" to slip.monthTitleEn.take(60),
                        "periodStart" to slip.periodStart.take(30),
                        "periodEnd" to slip.periodEnd.take(30),
                        "cycleCalendarDays" to slip.cycleCalendarDays.coerceIn(28, 31).toLong(),
                        "workingDays" to slip.workingDays.coerceAtLeast(0.0),
                        "basicAbsentDays" to slip.basicAbsentDays.coerceAtLeast(0.0),
                        "fridayDays" to slip.fridayDays.coerceAtLeast(0.0),
                        "holidayDays" to slip.holidayDays.coerceAtLeast(0.0),
                        "cOffDays" to slip.cOffDays.coerceAtLeast(0.0),
                        "otHours" to slip.otHours.coerceAtLeast(0.0),
                        "grossEarnings" to slip.printedGrossEarnings.coerceAtLeast(0.0),
                        "absentDeduction" to slip.totalDeductions.coerceAtLeast(0.0),
                        "netPayable" to slip.printedNetPayable.coerceAtLeast(0.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun backupAttendanceDaysToCloud(
        userId: String,
        days: List<AttendanceDayEntity>
    ): Result<Int> {
        var docPath = "users/$userId/attendance_days"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            var count = 0
            val allowedStatuses = setOf("PRESENT", "FRIDAY", "HOLIDAY", "COFF", "BASIC_ABSENT", "LATE")
            for (day in days) {
                val safeDocId = "day_${day.dateKey}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val docRef = db.collection("users").document(uid)
                    .collection("attendance_days").document(safeDocId)
                docPath = docRef.path
                val safeStatus = if (day.status in allowedStatuses) day.status else "PRESENT"
                val existingSnap = docRef.get().await()
                if (existingSnap.exists()) {
                    val updatePayload = mapOf(
                        "status" to safeStatus,
                        "otHours" to day.otHours.coerceIn(0.0, 24.0),
                        "note" to day.note.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                } else {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "dateKey" to day.dateKey.take(20),
                        "status" to safeStatus,
                        "otHours" to day.otHours.coerceIn(0.0, 24.0),
                        "note" to day.note.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCloudTransactions(userId: String): Flow<List<CloudTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch" }
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun backupTransactionsToCloud(
        userId: String,
        transactions: List<TransactionEntity>
    ): Result<Int> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            var count = 0
            for (tx in transactions) {
                val safeDocId = "tx_${tx.id}_${tx.dateKey}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val docRef = db.collection("users").document(uid)
                    .collection("transactions").document(safeDocId)
                docPath = docRef.path
                val existingSnap = docRef.get().await()
                val safeMerchant = tx.merchant.trim().ifBlank { "Transaction" }.take(140)
                val safeCategory = tx.category.trim().ifBlank { "Other" }.take(50)
                if (existingSnap.exists()) {
                    val updatePayload = mapOf(
                        "merchant" to safeMerchant,
                        "amount" to tx.amount.coerceAtLeast(0.0),
                        "category" to safeCategory,
                        "dateKey" to tx.dateKey.take(20),
                        "suggestedByAi" to tx.suggestedByAi,
                        "note" to tx.note.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                } else {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "merchant" to safeMerchant,
                        "amount" to tx.amount.coerceAtLeast(0.0),
                        "category" to safeCategory,
                        "dateKey" to tx.dateKey.take(20),
                        "suggestedByAi" to tx.suggestedByAi,
                        "note" to tx.note.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCloudSalaryRevisions(userId: String): Flow<List<CloudSalaryRevision>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch" }
        val path = "users/$uid/salary_revisions"
        emitAll(
            db.collection("users").document(uid).collection("salary_revisions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudSalaryRevision::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.effectiveMonthOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun backupSalaryRevisionsToCloud(
        userId: String,
        revisions: List<SalaryRevisionEntity>
    ): Result<Int> {
        var docPath = "users/$userId/salary_revisions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            var count = 0
            for (rev in revisions) {
                val safeOrder = rev.effectiveMonthOrder.coerceIn(200001, 210012)
                val safeDocId = "rev_$safeOrder".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val docRef = db.collection("users").document(uid)
                    .collection("salary_revisions").document(safeDocId)
                docPath = docRef.path
                val safeLabel = rev.effectiveLabel.trim().ifBlank { "Month $safeOrder" }.take(60)
                val existingSnap = docRef.get().await()
                val mutableFields = mapOf(
                    "effectiveLabel" to safeLabel,
                    "basicSalary" to rev.basicSalary.coerceAtLeast(0.0),
                    "houseRent" to rev.houseRent.coerceAtLeast(0.0),
                    "medicalAllowance" to rev.medicalAllowance.coerceAtLeast(0.0),
                    "otherFixedAllowance" to rev.otherFixedAllowance.coerceAtLeast(0.0),
                    "otDivisor" to rev.otDivisor.coerceAtLeast(0.0),
                    "customOtRate" to rev.customOtRate.coerceAtLeast(0.0),
                    "transportRate" to rev.transportRate.coerceAtLeast(0.0),
                    "foodRate" to rev.foodRate.coerceAtLeast(0.0),
                    "note" to rev.note.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingSnap.exists()) {
                    docRef.update(mutableFields).await()
                } else {
                    val createPayload = mutableFields + mapOf(
                        "userId" to uid,
                        "effectiveMonthOrder" to safeOrder.toLong(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSalaryRevisionFromCloud(
        userId: String,
        effectiveMonthOrder: Int
    ): Result<Unit> {
        val safeDocId = "rev_$effectiveMonthOrder".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val docRef = db.collection("users").document(userId)
            .collection("salary_revisions").document(safeDocId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePayslipFromCloud(
        userId: String,
        monthOrder: Int
    ): Result<Unit> {
        val safeDocId = "slip_$monthOrder".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val legacyDocId = "month_$monthOrder".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val docRef = db.collection("users").document(userId)
            .collection("payslips").document(safeDocId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            docRef.delete().await()
            // Also clean up any legacy web month_ document if present
            runCatching {
                db.collection("users").document(uid)
                    .collection("payslips").document(legacyDocId)
                    .delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchCloudSnapshotOnce(userId: String): Result<CloudCacheSnapshot> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            val userDoc = db.collection("users").document(uid)

            var configSnap = userDoc.collection("config").document("default").get().await()
            if (!configSnap.exists()) {
                val legacySnap = runCatching {
                    userDoc.collection("config").document("main").get().await()
                }.getOrNull()
                if (legacySnap != null && legacySnap.exists()) {
                    configSnap = legacySnap
                }
            }
            val cloudConfig = if (configSnap.exists()) {
                configSnap.toObject(
                    CloudPayrollConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val payslipsSnap = userDoc.collection("payslips").get().await()
            val rawSlips = payslipsSnap.toObjects(
                CloudPayslip::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val dedupedSlips = linkedMapOf<Long, CloudPayslip>()
            for (slip in rawSlips) {
                val existing = dedupedSlips[slip.monthOrder]
                if (existing == null || slip.id.startsWith("slip_")) {
                    dedupedSlips[slip.monthOrder] = slip
                }
            }
            val cloudPayslips = dedupedSlips.values.sortedByDescending { it.monthOrder }

            val attendanceSnap = userDoc.collection("attendance_days").get().await()
            val cloudDays = attendanceSnap.toObjects(
                CloudAttendanceDay::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.dateKey }

            val revisionsSnap = userDoc.collection("salary_revisions").get().await()
            val cloudRevisions = revisionsSnap.toObjects(
                CloudSalaryRevision::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.effectiveMonthOrder }

            Result.success(
                CloudCacheSnapshot(
                    config = cloudConfig,
                    payslips = cloudPayslips,
                    attendanceDays = cloudDays,
                    salaryRevisions = cloudRevisions
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, basePath)
            Result.failure(e)
        }
    }

    // --- Company Directory & Company Requests (Synced with PayTrack-Web) ---

    suspend fun fetchCompanies(includeArchived: Boolean = false): Result<List<CompanyProfile>> {
        val path = "companies"
        return try {
            val col = db.collection(path)
            val snap = if (includeArchived) {
                col.get().await()
            } else {
                col.whereEqualTo("isActive", true).get().await()
            }
            val list = snap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val name = (data["name"] as? String)?.trim().orEmpty()
                if (name.isEmpty()) return@mapNotNull null
                val rawGroups = (data["payGroups"] as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.take(40) }
                    ?.filter { it.isNotEmpty() }
                    ?.take(20)
                    ?: emptyList()
                CompanyProfile(
                    id = doc.id,
                    name = name,
                    currencySymbol = (data["currencySymbol"] as? String)?.trim()?.ifEmpty { "৳" } ?: "৳",
                    cycleStartDay = ((data["cycleStartDay"] as? Number)?.toInt() ?: 1).coerceIn(1, 28),
                    weeklyOffDay = when (data["weeklyOffDay"] as? String) {
                        "SATURDAY" -> "SATURDAY"
                        "SUNDAY" -> "SUNDAY"
                        else -> "FRIDAY"
                    },
                    otDivisor = ((data["otDivisor"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
                    customOtRate = ((data["customOtRate"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
                    absentRule = when (data["absentRule"] as? String) {
                        "BASIC_30_DAYS" -> "BASIC_30_DAYS"
                        "GROSS_CYCLE_DAYS" -> "GROSS_CYCLE_DAYS"
                        "GROSS_30_DAYS" -> "GROSS_30_DAYS"
                        else -> "BASIC_CYCLE_DAYS"
                    },
                    transportMode = if (data["transportMode"] == "MONTHLY") "MONTHLY" else "DAILY",
                    transportRate = ((data["transportRate"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
                    foodMode = if (data["foodMode"] == "MONTHLY") "MONTHLY" else "DAILY",
                    foodRate = ((data["foodRate"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
                    attendanceBonus = ((data["attendanceBonus"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
                    autoSyncBdHolidays = (data["autoSyncBdHolidays"] as? Boolean) ?: true,
                    payGroups = rawGroups,
                    isActive = (data["isActive"] as? Boolean) ?: true,
                    createdAt = timestampToMillis(data["createdAt"]),
                    updatedAt = timestampToMillis(data["updatedAt"])
                )
            }.sortedBy { it.name.lowercase() }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveCompany(input: CompanyProfile): Result<CompanyProfile> {
        val companyId = input.id.trim().ifEmpty { CompanyDirectoryHelper.slugifyCompanyId(input.name) }
        val path = "companies/$companyId"
        return try {
            requireUserId()
            val cleanName = input.name.trim().take(100)
            require(cleanName.length >= 2) { "Company name must be at least 2 characters." }
            val cleanCurrency = input.currencySymbol.trim().take(8).ifEmpty { "৳" }
            val safeCycle = input.cycleStartDay.coerceIn(1, 28)
            val safeWeeklyOff = if (input.weeklyOffDay in setOf("FRIDAY", "SATURDAY", "SUNDAY")) input.weeklyOffDay else "FRIDAY"
            val safeAbsentRule = if (input.absentRule in setOf("BASIC_CYCLE_DAYS", "BASIC_30_DAYS", "GROSS_CYCLE_DAYS", "GROSS_30_DAYS")) {
                input.absentRule
            } else {
                "BASIC_CYCLE_DAYS"
            }
            val safeTransportMode = if (input.transportMode == "MONTHLY") "MONTHLY" else "DAILY"
            val safeFoodMode = if (input.foodMode == "MONTHLY") "MONTHLY" else "DAILY"
            val cleanGroups = input.payGroups.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(20)

            val docRef = db.collection("companies").document(companyId)
            val existingSnap = docRef.get().await()

            val mutableFields = mapOf(
                "name" to cleanName,
                "currencySymbol" to cleanCurrency,
                "cycleStartDay" to safeCycle.toLong(),
                "weeklyOffDay" to safeWeeklyOff,
                "otDivisor" to input.otDivisor.coerceAtLeast(0.0),
                "customOtRate" to input.customOtRate.coerceAtLeast(0.0),
                "absentRule" to safeAbsentRule,
                "transportMode" to safeTransportMode,
                "transportRate" to input.transportRate.coerceAtLeast(0.0),
                "foodMode" to safeFoodMode,
                "foodRate" to input.foodRate.coerceAtLeast(0.0),
                "attendanceBonus" to input.attendanceBonus.coerceAtLeast(0.0),
                "autoSyncBdHolidays" to input.autoSyncBdHolidays,
                "payGroups" to cleanGroups,
                "isActive" to input.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingSnap.exists()) {
                docRef.update(mutableFields).await()
            } else {
                docRef.set(mutableFields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }

            val now = System.currentTimeMillis()
            Result.success(
                input.copy(
                    id = companyId,
                    name = cleanName,
                    currencySymbol = cleanCurrency,
                    cycleStartDay = safeCycle,
                    weeklyOffDay = safeWeeklyOff,
                    absentRule = safeAbsentRule,
                    transportMode = safeTransportMode,
                    foodMode = safeFoodMode,
                    payGroups = cleanGroups,
                    createdAt = if (existingSnap.exists()) timestampToMillis(existingSnap.get("createdAt")) else now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompany(companyId: String): Result<Unit> {
        val path = "companies/$companyId"
        return try {
            requireUserId()
            db.collection("companies").document(companyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchCompanyRequests(isAdmin: Boolean, userId: String): Result<List<CompanyRequest>> {
        val path = "company_requests"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            val col = db.collection(path)
            val snap = if (isAdmin) {
                col.get().await()
            } else {
                col.whereEqualTo("requestedByUid", uid).get().await()
            }
            val list = snap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                CompanyRequest(
                    id = doc.id,
                    companyName = (data["companyName"] as? String)?.trim().orEmpty(),
                    suggestedCycleStartDay = ((data["suggestedCycleStartDay"] as? Number)?.toInt() ?: 1).coerceIn(1, 28),
                    suggestedWeeklyOffDay = when (data["suggestedWeeklyOffDay"] as? String) {
                        "SATURDAY" -> "SATURDAY"
                        "SUNDAY" -> "SUNDAY"
                        else -> "FRIDAY"
                    },
                    note = (data["note"] as? String).orEmpty(),
                    requestedByUid = (data["requestedByUid"] as? String).orEmpty(),
                    requestedByName = (data["requestedByName"] as? String).orEmpty(),
                    status = CompanyRequestStatus.fromRaw(data["status"] as? String),
                    linkedCompanyId = (data["linkedCompanyId"] as? String).orEmpty(),
                    createdAt = timestampToMillis(data["createdAt"]),
                    updatedAt = timestampToMillis(data["updatedAt"])
                )
            }.sortedByDescending { it.createdAt }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun submitCompanyRequest(
        companyName: String,
        suggestedCycleStartDay: Int,
        suggestedWeeklyOffDay: String,
        note: String,
        requestedByUid: String,
        requestedByName: String
    ): Result<CompanyRequest> {
        val requestId = CompanyDirectoryHelper.createCompanyRequestId()
        val path = "company_requests/$requestId"
        return try {
            val uid = requireUserId()
            check(uid == requestedByUid) { "Authenticated user mismatch" }
            val cleanName = companyName.trim().take(100)
            require(cleanName.length >= 2) { "Company name must be at least 2 characters." }
            val safeCycle = suggestedCycleStartDay.coerceIn(1, 28)
            val safeOff = if (suggestedWeeklyOffDay in setOf("FRIDAY", "SATURDAY", "SUNDAY")) suggestedWeeklyOffDay else "FRIDAY"
            val cleanNote = note.trim().take(400)
            val cleanRequesterName = requestedByName.trim().take(100)

            val payload = mapOf(
                "companyName" to cleanName,
                "suggestedCycleStartDay" to safeCycle.toLong(),
                "suggestedWeeklyOffDay" to safeOff,
                "note" to cleanNote,
                "requestedByUid" to uid,
                "requestedByName" to cleanRequesterName,
                "status" to "PENDING",
                "linkedCompanyId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("company_requests").document(requestId).set(payload).await()
            val now = System.currentTimeMillis()
            Result.success(
                CompanyRequest(
                    id = requestId,
                    companyName = cleanName,
                    suggestedCycleStartDay = safeCycle,
                    suggestedWeeklyOffDay = safeOff,
                    note = cleanNote,
                    requestedByUid = uid,
                    requestedByName = cleanRequesterName,
                    status = CompanyRequestStatus.PENDING,
                    linkedCompanyId = "",
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCompanyRequestStatus(
        requestId: String,
        status: CompanyRequestStatus,
        linkedCompanyId: String = ""
    ): Result<Unit> {
        val path = "company_requests/$requestId"
        return try {
            requireUserId()
            db.collection("company_requests").document(requestId).update(
                mapOf(
                    "status" to status.name,
                    "linkedCompanyId" to linkedCompanyId.trim().take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompanyRequest(requestId: String): Result<Unit> {
        val path = "company_requests/$requestId"
        return try {
            requireUserId()
            db.collection("company_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun timestampToMillis(raw: Any?): Long = when (raw) {
        is com.google.firebase.Timestamp -> raw.toDate().time
        is Number -> raw.toLong()
        else -> System.currentTimeMillis()
    }
}

data class CloudCacheSnapshot(
    val config: CloudPayrollConfig?,
    val payslips: List<CloudPayslip>,
    val attendanceDays: List<CloudAttendanceDay>,
    val salaryRevisions: List<CloudSalaryRevision> = emptyList()
)
