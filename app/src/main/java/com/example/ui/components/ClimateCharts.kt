package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class LineSeriesSpec(
    val label: String,
    val values: List<Double?>,
    val color: Color,
    val dashed: Boolean = false,
    val strokeWidth: Float = 4f,
    val showDotsAt: Set<Int> = emptySet(),
    val dotColor: Color = AppColors.Rose
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClimateLineChart(
    labels: List<String>,
    series: List<LineSeriesSpec>,
    modifier: Modifier = Modifier,
    minY: Double? = null,
    maxY: Double? = null,
    height: Dp = 260.dp
) {
    val maxLength = series.maxOfOrNull { it.values.size } ?: 0
    if (maxLength == 0) {
        Box(modifier = modifier.fillMaxWidth().height(100.dp))
        return
    }

    val allValues = remember(series) {
        series.flatMap { s -> s.values.filterNotNull().filter { !it.isNaN() && !it.isInfinite() } }
    }
    val rawMin = minY ?: (allValues.minOrNull() ?: 0.0)
    val rawMax = maxY ?: (allValues.maxOrNull() ?: 1.0)
    val pad = if (abs(rawMax - rawMin) < 1e-6) 1.0 else (rawMax - rawMin) * 0.08
    val effMin = rawMin - pad
    val effMax = rawMax + pad
    val ySpan = max(1e-6, effMax - effMin)

    val axisPaint = remember {
        Paint().apply {
            color = android.graphics.Color.parseColor("#8FA4C7")
            textSize = 26f
            isAntiAlias = true
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (series.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                series.forEach { spec ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(spec.color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextMuted
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val leftPad = 110f
            val rightPad = 24f
            val topPad = 18f
            val bottomPad = 56f
            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

            val hSteps = 4
            for (i in 0..hSteps) {
                val frac = i / hSteps.toFloat()
                val y = topPad + plotH * frac
                drawLine(
                    color = AppColors.GridLine,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + plotW, y),
                    strokeWidth = 1.5f
                )
                val v = effMax - frac * ySpan
                drawContext.canvas.nativeCanvas.drawText(
                    String.format(Locale.US, "%.1f", v),
                    8f,
                    y + 8f,
                    axisPaint
                )
            }

            val xTickCount = minOf(4, maxLength)
            if (xTickCount > 0 && labels.isNotEmpty()) {
                for (i in 0 until xTickCount) {
                    val idx = if (xTickCount == 1) 0 else ((i.toFloat() / (xTickCount - 1)) * (maxLength - 1)).toInt()
                    val x = leftPad + if (maxLength <= 1) 0f else (idx.toFloat() / (maxLength - 1)) * plotW
                    val label = labels.getOrNull(idx)?.take(10) ?: ""
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        (x - 36f).coerceIn(leftPad, size.width - 110f),
                        size.height - 14f,
                        axisPaint
                    )
                }
            }

            val denom = max(1, maxLength - 1).toFloat()
            series.forEach { spec ->
                val path = Path()
                var started = false
                val dashEffect = if (spec.dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                } else {
                    null
                }
                spec.values.forEachIndexed { idx, value ->
                    if (value == null || value.isNaN() || value.isInfinite()) {
                        started = false
                    } else {
                        val x = leftPad + (idx / denom) * plotW
                        val y = topPad + ((effMax - value) / ySpan).toFloat() * plotH
                        if (!started) {
                            path.moveTo(x, y)
                            started = true
                        } else {
                            path.lineTo(x, y)
                        }
                    }
                }
                drawPath(
                    path = path,
                    color = spec.color,
                    style = Stroke(
                        width = spec.strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = dashEffect
                    )
                )

                if (spec.showDotsAt.isNotEmpty()) {
                    spec.showDotsAt.forEach { dotIdx ->
                        val v = spec.values.getOrNull(dotIdx)
                        if (v != null && !v.isNaN() && !v.isInfinite()) {
                            val x = leftPad + (dotIdx / denom) * plotW
                            val y = topPad + ((effMax - v) / ySpan).toFloat() * plotH
                            drawCircle(color = spec.dotColor, radius = 7f, center = Offset(x, y))
                            drawCircle(
                                color = Color.White,
                                radius = 7f,
                                center = Offset(x, y),
                                style = Stroke(width = 2f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClimateBarChart(
    labels: List<String>,
    values: List<Double?>,
    modifier: Modifier = Modifier,
    color: Color = AppColors.Electric,
    negativeColor: Color = AppColors.Cyan,
    height: Dp = 220.dp
) {
    if (values.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(100.dp))
        return
    }
    val valid = values.filterNotNull().filter { !it.isNaN() && !it.isInfinite() }
    val minVal = minOf(0.0, valid.minOrNull() ?: 0.0)
    val maxVal = maxOf(0.0, valid.maxOrNull() ?: 1.0)
    val span = max(1e-6, maxVal - minVal)

    val axisPaint = remember {
        Paint().apply {
            this.color = android.graphics.Color.parseColor("#8FA4C7")
            textSize = 24f
            isAntiAlias = true
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val leftPad = 104f
        val rightPad = 20f
        val topPad = 18f
        val bottomPad = 52f
        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

        for (i in 0..4) {
            val frac = i / 4f
            val y = topPad + plotH * frac
            drawLine(
                color = AppColors.GridLine,
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotW, y),
                strokeWidth = 1.5f
            )
            val v = maxVal - frac * span
            drawContext.canvas.nativeCanvas.drawText(
                String.format(Locale.US, "%.1f", v),
                6f,
                y + 8f,
                axisPaint
            )
        }

        val zeroY = topPad + ((maxVal - 0.0) / span).toFloat() * plotH
        val count = values.size
        val step = plotW / count.toFloat()
        val barWidth = (step * 0.68f).coerceIn(2f, 34f)
        val labelInterval = max(1, count / 6)

        values.forEachIndexed { idx, value ->
            val v = value ?: 0.0
            val barX = leftPad + idx * step + (step - barWidth) / 2f
            val targetY = topPad + ((maxVal - v) / span).toFloat() * plotH
            val top = minOf(zeroY, targetY)
            val barH = max(2f, abs(targetY - zeroY))
            drawRoundRect(
                color = if (v >= 0) color else negativeColor,
                topLeft = Offset(barX, top),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            if (idx % labelInterval == 0 && idx < labels.size) {
                drawContext.canvas.nativeCanvas.drawText(
                    labels[idx].take(7),
                    (barX - 8f).coerceIn(leftPad, size.width - 70f),
                    size.height - 14f,
                    axisPaint
                )
            }
        }
    }
}
