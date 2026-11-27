package com.example.paytrack.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PayslipDao {
    @Query("SELECT * FROM payslips ORDER BY monthOrder DESC")
    fun observeAllPayslips(): Flow<List<PayslipEntity>>

    @Query("SELECT * FROM payslips ORDER BY monthOrder DESC")
    suspend fun getAllPayslipsOnce(): List<PayslipEntity>

    @Query("SELECT COUNT(*) FROM payslips")
    suspend fun countPayslips(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayslip(payslip: PayslipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payslips: List<PayslipEntity>)

    @Query("DELETE FROM payslips")
    suspend fun clearAllPayslips()

    @Query("DELETE FROM payslips WHERE id = :id")
    suspend fun deletePayslipById(id: Int)

    @Query("SELECT * FROM attendance_days ORDER BY dateKey ASC")
    fun observeAllAttendanceDays(): Flow<List<AttendanceDayEntity>>

    @Query("SELECT * FROM attendance_days ORDER BY dateKey ASC")
    suspend fun getAllAttendanceDaysOnce(): List<AttendanceDayEntity>

    @Query("SELECT COUNT(*) FROM attendance_days")
    suspend fun countAttendanceDays(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceDay(day: AttendanceDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllAttendanceDays(days: List<AttendanceDayEntity>)
}
