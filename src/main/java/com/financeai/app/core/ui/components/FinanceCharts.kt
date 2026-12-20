package com.financeai.app.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financeai.app.core.designsystem.theme.FinanceTheme
import com.financeai.app.core.model.Money
import com.financeai.app.core.model.MoneyFormatter
import com.financeai.app.domain.analytics.CategorySpendStat
import com.financeai.app.domain.analytics.MonthlyEvolutionPoint
import java.util.Locale
import kotlin.math.max

val ChartPaletteColors = listOf(
    Color(0xFF16C784),
    Color(0xFF4DA6FF),
    Color(0xFFF5A623),
    Color(0xFFFF6B6B),
    Color(0xFFB388FF),
    Color(0xFF26C6DA),
)

@Composable
fun TrendLineChart(
    points: List<MonthlyEvolutionPoint>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTop = lineColor.copy(alpha = 0.25f)
    val fillBottom = Color.Transparent
    val gridColor = FinanceTheme.extendedColors.cardBorder

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
        ) {
            val rows = 3
            for (i in 0..rows) {
                val y = size.height * i / rows
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            if (points.isEmpty()) return@Canvas

            val values = points.map { it.netSavings.minorUnits.toFloat() }
            val minVal = minOf(0f, values.minOrNull() ?: 0f)
            val maxVal = maxOf(1f, values.maxOrNull() ?: 1f)
            val range = max(1f, maxVal - minVal)

            val coords = values.mapIndexed { index, v ->
                val x = if (values.size == 1) size.width / 2f else (size.width * index / (values.size - 1))
                val normY = (v - minVal) / range
                val y = size.height - (normY * (size.height * 0.84f) + size.height * 0.08f)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(listOf(fillTop, fillBottom)),
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            coords.forEach { pt ->
                drawCircle(
                    color = lineColor,
                    radius = 4.dp.toPx(),
                    center = pt,
                )
            }
        }

        if (points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                points.forEach { point ->
                    Text(
                        text = point.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyComparisonBarChart(
    points: List<MonthlyEvolutionPoint>,
    modifier: Modifier = Modifier,
) {
    val incomeColor = FinanceTheme.extendedColors.income
    val expenseColor = FinanceTheme.extendedColors.expense
    val gridColor = FinanceTheme.extendedColors.cardBorder

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendItem(color = incomeColor, label = "Ingresos")
            ChartLegendItem(color = expenseColor, label = "Gastos")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            if (points.isEmpty()) return@Canvas

            val maxMinor = points.maxOf { max(it.income.minorUnits, it.expense.minorUnits) }
                .coerceAtLeast(1L)
                .toFloat()

            val groupWidth = size.width / points.size.toFloat()
            val barWidth = (groupWidth * 0.28f).coerceAtMost(18.dp.toPx())
            val gap = (barWidth * 0.35f).coerceAtLeast(3.dp.toPx())

            points.forEachIndexed { idx, point ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incHeight = (point.income.minorUnits.toFloat() / maxMinor) * (size.height * 0.9f)
                val expHeight = (point.expense.minorUnits.toFloat() / maxMinor) * (size.height * 0.9f)

                if (incHeight > 0f) {
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
                if (expHeight > 0f) {
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + gap / 2f, size.height - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
            }
        }

        if (points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                points.forEach { point ->
                    Text(
                        text = point.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseDonutChart(
    stats: List<CategorySpendStat>,
    totalExpense: Money,
    modifier: Modifier = Modifier,
) {
    val trackColor = FinanceTheme.extendedColors.cardBorder

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(168.dp)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                if (stats.isEmpty() || totalExpense.minorUnits <= 0L) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth),
                    )
                    return@Canvas
                }

                var startAngle = -90f
                stats.forEachIndexed { index, stat ->
                    val sweep = (stat.percentage / 100f) * 360f
                    if (sweep > 0.5f) {
                        drawArc(
                            color = ChartPaletteColors[index % ChartPaletteColors.size],
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                        )
                        startAngle += sweep
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Gasto total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AmountText(
                    money = totalExpense,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            stats.forEachIndexed { index, stat ->
                val color = ChartPaletteColors[index % ChartPaletteColors.size]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                    Text(
                        text = stat.categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = String.format(Locale.forLanguageTag("es-ES"), "%.1f%%", stat.percentage),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = MoneyFormatter.format(stat.amount),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
