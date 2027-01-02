package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.LiveDeviceStats
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.ColorHighDensityBorder
import com.example.ui.theme.ColorHighDensityCanvas
import com.example.ui.theme.ColorHighDensityCard
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.TelemetryMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    liveStats: LiveDeviceStats,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val emblemScale = remember { Animatable(0.72f) }
    val emblemAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(18f) }
    val ecgProgress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_radar")
    val radarWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_wave"
    )
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emblem_ring_rotation"
    )

    LaunchedEffect(Unit) {
        launch {
            emblemAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            delay(180)
            launch { wordmarkAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
            launch { wordmarkOffsetY.animateTo(0f, tween(360, easing = FastOutSlowInEasing)) }
        }
        launch {
            delay(220)
            ecgProgress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        }
        delay(1250)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1B))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onFinished() }
            .testTag("splash_screen_root"),
        contentAlignment = Alignment.Center
    ) {
        // Ambient radial telemetry glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val maxGlowRadius = size.minDimension * 0.65f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.18f),
                        NeonGreen.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxGlowRadius
                ),
                radius = maxGlowRadius,
                center = center
            )

            // Concentric expanding radar rings
            val ringRadius1 = (size.minDimension * 0.16f) + radarWave * (size.minDimension * 0.34f)
            val ringAlpha1 = (1f - radarWave).coerceIn(0f, 1f) * 0.38f
            drawCircle(
                color = NeonCyan.copy(alpha = ringAlpha1),
                radius = ringRadius1,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            val secondaryPhase = (radarWave + 0.5f) % 1f
            val ringRadius2 = (size.minDimension * 0.16f) + secondaryPhase * (size.minDimension * 0.34f)
            val ringAlpha2 = (1f - secondaryPhase).coerceIn(0f, 1f) * 0.28f
            drawCircle(
                color = NeonGreen.copy(alpha = ringAlpha2),
                radius = ringRadius2,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            // Emblem Container matching #0A0F1B icon canvas seamlessly with rotating accent sweep
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .scale(emblemScale.value)
                    .alpha(emblemAlpha.value),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    rotate(ringRotation) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.35f to NeonCyan.copy(alpha = 0.85f),
                                0.65f to NeonGreen.copy(alpha = 0.9f),
                                0.90f to Color.Transparent,
                                1.0f to Color.Transparent
                            ),
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF0A0F1B))
                        .border(
                            width = 1.6.dp,
                            brush = Brush.linearGradient(listOf(NeonCyan, AccentPurple, NeonGreen)),
                            shape = RoundedCornerShape(32.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_playvitals_icon),
                        contentDescription = stringResource(R.string.splash_logo_cd),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(RoundedCornerShape(28.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Wordmark & Telemetry Boot Readout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = wordmarkOffsetY.value.dp)
                    .alpha(wordmarkAlpha.value)
            ) {
                Text(
                    text = stringResource(R.string.brand_playvitals),
                    color = Color(0xFFF1F5F9),
                    fontFamily = DisplayFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.splash_subtitle),
                    color = NeonCyan,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Animated ECG Pulse Waveform Sweep
            Canvas(
                modifier = Modifier
                    .width(210.dp)
                    .height(34.dp)
                    .alpha(wordmarkAlpha.value)
            ) {
                val w = size.width
                val h = size.height
                val midY = h * 0.54f

                // Baseline guide
                drawLine(
                    color = ColorHighDensityBorder.copy(alpha = 0.6f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )

                val points = listOf(
                    Offset(0.00f * w, midY),
                    Offset(0.28f * w, midY),
                    Offset(0.35f * w, midY - h * 0.14f),
                    Offset(0.41f * w, midY + h * 0.12f),
                    Offset(0.47f * w, midY - h * 0.44f),
                    Offset(0.53f * w, midY + h * 0.36f),
                    Offset(0.59f * w, midY - h * 0.18f),
                    Offset(0.65f * w, midY),
                    Offset(1.00f * w, midY)
                )

                val totalSegments = points.size - 1
                val scaledProgress = ecgProgress.value * totalSegments
                val completedSegments = scaledProgress.toInt().coerceIn(0, totalSegments)
                val partialFraction = (scaledProgress - completedSegments).coerceIn(0f, 1f)

                val path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1..completedSegments) {
                        lineTo(points[i].x, points[i].y)
                    }
                    if (completedSegments < totalSegments) {
                        val start = points[completedSegments]
                        val end = points[completedSegments + 1]
                        val headX = start.x + (end.x - start.x) * partialFraction
                        val headY = start.y + (end.y - start.y) * partialFraction
                        lineTo(headX, headY)
                    }
                }

                // Soft glow stroke
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, NeonGreen)),
                    style = Stroke(
                        width = 5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    ),
                    alpha = 0.25f
                )

                // Crisp core telemetry line
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, NeonGreen)),
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Glowing leading pulse head dot
                val headPoint = if (completedSegments < totalSegments) {
                    val s = points[completedSegments]
                    val e = points[completedSegments + 1]
                    Offset(
                        s.x + (e.x - s.x) * partialFraction,
                        s.y + (e.y - s.y) * partialFraction
                    )
                } else {
                    points.last()
                }
                drawCircle(
                    color = NeonGreen.copy(alpha = 0.35f),
                    radius = 6.dp.toPx(),
                    center = headPoint
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5.dp.toPx(),
                    center = headPoint
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Hardware Boot Pill
            val refreshLabel = if (liveStats.screenRefreshRateHz > 0) {
                stringResource(R.string.unit_hz_compact_fmt, liveStats.screenRefreshRateHz)
            } else {
                stringResource(R.string.val_unavailable)
            }
            val coresLabel = if (liveStats.cpuCores > 0) {
                stringResource(R.string.splash_cores_fmt, liveStats.cpuCores)
            } else {
                stringResource(R.string.splash_ready)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .alpha(wordmarkAlpha.value)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ColorHighDensityCard)
                    .border(1.dp, ColorHighDensityBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NeonGreen)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        R.string.splash_boot_pill_fmt,
                        coresLabel,
                        refreshLabel,
                        stringResource(R.string.splash_online)
                    ),
                    color = Color(0xFF94A3B8),
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}
