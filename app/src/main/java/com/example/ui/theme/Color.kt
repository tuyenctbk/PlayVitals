package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Tactical Telemetry Obsidian Palette
val ColorHighDensityCanvas = Color(0xFF080A0F)
val ColorHighDensityCard = Color(0xFF121621)
val ColorHighDensityCardElevated = Color(0xFF1B2132)
val ColorHighDensityBorder = Color(0xFF283148)

val AccentLavender = Color(0xFFD0BCFF)
val AccentPurple = Color(0xFF6366F1)
val AccentPurpleDark = Color(0xFF1E1B4B)
val AccentPurpleLight = Color(0xFFE0E7FF)
val AccentPurpleContainer = Color(0xFF312E81)

val StatusGreen = Color(0xFF00E676)
val WarningOrange = Color(0xFFFF9100)
val CriticalRed = Color(0xFFFF3B5C)

val NeonGreen = StatusGreen
val NeonGreenDim = Color(0xFF00C853)
val NeonGreenSubtle = Color(0x2600E676)
val NeonCyan = Color(0xFF00E5FF)
val WarningAmber = WarningOrange

// Gradient stops
val GlowPurpleStart = AccentLavender
val GlowPurpleEnd = AccentPurple
val GlowGreenStart = StatusGreen
val GlowGreenEnd = NeonCyan

// Adaptive Color Aliases resolving via MaterialTheme
val HighDensityCanvas: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background

val HighDensityCard: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface

val HighDensityCardElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceVariant

val HighDensityBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.outline

val DarkCanvas: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background

val DarkSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface

val DarkSurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceVariant

val DarkBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.outline

val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurface

val TextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val TextTertiary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

val TextNeon: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

val ChartGridLine: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

val AdaptiveAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

val AdaptivePositive: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.secondary

val AdaptiveCyan: Color
    @Composable
    @ReadOnlyComposable
    get() = if (MaterialTheme.colorScheme.surface == Color(0xFFFFFFFF)) {
        Color(0xFF0284C7)
    } else {
        NeonCyan
    }

