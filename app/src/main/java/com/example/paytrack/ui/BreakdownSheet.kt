package com.example.paytrack.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.CyclePayrollBreakdown
import com.example.paytrack.data.MonthlyAdjustmentEntity
import com.example.paytrack.data.PayCycleInfo
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.ui.theme.JetBrainsMono

data class LiveCycleAttendanceStats(
    val workingDays: Double,
    val weeklyOffDays: Double,
    val holidayDays: Double,
    val cOffDays: Double,
    val absentDays: Double,
    val otHours: Double
)

/**
 * 3-tab Breakdown bottom sheet mirroring PayTrack-Web's BreakdownDrawer.tsx:
 * Tab 0 = Breakdown (Earnings, One-Time Bonus, Deductions, Advance, Print/PDF, inline Bonus/Advance editor)
 * Tab 1 = Net Trend (Emerald line chart + Average & Highest Net Pay cards)
 * Tab 2 = Payslips (saved monthly slips with inspect, Open in Calendar, Print/PDF, delete & + Log Payslip)
 */
@Composable
fun DetailedBreakdownSheetContent(
    initialTab: Int,
    currentCycle: PayCycleInfo,
    currentBreakdown: CyclePayrollBreakdown,
    currentStats: LiveCycleAttendanceStats,
    currentConfig: PayrollConfigEntity,
    currentAdjustment: MonthlyAdjustmentEntity?,
    payslips: List<PayslipEntity>,
    lang: AppLanguage,
    privacyHidden: Boolean,
    onSaveMonthlyAdjustment: (
        monthOrder: Int,
        bonusAmount: Double,
        bonusLabel: String,
        advanceAmount: Double,
        advanceLabel: String
    ) -> Unit,
    onClearMonthlyAdjustment: (monthOrder: Int) -> Unit,
    onOpenMonthInCalendar: (year: Int, month1Based: Int) -> Unit,
    onOpenLogPayslip: () -> Unit,
    onDeletePayslip: (Int) -> Unit
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var inspectedSlipId by rememberSaveable { mutableIntStateOf(-1) }
    var slipToDelete by remember { mutableStateOf<PayslipEntity?>(null) }
    var showInlineAdjEditor by remember { mutableStateOf(false) }

    var bonusAmtText by remember(currentAdjustment) {
        mutableStateOf(
            if ((currentAdjustment?.bonusAmount ?: 0.0) > 0.0) trimSheetZero(currentAdjustment!!.bonusAmount) else ""
        )
    }
    var bonusLabelText by remember(currentAdjustment) {
        mutableStateOf(currentAdjustment?.bonusLabel.orEmpty())
    }
    var advAmtText by remember(currentAdjustment) {
        mutableStateOf(
            if ((currentAdjustment?.advanceAmount ?: 0.0) > 0.0) trimSheetZero(currentAdjustment!!.advanceAmount) else ""
        )
    }
    var advLabelText by remember(currentAdjustment) {
        mutableStateOf(currentAdjustment?.advanceLabel.orEmpty())
    }

    LaunchedEffect(currentAdjustment) {
        bonusAmtText = if ((currentAdjustment?.bonusAmount ?: 0.0) > 0.0) trimSheetZero(currentAdjustment!!.bonusAmount) else ""
        bonusLabelText = currentAdjustment?.bonusLabel.orEmpty()
        advAmtText = if ((currentAdjustment?.advanceAmount ?: 0.0) > 0.0) trimSheetZero(currentAdjustment!!.advanceAmount) else ""
        advLabelText = currentAdjustment?.advanceLabel.orEmpty()
    }

    val inspectedSlip = remember(payslips, inspectedSlipId) {
        if (inspectedSlipId < 0) null else payslips.firstOrNull { it.id == inspectedSlipId }
    }
    val symbol = currentConfig.currencySymbol
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    fun printSlipData(slip: PayslipEntity) {
        val localizedTitle = PayTrackI18n.localizeMonthTitleFromOrder(slip.monthOrder, slip.monthTitleEn, lang)
        PayslipPrinter.printPayslip(
            context = context,
            data = PrintablePayslipData(
                title = localizedTitle,
                periodLabel = "${slip.periodStart} – ${slip.periodEnd}",
                slipNumber = slip.slipNumber,
                companyName = currentConfig.companyName,
                employeeName = currentConfig.employeeName,
                employeeId = currentConfig.employeeId,
                section = currentConfig.section,
                designation = currentConfig.designation,
                payGroup = currentConfig.payGroup,
                currencySymbol = symbol,
                workingDays = slip.workingDays,
                otHours = slip.otHours,
                weeklyOffDays = slip.fridayDays,
                holidayDays = slip.holidayDays,
                absentDays = slip.basicAbsentDays,
                basicSalary = slip.basicSalary,
                houseRent = slip.houseRent,
                medicalAllowance = slip.medicalAllowance,
                otherFixedAllowance = slip.otherAllowance,
                attendanceBonus = slip.attendanceBonus,
                oneTimeBonus = slip.oneTimeBonus,
                oneTimeBonusLabel = slip.oneTimeBonusLabel,
                otRate = slip.otRate,
                otAmount = slip.printedOvertimeAmount,
                transportAmount = slip.printedTransportAllowance,
                foodAmount = slip.printedFoodAllowance,
                grossEarnings = slip.printedGrossEarnings,
                absentDeduction = slip.printedAbsentDeduction,
                taxDeduction = slip.taxDeduction,
                fixedDeduction = slip.fixedDeduction,
                advanceDeduction = slip.advanceDeduction,
                advanceLabel = slip.advanceLabel,
                totalDeductions = slip.totalDeductions,
                netPayable = slip.printedNetPayable
            ),
            lang = lang
        )
    }

    fun printLiveCycle() {
        val localizedTitle = PayTrackI18n.localizeMonthTitle(currentCycle.year, currentCycle.month1Based, lang)
        PayslipPrinter.printPayslip(
            context = context,
            data = PrintablePayslipData(
                title = localizedTitle,
                periodLabel = "${currentCycle.periodStart} – ${currentCycle.periodEnd}",
                slipNumber = "PAY/${currentCycle.monthOrder}",
                companyName = currentConfig.companyName,
                employeeName = currentConfig.employeeName,
                employeeId = currentConfig.employeeId,
                section = currentConfig.section,
                designation = currentConfig.designation,
                payGroup = currentConfig.payGroup,
                currencySymbol = symbol,
                workingDays = currentStats.workingDays,
                otHours = currentStats.otHours,
                weeklyOffDays = currentStats.weeklyOffDays,
                holidayDays = currentStats.holidayDays,
                absentDays = currentStats.absentDays,
                basicSalary = currentBreakdown.basicSalary,
                houseRent = currentBreakdown.houseRent,
                medicalAllowance = currentBreakdown.medicalAllowance,
                otherFixedAllowance = currentBreakdown.otherFixedAllowance,
                attendanceBonus = currentBreakdown.attendanceBonusEarned,
                oneTimeBonus = currentBreakdown.oneTimeBonus,
                oneTimeBonusLabel = currentBreakdown.oneTimeBonusLabel,
                otRate = currentBreakdown.otRate,
                otAmount = currentBreakdown.otAmount,
                transportAmount = currentBreakdown.transportAmount,
                foodAmount = currentBreakdown.foodAmount,
                grossEarnings = currentBreakdown.grossEarnings,
                absentDeduction = currentBreakdown.absentDeduction,
                taxDeduction = currentBreakdown.taxDeduction,
                fixedDeduction = currentBreakdown.fixedDeduction,
                advanceDeduction = currentBreakdown.advanceDeduction,
                advanceLabel = currentBreakdown.advanceLabel,
                totalDeductions = currentBreakdown.totalDeductions,
                netPayable = currentBreakdown.netPayable
            ),
            lang = lang
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("detailed_breakdown_sheet")
    ) {
        // Segmented 3-tab bar matching PayTrack-Web BreakdownDrawer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf(
                0 to t("sheet.breakdown"),
                1 to t("sheet.netTrend"),
                2 to "${t("sheet.payslips")} (${payslips.size})"
            )
            tabs.forEach { (idx, label) ->
                val selected = activeTab == idx
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            activeTab = idx
                            if (idx != 0) inspectedSlipId = -1
                        }
                        .testTag("breakdown_sheet_tab_$idx")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detailed_breakdown_sheet_list"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                0 -> {
                    if (inspectedSlip != null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        inspectedSlipId = -1
                                        activeTab = 2
                                    },
                                    modifier = Modifier.testTag("back_to_payslips_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = t("sheet.backToPayslips"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = t("sheet.backToPayslips"),
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val y = inspectedSlip.monthOrder / 100
                                            val m = inspectedSlip.monthOrder % 100
                                            if (y in 2000..2100 && m in 1..12) {
                                                onOpenMonthInCalendar(y, m)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("open_slip_in_calendar_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = t("sheet.openInCalendar"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = t("sheet.openInCalendar"),
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { printSlipData(inspectedSlip) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("print_saved_slip_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Print,
                                            contentDescription = t("sheet.printPdf"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            ItemizedBreakdownView(
                                title = PayTrackI18n.localizeMonthTitleFromOrder(
                                    inspectedSlip.monthOrder,
                                    inspectedSlip.monthTitleEn,
                                    lang
                                ),
                                periodLabel = "${inspectedSlip.periodStart} – ${inspectedSlip.periodEnd}",
                                workingDays = inspectedSlip.workingDays,
                                otHours = inspectedSlip.otHours,
                                weeklyOffDays = inspectedSlip.fridayDays,
                                absentDays = inspectedSlip.basicAbsentDays,
                                basicSalary = inspectedSlip.basicSalary,
                                houseRent = inspectedSlip.houseRent,
                                medicalAllowance = inspectedSlip.medicalAllowance,
                                otherFixedAllowance = inspectedSlip.otherAllowance,
                                attendanceBonus = inspectedSlip.attendanceBonus,
                                oneTimeBonus = inspectedSlip.oneTimeBonus,
                                oneTimeBonusLabel = inspectedSlip.oneTimeBonusLabel,
                                otRate = inspectedSlip.otRate,
                                otAmount = inspectedSlip.printedOvertimeAmount,
                                transportAmount = inspectedSlip.printedTransportAllowance,
                                foodAmount = inspectedSlip.printedFoodAllowance,
                                grossEarnings = inspectedSlip.printedGrossEarnings,
                                absentDeduction = inspectedSlip.printedAbsentDeduction,
                                absentFormulaLabel = PayrollCalculator.absentFormulaLabel(
                                    basicSalary = inspectedSlip.basicSalary,
                                    fixedGross = PayrollCalculator.round2(
                                        inspectedSlip.basicSalary +
                                            inspectedSlip.houseRent +
                                            inspectedSlip.medicalAllowance +
                                            inspectedSlip.otherAllowance
                                    ),
                                    cycleCalendarDays = inspectedSlip.cycleCalendarDays,
                                    absentDays = inspectedSlip.basicAbsentDays,
                                    absentRule = inspectedSlip.absentRule,
                                    symbol = symbol
                                ),
                                taxDeduction = inspectedSlip.taxDeduction,
                                fixedDeduction = inspectedSlip.fixedDeduction,
                                advanceDeduction = inspectedSlip.advanceDeduction,
                                advanceLabel = inspectedSlip.advanceLabel,
                                totalDeductions = inspectedSlip.totalDeductions,
                                netPayable = inspectedSlip.printedNetPayable,
                                currencySymbol = symbol,
                                lang = lang,
                                privacyHidden = privacyHidden
                            )
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showInlineAdjEditor = !showInlineAdjEditor },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sheet_bonus_advance_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CardGiftcard,
                                        contentDescription = t("sheet.bonusAdvance"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = t("sheet.bonusAdvance"),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { printLiveCycle() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sheet_print_pdf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Print,
                                        contentDescription = t("sheet.printPdf"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = t("sheet.printPdf"),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                            }
                        }

                        item {
                            AnimatedVisibility(visible = showInlineAdjEditor) {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = t("adj.title"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = bonusAmtText,
                                                onValueChange = { bonusAmtText = it },
                                                label = { Text("${t("adj.bonusAmount")} ($symbol)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = bonusLabelText,
                                                onValueChange = { bonusLabelText = it },
                                                label = { Text(t("adj.bonusLabel")) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1.2f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = advAmtText,
                                                onValueChange = { advAmtText = it },
                                                label = { Text("${t("adj.advanceAmount")} ($symbol)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = advLabelText,
                                                onValueChange = { advLabelText = it },
                                                label = { Text(t("adj.advanceLabel")) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1.2f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (currentAdjustment != null) {
                                                TextButton(
                                                    onClick = {
                                                        onClearMonthlyAdjustment(currentCycle.monthOrder)
                                                        showInlineAdjEditor = false
                                                    }
                                                ) {
                                                    Text(t("adj.clear"), color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                            Button(
                                                onClick = {
                                                    onSaveMonthlyAdjustment(
                                                        currentCycle.monthOrder,
                                                        bonusAmtText.toDoubleOrNull() ?: 0.0,
                                                        bonusLabelText,
                                                        advAmtText.toDoubleOrNull() ?: 0.0,
                                                        advLabelText
                                                    )
                                                    showInlineAdjEditor = false
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(t("adj.save"))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            ItemizedBreakdownView(
                                title = PayTrackI18n.localizeMonthTitle(
                                    currentCycle.year,
                                    currentCycle.month1Based,
                                    lang
                                ),
                                periodLabel = "${currentCycle.periodStart} – ${currentCycle.periodEnd}",
                                workingDays = currentStats.workingDays,
                                otHours = currentStats.otHours,
                                weeklyOffDays = currentStats.weeklyOffDays,
                                absentDays = currentStats.absentDays,
                                basicSalary = currentBreakdown.basicSalary,
                                houseRent = currentBreakdown.houseRent,
                                medicalAllowance = currentBreakdown.medicalAllowance,
                                otherFixedAllowance = currentBreakdown.otherFixedAllowance,
                                attendanceBonus = currentBreakdown.attendanceBonusEarned,
                                oneTimeBonus = currentBreakdown.oneTimeBonus,
                                oneTimeBonusLabel = currentBreakdown.oneTimeBonusLabel,
                                otRate = currentBreakdown.otRate,
                                otAmount = currentBreakdown.otAmount,
                                transportAmount = currentBreakdown.transportAmount,
                                foodAmount = currentBreakdown.foodAmount,
                                grossEarnings = currentBreakdown.grossEarnings,
                                absentDeduction = currentBreakdown.absentDeduction,
                                absentFormulaLabel = currentBreakdown.absentFormulaLabel,
                                taxDeduction = currentBreakdown.taxDeduction,
                                fixedDeduction = currentBreakdown.fixedDeduction,
                                advanceDeduction = currentBreakdown.advanceDeduction,
                                advanceLabel = currentBreakdown.advanceLabel,
                                totalDeductions = currentBreakdown.totalDeductions,
                                netPayable = currentBreakdown.netPayable,
                                currencySymbol = symbol,
                                lang = lang,
                                privacyHidden = privacyHidden
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        SalaryTrendLineChartCard(
                            payslips = payslips,
                            currencySymbol = symbol,
                            lang = lang,
                            privacyHidden = privacyHidden
                        )
                    }
                    if (payslips.isNotEmpty()) {
                        item {
                            val avgNet = remember(payslips) {
                                PayrollCalculator.round2(payslips.map { it.printedNetPayable }.average())
                            }
                            val maxNet = remember(payslips) {
                                payslips.maxOf { it.printedNetPayable }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TrendSummaryCard(
                                    label = t("sheet.avgNetPay"),
                                    amount = PayTrackI18n.formatDisplayCurrency(avgNet, symbol, privacyHidden),
                                    modifier = Modifier.weight(1f)
                                )
                                TrendSummaryCard(
                                    label = t("sheet.highestNetPay"),
                                    amount = PayTrackI18n.formatDisplayCurrency(maxNet, symbol, privacyHidden),
                                    accent = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t("sheet.savedPayslips"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = t("sheet.tapToInspect"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenLogPayslip,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("sheet_log_payslip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = t("sheet.logPayslip"),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = t("sheet.logPayslip"),
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }

                    if (payslips.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ReceiptLong,
                                        contentDescription = t("sheet.noPayslipsTitle"),
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = t("sheet.noPayslipsTitle"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = t("sheet.noPayslipsDesc"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(payslips, key = { "${it.id}_${it.monthOrder}" }) { slip ->
                            SavedPayslipRowCard(
                                slip = slip,
                                currencySymbol = symbol,
                                lang = lang,
                                privacyHidden = privacyHidden,
                                onInspect = {
                                    inspectedSlipId = slip.id
                                    activeTab = 0
                                },
                                onPrint = { printSlipData(slip) },
                                onRequestDelete = { slipToDelete = slip }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }

    slipToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { slipToDelete = null },
            title = {
                Text(
                    "${t("sheet.deleteTitle")} (${
                        PayTrackI18n.localizeMonthTitleFromOrder(target.monthOrder, target.monthTitleEn, lang)
                    })"
                )
            },
            text = { Text(t("sheet.deleteMessage")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inspectedSlipId == target.id) inspectedSlipId = -1
                        onDeletePayslip(target.id)
                        slipToDelete = null
                    }
                ) {
                    Text(t("sheet.delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { slipToDelete = null }) {
                    Text(t("sheet.cancel"))
                }
            }
        )
    }
}

@Composable
private fun ItemizedBreakdownView(
    title: String,
    periodLabel: String,
    workingDays: Double,
    otHours: Double,
    weeklyOffDays: Double,
    absentDays: Double,
    basicSalary: Double,
    houseRent: Double,
    medicalAllowance: Double,
    otherFixedAllowance: Double,
    attendanceBonus: Double,
    oneTimeBonus: Double,
    oneTimeBonusLabel: String,
    otRate: Double,
    otAmount: Double,
    transportAmount: Double,
    foodAmount: Double,
    grossEarnings: Double,
    absentDeduction: Double,
    absentFormulaLabel: String,
    taxDeduction: Double,
    fixedDeduction: Double,
    advanceDeduction: Double,
    advanceLabel: String,
    totalDeductions: Double,
    netPayable: Double,
    currencySymbol: String,
    lang: AppLanguage,
    privacyHidden: Boolean
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    fun fmt(v: Double) = PayTrackI18n.formatDisplayCurrency(v, currencySymbol, privacyHidden)
    fun fmtNeg(v: Double) = PayTrackI18n.formatSignedDisplayCurrency(v, currencySymbol, privacyHidden, "-")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header summary card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = periodLabel,
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = fmt(netPayable),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // 4-stat compact strip matching PayTrack-Web BreakdownDrawer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactStatTile(t("sheet.working"), "${trimSheetZero(workingDays)}d", Modifier.weight(1f))
                    CompactStatTile(t("sheet.otHours"), "${trimSheetZero(otHours)}h", Modifier.weight(1f))
                    CompactStatTile(t("sheet.weeklyOff"), "${trimSheetZero(weeklyOffDays)}d", Modifier.weight(1f))
                    CompactStatTile(t("sheet.absent"), "${trimSheetZero(absentDays)}d", Modifier.weight(1f))
                }
            }
        }

        // Earnings card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = t("sheet.earnings"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                BreakdownLineRow(t("sheet.basicSalary"), fmt(basicSalary))
                BreakdownLineRow(t("sheet.houseRent"), fmt(houseRent))
                BreakdownLineRow(t("sheet.medicalAllowance"), fmt(medicalAllowance))
                if (otherFixedAllowance > 0.0) {
                    BreakdownLineRow(t("sheet.otherFixed"), fmt(otherFixedAllowance))
                }
                if (attendanceBonus > 0.0) {
                    BreakdownLineRow(t("sheet.attendanceBonus"), fmt(attendanceBonus))
                }
                if (oneTimeBonus > 0.0) {
                    val bonusTitle = if (oneTimeBonusLabel.isNotBlank()) {
                        "${t("sheet.oneTimeBonus")} ($oneTimeBonusLabel)"
                    } else {
                        t("sheet.oneTimeBonus")
                    }
                    BreakdownLineRow(bonusTitle, fmt(oneTimeBonus))
                }
                val otLabel = if (otRate > 0.0 && !privacyHidden) {
                    "${t("sheet.overtime")} (${trimSheetZero(otHours)}h × ${PayrollCalculator.formatCurrency(otRate, currencySymbol)})"
                } else {
                    "${t("sheet.overtime")} (${trimSheetZero(otHours)}h)"
                }
                BreakdownLineRow(otLabel, fmt(otAmount))
                BreakdownLineRow(t("sheet.transport"), fmt(transportAmount))
                BreakdownLineRow(t("sheet.food"), fmt(foodAmount))
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                BreakdownLineRow(
                    label = t("sheet.grossEarnings"),
                    value = fmt(grossEarnings),
                    bold = true
                )
            }
        }

        // Deductions card (only when > 0)
        if (totalDeductions > 0.0) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = t("sheet.deductions"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (absentDeduction > 0.0) {
                        val absLbl = if (privacyHidden) t("sheet.absent") else "${t("sheet.absent")} ($absentFormulaLabel)"
                        BreakdownLineRow(
                            label = absLbl,
                            value = fmtNeg(absentDeduction),
                            muted = true
                        )
                    }
                    if (taxDeduction > 0.0) {
                        BreakdownLineRow(
                            label = t("sheet.taxPf"),
                            value = fmtNeg(taxDeduction),
                            muted = true
                        )
                    }
                    if (fixedDeduction > 0.0) {
                        BreakdownLineRow(
                            label = t("sheet.fixedDeduction"),
                            value = fmtNeg(fixedDeduction),
                            muted = true
                        )
                    }
                    if (advanceDeduction > 0.0) {
                        val advLbl = if (advanceLabel.isNotBlank()) {
                            "${t("sheet.salaryAdvance")} ($advanceLabel)"
                        } else {
                            t("sheet.salaryAdvance")
                        }
                        BreakdownLineRow(
                            label = advLbl,
                            value = fmtNeg(advanceDeduction),
                            muted = true
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    BreakdownLineRow(
                        label = t("sheet.totalDeductions"),
                        value = fmtNeg(totalDeductions),
                        bold = true,
                        muted = true
                    )
                }
            }
        }

        // Net Payable footer card
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("sheet.netPayable"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = fmt(netPayable),
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CompactStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrendSummaryCard(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = amount,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SavedPayslipRowCard(
    slip: PayslipEntity,
    currencySymbol: String,
    lang: AppLanguage,
    privacyHidden: Boolean,
    onInspect: () -> Unit,
    onPrint: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onInspect() }
            .testTag("payslip_card_${slip.monthOrder}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = PayTrackI18n.localizeMonthTitleFromOrder(slip.monthOrder, slip.monthTitleEn, lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val summaryLine = buildString {
                    append("${trimSheetZero(slip.workingDays)}d")
                    if (slip.otHours > 0) append(" · ${trimSheetZero(slip.otHours)}h OT")
                    if (slip.basicAbsentDays > 0) append(" · ${trimSheetZero(slip.basicAbsentDays)}d abs")
                    if (slip.oneTimeBonus > 0) append(" · +Bonus")
                }
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = PayTrackI18n.formatDisplayCurrency(slip.printedNetPayable, currencySymbol, privacyHidden),
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onPrint,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = PayTrackI18n.tr(lang, "sheet.printPdf"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = PayTrackI18n.tr(lang, "sheet.delete"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownLineRow(
    label: String,
    value: String,
    bold: Boolean = false,
    muted: Boolean = false
) {
    val textColor = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

private fun trimSheetZero(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
