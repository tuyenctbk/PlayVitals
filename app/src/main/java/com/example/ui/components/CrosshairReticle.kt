package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CrosshairColorPreset
import com.example.data.model.CrosshairStyle
import com.example.data.model.HudSettings
import com.example.ui.theme.AdaptiveCyan
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.HighDensityCard
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.TelemetryMonoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.tvFocusHighlight
import kotlin.math.roundToInt

/**
 * Crisp FPS reticle drawn purely on Compose Canvas so it scales cleanly across
 * densities and renders with a subtle dark backing stroke for visibility over
 * bright game skies or muzzle flashes.
 */
@Composable
fun CrosshairReticle(
    style: CrosshairStyle,
    colorHex: Long,
    sizeDp: Float,
    opacity: Float,
    thicknessDp: Float,
    modifier: Modifier = Modifier
) {
    val safeSize = sizeDp.coerceIn(14f, 52f)
    val safeOpacity = opacity.coerceIn(0.25f, 1.0f)
    val safeThickness = thicknessDp.coerceIn(1.0f, 4.5f)
    val reticleColor = Color(colorHex).copy(alpha = safeOpacity)
    val outlineColor = Color.Black.copy(alpha = (safeOpacity * 0.55f).coerceIn(0f, 0.7f))

    val reticleDesc = stringResource(R.string.crosshair_reticle_cd)
    Canvas(
        modifier = modifier
            .size((safeSize + 12f).dp)
            .semantics {
                contentDescription = reticleDesc
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (safeSize.dp.toPx()) / 2f
        val strokePx = safeThickness.dp.toPx()
        val outlinePx = strokePx + 1.4.dp.toPx()

        when (style) {
            CrosshairStyle.DOT -> {
                val dotRadius = (radius * 0.24f).coerceAtLeast(strokePx * 0.85f)
                drawCircle(color = outlineColor, radius = dotRadius + 1.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = reticleColor, radius = dotRadius, center = Offset(cx, cy))
            }

            CrosshairStyle.CROSS -> {
                val gap = (radius * 0.28f).coerceAtLeast(2.5.dp.toPx())
                // Dark backing outline
                drawLine(outlineColor, Offset(cx - radius, cy), Offset(cx - gap, cy), outlinePx, StrokeCap.Round)
                drawLine(outlineColor, Offset(cx + gap, cy), Offset(cx + radius, cy), outlinePx, StrokeCap.Round)
                drawLine(outlineColor, Offset(cx, cy - radius), Offset(cx, cy - gap), outlinePx, StrokeCap.Round)
                drawLine(outlineColor, Offset(cx, cy + gap), Offset(cx, cy + radius), outlinePx, StrokeCap.Round)
                // Crisp reticle lines
                drawLine(reticleColor, Offset(cx - radius, cy), Offset(cx - gap, cy), strokePx, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx + gap, cy), Offset(cx + radius, cy), strokePx, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx, cy - radius), Offset(cx, cy - gap), strokePx, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx, cy + gap), Offset(cx, cy + radius), strokePx, StrokeCap.Round)
                // Micro center dot
                drawCircle(color = reticleColor, radius = (strokePx * 0.65f).coerceAtLeast(1.3.dp.toPx()), center = Offset(cx, cy))
            }

            CrosshairStyle.CIRCLE_DOT -> {
                val ringRadius = radius * 0.82f
                drawCircle(
                    color = outlineColor,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = outlinePx)
                )
                drawCircle(
                    color = reticleColor,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokePx)
                )
                val tickLen = radius * 0.28f
                val innerR = ringRadius - tickLen * 0.4f
                val outerR = ringRadius + tickLen * 0.6f
                drawLine(reticleColor, Offset(cx - outerR, cy), Offset(cx - innerR, cy), strokePx * 0.9f, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx + innerR, cy), Offset(cx + outerR, cy), strokePx * 0.9f, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx, cy - outerR), Offset(cx, cy - innerR), strokePx * 0.9f, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx, cy + innerR), Offset(cx, cy + outerR), strokePx * 0.9f, StrokeCap.Round)
                val dotRadius = (strokePx * 0.9f).coerceAtLeast(2.dp.toPx())
                drawCircle(color = outlineColor, radius = dotRadius + 0.8.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = reticleColor, radius = dotRadius, center = Offset(cx, cy))
            }

            CrosshairStyle.CHEVRON -> {
                val wingX = radius * 0.72f
                val wingY = radius * 0.58f
                val apexY = cy - radius * 0.14f
                val path = Path().apply {
                    moveTo(cx - wingX, apexY + wingY)
                    lineTo(cx, apexY)
                    lineTo(cx + wingX, apexY + wingY)
                }
                drawPath(
                    path = path,
                    color = outlineColor,
                    style = Stroke(width = outlinePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = reticleColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Lower range tick
                drawLine(
                    color = outlineColor,
                    start = Offset(cx, cy + radius * 0.36f),
                    end = Offset(cx, cy + radius * 0.85f),
                    strokeWidth = outlinePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(cx, cy + radius * 0.36f),
                    end = Offset(cx, cy + radius * 0.85f),
                    strokeWidth = strokePx * 0.9f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun CrosshairSettingsSection(
    hudSettings: HudSettings,
    onUpdate: ((HudSettings) -> HudSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = Color(hudSettings.crosshairColorHex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HighDensityCard)
            .border(
                1.dp,
                if (hudSettings.isCrosshairEnabled) activeAccent.copy(alpha = 0.45f) else DarkBorder,
                RoundedCornerShape(14.dp)
            )
            .padding(14.dp)
            .testTag("crosshair_settings_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(activeAccent.copy(alpha = 0.14f))
                            .border(1.dp, activeAccent.copy(alpha = 0.4f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.crosshair_section_title),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = stringResource(R.string.crosshair_section_desc),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
                Switch(
                    checked = hudSettings.isCrosshairEnabled,
                    onCheckedChange = { enabled ->
                        onUpdate { it.copy(isCrosshairEnabled = enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF003816),
                        checkedTrackColor = NeonGreen,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DarkSurfaceElevated
                    ),
                    modifier = Modifier.testTag("crosshair_enable_switch")
                )
            }

            // Live Reticle Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1E293B), Color(0xFF0B111A))
                        )
                    )
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Tactical grid lines for realistic contrast preview
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = Color.White.copy(alpha = 0.06f)
                    val step = 20.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                }

                CrosshairReticle(
                    style = hudSettings.crosshairStyle,
                    colorHex = hudSettings.crosshairColorHex,
                    sizeDp = hudSettings.crosshairSizeDp,
                    opacity = if (hudSettings.isCrosshairEnabled) hudSettings.crosshairOpacity else 0.35f,
                    thicknessDp = hudSettings.crosshairThicknessDp
                )

                Text(
                    text = stringResource(
                        if (hudSettings.isCrosshairEnabled) R.string.crosshair_preview_live
                        else R.string.crosshair_preview_off
                    ),
                    color = if (hudSettings.isCrosshairEnabled) activeAccent else TextTertiary,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            AnimatedVisibility(
                visible = hudSettings.isCrosshairEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Reticle Style Selector
                    Text(
                        text = stringResource(R.string.crosshair_style_label),
                        color = TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CrosshairStyle.entries.forEach { style ->
                            val selected = hudSettings.crosshairStyle == style
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) activeAccent.copy(alpha = 0.16f) else DarkSurface
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) activeAccent else DarkBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                    .clickable { onUpdate { it.copy(crosshairStyle = style) } }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("crosshair_style_${style.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(style.displayNameRes),
                                    color = if (selected) activeAccent else TextPrimary,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Color Presets
                    Text(
                        text = stringResource(R.string.crosshair_color_label),
                        color = TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CrosshairColorPreset.entries.forEach { preset ->
                            val selected = hudSettings.crosshairColorHex == preset.colorHex
                            val swatchLabel = stringResource(preset.labelRes)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(preset.color)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) TextPrimary else DarkBorder,
                                        shape = CircleShape
                                    )
                                    .tvFocusHighlight(shape = CircleShape)
                                    .clickable { onUpdate { it.copy(crosshairColorHex = preset.colorHex) } }
                                    .semantics { contentDescription = swatchLabel }
                                    .testTag("crosshair_color_${preset.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (preset == CrosshairColorPreset.WHITE || preset == CrosshairColorPreset.AMBER || preset == CrosshairColorPreset.NEON_GREEN || preset == CrosshairColorPreset.CYAN) {
                                            Color(0xFF0A0F16)
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                    // Size Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.crosshair_size_label),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.crosshair_dp_fmt, hudSettings.crosshairSizeDp.roundToInt()),
                            color = AdaptiveCyan,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = hudSettings.crosshairSizeDp,
                        onValueChange = { onUpdate { s -> s.copy(crosshairSizeDp = it.roundToInt().toFloat()) } },
                        valueRange = 16f..48f,
                        steps = 15,
                        colors = SliderDefaults.colors(
                            thumbColor = activeAccent,
                            activeTrackColor = activeAccent,
                            inactiveTrackColor = DarkSurfaceElevated
                        ),
                        modifier = Modifier.testTag("crosshair_size_slider")
                    )

                    // Opacity Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.crosshair_opacity_label),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${(hudSettings.crosshairOpacity * 100).roundToInt()}%",
                            color = AdaptiveCyan,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = hudSettings.crosshairOpacity,
                        onValueChange = {
                            val snapped = (it * 20f).roundToInt() / 20f
                            onUpdate { s -> s.copy(crosshairOpacity = snapped.coerceIn(0.3f, 1.0f)) }
                        },
                        valueRange = 0.3f..1.0f,
                        steps = 13,
                        colors = SliderDefaults.colors(
                            thumbColor = activeAccent,
                            activeTrackColor = activeAccent,
                            inactiveTrackColor = DarkSurfaceElevated
                        ),
                        modifier = Modifier.testTag("crosshair_opacity_slider")
                    )

                    // Thickness Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.crosshair_thickness_label),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.crosshair_thickness_fmt, String.format(java.util.Locale.US, "%.1f", hudSettings.crosshairThicknessDp)),
                            color = AdaptiveCyan,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = hudSettings.crosshairThicknessDp,
                        onValueChange = {
                            val snapped = (it * 2f).roundToInt() / 2f
                            onUpdate { s -> s.copy(crosshairThicknessDp = snapped.coerceIn(1.0f, 4.0f)) }
                        },
                        valueRange = 1.0f..4.0f,
                        steps = 5,
                        colors = SliderDefaults.colors(
                            thumbColor = activeAccent,
                            activeTrackColor = activeAccent,
                            inactiveTrackColor = DarkSurfaceElevated
                        ),
                        modifier = Modifier.testTag("crosshair_thickness_slider")
                    )
                }
            }
        }
    }
}

@Composable
fun GameCrosshairOverrideCard(
    globalHud: HudSettings,
    override: com.example.system.GameCrosshairOverride?,
    onUpdateOverride: (com.example.system.GameCrosshairOverride?) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = com.example.system.GameCrosshairOverrides.resolve(globalHud, override)
    val accent = Color(resolved.crosshairColorHex)
    val hasCustom = override?.hasAnyOverride == true

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HighDensityCard)
            .border(
                1.dp,
                if (hasCustom) accent.copy(alpha = 0.45f) else DarkBorder,
                RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
            .testTag("game_crosshair_override_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E1622))
                            .border(1.dp, DarkBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        CrosshairReticle(
                            style = resolved.crosshairStyle,
                            colorHex = resolved.crosshairColorHex,
                            sizeDp = 22f,
                            opacity = if (resolved.isCrosshairEnabled) resolved.crosshairOpacity else 0.25f,
                            thicknessDp = resolved.crosshairThicknessDp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.game_crosshair_title),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = stringResource(
                                if (hasCustom) R.string.game_crosshair_custom_active
                                else R.string.game_crosshair_using_global
                            ),
                            color = if (hasCustom) accent else TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                if (hasCustom) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkSurfaceElevated)
                            .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            .clickable { onUpdateOverride(null) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("game_crosshair_reset_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.game_crosshair_reset),
                            color = TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Override Mode Row: Global / Force On / Force Off
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options: List<Pair<Boolean?, Int>> = listOf(
                    null to R.string.game_crosshair_mode_global,
                    true to R.string.game_crosshair_mode_on,
                    false to R.string.game_crosshair_mode_off
                )
                options.forEach { (value, labelRes) ->
                    val isSelected = override?.enabled == value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.16f) else DarkSurface)
                            .border(1.dp, if (isSelected) accent else DarkBorder, RoundedCornerShape(10.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .clickable {
                                val next = (override ?: com.example.system.GameCrosshairOverride()).copy(enabled = value)
                                onUpdateOverride(next.takeIf { it.hasAnyOverride })
                            }
                            .padding(vertical = 8.dp)
                            .testTag("game_crosshair_mode_${value?.toString() ?: "global"}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (isSelected) accent else TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Style Override Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CrosshairStyle.entries.forEach { style ->
                    val selected = override?.style == style
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) accent.copy(alpha = 0.16f) else DarkSurface)
                            .border(1.dp, if (selected) accent else DarkBorder, RoundedCornerShape(9.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(9.dp))
                            .clickable {
                                val base = override ?: com.example.system.GameCrosshairOverride()
                                val next = base.copy(style = if (selected) null else style)
                                onUpdateOverride(next.takeIf { it.hasAnyOverride })
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("game_crosshair_style_${style.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(style.displayNameRes),
                            color = if (selected) accent else TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Color Swatch Overrides
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CrosshairColorPreset.entries.forEach { preset ->
                    val selected = override?.colorHex == preset.colorHex
                    val label = stringResource(preset.labelRes)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(preset.color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) TextPrimary else DarkBorder,
                                shape = CircleShape
                            )
                            .tvFocusHighlight(shape = CircleShape)
                            .clickable {
                                val base = override ?: com.example.system.GameCrosshairOverride()
                                val next = base.copy(colorHex = if (selected) null else preset.colorHex)
                                onUpdateOverride(next.takeIf { it.hasAnyOverride })
                            }
                            .semantics { contentDescription = label }
                            .testTag("game_crosshair_color_${preset.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (preset == CrosshairColorPreset.RED) Color.White else Color(0xFF0A0F16),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
