package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.WeatherConditionType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ParticleSeed(
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val size: Float,
    val phase: Float,
)

fun conditionGradientColors(condition: WeatherConditionType): List<Color> = when (condition) {
    WeatherConditionType.CLEAR_DAY -> listOf(Color(0xFF1B6EF3), Color(0xFF399BFF), Color(0xFF69C5FF))
    WeatherConditionType.CLEAR_NIGHT -> listOf(Color(0xFF0A1128), Color(0xFF142147), Color(0xFF1F3263))
    WeatherConditionType.PARTLY_CLOUDY_DAY -> listOf(Color(0xFF2863B8), Color(0xFF4B89DC), Color(0xFF77B4F2))
    WeatherConditionType.PARTLY_CLOUDY_NIGHT -> listOf(Color(0xFF101935), Color(0xFF1D2C56), Color(0xFF2D4378))
    WeatherConditionType.OVERCAST -> listOf(Color(0xFF3A4B66), Color(0xFF536582), Color(0xFF6E809B))
    WeatherConditionType.FOG -> listOf(Color(0xFF47576C), Color(0xFF627288), Color(0xFF8393A7))
    WeatherConditionType.DRIZZLE -> listOf(Color(0xFF2D4669), Color(0xFF3F5D85), Color(0xFF5676A1))
    WeatherConditionType.RAIN -> listOf(Color(0xFF1D3557), Color(0xFF2B4B78), Color(0xFF3D6599))
    WeatherConditionType.HEAVY_RAIN -> listOf(Color(0xFF14243D), Color(0xFF20385C), Color(0xFF2D4D7A))
    WeatherConditionType.SNOW -> listOf(Color(0xFF3C5C82), Color(0xFF587BA3), Color(0xFF84A7CC))
    WeatherConditionType.THUNDERSTORM -> listOf(Color(0xFF13162B), Color(0xFF24244A), Color(0xFF373263))
}

@Composable
fun AnimatedWeatherBackground(
    condition: WeatherConditionType,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = remember(condition) { conditionGradientColors(condition) }
    val particles = remember {
        List(36) { i ->
            ParticleSeed(
                xFrac = ((i * 37) % 100) / 100f,
                yFrac = ((i * 61) % 100) / 100f,
                speed = 0.6f + ((i * 19) % 10) / 10f,
                size = 0.6f + ((i * 29) % 8) / 10f,
                phase = ((i * 43) % 100) / 100f * (2f * PI.toFloat()),
            )
        }
    }

    val progress = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "weather_bg")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "weather_cycle",
        )
        value
    } else {
        0.25f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = palette,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        )

        val t = progress * 2f * PI.toFloat()

        when (condition) {
            WeatherConditionType.CLEAR_DAY -> {
                drawSunGlowAndRays(t, animated = animationsEnabled)
                drawFloatingMotes(particles, progress, Color(0xFFFFF4C2))
            }
            WeatherConditionType.CLEAR_NIGHT -> {
                drawTwinklingStars(particles, t)
                drawMoonHalo(t)
            }
            WeatherConditionType.PARTLY_CLOUDY_DAY -> {
                drawSunGlowAndRays(t, animated = animationsEnabled, centerFrac = Offset(0.82f, 0.22f), scale = 0.78f)
                drawDriftingClouds(progress, cloudColor = Color.White.copy(alpha = 0.22f), count = 3)
            }
            WeatherConditionType.PARTLY_CLOUDY_NIGHT -> {
                drawTwinklingStars(particles.take(18), t)
                drawMoonHalo(t, centerFrac = Offset(0.82f, 0.22f), scale = 0.78f)
                drawDriftingClouds(progress, cloudColor = Color(0xFFAEC8FF).copy(alpha = 0.16f), count = 3)
            }
            WeatherConditionType.OVERCAST -> {
                drawDriftingClouds(progress, cloudColor = Color.White.copy(alpha = 0.18f), count = 5)
            }
            WeatherConditionType.FOG -> {
                drawFogBands(progress, t)
            }
            WeatherConditionType.DRIZZLE -> {
                drawDriftingClouds(progress, cloudColor = Color.White.copy(alpha = 0.14f), count = 3)
                drawRainStreaks(particles.take(20), progress, heavy = false)
            }
            WeatherConditionType.RAIN -> {
                drawDriftingClouds(progress, cloudColor = Color.White.copy(alpha = 0.15f), count = 3)
                drawRainStreaks(particles, progress, heavy = false)
                drawRainRipples(particles.take(10), progress)
            }
            WeatherConditionType.HEAVY_RAIN -> {
                drawDriftingClouds(progress, cloudColor = Color(0xFFB8CCE0).copy(alpha = 0.16f), count = 4)
                drawRainStreaks(particles, progress, heavy = true)
                drawRainRipples(particles.take(14), progress)
            }
            WeatherConditionType.SNOW -> {
                drawDriftingClouds(progress, cloudColor = Color.White.copy(alpha = 0.14f), count = 2)
                drawSnowflakes(particles, progress, t)
            }
            WeatherConditionType.THUNDERSTORM -> {
                drawDriftingClouds(progress, cloudColor = Color(0xFF93A5C9).copy(alpha = 0.18f), count = 4)
                drawRainStreaks(particles, progress, heavy = true)
                if (animationsEnabled) {
                    drawLightning(progress)
                } else {
                    drawStaticLightningBolt()
                }
            }
        }
    }
}

private fun DrawScope.drawSunGlowAndRays(
    t: Float,
    animated: Boolean,
    centerFrac: Offset = Offset(0.84f, 0.20f),
    scale: Float = 1f,
) {
    val center = Offset(size.width * centerFrac.x, size.height * centerFrac.y)
    val baseRadius = size.minDimension * 0.22f * scale
    val pulse = if (animated) 1f + 0.08f * sin(t * 2f) else 1f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFE57F).copy(alpha = 0.50f),
                Color(0xFFFFB74D).copy(alpha = 0.18f),
                Color.Transparent,
            ),
            center = center,
            radius = baseRadius * 2.5f * pulse,
        ),
        radius = baseRadius * 2.5f * pulse,
        center = center,
    )

    val rayCount = 10
    val angleOffset = t * 0.5f
    for (i in 0 until rayCount) {
        val angle = angleOffset + (i * 2f * PI.toFloat() / rayCount)
        val inner = baseRadius * 0.68f
        val outer = baseRadius * (1.28f + 0.12f * sin(t * 3f + i))
        drawLine(
            color = Color(0xFFFFF59D).copy(alpha = 0.35f),
            start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner),
            end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
        )
    }

    drawCircle(
        color = Color(0xFFFFE082).copy(alpha = 0.85f),
        radius = baseRadius * 0.52f,
        center = center,
    )
}

private fun DrawScope.drawMoonHalo(
    t: Float,
    centerFrac: Offset = Offset(0.83f, 0.22f),
    scale: Float = 1f,
) {
    val center = Offset(size.width * centerFrac.x, size.height * centerFrac.y)
    val radius = size.minDimension * 0.14f * scale
    val pulse = 1f + 0.06f * sin(t)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFD8E8FF).copy(alpha = 0.30f),
                Color(0xFF7CA4FF).copy(alpha = 0.08f),
                Color.Transparent,
            ),
            center = center,
            radius = radius * 2.8f * pulse,
        ),
        radius = radius * 2.8f * pulse,
        center = center,
    )

    drawCircle(
        color = Color(0xFFEAF2FF).copy(alpha = 0.88f),
        radius = radius * 0.72f,
        center = center,
    )
}

private fun DrawScope.drawTwinklingStars(particles: List<ParticleSeed>, t: Float) {
    particles.forEach { p ->
        val alpha = (0.25f + 0.65f * ((sin(t * 2f * p.speed + p.phase) + 1f) * 0.5f)).coerceIn(0.15f, 0.95f)
        val x = p.xFrac * size.width
        val y = p.yFrac * size.height * 0.72f
        val r = 1.6f + p.size * 2.2f
        drawCircle(
            color = Color(0xFFEAF2FF).copy(alpha = alpha),
            radius = r,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawFloatingMotes(particles: List<ParticleSeed>, progress: Float, color: Color) {
    particles.take(16).forEach { p ->
        val x = ((p.xFrac + progress * 0.2f * p.speed) % 1.1f) * size.width
        val y = ((p.yFrac + sin(progress * 6.28f + p.phase) * 0.04f + 1f) % 1f) * size.height
        drawCircle(
            color = color.copy(alpha = 0.22f),
            radius = 2f + p.size * 3.5f,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawDriftingClouds(progress: Float, cloudColor: Color, count: Int) {
    for (i in 0 until count) {
        val speed = 0.35f + i * 0.14f
        val rawX = ((i * 0.28f + progress * speed) % 1.45f) - 0.25f
        val cx = rawX * size.width
        val cy = size.height * (0.18f + (i % 3) * 0.20f)
        val cloudW = size.width * (0.34f + (i % 2) * 0.12f)
        val cloudH = cloudW * 0.34f

        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.68f,
            center = Offset(cx - cloudW * 0.20f, cy),
        )
        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.85f,
            center = Offset(cx + cloudW * 0.04f, cy - cloudH * 0.18f),
        )
        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.62f,
            center = Offset(cx + cloudW * 0.26f, cy + cloudH * 0.04f),
        )
        drawRoundRect(
            color = cloudColor,
            topLeft = Offset(cx - cloudW * 0.36f, cy - cloudH * 0.12f),
            size = Size(cloudW * 0.72f, cloudH * 0.62f),
            cornerRadius = CornerRadius(cloudH, cloudH),
        )
    }
}

private fun DrawScope.drawFogBands(progress: Float, t: Float) {
    for (i in 0 until 5) {
        val y = size.height * (0.18f + i * 0.16f)
        val shift = sin(t + i * 1.3f) * size.width * 0.08f
        val bandH = size.height * 0.10f
        val alpha = 0.14f + 0.06f * sin(progress * 6.28f + i)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = alpha),
                    Color.White.copy(alpha = alpha * 1.2f),
                    Color.Transparent,
                ),
            ),
            topLeft = Offset(-size.width * 0.1f + shift, y),
            size = Size(size.width * 1.2f, bandH),
            cornerRadius = CornerRadius(bandH, bandH),
        )
    }
}

private fun DrawScope.drawRainStreaks(particles: List<ParticleSeed>, progress: Float, heavy: Boolean) {
    val speedMult = if (heavy) 8f else 5f
    val streakLen = if (heavy) 28f else 18f
    val strokeW = if (heavy) 2.6f else 1.9f
    val slant = if (heavy) 10f else 6f

    particles.forEach { p ->
        val yNorm = (p.yFrac + progress * p.speed * speedMult) % 1.15f - 0.1f
        val xNorm = (p.xFrac + progress * 0.3f * p.speed) % 1.1f
        val start = Offset(xNorm * size.width, yNorm * size.height)
        val end = Offset(start.x - slant, start.y + streakLen * p.size)
        drawLine(
            color = Color(0xFFD6EEFF).copy(alpha = if (heavy) 0.58f else 0.45f),
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawRainRipples(particles: List<ParticleSeed>, progress: Float) {
    particles.forEach { p ->
        val cycle = (progress * 4f * p.speed + p.xFrac) % 1f
        val cx = p.xFrac * size.width
        val cy = size.height * (0.86f + p.yFrac * 0.10f)
        val rx = 6f + cycle * 22f
        val ry = rx * 0.32f
        val alpha = (1f - cycle) * 0.38f
        drawOval(
            color = Color(0xFFE0F4FF).copy(alpha = alpha),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.6f),
        )
    }
}

private fun DrawScope.drawSnowflakes(particles: List<ParticleSeed>, progress: Float, t: Float) {
    particles.forEach { p ->
        val yNorm = (p.yFrac + progress * p.speed * 2.2f) % 1.1f - 0.05f
        val sway = sin(t * 2f * p.speed + p.phase) * 16f
        val cx = p.xFrac * size.width + sway
        val cy = yNorm * size.height
        val radius = 2.4f + p.size * 3.8f
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = radius,
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawLightning(progress: Float) {
    val phase1 = progress * 5f % 1f
    val flashAlpha = when {
        phase1 in 0.10f..0.14f -> 0.32f
        phase1 in 0.16f..0.19f -> 0.22f
        phase1 in 0.68f..0.72f -> 0.28f
        else -> 0f
    }
    if (flashAlpha > 0f) {
        drawRect(color = Color(0xFFD8E6FF).copy(alpha = flashAlpha))
        drawStaticLightningBolt(alpha = 0.95f)
    }
}

private fun DrawScope.drawStaticLightningBolt(alpha: Float = 0.7f) {
    val x0 = size.width * 0.68f
    val y0 = size.height * 0.18f
    val path = Path().apply {
        moveTo(x0, y0)
        lineTo(x0 - size.width * 0.07f, y0 + size.height * 0.22f)
        lineTo(x0 - size.width * 0.01f, y0 + size.height * 0.22f)
        lineTo(x0 - size.width * 0.09f, y0 + size.height * 0.48f)
    }
    drawPath(
        path = path,
        color = Color(0xFFFFEE58).copy(alpha = alpha),
        style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

@Composable
fun AnimatedWeatherIcon(
    condition: WeatherConditionType,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "weather_icon")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "icon_cycle",
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = phase * 2f * PI.toFloat()
        val bobY = if (animationsEnabled) sin(t) * h * 0.04f else 0f

        when (condition) {
            WeatherConditionType.CLEAR_DAY -> {
                drawIconSun(Offset(w * 0.5f, h * 0.5f), w * 0.24f, t)
            }
            WeatherConditionType.CLEAR_NIGHT -> {
                drawIconMoon(Offset(w * 0.5f, h * 0.5f), w * 0.26f, t)
            }
            WeatherConditionType.PARTLY_CLOUDY_DAY -> {
                drawIconSun(Offset(w * 0.64f, h * 0.36f), w * 0.17f, t)
                drawIconCloud(Offset(w * 0.46f, h * 0.58f + bobY), w * 0.62f, Color.White)
            }
            WeatherConditionType.PARTLY_CLOUDY_NIGHT -> {
                drawIconMoon(Offset(w * 0.64f, h * 0.36f), w * 0.17f, t)
                drawIconCloud(Offset(w * 0.46f, h * 0.58f + bobY), w * 0.62f, Color(0xFFE3ECFF))
            }
            WeatherConditionType.OVERCAST -> {
                drawIconCloud(Offset(w * 0.56f, h * 0.42f - bobY * 0.6f), w * 0.52f, Color(0xFFD5E1F2))
                drawIconCloud(Offset(w * 0.46f, h * 0.56f + bobY), w * 0.66f, Color.White)
            }
            WeatherConditionType.FOG -> {
                drawIconCloud(Offset(w * 0.5f, h * 0.42f + bobY * 0.5f), w * 0.62f, Color(0xFFE8F0FB))
                for (i in 0..2) {
                    val y = h * (0.68f + i * 0.10f)
                    val xOff = sin(t + i) * w * 0.05f
                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(w * 0.20f + xOff, y),
                        end = Offset(w * 0.80f + xOff, y),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            WeatherConditionType.DRIZZLE, WeatherConditionType.RAIN, WeatherConditionType.HEAVY_RAIN -> {
                drawIconCloud(Offset(w * 0.5f, h * 0.42f + bobY * 0.6f), w * 0.66f, Color.White)
                val drops = if (condition == WeatherConditionType.HEAVY_RAIN) 4 else 3
                for (i in 0 until drops) {
                    val dropProgress = (phase * 2f + i * 0.33f) % 1f
                    val dx = w * (0.28f + i * (0.44f / (drops - 1).coerceAtLeast(1)))
                    val dy = h * (0.60f + dropProgress * 0.24f)
                    drawLine(
                        color = Color(0xFF8CD3FF).copy(alpha = 1f - dropProgress * 0.4f),
                        start = Offset(dx, dy),
                        end = Offset(dx - w * 0.04f, dy + h * 0.12f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            WeatherConditionType.SNOW -> {
                drawIconCloud(Offset(w * 0.5f, h * 0.42f + bobY * 0.6f), w * 0.66f, Color.White)
                for (i in 0..2) {
                    val snowProg = (phase + i * 0.33f) % 1f
                    val sx = w * (0.30f + i * 0.20f) + sin(t + i * 2f) * w * 0.04f
                    val sy = h * (0.64f + snowProg * 0.24f)
                    drawCircle(
                        color = Color(0xFFEAF6FF).copy(alpha = 1f - snowProg * 0.3f),
                        radius = w * 0.055f,
                        center = Offset(sx, sy),
                    )
                }
            }
            WeatherConditionType.THUNDERSTORM -> {
                drawIconCloud(Offset(w * 0.5f, h * 0.40f + bobY * 0.5f), w * 0.66f, Color(0xFFE5ECFA))
                val flashAlpha = if (!animationsEnabled || sin(t * 2f) > -0.3f) 1f else 0.35f
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.54f)
                    lineTo(w * 0.42f, h * 0.72f)
                    lineTo(w * 0.52f, h * 0.72f)
                    lineTo(w * 0.44f, h * 0.90f)
                }
                drawPath(
                    path = bolt,
                    color = Color(0xFFFFD54F).copy(alpha = flashAlpha),
                    style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

private fun DrawScope.drawIconSun(center: Offset, radius: Float, t: Float) {
    rotate(degrees = (t * 180f / PI.toFloat()) * 0.4f, pivot = center) {
        for (i in 0 until 8) {
            val a = i * (2f * PI.toFloat() / 8f)
            val r1 = radius * 1.30f
            val r2 = radius * 1.72f
            drawLine(
                color = Color(0xFFFFD54F),
                start = Offset(center.x + cos(a) * r1, center.y + sin(a) * r1),
                end = Offset(center.x + cos(a) * r2, center.y + sin(a) * r2),
                strokeWidth = radius * 0.24f,
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF176), Color(0xFFFFB300)),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawIconMoon(center: Offset, radius: Float, t: Float) {
    val twinkle = 0.6f + 0.4f * sin(t * 2f)
    drawCircle(
        color = Color(0xFFFFF59D).copy(alpha = twinkle),
        radius = radius * 0.16f,
        center = Offset(center.x + radius * 0.9f, center.y - radius * 0.8f),
    )
    drawCircle(
        color = Color(0xFFFFE082),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawIconCloud(center: Offset, width: Float, color: Color) {
    val h = width * 0.56f
    drawCircle(color = color, radius = h * 0.34f, center = Offset(center.x - width * 0.22f, center.y + h * 0.06f))
    drawCircle(color = color, radius = h * 0.46f, center = Offset(center.x - width * 0.02f, center.y - h * 0.12f))
    drawCircle(color = color, radius = h * 0.32f, center = Offset(center.x + width * 0.22f, center.y + h * 0.06f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - width * 0.36f, center.y - h * 0.05f),
        size = Size(width * 0.72f, h * 0.45f),
        cornerRadius = CornerRadius(h, h),
    )
}
