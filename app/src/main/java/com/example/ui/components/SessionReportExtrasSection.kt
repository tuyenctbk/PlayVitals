package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.GameSession
import com.example.system.SessionComparison
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MATCH_CONDITION_TAGS = listOf(
    "WIFI_5GHZ" to R.string.match_tag_wifi5,
    "MOBILE_DATA" to R.string.match_tag_mobile,
    "COOLER_ON" to R.string.match_tag_cooler,
    "CHARGING" to R.string.match_tag_charging,
    "RANKED" to R.string.match_tag_ranked,
    "HZ_120" to R.string.match_tag_120hz
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchNotesCard(
    session: GameSession,
    onSaveNotes: (notes: String, matchTagsCsv: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var noteDraft by remember(session.id, session.notes) { mutableStateOf(session.notes) }
    var selectedTags by remember(session.id, session.matchTagsCsv) {
        mutableStateOf(session.matchTagList.toSet())
    }
    var showSavedBanner by remember { mutableStateOf(false) }

    val hasUnsavedChanges = noteDraft != session.notes ||
        selectedTags.sorted().joinToString(",") != session.matchTagList.sorted().joinToString(",")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("session_notes_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = AdaptiveAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.session_notes_title),
                        color = AdaptiveAccent,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                AnimatedVisibility(visible = showSavedBanner, enter = fadeIn(), exit = fadeOut()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = AdaptivePositive,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.session_notes_saved),
                            color = AdaptivePositive,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Condition Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MATCH_CONDITION_TAGS.forEach { (tagKey, labelRes) ->
                    val isSelected = selectedTags.contains(tagKey)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) AdaptiveAccent.copy(alpha = 0.18f) else HighDensityCard)
                            .border(
                                1.dp,
                                if (isSelected) AdaptiveAccent else DarkBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedTags = if (isSelected) selectedTags - tagKey else selectedTags + tagKey
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("match_tag_chip_$tagKey"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (isSelected) AdaptiveAccent else TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.session_notes_placeholder),
                        color = TextTertiary,
                        fontSize = 12.sp
                    )
                },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AdaptiveAccent,
                    unfocusedBorderColor = DarkBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = AdaptiveAccent
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_notes_input")
            )

            Button(
                onClick = {
                    onSaveNotes(noteDraft.trim(), selectedTags.sorted().joinToString(","))
                    scope.launch {
                        showSavedBanner = true
                        delay(2600)
                        showSavedBanner = false
                    }
                },
                enabled = hasUnsavedChanges && session.id != 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdaptiveAccent.copy(alpha = 0.18f),
                    contentColor = AdaptiveAccent,
                    disabledContainerColor = HighDensityCard,
                    disabledContentColor = TextTertiary
                ),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (hasUnsavedChanges) AdaptiveAccent.copy(alpha = 0.6f) else DarkBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("session_notes_save_button")
            ) {
                Text(
                    text = stringResource(R.string.session_notes_save),
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
fun SessionComparisonCard(
    currentSession: GameSession,
    allSessions: List<GameSession>,
    modifier: Modifier = Modifier
) {
    val candidates = remember(currentSession, allSessions) {
        SessionComparison.candidateSessions(currentSession, allSessions)
    }
    var selectedBaselineId by remember(currentSession.id) {
        mutableStateOf(candidates.firstOrNull { it.packageName == currentSession.packageName }?.id)
    }
    var showPickerDialog by remember { mutableStateOf(false) }

    val baselineSession = remember(selectedBaselineId, candidates) {
        candidates.firstOrNull { it.id == selectedBaselineId }
    }
    val comparison = remember(currentSession, baselineSession) {
        baselineSession?.let { SessionComparison.compare(currentSession, it) }
    }

    val unavailable = stringResource(R.string.val_unavailable)
    val dateFormat = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HighDensityCard,
        border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.38f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("session_comparison_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = null,
                        tint = AdaptivePositive,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.session_compare_title),
                        color = AdaptivePositive,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                if (baselineSession != null) {
                    TextButton(
                        onClick = { selectedBaselineId = null },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("session_compare_clear_button")
                    ) {
                        Text(
                            text = stringResource(R.string.session_compare_clear),
                            color = TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (candidates.isEmpty()) {
                Text(
                    text = stringResource(R.string.session_compare_empty),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            } else {
                OutlinedButton(
                    onClick = { showPickerDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdaptiveCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("session_compare_pick_button")
                ) {
                    val label = baselineSession?.let { b ->
                        "${b.gameTitle} • ${dateFormat.format(Date(b.startTime))}"
                    } ?: stringResource(R.string.session_compare_pick)
                    Text(
                        text = label,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (comparison != null) {
                    val verdictColor = when {
                        comparison.overallScoreDelta > 0 -> AdaptivePositive
                        comparison.overallScoreDelta < 0 -> WarningAmber
                        else -> AdaptiveCyan
                    }
                    val verdictText = when {
                        comparison.overallScoreDelta > 0 -> stringResource(
                            R.string.session_compare_verdict_better_fmt,
                            comparison.overallScoreDelta
                        )
                        comparison.overallScoreDelta < 0 -> stringResource(
                            R.string.session_compare_verdict_worse_fmt,
                            comparison.overallScoreDelta
                        )
                        else -> stringResource(R.string.session_compare_verdict_even)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(verdictColor.copy(alpha = 0.12f))
                            .border(1.dp, verdictColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = verdictText,
                            color = verdictColor,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Table Header
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.weight(1.3f))
                        Text(
                            text = stringResource(R.string.session_compare_current),
                            color = TextTertiary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = stringResource(R.string.session_compare_baseline),
                            color = TextTertiary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = stringResource(R.string.session_compare_delta),
                            color = TextTertiary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    HorizontalDivider(color = DarkBorder)

                    ComparisonRow(
                        label = stringResource(R.string.session_compare_metric_score),
                        currentVal = "${comparison.current.overallScore}",
                        baselineVal = "${comparison.baseline.overallScore}",
                        deltaText = formatSignedInt(comparison.overallScoreDelta, ""),
                        deltaColor = deltaColorHigherBetter(comparison.overallScoreDelta)
                    )
                    ComparisonRow(
                        label = stringResource(R.string.session_compare_metric_ping),
                        currentVal = if (comparison.current.avgLatencyMs > 0) "${comparison.current.avgLatencyMs}ms" else unavailable,
                        baselineVal = if (comparison.baseline.avgLatencyMs > 0) "${comparison.baseline.avgLatencyMs}ms" else unavailable,
                        deltaText = comparison.pingDeltaMs?.let { formatSignedInt(it, "ms") } ?: unavailable,
                        deltaColor = comparison.pingDeltaMs?.let { deltaColorLowerBetter(it) } ?: TextSecondary
                    )
                    ComparisonRow(
                        label = stringResource(R.string.session_compare_metric_jitter),
                        currentVal = if (comparison.current.avgLatencyMs > 0) "${comparison.current.pingJitterMs}ms" else unavailable,
                        baselineVal = if (comparison.baseline.avgLatencyMs > 0) "${comparison.baseline.pingJitterMs}ms" else unavailable,
                        deltaText = comparison.jitterDeltaMs?.let { formatSignedInt(it, "ms") } ?: unavailable,
                        deltaColor = comparison.jitterDeltaMs?.let { deltaColorLowerBetter(it) } ?: TextSecondary
                    )
                    ComparisonRow(
                        label = stringResource(R.string.session_compare_metric_temp),
                        currentVal = if (comparison.current.peakBatteryTempC > 0f) {
                            String.format(Locale.getDefault(), "%.1f°C", comparison.current.peakBatteryTempC)
                        } else unavailable,
                        baselineVal = if (comparison.baseline.peakBatteryTempC > 0f) {
                            String.format(Locale.getDefault(), "%.1f°C", comparison.baseline.peakBatteryTempC)
                        } else unavailable,
                        deltaText = comparison.tempDeltaC?.let { d ->
                            val prefix = if (d > 0.05f) "+" else ""
                            "$prefix${String.format(Locale.getDefault(), "%.1f°C", d)}"
                        } ?: unavailable,
                        deltaColor = comparison.tempDeltaC?.let { d ->
                            when {
                                d < -0.2f -> AdaptivePositive
                                d > 0.2f -> CriticalRed
                                else -> TextSecondary
                            }
                        } ?: TextSecondary
                    )
                    ComparisonRow(
                        label = stringResource(R.string.session_compare_metric_ram),
                        currentVal = "${comparison.current.minFreeRamPercent}%",
                        baselineVal = "${comparison.baseline.minFreeRamPercent}%",
                        deltaText = formatSignedInt(comparison.ramDeltaPercent, "%"),
                        deltaColor = deltaColorHigherBetter(comparison.ramDeltaPercent)
                    )
                }
            }
        }
    }

    if (showPickerDialog) {
        SessionBaselinePickerDialog(
            candidates = candidates,
            selectedId = selectedBaselineId,
            onSelect = { chosen ->
                selectedBaselineId = chosen.id
                showPickerDialog = false
            },
            onDismiss = { showPickerDialog = false }
        )
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    currentVal: String,
    baselineVal: String,
    deltaText: String,
    deltaColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.3f)
        )
        Text(
            text = currentVal,
            color = TextPrimary,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = baselineVal,
            color = TextSecondary,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 11.sp,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = deltaText,
            color = deltaColor,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.weight(0.9f)
        )
    }
}

@Composable
private fun SessionBaselinePickerDialog(
    candidates: List<GameSession>,
    selectedId: Long?,
    onSelect: (GameSession) -> Unit,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DarkCanvas,
            border = BorderStroke(1.dp, DarkBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.session_compare_pick),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_cancel),
                            tint = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(candidates, key = { "${it.id}_${it.startTime}" }) { session ->
                        val isSelected = session.id == selectedId
                        val scoreColor = when {
                            session.overallScore >= 75 -> AdaptivePositive
                            session.overallScore >= 50 -> WarningAmber
                            else -> CriticalRed
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) AdaptiveCyan.copy(alpha = 0.12f) else DarkSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) AdaptiveCyan else DarkBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(session) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = session.gameTitle,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = dateFormat.format(Date(session.startTime)),
                                        color = TextSecondary,
                                        fontFamily = TelemetryMonoFontFamily,
                                        fontSize = 10.sp
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.insights_score_badge_fmt, session.overallScore),
                                    color = scoreColor,
                                    fontFamily = TelemetryMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSignedInt(value: Int, suffix: String): String {
    return when {
        value > 0 -> "+$value$suffix"
        value < 0 -> "$value$suffix"
        else -> "0$suffix"
    }
}

@Composable
private fun deltaColorHigherBetter(delta: Int): Color = when {
    delta > 0 -> AdaptivePositive
    delta < 0 -> CriticalRed
    else -> TextSecondary
}

@Composable
private fun deltaColorLowerBetter(delta: Int): Color = when {
    delta < 0 -> AdaptivePositive
    delta > 0 -> CriticalRed
    else -> TextSecondary
}
