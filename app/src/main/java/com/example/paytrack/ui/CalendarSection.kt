package com.example.paytrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.paytrack.data.AttendanceDayEntity
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.ui.theme.JetBrainsMono

@Composable
fun CalendarTab(
    attendanceDays: List<AttendanceDayEntity>,
    onSaveDay: (AttendanceDayEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    // 31 dates of the September 2026 Pay Cycle (2026-08-26 to 2026-09-25)
    val septemberCycleDates = remember {
        listOf(
            "2026-08-26", "2026-08-27", "2026-08-28", "2026-08-29", "2026-08-30", "2026-08-31",
            "2026-09-01", "2026-09-02", "2026-09-03", "2026-09-04", "2026-09-05", "2026-09-06",
            "2026-09-07", "2026-09-08", "2026-09-09", "2026-09-10", "2026-09-11", "2026-09-12",
            "2026-09-13", "2026-09-14", "2026-09-15", "2026-09-16", "2026-09-17", "2026-09-18",
            "2026-09-19", "2026-09-20", "2026-09-21", "2026-09-22", "2026-09-23", "2026-09-24",
            "2026-09-25"
        )
    }

    val dayMap = remember(attendanceDays) {
        attendanceDays.associateBy { it.dateKey }
    }

    var selectedDateKey by remember { mutableStateOf("2026-09-14") }
    val selectedDay = dayMap[selectedDateKey] ?: AttendanceDayEntity(
        dateKey = selectedDateKey,
        status = "PRESENT",
        otHours = 2.0,
        note = ""
    )

    var editStatus by remember(selectedDateKey, selectedDay.status) {
        mutableStateOf(selectedDay.status)
    }
    var editOtText by remember(selectedDateKey, selectedDay.otHours) {
        mutableStateOf(selectedDay.otHours.toString())
    }
    var editNote by remember(selectedDateKey, selectedDay.note) {
        mutableStateOf(selectedDay.note)
    }

    // Live Cycle Summary using the exact payslip formula (Basic 6950 / 31 cycle days * basicAbsentDays)
    val cycleEntries = septemberCycleDates.map { key ->
        dayMap[key] ?: AttendanceDayEntity(key, "PRESENT", 0.0)
    }
    val cycleCalendarDays = septemberCycleDates.size // 31 days (Aug 26 - Sep 25)
    val presentCount = cycleEntries.count { it.status == "PRESENT" || it.status == "LATE" }.toDouble()
    val absentCount = cycleEntries.count { it.status == "BASIC_ABSENT" }.toDouble()
    val fridayCount = cycleEntries.count { it.status == "FRIDAY" }.toDouble()
    val holidayCount = cycleEntries.count { it.status == "HOLIDAY" }.toDouble()
    val cOffCount = cycleEntries.count { it.status == "COFF" }.toDouble()
    val totalOtHours = cycleEntries.sumOf { it.otHours }
    val payableDays = presentCount + fridayCount + holidayCount + cOffCount

    val basicSalary = 6950.00
    val houseRent = 3475.00
    val medical = 2375.00
    val otEarnings = PayrollCalculator.round2(totalOtHours * 66.83)
    val transportAllowance = PayrollCalculator.round2(presentCount * 15.00)
    val foodAllowance = PayrollCalculator.round2(presentCount * 50.00)
    val grossEarnings = PayrollCalculator.round2(
        basicSalary + houseRent + medical + otEarnings + transportAllowance + foodAllowance
    )
    val absentDeduction = PayrollCalculator.calculateAbsentDeduction(
        basicSalary = basicSalary,
        cycleCalendarDays = cycleCalendarDays,
        basicAbsentDays = absentCount
    )
    val netPayable = PayrollCalculator.round2(grossEarnings - absentDeduction)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("calendar_tab_container"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pay-Cycle Calendar (26 Aug – 25 Sep 2026)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "31-Day Cycle • Tap any date to log status or OT hours",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Week header (Aug 26, 2026 is Wednesday)
                val weekDays = listOf("Wed", "Thu", "Fri", "Sat", "Sun", "Mon", "Tue")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDays.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 31-day grid (rows of 7)
                val rows = septemberCycleDates.chunked(7)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowDates ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (i in 0 until 7) {
                                val dateKey = rowDates.getOrNull(i)
                                if (dateKey != null) {
                                    val entry = dayMap[dateKey]
                                        ?: AttendanceDayEntity(dateKey, "PRESENT", 0.0)
                                    val isSelected = dateKey == selectedDateKey
                                    CalendarDayCell(
                                        dateKey = dateKey,
                                        entry = entry,
                                        isSelected = isSelected,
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
                    StatusDotLegend(Color(0xFF1E6F5C), "Present (${presentCount.toInt()})")
                    StatusDotLegend(Color(0xFFB42318), "Absent (${absentCount.toInt()})")
                    StatusDotLegend(Color(0xFF0F4C5C), "Friday (${fridayCount.toInt()})")
                    StatusDotLegend(Color(0xFFE36414), "Holiday/C-Off (${(holidayCount + cOffCount).toInt()})")
                }
            }
        }

        // Day Editor Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Edit Day: $selectedDateKey",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val statuses = listOf("PRESENT", "BASIC_ABSENT", "FRIDAY", "HOLIDAY", "COFF", "LATE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statuses.take(3).forEach { st ->
                        FilterChip(
                            selected = editStatus == st,
                            onClick = {
                                editStatus = st
                                if (st == "BASIC_ABSENT" || st == "FRIDAY" || st == "HOLIDAY") {
                                    editOtText = "0.0"
                                }
                            },
                            label = { Text(st.replace("BASIC_", "")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statuses.drop(3).forEach { st ->
                        FilterChip(
                            selected = editStatus == st,
                            onClick = { editStatus = st },
                            label = { Text(st) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editOtText,
                        onValueChange = { editOtText = it },
                        label = { Text("OT Hours") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("calendar_day_ot_input")
                    )
                    OutlinedTextField(
                        value = editNote,
                        onValueChange = { editNote = it },
                        label = { Text("Note") },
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
                                note = editNote
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("calendar_save_day_button")
                ) {
                    Text("Update Day ($selectedDateKey)")
                }
            }
        }

        // Live Calendar Cycle Salary Summary Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Live Calendar Cycle Payroll Summary ($cycleCalendarDays Days)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                CalendarSummaryRow("Working Days / Payable Days", "${presentCount}d / ${payableDays}d")
                CalendarSummaryRow("Total Overtime (${totalOtHours}h × ৳66.83)", formatBdt(otEarnings))
                CalendarSummaryRow("Transport (${presentCount.toInt()}d × ৳15)", formatBdt(transportAllowance))
                CalendarSummaryRow("Food Allowance (${presentCount.toInt()}d × ৳50)", formatBdt(foodAllowance))
                CalendarSummaryRow("Total Gross Earnings (মোট আয়)", formatBdt(grossEarnings), bold = true)
                CalendarSummaryRow(
                    "Absent Deduction (৳6,950 ÷ $cycleCalendarDays × $absentCount)",
                    "-${formatBdt(absentDeduction)}",
                    bold = true
                )
                HorizontalDivider()
                CalendarSummaryRow("Net Payable (মোট প্রদেয়)", formatBdt(netPayable), bold = true)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CalendarDayCell(
    dateKey: String,
    entry: AttendanceDayEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dayNumber = dateKey.takeLast(2)
    val monthNumber = dateKey.substring(5, 7)
    val label = if (dayNumber == "26" || dayNumber == "01") "$monthNumber/$dayNumber" else dayNumber

    val bgColor = when (entry.status) {
        "BASIC_ABSENT" -> Color(0xFFFEE4E2)
        "FRIDAY" -> Color(0xFFD6EEF4)
        "HOLIDAY", "COFF" -> Color(0xFFFFE5D4)
        else -> Color(0xFFD3F3EA)
    }
    val textColor = when (entry.status) {
        "BASIC_ABSENT" -> Color(0xFFB42318)
        "FRIDAY" -> Color(0xFF0F4C5C)
        "HOLIDAY", "COFF" -> Color(0xFF9A3412)
        else -> Color(0xFF072B22)
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .background(bgColor, RoundedCornerShape(10.dp))
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(4.dp)
            .testTag("calendar_cell_$dateKey"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = when (entry.status) {
                    "BASIC_ABSENT" -> "ABS"
                    "FRIDAY" -> "FRI"
                    "HOLIDAY" -> "HOL"
                    "COFF" -> "COFF"
                    else -> "${entry.otHours}h"
                },
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelMedium,
                color = textColor
            )
        }
    }
}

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
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarSummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
