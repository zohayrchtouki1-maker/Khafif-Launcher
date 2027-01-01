package com.mom.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mom.launcher.AppRepository
import com.mom.launcher.DrawerThemeOption
import com.mom.launcher.LauncherApp
import com.mom.launcher.LauncherSettings
import com.mom.launcher.ui.components.AppIcon

@Composable
fun AppDrawerScreen(
    allApps: List<LauncherApp>,
    settings: LauncherSettings,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onAppLongPress: (LauncherApp) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = true) { onClose() }

    val (bgColor, textColor, mutedColor, fieldBg, fieldBorder) = when (settings.drawerTheme) {
        DrawerThemeOption.DARK -> DrawerColors(
            bg = Color(0xFF10141C).copy(alpha = 0.94f),
            text = Color(0xFFF1F5F9),
            muted = Color(0xFF94A3B8),
            fieldBg = Color(0xFF1E2636),
            fieldBorder = Color(0xFF334155)
        )
        DrawerThemeOption.LIGHT -> DrawerColors(
            bg = Color(0xFFF4F6FA).copy(alpha = 0.96f),
            text = Color(0xFF0F172A),
            muted = Color(0xFF475569),
            fieldBg = Color(0xFFFFFFFF),
            fieldBorder = Color(0xFFCBD5E1)
        )
        DrawerThemeOption.AMOLED -> DrawerColors(
            bg = Color(0xFF000000),
            text = Color(0xFFF8FAFC),
            muted = Color(0xFF94A3B8),
            fieldBg = Color(0xFF111318),
            fieldBorder = Color(0xFF272C36)
        )
    }

    val query = searchQuery.trim().lowercase()
    val filteredApps = remember(allApps, query) {
        if (query.isEmpty()) {
            allApps
        } else {
            allApps.filter { app ->
                app.label.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
            }
        }
    }

    val showSettingsShortcut = remember(query) {
        query.isEmpty() ||
            "إعدادات اللانشر".contains(query) ||
            "اعدادات".contains(query) ||
            "لانشر".contains(query) ||
            "settings".contains(query)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top swipe-down handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClose)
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
                            if (!triggered && totalDrag > 60f) {
                                triggered = true
                                onClose()
                            }
                        }
                    )
                }
                .padding(top = 8.dp, bottom = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(mutedColor.copy(alpha = 0.5f))
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "إغلاق درج التطبيقات",
                    tint = mutedColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Top Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            placeholder = {
                Text(
                    text = "بحث في التطبيقات...",
                    color = mutedColor,
                    fontSize = 15.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = mutedColor
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "مسح البحث",
                            tint = mutedColor
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = fieldBg,
                unfocusedContainerColor = fieldBg,
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                focusedBorderColor = Color(0xFF4F9CF9),
                unfocusedBorderColor = fieldBorder
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        if (filteredApps.isEmpty() && !showSettingsShortcut) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد تطبيقات مطابقة",
                    color = mutedColor,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(settings.gridColumns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showSettingsShortcut) {
                    item(key = "__khafif_launcher_settings__") {
                        LauncherSettingsShortcutTile(
                            iconSizeDp = settings.iconSize.dpValue,
                            showLabel = settings.showLabels,
                            textColor = textColor,
                            onClick = onOpenSettings
                        )
                    }
                }

                items(
                    items = filteredApps,
                    key = { it.packageName }
                ) { app ->
                    DrawerAppItem(
                        app = app,
                        iconSizeDp = settings.iconSize.dpValue,
                        showLabel = settings.showLabels,
                        textColor = textColor,
                        onClick = { AppRepository.launchApp(context, app.packageName) },
                        onLongClick = { onAppLongPress(app) }
                    )
                }
            }
        }
    }
}

private data class DrawerColors(
    val bg: Color,
    val text: Color,
    val muted: Color,
    val fieldBg: Color,
    val fieldBorder: Color
)

@Composable
private fun LauncherSettingsShortcutTile(
    iconSizeDp: Int,
    showLabel: Boolean,
    textColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(iconSizeDp.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF2563EB)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "إعدادات اللانشر",
                tint = Color.White,
                modifier = Modifier.size((iconSizeDp * 0.52f).dp)
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "إعدادات اللانشر",
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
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
private fun DrawerAppItem(
    app: LauncherApp,
    iconSizeDp: Int,
    showLabel: Boolean,
    textColor: Color,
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
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
        }
    }
}
