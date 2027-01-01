package com.mom.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mom.launcher.IconCache
import kotlin.math.abs

private val FallbackPalette = listOf(
    Color(0xFF2563EB),
    Color(0xFF0891B2),
    Color(0xFF059669),
    Color(0xFF7C3AED),
    Color(0xFFD97706),
    Color(0xFFDC2626),
    Color(0xFF4F46E5)
)

@Composable
fun AppIcon(
    packageName: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState(
        initialValue = IconCache.get(packageName),
        key1 = packageName
    ) {
        if (value == null) {
            value = IconCache.loadIcon(context.packageManager, packageName)
        }
    }

    val shape = RoundedCornerShape(16.dp)
    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap,
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = modifier
                .clip(shape)
                .fillMaxSize()
        )
    } else {
        val bgColor = FallbackPalette[abs(packageName.hashCode()) % FallbackPalette.size]
        val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Box(
            modifier = modifier
                .clip(shape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
