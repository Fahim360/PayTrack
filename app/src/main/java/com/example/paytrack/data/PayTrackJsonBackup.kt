package com.example.paytrack.data

import com.example.paytrack.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

data class ImportedBackupBundle(
    val config: PayrollConfigEntity?,
    val payslips: List<PayslipEntity>,
    val attendanceDays: List<AttendanceDayEntity>,
    val revisions: List<SalaryRevisionEntity>,
    val monthlyAdjustments: List<MonthlyAdjustmentEntity> = emptyList()
)

/**
 * Portable JSON backup serializer/deserializer 100% compatible with PayTrack-Web's
 * Export JSON / Import JSON format (`config`, `payslips`, `attendance`, `revisions`, `monthlyAdjustments`).
 */
object PayTrackJsonBackup {

    fun exportToJson(
        config: PayrollConfigEntity,
        payslips: List<PayslipEntity>,
        attendanceDays: List<AttendanceDayEntity>,
        revisions: List<SalaryRevisionEntity>,
        monthlyAdjustments: List<MonthlyAdjustmentEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val cfgJson = JSONObject().apply {
            put("companyId", config.companyId)
            put("companyName", config.companyName)
            put("employeeName", config.employeeName)
            put("employeeId", config.employeeId)
            put("section", config.section)
            put("designation", config.designation)
            put("payGroup", config.payGroup)
            put("currencySymbol", config.currencySymbol)
            put("basicSalary", config.basicSalary)
            put("houseRent", config.houseRent)
            put("medicalAllowance", config.medicalAllowance)
            put("otherFixedAllowance", config.otherFixedAllowance)
            put("attendanceBonus", config.attendanceBonus)
            put("otDivisor", config.otDivisor)
            put("customOtRate", config.customOtRate)
            put("transportMode", config.transportMode)
            put("transportRate", config.transportRate)
            put("foodMode", config.foodMode)
            put("foodRate", config.foodRate)
            put("cycleStartDay", config.cycleStartDay)
            put("weeklyOffDay", config.weeklyOffDay)
            put("absentRule", config.absentRule)
            put("taxPercent", config.taxPercent)
            put("fixedDeduction", config.fixedDeduction)
            put("autoSyncBdHolidays", true)
            put("updatedAt", System.currentTimeMillis())
        }
        root.put("config", cfgJson)

        val slipsArray = JSONArray()
        payslips.sortedByDescending { it.monthOrder }.forEach { slip ->
            slipsArray.put(
                JSONObject().apply {
                    put("monthOrder", slip.monthOrder)
                    put("slipNumber", slip.slipNumber)
                    put("monthTitle", slip.monthTitleEn)
                    put("periodStart", slip.periodStart)
                    put("periodEnd", slip.periodEnd)
                    put("cycleCalendarDays", slip.cycleCalendarDays)
                    put("workingDays", slip.workingDays)
                    put("absentDays", slip.basicAbsentDays)
                    put("lateDays", slip.lateDays)
                    put("weeklyOffDays", slip.fridayDays)
                    put("holidayDays", slip.holidayDays)
                    put("cOffDays", slip.cOffDays)
                    put("otHours", slip.otHours)
                    put("payableDays", slip.payableDays)
                    put("basicSalary", slip.basicSalary)
                    put("houseRent", slip.houseRent)
                    put("medicalAllowance", slip.medicalAllowance)
                    put("otherAllowance", slip.otherAllowance)
                    put("attendanceBonus", slip.attendanceBonus)
                    put("oneTimeBonus", slip.oneTimeBonus)
                    put("oneTimeBonusLabel", slip.oneTimeBonusLabel)
                    put("otRate", slip.otRate)
                    put("otAmount", slip.printedOvertimeAmount)
                    put("transportAmount", slip.printedTransportAllowance)
                    put("foodAmount", slip.printedFoodAllowance)
                    put("grossEarnings", slip.printedGrossEarnings)
                    put("absentDeduction", slip.printedAbsentDeduction)
                    put("taxDeduction", slip.taxDeduction)
                    put("fixedDeduction", slip.fixedDeduction)
                    put("advanceDeduction", slip.advanceDeduction)
                    put("advanceLabel", slip.advanceLabel)
                    put("totalDeductions", slip.totalDeductions)
                    put("netPayable", slip.printedNetPayable)
                    put("absentRule", slip.absentRule)
                    put("note", slip.note)
                    put("updatedAt", System.currentTimeMillis())
                }
            )
        }
        root.put("payslips", slipsArray)

        val attendanceObj = JSONObject()
        attendanceDays.sortedBy { it.dateKey }.forEach { day ->
            attendanceObj.put(
                day.dateKey,
                JSONObject().apply {
                    put("dateKey", day.dateKey)
                    put("status", day.status)
                    put("otHours", day.otHours)
                    put("note", day.note)
                    put("updatedAt", System.currentTimeMillis())
                }
            )
        }
        root.put("attendance", attendanceObj)

        val revArray = JSONArray()
        revisions.sortedBy { it.effectiveMonthOrder }.forEach { rev ->
            revArray.put(
                JSONObject().apply {
                    put("effectiveMonthOrder", rev.effectiveMonthOrder)
                    put("effectiveLabel", rev.effectiveLabel)
                    put("basicSalary", rev.basicSalary)
                    put("houseRent", rev.houseRent)
                    put("medicalAllowance", rev.medicalAllowance)
                    put("otherFixedAllowance", rev.otherFixedAllowance)
                    put("otDivisor", rev.otDivisor)
                    put("customOtRate", rev.customOtRate)
                    put("transportRate", rev.transportRate)
                    put("foodRate", rev.foodRate)
                    put("note", rev.note)
                    put("createdAt", System.currentTimeMillis())
                }
            )
        }
        root.put("revisions", revArray)

        val adjObj = JSONObject()
        monthlyAdjustments.sortedBy { it.monthOrder }.forEach { adj ->
            if (adj.bonusAmount > 0.0 || adj.advanceAmount > 0.0) {
                adjObj.put(
                    adj.monthOrder.toString(),
                    JSONObject().apply {
                        put("monthOrder", adj.monthOrder)
                        put("bonusAmount", adj.bonusAmount)
                        put("bonusLabel", adj.bonusLabel)
                        put("advanceAmount", adj.advanceAmount)
                        put("advanceLabel", adj.advanceLabel)
                        put("updatedAt", adj.updatedAtMillis)
                    }
                )
            }
        }
        root.put("monthlyAdjustments", adjObj)

        return root.toString(2)
    }

    fun parseFromJson(
        jsonText: String,
        fallbackConfig: PayrollConfigEntity
    ): ImportedBackupBundle {
        val root = JSONObject(jsonText)

        val parsedConfig = root.optJSONObject("config")?.let { c ->
            val weeklyOff = c.optString("weeklyOffDay", fallbackConfig.weeklyOffDay)
                .takeIf { it in setOf("FRIDAY", "SATURDAY", "SUNDAY") } ?: "FRIDAY"
            val absentRule = c.optString("absentRule", fallbackConfig.absentRule)
                .takeIf { it in setOf("BASIC_CYCLE_DAYS", "BASIC_30_DAYS", "GROSS_CYCLE_DAYS", "GROSS_30_DAYS") }
                ?: "BASIC_CYCLE_DAYS"
            val tMode = if (c.optString("transportMode", fallbackConfig.transportMode) == "MONTHLY") "MONTHLY" else "DAILY"
            val fMode = if (c.optString("foodMode", fallbackConfig.foodMode) == "MONTHLY") "MONTHLY" else "DAILY"
            PayrollConfigEntity(
                id = 1,
                companyId = c.optString("companyId", fallbackConfig.companyId).trim().take(100),
                companyName = c.optString("companyName", fallbackConfig.companyName).take(100),
                employeeName = c.optString("employeeName", fallbackConfig.employeeName).take(100),
                employeeId = c.optString("employeeId", fallbackConfig.employeeId).take(60),
                section = c.optString("section", fallbackConfig.section).take(80),
                designation = c.optString("designation", fallbackConfig.designation).take(100),
                payGroup = c.optString("payGroup", fallbackConfig.payGroup).take(80),
                currencySymbol = c.optString("currencySymbol", fallbackConfig.currencySymbol).ifBlank { "৳" }.take(8),
                basicSalary = c.optDouble("basicSalary", fallbackConfig.basicSalary).coerceAtLeast(0.0),
                houseRent = c.optDouble("houseRent", fallbackConfig.houseRent).coerceAtLeast(0.0),
                medicalAllowance = c.optDouble("medicalAllowance", fallbackConfig.medicalAllowance).coerceAtLeast(0.0),
                otherFixedAllowance = c.optDouble("otherFixedAllowance", fallbackConfig.otherFixedAllowance).coerceAtLeast(0.0),
                attendanceBonus = c.optDouble("attendanceBonus", fallbackConfig.attendanceBonus).coerceAtLeast(0.0),
                otDivisor = c.optDouble("otDivisor", fallbackConfig.otDivisor).coerceAtLeast(0.0),
                customOtRate = c.optDouble("customOtRate", fallbackConfig.customOtRate).coerceAtLeast(0.0),
                transportMode = tMode,
                transportRate = c.optDouble("transportRate", fallbackConfig.transportRate).coerceAtLeast(0.0),
                foodMode = fMode,
                foodRate = c.optDouble("foodRate", fallbackConfig.foodRate).coerceAtLeast(0.0),
                cycleStartDay = c.optInt("cycleStartDay", fallbackConfig.cycleStartDay).coerceIn(1, 28),
                weeklyOffDay = weeklyOff,
                absentRule = absentRule,
                taxPercent = c.optDouble("taxPercent", fallbackConfig.taxPercent).coerceIn(0.0, 60.0),
                fixedDeduction = c.optDouble("fixedDeduction", fallbackConfig.fixedDeduction).coerceAtLeast(0.0),
                githubRepo = BuildConfig.GITHUB_RELEASE_REPO,
                autoCheckUpdates = fallbackConfig.autoCheckUpdates
            )
        }

        val activeCfg = parsedConfig ?: fallbackConfig

        val parsedPayslips = mutableListOf<PayslipEntity>()
        val slipsArr = root.optJSONArray("payslips")
        if (slipsArr != null) {
            for (i in 0 until slipsArr.length()) {
                val s = slipsArr.optJSONObject(i) ?: continue
                val monthOrder = s.optInt("monthOrder", 0)
                if (monthOrder !in 200001..210012) continue
                val workingDays = s.optDouble("workingDays", 0.0).coerceAtLeast(0.0)
                val absentDays = s.optDouble("absentDays", s.optDouble("basicAbsentDays", 0.0)).coerceAtLeast(0.0)
                val lateDays = s.optDouble("lateDays", 0.0).coerceAtLeast(0.0)
                val weeklyOffDays = s.optDouble("weeklyOffDays", s.optDouble("fridayDays", 0.0)).coerceAtLeast(0.0)
                val holidayDays = s.optDouble("holidayDays", 0.0).coerceAtLeast(0.0)
                val cOffDays = s.optDouble("cOffDays", 0.0).coerceAtLeast(0.0)
                val otHours = s.optDouble("otHours", 0.0).coerceAtLeast(0.0)
                parsedPayslips.add(
                    PayslipEntity(
                        slipNumber = s.optString("slipNumber", "PAY/$monthOrder").ifBlank { "PAY/$monthOrder" }.take(60),
                        monthOrder = monthOrder,
                        monthTitleEn = s.optString("monthTitle", s.optString("monthLabel", "$monthOrder")).take(60),
                        periodStart = s.optString("periodStart", "").take(30),
                        periodEnd = s.optString("periodEnd", "").take(30),
                        cycleCalendarDays = s.optInt("cycleCalendarDays", 30).coerceIn(28, 31),
                        workingDays = workingDays,
                        totalAbsentDays = absentDays,
                        basicAbsentDays = absentDays,
                        lateDays = lateDays,
                        fridayDays = weeklyOffDays,
                        holidayDays = holidayDays,
                        cOffDays = cOffDays,
                        adjustmentDays = 0.0,
                        otHours = otHours,
                        payableDays = s.optDouble("payableDays", workingDays + weeklyOffDays + holidayDays + cOffDays),
                        basicSalary = s.optDouble("basicSalary", activeCfg.basicSalary).coerceAtLeast(0.0),
                        houseRent = s.optDouble("houseRent", activeCfg.houseRent).coerceAtLeast(0.0),
                        medicalAllowance = s.optDouble("medicalAllowance", activeCfg.medicalAllowance).coerceAtLeast(0.0),
                        otRate = s.optDouble("otRate", activeCfg.effectiveOtRate).coerceAtLeast(0.0),
                        transportDailyRate = activeCfg.transportRate,
                        foodDailyRate = activeCfg.foodRate,
                        otherAllowance = s.optDouble("otherAllowance", activeCfg.otherFixedAllowance).coerceAtLeast(0.0),
                        attendanceBonus = s.optDouble("attendanceBonus", 0.0).coerceAtLeast(0.0),
                        oneTimeBonus = s.optDouble("oneTimeBonus", 0.0).coerceAtLeast(0.0),
                        oneTimeBonusLabel = s.optString("oneTimeBonusLabel", "").take(80),
                        printedOvertimeAmount = s.optDouble("otAmount", 0.0).coerceAtLeast(0.0),
                        printedTransportAllowance = s.optDouble("transportAmount", 0.0).coerceAtLeast(0.0),
                        printedFoodAllowance = s.optDouble("foodAmount", 0.0).coerceAtLeast(0.0),
                        printedGrossEarnings = s.optDouble("grossEarnings", 0.0).coerceAtLeast(0.0),
                        printedAbsentDeduction = s.optDouble("absentDeduction", 0.0).coerceAtLeast(0.0),
                        taxDeduction = s.optDouble("taxDeduction", 0.0).coerceAtLeast(0.0),
                        fixedDeduction = s.optDouble("fixedDeduction", 0.0).coerceAtLeast(0.0),
                        advanceDeduction = s.optDouble("advanceDeduction", 0.0).coerceAtLeast(0.0),
                        advanceLabel = s.optString("advanceLabel", "").take(80),
                        printedNetPayable = s.optDouble("netPayable", 0.0).coerceAtLeast(0.0),
                        absentRule = s.optString("absentRule", activeCfg.absentRule),
                        verified = true,
                        note = s.optString("note", "Imported from JSON").take(200)
                    )
                )
            }
        }

        val allowedStatuses = setOf("PRESENT", "FRIDAY", "HOLIDAY", "COFF", "BASIC_ABSENT", "LATE")
        val parsedAttendance = mutableListOf<AttendanceDayEntity>()
        val attendanceObj = root.optJSONObject("attendance")
        if (attendanceObj != null) {
            val keys = attendanceObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val d = attendanceObj.optJSONObject(key) ?: continue
                val dateKey = d.optString("dateKey", key).trim().take(20)
                if (dateKey.isBlank()) continue
                val rawStatus = d.optString("status", "PRESENT")
                parsedAttendance.add(
                    AttendanceDayEntity(
                        dateKey = dateKey,
                        status = if (rawStatus in allowedStatuses) rawStatus else "PRESENT",
                        otHours = d.optDouble("otHours", 0.0).coerceIn(0.0, 24.0),
                        note = d.optString("note", "").take(300)
                    )
                )
            }
        }

        val parsedRevisions = mutableListOf<SalaryRevisionEntity>()
        val revArr = root.optJSONArray("revisions")
        if (revArr != null) {
            for (i in 0 until revArr.length()) {
                val r = revArr.optJSONObject(i) ?: continue
                val order = r.optInt("effectiveMonthOrder", 0)
                if (order !in 200001..210012) continue
                parsedRevisions.add(
                    SalaryRevisionEntity(
                        effectiveMonthOrder = order,
                        effectiveLabel = r.optString("effectiveLabel", "Month $order").ifBlank { "Month $order" }.take(60),
                        basicSalary = r.optDouble("basicSalary", 0.0).coerceAtLeast(0.0),
                        houseRent = r.optDouble("houseRent", 0.0).coerceAtLeast(0.0),
                        medicalAllowance = r.optDouble("medicalAllowance", 0.0).coerceAtLeast(0.0),
                        otherFixedAllowance = r.optDouble("otherFixedAllowance", 0.0).coerceAtLeast(0.0),
                        otDivisor = r.optDouble("otDivisor", 104.0).coerceAtLeast(0.0),
                        customOtRate = r.optDouble("customOtRate", 0.0).coerceAtLeast(0.0),
                        transportRate = r.optDouble("transportRate", 0.0).coerceAtLeast(0.0),
                        foodRate = r.optDouble("foodRate", 0.0).coerceAtLeast(0.0),
                        note = r.optString("note", "Salary updated").take(200)
                    )
                )
            }
        }

        val parsedAdjustments = mutableListOf<MonthlyAdjustmentEntity>()
        val adjObj = root.optJSONObject("monthlyAdjustments")
        if (adjObj != null) {
            val keys = adjObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val a = adjObj.optJSONObject(key) ?: continue
                val order = a.optInt("monthOrder", key.toIntOrNull() ?: 0)
                if (order !in 200001..210012) continue
                val bonusAmt = a.optDouble("bonusAmount", 0.0).coerceAtLeast(0.0)
                val advAmt = a.optDouble("advanceAmount", 0.0).coerceAtLeast(0.0)
                if (bonusAmt <= 0.0 && advAmt <= 0.0) continue
                parsedAdjustments.add(
                    MonthlyAdjustmentEntity(
                        monthOrder = order,
                        bonusAmount = PayrollCalculator.round2(bonusAmt),
                        bonusLabel = a.optString("bonusLabel", "").take(80),
                        advanceAmount = PayrollCalculator.round2(advAmt),
                        advanceLabel = a.optString("advanceLabel", "").take(80),
                        updatedAtMillis = a.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return ImportedBackupBundle(
            config = parsedConfig,
            payslips = parsedPayslips,
            attendanceDays = parsedAttendance,
            revisions = parsedRevisions,
            monthlyAdjustments = parsedAdjustments
        )
    }
}
