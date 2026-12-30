package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.system.NetworkPingDiagnostics
import com.example.system.RegionPingResult
import com.example.ui.theme.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@Composable
fun NetworkPingDiagnosticsDialog(
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var results by remember {
        mutableStateOf(
            NetworkPingDiagnostics.defaultRegions.map { region ->
                RegionPingResult(
                    id = region.id,
                    labelRes = region.labelRes,
                    regionCode = region.regionCode,
                    host = region.host,
                    port = region.port,
                    isTesting = true
                )
            }
        )
    }
    var isScanningAll by remember { mutableStateOf(false) }
    var customHostInput by remember { mutableStateOf("") }
    var customHostError by remember { mutableStateOf(false) }
    var customResult by remember { mutableStateOf<RegionPingResult?>(null) }
    var isTestingCustom by remember { mutableStateOf(false) }

    fun runAllRegions() {
        if (isScanningAll) return
        isScanningAll = true
        results = NetworkPingDiagnostics.defaultRegions.map { region ->
            RegionPingResult(
                id = region.id,
                labelRes = region.labelRes,
                regionCode = region.regionCode,
                host = region.host,
                port = region.port,
                isTesting = true
            )
        }
        scope.launch {
            val measured = NetworkPingDiagnostics.defaultRegions.map { region ->
                async {
                    NetworkPingDiagnostics.probeServer(
                        id = region.id,
                        labelRes = region.labelRes,
                        customLabel = null,
                        regionCode = region.regionCode,
                        host = region.host,
                        port = region.port
                    )
                }
            }.awaitAll().sortedWith(
                compareByDescending<RegionPingResult> { it.isReachable }
                    .thenBy { if (it.avgMs > 0) it.avgMs else Int.MAX_VALUE }
            )
            results = measured
            isScanningAll = false
        }
    }

    fun runCustomHost() {
        val parsed = NetworkPingDiagnostics.parseCustomEndpoint(customHostInput)
        if (parsed == null) {
            customHostError = true
            return
        }
        customHostError = false
        isTestingCustom = true
        val (host, port) = parsed
        customResult = RegionPingResult(
            id = "custom",
            customLabel = if (port == 443) host else "$host:$port",
            regionCode = "HOST",
            host = host,
            port = port,
            isTesting = true
        )
        scope.launch {
            customResult = NetworkPingDiagnostics.probeServer(
                id = "custom",
                labelRes = null,
                customLabel = if (port == 443) host else "$host:$port",
                regionCode = "HOST",
                host = host,
                port = port
            )
            isTestingCustom = false
        }
    }

    LaunchedEffect(Unit) {
        runAllRegions()
    }

    val bestRegionId = remember(results) {
        results.filter { it.isReachable && !it.isTesting && it.avgMs > 0 }
            .minByOrNull { it.avgMs }
            ?.id
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DarkCanvas,
            border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .testTag("network_ping_diagnostics_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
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
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AdaptiveCyan.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NetworkCheck,
                                contentDescription = null,
                                tint = AdaptiveCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.ping_diag_title),
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = stringResource(R.string.ping_diag_subtitle),
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ping_diag_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_cancel),
                            tint = TextSecondary
                        )
                    }
                }

                // Retest Button
                Button(
                    onClick = { runAllRegions() },
                    enabled = !isScanningAll,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdaptiveCyan.copy(alpha = 0.16f),
                        contentColor = AdaptiveCyan
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AdaptiveCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ping_diag_retest_button")
                ) {
                    if (isScanningAll) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AdaptiveCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ping_diag_testing),
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ping_diag_run_all),
                            fontFamily = DisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Region Rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    results.forEach { row ->
                        RegionPingRowCard(
                            result = row,
                            isBest = row.id == bestRegionId
                        )
                    }
                }

                HorizontalDivider(color = DarkBorder)

                // Custom Host Tester
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.ping_diag_custom_label),
                        color = AdaptivePositive,
                        fontFamily = DisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customHostInput,
                            onValueChange = {
                                customHostInput = it
                                customHostError = false
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.ping_diag_custom_placeholder),
                                    color = TextTertiary,
                                    fontSize = 12.sp
                                )
                            },
                            singleLine = true,
                            isError = customHostError,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { runCustomHost() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AdaptiveCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = AdaptiveCyan
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ping_diag_custom_input")
                        )

                        Button(
                            onClick = { runCustomHost() },
                            enabled = !isTestingCustom && customHostInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdaptivePositive.copy(alpha = 0.16f),
                                contentColor = AdaptivePositive
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("ping_diag_custom_submit")
                        ) {
                            Text(
                                text = stringResource(R.string.ping_diag_custom_btn),
                                fontFamily = DisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (customHostError) {
                        Text(
                            text = stringResource(R.string.ping_diag_custom_invalid),
                            color = CriticalRed,
                            fontSize = 11.sp
                        )
                    }

                    customResult?.let { custom ->
                        RegionPingRowCard(
                            result = custom,
                            isBest = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegionPingRowCard(
    result: RegionPingResult,
    isBest: Boolean
) {
    val label = result.labelRes?.let { stringResource(it) } ?: result.customLabel ?: result.host
    val pingColor = when {
        result.isTesting -> TextSecondary
        !result.isReachable -> CriticalRed
        result.avgMs <= 60 -> AdaptivePositive
        result.avgMs <= 115 -> WarningAmber
        else -> CriticalRed
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isBest) AdaptivePositive.copy(alpha = 0.08f) else DarkSurface,
        border = BorderStroke(
            width = if (isBest) 1.5.dp else 1.dp,
            color = if (isBest) AdaptivePositive.copy(alpha = 0.6f) else DarkBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pingColor.copy(alpha = 0.14f))
                        .border(1.dp, pingColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = result.regionCode,
                        color = pingColor,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isBest) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AdaptivePositive.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.ping_diag_best_badge),
                                    color = AdaptivePositive,
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                    if (!result.isTesting) {
                        Text(
                            text = if (result.isReachable) {
                                stringResource(
                                    R.string.ping_diag_metrics_fmt,
                                    result.jitterMs,
                                    result.packetLossPercent
                                )
                            } else {
                                stringResource(R.string.ping_diag_offline)
                            },
                            color = if (result.isReachable) TextSecondary else CriticalRed,
                            fontFamily = TelemetryMonoFontFamily,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            if (result.isTesting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = AdaptiveCyan,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = if (result.isReachable) {
                        stringResource(R.string.unit_ms_fmt, result.avgMs)
                    } else {
                        stringResource(R.string.val_unavailable)
                    },
                    color = pingColor,
                    fontFamily = TelemetryMonoFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
