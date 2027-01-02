package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.viewmodel.ActiveScreen

enum class TopLevelDestination(
    val screen: ActiveScreen,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        screen = ActiveScreen.DASHBOARD,
        labelRes = R.string.nav_tab_home,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_home"
    ),
    INSIGHTS(
        screen = ActiveScreen.GAME_INSIGHTS,
        labelRes = R.string.nav_tab_insights,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_tab_insights"
    ),
    REFLEX(
        screen = ActiveScreen.REFLEX_TRAINER,
        labelRes = R.string.nav_tab_reflex,
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_tab_reflex"
    ),
    SETTINGS(
        screen = ActiveScreen.HUD_SETTINGS,
        labelRes = R.string.nav_tab_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    );

    companion object {
        fun isTopLevel(screen: ActiveScreen): Boolean = entries.any { it.screen == screen }
    }
}

@Composable
fun PlayVitalsBottomNavBar(
    currentScreen: ActiveScreen,
    onSelectDestination: (ActiveScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = HighDensityBorder, thickness = 1.dp)
        NavigationBar(
            containerColor = HighDensityCard,
            contentColor = TextPrimary,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            TopLevelDestination.entries.forEach { dest ->
                val selected = currentScreen == dest.screen
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "nav_bar_icon_scale_${dest.name}"
                )
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectDestination(dest.screen) },
                    icon = {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.labelRes),
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(dest.labelRes),
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AdaptivePositive,
                        selectedTextColor = AdaptivePositive,
                        indicatorColor = AdaptivePositive.copy(alpha = 0.16f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier
                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                        .testTag(dest.testTag)
                )
            }
        }
    }
}

@Composable
fun PlayVitalsNavRail(
    currentScreen: ActiveScreen,
    onSelectDestination: (ActiveScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = HighDensityCard,
            contentColor = TextPrimary,
            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
            header = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 14.dp)
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(HighDensityCanvas)
                        .border(
                            1.2.dp,
                            Brush.linearGradient(listOf(NeonCyan, NeonGreen)),
                            RoundedCornerShape(11.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_playvitals_icon),
                        contentDescription = stringResource(R.string.brand_playvitals),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                }
            }
        ) {
            Spacer(modifier = Modifier.weight(0.25f))
            TopLevelDestination.entries.forEach { dest ->
                val selected = currentScreen == dest.screen
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "nav_rail_icon_scale_${dest.name}"
                )
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectDestination(dest.screen) },
                    icon = {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.labelRes),
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(dest.labelRes),
                            fontFamily = DisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = AdaptivePositive,
                        selectedTextColor = AdaptivePositive,
                        indicatorColor = AdaptivePositive.copy(alpha = 0.16f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                        .testTag("${dest.testTag}_rail")
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
        VerticalDivider(color = HighDensityBorder, thickness = 1.dp)
    }
}
