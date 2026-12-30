package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameProfilePreset
import com.example.data.model.HudSettings
import com.example.data.model.HudVisualStyle
import com.example.ui.theme.*
import com.example.viewmodel.GameModeState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameProfilePresetCard(
    game: GameItem,
    globalHud: HudSettings,
    globalGameMode: GameModeState,
    onSelectPreset: (GameProfilePreset) -> Unit,
    onUpdateCustomProfile: (
        customHudStyle: String?,
        hudStartMinimized: Boolean,
        clearRamOnLaunch: Boolean?,
        dndOnLaunch: Boolean?,
        keepScreenAwake: Boolean?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePreset = game.resolvedPreset
    val resolved = game.resolveProfile(
        globalHud = globalHud,
        globalGameModeEnabled = globalGameMode.isGameModeEnabled,
        globalClearRam = globalGameMode.clearMemoryEnabled,
        globalDnd = globalGameMode.doNotDisturbEnabled,
        globalKeepAwake = globalGameMode.keepScreenAwakeEnabled
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(
            1.dp,
            if (activePreset != GameProfilePreset.GLOBAL_DEFAULT) {
                AdaptiveCyan.copy(alpha = 0.5f)
            } else {
                DarkBorder
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = AdaptiveCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.game_profile_presets_title),
                        color = AdaptiveCyan,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(resolved.effectiveHudSettings.visualStyle.primaryColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(activePreset.displayNameRes),
                        color = resolved.effectiveHudSettings.visualStyle.primaryColor,
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(activePreset.descRes),
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Preset selector chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GameProfilePreset.entries.forEach { preset ->
                    val isSelected = activePreset == preset
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) AdaptiveCyan else DarkBorder,
                        label = "preset_border"
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) AdaptiveCyan.copy(alpha = 0.16f) else DarkSurfaceElevated,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectPreset(preset) }
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("preset_chip_${preset.name.lowercase()}")
                    ) {
                        Text(
                            text = stringResource(preset.displayNameRes),
                            color = if (isSelected) AdaptiveCyan else TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Effective Launch Behavior Summary Strip
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProfileEffectPill(
                    icon = Icons.Default.Layers,
                    label = stringResource(resolved.effectiveHudSettings.visualStyle.displayNameRes),
                    accent = resolved.effectiveHudSettings.visualStyle.primaryColor,
                    active = true
                )
                ProfileEffectPill(
                    icon = Icons.Default.Bolt,
                    label = stringResource(R.string.preset_effect_ram),
                    accent = AdaptivePositive,
                    active = resolved.clearRamOnLaunch
                )
                ProfileEffectPill(
                    icon = Icons.Default.DoNotDisturbOn,
                    label = stringResource(R.string.preset_effect_dnd),
                    accent = AccentLavender,
                    active = resolved.enableDndOnLaunch
                )
                ProfileEffectPill(
                    icon = Icons.Default.LightMode,
                    label = stringResource(R.string.preset_effect_awake),
                    accent = WarningAmber,
                    active = resolved.keepScreenAwake
                )
                if (resolved.effectiveHudSettings.isAutoRefreshRateLimiterEnabled) {
                    ProfileEffectPill(
                        icon = Icons.Default.BatteryChargingFull,
                        label = stringResource(R.string.preset_effect_eco),
                        accent = AdaptiveCyan,
                        active = true
                    )
                }
            }

            // Custom Per-Game Overrides Panel
            AnimatedVisibility(
                visible = activePreset == GameProfilePreset.CUSTOM,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.custom_hud_style_label),
                        color = TextSecondary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Inherit Global option
                        val isGlobalStyle = game.customHudStyle == null
                        StyleChoiceChip(
                            label = stringResource(R.string.override_global),
                            dotColor = globalHud.visualStyle.primaryColor,
                            selected = isGlobalStyle,
                            onClick = {
                                onUpdateCustomProfile(
                                    null,
                                    game.hudStartMinimized,
                                    game.clearRamOnLaunch,
                                    game.dndOnLaunch,
                                    game.keepScreenAwake
                                )
                            }
                        )
                        HudVisualStyle.entries.forEach { style ->
                            StyleChoiceChip(
                                label = stringResource(style.displayNameRes),
                                dotColor = style.primaryColor,
                                selected = game.customHudStyle == style.name,
                                onClick = {
                                    onUpdateCustomProfile(
                                        style.name,
                                        game.hudStartMinimized,
                                        game.clearRamOnLaunch,
                                        game.dndOnLaunch,
                                        game.keepScreenAwake
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Start HUD Minimized toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSurfaceElevated)
                            .clickable {
                                onUpdateCustomProfile(
                                    game.customHudStyle,
                                    !game.hudStartMinimized,
                                    game.clearRamOnLaunch,
                                    game.dndOnLaunch,
                                    game.keepScreenAwake
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stringResource(R.string.custom_start_minimized),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.custom_start_minimized_desc),
                                color = TextTertiary,
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = game.hudStartMinimized,
                            onCheckedChange = { checked ->
                                onUpdateCustomProfile(
                                    game.customHudStyle,
                                    checked,
                                    game.clearRamOnLaunch,
                                    game.dndOnLaunch,
                                    game.keepScreenAwake
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeonGreen,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = DarkCanvas
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TriStateOverrideRow(
                        label = stringResource(R.string.custom_ram_boost_label),
                        value = game.clearRamOnLaunch,
                        onChange = { next ->
                            onUpdateCustomProfile(
                                game.customHudStyle,
                                game.hudStartMinimized,
                                next,
                                game.dndOnLaunch,
                                game.keepScreenAwake
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TriStateOverrideRow(
                        label = stringResource(R.string.custom_dnd_label),
                        value = game.dndOnLaunch,
                        onChange = { next ->
                            onUpdateCustomProfile(
                                game.customHudStyle,
                                game.hudStartMinimized,
                                game.clearRamOnLaunch,
                                next,
                                game.keepScreenAwake
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TriStateOverrideRow(
                        label = stringResource(R.string.custom_keep_awake_label),
                        value = game.keepScreenAwake,
                        onChange = { next ->
                            onUpdateCustomProfile(
                                game.customHudStyle,
                                game.hudStartMinimized,
                                game.clearRamOnLaunch,
                                game.dndOnLaunch,
                                next
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileEffectPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    active: Boolean
) {
    val tint = if (active) accent else TextTertiary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) accent.copy(alpha = 0.12f) else DarkSurfaceElevated)
            .border(
                0.75.dp,
                if (active) accent.copy(alpha = 0.4f) else DarkBorder,
                RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StyleChoiceChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) dotColor.copy(alpha = 0.16f) else DarkSurfaceElevated)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) dotColor else DarkBorder,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) TextPrimary else TextSecondary,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun TriStateOverrideRow(
    label: String,
    value: Boolean?,
    onChange: (Boolean?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DarkSurfaceElevated)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TriStateOptionChip(
                text = stringResource(R.string.override_global),
                selected = value == null,
                accent = AdaptiveCyan,
                onClick = { onChange(null) }
            )
            TriStateOptionChip(
                text = stringResource(R.string.status_on),
                selected = value == true,
                accent = AdaptivePositive,
                onClick = { onChange(true) }
            )
            TriStateOptionChip(
                text = stringResource(R.string.status_off),
                selected = value == false,
                accent = WarningAmber,
                onClick = { onChange(false) }
            )
        }
    }
}

@Composable
private fun TriStateOptionChip(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else DarkCanvas)
            .border(1.dp, if (selected) accent else DarkBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) accent else TextTertiary,
            fontFamily = DisplayFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
