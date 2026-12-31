package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.ExperimentalComposeUiApi
import com.example.R
import com.example.system.TouchHardwareAnalyzer
import com.example.system.TouchSampleSnapshot
import com.example.system.TouchTier
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TouchDiagnosticsCard(
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf(TouchSampleSnapshot()) }
    var isTouching by remember { mutableStateOf(false) }

    val recentIntervals = remember { ArrayDeque<Long>(60) }
    val sampledPositions = remember { ArrayList<Offset>(200) }
    var lastSampleUptime = remember { 0L }
    var runningPeakHz by remember { mutableStateOf(0) }
    var padWidthPx by remember { mutableStateOf(0f) }
    var padHeightPx by remember { mutableStateOf(0f) }
    val density = LocalDensity.current.density

    fun resetTester() {
        recentIntervals.clear()
        sampledPositions.clear()
        lastSampleUptime = 0L
        runningPeakHz = 0
        snapshot = TouchSampleSnapshot()
        isTouching = false
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DarkSurface)
            .border(1.dp, DarkBorder, RoundedCornerShape(14.dp))
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("touch_lab_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AdaptiveCyan.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = AdaptiveCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.touch_lab_title),
                            color = AdaptiveCyan,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.touch_lab_subtitle),
                            color = TextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (snapshot.peakHz > 0) {
                        val tierBadgeColor = when (snapshot.tier) {
                            TouchTier.ESPORTS_240HZ_PLUS -> NeonGreen
                            TouchTier.SMOOTH_120HZ -> AdaptiveCyan
                            TouchTier.STANDARD_60HZ -> WarningAmber
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(tierBadgeColor.copy(alpha = 0.16f))
                                .border(1.dp, tierBadgeColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.touch_lab_hz_fmt, snapshot.peakHz),
                                color = tierBadgeColor,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("touch_lab_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.touch_lab_open_cd),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    // Metric Summary Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TouchMetricChip(
                            label = stringResource(R.string.touch_lab_live_hz),
                            value = if (snapshot.liveHz > 0) stringResource(R.string.touch_lab_hz_fmt, snapshot.liveHz) else stringResource(R.string.val_unavailable),
                            accentColor = if (snapshot.liveHz > 0) NeonGreen else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        TouchMetricChip(
                            label = stringResource(R.string.touch_lab_peak_hz),
                            value = if (snapshot.peakHz > 0) stringResource(R.string.touch_lab_hz_fmt, snapshot.peakHz) else stringResource(R.string.val_unavailable),
                            accentColor = if (snapshot.peakHz > 0) AdaptiveCyan else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        TouchMetricChip(
                            label = stringResource(R.string.touch_lab_interval_ms),
                            value = if (snapshot.avgIntervalMs > 0f) stringResource(R.string.touch_lab_ms_fmt, String.format(Locale.getDefault(), "%.1f", snapshot.avgIntervalMs)) else stringResource(R.string.val_unavailable),
                            accentColor = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TouchMetricChip(
                            label = stringResource(R.string.touch_lab_deadzone),
                            value = if (snapshot.totalSamples > 5) stringResource(R.string.touch_lab_dp_fmt, String.format(Locale.getDefault(), "%.1f", snapshot.minEdgeMarginDp)) else stringResource(R.string.val_unavailable),
                            accentColor = if (snapshot.edgeReachPercent >= 75) NeonGreen else WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tier Label & Sample Counter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tierLabel = when (snapshot.tier) {
                            TouchTier.ESPORTS_240HZ_PLUS -> stringResource(R.string.touch_lab_tier_esports)
                            TouchTier.SMOOTH_120HZ -> stringResource(R.string.touch_lab_tier_smooth)
                            TouchTier.STANDARD_60HZ -> stringResource(R.string.touch_lab_tier_standard)
                        }
                        Text(
                            text = tierLabel,
                            color = when (snapshot.tier) {
                                TouchTier.ESPORTS_240HZ_PLUS -> NeonGreen
                                TouchTier.SMOOTH_120HZ -> AdaptiveCyan
                                TouchTier.STANDARD_60HZ -> TextSecondary
                            },
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(
                                R.string.touch_lab_edge_reach_fmt,
                                snapshot.edgeReachPercent,
                                snapshot.totalSamples
                            ),
                            color = TextTertiary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Interactive Sampling Touchpad
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkCanvas)
                            .border(
                                width = if (isTouching) 1.5.dp else 1.dp,
                                color = if (isTouching) NeonGreen else DarkBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .testTag("touch_lab_pad")
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        padWidthPx = size.width.toFloat()
                                        padHeightPx = size.height.toFloat()

                                        when (event.type) {
                                            PointerEventType.Press, PointerEventType.Move -> {
                                                isTouching = true
                                                val change = event.changes.firstOrNull() ?: continue
                                                change.consume()

                                                // Extract sub-frame historical points on high-polling digitizers
                                                val subPoints = change.historical.map { it.uptimeMillis to it.position } +
                                                    listOf(change.uptimeMillis to change.position)

                                                for ((uptime, pos) in subPoints) {
                                                    if (lastSampleUptime > 0L) {
                                                        val delta = uptime - lastSampleUptime
                                                        if (delta in 1L..120L) {
                                                            if (recentIntervals.size >= 50) recentIntervals.removeFirst()
                                                            recentIntervals.addLast(delta)
                                                        }
                                                    }
                                                    lastSampleUptime = uptime

                                                    if (sampledPositions.size >= 150) sampledPositions.removeAt(0)
                                                    sampledPositions.add(pos)
                                                }

                                                val liveHz = TouchHardwareAnalyzer.computeIntervalHz(recentIntervals.toList())
                                                runningPeakHz = maxOf(runningPeakHz, liveHz)
                                                val avgInterval = if (recentIntervals.isNotEmpty()) recentIntervals.average().toFloat() else 0f
                                                val (reachPct, marginDp) = TouchHardwareAnalyzer.computeEdgeDeadzone(
                                                    positions = sampledPositions,
                                                    widthPx = padWidthPx,
                                                    heightPx = padHeightPx,
                                                    density = density
                                                )

                                                snapshot = TouchSampleSnapshot(
                                                    liveHz = liveHz,
                                                    peakHz = runningPeakHz,
                                                    avgIntervalMs = ((avgInterval * 10f).roundToInt() / 10f),
                                                    edgeReachPercent = reachPct,
                                                    minEdgeMarginDp = marginDp,
                                                    totalSamples = snapshot.totalSamples + subPoints.size,
                                                    tier = TouchHardwareAnalyzer.classifyTier(runningPeakHz),
                                                    recentPoints = sampledPositions.takeLast(30)
                                                )
                                            }
                                            PointerEventType.Release -> {
                                                isTouching = false
                                                lastSampleUptime = 0L
                                                snapshot = snapshot.copy(liveHz = 0)
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Trail Canvas
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val pts = snapshot.recentPoints
                            if (pts.size >= 2) {
                                val path = Path()
                                path.moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    path.lineTo(pts[i].x, pts[i].y)
                                }
                                drawPath(
                                    path = path,
                                    color = NeonGreen.copy(alpha = 0.75f),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                            // Draw glowing cursor head
                            pts.lastOrNull()?.let { head ->
                                drawCircle(
                                    color = NeonGreen,
                                    radius = 6.dp.toPx(),
                                    center = head
                                )
                                drawCircle(
                                    color = NeonGreen.copy(alpha = 0.35f),
                                    radius = 12.dp.toPx(),
                                    center = head
                                )
                            }
                        }

                        if (snapshot.totalSamples == 0) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.touch_lab_pad_hint),
                                    color = TextSecondary,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else if (isTouching) {
                            Text(
                                text = stringResource(R.string.touch_lab_pad_active),
                                color = NeonGreen.copy(alpha = 0.6f),
                                fontFamily = DisplayFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Reset Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { resetTester() },
                            shape = RoundedCornerShape(8.dp),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = androidx.compose.ui.graphics.SolidColor(DarkBorder)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("touch_lab_reset_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.touch_lab_reset),
                                color = TextSecondary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TouchMetricChip(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(DarkSurfaceElevated)
            .border(1.dp, DarkBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = TextTertiary,
                fontFamily = DisplayFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                color = accentColor,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
