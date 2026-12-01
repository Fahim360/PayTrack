package com.example.paytrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.AttendanceDayEntity
import com.example.paytrack.data.CyclePayrollBreakdown
import com.example.paytrack.data.GovtHoliday
import com.example.paytrack.data.MonthSaveState
import com.example.paytrack.data.MonthlyAdjustmentEntity
import com.example.paytrack.data.PayCycleDateHelper
import com.example.paytrack.data.PayCycleInfo
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.data.SalaryRevisionEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import java.util.Calendar

@Composable
fun CalendarTab(
    config: PayrollConfigEntity,
    salaryRevisions: List<SalaryRevisionEntity>,
    attendanceDays: List<AttendanceDayEntity>,
    payslips: List<PayslipEntity>,
    monthlyAdjustments: List<MonthlyAdjustmentEntity>,
    bdHolidays: Map<String, GovtHoliday>,
    autoSyncBdHolidays: Boolean,
    holidaySyncStatus: String,
    lang: AppLanguage,
    privacyHidden: Boolean,
    navYear: Int?,
    navMonth: Int?,
    navSeq: Int,
    onEnsureYearHolidaysSynced: (Int) -> Unit,
    onSaveDay: (AttendanceDayEntity) -> Unit,
    onBatchSaveDays: (List<AttendanceDayEntity>) -> Unit,
    onSaveMonthlyAdjustment: (
        monthOrder: Int,
        bonusAmount: Double,
        bonusLabel: String,
        advanceAmount: Double,
        advanceLabel: String
    ) -> Unit,
    onClearMonthlyAdjustment: (monthOrder: Int) -> Unit,
    onSaveCycleAsPayslip: (
        cycle: PayCycleInfo,
        breakdown: CyclePayrollBreakdown,
        workingDays: Double,
        absentDays: Double,
        lateDays: Double,
        weeklyOffDays: Double,
        holidayDays: Double,
        cOffDays: Double,
        otHours: Double
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { PayCycleDateHelper.todayKey() }
    val initialCyclePair = remember(config.cycleStartDay) {
        PayCycleDateHelper.currentCycleForToday(config.cycleStartDay)
    }

    var activeYear by rememberSaveable { mutableIntStateOf(initialCyclePair.first) }
    var activeMonth by rememberSaveable { mutableIntStateOf(initialCyclePair.second) }
    var selectedDateKey by rememberSaveable { mutableStateOf(todayKey) }
    var showBatchWeekModal by remember { mutableStateOf(false) }
    var showAdjustmentModal by remember { mutableStateOf(false) }

    LaunchedEffect(navSeq) {
        if (navSeq > 0 && navYear != null && navMonth != null) {
            activeYear = navYear
            activeMonth = navMonth
        }
    }

    val cycle = remember(activeYear, activeMonth, config.cycleStartDay) {
        PayCycleDateHelper.generateCycle(activeYear, activeMonth, config.cycleStartDay)
    }

    val activeRevision = remember(salaryRevisions, cycle.monthOrder) {
        PayrollCalculator.activeRevisionForMonth(salaryRevisions, cycle.monthOrder)
    }
    val activeConfig = remember(config, salaryRevisions, cycle.monthOrder) {
        PayrollCalculator.effectiveConfigForMonth(config, salaryRevisions, cycle.monthOrder)
    }
    val currentAdjustment = remember(monthlyAdjustments, cycle.monthOrder) {
        monthlyAdjustments.firstOrNull { it.monthOrder == cycle.monthOrder }
    }

    LaunchedEffect(cycle.periodStart, cycle.periodEnd, autoSyncBdHolidays) {
        if (autoSyncBdHolidays) {
            val startYear = cycle.periodStart.take(4).toIntOrNull()
            val endYear = cycle.periodEnd.take(4).toIntOrNull()
            if (startYear != null) onEnsureYearHolidaysSynced(startYear)
            if (endYear != null && endYear != startYear) onEnsureYearHolidaysSynced(endYear)
        }
    }

    LaunchedEffect(cycle.monthOrder) {
        if (selectedDateKey !in cycle.dates) {
            selectedDateKey = if (todayKey in cycle.dates) todayKey else cycle.dates.first()
        }
    }

    val dayMap = remember(attendanceDays) {
        attendanceDays.associateBy { it.dateKey }
    }

    fun effectiveEntryFor(dateKey: String): AttendanceDayEntity {
        dayMap[dateKey]?.let { return it }
        val govtHoliday = if (autoSyncBdHolidays) bdHolidays[dateKey] else null
        if (govtHoliday != null) {
            return AttendanceDayEntity(
                dateKey = dateKey,
                status = "HOLIDAY",
                otHours = 0.0,
                note = govtHoliday.name
            )
        }
        return AttendanceDayEntity(
            dateKey = dateKey,
            status = PayCycleDateHelper.defaultStatusForDate(dateKey, activeConfig.weeklyOffDay),
            otHours = 0.0,
            note = ""
        )
    }

    fun stepSelectedDay(deltaDays: Int) {
        val nextKey = PayCycleDateHelper.shiftDateKey(selectedDateKey, deltaDays)
        selectedDateKey = nextKey
        if (nextKey !in cycle.dates) {
            val (ny, nm) = PayCycleDateHelper.getCycleForDateKey(nextKey, activeConfig.cycleStartDay)
            activeYear = ny
            activeMonth = nm
        }
    }

    val selectedEntry = effectiveEntryFor(selectedDateKey)
    val selectedGovtHoliday = if (autoSyncBdHolidays) bdHolidays[selectedDateKey] else null
    val prevDateKey = remember(selectedDateKey) { PayCycleDateHelper.shiftDateKey(selectedDateKey, -1) }
    val prevDayOt = remember(prevDateKey, dayMap) { dayMap[prevDateKey]?.otHours ?: 0.0 }

    var editStatus by remember(selectedDateKey, selectedEntry.status) {
        mutableStateOf(selectedEntry.status)
    }
    var editOtText by remember(selectedDateKey, selectedEntry.otHours) {
        mutableStateOf(if (selectedEntry.otHours == 0.0) "0" else trimZero(selectedEntry.otHours))
    }
    var editNote by remember(selectedDateKey, selectedEntry.note) {
        mutableStateOf(selectedEntry.note)
    }

    val cycleEntries = cycle.dates.map { effectiveEntryFor(it) }
    val cycleCalendarDays = cycle.dates.size
    val presentCount = cycleEntries.count { it.status == "PRESENT" || it.status == "LATE" }.toDouble()
    val lateCount = cycleEntries.count { it.status == "LATE" }.toDouble()
    val absentCount = cycleEntries.count { it.status == "BASIC_ABSENT" }.toDouble()
    val weeklyOffCount = cycleEntries.count { it.status == "FRIDAY" }.toDouble()
    val holidayCount = cycleEntries.count { it.status == "HOLIDAY" }.toDouble()
    val cOffCount = cycleEntries.count { it.status == "COFF" }.toDouble()
    val totalOtHours = cycleEntries.sumOf { it.otHours }

    val breakdown = PayrollCalculator.calculateCyclePayroll(
        config = activeConfig,
        cycleCalendarDays = cycleCalendarDays,
        workingDays = presentCount,
        absentDays = absentCount,
        lateDays = lateCount,
        otHours = totalOtHours,
        monthlyAdjustment = currentAdjustment
    )
    val saveState = remember(
        cycle.monthOrder,
        breakdown,
        presentCount,
        totalOtHours,
        absentCount,
        lateCount,
        payslips
    ) {
        PayrollCalculator.getMonthSaveState(
            monthOrder = cycle.monthOrder,
            breakdown = breakdown,
            workingDays = presentCount,
            otHours = totalOtHours,
            absentDays = absentCount,
            lateDays = lateCount,
            payslips = payslips
        )
    }

    val symbol = activeConfig.currencySymbol
    val isViewingTodayCycle = todayKey in cycle.dates
    val totalAllowancesAndBonus = PayrollCalculator.round2(
        breakdown.transportAmount + breakdown.foodAmount + breakdown.attendanceBonusEarned
    )
    val hasAdjustment = (currentAdjustment?.bonusAmount ?: 0.0) > 0.0 || (currentAdjustment?.advanceAmount ?: 0.0) > 0.0
    val localizedCycleTitle = PayTrackI18n.localizeMonthTitle(cycle.year, cycle.month1Based, lang)
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("calendar_tab_container"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Calendar Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val (y, m) = PayCycleDateHelper.shiftMonth(activeYear, activeMonth, -1)
                            activeYear = y
                            activeMonth = m
                        },
                        modifier = Modifier.testTag("calendar_prev_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous Month"
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = localizedCycleTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = PayTrackI18n.localizeShortRange(cycle.periodStart, cycle.periodEnd, lang),
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            val (y, m) = PayCycleDateHelper.shiftMonth(activeYear, activeMonth, 1)
                            activeYear = y
                            activeMonth = m
                        },
                        modifier = Modifier.testTag("calendar_next_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next Month"
                        )
                    }
                }

                if (!isViewingTodayCycle || selectedDateKey != todayKey) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val (ty, tm) = PayCycleDateHelper.currentCycleForToday(activeConfig.cycleStartDay)
                                activeYear = ty
                                activeMonth = tm
                                selectedDateKey = todayKey
                            },
                            modifier = Modifier.testTag("calendar_jump_today_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = t("cal.today"),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(t("cal.today"), modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val weekDays = PayTrackI18n.weekdayLabels(lang)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDays.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val leadingBlanks = (cycle.firstDayOfWeek - Calendar.SUNDAY).coerceIn(0, 6)
                val gridCells: List<String?> = List(leadingBlanks) { null } + cycle.dates
                val rows = gridCells.chunked(7)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowDates ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (i in 0 until 7) {
                                val dateKey = rowDates.getOrNull(i)
                                if (dateKey != null) {
                                    val entry = effectiveEntryFor(dateKey)
                                    val isSelected = dateKey == selectedDateKey
                                    val isToday = dateKey == todayKey
                                    val isGovtHoliday = autoSyncBdHolidays && bdHolidays.containsKey(dateKey)
                                    CalendarDayCell(
                                        dateKey = dateKey,
                                        entry = entry,
                                        isSelected = isSelected,
                                        isToday = isToday,
                                        isGovtHoliday = isGovtHoliday,
                                        onClick = { selectedDateKey = dateKey },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusDotLegend(Color(0xFF0E8A63), "${t("cal.legendWork")} (${presentCount.toInt()})")
                    StatusDotLegend(Color(0xFF0B4657), "${t("cal.legendOff")} (${weeklyOffCount.toInt()})")
                    StatusDotLegend(Color(0xFFD97706), "${t("cal.legendHol")} (${(holidayCount + cOffCount).toInt()})")
                    StatusDotLegend(Color(0xFF94A3B8), "${t("cal.legendAbs")} (${absentCount.toInt()})")
                }
            }
        }

        // Fast Actions Bar: Batch Week + Bonus & Advance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { showBatchWeekModal = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("calendar_batch_week_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = t("cal.batchWeek"),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = t("cal.batchWeek"),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            if (hasAdjustment) {
                FilledTonalButton(
                    onClick = { showAdjustmentModal = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("calendar_bonus_advance_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = t("cal.bonusAdvance"),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${t("cal.bonusAdvance")} •",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { showAdjustmentModal = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("calendar_bonus_advance_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = t("cal.bonusAdvance"),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = t("cal.bonusAdvance"),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }

        // Day Attendance & OT Editor (with Prev/Next Day navigation + Copy prev OT + +/- 0.5h steppers)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { stepSelectedDay(-1) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("calendar_prev_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = t("cal.prevDay")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = PayTrackI18n.localizeShortDisplayDate(selectedDateKey, lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedDateKey == todayKey) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = t("cal.todayBadge"),
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { stepSelectedDay(1) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("calendar_next_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = t("cal.nextDay")
                        )
                    }
                }

                if (selectedGovtHoliday != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventAvailable,
                                contentDescription = "Bangladesh Government Holiday",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedGovtHoliday.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                val statusCodes = listOf("PRESENT", "BASIC_ABSENT", "FRIDAY", "HOLIDAY", "COFF", "LATE")
                statusCodes.chunked(3).forEach { rowStatuses ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowStatuses.forEach { st ->
                            FilterChip(
                                selected = editStatus == st,
                                onClick = {
                                    editStatus = st
                                    if (st == "BASIC_ABSENT" || st == "FRIDAY" || st == "HOLIDAY") {
                                        editOtText = "0"
                                    }
                                },
                                label = {
                                    Text(
                                        PayTrackI18n.attendanceStatusShort(st, lang),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Quick OT presets + -0.5 / +0.5 steppers + Copy previous day's OT
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val cur = editOtText.toDoubleOrNull() ?: 0.0
                            val next = (cur - 0.5).coerceAtLeast(0.0)
                            editOtText = trimZero(next)
                        },
                        label = { Text("-0.5", fontFamily = JetBrainsMono) },
                        modifier = Modifier.testTag("calendar_ot_minus_half")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val cur = editOtText.toDoubleOrNull() ?: 0.0
                            val next = (cur + 0.5).coerceAtMost(24.0)
                            editOtText = trimZero(next)
                        },
                        label = { Text("+0.5", fontFamily = JetBrainsMono) },
                        modifier = Modifier.testTag("calendar_ot_plus_half")
                    )
                    listOf("0", "2", "4", "6").forEach { hr ->
                        FilterChip(
                            selected = editOtText == hr || editOtText == "$hr.0",
                            onClick = { editOtText = hr },
                            label = { Text("${hr}h", fontFamily = JetBrainsMono) }
                        )
                    }
                    if (prevDayOt > 0.0) {
                        FilterChip(
                            selected = false,
                            onClick = { editOtText = trimZero(prevDayOt) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = t("cal.copyPrevOt"),
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = { Text("${t("cal.copyPrevOt")} (${trimZero(prevDayOt)}h)") },
                            modifier = Modifier.testTag("calendar_copy_prev_ot")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editOtText,
                        onValueChange = { editOtText = it },
                        label = { Text(t("cal.otHours")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("calendar_day_ot_input")
                    )
                    OutlinedTextField(
                        value = editNote,
                        onValueChange = { editNote = it },
                        label = { Text(t("cal.note")) },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f).testTag("calendar_day_note_input")
                    )
                }

                Button(
                    onClick = {
                        onSaveDay(
                            AttendanceDayEntity(
                                dateKey = selectedDateKey,
                                status = editStatus,
                                otHours = editOtText.toDoubleOrNull()?.coerceIn(0.0, 24.0) ?: 0.0,
                                note = editNote.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("calendar_save_day_button")
                ) {
                    Text(t("cal.saveDay"))
                }
            }
        }

        // Clean Month Pay Estimate Card (with Bonus/Advance + Smart Save State)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$localizedCycleTitle · ${t("cal.estimateSuffix")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = PayTrackI18n.formatDisplayCurrency(breakdown.netPayable, symbol, privacyHidden),
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (activeRevision != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = "Updated Salary",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "From ${activeRevision.effectiveLabel.take(3)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                CalendarSummaryRow(
                    label = t("cal.baseSalary"),
                    value = PayTrackI18n.formatDisplayCurrency(activeConfig.fixedGross, symbol, privacyHidden)
                )
                if (breakdown.otAmount > 0 || totalOtHours > 0) {
                    CalendarSummaryRow(
                        label = "${t("sheet.overtime")} (${trimZero(totalOtHours)}h)",
                        value = PayTrackI18n.formatDisplayCurrency(breakdown.otAmount, symbol, privacyHidden)
                    )
                }
                if (totalAllowancesAndBonus > 0) {
                    CalendarSummaryRow(
                        label = t("cal.allowancesBonus"),
                        value = PayTrackI18n.formatDisplayCurrency(totalAllowancesAndBonus, symbol, privacyHidden)
                    )
                }
                if (breakdown.oneTimeBonus > 0) {
                    val bLabel = if (breakdown.oneTimeBonusLabel.isNotBlank()) {
                        "${t("cal.oneTimeBonus")} (${breakdown.oneTimeBonusLabel})"
                    } else {
                        t("cal.oneTimeBonus")
                    }
                    CalendarSummaryRow(
                        label = bLabel,
                        value = PayTrackI18n.formatSignedDisplayCurrency(breakdown.oneTimeBonus, symbol, privacyHidden, "+")
                    )
                }
                if (breakdown.advanceDeduction > 0) {
                    val aLabel = if (breakdown.advanceLabel.isNotBlank()) {
                        "${t("cal.advance")} (${breakdown.advanceLabel})"
                    } else {
                        t("cal.advance")
                    }
                    CalendarSummaryRow(
                        label = aLabel,
                        value = PayTrackI18n.formatSignedDisplayCurrency(breakdown.advanceDeduction, symbol, privacyHidden, "-"),
                        muted = true
                    )
                }
                val otherDeductions = PayrollCalculator.round2(breakdown.totalDeductions - breakdown.advanceDeduction)
                if (otherDeductions > 0) {
                    CalendarSummaryRow(
                        label = t("cal.deductions"),
                        value = PayTrackI18n.formatSignedDisplayCurrency(otherDeductions, symbol, privacyHidden, "-"),
                        muted = true
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                val isSavedUpToDate = saveState == MonthSaveState.SAVED
                val saveCtaLabel = when (saveState) {
                    MonthSaveState.SAVED -> t("cal.savedUpToDate")
                    MonthSaveState.OUTDATED -> "${t("cal.updateSaved")} $localizedCycleTitle"
                    MonthSaveState.UNSAVED -> "${t("cal.saveMonth")} $localizedCycleTitle"
                }

                FilledTonalButton(
                    onClick = {
                        onSaveCycleAsPayslip(
                            cycle,
                            breakdown,
                            presentCount,
                            absentCount,
                            lateCount,
                            weeklyOffCount,
                            holidayCount,
                            cOffCount,
                            totalOtHours
                        )
                    },
                    enabled = !isSavedUpToDate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("calendar_save_cycle_payslip_button")
                ) {
                    Icon(
                        imageVector = if (isSavedUpToDate) Icons.Default.CheckCircle else Icons.Default.BookmarkAdded,
                        contentDescription = saveCtaLabel,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = saveCtaLabel,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showBatchWeekModal) {
        val weekDates = remember(cycle, selectedDateKey) {
            PayCycleDateHelper.getWeekDatesInCycle(cycle, selectedDateKey)
        }
        BatchWeekDialog(
            weekDates = weekDates,
            weeklyOffDay = activeConfig.weeklyOffDay,
            bdHolidays = if (autoSyncBdHolidays) bdHolidays else emptyMap(),
            effectiveEntryFor = ::effectiveEntryFor,
            lang = lang,
            onDismiss = { showBatchWeekModal = false },
            onApply = { updatedDays ->
                onBatchSaveDays(updatedDays)
                showBatchWeekModal = false
            }
        )
    }

    if (showAdjustmentModal) {
        MonthlyAdjustmentDialog(
            cycleTitle = localizedCycleTitle,
            currencySymbol = symbol,
            current = currentAdjustment,
            lang = lang,
            onDismiss = { showAdjustmentModal = false },
            onSave = { bonusAmt, bonusLbl, advAmt, advLbl ->
                onSaveMonthlyAdjustment(cycle.monthOrder, bonusAmt, bonusLbl, advAmt, advLbl)
                showAdjustmentModal = false
            },
            onClear = {
                onClearMonthlyAdjustment(cycle.monthOrder)
                showAdjustmentModal = false
            }
        )
    }
}

@Composable
private fun BatchWeekDialog(
    weekDates: List<String>,
    weeklyOffDay: String,
    bdHolidays: Map<String, GovtHoliday>,
    effectiveEntryFor: (String) -> AttendanceDayEntity,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onApply: (List<AttendanceDayEntity>) -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    val defaultWorkdays = remember(weekDates, weeklyOffDay, bdHolidays) {
        weekDates.filter { dk ->
            !bdHolidays.containsKey(dk) && PayCycleDateHelper.defaultStatusForDate(dk, weeklyOffDay) != "FRIDAY"
        }.toSet()
    }
    var selectedDays by remember(weekDates) { mutableStateOf(defaultWorkdays) }
    var applyStatus by remember { mutableStateOf(false) }
    var chosenStatus by remember { mutableStateOf("PRESENT") }
    var applyOt by remember { mutableStateOf(true) }
    var chosenOtText by remember { mutableStateOf("2") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(t("batch.title"), fontWeight = FontWeight.Bold)
                Text(
                    text = t("batch.subtitle"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedDays == defaultWorkdays,
                        onClick = { selectedDays = defaultWorkdays },
                        label = { Text(t("batch.workdays")) }
                    )
                    FilterChip(
                        selected = selectedDays.size == weekDates.size,
                        onClick = { selectedDays = weekDates.toSet() },
                        label = { Text(t("batch.allDays")) }
                    )
                    FilterChip(
                        selected = selectedDays.isEmpty(),
                        onClick = { selectedDays = emptySet() },
                        label = { Text(t("batch.clearSelection")) }
                    )
                }

                // Day toggle chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDates.forEach { dk ->
                        val isPicked = dk in selectedDays
                        FilterChip(
                            selected = isPicked,
                            onClick = {
                                selectedDays = if (isPicked) selectedDays - dk else selectedDays + dk
                            },
                            label = {
                                Text(
                                    PayTrackI18n.localizeDayPillDate(dk, lang),
                                    fontFamily = JetBrainsMono
                                )
                            }
                        )
                    }
                }

                HorizontalDivider()

                // Status mode
                Text(t("batch.statusAction"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !applyStatus,
                        onClick = { applyStatus = false },
                        label = { Text(t("batch.keepExisting")) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = applyStatus,
                        onClick = { applyStatus = true },
                        label = { Text(t("batch.setStatus")) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (applyStatus) {
                    val statuses = listOf("PRESENT", "BASIC_ABSENT", "FRIDAY", "HOLIDAY", "COFF", "LATE")
                    statuses.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { st ->
                                FilterChip(
                                    selected = chosenStatus == st,
                                    onClick = { chosenStatus = st },
                                    label = {
                                        Text(
                                            PayTrackI18n.attendanceStatusShort(st, lang),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // OT mode
                Text(t("batch.otAction"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !applyOt,
                        onClick = { applyOt = false },
                        label = { Text(t("batch.keepExisting")) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = applyOt,
                        onClick = { applyOt = true },
                        label = { Text(t("batch.setOt")) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (applyOt) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("0", "2", "3", "4").forEach { hr ->
                            FilterChip(
                                selected = chosenOtText == hr,
                                onClick = { chosenOtText = hr },
                                label = { Text("${hr}h", fontFamily = JetBrainsMono) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = chosenOtText,
                        onValueChange = { chosenOtText = it },
                        label = { Text(t("cal.otHours")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedDays.isNotEmpty() && (applyStatus || applyOt),
                onClick = {
                    val otVal = chosenOtText.toDoubleOrNull()?.coerceIn(0.0, 24.0) ?: 0.0
                    val updated = selectedDays.sorted().map { dk ->
                        val existing = effectiveEntryFor(dk)
                        val nextStatus = if (applyStatus) chosenStatus else existing.status
                        val nextOt = if (applyOt) {
                            if (nextStatus == "BASIC_ABSENT" || nextStatus == "FRIDAY" || nextStatus == "HOLIDAY") 0.0 else otVal
                        } else {
                            existing.otHours
                        }
                        existing.copy(status = nextStatus, otHours = nextOt)
                    }
                    onApply(updated)
                },
                modifier = Modifier.testTag("batch_week_apply_button")
            ) {
                Text("${t("batch.apply")} ${selectedDays.size} ${t("batch.daysUnit")}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("sheet.cancel"))
            }
        }
    )
}

@Composable
private fun MonthlyAdjustmentDialog(
    cycleTitle: String,
    currencySymbol: String,
    current: MonthlyAdjustmentEntity?,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (bonusAmount: Double, bonusLabel: String, advanceAmount: Double, advanceLabel: String) -> Unit,
    onClear: () -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    var bonusAmtText by remember {
        mutableStateOf(if ((current?.bonusAmount ?: 0.0) > 0.0) trimZero(current!!.bonusAmount) else "")
    }
    var bonusLabelText by remember { mutableStateOf(current?.bonusLabel.orEmpty()) }
    var advAmtText by remember {
        mutableStateOf(if ((current?.advanceAmount ?: 0.0) > 0.0) trimZero(current!!.advanceAmount) else "")
    }
    var advLabelText by remember { mutableStateOf(current?.advanceLabel.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(t("adj.title"), fontWeight = FontWeight.Bold)
                Text(
                    text = "$cycleTitle · ${t("adj.subtitle")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bonusAmtText,
                    onValueChange = { bonusAmtText = it },
                    label = { Text("${t("adj.bonusAmount")} ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("adj_bonus_amount_input")
                )
                OutlinedTextField(
                    value = bonusLabelText,
                    onValueChange = { bonusLabelText = it },
                    label = { Text(t("adj.bonusLabel")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("adj_bonus_label_input")
                )
                HorizontalDivider()
                OutlinedTextField(
                    value = advAmtText,
                    onValueChange = { advAmtText = it },
                    label = { Text("${t("adj.advanceAmount")} ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("adj_advance_amount_input")
                )
                OutlinedTextField(
                    value = advLabelText,
                    onValueChange = { advLabelText = it },
                    label = { Text(t("adj.advanceLabel")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("adj_advance_label_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        bonusAmtText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        bonusLabelText,
                        advAmtText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        advLabelText
                    )
                },
                modifier = Modifier.testTag("adj_save_button")
            ) {
                Text(t("adj.save"))
            }
        },
        dismissButton = {
            Row {
                if (current != null) {
                    TextButton(onClick = onClear) {
                        Text(t("adj.clear"), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(t("sheet.cancel"))
                }
            }
        }
    )
}

@Composable
private fun CalendarDayCell(
    dateKey: String,
    entry: AttendanceDayEntity,
    isSelected: Boolean,
    isToday: Boolean,
    isGovtHoliday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dayNumber = dateKey.takeLast(2).toIntOrNull()?.toString() ?: dateKey.takeLast(2)

    val bgColor = when (entry.status) {
        "BASIC_ABSENT" -> Color(0xFFF1F5F9)
        "FRIDAY" -> Color(0xFFDCEEF5)
        "HOLIDAY", "COFF" -> Color(0xFFFEF3C7)
        "LATE" -> Color(0xFFFFEDD5)
        else -> Color(0xFFD1FAE5)
    }
    val textColor = when (entry.status) {
        "BASIC_ABSENT" -> Color(0xFF475569)
        "FRIDAY" -> Color(0xFF0B4657)
        "HOLIDAY", "COFF" -> Color(0xFF92400E)
        "LATE" -> Color(0xFF9A3412)
        else -> Color(0xFF065F46)
    }

    val borderStroke = when {
        isSelected -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
        isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(10.dp))
        else -> Modifier
    }

    Box(
        modifier = modifier
            .height(50.dp)
            .background(bgColor, RoundedCornerShape(10.dp))
            .then(borderStroke)
            .clickable { onClick() }
            .padding(2.dp)
            .testTag("calendar_cell_$dateKey"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = dayNumber,
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = textColor
                )
                if (isGovtHoliday) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(Color(0xFFD97706), CircleShape)
                    )
                }
            }
            Text(
                text = when (entry.status) {
                    "BASIC_ABSENT" -> "ABS"
                    "FRIDAY" -> "OFF"
                    "HOLIDAY" -> "HOL"
                    "COFF" -> "COFF"
                    "LATE" -> if (entry.otHours > 0) "${trimZero(entry.otHours)}h" else "LATE"
                    else -> if (entry.otHours > 0) "${trimZero(entry.otHours)}h" else "•"
                },
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        }
    }
}

private fun trimZero(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()

@Composable
private fun StatusDotLegend(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarSummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    muted: Boolean = false
) {
    val color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = color,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = color
        )
    }
}
