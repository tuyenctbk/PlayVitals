package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.FpsGameSensitivity
import com.example.system.SensitivityConverter
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun SensitivityConverterCard(
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    var sourceGame by remember { mutableStateOf(FpsGameSensitivity.VALORANT) }
    var targetGame by remember { mutableStateOf(FpsGameSensitivity.CS2) }
    var sourceSensText by remember { mutableStateOf("0.40") }
    var sourceDpiText by remember { mutableStateOf("800") }
    var targetDpiText by remember { mutableStateOf("800") }

    val conversionResult = remember(sourceGame, targetGame, sourceSensText, sourceDpiText, targetDpiText) {
        val sens = sourceSensText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
        val srcDpi = sourceDpiText.trim().toIntOrNull() ?: 0
        val dstDpi = targetDpiText.trim().toIntOrNull() ?: 0
        SensitivityConverter.convert(
            sourceGame = sourceGame,
            targetGame = targetGame,
            sourceSensitivity = sens,
            sourceDpi = srcDpi,
            targetDpi = dstDpi
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HighDensityCard,
        border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = if (isExpanded) 0.45f else 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sensitivity_converter_card")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { isExpanded = !isExpanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("sensitivity_converter_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(AdaptiveCyan.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = AdaptiveCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.sens_converter_title),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.sens_converter_subtitle),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = HighDensityBorder)

                    // Source & Target Game Dropdowns + Swap button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameSensitivityDropdown(
                            label = stringResource(R.string.sens_source_game_label),
                            selectedGame = sourceGame,
                            onSelectGame = { sourceGame = it },
                            testTag = "sens_source_game_dropdown",
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val prevSource = sourceGame
                                sourceGame = targetGame
                                targetGame = prevSource
                            },
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .testTag("sens_swap_games_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = stringResource(R.string.sens_swap_games_cd),
                                tint = AdaptiveCyan
                            )
                        }
                        GameSensitivityDropdown(
                            label = stringResource(R.string.sens_target_game_label),
                            selectedGame = targetGame,
                            onSelectGame = { targetGame = it },
                            testTag = "sens_target_game_dropdown",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Sensitivity & DPI numeric inputs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = sourceSensText,
                            onValueChange = { sourceSensText = it.take(8) },
                            label = { Text(stringResource(R.string.sens_input_label), maxLines = 1) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sens_input_field")
                        )
                        OutlinedTextField(
                            value = sourceDpiText,
                            onValueChange = { sourceDpiText = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text(stringResource(R.string.sens_source_dpi_label), maxLines = 1) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sens_source_dpi_field")
                        )
                        OutlinedTextField(
                            value = targetDpiText,
                            onValueChange = { targetDpiText = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text(stringResource(R.string.sens_target_dpi_label), maxLines = 1) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sens_target_dpi_field")
                        )
                    }

                    // Results Strip
                    if (conversionResult != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AdaptiveCyan.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sens_result_panel")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.sens_result_converted),
                                        color = TextTertiary,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.3f", conversionResult.convertedSensitivity),
                                        color = AdaptiveCyan,
                                        fontFamily = TelemetryMonoFontFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.testTag("sens_converted_value")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SensMetricPill(
                                        label = stringResource(R.string.sens_result_edpi),
                                        value = String.format(Locale.US, "%.0f", conversionResult.eDpi),
                                        modifier = Modifier.weight(1f)
                                    )
                                    SensMetricPill(
                                        label = stringResource(R.string.sens_result_cm360),
                                        value = String.format(Locale.US, "%.1f", conversionResult.cmPer360),
                                        modifier = Modifier.weight(1f)
                                    )
                                    SensMetricPill(
                                        label = stringResource(R.string.sens_result_in360),
                                        value = String.format(Locale.US, "%.1f", conversionResult.inchesPer360),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.sens_invalid_hint),
                            color = WarningOrange,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameSensitivityDropdown(
    label: String,
    selectedGame: FpsGameSensitivity,
    onSelectGame: (FpsGameSensitivity) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            color = TextTertiary,
            fontFamily = DisplayFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedGame.displayName,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag(testTag)
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                FpsGameSensitivity.entries.forEach { game ->
                    DropdownMenuItem(
                        text = { Text(game.displayName) },
                        onClick = {
                            onSelectGame(game)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SensMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = HighDensityCardElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = TextPrimary,
                fontFamily = TelemetryMonoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                color = TextTertiary,
                fontFamily = DisplayFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
