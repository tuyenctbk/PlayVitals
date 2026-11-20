package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.system.AiEngineMode
import com.example.system.ByokModelTier
import com.example.ui.theme.*
import com.example.viewmodel.PlayVitalsViewModel

@Composable
fun AiEngineConfigDialog(
    viewModel: PlayVitalsViewModel,
    onDismiss: () -> Unit
) {
    val config by viewModel.aiEngineConfig.collectAsStateWithLifecycle()
    val testResult by viewModel.byokTestResult.collectAsStateWithLifecycle()
    val isTesting by viewModel.isTestingByokKey.collectAsStateWithLifecycle()

    var keyInput by remember(config.byokApiKey) { mutableStateOf(config.byokApiKey) }
    var showKey by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DarkSurface,
            border = BorderStroke(1.dp, DarkBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("ai_engine_config_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AdaptiveCyan.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AdaptiveCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.ai_dialog_title),
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = stringResource(R.string.ai_dialog_subtitle),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.close_cd),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Mode Cards
                AiModeOptionCard(
                    mode = AiEngineMode.LOCAL_SMART,
                    isSelected = config.mode == AiEngineMode.LOCAL_SMART,
                    icon = Icons.Default.Memory,
                    accentColor = AdaptivePositive,
                    badge = stringResource(R.string.badge_free_offline),
                    onClick = { viewModel.setAiEngineMode(AiEngineMode.LOCAL_SMART) },
                    modifier = Modifier.testTag("ai_mode_local_option")
                )

                AiModeOptionCard(
                    mode = AiEngineMode.BYOK_GEMINI,
                    isSelected = config.mode == AiEngineMode.BYOK_GEMINI,
                    icon = Icons.Default.Cloud,
                    accentColor = AdaptiveCyan,
                    badge = stringResource(
                        if (config.hasUsableKey) R.string.badge_key_saved else R.string.badge_own_key
                    ),
                    onClick = { viewModel.setAiEngineMode(AiEngineMode.BYOK_GEMINI) },
                    modifier = Modifier.testTag("ai_mode_byok_option")
                )

                AnimatedVisibility(
                    visible = config.mode == AiEngineMode.BYOK_GEMINI,
                    enter = expandVertically() + fadeIn(),
                    exit = fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                        Text(
                            text = stringResource(R.string.model_tier_label),
                            color = TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ByokModelTier.entries.forEach { tier ->
                                val selected = config.modelTier == tier
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) AdaptiveCyan.copy(alpha = 0.14f) else DarkSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) AdaptiveCyan else DarkBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { viewModel.setByokModelTier(tier) }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = stringResource(tier.shortNameRes),
                                            color = if (selected) AdaptiveCyan else TextPrimary,
                                            fontFamily = DisplayFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(tier.quotaNoteRes),
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = {
                                keyInput = it
                                viewModel.clearByokTestResult()
                            },
                            label = { Text(stringResource(R.string.google_ai_key_label), fontSize = 12.sp) },
                            placeholder = { Text(stringResource(R.string.google_ai_key_placeholder), fontSize = 12.sp, color = TextTertiary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = AdaptiveCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = stringResource(
                                            if (showKey) R.string.hide_key_cd else R.string.show_key_cd
                                        ),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AdaptiveCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("byok_api_key_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.testByokApiKey(keyInput) },
                                enabled = !isTesting && keyInput.trim().isNotEmpty(),
                                border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("byok_test_key_button")
                            ) {
                                if (isTesting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        color = AdaptiveCyan,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.btn_test_key),
                                        color = AdaptiveCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.saveByokApiKey(keyInput)
                                    onDismiss()
                                },
                                enabled = keyInput.trim().isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdaptiveCyan,
                                    contentColor = Color(0xFF06121E)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("byok_save_key_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_save_key),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (config.isUsingUserKey) {
                            TextButton(
                                onClick = {
                                    keyInput = ""
                                    viewModel.clearByokApiKey()
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_clear_saved_key),
                                    color = CriticalRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        AnimatedVisibility(visible = testResult != null) {
                            testResult?.let { result ->
                                val tint = if (result.isValid) AdaptivePositive else CriticalRed
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = tint.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = result.message,
                                        color = tint,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.byok_privacy_cost_note),
                            color = TextTertiary,
                            fontSize = 10.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkSurfaceElevated,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_done),
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AiModeOptionCard(
    mode: AiEngineMode,
    isSelected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    badge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.10f) else DarkSurfaceElevated,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accentColor else DarkBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(mode.displayNameRes),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accentColor.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badge,
                                color = accentColor,
                                fontFamily = TelemetryMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.selected_cd),
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(mode.descriptionRes),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}
