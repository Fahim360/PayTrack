package com.example.paytrack.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.BiometricAvailability
import com.example.paytrack.data.CompanyDirectoryHelper
import com.example.paytrack.data.CompanyProfile
import com.example.paytrack.data.PayCycleDateHelper
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.SalaryRevisionEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import java.util.Calendar

@Composable
fun ConfigTab(
    config: PayrollConfigEntity,
    linkedCompany: CompanyProfile? = null,
    onOpenCompanyPicker: () -> Unit = {},
    onOpenRequestCompany: () -> Unit = {},
    salaryRevisions: List<SalaryRevisionEntity>,
    biometricLockEnabled: Boolean,
    biometricAvailability: BiometricAvailability,
    onToggleBiometricLock: (Boolean) -> Unit,
    onOpenBiometricSettings: () -> Unit,
    autoSyncBdHolidays: Boolean,
    holidaySyncStatus: String,
    onToggleAutoSyncBdHolidays: (Boolean) -> Unit,
    onForceSyncHolidays: () -> Unit,
    onSaveConfig: (PayrollConfigEntity) -> Unit,
    onScheduleSalaryChange: (
        year: Int,
        month1Based: Int,
        basic: Double,
        houseRent: Double,
        medical: Double,
        other: Double,
        otDivisor: Double,
        customOt: Double,
        transport: Double,
        food: Double,
        note: String
    ) -> Unit,
    onDeleteSalaryRevision: (Int) -> Unit,
    onApplyPreset: (PayrollConfigEntity) -> Unit,
    onClearAllRecords: () -> Unit,
    lang: AppLanguage = AppLanguage.EN,
    modifier: Modifier = Modifier
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    val isCompanyLocked = linkedCompany != null

    var companyName by remember { mutableStateOf(config.companyName) }
    var employeeName by remember { mutableStateOf(config.employeeName) }
    var employeeId by remember { mutableStateOf(config.employeeId) }
    var section by remember { mutableStateOf(config.section) }
    var designation by remember { mutableStateOf(config.designation) }
    var payGroup by remember { mutableStateOf(config.payGroup) }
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

    var showMoreSettings by remember { mutableStateOf(false) }
    var showSalaryChangeDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(config) {
        companyName = config.companyName
        employeeName = config.employeeName
        employeeId = config.employeeId
        section = config.section
        designation = config.designation
        payGroup = config.payGroup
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
    }

    val liveBasic = basicText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveHouseRent = houseRentText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveMedical = medicalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveOther = otherAllowanceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveFixedGross = PayrollCalculator.round2(liveBasic + liveHouseRent + liveMedical + liveOther)
    val liveDivisor = if (useAutoOt) (otDivisorText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 104.0) else 0.0
    val liveCustomOt = customOtRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveEffectiveOt = if (useAutoOt && liveDivisor > 0.0) PayrollCalculator.round2(liveBasic / liveDivisor) else liveCustomOt

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("config_tab_container"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Company Status Banner (Linked Company vs Custom Mode)
        if (linkedCompany != null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_linked_company_banner")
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
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = t("co.rulesLockedTitle"),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = linkedCompany.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = CompanyDirectoryHelper.formatCompanyRuleSummary(linkedCompany, lang),
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Text(
                        text = t("co.rulesLockedNote"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenCompanyPicker,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("config_change_company_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = t("co.changeCompany"),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_custom_mode_banner")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Business,
                                contentDescription = t("co.customModeTitle"),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(8.dp).size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = t("co.customModeTitle"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = t("co.customModeNote"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenCompanyPicker,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("config_change_company_button")
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = t("co.changeCompany"),
                                modifier = Modifier.padding(start = 4.dp),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenRequestCompany,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("config_request_company_button")
                        ) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = t("co.requestMyCompany"),
                                modifier = Modifier.padding(start = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Card 1: Employee Profile (Always Editable)
        ConfigSectionCard(
            title = t("co.employeeProfile"),
            subtitle = t("co.employeeProfileDesc"),
            icon = Icons.Default.Badge
        ) {
            if (!isCompanyLocked) {
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text(t("cfg.company")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("config_company_input")
                )
            }
            EmployeeProfileFields(
                employeeName = employeeName,
                onEmployeeNameChange = { employeeName = it },
                employeeId = employeeId,
                onEmployeeIdChange = { employeeId = it },
                section = section,
                onSectionChange = { section = it },
                designation = designation,
                onDesignationChange = { designation = it },
                payGroup = payGroup,
                onPayGroupChange = { payGroup = it },
                companyPayGroups = linkedCompany?.payGroups.orEmpty(),
                lang = lang
            )
        }

        // Card 2: My Salary & Scheduled Raises
        ConfigSectionCard(
            title = t("cfg.mySalary"),
            subtitle = t("cfg.mySalaryDesc"),
            icon = Icons.Default.AccountBalanceWallet
        ) {
            if (!isCompanyLocked) {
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DecimalInput(
                    value = basicText,
                    onValueChange = { basicText = it },
                    label = "${t("cfg.basic")} ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_basic_input")
                )
                DecimalInput(
                    value = houseRentText,
                    onValueChange = { houseRentText = it },
                    label = "${t("cfg.houseRent")} ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_house_rent_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DecimalInput(
                    value = medicalText,
                    onValueChange = { medicalText = it },
                    label = "${t("cfg.medical")} ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_medical_input")
                )
                DecimalInput(
                    value = otherAllowanceText,
                    onValueChange = { otherAllowanceText = it },
                    label = "${t("cfg.other")} ($currencySymbol)",
                    modifier = Modifier.weight(1f).testTag("config_other_fixed_input")
                )
            }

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
                        text = t("cfg.monthlySalary"),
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

            // Schedule Salary Change / Raise for This Month or Next Month
            FilledTonalButton(
                onClick = { showSalaryChangeDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("config_schedule_raise_button")
            ) {
                Icon(
                    imageVector = Icons.Default.TrendingUp,
                    contentDescription = t("cfg.scheduleRaise"),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = t("cfg.scheduleRaise"),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            if (salaryRevisions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = t("cfg.scheduledRaises"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    salaryRevisions.forEach { rev ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "From ${rev.effectiveLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${PayrollCalculator.formatCurrency(rev.fixedGross, currencySymbol)}/mo • ${rev.note}",
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSalaryRevision(rev.effectiveMonthOrder) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remove salary change",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Pay Cycle & Overtime (Read-Only when linked to Admin-managed Company)
        if (linkedCompany != null) {
            val lockedOtText = if (linkedCompany.otDivisor > 0.0) {
                "Basic ÷ ${PayTrackI18n.trimZero(linkedCompany.otDivisor)} (${PayrollCalculator.formatCurrency(liveEffectiveOt, linkedCompany.currencySymbol)}/hr)"
            } else {
                "${PayrollCalculator.formatCurrency(linkedCompany.customOtRate, linkedCompany.currencySymbol)}/hr"
            }
            ConfigSectionCard(
                title = t("co.companyPayrollRules"),
                subtitle = t("co.rulesLockedNote"),
                icon = Icons.Default.Lock
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockedRuleRow("Currency", linkedCompany.currencySymbol)
                    LockedRuleRow("Pay Cycle", CompanyDirectoryHelper.formatCycleStartShort(linkedCompany.cycleStartDay, lang))
                    LockedRuleRow("Weekly Off", PayTrackI18n.weeklyOffLabel(linkedCompany.weeklyOffDay, lang))
                    LockedRuleRow("OT Formula", lockedOtText)
                    LockedRuleRow(
                        t("co.absentRuleLabel"),
                        CompanyDirectoryHelper.getAbsentRuleShortLabel(linkedCompany.absentRule, lang)
                    )
                    LockedRuleRow(
                        "Transport",
                        "${PayrollCalculator.formatCurrency(linkedCompany.transportRate, linkedCompany.currencySymbol)}/${if (linkedCompany.transportMode == "MONTHLY") "mo" else "day"}"
                    )
                    LockedRuleRow(
                        "Food",
                        "${PayrollCalculator.formatCurrency(linkedCompany.foodRate, linkedCompany.currencySymbol)}/${if (linkedCompany.foodMode == "MONTHLY") "mo" else "day"}"
                    )
                    LockedRuleRow(
                        "Attendance Bonus",
                        PayrollCalculator.formatCurrency(linkedCompany.attendanceBonus, linkedCompany.currencySymbol)
                    )
                    LockedRuleRow(
                        t("cfg.bdHolidays"),
                        if (linkedCompany.autoSyncBdHolidays) t("co.bdHolidaysEnabled") else t("co.bdHolidaysDisabled")
                    )
                }
            }
        } else {
            ConfigSectionCard(
                title = t("cfg.cycleAndOt"),
                subtitle = t("cfg.cycleAndOtDesc"),
                icon = Icons.Default.CalendarMonth
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = cycleStartDayText == "1",
                        onClick = { cycleStartDayText = "1" },
                        label = { Text("1st–End") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = cycleStartDayText == "26",
                        onClick = { cycleStartDayText = "26" },
                        label = { Text("26th–25th") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cycleStartDayText,
                        onValueChange = { v -> cycleStartDayText = v.filter { it.isDigit() }.take(2) },
                        label = { Text("Start") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f).testTag("config_cycle_start_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("FRIDAY", "SATURDAY", "SUNDAY").forEach { key ->
                        FilterChip(
                            selected = weeklyOffDay == key,
                            onClick = { weeklyOffDay = key },
                            label = { Text(PayTrackI18n.weeklyOffLabel(key, lang)) },
                            modifier = Modifier.weight(1f).testTag("weekly_off_$key")
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = useAutoOt,
                        onClick = { useAutoOt = true },
                        label = { Text("${t("cfg.autoOt")} (÷$otDivisorText)") },
                        modifier = Modifier.weight(1f).testTag("ot_mode_auto")
                    )
                    FilterChip(
                        selected = !useAutoOt,
                        onClick = { useAutoOt = false },
                        label = { Text(t("cfg.customOt")) },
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
                            label = t("cfg.otDivisor"),
                            modifier = Modifier.weight(1f).testTag("config_ot_divisor_input")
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
                        label = "${t("cfg.customOt")} ($currencySymbol/hr)",
                        modifier = Modifier.fillMaxWidth().testTag("config_ot_custom_input")
                    )
                }

                Text(
                    text = "${t("cfg.currentOtRate")}: ${PayrollCalculator.formatCurrency(liveEffectiveOt, currencySymbol)}/hr",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DecimalInput(
                        value = transportRateText,
                        onValueChange = { transportRateText = it },
                        label = "Transport ($currencySymbol/${if (transportMode == "MONTHLY") "mo" else "day"})",
                        modifier = Modifier.weight(1f).testTag("config_transport_input")
                    )
                    DecimalInput(
                        value = foodRateText,
                        onValueChange = { foodRateText = it },
                        label = "Food ($currencySymbol/${if (foodMode == "MONTHLY") "mo" else "day"})",
                        modifier = Modifier.weight(1f).testTag("config_food_input")
                    )
                }
            }
        }

        // Card 3: Privacy & Biometric App Lock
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Biometric App Lock",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = t("cfg.appLock"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (biometricAvailability) {
                                    is BiometricAvailability.Available ->
                                        if (biometricLockEnabled) "Requires biometric or screen lock to open"
                                        else "Off — tap to secure app entry"
                                    is BiometricAvailability.NotEnrolled ->
                                        "No fingerprint or face enrolled on this device yet"
                                    is BiometricAvailability.Unavailable ->
                                        "Biometric hardware not available on this device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (biometricAvailability is BiometricAvailability.Available) {
                        Switch(
                            checked = biometricLockEnabled,
                            onCheckedChange = onToggleBiometricLock,
                            modifier = Modifier.testTag("config_biometric_lock_switch")
                        )
                    }
                }
                if (biometricAvailability is BiometricAvailability.NotEnrolled) {
                    OutlinedButton(
                        onClick = onOpenBiometricSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_enroll_biometrics_button")
                    ) {
                        Text("Set Up Fingerprint / Face in Android Settings")
                    }
                }
            }
        }

        // Card 4: Collapsible "More Settings" (keeps main screen clean & simple)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMoreSettings = !showMoreSettings }
                        .testTag("config_more_settings_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "More Settings",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = t("cfg.moreSettings"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = t("cfg.moreSettingsDesc"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showMoreSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showMoreSettings) "Collapse" else "Expand"
                    )
                }

                AnimatedVisibility(visible = showMoreSettings) {
                    Column(
                        modifier = Modifier.padding(top = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider()

                        if (!isCompanyLocked) {
                            // Quick Templates (Custom Mode only)
                            Text(
                                text = t("cfg.quickTemplates"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                    Text("Industrial (26th)")
                                }
                                OutlinedButton(
                                    onClick = { onApplyPreset(PayrollCalculator.presetCorporateMonthly(employeeName)) },
                                    modifier = Modifier.testTag("preset_corporate_button")
                                ) {
                                    Text("Corporate (1st)")
                                }
                                OutlinedButton(
                                    onClick = { onApplyPreset(PayrollCalculator.presetRetailShift(employeeName)) },
                                    modifier = Modifier.testTag("preset_retail_button")
                                ) {
                                    Text("Shift / Retail")
                                }
                            }

                            DecimalInput(
                                value = attendanceBonusText,
                                onValueChange = { attendanceBonusText = it },
                                label = "Attendance Bonus ($currencySymbol)",
                                modifier = Modifier.fillMaxWidth().testTag("config_attendance_bonus_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = transportMode == "DAILY",
                                    onClick = { transportMode = if (transportMode == "DAILY") "MONTHLY" else "DAILY" },
                                    label = { Text("Transport: ${if (transportMode == "DAILY") "Daily" else "Monthly"}") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = foodMode == "DAILY",
                                    onClick = { foodMode = if (foodMode == "DAILY") "MONTHLY" else "DAILY" },
                                    label = { Text("Food: ${if (foodMode == "DAILY") "Daily" else "Monthly"}") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider()

                            // BD Govt Holidays
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t("cfg.bdHolidays"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = holidaySyncStatus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                    Icon(Icons.Default.Sync, contentDescription = "Refresh Holidays", modifier = Modifier.size(16.dp))
                                    Text("Refresh ${Calendar.getInstance().get(Calendar.YEAR)} Holidays", modifier = Modifier.padding(start = 6.dp))
                                }
                            }

                            HorizontalDivider()

                            // Absent Deduction Rule (Custom Mode only)
                            Text(
                                text = t("co.absentRuleLabel"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val rules = listOf(
                                "BASIC_CYCLE_DAYS" to CompanyDirectoryHelper.getAbsentRuleShortLabel("BASIC_CYCLE_DAYS", lang),
                                "BASIC_30_DAYS" to CompanyDirectoryHelper.getAbsentRuleShortLabel("BASIC_30_DAYS", lang),
                                "GROSS_CYCLE_DAYS" to CompanyDirectoryHelper.getAbsentRuleShortLabel("GROSS_CYCLE_DAYS", lang),
                                "GROSS_30_DAYS" to CompanyDirectoryHelper.getAbsentRuleShortLabel("GROSS_30_DAYS", lang)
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

                            HorizontalDivider()
                        } else if (autoSyncBdHolidays) {
                            OutlinedButton(
                                onClick = onForceSyncHolidays,
                                modifier = Modifier.fillMaxWidth().testTag("config_sync_holidays_now_button")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = "Refresh Holidays", modifier = Modifier.size(16.dp))
                                Text("Refresh ${Calendar.getInstance().get(Calendar.YEAR)} Holidays", modifier = Modifier.padding(start = 6.dp))
                            }
                            HorizontalDivider()
                        }

                        // Personal Optional Deductions (Always Editable)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = t("cfg.optionalDeductions"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = t("co.personalDeductionsDesc"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        HorizontalDivider()

                        OutlinedButton(
                            onClick = { showClearDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("config_clear_records_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = t("cfg.clearLocal"), modifier = Modifier.size(18.dp))
                            Text(t("cfg.clearLocal"), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }

        // Primary Save Button
        Button(
            onClick = {
                val safeCycleStart = (cycleStartDayText.toIntOrNull() ?: 1).coerceIn(1, 28)
                val baseDraft = PayrollConfigEntity(
                    id = 1,
                    companyId = linkedCompany?.id ?: "",
                    companyName = companyName.trim(),
                    employeeName = employeeName.trim(),
                    employeeId = employeeId.trim(),
                    section = section.trim(),
                    designation = designation.trim(),
                    payGroup = payGroup.trim(),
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
                    githubRepo = BuildConfig.GITHUB_RELEASE_REPO,
                    autoCheckUpdates = config.autoCheckUpdates
                )
                val finalUpdated = if (linkedCompany != null) {
                    CompanyDirectoryHelper.applyCompanyRulesToConfig(baseDraft, linkedCompany)
                } else {
                    baseDraft
                }
                onSaveConfig(finalUpdated)
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("config_save_button")
        ) {
            Icon(Icons.Default.Check, contentDescription = t("cfg.saveSettings"))
            Text(
                text = t("cfg.saveSettings"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showSalaryChangeDialog) {
        ScheduleSalaryChangeDialog(
            config = config.copy(
                basicSalary = liveBasic,
                houseRent = liveHouseRent,
                medicalAllowance = liveMedical,
                otherFixedAllowance = liveOther,
                otDivisor = liveDivisor,
                customOtRate = liveCustomOt,
                transportRate = transportRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: config.transportRate,
                foodRate = foodRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: config.foodRate,
                currencySymbol = currencySymbol.ifBlank { "৳" }
            ),
            onDismiss = { showSalaryChangeDialog = false },
            onConfirm = { year, month1Based, newBasic, newRent, newMed, newOther, note ->
                onScheduleSalaryChange(
                    year,
                    month1Based,
                    newBasic,
                    newRent,
                    newMed,
                    newOther,
                    liveDivisor,
                    liveCustomOt,
                    transportRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: config.transportRate,
                    foodRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: config.foodRate,
                    note
                )
                showSalaryChangeDialog = false
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Local Records?") },
            text = {
                Text("This removes locally saved payslips and calendar entries on this device. Your settings and cloud backups remain safe.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllRecords()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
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
private fun ScheduleSalaryChangeDialog(
    config: PayrollConfigEntity,
    onDismiss: () -> Unit,
    onConfirm: (
        year: Int,
        month1Based: Int,
        newBasic: Double,
        newRent: Double,
        newMed: Double,
        newOther: Double,
        note: String
    ) -> Unit
) {
    val thisCycle = remember(config.cycleStartDay) {
        PayCycleDateHelper.currentCycleForToday(config.cycleStartDay)
    }
    val nextCycle = remember(thisCycle) {
        PayCycleDateHelper.shiftMonth(thisCycle.first, thisCycle.second, 1)
    }

    var effectiveChoice by remember { mutableIntStateOf(1) } // 0 = This Month, 1 = Next Month, 2 = Custom
    var customYearText by remember { mutableStateOf(nextCycle.first.toString()) }
    var customMonthText by remember { mutableStateOf(nextCycle.second.toString()) }

    var newBasicText by remember { mutableStateOf(formatPlain(config.basicSalary)) }
    var newRentText by remember { mutableStateOf(formatPlain(config.houseRent)) }
    var newMedText by remember { mutableStateOf(formatPlain(config.medicalAllowance)) }
    var newOtherText by remember { mutableStateOf(formatPlain(config.otherFixedAllowance)) }
    var noteText by remember { mutableStateOf("Salary Increment") }

    val targetPair = when (effectiveChoice) {
        0 -> thisCycle
        1 -> nextCycle
        else -> {
            val y = (customYearText.toIntOrNull() ?: nextCycle.first).coerceIn(2020, 2040)
            val m = (customMonthText.toIntOrNull() ?: nextCycle.second).coerceIn(1, 12)
            y to m
        }
    }
    val targetCycle = remember(targetPair, config.cycleStartDay) {
        PayCycleDateHelper.generateCycle(targetPair.first, targetPair.second, config.cycleStartDay)
    }

    val previewBasic = newBasicText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewRent = newRentText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewMed = newMedText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewOther = newOtherText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewTotal = PayrollCalculator.round2(previewBasic + previewRent + previewMed + previewOther)
    val previewOt = if (config.otDivisor > 0.0) PayrollCalculator.round2(previewBasic / config.otDivisor) else config.customOtRate
    val sym = config.currencySymbol

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Schedule Salary Change", fontWeight = FontWeight.Bold)
                Text(
                    text = "Effective from ${targetCycle.monthTitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Past months stay untouched. Starting ${targetCycle.monthTitle}, Calendar and new Payslips will automatically use this salary.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = effectiveChoice == 0,
                        onClick = { effectiveChoice = 0 },
                        label = { Text("This Month") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = effectiveChoice == 1,
                        onClick = { effectiveChoice = 1 },
                        label = { Text("Next Month") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = effectiveChoice == 2,
                        onClick = { effectiveChoice = 2 },
                        label = { Text("Custom") },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (effectiveChoice == 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customYearText,
                            onValueChange = { customYearText = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Year") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customMonthText,
                            onValueChange = { customMonthText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Month (1–12)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalInput(
                        value = newBasicText,
                        onValueChange = { newBasicText = it },
                        label = "New Basic ($sym)",
                        modifier = Modifier.weight(1f)
                    )
                    DecimalInput(
                        value = newRentText,
                        onValueChange = { newRentText = it },
                        label = "House Rent ($sym)",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalInput(
                        value = newMedText,
                        onValueChange = { newMedText = it },
                        label = "Medical ($sym)",
                        modifier = Modifier.weight(1f)
                    )
                    DecimalInput(
                        value = newOtherText,
                        onValueChange = { newOtherText = it },
                        label = "Other ($sym)",
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Reason / Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "New Monthly Salary: ${PayrollCalculator.formatCurrency(previewTotal, sym)}",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "New OT Rate: ${PayrollCalculator.formatCurrency(previewOt, sym)}/hr",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        targetPair.first,
                        targetPair.second,
                        previewBasic,
                        previewRent,
                        previewMed,
                        previewOther,
                        noteText
                    )
                },
                modifier = Modifier.testTag("dialog_confirm_salary_change_button")
            ) {
                Text("Save Change")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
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
                        style = MaterialTheme.typography.bodySmall,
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

@Composable
private fun LockedRuleRow(
    label: String,
    value: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
