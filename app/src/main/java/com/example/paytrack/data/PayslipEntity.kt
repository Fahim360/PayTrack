package com.example.paytrack.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

@Entity(tableName = "payroll_config")
data class PayrollConfigEntity(
    @PrimaryKey val id: Int = 1,
    val companyId: String = "",
    val companyName: String = "",
    val employeeName: String = "",
    val employeeId: String = "",
    val section: String = "",
    val designation: String = "",
    val payGroup: String = "",
    val currencySymbol: String = "৳",
    val basicSalary: Double = 0.00,
    val houseRent: Double = 0.00,
    val medicalAllowance: Double = 0.00,
    val otherFixedAllowance: Double = 0.00,
    val attendanceBonus: Double = 0.00,
    val otDivisor: Double = 104.0,
    val customOtRate: Double = 0.00,
    val transportMode: String = "DAILY", // DAILY or MONTHLY
    val transportRate: Double = 0.00,
    val foodMode: String = "DAILY", // DAILY or MONTHLY
    val foodRate: Double = 0.00,
    val cycleStartDay: Int = 1, // 1..28
    val weeklyOffDay: String = "FRIDAY", // FRIDAY, SATURDAY, SUNDAY
    val absentRule: String = "BASIC_CYCLE_DAYS", // BASIC_CYCLE_DAYS, BASIC_30_DAYS, GROSS_CYCLE_DAYS, GROSS_30_DAYS
    val taxPercent: Double = 0.0,
    val fixedDeduction: Double = 0.0,
    val githubRepo: String = com.example.paytrack.BuildConfig.GITHUB_RELEASE_REPO,
    val autoCheckUpdates: Boolean = true
) {
    val fixedGross: Double
        get() = PayrollCalculator.round2(basicSalary + houseRent + medicalAllowance + otherFixedAllowance)

    val effectiveOtRate: Double
        get() = if (otDivisor > 0.0) PayrollCalculator.round2(basicSalary / otDivisor) else customOtRate

    val allowanceModePacked: String
        get() = "${if (transportMode == "MONTHLY") "MONTHLY" else "DAILY"}|${if (foodMode == "MONTHLY") "MONTHLY" else "DAILY"}"
}

@Entity(tableName = "payslips")
data class PayslipEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val slipNumber: String,
    val monthOrder: Int,
    val monthTitleEn: String,
    val periodStart: String,
    val periodEnd: String,
    val cycleCalendarDays: Int,
    val workingDays: Double,
    val totalAbsentDays: Double,
    val basicAbsentDays: Double,
    val lateDays: Double,
    val fridayDays: Double,
    val holidayDays: Double,
    val cOffDays: Double,
    val adjustmentDays: Double,
    val otHours: Double,
    val payableDays: Double,
    val basicSalary: Double = 6950.00,
    val houseRent: Double = 3475.00,
    val medicalAllowance: Double = 2375.00,
    val otRate: Double = 66.83,
    val transportDailyRate: Double = 15.00,
    val foodDailyRate: Double = 50.00,
    val otherAllowance: Double = 0.00,
    val attendanceBonus: Double = 0.00,
    val oneTimeBonus: Double = 0.00,
    val oneTimeBonusLabel: String = "",
    val printedOvertimeAmount: Double,
    val printedTransportAllowance: Double,
    val printedFoodAllowance: Double,
    val printedGrossEarnings: Double,
    val printedAbsentDeduction: Double,
    val taxDeduction: Double = 0.00,
    val fixedDeduction: Double = 0.00,
    val advanceDeduction: Double = 0.00,
    val advanceLabel: String = "",
    val printedNetPayable: Double,
    val absentRule: String = "BASIC_CYCLE_DAYS",
    val verified: Boolean = true,
    val note: String = ""
) {
    val totalDeductions: Double
        get() = PayrollCalculator.round2(printedAbsentDeduction + taxDeduction + fixedDeduction + advanceDeduction)
}

@Entity(tableName = "attendance_days")
data class AttendanceDayEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val status: String, // PRESENT, FRIDAY, HOLIDAY, COFF, BASIC_ABSENT, LATE
    val otHours: Double = 0.0,
    val note: String = ""
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val merchant: String,
    val amount: Double,
    val category: String,
    val dateKey: String, // YYYY-MM-DD
    val suggestedByAi: Boolean = false,
    val aiConfidence: Double = 0.0,
    val note: String = ""
)

@Entity(tableName = "salary_revisions")
data class SalaryRevisionEntity(
    @PrimaryKey val effectiveMonthOrder: Int, // YYYYMM e.g. 202612
    val effectiveLabel: String, // e.g. "December 2026"
    val basicSalary: Double,
    val houseRent: Double,
    val medicalAllowance: Double,
    val otherFixedAllowance: Double = 0.0,
    val otDivisor: Double = 104.0,
    val customOtRate: Double = 0.0,
    val transportRate: Double = 15.0,
    val foodRate: Double = 50.0,
    val note: String = ""
) {
    val fixedGross: Double
        get() = PayrollCalculator.round2(basicSalary + houseRent + medicalAllowance + otherFixedAllowance)
}

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val hasPendingChanges: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val lastSyncedUserId: String = ""
)

@Entity(tableName = "pending_deleted_payslips")
data class PendingDeletedPayslipEntity(
    @PrimaryKey val monthOrder: Int
)

@Entity(tableName = "pending_deleted_revisions")
data class PendingDeletedRevisionEntity(
    @PrimaryKey val effectiveMonthOrder: Int
)

@Entity(tableName = "monthly_adjustments")
data class MonthlyAdjustmentEntity(
    @PrimaryKey val monthOrder: Int, // YYYYMM
    val bonusAmount: Double = 0.0,
    val bonusLabel: String = "",
    val advanceAmount: Double = 0.0,
    val advanceLabel: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CyclePayrollBreakdown(
    val basicSalary: Double,
    val houseRent: Double,
    val medicalAllowance: Double,
    val otherFixedAllowance: Double,
    val attendanceBonusEarned: Double,
    val oneTimeBonus: Double = 0.0,
    val oneTimeBonusLabel: String = "",
    val otRate: Double,
    val otAmount: Double,
    val transportAmount: Double,
    val foodAmount: Double,
    val grossEarnings: Double,
    val absentDeduction: Double,
    val taxDeduction: Double,
    val fixedDeduction: Double,
    val advanceDeduction: Double = 0.0,
    val advanceLabel: String = "",
    val totalDeductions: Double,
    val netPayable: Double,
    val absentFormulaLabel: String
)

enum class MonthSaveState { UNSAVED, SAVED, OUTDATED }

enum class CycleCountdownStatus { UPCOMING, ACTIVE, LAST_DAY, ENDED }

data class CycleCountdownInfo(
    val status: CycleCountdownStatus,
    val daysLeft: Int,
    val daysUntilStart: Int
)

data class PayCycleInfo(
    val year: Int,
    val month1Based: Int,
    val monthOrder: Int,
    val monthTitle: String,
    val periodStart: String,
    val periodEnd: String,
    val dates: List<String>,
    val firstDayOfWeek: Int // Calendar.SUNDAY (1) .. Calendar.SATURDAY (7)
)

object PayrollCalculator {
    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun activeRevisionForMonth(
        revisions: List<SalaryRevisionEntity>,
        monthOrder: Int
    ): SalaryRevisionEntity? {
        return revisions
            .filter { it.effectiveMonthOrder <= monthOrder }
            .maxByOrNull { it.effectiveMonthOrder }
    }

    fun effectiveConfigForMonth(
        baseConfig: PayrollConfigEntity,
        revisions: List<SalaryRevisionEntity>,
        monthOrder: Int
    ): PayrollConfigEntity {
        val rev = activeRevisionForMonth(revisions, monthOrder) ?: return baseConfig
        return baseConfig.copy(
            basicSalary = rev.basicSalary,
            houseRent = rev.houseRent,
            medicalAllowance = rev.medicalAllowance,
            otherFixedAllowance = rev.otherFixedAllowance,
            otDivisor = rev.otDivisor,
            customOtRate = rev.customOtRate,
            transportRate = rev.transportRate,
            foodRate = rev.foodRate
        )
    }

    fun formatCurrency(amount: Double, symbol: String = "৳"): String {
        val clean = symbol.trim().ifEmpty { "৳" }
        val formatted = String.format(Locale.US, "%,.2f", amount)
        return if (clean.length > 1) "$clean $formatted" else "$clean$formatted"
    }

    fun calculateAbsentDeduction(
        basicSalary: Double,
        fixedGross: Double,
        cycleCalendarDays: Int,
        absentDays: Double,
        absentRule: String
    ): Double {
        if (absentDays <= 0.0) return 0.0
        val safeCycleDays = cycleCalendarDays.coerceIn(28, 31).toDouble()
        val perDayRate = when (absentRule) {
            "BASIC_30_DAYS" -> basicSalary / 30.0
            "GROSS_CYCLE_DAYS" -> fixedGross / safeCycleDays
            "GROSS_30_DAYS" -> fixedGross / 30.0
            else -> basicSalary / safeCycleDays // BASIC_CYCLE_DAYS (default)
        }
        return round2(perDayRate * absentDays)
    }

    fun absentFormulaLabel(
        basicSalary: Double,
        fixedGross: Double,
        cycleCalendarDays: Int,
        absentDays: Double,
        absentRule: String,
        symbol: String
    ): String {
        val daysStr = if (absentDays % 1.0 == 0.0) absentDays.toInt().toString() else absentDays.toString()
        return when (absentRule) {
            "BASIC_30_DAYS" -> "Basic ${formatCurrency(basicSalary, symbol)} ÷ 30d × $daysStr"
            "GROSS_CYCLE_DAYS" -> "Gross ${formatCurrency(fixedGross, symbol)} ÷ ${cycleCalendarDays}d × $daysStr"
            "GROSS_30_DAYS" -> "Gross ${formatCurrency(fixedGross, symbol)} ÷ 30d × $daysStr"
            else -> "Basic ${formatCurrency(basicSalary, symbol)} ÷ ${cycleCalendarDays}d × $daysStr"
        }
    }

    fun calculateCyclePayroll(
        config: PayrollConfigEntity,
        cycleCalendarDays: Int,
        workingDays: Double,
        absentDays: Double,
        lateDays: Double,
        otHours: Double,
        monthlyAdjustment: MonthlyAdjustmentEntity? = null
    ): CyclePayrollBreakdown {
        val otRate = config.effectiveOtRate
        val otAmount = round2(otHours * otRate)
        val transportAmount = if (config.transportMode == "MONTHLY") {
            round2(config.transportRate)
        } else {
            round2(workingDays * config.transportRate)
        }
        val foodAmount = if (config.foodMode == "MONTHLY") {
            round2(config.foodRate)
        } else {
            round2(workingDays * config.foodRate)
        }
        val attendanceBonusEarned = if (absentDays <= 0.0 && lateDays <= 0.0 && workingDays > 0.0) {
            round2(config.attendanceBonus)
        } else {
            0.0
        }
        val oneTimeBonus = round2((monthlyAdjustment?.bonusAmount ?: 0.0).coerceAtLeast(0.0))
        val oneTimeBonusLabel = monthlyAdjustment?.bonusLabel?.trim().orEmpty()
        val advanceDeduction = round2((monthlyAdjustment?.advanceAmount ?: 0.0).coerceAtLeast(0.0))
        val advanceLabel = monthlyAdjustment?.advanceLabel?.trim().orEmpty()

        val grossEarnings = round2(
            config.basicSalary +
                config.houseRent +
                config.medicalAllowance +
                config.otherFixedAllowance +
                attendanceBonusEarned +
                oneTimeBonus +
                otAmount +
                transportAmount +
                foodAmount
        )
        val absentDeduction = calculateAbsentDeduction(
            basicSalary = config.basicSalary,
            fixedGross = config.fixedGross,
            cycleCalendarDays = cycleCalendarDays,
            absentDays = absentDays,
            absentRule = config.absentRule
        )
        val taxDeduction = if (config.taxPercent > 0.0) {
            round2(config.fixedGross * (config.taxPercent / 100.0))
        } else {
            0.0
        }
        val fixedDed = round2(config.fixedDeduction)
        val totalDeductions = round2(absentDeduction + taxDeduction + fixedDed + advanceDeduction)
        val netPayable = round2((grossEarnings - totalDeductions).coerceAtLeast(0.0))

        return CyclePayrollBreakdown(
            basicSalary = config.basicSalary,
            houseRent = config.houseRent,
            medicalAllowance = config.medicalAllowance,
            otherFixedAllowance = config.otherFixedAllowance,
            attendanceBonusEarned = attendanceBonusEarned,
            oneTimeBonus = oneTimeBonus,
            oneTimeBonusLabel = oneTimeBonusLabel,
            otRate = otRate,
            otAmount = otAmount,
            transportAmount = transportAmount,
            foodAmount = foodAmount,
            grossEarnings = grossEarnings,
            absentDeduction = absentDeduction,
            taxDeduction = taxDeduction,
            fixedDeduction = fixedDed,
            advanceDeduction = advanceDeduction,
            advanceLabel = advanceLabel,
            totalDeductions = totalDeductions,
            netPayable = netPayable,
            absentFormulaLabel = absentFormulaLabel(
                basicSalary = config.basicSalary,
                fixedGross = config.fixedGross,
                cycleCalendarDays = cycleCalendarDays,
                absentDays = absentDays,
                absentRule = config.absentRule,
                symbol = config.currencySymbol
            )
        )
    }

    fun getMonthSaveState(
        monthOrder: Int,
        breakdown: CyclePayrollBreakdown,
        workingDays: Double,
        otHours: Double,
        absentDays: Double,
        lateDays: Double,
        payslips: List<PayslipEntity>
    ): MonthSaveState {
        val saved = payslips.firstOrNull { it.monthOrder == monthOrder } ?: return MonthSaveState.UNSAVED
        val sameNet = kotlin.math.abs(round2(saved.printedNetPayable) - round2(breakdown.netPayable)) < 0.01
        val sameWork = kotlin.math.abs(saved.workingDays - workingDays) < 0.001
        val sameOt = kotlin.math.abs(round2(saved.otHours) - round2(otHours)) < 0.01
        val sameAbs = kotlin.math.abs(saved.basicAbsentDays - absentDays) < 0.001
        val sameLate = kotlin.math.abs(saved.lateDays - lateDays) < 0.001
        val sameBonus = kotlin.math.abs(round2(saved.oneTimeBonus) - round2(breakdown.oneTimeBonus)) < 0.01
        val sameAdvance = kotlin.math.abs(round2(saved.advanceDeduction) - round2(breakdown.advanceDeduction)) < 0.01
        return if (sameNet && sameWork && sameOt && sameAbs && sameLate && sameBonus && sameAdvance) {
            MonthSaveState.SAVED
        } else {
            MonthSaveState.OUTDATED
        }
    }

    fun presetIndustrial26th(existingName: String = ""): PayrollConfigEntity = PayrollConfigEntity(
        id = 1,
        companyName = "Industrial / Manufacturing",
        employeeName = existingName,
        employeeId = "",
        designation = "Production Staff",
        currencySymbol = "৳",
        basicSalary = 10000.00,
        houseRent = 5000.00,
        medicalAllowance = 2000.00,
        otherFixedAllowance = 0.00,
        attendanceBonus = 0.00,
        otDivisor = 104.0,
        customOtRate = 96.15,
        transportMode = "DAILY",
        transportRate = 20.00,
        foodMode = "DAILY",
        foodRate = 60.00,
        cycleStartDay = 26,
        weeklyOffDay = "FRIDAY",
        absentRule = "BASIC_CYCLE_DAYS",
        taxPercent = 0.0,
        fixedDeduction = 0.0
    )

    fun presetCorporateMonthly(existingName: String = ""): PayrollConfigEntity = PayrollConfigEntity(
        id = 1,
        companyName = "Corporate / Tech",
        employeeName = existingName,
        employeeId = "",
        designation = "Salaried Staff",
        currencySymbol = "$",
        basicSalary = 3200.00,
        houseRent = 800.00,
        medicalAllowance = 250.00,
        otherFixedAllowance = 150.00,
        attendanceBonus = 0.00,
        otDivisor = 0.0,
        customOtRate = 30.00,
        transportMode = "MONTHLY",
        transportRate = 120.00,
        foodMode = "MONTHLY",
        foodRate = 180.00,
        cycleStartDay = 1,
        weeklyOffDay = "SUNDAY",
        absentRule = "GROSS_30_DAYS",
        taxPercent = 5.0,
        fixedDeduction = 25.00
    )

    fun presetRetailShift(existingName: String = ""): PayrollConfigEntity = PayrollConfigEntity(
        id = 1,
        companyName = "Retail / Hospitality",
        employeeName = existingName,
        employeeId = "",
        designation = "Shift Associate",
        currencySymbol = "₹",
        basicSalary = 18000.00,
        houseRent = 7200.00,
        medicalAllowance = 1800.00,
        otherFixedAllowance = 0.00,
        attendanceBonus = 1000.00,
        otDivisor = 104.0,
        customOtRate = 173.08,
        transportMode = "DAILY",
        transportRate = 40.00,
        foodMode = "DAILY",
        foodRate = 80.00,
        cycleStartDay = 1,
        weeklyOffDay = "SUNDAY",
        absentRule = "BASIC_CYCLE_DAYS",
        taxPercent = 0.0,
        fixedDeduction = 200.00
    )

    fun initialStarterPayslips(): List<PayslipEntity> = listOf(
        PayslipEntity(
            slipNumber = "SLIP/64734",
            monthOrder = 202607,
            monthTitleEn = "July 2026",
            periodStart = "2026-06-26",
            periodEnd = "2026-07-25",
            cycleCalendarDays = 30,
            workingDays = 26.0,
            totalAbsentDays = 0.0,
            basicAbsentDays = 0.0,
            lateDays = 2.0,
            fridayDays = 3.0,
            holidayDays = 1.0,
            cOffDays = 1.0,
            adjustmentDays = 0.0,
            otHours = 50.0,
            payableDays = 30.0,
            basicSalary = 6950.00,
            houseRent = 3475.00,
            medicalAllowance = 2375.00,
            otRate = 66.83,
            transportDailyRate = 15.00,
            foodDailyRate = 45.00,
            otherAllowance = 65.00,
            printedOvertimeAmount = 3341.50,
            printedTransportAllowance = 390.00,
            printedFoodAllowance = 1170.00,
            printedGrossEarnings = 17766.50,
            printedAbsentDeduction = 0.00,
            printedNetPayable = 17766.50,
            verified = true,
            note = "30-day cycle"
        ),
        PayslipEntity(
            slipNumber = "SLIP/67177",
            monthOrder = 202608,
            monthTitleEn = "August 2026",
            periodStart = "2026-07-26",
            periodEnd = "2026-08-25",
            cycleCalendarDays = 31,
            workingDays = 27.0,
            totalAbsentDays = 0.0,
            basicAbsentDays = 0.0,
            lateDays = 0.0,
            fridayDays = 2.0,
            holidayDays = 1.0,
            cOffDays = 1.0,
            adjustmentDays = 1.0,
            otHours = 62.0,
            payableDays = 31.0,
            basicSalary = 6950.00,
            houseRent = 3475.00,
            medicalAllowance = 2375.00,
            otRate = 66.83,
            transportDailyRate = 15.00,
            foodDailyRate = 50.00,
            otherAllowance = 0.00,
            printedOvertimeAmount = 4143.46,
            printedTransportAllowance = 405.00,
            printedFoodAllowance = 1350.00,
            printedGrossEarnings = 18698.46,
            printedAbsentDeduction = 0.00,
            printedNetPayable = 18698.46,
            verified = true,
            note = "31-day cycle"
        ),
        PayslipEntity(
            slipNumber = "SLIP/67980",
            monthOrder = 202609,
            monthTitleEn = "September 2026",
            periodStart = "2026-08-26",
            periodEnd = "2026-09-25",
            cycleCalendarDays = 31,
            workingDays = 24.0,
            totalAbsentDays = 0.0,
            basicAbsentDays = 1.0,
            lateDays = 0.0,
            fridayDays = 5.0,
            holidayDays = 1.0,
            cOffDays = 0.0,
            adjustmentDays = 0.0,
            otHours = 47.5,
            payableDays = 30.0,
            basicSalary = 6950.00,
            houseRent = 3475.00,
            medicalAllowance = 2375.00,
            otRate = 66.83,
            transportDailyRate = 15.00,
            foodDailyRate = 50.00,
            otherAllowance = 0.00,
            printedOvertimeAmount = 3174.43,
            printedTransportAllowance = 360.00,
            printedFoodAllowance = 1200.00,
            printedGrossEarnings = 17534.42,
            printedAbsentDeduction = 224.19,
            printedNetPayable = 17310.23,
            verified = true,
            note = "31-day cycle"
        ),
        PayslipEntity(
            slipNumber = "SLIP/69066",
            monthOrder = 202610,
            monthTitleEn = "October 2026",
            periodStart = "2026-09-26",
            periodEnd = "2026-10-25",
            cycleCalendarDays = 30,
            workingDays = 26.0,
            totalAbsentDays = 0.0,
            basicAbsentDays = 0.0,
            lateDays = 0.0,
            fridayDays = 2.0,
            holidayDays = 1.0,
            cOffDays = 1.0,
            adjustmentDays = 1.0,
            otHours = 69.0,
            payableDays = 30.0,
            basicSalary = 6950.00,
            houseRent = 3475.00,
            medicalAllowance = 2375.00,
            otRate = 66.83,
            transportDailyRate = 15.00,
            foodDailyRate = 50.00,
            otherAllowance = 0.00,
            printedOvertimeAmount = 4611.27,
            printedTransportAllowance = 390.00,
            printedFoodAllowance = 1300.00,
            printedGrossEarnings = 19101.27,
            printedAbsentDeduction = 0.00,
            printedNetPayable = 19101.27,
            verified = true,
            note = "30-day cycle"
        )
    )
}

object PayCycleDateHelper {
    private val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun todayKey(): String {
        val cal = Calendar.getInstance()
        return formatDateKey(cal)
    }

    fun formatDateKey(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun parseDateKey(dateKey: String): Calendar {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
            val m = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
            val d = parts[2].toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
            cal.set(y, m, d, 12, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
        }
        return cal
    }

    /**
     * Determines which pay-cycle (year, month1Based) contains today's date.
     * Example: if cycleStartDay == 26 and today is 2026-11-26, today starts the Dec 2026 cycle (2026-11-26 to 2026-12-25).
     */
    fun currentCycleForToday(cycleStartDay: Int): Pair<Int, Int> {
        val today = Calendar.getInstance()
        val year = today.get(Calendar.YEAR)
        val month1Based = today.get(Calendar.MONTH) + 1
        val day = today.get(Calendar.DAY_OF_MONTH)
        val safeStart = cycleStartDay.coerceIn(1, 28)
        return if (safeStart > 1 && day >= safeStart) {
            shiftMonth(year, month1Based, 1)
        } else {
            year to month1Based
        }
    }

    fun shiftMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(year, month1Based - 1, 1, 12, 0, 0)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun generateCycle(year: Int, month1Based: Int, cycleStartDay: Int): PayCycleInfo {
        val safeStart = cycleStartDay.coerceIn(1, 28)
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (safeStart == 1) {
            startCal.set(year, month1Based - 1, 1)
            val maxDay = startCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            endCal.set(year, month1Based - 1, maxDay)
        } else {
            // Starts on `safeStart` of previous month, ends on `safeStart - 1` of current month
            val (prevYear, prevMonth) = shiftMonth(year, month1Based, -1)
            startCal.set(prevYear, prevMonth - 1, safeStart)
            endCal.set(year, month1Based - 1, safeStart - 1)
        }

        val dates = mutableListOf<String>()
        val cursor = startCal.clone() as Calendar
        while (!cursor.after(endCal)) {
            dates.add(formatDateKey(cursor))
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }

        val title = "${monthNames[(month1Based - 1).coerceIn(0, 11)]} $year"
        val monthOrder = year * 100 + month1Based

        return PayCycleInfo(
            year = year,
            month1Based = month1Based,
            monthOrder = monthOrder,
            monthTitle = title,
            periodStart = dates.first(),
            periodEnd = dates.last(),
            dates = dates,
            firstDayOfWeek = startCal.get(Calendar.DAY_OF_WEEK)
        )
    }

    fun defaultStatusForDate(dateKey: String, weeklyOffDay: String): String {
        val cal = parseDateKey(dateKey)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val offDow = when (weeklyOffDay) {
            "SATURDAY" -> Calendar.SATURDAY
            "SUNDAY" -> Calendar.SUNDAY
            else -> Calendar.FRIDAY
        }
        return if (dow == offDow) "FRIDAY" else "PRESENT"
    }

    fun formatShortDisplayDate(dateKey: String): String {
        return try {
            val cal = parseDateKey(dateKey)
            val fmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
            fmt.format(cal.time)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = parseDateKey(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return formatDateKey(cal)
    }

    fun getCycleForDateKey(dateKey: String, cycleStartDay: Int): Pair<Int, Int> {
        val cal = parseDateKey(dateKey)
        val year = cal.get(Calendar.YEAR)
        val month1Based = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val safeStart = cycleStartDay.coerceIn(1, 28)
        return if (safeStart > 1 && day >= safeStart) {
            shiftMonth(year, month1Based, 1)
        } else {
            year to month1Based
        }
    }

    fun getWeekDatesInCycle(cycle: PayCycleInfo, anchorDateKey: String): List<String> {
        val cycleSet = cycle.dates.toHashSet()
        val safeAnchor = if (anchorDateKey in cycleSet) anchorDateKey else (cycle.dates.firstOrNull() ?: anchorDateKey)
        val anchorCal = parseDateKey(safeAnchor)
        val dowOffset = (anchorCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
        val sundayKey = shiftDateKey(safeAnchor, -dowOffset)
        return (0 until 7).map { shiftDateKey(sundayKey, it) }.filter { it in cycleSet }
    }

    fun getCycleDaysRemaining(cycle: PayCycleInfo, todayKey: String): CycleCountdownInfo {
        val msPerDay = 86_400_000L
        val start = parseDateKey(cycle.periodStart).timeInMillis
        val end = parseDateKey(cycle.periodEnd).timeInMillis
        val today = parseDateKey(todayKey).timeInMillis
        if (today < start) {
            val daysUntilStart = kotlin.math.max(1, ((start - today) / msPerDay).toInt())
            val daysLeft = kotlin.math.max(1, ((end - start) / msPerDay).toInt() + 1)
            return CycleCountdownInfo(CycleCountdownStatus.UPCOMING, daysLeft, daysUntilStart)
        }
        if (today > end) {
            return CycleCountdownInfo(CycleCountdownStatus.ENDED, 0, 0)
        }
        val diff = ((end - today) / msPerDay).toInt()
        return if (diff == 0) {
            CycleCountdownInfo(CycleCountdownStatus.LAST_DAY, 0, 0)
        } else {
            CycleCountdownInfo(CycleCountdownStatus.ACTIVE, diff, 0)
        }
    }
}
