package com.example.paytrack.data

import kotlinx.coroutines.flow.Flow

class PayslipRepository(private val dao: PayslipDao) {
    val allPayslips: Flow<List<PayslipEntity>> = dao.observeAllPayslips()
    val allAttendanceDays: Flow<List<AttendanceDayEntity>> = dao.observeAllAttendanceDays()

    suspend fun seedIfEmpty() {
        if (dao.countPayslips() < 6) {
            dao.clearAllPayslips()
            dao.insertAll(PayrollCalculator.initialTexFastenersPayslips())
        }
        if (dao.countAttendanceDays() == 0) {
            dao.upsertAllAttendanceDays(PayrollCalculator.initialSeptemberAndOctoberAttendance())
        }
    }

    suspend fun getAllPayslipsOnce(): List<PayslipEntity> = dao.getAllPayslipsOnce()

    suspend fun getAllAttendanceDaysOnce(): List<AttendanceDayEntity> = dao.getAllAttendanceDaysOnce()

    suspend fun insertPayslip(payslip: PayslipEntity) {
        dao.insertPayslip(payslip)
    }

    suspend fun replacePayslipsFromCloud(cloudSlips: List<CloudPayslip>) {
        if (cloudSlips.isEmpty()) return
        dao.clearAllPayslips()
        val entities = cloudSlips.map { cloud ->
            val otAmt = PayrollCalculator.round2(cloud.otHours * 66.83)
            val transAmt = PayrollCalculator.round2(cloud.workingDays * 15.0)
            val foodRate = if (cloud.monthOrder <= 202607) 45.0 else 50.0
            val foodAmt = PayrollCalculator.round2(cloud.workingDays * foodRate)
            PayslipEntity(
                slipNumber = cloud.slipNumber,
                monthOrder = cloud.monthOrder.toInt(),
                monthTitleBn = cloud.monthLabel,
                monthTitleEn = cloud.monthLabel,
                periodStart = cloud.periodStart,
                periodEnd = cloud.periodEnd,
                cycleCalendarDays = cloud.cycleCalendarDays.toInt(),
                workingDays = cloud.workingDays,
                totalAbsentDays = 0.0,
                basicAbsentDays = cloud.basicAbsentDays,
                lateDays = 0.0,
                fridayDays = cloud.fridayDays,
                holidayDays = cloud.holidayDays,
                cOffDays = cloud.cOffDays,
                adjustmentDays = cloud.cOffDays,
                otHours = cloud.otHours,
                payableDays = cloud.workingDays + cloud.fridayDays + cloud.holidayDays + cloud.cOffDays,
                printedOvertimeAmount = otAmt,
                printedTransportAllowance = transAmt,
                printedFoodAllowance = foodAmt,
                printedGrossEarnings = cloud.grossEarnings,
                printedAbsentDeduction = cloud.absentDeduction,
                printedNetPayable = cloud.netPayable,
                verified = true,
                note = "Restored from Cloud Backup"
            )
        }
        dao.insertAll(entities)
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

    suspend fun upsertAttendanceDay(day: AttendanceDayEntity) {
        dao.upsertAttendanceDay(day)
    }

    suspend fun deletePayslip(id: Int) {
        dao.deletePayslipById(id)
    }
}
