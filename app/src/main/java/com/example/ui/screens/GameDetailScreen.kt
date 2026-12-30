package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.system.LiveDeviceStats
import com.example.ui.components.GameCrosshairOverrideCard
import com.example.ui.components.GameIconBadge
import com.example.ui.components.GameProfilePresetCard
import com.example.ui.theme.*
import com.example.viewmodel.PlayVitalsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameDetailScreen(
    viewModel: PlayVitalsViewModel,
    game: GameItem,
    liveStats: LiveDeviceStats,
    allSessions: List<GameSession>,
    modifier: Modifier = Modifier
) {
    val gameSessions = remember(allSessions, game.packageName) {
        allSessions.filter { it.packageName == game.packageName }
    }
    val globalHudSettings by viewModel.hudSettings.collectAsStateWithLifecycle()
    val globalGameModeState by viewModel.gameModeState.collectAsStateWithLifecycle()
    val gameCrosshairOverrides by viewModel.gameCrosshairOverrides.collectAsStateWithLifecycle()

    val totalMinutes = (game.totalPlaytimeMillis / 60000L).coerceAtLeast(0)
    val displayPlayed = if (totalMinutes >= 60) {
        stringResource(R.string.unit_hours_minutes_fmt, (totalMinutes / 60).toInt(), (totalMinutes % 60).toInt())
    } else {
        stringResource(R.string.unit_minutes_fmt, totalMinutes.toInt())
    }
    val effectiveRefreshHz = liveStats.screenRefreshRateHz.takeIf { it > 0 } ?: game.screenRefreshRate
    val scrollState = rememberScrollState()

    var customTagInput by remember { mutableStateOf("") }
    val suggestedTagIds = remember {
        listOf(
            R.string.tag_competitive,
            R.string.tag_relaxing,
            R.string.tag_offline,
            R.string.tag_singleplayer,
            R.string.tag_multiplayer,
            R.string.tag_fps,
            R.string.tag_rpg
        )
    }

    val identityAndControls: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Game Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(DarkSurface, DarkSurfaceElevated)
                        )
                    )
                    .border(1.dp, DarkBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GameIconBadge(
                        presetIndex = game.iconPresetIndex,
                        title = game.displayName,
                        packageName = game.packageName,
                        size = 60.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.displayName,
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AdaptivePositive.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.game_detail_stats_fmt,
                                        displayPlayed,
                                        game.sessionCount.coerceAtLeast(gameSessions.size)
                                    ),
                                    color = AdaptivePositive,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = game.packageName,
                            color = TextTertiary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Primary PLAY Button
            Button(
                onClick = { viewModel.launchGame(game) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .bounceClickScale()
                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    .testTag("play_game_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = Color(0xFF003816)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.play_btn),
                    fontFamily = DisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }

            // Per-Game HUD Toggle Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkSurface,
                border = BorderStroke(
                    1.dp,
                    if (game.isHudEnabled) AdaptivePositive.copy(alpha = 0.45f) else DarkBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .tvFocusHighlight(shape = RoundedCornerShape(16.dp))
                    .clickable { viewModel.toggleGameHud(game, !game.isHudEnabled) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (game.isHudEnabled) AdaptivePositive.copy(alpha = 0.14f) else DarkSurfaceElevated
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = if (game.isHudEnabled) AdaptivePositive else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.show_hud_while_playing),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = stringResource(R.string.hud_desc),
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Switch(
                        checked = game.isHudEnabled,
                        onCheckedChange = { viewModel.toggleGameHud(game, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NeonGreen,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = DarkSurfaceElevated
                        ),
                        modifier = Modifier.testTag("hud_toggle_switch")
                    )
                }
            }

            // Per-Game HUD & Game Mode Preset Card
            GameProfilePresetCard(
                game = game,
                globalHud = globalHudSettings,
                globalGameMode = globalGameModeState,
                onSelectPreset = { preset -> viewModel.updateGameProfilePreset(game, preset) },
                onUpdateCustomProfile = { customStyle, startMinimized, clearRam, dnd, keepAwake ->
                    viewModel.updateGameCustomProfile(
                        game = game,
                        customHudStyle = customStyle,
                        hudStartMinimized = startMinimized,
                        clearRamOnLaunch = clearRam,
                        dndOnLaunch = dnd,
                        keepScreenAwake = keepAwake
                    )
                }
            )

            // Per-Game Crosshair Style & Color Override Card
            GameCrosshairOverrideCard(
                globalHud = globalHudSettings,
                override = gameCrosshairOverrides[game.packageName],
                onUpdateOverride = { override ->
                    viewModel.updateGameCrosshairOverride(game.packageName, override)
                }
            )
        }
    }

    val historyStatsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.play_history_stats),
                color = AdaptivePositive,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            val unavailable = stringResource(R.string.val_unavailable)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryStatCard(stringResource(R.string.played_label), displayPlayed, Modifier.weight(1f))
                    HistoryStatCard(stringResource(R.string.sessions_label), "${game.sessionCount.coerceAtLeast(gameSessions.size)}", Modifier.weight(1f))
                    HistoryStatCard(
                        stringResource(R.string.min_ram_label),
                        if (game.minRamRecorded > 0) "${game.minRamRecorded}%" else unavailable,
                        Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryStatCard(
                        stringResource(R.string.peak_temp_label),
                        if (game.peakTempRecorded > 0f) String.format(Locale.getDefault(), "%.0f°C", game.peakTempRecorded) else unavailable,
                        Modifier.weight(1f)
                    )
                    HistoryStatCard(
                        stringResource(R.string.latency_label),
                        if (game.avgLatencyRecorded > 0) stringResource(R.string.unit_ms_compact_fmt, game.avgLatencyRecorded) else unavailable,
                        Modifier.weight(1f)
                    )
                    HistoryStatCard(
                        stringResource(R.string.refresh_label),
                        if (effectiveRefreshHz > 0) stringResource(R.string.unit_hz_compact_fmt, effectiveRefreshHz) else unavailable,
                        Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val tagsCardSection: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DarkSurface,
            border = BorderStroke(1.dp, DarkBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.user_defined_tags),
                    color = AdaptiveAccent,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.tag_hint),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Current Active Tags (wrapping FlowRow prevents clipping)
                AnimatedVisibility(
                    visible = game.tagList.isEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = stringResource(R.string.no_tags_yet),
                        color = TextTertiary,
                        fontSize = 11.sp
                    )
                }

                if (game.tagList.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        game.tagList.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = AdaptiveAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AdaptiveAccent.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        color = AdaptiveAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .tvFocusHighlight(shape = CircleShape)
                                            .clickable {
                                                val updated = game.tagList.filter { it != tag }
                                                viewModel.updateGameTags(game, updated)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.remove_tag_cd_fmt, tag),
                                            tint = AdaptiveAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Tag Suggestion Chips (wrapping FlowRow)
                Text(
                    text = stringResource(R.string.quick_suggestions),
                    color = TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    suggestedTagIds.forEach { suggestionId ->
                        val suggestion = stringResource(suggestionId)
                        val isAlreadyAdded = game.tagList.contains(suggestion)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAlreadyAdded) AdaptivePositive.copy(alpha = 0.16f) else DarkSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isAlreadyAdded) AdaptivePositive else DarkBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                .clickable {
                                    val updated = if (isAlreadyAdded) {
                                        game.tagList.filter { it != suggestion }
                                    } else {
                                        game.tagList + suggestion
                                    }
                                    viewModel.updateGameTags(game, updated)
                                }
                        ) {
                            Text(
                                text = if (isAlreadyAdded) "✓ $suggestion" else "+ $suggestion",
                                color = if (isAlreadyAdded) AdaptivePositive else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom Tag Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customTagInput,
                        onValueChange = { if (it.length <= 24) customTagInput = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.placeholder_add_custom_tag),
                                fontSize = 12.sp,
                                color = TextTertiary
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AdaptiveAccent,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("custom_tag_input")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val trimmed = customTagInput.trim()
                            if (trimmed.isNotEmpty()) {
                                val updated = (game.tagList + trimmed).distinct()
                                viewModel.updateGameTags(game, updated)
                                customTagInput = ""
                            }
                        },
                        enabled = customTagInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdaptiveAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("add_tag_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.btn_add),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    val recentSessionsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.recent_sessions),
                color = TextSecondary,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )

            if (gameSessions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DarkSurface,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.no_recorded_sessions_fmt, game.displayName),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.launch_hud_record_hint),
                            color = TextTertiary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                val unavailable = stringResource(R.string.val_unavailable)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    gameSessions.forEach { session ->
                        val mins = (session.durationMillis / 60000L).coerceAtLeast(1)
                        val dateFormatted = remember(session.startTime) {
                            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(session.startTime))
                        }
                        val tempStr = if (session.peakBatteryTempC > 0f) {
                            String.format(Locale.getDefault(), "%.0f°C", session.peakBatteryTempC)
                        } else unavailable
                        val pingStr = if (session.avgLatencyMs > 0) {
                            stringResource(R.string.unit_ms_compact_fmt, session.avgLatencyMs)
                        } else unavailable
                        val ramStr = if (session.minFreeRamPercent > 0) {
                            "${session.minFreeRamPercent}%"
                        } else unavailable
                        SessionRowItem(
                            duration = stringResource(R.string.unit_minutes_fmt, mins.toInt()),
                            timeAgo = dateFormatted,
                            score = session.overallScore,
                            statsSummary = "${stringResource(R.string.hud_min_ram)} $ramStr • $tempStr • $pingStr",
                            onClick = { viewModel.openSessionReport(session) }
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DarkCanvas)
    ) {
        val isWide = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(44.dp)
                        .tvFocusHighlight(shape = CircleShape)
                        .testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.game_detail_title),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        identityAndControls()
                        historyStatsSection()
                    }
                    Column(
                        modifier = Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        tagsCardSection()
                        recentSessionsSection()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    identityAndControls()
                    historyStatsSection()
                    tagsCardSection()
                    recentSessionsSection()
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HistoryStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = TextPrimary,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SessionRowItem(
    duration: String,
    timeAgo: String,
    score: Int,
    statsSummary: String,
    onClick: () -> Unit
) {
    val scoreColor = when {
        score >= 75 -> AdaptivePositive
        score >= 50 -> WarningAmber
        else -> CriticalRed
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickScale()
            .clip(RoundedCornerShape(14.dp))
            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(scoreColor.copy(alpha = 0.14f))
                        .border(1.dp, scoreColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$score",
                        color = scoreColor,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = duration,
                            color = TextPrimary,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timeAgo,
                            color = TextTertiary,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = statsSummary,
                        color = TextSecondary,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.open_session_report_cd),
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
