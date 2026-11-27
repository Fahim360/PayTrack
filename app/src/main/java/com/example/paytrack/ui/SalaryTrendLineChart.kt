package com.example.paytrack.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.paytrack.data.PayslipEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import java.util.Locale
import kotlin.math.abs

fun formatBdt(amount: Double): String =
    String.format(Locale.US, "৳%,.2f", amount)

@Composable
fun SalaryTrendLineChartCard(
    payslips: List<PayslipEntity>,
    modifier: Modifier = Modifier
) {
    // Take the last 6 months in chronological order (May 2026 -> Oct 2026)
    val chartSlips = remember(payslips) {
        payslips.sortedBy { it.monthOrder }.takeLast(6)
    }
    if (chartSlips.isEmpty()) return

    var selectedIndex by remember(chartSlips.size) {
        mutableIntStateOf((chartSlips.size - 1).coerceAtLeast(0))
    }
    val activeSlip = chartSlips.getOrNull(selectedIndex) ?: chartSlips.last()

    val netColor = MaterialTheme.colorScheme.primary
    val grossColor = MaterialTheme.colorScheme.tertiary
    val deductionColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("salary_trend_line_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "6-Month Salary & Deduction Trend",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any data point to inspect month details",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Active Tooltip Banner (Recharts-style interactive tooltip)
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
                Column {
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
                        text = "Net: ${formatBdt(activeSlip.printedNetPayable)}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = netColor
                    )
                    Text(
                        text = "Gross: ${formatBdt(activeSlip.printedGrossEarnings)} • Ded: ${formatBdt(activeSlip.printedAbsentDeduction)}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeSlip.printedAbsentDeduction > 0) deductionColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Line Chart Canvas
            val maxSalary = (chartSlips.maxOfOrNull { it.printedGrossEarnings } ?: 20000.0).coerceAtLeast(19500.0)
            val minSalary = 15000.0
            val maxDeduction = 500.0

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .pointerInput(chartSlips) {
                        detectTapGestures { tapOffset ->
                            if (chartSlips.size > 1) {
                                val stepX = size.width / (chartSlips.size - 1).toFloat()
                                val tappedIdx = ((tapOffset.x + stepX / 2f) / stepX)
                                    .toInt()
                                    .coerceIn(0, chartSlips.lastIndex)
                                selectedIndex = tappedIdx
                            }
                        }
                    }
                    .testTag("salary_trend_canvas")
            ) {
                val padLeft = 16.dp.toPx()
                val padRight = 16.dp.toPx()
                val padTop = 14.dp.toPx()
                val padBottom = 18.dp.toPx()
                val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                // Horizontal grid lines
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
                val stepX = if (count > 1) chartW / (count - 1) else chartW

                fun salaryToY(value: Double): Float {
                    val ratio = ((value - minSalary) / (maxSalary - minSalary)).coerceIn(0.0, 1.0)
                    return (padTop + chartH * (1.0 - ratio)).toFloat()
                }

                fun deductionToY(value: Double): Float {
                    val ratio = (value / maxDeduction).coerceIn(0.0, 1.0)
                    return (padTop + chartH * (1.0 - ratio * 0.45)).toFloat()
                }

                val grossPoints = chartSlips.mapIndexed { idx, s ->
                    Offset(padLeft + idx * stepX, salaryToY(s.printedGrossEarnings))
                }
                val netPoints = chartSlips.mapIndexed { idx, s ->
                    Offset(padLeft + idx * stepX, salaryToY(s.printedNetPayable))
                }
                val dedPoints = chartSlips.mapIndexed { idx, s ->
                    Offset(padLeft + idx * stepX, deductionToY(s.printedAbsentDeduction))
                }

                // Vertical active guide line
                val selectedX = padLeft + selectedIndex.coerceIn(0, count - 1) * stepX
                drawLine(
                    color = netColor.copy(alpha = 0.35f),
                    start = Offset(selectedX, padTop),
                    end = Offset(selectedX, padTop + chartH),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = dashEffect
                )

                fun drawSmoothSeries(points: List<Offset>, color: Color, strokeDp: Float) {
                    if (points.size < 2) return
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.lastIndex) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = strokeDp.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                drawSmoothSeries(grossPoints, grossColor.copy(alpha = 0.7f), 2.2f)
                drawSmoothSeries(netPoints, netColor, 3.2f)
                drawSmoothSeries(dedPoints, deductionColor, 2.2f)

                // Draw dots for each series
                for (i in chartSlips.indices) {
                    val isSel = i == selectedIndex
                    val dotRadius = if (isSel) 5.5.dp.toPx() else 3.8.dp.toPx()
                    drawCircle(
                        color = grossColor,
                        radius = dotRadius,
                        center = grossPoints[i]
                    )
                    drawCircle(
                        color = netColor,
                        radius = dotRadius,
                        center = netPoints[i]
                    )
                    drawCircle(
                        color = deductionColor,
                        radius = if (chartSlips[i].printedAbsentDeduction > 0) 5.5.dp.toPx() else 3.2.dp.toPx(),
                        center = dedPoints[i]
                    )
                }
            }

            // X-axis Month Labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                chartSlips.forEachIndexed { idx, slip ->
                    val shortMonth = slip.monthTitleEn.take(3)
                    Text(
                        text = shortMonth,
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == selectedIndex) netColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = netColor, label = "Net Salary")
                LegendItem(color = grossColor, label = "Gross Earnings")
                LegendItem(color = deductionColor, label = "Absent Deduction")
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
                .size(10.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
