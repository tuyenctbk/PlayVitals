package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.annotation.StringRes
import com.example.R
import com.example.data.model.GameItem
import com.example.ui.components.GameIconBadge
import com.example.ui.theme.*
import com.example.viewmodel.PlayVitalsViewModel

private enum class LibraryFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    AUTO_DETECTED(R.string.filter_detected_games),
    ON_SHELF(R.string.filter_on_shelf)
}

@Composable
fun ManageGamesScreen(
    viewModel: PlayVitalsViewModel,
    allGames: List<GameItem>,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    val isScanning by viewModel.isScanningPackageManager.collectAsStateWithLifecycle()
    val scannedCount by viewModel.scannedGameCount.collectAsStateWithLifecycle()

    val onShelfCount = remember(allGames) { allGames.count { it.isInLauncher } }

    val filteredGames = remember(allGames, searchQuery, activeFilter) {
        allGames.filter { game ->
            val matchesFilter = when (activeFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.AUTO_DETECTED -> game.isAutoDetected
                LibraryFilter.ON_SHELF -> game.isInLauncher
            }
            val matchesQuery = searchQuery.isBlank() ||
                game.displayName.contains(searchQuery, ignoreCase = true) ||
                game.packageName.contains(searchQuery, ignoreCase = true) ||
                game.tagList.any { it.contains(searchQuery, ignoreCase = true) }
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkCanvas)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(44.dp)
                        .tvFocusHighlight(shape = CircleShape)
                        .testTag("manage_games_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = stringResource(R.string.manage_games_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = stringResource(
                            R.string.manage_games_count_fmt,
                            onShelfCount,
                            allGames.size.coerceAtLeast(scannedCount)
                        ),
                        color = AdaptivePositive,
                        fontFamily = TelemetryMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(
                onClick = { viewModel.performBackgroundGameScan() },
                enabled = !isScanning,
                modifier = Modifier
                    .size(44.dp)
                    .tvFocusHighlight(shape = CircleShape)
                    .testTag("rescan_apps_button")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = AdaptivePositive,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.scan_device_apps_cd),
                        tint = AdaptivePositive
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedVisibility(
            visible = isScanning,
            enter = expandVertically() + fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkSurfaceElevated,
                border = BorderStroke(1.dp, AdaptivePositive.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AdaptivePositive,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.scanning_installed),
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.pm_apps_notice),
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.placeholder_search_installed),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = TextSecondary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.clear_search_cd),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AdaptivePositive,
                unfocusedBorderColor = DarkBorder,
                focusedContainerColor = DarkSurface,
                unfocusedContainerColor = DarkSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .testTag("manage_games_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Filter Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            LibraryFilter.entries.forEach { filter ->
                val isSelected = activeFilter == filter
                val count = when (filter) {
                    LibraryFilter.ALL -> allGames.size
                    LibraryFilter.AUTO_DETECTED -> allGames.count { it.isAutoDetected }
                    LibraryFilter.ON_SHELF -> onShelfCount
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) AdaptivePositive.copy(alpha = 0.16f) else DarkSurface,
                    border = BorderStroke(1.dp, if (isSelected) AdaptivePositive else DarkBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .tvFocusHighlight(shape = RoundedCornerShape(20.dp))
                        .clickable { activeFilter = filter }
                ) {
                    Text(
                        text = "${stringResource(filter.labelRes)} ($count)",
                        color = if (isSelected) AdaptivePositive else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Installed Apps List
        if (filteredGames.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            stringResource(R.string.no_apps_match_query_fmt, searchQuery)
                        } else {
                            stringResource(R.string.no_apps_in_filter)
                        },
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.try_switching_filters),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredGames, key = { it.packageName }) { game ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DarkSurface,
                        border = BorderStroke(
                            1.dp,
                            if (game.isInLauncher) AdaptivePositive.copy(alpha = 0.35f) else DarkBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clip(RoundedCornerShape(14.dp))
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                            .clickable { viewModel.openGameDetail(game) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            ) {
                                GameIconBadge(
                                    presetIndex = game.iconPresetIndex,
                                    title = game.displayName,
                                    packageName = game.packageName,
                                    size = 44.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = game.displayName,
                                        color = TextPrimary,
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (game.isAutoDetected) {
                                                stringResource(R.string.auto_detected_game)
                                            } else {
                                                stringResource(R.string.installed_app)
                                            },
                                            color = if (game.isAutoDetected) AdaptivePositive else TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )

                                        if (game.tagList.isNotEmpty()) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "• ${game.tagList.joinToString(", ")}",
                                                color = AdaptiveAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Switch(
                                checked = game.isInLauncher,
                                onCheckedChange = { isChecked ->
                                    viewModel.toggleGameInLauncher(game, isChecked)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = NeonGreen,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = DarkSurfaceElevated
                                ),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}
