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

    fun observeCloudPayslips(userId: String): Flow<List<CloudPayslip>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch" }
        val path = "users/$uid/payslips"
        emitAll(
            db.collection("users").document(uid).collection("payslips")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudPayslip::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.monthOrder }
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
                        "slipNumber" to slip.slipNumber.take(60),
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
                        "absentDeduction" to slip.printedAbsentDeduction.coerceAtLeast(0.0),
                        "netPayable" to slip.printedNetPayable.coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                } else {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "slipNumber" to slip.slipNumber.take(60),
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
                        "absentDeduction" to slip.printedAbsentDeduction.coerceAtLeast(0.0),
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
}
