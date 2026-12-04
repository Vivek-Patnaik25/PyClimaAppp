package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.HeatmapData
import com.example.ui.theme.AppColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

object ColormapMapper {
    private val stopsMap: Map<String, List<Pair<Float, Color>>> = mapOf(
        "RdYlBu_r" to listOf(
            0.0f to Color(0xFF313695),
            0.2f to Color(0xFF74ADD1),
            0.5f to Color(0xFFFFF7BC),
            0.8f to Color(0xFFF46D43),
            1.0f to Color(0xFFA50026)
        ),
        "RdBu_r" to listOf(
            0.0f to Color(0xFF053061),
            0.25f to Color(0xFF4393C3),
            0.5f to Color(0xFFF7F7F7),
            0.75f to Color(0xFFD6604D),
            1.0f to Color(0xFF67001F)
        ),
        "Viridis" to listOf(
            0.0f to Color(0xFF440154),
            0.25f to Color(0xFF3B528B),
            0.5f to Color(0xFF21918C),
            0.75f to Color(0xFF5DC863),
            1.0f to Color(0xFFFDE725)
        ),
        "Plasma" to listOf(
            0.0f to Color(0xFF0D0887),
            0.25f to Color(0xFF7E03A8),
            0.5f to Color(0xFFCC4778),
            0.75f to Color(0xFFF89441),
            1.0f to Color(0xFFF0F921)
        ),
        "Thermal" to listOf(
            0.0f to Color(0xFF042333),
            0.3f to Color(0xFF2D87BB),
            0.55f to Color(0xFFF6D743),
            0.8f to Color(0xFFF17C22),
            1.0f to Color(0xFFA50026)
        ),
        "Jet" to listOf(
            0.0f to Color(0xFF00007F),
            0.35f to Color(0xFF00B5FF),
            0.5f to Color(0xFF7FFF7F),
            0.7f to Color(0xFFFFCF00),
            1.0f to Color(0xFF7F0000)
        ),
        "Turbo" to listOf(
            0.0f to Color(0xFF30123B),
            0.25f to Color(0xFF4777EF),
            0.5f to Color(0xFF33D17A),
            0.75f to Color(0xFFF9C80E),
            1.0f to Color(0xFFB30000)
        ),
        "Cividis" to listOf(
            0.0f to Color(0xFF00204C),
            0.25f to Color(0xFF31446B),
            0.5f to Color(0xFF666A6D),
            0.75f to Color(0xFFA69254),
            1.0f to Color(0xFFFFE945)
        ),
        "Inferno" to listOf(
            0.0f to Color(0xFF000004),
            0.25f to Color(0xFF420A68),
            0.5f to Color(0xFF932667),
            0.75f to Color(0xFFDD513A),
            1.0f to Color(0xFFFDE725)
        ),
        "Magma" to listOf(
            0.0f to Color(0xFF000004),
            0.25f to Color(0xFF3B0F70),
            0.5f to Color(0xFF8C2981),
            0.75f to Color(0xFFDE4968),
            1.0f to Color(0xFFFECF92)
        )
    )

    fun colorAt(name: String, t: Float): Color {
        val stops = stopsMap[name] ?: stopsMap.getValue("RdYlBu_r")
        val clamped = t.coerceIn(0f, 1f)
        if (clamped <= stops.first().first) return stops.first().second
        if (clamped >= stops.last().first) return stops.last().second
        for (i in 0 until stops.size - 1) {
            val left = stops[i]
            val right = stops[i + 1]
            if (clamped >= left.first && clamped <= right.first) {
                val local = (clamped - left.first) / (right.first - left.first)
                return lerp(left.second, right.second, local)
            }
        }
        return stops.last().second
    }

    fun colorForValue(name: String, value: Double?, minVal: Double, maxVal: Double): Color {
        if (value == null || value.isNaN()) return AppColors.Bg2
        val span = if (abs(maxVal - minVal) < 1e-6) 1.0 else maxVal - minVal
        val normalized = ((value - minVal) / span).toFloat().coerceIn(0f, 1f)
        return colorAt(name, normalized)
    }
}

@Composable
fun ClimateHeatmap(
    data: HeatmapData,
    colorscale: String,
    modifier: Modifier = Modifier,
    showGrid: Boolean = false,
    selectedLat: Double? = null,
    selectedLon: Double? = null,
    height: Dp = 300.dp,
    onTap: ((Double, Double) -> Unit)? = null
) {
    val tapModifier = if (onTap != null) {
        Modifier.pointerInput(data) {
            detectTapGestures { offset ->
                val rows = data.values.size
                val cols = if (rows == 0) 0 else data.values.first().size
                if (rows == 0 || cols == 0) return@detectTapGestures
                val row = floor((offset.y / size.height) * rows).toInt().coerceIn(0, rows - 1)
                val col = floor((offset.x / size.width) * cols).toInt().coerceIn(0, cols - 1)
                val lat = data.lats.getOrNull(row) ?: 0.0
                val lon = data.lons.getOrNull(col) ?: 0.0
                onTap(lat, lon)
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .then(tapModifier)
            .testTag("climate_heatmap_canvas")
    ) {
        val rows = data.values.size
        val cols = if (rows == 0) 0 else data.values.first().size
        if (rows == 0 || cols == 0) return@Canvas

        val cellW = size.width / cols
        val cellH = size.height / rows
        val gridStroke = AppColors.Line.copy(alpha = 0.28f)

        for (r in 0 until rows) {
            val rowVals = data.values[r]
            for (c in 0 until min(cols, rowVals.size)) {
                val color = ColormapMapper.colorForValue(
                    name = colorscale,
                    value = rowVals[c],
                    minVal = data.vmin,
                    maxVal = data.vmax
                )
                val topLeft = Offset(c * cellW, r * cellH)
                val cellSize = Size(cellW + 0.6f, cellH + 0.6f)
                drawRect(color = color, topLeft = topLeft, size = cellSize)
                if (showGrid) {
                    drawRect(
                        color = gridStroke,
                        topLeft = topLeft,
                        size = cellSize,
                        style = Stroke(width = 0.6f)
                    )
                }
            }
        }

        if (selectedLat != null && selectedLon != null && data.lats.isNotEmpty() && data.lons.isNotEmpty()) {
            val row = nearestIndex(data.lats, selectedLat)
            val col = nearestIndex(data.lons, selectedLon)
            val center = Offset((col + 0.5f) * cellW, (row + 0.5f) * cellH)
            drawCircle(
                color = AppColors.Cyan,
                radius = maxOf(6f, min(cellW, cellH) * 0.6f),
                center = center,
                style = Stroke(width = 3f)
            )
        }
    }
}

private fun nearestIndex(values: List<Double?>, target: Double): Int {
    var bestIdx = 0
    var bestDelta = Double.POSITIVE_INFINITY
    values.forEachIndexed { idx, v ->
        val d = abs((v ?: 0.0) - target)
        if (d < bestDelta) {
            bestDelta = d
            bestIdx = idx
        }
    }
    return bestIdx
}

@Composable
fun HeatmapLegend(
    colorscale: String,
    minValue: Double,
    maxValue: Double,
    units: String,
    modifier: Modifier = Modifier
) {
    val colors = List(8) { index ->
        ColormapMapper.colorAt(colorscale, index / 7f)
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(colors))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = String.format(Locale.US, "%.2f %s", minValue, units).trim(),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextMuted
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = String.format(Locale.US, "%.2f %s", maxValue, units).trim(),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextMuted
            )
        }
    }
}
