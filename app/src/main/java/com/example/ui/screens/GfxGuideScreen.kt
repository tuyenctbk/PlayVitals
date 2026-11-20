package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.system.AiEngineMode
import com.example.system.LiveDeviceStats
import com.example.ui.components.AiEngineConfigDialog
import com.example.ui.theme.*
import com.example.viewmodel.GfxRecommendation
import com.example.viewmodel.PlayVitalsViewModel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GfxGuideScreen(
    viewModel: PlayVitalsViewModel,
    liveStats: LiveDeviceStats,
    gfx: GfxRecommendation,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val totalRamGb = liveStats.totalRamBytes / (1024.0 * 1024.0 * 1024.0)

    val adviceResult by viewModel.geminiAdviceResult.collectAsStateWithLifecycle()
    val isGeneratingGemini by viewModel.isGeneratingGeminiAdvice.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiEngineConfig.collectAsStateWithLifecycle()
    val launcherGames by viewModel.launcherGames.collectAsStateWithLifecycle()
    val selectedGame by viewModel.selectedGfxGame.collectAsStateWithLifecycle()

    var showAiConfigDialog by remember { mutableStateOf(false) }
    var customQuestion by remember { mutableStateOf("") }

    val quickPromptIds = remember {
        listOf(
            R.string.quick_prompt_fps,
            R.string.quick_prompt_ping,
            R.string.quick_prompt_temp,
            R.string.quick_prompt_battery
        )
    }

    val recommendationsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = AdaptivePositive,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.recommended_presets),
                        color = AdaptivePositive,
                        fontFamily = DisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AdaptiveAccent.copy(alpha = 0.16f))
                        .border(1.dp, AdaptiveAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = gfx.hardwareTier.ifBlank { stringResource(R.string.val_unavailable) }
                            .uppercase(Locale.getDefault()),
                        color = AdaptiveAccent,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkSurface,
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                val unavailable = stringResource(R.string.val_unavailable)
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    GfxRow(stringResource(R.string.gfx_quality_label), gfx.graphicsLevel.ifBlank { unavailable })
                    HorizontalDivider(color = DarkBorder.copy(alpha = 0.4f))
                    GfxRow(stringResource(R.string.gfx_target_fps_label), gfx.frameRate.ifBlank { unavailable })
                    HorizontalDivider(color = DarkBorder.copy(alpha = 0.4f))
                    GfxRow(stringResource(R.string.gfx_res_scale_label), gfx.resolutionScale.ifBlank { unavailable })
                    HorizontalDivider(color = DarkBorder.copy(alpha = 0.4f))
                    GfxRow(stringResource(R.string.gfx_shadows_label), gfx.shadows.ifBlank { unavailable })
                }
            }
        }
    }

    val hardwareSpecsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = null,
                    tint = AdaptivePositive,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.detected_hardware_title),
                    color = AdaptivePositive,
                    fontFamily = DisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkSurface,
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                val unavailable = stringResource(R.string.val_unavailable)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    SpecRow(
                        stringResource(R.string.spec_total_ram),
                        if (totalRamGb > 0) stringResource(R.string.unit_gb_fmt, String.format(Locale.getDefault(), "%.1f", totalRamGb)) else unavailable
                    )
                    SpecRow(
                        stringResource(R.string.spec_cpu_cores),
                        if (liveStats.cpuCores > 0) "${liveStats.cpuCores}" else unavailable
                    )
                    SpecRow(
                        stringResource(R.string.spec_peak_refresh),
                        if (liveStats.screenRefreshRateHz > 0) stringResource(R.string.unit_hz_fmt, liveStats.screenRefreshRateHz) else unavailable
                    )
                    SpecRow(
                        stringResource(R.string.spec_display_res),
                        liveStats.screenResolution.ifBlank { unavailable }
                    )
                    SpecRow(
                        stringResource(R.string.spec_gpu_soc),
                        liveStats.gpuRenderer.ifBlank { unavailable }
                    )
                }
            }
        }
    }

    val advisorAndActionsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Hybrid AI Performance Advisor Card (On-Device Free + Optional BYOK)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                HighDensityCard,
                                HighDensityCardElevated
                            )
                        )
                    )
                    .border(
                        1.dp,
                        AdaptiveCyan.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AdaptiveCyan.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = AdaptiveCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.ai_coach_title),
                                    color = AdaptiveCyan,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (aiConfig.mode == AiEngineMode.BYOK_GEMINI && aiConfig.hasUsableKey) {
                                        stringResource(R.string.ai_active_byok_fmt, stringResource(aiConfig.modelTier.displayNameRes))
                                    } else {
                                        stringResource(R.string.ai_active_local)
                                    },
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DarkSurface,
                            border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showAiConfigDialog = true }
                                .testTag("configure_ai_engine_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = stringResource(R.string.configure_ai_cd),
                                    tint = AdaptiveCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(
                                        if (aiConfig.mode == AiEngineMode.BYOK_GEMINI) R.string.btn_byok
                                        else R.string.btn_engine
                                    ),
                                    color = AdaptiveCyan,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Target Scope / Per-Game Selector
                    if (launcherGames.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.tune_for_game),
                                color = TextTertiary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item(key = "all_games_scope") {
                                    ScopeChip(
                                        label = stringResource(R.string.scope_system_wide),
                                        selected = selectedGame == null,
                                        onClick = { viewModel.selectGfxTargetGame(null) }
                                    )
                                }
                                items(launcherGames, key = { it.packageName }) { game ->
                                    ScopeChip(
                                        label = game.displayName,
                                        selected = selectedGame?.packageName == game.packageName,
                                        onClick = { viewModel.selectGfxTargetGame(game) }
                                    )
                                }
                            }
                        }
                    }

                    // Primary Analyze CTA
                    Button(
                        onClick = { viewModel.generateGeminiHardwareAdvice() },
                        enabled = !isGeneratingGemini,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdaptiveCyan.copy(alpha = 0.16f),
                            contentColor = AdaptiveCyan
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .bounceClickScale()
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            .testTag("generate_gemini_tips_button")
                    ) {
                        if (isGeneratingGemini) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = AdaptiveCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.analyzing_telemetry), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedGame?.let {
                                    stringResource(R.string.analyze_for_game_fmt, it.displayName.uppercase(Locale.getDefault()))
                                } ?: stringResource(R.string.btn_ai_analyze),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Quick Question Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        quickPromptIds.forEach { promptId ->
                            val prompt = stringResource(promptId)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DarkSurface,
                                border = BorderStroke(1.dp, DarkBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isGeneratingGemini) {
                                        viewModel.generateGeminiHardwareAdvice(prompt)
                                    }
                            ) {
                                Text(
                                    text = prompt,
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Custom Question Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customQuestion,
                            onValueChange = { if (it.length <= 140) customQuestion = it },
                            placeholder = {
                                Text(
                                    stringResource(R.string.ask_coach_placeholder),
                                    fontSize = 11.sp,
                                    color = TextTertiary
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AdaptiveCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ai_custom_question_input")
                        )
                        IconButton(
                            onClick = {
                                val q = customQuestion.trim()
                                if (q.isNotEmpty() && !isGeneratingGemini) {
                                    viewModel.generateGeminiHardwareAdvice(q)
                                    customQuestion = ""
                                }
                            },
                            enabled = customQuestion.isNotBlank() && !isGeneratingGemini,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (customQuestion.isNotBlank()) AdaptiveCyan.copy(alpha = 0.18f)
                                    else DarkSurface
                                )
                                .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                .testTag("ai_send_question_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.ask_coach_cd),
                                tint = if (customQuestion.isNotBlank()) AdaptiveCyan else TextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Advice Result Card
                    AnimatedVisibility(
                        visible = adviceResult != null,
                        enter = expandVertically() + fadeIn(),
                        exit = fadeOut()
                    ) {
                        adviceResult?.let { result ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = AdaptiveCyan.copy(alpha = 0.25f), thickness = 1.dp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val pillColor = if (result.isFromCloud) AdaptiveCyan else AdaptivePositive
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(pillColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = result.sourceLabel,
                                            color = pillColor,
                                            fontFamily = TelemetryMonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (result.isFallback && result.fallbackReason != null) {
                                        Text(
                                            text = stringResource(R.string.auto_fallback_active),
                                            color = WarningAmber,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (result.isFallback && result.fallbackReason != null) {
                                    Text(
                                        text = result.fallbackReason,
                                        color = WarningAmber,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    )
                                }

                                Text(
                                    text = result.text,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }
            }

            // Re-run hardware analysis button
            Button(
                onClick = { viewModel.computeGfxRecommendations() },
                enabled = !gfx.isAnalyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .bounceClickScale()
                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    .testTag("run_check_again_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkSurfaceElevated,
                    contentColor = AdaptivePositive
                ),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.7f))
            ) {
                if (gfx.isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = AdaptivePositive,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.analyzing_hardware),
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.run_check_again),
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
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
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(44.dp)
                        .tvFocusHighlight(shape = CircleShape)
                        .testTag("gfx_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.nav_gfx_guide),
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Transparent Hardware Notice
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DarkSurface,
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = AdaptiveAccent,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.gfx_transparent_notice),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        recommendationsSection()
                        hardwareSpecsSection()
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        advisorAndActionsSection()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    recommendationsSection()
                    hardwareSpecsSection()
                    advisorAndActionsSection()
                }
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
}

@Composable
private fun ScopeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) AdaptiveCyan.copy(alpha = 0.16f) else DarkSurface,
        label = "scope_chip_bg"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, if (selected) AdaptiveCyan else DarkBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) AdaptiveCyan else TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun GfxRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = AdaptivePositive,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = TextPrimary,
            fontFamily = TelemetryMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.3f)
        )
    }
}
