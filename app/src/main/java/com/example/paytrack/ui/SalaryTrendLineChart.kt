package com.example.paytrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.ui.theme.JetBrainsMono

private enum class ChartRange(val label: String, val maxMonths: Int?) {
    ALL("All", null),
    TWELVE_M("12M", 12),
    SIX_M("6M", 6)
}

@Composable
fun SalaryTrendLineChartCard(
    payslips: List<PayslipEntity>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(ChartRange.ALL) }

    val allSorted = remember(payslips) {
        payslips.sortedBy { it.monthOrder }
    }

    val chartSlips = remember(allSorted, selectedRange) {
        val limit = selectedRange.maxMonths
        if (limit == null) allSorted else allSorted.takeLast(limit)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("salary_trend_line_chart_card")
    ) {
        if (chartSlips.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ShowChart,
                    contentDescription = "No salary history",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Earnings & Deduction Analytics",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Log a monthly payslip or save a cycle from your Calendar to visualize your unlimited earnings & deduction trends.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            return@Card
        }

        var selectedIndex by remember(chartSlips.size, selectedRange) {
            mutableIntStateOf((chartSlips.size - 1).coerceAtLeast(0))
        }
        val activeSlip = chartSlips.getOrNull(selectedIndex) ?: chartSlips.last()

        val netColor = MaterialTheme.colorScheme.primary
        val grossColor = MaterialTheme.colorScheme.tertiary
        val deductionColor = MaterialTheme.colorScheme.error
        val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)

        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Salary & Deduction Trend",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${chartSlips.size} month${if (chartSlips.size == 1) "" else "s"} tracked • Tap any point",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChartRange.entries.forEach { range ->
                        FilterChip(
                            selected = selectedRange == range,
                            onClick = { selectedRange = range },
                            label = {
                                Text(
                                    text = range.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("chart_range_${range.label}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive Tooltip Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeSlip.monthTitleEn,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${activeSlip.cycleCalendarDays}d cycle • ${activeSlip.otHours}h OT",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Net: ${PayrollCalculator.formatCurrency(activeSlip.printedNetPayable, currencySymbol)}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = netColor
                    )
                    Text(
                        text = "Gross: ${PayrollCalculator.formatCurrency(activeSlip.printedGrossEarnings, currencySymbol)} • Ded: ${PayrollCalculator.formatCurrency(activeSlip.totalDeductions, currencySymbol)}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeSlip.totalDeductions > 0) deductionColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dynamic Y-Axis bounds that adapt to ANY salary scale & currency
            val highestEarnings = chartSlips.maxOf { maxOf(it.printedGrossEarnings, it.printedNetPayable) }
            val lowestEarnings = chartSlips.minOf { minOf(it.printedGrossEarnings, it.printedNetPayable) }
            val span = (highestEarnings - lowestEarnings).coerceAtLeast(highestEarnings * 0.15).coerceAtLeast(100.0)
            val maxSalary = highestEarnings + span * 0.15
            val minSalary = (lowestEarnings - span * 0.15).coerceAtLeast(0.0)
            val maxDeduction = (chartSlips.maxOf { it.totalDeductions } * 1.4).coerceAtLeast(100.0)

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val minCanvasWidth = maxWidth
                val computedWidth = if (chartSlips.size > 6) {
                    maxOf(minCanvasWidth, (chartSlips.size * 64).dp)
                } else {
                    minCanvasWidth
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(computedWidth)
                            .height(180.dp)
                            .pointerInput(chartSlips) {
                                detectTapGestures { tapOffset ->
                                    if (chartSlips.size > 1) {
                                        val padLeft = 20.dp.toPx()
                                        val padRight = 20.dp.toPx()
                                        val usableW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                                        val stepX = usableW / (chartSlips.size - 1).toFloat()
                                        val tappedIdx = (((tapOffset.x - padLeft) + stepX / 2f) / stepX)
                                            .toInt()
                                            .coerceIn(0, chartSlips.lastIndex)
                                        selectedIndex = tappedIdx
                                    } else {
                                        selectedIndex = 0
                                    }
                                }
                            }
                            .testTag("salary_trend_canvas")
                    ) {
                        val padLeft = 20.dp.toPx()
                        val padRight = 20.dp.toPx()
                        val padTop = 14.dp.toPx()
                        val padBottom = 16.dp.toPx()
                        val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        for (i in 0..3) {
                            val y = padTop + (chartH / 3f) * i
                            drawLine(
                                color = gridColor,
                                start = Offset(padLeft, y),
                                end = Offset(size.width - padRight, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        val count = chartSlips.size
                        val stepX = if (count > 1) chartW / (count - 1) else 0f

                        fun xFor(idx: Int): Float = if (count == 1) padLeft + chartW / 2f else padLeft + idx * stepX

                        fun salaryToY(value: Double): Float {
                            val denom = (maxSalary - minSalary).coerceAtLeast(1.0)
                            val ratio = ((value - minSalary) / denom).coerceIn(0.0, 1.0)
                            return (padTop + chartH * (1.0 - ratio)).toFloat()
                        }

                        fun deductionToY(value: Double): Float {
                            val ratio = (value / maxDeduction).coerceIn(0.0, 1.0)
                            return (padTop + chartH * (1.0 - ratio * 0.42)).toFloat()
                        }

                        val grossPoints = chartSlips.mapIndexed { idx, s ->
                            Offset(xFor(idx), salaryToY(s.printedGrossEarnings))
                        }
                        val netPoints = chartSlips.mapIndexed { idx, s ->
                            Offset(xFor(idx), salaryToY(s.printedNetPayable))
                        }
                        val dedPoints = chartSlips.mapIndexed { idx, s ->
                            Offset(xFor(idx), deductionToY(s.totalDeductions))
                        }

                        // Vertical active guide
                        val selX = xFor(selectedIndex.coerceIn(0, count - 1))
                        drawLine(
                            color = netColor.copy(alpha = 0.3f),
                            start = Offset(selX, padTop),
                            end = Offset(selX, padTop + chartH),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = dashEffect
                        )

                        fun buildSmoothPath(points: List<Offset>): Path = Path().apply {
                            if (points.isEmpty()) return@apply
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }

                        if (netPoints.size >= 2) {
                            val areaPath = buildSmoothPath(netPoints).apply {
                                lineTo(netPoints.last().x, padTop + chartH)
                                lineTo(netPoints.first().x, padTop + chartH)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        netColor.copy(alpha = 0.18f),
                                        netColor.copy(alpha = 0.0f)
                                    ),
                                    startY = padTop,
                                    endY = padTop + chartH
                                )
                            )
                            drawPath(
                                path = buildSmoothPath(grossPoints),
                                color = grossColor.copy(alpha = 0.65f),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = buildSmoothPath(netPoints),
                                color = netColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = buildSmoothPath(dedPoints),
                                color = deductionColor.copy(alpha = 0.85f),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        for (i in chartSlips.indices) {
                            val isSel = i == selectedIndex
                            val dotRadius = if (isSel) 5.5.dp.toPx() else 3.5.dp.toPx()
                            drawCircle(color = grossColor, radius = dotRadius * 0.85f, center = grossPoints[i])
                            drawCircle(color = netColor, radius = dotRadius, center = netPoints[i])
                            drawCircle(
                                color = deductionColor,
                                radius = if (chartSlips[i].totalDeductions > 0) 5.dp.toPx() else 2.8.dp.toPx(),
                                center = dedPoints[i]
                            )
                        }
                    }

                    // X-axis Month Labels (shows short month + 2-digit year for multi-year clarity)
                    Row(
                        modifier = Modifier
                            .width(computedWidth)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = if (chartSlips.size == 1) Arrangement.Center else Arrangement.SpaceBetween
                    ) {
                        chartSlips.forEachIndexed { idx, slip ->
                            val parts = slip.monthTitleEn.split(" ")
                            val label = if (parts.size >= 2) {
                                "${parts[0].take(3)}'${parts[1].takeLast(2)}"
                            } else {
                                slip.monthTitleEn.take(5)
                            }
                            Text(
                                text = label,
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                                color = if (idx == selectedIndex) netColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = netColor, label = "Net Pay")
                LegendItem(color = grossColor, label = "Gross")
                LegendItem(color = deductionColor, label = "Deductions")
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
