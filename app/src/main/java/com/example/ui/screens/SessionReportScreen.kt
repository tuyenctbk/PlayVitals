package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.GameSession
import com.example.system.AiEngineMode
import com.example.system.ExportReportHelper
import com.example.system.ScorecardImageGenerator
import com.example.ui.components.AiEngineConfigDialog
import com.example.ui.components.GameIconBadge
import com.example.ui.components.MatchNotesCard
import com.example.ui.components.NeonCircularGauge
import com.example.ui.components.SessionComparisonCard
import com.example.ui.theme.*
import com.example.viewmodel.PlayVitalsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SessionReportScreen(
    viewModel: PlayVitalsViewModel,
    session: GameSession,
    allSessions: List<GameSession> = emptyList(),
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mins = (session.durationMillis / 60000L).coerceAtLeast(1)
    val sessionDate = remember(session.startTime) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(session.startTime))
    }

    var exportFeedback by remember { mutableStateOf<String?>(null) }
    var showAiConfigDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val sessionAiResult by viewModel.sessionAiAdviceResult.collectAsStateWithLifecycle()
    val isGeneratingSessionAi by viewModel.isGeneratingSessionAdvice.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiEngineConfig.collectAsStateWithLifecycle()

    val scoreSection: @Composable () -> Unit = {
        Column {
            Text(
                text = stringResource(R.string.session_scores_title),
                color = AdaptivePositive,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val unavailable = stringResource(R.string.val_unavailable)
                    val hasPingScore = session.pingScore > 0
                    ScoreCard(
                        score = session.pingScore,
                        title = stringResource(R.string.ping_stability_title),
                        description = when {
                            !hasPingScore -> stringResource(R.string.ping_unavailable_desc)
                            session.pingScore >= 70 -> stringResource(R.string.ping_stable_desc)
                            else -> stringResource(R.string.ping_unstable_desc)
                        },
                        color = when {
                            !hasPingScore -> TextSecondary
                            session.pingScore >= 70 -> AdaptivePositive
                            session.pingScore >= 40 -> WarningAmber
                            else -> CriticalRed
                        },
                        valueTextOverride = if (hasPingScore) null else unavailable,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreCard(
                        score = session.memoryScore,
                        title = stringResource(R.string.memory_title),
                        description = if (session.memoryScore >= 70) {
                            stringResource(R.string.memory_good_desc)
                        } else {
                            stringResource(R.string.memory_heavy_desc)
                        },
                        color = if (session.memoryScore >= 70) AdaptivePositive else WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val unavailable = stringResource(R.string.val_unavailable)
                    val hasTempScore = session.tempScore > 0
                    ScoreCard(
                        score = session.tempScore,
                        title = stringResource(R.string.battery_temp_title),
                        description = when {
                            !hasTempScore -> stringResource(R.string.temp_sensor_unavailable_desc)
                            session.tempScore >= 70 -> stringResource(R.string.battery_temp_cool_desc)
                            else -> stringResource(R.string.battery_temp_warm_desc)
                        },
                        color = when {
                            !hasTempScore -> TextSecondary
                            session.tempScore >= 70 -> AdaptivePositive
                            else -> WarningAmber
                        },
                        valueTextOverride = if (hasTempScore) null else unavailable,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreCard(
                        score = session.overallScore,
                        title = stringResource(R.string.overall_score_title),
                        description = stringResource(R.string.overall_score_desc),
                        color = if (session.overallScore >= 75) AdaptivePositive else if (session.overallScore >= 50) WarningAmber else CriticalRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val verdictSection: @Composable () -> Unit = {
        val verdictTitle = when {
            session.overallScore >= 80 -> stringResource(R.string.optimal_session)
            session.overallScore >= 60 -> stringResource(R.string.mixed_session)
            else -> stringResource(R.string.heavy_load_session)
        }
        val verdictColor = when {
            session.overallScore >= 75 -> AdaptivePositive
            session.overallScore >= 50 -> WarningAmber
            else -> CriticalRed
        }

        Column {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = verdictColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, verdictColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = verdictTitle,
                        color = verdictColor,
                        fontFamily = DisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${session.overallScore}/100",
                        color = verdictColor,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.what_readings_say),
                color = TextSecondary,
                fontFamily = DisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkSurface,
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    ReadingBulletItem(
                        text = stringResource(
                            if (session.minFreeRamPercent >= 40) R.string.reading_mem_comfortable_fmt
                            else R.string.reading_mem_dipped_fmt,
                            session.minFreeRamPercent
                        )
                    )
                    ReadingBulletItem(
                        text = when {
                            session.peakBatteryTempC <= 0f -> stringResource(R.string.reading_temp_unavailable)
                            session.peakBatteryTempC <= 35f -> stringResource(
                                R.string.reading_temp_cool_fmt,
                                String.format(Locale.getDefault(), "%.1f", session.peakBatteryTempC)
                            )
                            else -> stringResource(
                                R.string.reading_temp_warm_fmt,
                                String.format(Locale.getDefault(), "%.1f", session.peakBatteryTempC)
                            )
                        }
                    )
                    ReadingBulletItem(
                        text = if (session.avgLatencyMs > 0) {
                            stringResource(R.string.reading_ping_fmt, session.avgLatencyMs, session.pingJitterMs)
                        } else {
                            stringResource(R.string.reading_ping_offline)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Smart Post-Match AI Coach Brief
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HighDensityCard,
                border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AdaptiveCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.ai_session_coach_title),
                                    color = AdaptiveCyan,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = stringResource(
                                        if (aiConfig.mode == AiEngineMode.BYOK_GEMINI && aiConfig.hasUsableKey) {
                                            R.string.ai_mode_byok_name
                                        } else {
                                            R.string.ai_mode_local_name
                                        }
                                    ),
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DarkSurface,
                                border = BorderStroke(1.dp, DarkBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAiConfigDialog = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = stringResource(R.string.ai_engine_settings_cd),
                                    tint = AdaptiveCyan,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(15.dp)
                                )
                            }

                            Button(
                                onClick = { viewModel.generateSessionAiBrief(session) },
                                enabled = !isGeneratingSessionAi,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdaptiveCyan.copy(alpha = 0.16f),
                                    contentColor = AdaptiveCyan
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("analyze_session_ai_button")
                            ) {
                                if (isGeneratingSessionAi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = AdaptiveCyan,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = stringResource(
                                            if (sessionAiResult == null) R.string.btn_coach_brief
                                            else R.string.btn_refresh
                                        ),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = sessionAiResult != null,
                        enter = expandVertically() + fadeIn(),
                        exit = fadeOut()
                    ) {
                        sessionAiResult?.let { result ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(color = AdaptiveCyan.copy(alpha = 0.25f))
                                if (result.isFallback && result.fallbackReason != null) {
                                    Text(
                                        text = result.fallbackReason,
                                        color = WarningAmber,
                                        fontSize = 10.sp
                                    )
                                }
                                Text(
                                    text = result.text,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val buttonsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AnimatedVisibility(
                visible = exportFeedback != null,
                enter = expandVertically() + fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdaptivePositive.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AdaptivePositive,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = exportFeedback ?: "",
                            color = AdaptivePositive,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            ScorecardImageGenerator.createScorecardPngFile(context, session)
                        }
                        if (file != null) {
                            ExportReportHelper.shareFile(
                                context,
                                file,
                                "image/png",
                                context.getString(R.string.scorecard_share_title)
                            )
                            exportFeedback = context.getString(R.string.scorecard_png_ready)
                        } else {
                            exportFeedback = context.getString(R.string.backup_failed)
                        }
                        delay(3500)
                        exportFeedback = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .bounceClickScale()
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    .testTag("share_scorecard_png_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdaptiveCyan.copy(alpha = 0.16f),
                    contentColor = AdaptiveCyan
                ),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.share_scorecard_png),
                    fontFamily = DisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                ExportReportHelper.createPdfReportFile(context, session)
                            }
                            if (file != null) {
                                ExportReportHelper.shareFile(
                                    context,
                                    file,
                                    "application/pdf",
                                    context.getString(R.string.export_pdf_title)
                                )
                                exportFeedback = context.getString(R.string.export_pdf_ready)
                            } else {
                                exportFeedback = context.getString(R.string.backup_failed)
                            }
                            delay(3500)
                            exportFeedback = null
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .bounceClickScale()
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        .testTag("export_pdf_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighDensityCardElevated,
                        contentColor = AdaptivePositive
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.export_pdf),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                ExportReportHelper.createJsonReportFile(context, session)
                            }
                            if (file != null) {
                                ExportReportHelper.shareFile(
                                    context,
                                    file,
                                    "application/json",
                                    context.getString(R.string.export_json_title)
                                )
                                exportFeedback = context.getString(R.string.export_json_ready)
                            } else {
                                exportFeedback = context.getString(R.string.backup_failed)
                            }
                            delay(3500)
                            exportFeedback = null
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .bounceClickScale()
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        .testTag("export_json_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighDensityCardElevated,
                        contentColor = AdaptiveAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AdaptiveAccent.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.export_json),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = { viewModel.navigateBack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .bounceClickScale()
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    .testTag("session_report_done_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkSurfaceElevated,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DarkBorder)
            ) {
                Text(
                    text = stringResource(R.string.btn_done),
                    fontFamily = DisplayFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape)
                            .testTag("session_report_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.session_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                if (session.id != 0L) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape)
                            .testTag("session_report_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.session_delete_cd),
                            tint = CriticalRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Game Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(listOf(DarkSurface, DarkSurfaceElevated))
                    )
                    .border(1.dp, DarkBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GameIconBadge(
                        presetIndex = (session.packageName.hashCode() % 6).let { if (it < 0) it + 6 else it },
                        title = session.gameTitle,
                        packageName = session.packageName,
                        size = 54.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.gameTitle,
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.session_played_header_fmt, mins.toInt(), sessionDate),
                            color = AdaptivePositive,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        verdictSection()
                        SessionComparisonCard(
                            currentSession = session,
                            allSessions = allSessions
                        )
                        buttonsSection()
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        scoreSection()
                        MatchNotesCard(
                            session = session,
                            onSaveNotes = { notes, tagsCsv ->
                                viewModel.updateSessionNotes(session.id, notes, tagsCsv)
                            }
                        )
                    }
                }
            } else {
                scoreSection()
                Spacer(modifier = Modifier.height(18.dp))
                verdictSection()
                Spacer(modifier = Modifier.height(18.dp))
                SessionComparisonCard(
                    currentSession = session,
                    allSessions = allSessions
                )
                Spacer(modifier = Modifier.height(18.dp))
                MatchNotesCard(
                    session = session,
                    onSaveNotes = { notes, tagsCsv ->
                        viewModel.updateSessionNotes(session.id, notes, tagsCsv)
                    }
                )
                Spacer(modifier = Modifier.height(18.dp))
                buttonsSection()
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAiConfigDialog) {
        AiEngineConfigDialog(
            viewModel = viewModel,
            onDismiss = { showAiConfigDialog = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = HighDensityCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.session_delete_confirm_title),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.session_delete_confirm_body_fmt, session.gameTitle))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteSession(session, navigateBackIfSelected = true)
                    },
                    modifier = Modifier.testTag("session_report_confirm_delete_button")
                ) {
                    Text(
                        text = stringResource(R.string.session_delete_action),
                        color = CriticalRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ScoreCard(
    score: Int,
    title: String,
    description: String,
    color: Color,
    valueTextOverride: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            NeonCircularGauge(
                value = score,
                maxValue = 100,
                label = "",
                valueSuffix = "",
                valueTextOverride = valueTextOverride,
                size = 74.dp,
                strokeWidth = 6.dp,
                primaryColor = color
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontFamily = DisplayFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                color = TextSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReadingBulletItem(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp, end = 10.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(AdaptivePositive)
        )
        Text(
            text = text,
            color = TextPrimary,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}
