package com.example.paytrack.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.paytrack.R
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.ui.theme.JetBrainsMono

@Composable
fun PayTrackScreen(
    viewModel: PayslipViewModel,
    onSignedOut: () -> Unit
) {
    val payslips by viewModel.payslips.collectAsStateWithLifecycle()
    val attendanceDays by viewModel.attendanceDays.collectAsStateWithLifecycle()
    val cloudPayslipsState by viewModel.cloudPayslipsState.collectAsStateWithLifecycle()
    val cloudAttendanceState by viewModel.cloudAttendanceState.collectAsStateWithLifecycle()
    val backupStatusMessage by viewModel.backupStatusMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(modifier = Modifier.testTag("bottom_nav_bar")) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Dashboard,
                            contentDescription = stringResource(R.string.nav_dashboard)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_dashboard)) },
                    modifier = Modifier.testTag("nav_tab_dashboard")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.nav_calendar)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_calendar)) },
                    modifier = Modifier.testTag("nav_tab_calendar")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = stringResource(R.string.nav_calculator)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_calculator)) },
                    modifier = Modifier.testTag("nav_tab_calculator")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = stringResource(R.string.nav_backup)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_backup)) },
                    modifier = Modifier.testTag("nav_tab_backup")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            EmployeeHeaderBanner(payslips = payslips)

            when (selectedTab) {
                0 -> DashboardTab(
                    payslips = payslips,
                    modifier = Modifier.weight(1f)
                )
                1 -> CalendarTab(
                    attendanceDays = attendanceDays,
                    onSaveDay = { day -> viewModel.saveAttendanceDay(day) },
                    modifier = Modifier.weight(1f)
                )
                2 -> CalculatorTab(
                    onSaveCalculatedPayslip = { monthTitleEn, slipNo, cycleDays, workDays, absentDays, friDays, holDays, cOffDays, otHrs, basic, hr, med, otRate, transRate, foodRate ->
                        viewModel.addCustomPayslip(
                            monthTitleEn = monthTitleEn,
                            monthTitleBn = monthTitleEn,
                            slipNumber = slipNo,
                            periodStart = "2026-10-26",
                            periodEnd = "2026-11-25",
                            cycleCalendarDays = cycleDays,
                            workingDays = workDays,
                            basicAbsentDays = absentDays,
                            fridayDays = friDays,
                            holidayDays = holDays,
                            cOffDays = cOffDays,
                            otHours = otHrs,
                            basicSalary = basic,
                            houseRent = hr,
                            medicalAllowance = med,
                            otRate = otRate,
                            transportRate = transRate,
                            foodRate = foodRate
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                3 -> BackupRestoreTab(
                    localPayslipCount = payslips.size,
                    localAttendanceCount = attendanceDays.size,
                    cloudPayslipsState = cloudPayslipsState,
                    cloudAttendanceState = cloudAttendanceState,
                    backupStatusMessage = backupStatusMessage,
                    onBackupNow = { viewModel.backupToCloud() },
                    onRestoreNow = { viewModel.restoreFromCloud() },
                    onSignedOut = onSignedOut,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmployeeHeaderBanner(payslips: List<PayslipEntity>) {
    val last6Months = payslips.sortedBy { it.monthOrder }.takeLast(6)
    val totalNet6Months = last6Months.sumOf { it.printedNetPayable }
    val totalOtHours = last6Months.sumOf { it.otHours }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.company_name_bn),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Md. Fahim (মো. ফাহিম) • ID: 05422 • Helper (Painting) • WG 5",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Fixed Gross (মোট বেতন)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "৳12,800.00",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column {
                    Text(
                        text = "OT Rate (ঘন্টা)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "৳66.83/hr",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "6-Mo Net (${totalOtHours}h OT)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                    Text(
                        text = formatBdt(totalNet6Months),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardTab(
    payslips: List<PayslipEntity>,
    modifier: Modifier = Modifier
) {
    var expandedSlipId by rememberSaveable { mutableIntStateOf(202609) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("dashboard_lazy_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SalaryTrendLineChartCard(payslips = payslips)
        }

        items(payslips, key = { it.slipNumber + it.id }) { slip ->
            val isExpanded = expandedSlipId == slip.monthOrder
            PayslipItemCard(
                slip = slip,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedSlipId = if (isExpanded) -1 else slip.monthOrder
                }
            )
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun PayslipItemCard(
    slip: PayslipEntity,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleExpand() }
            .testTag("payslip_card_${slip.slipNumber}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${slip.monthTitleEn} (${slip.monthTitleBn})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (slip.printedAbsentDeduction > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "-${formatBdt(slip.printedAbsentDeduction)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${slip.slipNumber} • ${slip.periodStart} to ${slip.periodEnd} (${slip.cycleCalendarDays}d)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatBdt(slip.printedNetPayable),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "মোট প্রদেয়",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatPill("Work Days", "${slip.workingDays}d")
                StatPill("Payable", "${slip.payableDays}d")
                StatPill("OT Hours", "${slip.otHours}h")
                StatPill("C-Off|Adj", "${slip.cOffDays}|${slip.adjustmentDays}")
                StatPill("Absent", "${slip.basicAbsentDays}d")
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "উপার্জন (Earnings)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SlipRow("মূল বেতন (Basic Salary)", formatBdt(slip.basicSalary))
                    SlipRow("বাড়ি ভাড়া (House Rent - 50%)", formatBdt(slip.houseRent))
                    SlipRow("চিকিৎসা ভাতা (Medical Allowance)", formatBdt(slip.medicalAllowance))
                    SlipRow(
                        "ওভারটাইম (OT: ${slip.otHours}h × ৳${slip.otRate})",
                        formatBdt(slip.printedOvertimeAmount)
                    )
                    SlipRow(
                        "পরিবহন / যাতায়াত ভাতা (${slip.workingDays.toInt()}d × ৳${slip.transportDailyRate.toInt()})",
                        formatBdt(slip.printedTransportAllowance)
                    )
                    SlipRow(
                        "খাবার ভাতা (${slip.workingDays.toInt()}d × ৳${slip.foodDailyRate.toInt()})",
                        formatBdt(slip.printedFoodAllowance)
                    )
                    if (slip.otherAllowance > 0) {
                        SlipRow("অন্যান্য ভাতা (Other Allowance)", formatBdt(slip.otherAllowance))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    SlipRow(
                        label = "মোট আয় (Total Earnings)",
                        value = formatBdt(slip.printedGrossEarnings),
                        bold = true
                    )
                    SlipRow(
                        label = "মূল অনুপস্থিত (Basic ৳6,950 ÷ ${slip.cycleCalendarDays}d × ${slip.basicAbsentDays})",
                        value = "-${formatBdt(slip.printedAbsentDeduction)}",
                        highlightError = slip.printedAbsentDeduction > 0
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    SlipRow(
                        label = "মোট প্রদেয় (Net Payable)",
                        value = formatBdt(slip.printedNetPayable),
                        bold = true
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SlipRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlightError: Boolean = false
) {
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
            color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold || highlightError) FontWeight.Bold else FontWeight.Medium,
            color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
