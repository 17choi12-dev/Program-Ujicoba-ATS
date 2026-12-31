package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SemesterTrendPoint
import com.example.ui.theme.AccentGold
import com.example.ui.theme.StatusReturned
import com.example.ui.theme.StatusVerified

@Composable
fun SemesterTrendChart(
    points: List<SemesterTrendPoint>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val returnedColor = StatusReturned
    val verifiedColor = StatusVerified
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    Column(modifier = modifier.fillMaxWidth()) {
        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Belum ada data perkembangan semester",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        val maxVal = (points.maxOfOrNull { maxOf(it.total, it.verified, it.returned) } ?: 1).coerceAtLeast(1)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            val w = size.width
            val h = size.height
            val gridLines = 4
            for (i in 0..gridLines) {
                val y = h * (1f - i.toFloat() / gridLines)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val stepX = if (points.size == 1) w / 2f else w / (points.size - 1).coerceAtLeast(1)
            fun pointOffset(index: Int, value: Int): Offset {
                val x = if (points.size == 1) w / 2f else index * stepX
                val y = h - (value.toFloat() / maxVal) * (h * 0.88f)
                return Offset(x, y)
            }

            // Area fill under total ATS line
            if (points.size > 1) {
                val areaPath = Path().apply {
                    val first = pointOffset(0, points.first().total)
                    moveTo(first.x, h)
                    lineTo(first.x, first.y)
                    for (i in 1 until points.size) {
                        val pt = pointOffset(i, points[i].total)
                        lineTo(pt.x, pt.y)
                    }
                    lineTo(pointOffset(points.lastIndex, points.last().total).x, h)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent)
                    )
                )
            }

            fun drawSeries(values: List<Int>, color: Color) {
                if (values.size > 1) {
                    val path = Path().apply {
                        val start = pointOffset(0, values[0])
                        moveTo(start.x, start.y)
                        for (i in 1 until values.size) {
                            val pt = pointOffset(i, values[i])
                            lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                values.forEachIndexed { idx, v ->
                    val pt = pointOffset(idx, v)
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = color, radius = 3.5.dp.toPx(), center = pt)
                }
            }

            drawSeries(points.map { it.total }, primaryColor)
            drawSeries(points.map { it.verified }, verifiedColor)
            drawSeries(points.map { it.returned }, returnedColor)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = "${pt.total}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
        ) {
            ChartLegendItem(label = "Total ATS", color = primaryColor)
            ChartLegendItem(label = "Terverifikasi", color = verifiedColor)
            ChartLegendItem(label = "Kembali Sekolah", color = returnedColor)
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

data class BarDatum(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
fun HorizontalBreakdownChart(
    items: List<BarDatum>,
    modifier: Modifier = Modifier
) {
    val maxVal = (items.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { item ->
            val targetFraction = (item.count.toFloat() / maxVal).coerceIn(0f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = tween(durationMillis = 450),
                label = "bar_${item.label}"
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${item.count} siswa",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = item.color
                    )
                }
                Spacer(Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                ) {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    if (animatedFraction > 0f) {
                        drawRoundRect(
                            color = item.color,
                            size = Size(width = size.width * animatedFraction, height = size.height),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KecamatanColumnChart(
    items: List<BarDatum>,
    modifier: Modifier = Modifier
) {
    val maxVal = (items.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val total = items.sumOf { it.count }.coerceAtLeast(1)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        items.forEachIndexed { idx, item ->
            val ratio by animateFloatAsState(
                targetValue = (item.count.toFloat() / maxVal).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 500 + idx * 60),
                label = "col_${item.label}"
            )
            val pct = (item.count * 100) / total
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${item.count}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = item.color
                )
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(104.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(trackColor),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((104f * ratio).dp.coerceAtLeast(if (item.count > 0) 8.dp else 0.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(item.color, item.color.copy(alpha = 0.72f))
                                )
                            )
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.label.replace(" ", "\n"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun accentPaletteForJenjang(): List<Color> = listOf(
    MaterialTheme.colorScheme.primary,
    StatusReturned,
    AccentGold,
    StatusVerified
)
