package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppBackground
import com.example.ui.components.BadgePill
import com.example.ui.theme.AppColors
import com.example.ui.theme.SpaceMonoFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SplashParticle(
    val x: Float,
    val y: Float,
    val dx: Float,
    val dy: Float,
    val radius: Float,
    val color: Color,
    val phaseOffset: Float
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplashScreen(onLaunch: () -> Unit) {
    val master = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        master.animateTo(1f, animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing))
    }

    val infinite = rememberInfiniteTransition(label = "splash_loops")
    val orbitProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing)),
        label = "orbit"
    )
    val particleProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "particles"
    )
    val pulseValue by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "pulse"
    )

    val particles = remember {
        val rng = Random(42)
        val palette = listOf(
            AppColors.Electric,
            AppColors.Cyan,
            AppColors.Amber,
            AppColors.Lime,
            AppColors.BadgeBlue
        )
        List(28) {
            SplashParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                dx = (rng.nextFloat() - 0.5f) * 0.14f,
                dy = (rng.nextFloat() - 0.5f) * 0.10f,
                radius = 2f + rng.nextFloat() * 4f,
                color = palette[rng.nextInt(palette.size)],
                phaseOffset = (rng.nextFloat() * 2f * PI).toFloat()
            )
        }
    }

    val p = master.value
    val globeAlpha = (p / 0.35f).coerceIn(0f, 1f)
    val titleAlpha = ((p - 0.25f) / 0.30f).coerceIn(0f, 1f)
    val subtitleAlpha = ((p - 0.40f) / 0.30f).coerceIn(0f, 1f)
    val badgesAlpha = ((p - 0.52f) / 0.28f).coerceIn(0f, 1f)
    val ctaAlpha = ((p - 0.65f) / 0.30f).coerceIn(0f, 1f)

    AppBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val time = particleProgress * 2f * PI.toFloat()
                particles.forEach { pt ->
                    val px = (((pt.x + pt.dx * sin(time + pt.phaseOffset)) % 1f) + 1f) % 1f * size.width
                    val py = (((pt.y + pt.dy * cos(time + pt.phaseOffset * 0.7f)) % 1f) + 1f) % 1f * size.height
                    val twinkle = 0.3f + 0.7f * ((sin(time * 2f + pt.phaseOffset) + 1f) / 2f)
                    val alpha = (0.6f * subtitleAlpha * twinkle).coerceIn(0f, 1f)
                    if (alpha > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(pt.color.copy(alpha = alpha * 0.4f), Color.Transparent),
                                center = Offset(px, py),
                                radius = pt.radius * 4f
                            ),
                            radius = pt.radius * 4f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = pt.color.copy(alpha = alpha),
                            radius = pt.radius,
                            center = Offset(px, py)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(260.dp)
                        .alpha(globeAlpha)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val globeRadius = size.minDimension * 0.34f
                    val r = globeRadius * (0.7f + 0.3f * globeAlpha) * (1f + 0.04f * pulseValue)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AppColors.Electric.copy(alpha = 0.16f * (0.7f + 0.3f * pulseValue)),
                                AppColors.Cyan.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = globeRadius * 1.9f
                        ),
                        radius = globeRadius * 1.9f,
                        center = center
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AppColors.Electric.copy(alpha = 0.9f),
                                AppColors.Cyan.copy(alpha = 0.5f),
                                AppColors.Bg2.copy(alpha = 0.95f)
                            ),
                            center = Offset(center.x - r * 0.35f, center.y - r * 0.35f),
                            radius = r * 1.25f
                        ),
                        radius = r,
                        center = center
                    )

                    drawCircle(
                        color = AppColors.Electric.copy(alpha = 0.45f),
                        radius = r * 0.92f,
                        center = center,
                        style = Stroke(width = 2.5f)
                    )

                    drawGlobeGrid(center, r)

                    drawOrbitRing(center, globeRadius * 1.15f, 18f, orbitProgress, AppColors.Electric, 2)
                    drawOrbitRing(center, globeRadius * 1.38f, -14f, orbitProgress * 0.7f, AppColors.Cyan, 3)
                    drawOrbitRing(center, globeRadius * 1.56f, 26f, orbitProgress * 0.45f, AppColors.Amber, 1)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha
                        translationY = (1f - titleAlpha) * 32f
                    }
                ) {
                    Text(
                        text = "PyClima",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            letterSpacing = 2.sp
                        ),
                        color = AppColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Explorer+",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            letterSpacing = 6.sp
                        ),
                        color = AppColors.Electric,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Climate Intelligence, Reimagined",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = subtitleAlpha
                        translationY = (1f - subtitleAlpha) * 24f
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = badgesAlpha
                            translationY = (1f - badgesAlpha) * 20f
                        },
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BadgePill("NetCDF Native", AppColors.BadgeBlue)
                    BadgePill("3D Globe", AppColors.BadgeCyan)
                    BadgePill("ML Insights", AppColors.BadgeGreen)
                    BadgePill("Anomaly AI", AppColors.BadgeAmber)
                }

                Spacer(modifier = Modifier.height(36.dp))

                Button(
                    onClick = onLaunch,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Electric,
                        contentColor = AppColors.Bg0
                    ),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 18.dp),
                    modifier = Modifier
                        .alpha(ctaAlpha)
                        .scale(0.85f + 0.15f * ctaAlpha)
                        .testTag("launch_explorer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "LAUNCH EXPLORER",
                        fontFamily = SpaceMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp
                    )
                }

                Spacer(modifier = Modifier.height(40.dp))

                Text(
                    text = "TEAM ALGORYTHMS",
                    fontFamily = SpaceMonoFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 2.5.sp,
                    color = AppColors.TextMuted.copy(alpha = 0.55f * ctaAlpha),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun DrawScope.drawGlobeGrid(center: Offset, r: Float) {
    val gridColor = AppColors.TextPrimary.copy(alpha = 0.12f)
    for (i in 1..4) {
        val frac = i / 5f
        val latR = r * frac
        val yOff = r * cos(asin(frac.toDouble())).toFloat()
        drawOval(
            color = gridColor,
            topLeft = Offset(center.x - latR, center.y + yOff * 0.25f - latR * 0.25f),
            size = Size(latR * 2f, latR * 0.5f),
            style = Stroke(width = 1.2f)
        )
    }
    for (i in 0 until 3) {
        rotate(degrees = i * 60f, pivot = center) {
            drawOval(
                color = gridColor,
                topLeft = Offset(center.x - r * 0.22f, center.y - r),
                size = Size(r * 0.44f, r * 2f),
                style = Stroke(width = 1.2f)
            )
        }
    }
}

private fun DrawScope.drawOrbitRing(
    center: Offset,
    radius: Float,
    tiltDeg: Float,
    progress: Float,
    color: Color,
    dotCount: Int
) {
    val ellipseH = radius * 2f * (0.35f + 0.15f * abs(tiltDeg) / 45f)
    rotate(degrees = tiltDeg, pivot = center) {
        drawOval(
            color = color.copy(alpha = 0.22f),
            topLeft = Offset(center.x - radius, center.y - ellipseH / 2f),
            size = Size(radius * 2f, ellipseH),
            style = Stroke(width = 2f)
        )
        for (d in 0 until dotCount) {
            val angle = (progress + d.toFloat() / dotCount) * 2f * PI.toFloat()
            val dx = center.x + radius * cos(angle)
            val dy = center.y + (ellipseH / 2f) * sin(angle)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.75f), Color.Transparent),
                    center = Offset(dx, dy),
                    radius = 16f
                ),
                radius = 16f,
                center = Offset(dx, dy)
            )
            drawCircle(
                color = color,
                radius = 4.5f,
                center = Offset(dx, dy)
            )
        }
    }
}
