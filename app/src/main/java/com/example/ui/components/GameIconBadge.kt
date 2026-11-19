package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GameIconBadge(
    presetIndex: Int,
    title: String,
    modifier: Modifier = Modifier,
    packageName: String? = null,
    size: Dp = 54.dp,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var appIconBitmap by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(packageName) {
        if (!packageName.isNullOrBlank()) {
            val loaded = withContext(Dispatchers.IO) {
                try {
                    val drawable: Drawable = context.packageManager.getApplicationIcon(packageName)
                    drawable.toBitmap(width = 128, height = 128).asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
            appIconBitmap = loaded
        } else {
            appIconBitmap = null
        }
    }

    val (gradientColors, iconVector) = when (Math.floorMod(presetIndex, 6)) {
        0 -> Pair(listOf(Color(0xFFFF6D00), Color(0xFFB71C1C)), Icons.Default.PlayArrow)
        1 -> Pair(listOf(Color(0xFF795548), Color(0xFF3E2723)), Icons.Default.Adjust)
        2 -> Pair(listOf(Color(0xFF00BFA5), Color(0xFF004D40)), Icons.Default.Hexagon)
        3 -> Pair(listOf(Color(0xFF2979FF), Color(0xFF0D47A1)), Icons.Default.Bolt)
        4 -> Pair(listOf(Color(0xFF9C27B0), Color(0xFF4A148C)), Icons.Default.SportsEsports)
        else -> Pair(listOf(Color(0xFF00C853), Color(0xFF1B5E20)), Icons.Default.RocketLaunch)
    }

    val shape = RoundedCornerShape(14.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .border(1.dp, Color.White.copy(alpha = 0.2f), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        val bitmap = appIconBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = iconVector,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}
