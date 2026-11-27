package com.example.paytrack.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.ui.theme.JetBrainsMono

@Composable
fun CalculatorTab(
    onSaveCalculatedPayslip: (
        monthTitleEn: String,
        slipNumber: String,
        cycleDays: Int,
        workingDays: Double,
        absentDays: Double,
        fridayDays: Double,
        holidayDays: Double,
        cOffDays: Double,
        otHours: Double,
        basic: Double,
        houseRent: Double,
        medical: Double,
        otRate: Double,
        transportRate: Double,
        foodRate: Double
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var monthName by remember { mutableStateOf("September 2026") }
    var slipNumber by remember { mutableStateOf("SLIP/67980") }
    var cycleDays by remember { mutableIntStateOf(31) }
    var workingDaysText by remember { mutableStateOf("24.0") }
    var basicAbsentDaysText by remember { mutableStateOf("1.0") }
    var fridayDaysText by remember { mutableStateOf("5.0") }
    var holidayDaysText by remember { mutableStateOf("1.0") }
    var cOffDaysText by remember { mutableStateOf("0.0") }
    var otHoursText by remember { mutableStateOf("47.5") }

    var basicText by remember { mutableStateOf("6950.00") }
    var houseRentText by remember { mutableStateOf("3475.00") }
    var medicalText by remember { mutableStateOf("2375.00") }
    var otRateText by remember { mutableStateOf("66.83") }
    var transportRateText by remember { mutableStateOf("15.00") }
    var foodRateText by remember { mutableStateOf("50.00") }
    var savedBanner by remember { mutableStateOf(false) }

    val workingDays = workingDaysText.toDoubleOrNull() ?: 0.0
    val absentDays = basicAbsentDaysText.toDoubleOrNull() ?: 0.0
    val fridayDays = fridayDaysText.toDoubleOrNull() ?: 0.0
    val holidayDays = holidayDaysText.toDoubleOrNull() ?: 0.0
    val cOffDays = cOffDaysText.toDoubleOrNull() ?: 0.0
    val otHours = otHoursText.toDoubleOrNull() ?: 0.0

    val basic = basicText.toDoubleOrNull() ?: 6950.0
    val houseRent = houseRentText.toDoubleOrNull() ?: 3475.0
    val medical = medicalText.toDoubleOrNull() ?: 2375.0
    val otRate = otRateText.toDoubleOrNull() ?: 66.83
    val transportRate = transportRateText.toDoubleOrNull() ?: 15.0
    val foodRate = foodRateText.toDoubleOrNull() ?: 50.0

    val otAmount = PayrollCalculator.round2(otHours * otRate)
    val transportAllowance = PayrollCalculator.round2(workingDays * transportRate)
    val foodAllowance = PayrollCalculator.round2(workingDays * foodRate)
    val grossEarnings = PayrollCalculator.round2(
        basic + houseRent + medical + otAmount + transportAllowance + foodAllowance
    )

    // Exact payslip formula: Basic / Actual Calendar Days in 26th-25th Pay Period * Basic Absent Days
    val absentDeduction = PayrollCalculator.calculateAbsentDeduction(
        basicSalary = basic,
        cycleCalendarDays = cycleDays,
        basicAbsentDays = absentDays
    )
    val netPayable = PayrollCalculator.round2(grossEarnings - absentDeduction)
    val payableDays = workingDays + fridayDays + holidayDays + cOffDays

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Tex Fasteners (BD) Ltd — WG 5 Payroll Calculator",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Load Month Preset:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            monthName = "July 2026"
                            slipNumber = "SLIP/64734"
                            cycleDays = 30
                            workingDaysText = "26.0"
                            basicAbsentDaysText = "0.0"
                            fridayDaysText = "3.0"
                            holidayDaysText = "1.0"
                            cOffDaysText = "1.0"
                            otHoursText = "50.0"
                            foodRateText = "45.00"
                            savedBanner = false
                        },
                        modifier = Modifier.weight(1f).testTag("preset_jul_button")
                    ) { Text("Jul") }
                    OutlinedButton(
                        onClick = {
                            monthName = "August 2026"
                            slipNumber = "SLIP/67177"
                            cycleDays = 31
                            workingDaysText = "27.0"
                            basicAbsentDaysText = "0.0"
                            fridayDaysText = "2.0"
                            holidayDaysText = "1.0"
                            cOffDaysText = "1.0"
                            otHoursText = "62.0"
                            foodRateText = "50.00"
                            savedBanner = false
                        },
                        modifier = Modifier.weight(1f).testTag("preset_aug_button")
                    ) { Text("Aug") }
                    OutlinedButton(
                        onClick = {
                            monthName = "September 2026"
                            slipNumber = "SLIP/67980"
                            cycleDays = 31
                            workingDaysText = "24.0"
                            basicAbsentDaysText = "1.0"
                            fridayDaysText = "5.0"
                            holidayDaysText = "1.0"
                            cOffDaysText = "0.0"
                            otHoursText = "47.5"
                            foodRateText = "50.00"
                            savedBanner = false
                        },
                        modifier = Modifier.weight(1f).testTag("preset_sep_button")
                    ) { Text("Sep") }
                    OutlinedButton(
                        onClick = {
                            monthName = "October 2026"
                            slipNumber = "SLIP/69066"
                            cycleDays = 30
                            workingDaysText = "26.0"
                            basicAbsentDaysText = "0.0"
                            fridayDaysText = "2.0"
                            holidayDaysText = "1.0"
                            cOffDaysText = "1.0"
                            otHoursText = "69.0"
                            foodRateText = "50.00"
                            savedBanner = false
                        },
                        modifier = Modifier.weight(1f).testTag("preset_oct_button")
                    ) { Text("Oct") }
                }
            }
        }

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
                    text = "Pay Cycle & Attendance Inputs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Cycle Calendar Days (26th–25th):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    FilterChip(
                        selected = cycleDays == 30,
                        onClick = { cycleDays = 30 },
                        label = { Text("30 Days") },
                        modifier = Modifier.testTag("cycle_30_chip")
                    )
                    FilterChip(
                        selected = cycleDays == 31,
                        onClick = { cycleDays = 31 },
                        label = { Text("31 Days") },
                        modifier = Modifier.testTag("cycle_31_chip")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = workingDaysText,
                        onValueChange = { workingDaysText = it },
                        label = { Text("Working Days (কর্ম দিবস)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("input_working_days")
                    )
                    OutlinedTextField(
                        value = basicAbsentDaysText,
                        onValueChange = { basicAbsentDaysText = it },
                        label = { Text("Basic Absent (অনুপস্থিত)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("input_absent_days")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = otHoursText,
                        onValueChange = { otHoursText = it },
                        label = { Text("OT Hours (ওটি ঘন্টা)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("input_ot_hours")
                    )
                    OutlinedTextField(
                        value = cOffDaysText,
                        onValueChange = { cOffDaysText = it },
                        label = { Text("C-Off Days (সি-অফ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("input_coff_days")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fridayDaysText,
                        onValueChange = { fridayDaysText = it },
                        label = { Text("Fridays (শুক্রবার)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = holidayDaysText,
                        onValueChange = { holidayDaysText = it },
                        label = { Text("Holidays (ছুটির দিন)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Payslip Calculation Summary",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                CalcRow("Payable Days (মোট প্রদেয় দিন)", "${payableDays} days")
                CalcRow("Basic Salary (মূল বেতন)", formatBdt(basic))
                CalcRow("House Rent (বাড়ি ভাড়া - 50%)", formatBdt(houseRent))
                CalcRow("Medical Allowance (চিকিৎসা ভাতা)", formatBdt(medical))
                CalcRow("Overtime (${otHours}h × ৳${otRate})", formatBdt(otAmount))
                CalcRow("Transport (${workingDays}d × ৳${transportRate})", formatBdt(transportAllowance))
                CalcRow("Food Allowance (${workingDays}d × ৳${foodRate})", formatBdt(foodAllowance))
                HorizontalDivider()
                CalcRow("Total Gross Earnings (মোট আয়)", formatBdt(grossEarnings), bold = true)
                CalcRow(
                    "Basic Absent Deduction (৳6,950 ÷ $cycleDays × $absentDays)",
                    "-${formatBdt(absentDeduction)}",
                    bold = true
                )
                HorizontalDivider()
                CalcRow(
                    "Net Payable (মোট প্রদেয়)",
                    formatBdt(netPayable),
                    bold = true
                )

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        onSaveCalculatedPayslip(
                            monthName,
                            slipNumber,
                            cycleDays,
                            workingDays,
                            absentDays,
                            fridayDays,
                            holidayDays,
                            cOffDays,
                            otHours,
                            basic,
                            houseRent,
                            medical,
                            otRate,
                            transportRate,
                            foodRate
                        )
                        savedBanner = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_calc_payslip_button")
                ) {
                    Text("Save to Dashboard")
                }
                if (savedBanner) {
                    Text(
                        text = "Saved to Dashboard!",
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CalcRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
