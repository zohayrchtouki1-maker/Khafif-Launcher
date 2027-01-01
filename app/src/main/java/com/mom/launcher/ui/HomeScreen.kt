package com.mom.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mom.launcher.AppRepository
import com.mom.launcher.LauncherApp
import com.mom.launcher.LauncherSettings
import com.mom.launcher.ui.components.AppIcon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WallpaperTextShadow = Shadow(
    color = Color(0xCC000000),
    offset = Offset(0f, 2f),
    blurRadius = 8f
)

@Composable
fun HomeScreen(
    homeApps: List<LauncherApp>,
    dockApps: List<LauncherApp>,
    settings: LauncherSettings,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onAppLongPress: (LauncherApp) -> Unit
) {
    val context = LocalContext.current

    // Pressing Back on Home never exits the launcher
    BackHandler(enabled = true) { }

    // Live clock state updated via ACTION_TIME_TICK
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Throwable) {
                // Already unregistered
            }
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val dateFormat = remember { SimpleDateFormat("EEEE، d MMMM", Locale("ar")) }
    val currentDate = remember(nowMillis) { Date(nowMillis) }
    val formattedTime = timeFormat.format(currentDate)
    val formattedDate = dateFormat.format(currentDate)

    // Subtle top/bottom gradient scrim so white text stays crisp over any wallpaper
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x55000000),
                        Color(0x18000000),
                        Color(0x55000000)
                    )
                )
            )
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { onOpenSettings() })
            }
            .pointerInput(Unit) {
                var totalDrag = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        triggered = false
                    },
                    onDragEnd = {
                        totalDrag = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                        if (!triggered && totalDrag < -60f) {
                            triggered = true
                            onOpenDrawer()
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Top Clock & Date Widget
            if (settings.showClock) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp, bottom = 12.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formattedTime,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 62.sp,
                            fontWeight = FontWeight.Light,
                            shadow = WallpaperTextShadow
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formattedDate,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = WallpaperTextShadow
                        )
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }

            // 2. Home Screen Pinned App Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (homeApps.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "اسحب للأعلى لفتح درج التطبيقات",
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                shadow = WallpaperTextShadow
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "اضغط مطولاً على الخلفية لفتح إعدادات اللانشر",
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.sp,
                                shadow = WallpaperTextShadow
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(settings.gridColumns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(
                            items = homeApps,
                            key = { it.packageName }
                        ) { app ->
                            HomeAppItem(
                                app = app,
                                iconSizeDp = settings.iconSize.dpValue,
                                showLabel = settings.showLabels,
                                onClick = { AppRepository.launchApp(context, app.packageName) },
                                onLongClick = { onAppLongPress(app) }
                            )
                        }
                    }
                }
            }

            // 3. Subtle ^ Swipe-Up Handle above Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDrawer)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "درج التطبيقات",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(28.dp)
                )
            }

            // 4. Classic Translucent Rounded Bottom Dock
            if (dockApps.isNotEmpty()) {
                val dockShape = RoundedCornerShape(28.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 14.dp)
                        .clip(dockShape)
                        .background(Color(0xFF141820).copy(alpha = 0.62f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.14f),
                            shape = dockShape
                        )
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (app in dockApps) {
                        DockAppItem(
                            app = app,
                            iconSizeDp = settings.iconSize.dpValue.coerceAtMost(54),
                            onClick = { AppRepository.launchApp(context, app.packageName) },
                            onLongClick = { onAppLongPress(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppItem(
    app: LauncherApp,
    iconSizeDp: Int,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(
            packageName = app.packageName,
            label = app.label,
            modifier = Modifier.size(iconSizeDp.dp)
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = WallpaperTextShadow
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockAppItem(
    app: LauncherApp,
    iconSizeDp: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            packageName = app.packageName,
            label = app.label,
            modifier = Modifier.size(iconSizeDp.dp)
        )
    }
}
