package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.model.HourlyPoint
import com.example.model.TempUnit
import com.example.model.WeatherFormatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AnimatedTemperatureText(
    tempC: Double,
    tempUnit: TempUnit,
    style: TextStyle,
    color: Color = Color.White,
    short: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val target = WeatherFormatters.convertTemp(tempC, tempUnit).toFloat()
    val animatedValue by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 220f),
        label = "temp_number",
    )
    val suffix = if (short) "°" else if (tempUnit == TempUnit.CELSIUS) "°C" else "°F"
    Text(
        text = "${animatedValue.roundToInt()}$suffix",
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
fun AnimatedHourlySplineChart(
    hourly: List<HourlyPoint>,
    tempUnit: TempUnit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (hourly.size < 2) return
    val visiblePoints = hourly.take(12)
    var selectedIdx by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(visiblePoints) { revealed = true }

    val drawProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = if (animationsEnabled) 900 else 0, easing = FastOutSlowInEasing),
        label = "spline_reveal",
    )

    val pulseAlpha = if (animationsEnabled) {
        val inf = rememberInfiniteTransition(label = "dot_pulse")
        val v by inf.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
            label = "dot_alpha",
        )
        v
    } else {
        0.5f
    }

    val temps = visiblePoints.map { WeatherFormatters.convertTemp(it.temperatureC, tempUnit).toFloat() }
    val minT = (temps.minOrNull() ?: 0f) - 1.5f
    val maxT = (temps.maxOrNull() ?: 10f) + 1.5f
    val span = (maxT - minT).coerceAtLeast(1f)
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTop = lineColor.copy(alpha = 0.34f)
    val fillBottom = lineColor.copy(alpha = 0.0f)

    Column(modifier = modifier) {
        val selected = visiblePoints.getOrNull(selectedIdx) ?: visiblePoints.first()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = WeatherFormatters.extractHourMinute(selected.timeIso),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${WeatherFormatters.formatTemp(selected.temperatureC, tempUnit)} · ${selected.precipitationProbability}%",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .pointerInput(visiblePoints) {
                    detectTapGestures { offset ->
                        val step = size.width.toFloat() / (visiblePoints.size - 1).coerceAtLeast(1)
                        val idx = (offset.x / step).roundToInt().coerceIn(0, visiblePoints.lastIndex)
                        selectedIdx = idx
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            val padTop = 14f
            val padBottom = 18f
            val chartH = (h - padTop - padBottom).coerceAtLeast(10f)
            val stepX = w / (temps.size - 1).coerceAtLeast(1)

            val points = temps.mapIndexed { i, t ->
                val x = i * stepX
                val y = padTop + chartH * (1f - (t - minT) / span)
                Offset(x, y)
            }

            val fullPath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val measure = PathMeasure()
            measure.setPath(fullPath, false)
            val animatedPath = Path()
            measure.getSegment(0f, measure.length * drawProgress, animatedPath, true)

            val fillPath = Path().apply {
                addPath(animatedPath)
                lineTo(points.last().x * drawProgress, h)
                lineTo(0f, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(fillTop, fillBottom)),
            )
            drawPath(
                path = animatedPath,
                color = lineColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round),
            )

            val selPoint = points[selectedIdx.coerceIn(0, points.lastIndex)]
            drawCircle(
                color = lineColor.copy(alpha = pulseAlpha),
                radius = 14f,
                center = selPoint,
            )
            drawCircle(
                color = lineColor,
                radius = 7f,
                center = selPoint,
            )
        }
    }
}

@Composable
fun AnimatedRangeBar(
    dayMinC: Double,
    dayMaxC: Double,
    weekMinC: Double,
    weekMaxC: Double,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(dayMinC, dayMaxC) { revealed = true }

    val animFraction by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 180f),
        label = "range_bar",
    )

    val totalSpan = (weekMaxC - weekMinC).coerceAtLeast(1.0)
    val startFrac = ((dayMinC - weekMinC) / totalSpan).toFloat().coerceIn(0f, 1f)
    val endFrac = ((dayMaxC - weekMinC) / totalSpan).toFloat().coerceIn(startFrac + 0.08f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
    ) {
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
        )
        val left = size.width * startFrac
        val barWidth = (size.width * (endFrac - startFrac) * animFraction).coerceAtLeast(size.height)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF4FC3F7), Color(0xFFFFB74D), Color(0xFFFF7043)),
            ),
            topLeft = Offset(left, 0f),
            size = Size(barWidth, size.height),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
        )
    }
}

@Composable
fun AnimatedWindCompass(
    windDirectionDeg: Int,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val sway = if (animationsEnabled) {
        val inf = rememberInfiniteTransition(label = "wind_sway")
        val v by inf.animateFloat(
            initialValue = -6f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "needle_sway",
        )
        v
    } else 0f

    val targetDeg by animateFloatAsState(
        targetValue = windDirectionDeg.toFloat(),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 120f),
        label = "compass_deg",
    )
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.size(56.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.42f
        drawCircle(
            color = ringColor,
            radius = r,
            center = center,
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
        )
        rotate(degrees = targetDeg + sway, pivot = center) {
            val needle = Path().apply {
                moveTo(center.x, center.y - r * 0.78f)
                lineTo(center.x - r * 0.24f, center.y + r * 0.45f)
                lineTo(center.x, center.y + r * 0.20f)
                lineTo(center.x + r * 0.24f, center.y + r * 0.45f)
                close()
            }
            drawPath(needle, color = primaryColor)
        }
    }
}

@Composable
fun AnimatedHumidityWave(
    humidityPercent: Int,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val wavePhase = if (animationsEnabled) {
        val inf = rememberInfiniteTransition(label = "humidity_wave")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
            label = "wave_shift",
        )
        v
    } else 0f

    val fillRatio by animateFloatAsState(
        targetValue = (humidityPercent / 100f).coerceIn(0.05f, 0.95f),
        animationSpec = spring(dampingRatio = 0.8f),
        label = "humidity_fill",
    )
    val primary = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val waterTop = size.height * (1f - fillRatio)
            val path = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, waterTop)
                var x = 0f
                while (x <= size.width) {
                    val y = waterTop + sin(x / size.width * 2f * PI.toFloat() + wavePhase) * 4f
                    lineTo(x, y)
                    x += 4f
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    listOf(primary.copy(alpha = 0.75f), primary.copy(alpha = 0.40f))
                ),
            )
        }
    }
}

@Composable
fun AnimatedRadialGauge(
    fraction: Float,
    accentColor: Color,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(fraction) { revealed = true }

    val animatedFrac by animateFloatAsState(
        targetValue = if (revealed) fraction.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 150f),
        label = "gauge_frac",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier = modifier.size(56.dp)) {
        val stroke = 7f
        val pad = stroke / 2f + 2f
        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
        drawArc(
            color = trackColor,
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = accentColor,
            startAngle = 140f,
            sweepAngle = 260f * animatedFrac,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun AnimatedSunArc(
    progress: Float,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(progress) { revealed = true }

    val animProg by animateFloatAsState(
        targetValue = if (revealed) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = if (animationsEnabled) 1000 else 0, easing = FastOutSlowInEasing),
        label = "sun_arc_prog",
    )

    val glowPulse = if (animationsEnabled) {
        val inf = rememberInfiniteTransition(label = "sun_arc_glow")
        val v by inf.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
            label = "glow_scale",
        )
        v
    } else 1f

    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        val w = size.width
        val h = size.height
        val startX = 24f
        val endX = w - 24f
        val baseY = h - 10f
        val arcHeight = h - 22f

        drawLine(
            color = trackColor,
            start = Offset(startX - 10f, baseY),
            end = Offset(endX + 10f, baseY),
            strokeWidth = 2f,
        )

        val arcPath = Path()
        val steps = 40
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = startX + (endX - startX) * t
            val y = baseY - sin(t * PI.toFloat()) * arcHeight
            if (i == 0) arcPath.moveTo(x, y) else arcPath.lineTo(x, y)
        }
        drawPath(
            path = arcPath,
            color = trackColor,
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
        )

        val litPath = Path()
        val litSteps = (steps * animProg).roundToInt().coerceAtLeast(1)
        for (i in 0..litSteps) {
            val t = i.toFloat() / steps
            val x = startX + (endX - startX) * t
            val y = baseY - sin(t * PI.toFloat()) * arcHeight
            if (i == 0) litPath.moveTo(x, y) else litPath.lineTo(x, y)
        }
        drawPath(
            path = litPath,
            color = Color(0xFFFFB74D),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round),
        )

        val sunX = startX + (endX - startX) * animProg
        val sunY = baseY - sin(animProg * PI.toFloat()) * arcHeight
        drawCircle(
            color = Color(0xFFFFD54F).copy(alpha = 0.30f),
            radius = 15f * glowPulse,
            center = Offset(sunX, sunY),
        )
        drawCircle(
            color = Color(0xFFFFCA28),
            radius = 8f,
            center = Offset(sunX, sunY),
        )
    }
}
