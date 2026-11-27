package com.example.paytrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.paytrack.BuildConfig
import com.example.paytrack.data.AppUpdateState
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import java.util.Calendar

@Composable
fun ConfigTab(
    config: PayrollConfigEntity,
    autoSyncBdHolidays: Boolean,
    holidaySyncStatus: String,
    updateState: AppUpdateState,
    onToggleAutoSyncBdHolidays: (Boolean) -> Unit,
    onForceSyncHolidays: () -> Unit,
    onCheckForUpdateNow: (repoSlug: String) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onSaveConfig: (PayrollConfigEntity) -> Unit,
    onApplyPreset: (PayrollConfigEntity) -> Unit,
    onClearAllRecords: () -> Unit,
    modifier: Modifier = Modifier
) {
    var companyName by remember { mutableStateOf(config.companyName) }
    var employeeName by remember { mutableStateOf(config.employeeName) }
    var employeeId by remember { mutableStateOf(config.employeeId) }
    var designation by remember { mutableStateOf(config.designation) }
    var currencySymbol by remember { mutableStateOf(config.currencySymbol) }

    var basicText by remember { mutableStateOf(formatPlain(config.basicSalary)) }
    var houseRentText by remember { mutableStateOf(formatPlain(config.houseRent)) }
    var medicalText by remember { mutableStateOf(formatPlain(config.medicalAllowance)) }
    var otherAllowanceText by remember { mutableStateOf(formatPlain(config.otherFixedAllowance)) }
    var attendanceBonusText by remember { mutableStateOf(formatPlain(config.attendanceBonus)) }

    var useAutoOt by remember { mutableStateOf(config.otDivisor > 0.0) }
    var otDivisorText by remember { mutableStateOf(if (config.otDivisor > 0.0) formatPlain(config.otDivisor) else "104") }
    var customOtRateText by remember { mutableStateOf(formatPlain(config.customOtRate)) }

    var transportMode by remember { mutableStateOf(config.transportMode) }
    var transportRateText by remember { mutableStateOf(formatPlain(config.transportRate)) }
    var foodMode by remember { mutableStateOf(config.foodMode) }
    var foodRateText by remember { mutableStateOf(formatPlain(config.foodRate)) }

    var cycleStartDayText by remember { mutableStateOf(config.cycleStartDay.toString()) }
    var weeklyOffDay by remember { mutableStateOf(config.weeklyOffDay) }
    var absentRule by remember { mutableStateOf(config.absentRule) }
    var taxPercentText by remember { mutableStateOf(formatPlain(config.taxPercent)) }
    var fixedDeductionText by remember { mutableStateOf(formatPlain(config.fixedDeduction)) }
    var githubRepoText by remember { mutableStateOf(config.githubRepo) }
    var autoCheckUpdates by remember { mutableStateOf(config.autoCheckUpdates) }

    var showClearDialog by remember { mutableStateOf(false) }

    // Keep form fields synced if user applies a preset or restores from Cloud
    LaunchedEffect(config) {
        companyName = config.companyName
        employeeName = config.employeeName
        employeeId = config.employeeId
        designation = config.designation
        currencySymbol = config.currencySymbol
        basicText = formatPlain(config.basicSalary)
        houseRentText = formatPlain(config.houseRent)
        medicalText = formatPlain(config.medicalAllowance)
        otherAllowanceText = formatPlain(config.otherFixedAllowance)
        attendanceBonusText = formatPlain(config.attendanceBonus)
        useAutoOt = config.otDivisor > 0.0
        otDivisorText = if (config.otDivisor > 0.0) formatPlain(config.otDivisor) else "104"
        customOtRateText = formatPlain(config.customOtRate)
        transportMode = config.transportMode
        transportRateText = formatPlain(config.transportRate)
        foodMode = config.foodMode
        foodRateText = formatPlain(config.foodRate)
        cycleStartDayText = config.cycleStartDay.toString()
        weeklyOffDay = config.weeklyOffDay
        absentRule = config.absentRule
        taxPercentText = formatPlain(config.taxPercent)
        fixedDeductionText = formatPlain(config.fixedDeduction)
        githubRepoText = config.githubRepo
        autoCheckUpdates = config.autoCheckUpdates
    }

    val liveBasic = basicText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveHouseRent = houseRentText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveMedical = medicalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveOther = otherAllowanceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveFixedGross = PayrollCalculator.round2(liveBasic + liveHouseRent + liveMedical + liveOther)
    val liveDivisor = if (useAutoOt) (otDivisorText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 104.0) else 0.0
    val liveCustomOt = customOtRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveEffectiveOt = if (useAutoOt && liveDivisor > 0.0) PayrollCalculator.round2(liveBasic / liveDivisor) else liveCustomOt
    val liveOneDayAbsent31 = PayrollCalculator.calculateAbsentDeduction(
        basicSalary = liveBasic,
        fixedGross = liveFixedGross,
        cycleCalendarDays = 31,
        absentDays = 1.0,
        absentRule = absentRule
    )
    val liveOneDayAbsent30 = PayrollCalculator.calculateAbsentDeduction(
        basicSalary = liveBasic,
        fixedGross = liveFixedGross,
        cycleCalendarDays = 30,
        absentDays = 1.0,
        absentRule = absentRule
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("config_tab_container"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Start Templates for Any User / Company
        ConfigSectionCard(
            title = "Quick-Start Company Templates",
            subtitle = "Tailor PayTrack to your workplace in one tap, or customize every field below.",
            icon = Icons.Default.Business
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onApplyPreset(PayrollCalculator.presetIndustrial26th(employeeName)) },
                    modifier = Modifier.testTag("preset_industrial_button")
                ) {
                    Text("Industrial (26th–25th)")
                }
                OutlinedButton(
                    onClick = { onApplyPreset(PayrollCalculator.presetCorporateMonthly(employeeName)) },
                    modifier = Modifier.testTag("preset_corporate_button")
                ) {
                    Text("Corporate (1st–End)")
                }
                OutlinedButton(
                    onClick = { onApplyPreset(PayrollCalculator.presetRetailShift(employeeName)) },
                    modifier = Modifier.testTag("preset_retail_button")
                ) {
                    Text("Shift / Retail")
                }
            }
        }

        // Section 1: Employee & Employer Profile
        ConfigSectionCard(
            title = "Profile & Employer",
            subtitle = "Displayed on your Overview dashboard and payslip headers.",
            icon = Icons.Default.Badge
        ) {
            OutlinedTextField(
                value = companyName,
                onValueChange = { companyName = it },
                label = { Text("Company / Organization Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("config_company_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = employeeName,
                    onValueChange = { employeeName = it },
                    label = { Text("Employee Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f).testTag("config_employee_name_input")
                )
                OutlinedTextField(
                    value = employeeId,
                    onValueChange = { employeeId = it },
                    label = { Text("Staff ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("config_employee_id_input")
                )
            }
            OutlinedTextField(
                value = designation,
                onValueChange = { designation = it },
                label = { Text("Designation / Department / Grade") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("config_designation_input")
            )

            Text(
                text = "Currency",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val currencies = listOf("৳", "$", "€", "£", "₹", "AED", "SAR")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currencies.forEach { sym ->
                    FilterChip(
                        selected = currencySymbol == sym,
                        onClick = { currencySymbol = sym },
                        label = { Text(sym, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("currency_chip_$sym")
                    )
                }
            }
        }

        // Section 2: Salary Structure
        ConfigSectionCard(
            title = "Monthly Salary Structure",
            subtitle = "Base earnings used across your Calendar and monthly Payslips.",
            icon = Icons.Default.AccountBalanceWallet
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DecimalInput(
                    value = basicText,
                    onValueChange = { basicText = it },
                    label = "Basic Salary ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_basic_input")
                )
                DecimalInput(
                    value = houseRentText,
                    onValueChange = { houseRentText = it },
                    label = "House Rent ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_house_rent_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DecimalInput(
                    value = medicalText,
                    onValueChange = { medicalText = it },
                    label = "Medical ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_medical_input")
                )
                DecimalInput(
                    value = otherAllowanceText,
                    onValueChange = { otherAllowanceText = it },
                    label = "Other Fixed ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_other_fixed_input")
                )
            }
            DecimalInput(
                value = attendanceBonusText,
                onValueChange = { attendanceBonusText = it },
                label = "Perfect Attendance Bonus ($currencySymbol, if 0 absent/late)",
                modifier = Modifier.fillMaxWidth().testTag("config_attendance_bonus_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fixed Monthly Gross",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = PayrollCalculator.formatCurrency(liveFixedGross, currencySymbol),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Section 3: Overtime & Variable Allowances
        ConfigSectionCard(
            title = "Overtime & Allowances",
            subtitle = "Configure hourly OT calculation and daily or monthly benefits.",
            icon = Icons.Default.Schedule
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = useAutoOt,
                    onClick = { useAutoOt = true },
                    label = { Text("Auto (Basic ÷ Divisor)") },
                    modifier = Modifier.weight(1f).testTag("ot_mode_auto")
                )
                FilterChip(
                    selected = !useAutoOt,
                    onClick = { useAutoOt = false },
                    label = { Text("Custom Rate") },
                    modifier = Modifier.weight(1f).testTag("ot_mode_custom")
                )
            }

            if (useAutoOt) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DecimalInput(
                        value = otDivisorText,
                        onValueChange = { otDivisorText = it },
                        label = "OT Divisor (e.g. 104 for 2×)",
                        modifier = Modifier.weight(1.2f).testTag("config_ot_divisor_input")
                    )
                    FilterChip(
                        selected = otDivisorText == "104",
                        onClick = { otDivisorText = "104" },
                        label = { Text("÷104 (2×)") }
                    )
                    FilterChip(
                        selected = otDivisorText == "208",
                        onClick = { otDivisorText = "208" },
                        label = { Text("÷208 (1×)") }
                    )
                }
            } else {
                DecimalInput(
                    value = customOtRateText,
                    onValueChange = { customOtRateText = it },
                    label = "Hourly OT Rate ($currencySymbol/hr)",
                    modifier = Modifier.fillMaxWidth().testTag("config_ot_custom_input")
                )
            }

            Text(
                text = "Effective OT Rate: ${PayrollCalculator.formatCurrency(liveEffectiveOt, currencySymbol)}/hr",
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.tertiary
            )

            HorizontalDivider()

            // Transport Allowance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DecimalInput(
                    value = transportRateText,
                    onValueChange = { transportRateText = it },
                    label = "Transport ($currencySymbol)",
                    modifier = Modifier.weight(1.2f).testTag("config_transport_input")
                )
                FilterChip(
                    selected = transportMode == "DAILY",
                    onClick = { transportMode = "DAILY" },
                    label = { Text("Daily") }
                )
                FilterChip(
                    selected = transportMode == "MONTHLY",
                    onClick = { transportMode = "MONTHLY" },
                    label = { Text("Monthly") }
                )
            }

            // Food Allowance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DecimalInput(
                    value = foodRateText,
                    onValueChange = { foodRateText = it },
                    label = "Food / Meal ($currencySymbol)",
                    modifier = Modifier.weight(1.2f).testTag("config_food_input")
                )
                FilterChip(
                    selected = foodMode == "DAILY",
                    onClick = { foodMode = "DAILY" },
                    label = { Text("Daily") }
                )
                FilterChip(
                    selected = foodMode == "MONTHLY",
                    onClick = { foodMode = "MONTHLY" },
                    label = { Text("Monthly") }
                )
            }
        }

        // Section 4: Pay Cycle, Holidays & Deduction Rules
        ConfigSectionCard(
            title = "Pay Cycle, Holidays & Deductions",
            subtitle = "Customize cycle cut-off date, weekly rest day, BD Govt holiday sync, and absent formula.",
            icon = Icons.Default.CalendarMonth
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cycleStartDayText,
                    onValueChange = { v ->
                        val digits = v.filter { it.isDigit() }.take(2)
                        cycleStartDayText = digits
                    },
                    label = { Text("Cycle Start Day (1–28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f).testTag("config_cycle_start_input")
                )
                FilterChip(
                    selected = cycleStartDayText == "1",
                    onClick = { cycleStartDayText = "1" },
                    label = { Text("1st–End") }
                )
                FilterChip(
                    selected = cycleStartDayText == "26",
                    onClick = { cycleStartDayText = "26" },
                    label = { Text("26th–25th") }
                )
            }

            Text(
                text = "Weekly Off Day",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("FRIDAY" to "Friday", "SATURDAY" to "Saturday", "SUNDAY" to "Sunday").forEach { (key, label) ->
                    FilterChip(
                        selected = weeklyOffDay == key,
                        onClick = { weeklyOffDay = key },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f).testTag("weekly_off_$key")
                    )
                }
            }

            HorizontalDivider()

            // Automatic Bangladesh Government Holiday Sync
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = "Bangladesh Govt Holidays",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column {
                        Text(
                            text = "Auto-Sync BD Govt Holidays",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = holidaySyncStatus,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = autoSyncBdHolidays,
                    onCheckedChange = onToggleAutoSyncBdHolidays,
                    modifier = Modifier.testTag("config_bd_holidays_switch")
                )
            }

            if (autoSyncBdHolidays) {
                OutlinedButton(
                    onClick = onForceSyncHolidays,
                    modifier = Modifier.fillMaxWidth().testTag("config_sync_holidays_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Refresh BD Govt Holidays",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Refresh ${Calendar.getInstance().get(Calendar.YEAR)} BD Govt Holidays",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Absent Deduction Formula",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val rules = listOf(
                "BASIC_CYCLE_DAYS" to "Basic ÷ Cycle Days",
                "BASIC_30_DAYS" to "Basic ÷ 30 Days",
                "GROSS_CYCLE_DAYS" to "Gross ÷ Cycle Days",
                "GROSS_30_DAYS" to "Gross ÷ 30 Days"
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rules.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (key, label) ->
                            FilterChip(
                                selected = absentRule == key,
                                onClick = { absentRule = key },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f).testTag("absent_rule_$key")
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "1 Absent Day = ${PayrollCalculator.formatCurrency(liveOneDayAbsent30, currencySymbol)} (30d cycle) • ${PayrollCalculator.formatCurrency(liveOneDayAbsent31, currencySymbol)} (31d cycle)",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DecimalInput(
                    value = taxPercentText,
                    onValueChange = { taxPercentText = it },
                    label = "Tax / PF (%)",
                    modifier = Modifier.weight(1f).testTag("config_tax_percent_input")
                )
                DecimalInput(
                    value = fixedDeductionText,
                    onValueChange = { fixedDeductionText = it },
                    label = "Fixed Ded. ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_fixed_deduction_input")
                )
            }
        }

        // Section 5: GitHub Release Auto-Updater
        ConfigSectionCard(
            title = "GitHub Release Auto-Updates",
            subtitle = "Installed version v${BuildConfig.VERSION_NAME}. Automatically prompt users to download & install new GitHub Releases.",
            icon = Icons.Default.SystemUpdate
        ) {
            OutlinedTextField(
                value = githubRepoText,
                onValueChange = { githubRepoText = it },
                label = { Text("GitHub Repository (owner/repo)") },
                placeholder = { Text("e.g. yourusername/PayTrack") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_github_repo_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-check updates on launch",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Pop up when a newer GitHub release is live",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoCheckUpdates,
                    onCheckedChange = { autoCheckUpdates = it },
                    modifier = Modifier.testTag("config_auto_update_switch")
                )
            }

            val updateStatusText = when (updateState) {
                is AppUpdateState.Idle -> "Current app version: v${BuildConfig.VERSION_NAME}"
                is AppUpdateState.Checking -> "Checking GitHub Releases..."
                is AppUpdateState.UpToDate -> "Up to date (v${updateState.currentVersion})"
                is AppUpdateState.UpdateAvailable -> "New release available: ${updateState.release.tagName}"
                is AppUpdateState.Downloading -> "Downloading ${updateState.release.tagName} (${updateState.progressPercent}%)"
                is AppUpdateState.ReadyToInstall -> "Downloaded ${updateState.release.tagName} — ready to install"
                is AppUpdateState.Error -> updateState.message
            }
            Text(
                text = updateStatusText,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelMedium,
                color = if (updateState is AppUpdateState.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onCheckForUpdateNow(githubRepoText) },
                    enabled = updateState !is AppUpdateState.Checking && updateState !is AppUpdateState.Downloading,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("config_check_update_button")
                ) {
                    if (updateState is AppUpdateState.Checking) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "Check for Updates",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Check Updates",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                if (updateState is AppUpdateState.UpdateAvailable ||
                    updateState is AppUpdateState.Downloading ||
                    updateState is AppUpdateState.ReadyToInstall
                ) {
                    Button(
                        onClick = onOpenUpdateDialog,
                        modifier = Modifier.testTag("config_open_update_dialog_button")
                    ) {
                        Text("Install")
                    }
                }
            }
        }

        // Primary Save Action
        Button(
            onClick = {
                val safeCycleStart = (cycleStartDayText.toIntOrNull() ?: 26).coerceIn(1, 28)
                val updated = PayrollConfigEntity(
                    id = 1,
                    companyName = companyName.trim().ifEmpty { "My Company" },
                    employeeName = employeeName.trim(),
                    employeeId = employeeId.trim(),
                    designation = designation.trim(),
                    currencySymbol = currencySymbol.ifBlank { "৳" },
                    basicSalary = liveBasic,
                    houseRent = liveHouseRent,
                    medicalAllowance = liveMedical,
                    otherFixedAllowance = liveOther,
                    attendanceBonus = attendanceBonusText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    otDivisor = liveDivisor,
                    customOtRate = liveCustomOt,
                    transportMode = transportMode,
                    transportRate = transportRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    foodMode = foodMode,
                    foodRate = foodRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    cycleStartDay = safeCycleStart,
                    weeklyOffDay = weeklyOffDay,
                    absentRule = absentRule,
                    taxPercent = taxPercentText.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 0.0,
                    fixedDeduction = fixedDeductionText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    githubRepo = githubRepoText.trim(),
                    autoCheckUpdates = autoCheckUpdates
                )
                onSaveConfig(updated)
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("config_save_button")
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Save Configuration"
            )
            Text(
                text = "Save Payroll Configuration",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        // Start Fresh / Clear Data for switching profiles
        OutlinedButton(
            onClick = { showClearDialog = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("config_clear_records_button")
        ) {
            Icon(
                imageVector = Icons.Default.DeleteSweep,
                contentDescription = "Start Fresh"
            )
            Text(
                text = "Start Fresh (Clear Local Payslips & Calendar)",
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Local Records?") },
            text = {
                Text("This removes all locally stored payslips and calendar logs on this device so you can start fresh with your own company records. Your saved configuration and cloud backups remain intact.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllRecords()
                    }
                ) {
                    Text("Clear Records", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ConfigSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun DecimalInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                onValueChange(input)
            }
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier
    )
}

private fun formatPlain(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
