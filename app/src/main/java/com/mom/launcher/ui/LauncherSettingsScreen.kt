package com.mom.launcher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mom.launcher.AppRepository
import com.mom.launcher.DrawerThemeOption
import com.mom.launcher.IconSizeOption
import com.mom.launcher.LauncherSettings

private val GreenOk = Color(0xFF22C55E)
private val RedOff = Color(0xFFEF4444)
private val IceBlue = Color(0xFF38BDF8)
private val IceBlueBg = Color(0xFF102A3A)

@Composable
fun LauncherSettingsScreen(
    settings: LauncherSettings,
    isDeviceOwner: Boolean,
    isDefaultHome: Boolean,
    frozenCount: Int,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onOpenFreezer: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAdbBox by remember { mutableStateOf(!isDeviceOwner) }

    BackHandler(enabled = true) { onBack() }

    fun copyAdbCommand() {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("ADB Command", AppRepository.ADB_DEVICE_OWNER_CMD)
            clipboard?.setPrimaryClip(clip)
            Toast.makeText(context, "تم نسخ أمر ADB", Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
            Toast.makeText(context, "تعذر النسخ", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "إعدادات اللانشر",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 3 preview / prominent App Freezer card at bottom or highlighted
            // Keep exact requested order: 1. Permissions, 2. Customization, 3. App Freezer

            // 1. الصلاحيات والأذونات
            item {
                SectionHeader(title = "1. الصلاحيات والأذونات")
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Device Owner Status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "حالة مالك الجهاز (Device Owner)",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (isDeviceOwner) "مفعل ✅" else "غير مفعل ❌",
                                    color = if (isDeviceOwner) GreenOk else RedOff,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { showAdbBox = !showAdbBox },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (showAdbBox) "إخفاء الأمر" else "أمر ADB",
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (showAdbBox) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = AppRepository.ADB_DEVICE_OWNER_CMD,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp
                                    )
                                    Button(
                                        onClick = { copyAdbCommand() },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(text = "📋 نسخ الأمر", fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        // Default Home App
                        SettingsActionRow(
                            title = "اللانشر الافتراضي",
                            subtitle = if (isDefaultHome) "خفيف لانشر هو الافتراضي ✅" else "غير معيّن كافتراضي ❌",
                            subtitleColor = if (isDefaultHome) GreenOk else MaterialTheme.colorScheme.onSurfaceVariant,
                            buttonText = "تعيين",
                            onClick = { AppRepository.openHomeSettings(context) }
                        )

                        SettingsDivider()

                        // Wallpaper Picker
                        SettingsActionRow(
                            title = "تغيير خلفية الهاتف",
                            subtitle = "اختر خلفية النظام التي تظهر خلف التطبيقات",
                            buttonText = "🖼️ اختيار",
                            onClick = { AppRepository.openWallpaperPicker(context) }
                        )

                        SettingsDivider()

                        // System Settings
                        SettingsActionRow(
                            title = "إعدادات الهاتف",
                            subtitle = "الوصول السريع لإعدادات النظام",
                            buttonText = "⚙️ فتح",
                            onClick = { AppRepository.openSystemSettings(context) }
                        )
                    }
                }
            }

            // 2. التخصيص والمظهر
            item {
                SectionHeader(title = "2. التخصيص والمظهر")
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Grid Columns
                        Text(
                            text = "عدد الأعمدة",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4, 5).forEach { cols ->
                                FilterChip(
                                    selected = settings.gridColumns == cols,
                                    onClick = {
                                        onUpdateSettings(settings.copy(gridColumns = cols))
                                    },
                                    label = { Text("$cols أعمدة") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        SettingsDivider()

                        // Icon Size
                        Text(
                            text = "حجم الأيقونات",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconSizeOption.entries.forEach { sizeOption ->
                                FilterChip(
                                    selected = settings.iconSize == sizeOption,
                                    onClick = {
                                        onUpdateSettings(settings.copy(iconSize = sizeOption))
                                    },
                                    label = { Text(sizeOption.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        SettingsDivider()

                        // Show Clock Widget
                        SettingsSwitchRow(
                            title = "إظهار الساعة والتاريخ",
                            checked = settings.showClock,
                            onCheckedChange = {
                                onUpdateSettings(settings.copy(showClock = it))
                            }
                        )

                        SettingsDivider()

                        // Show App Labels
                        SettingsSwitchRow(
                            title = "إظهار أسماء التطبيقات",
                            checked = settings.showLabels,
                            onCheckedChange = {
                                onUpdateSettings(settings.copy(showLabels = it))
                            }
                        )

                        SettingsDivider()

                        // Drawer Theme
                        Text(
                            text = "مظهر درج التطبيقات",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DrawerThemeOption.entries.forEach { themeOption ->
                                FilterChip(
                                    selected = settings.drawerTheme == themeOption,
                                    onClick = {
                                        onUpdateSettings(settings.copy(drawerTheme = themeOption))
                                    },
                                    label = { Text(themeOption.label, fontSize = 13.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 3. تجميد التطبيقات
            item {
                SectionHeader(title = "3. تجميد التطبيقات")
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = IceBlueBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenFreezer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "❄️ إدارة وتجميد التطبيقات",
                                color = IceBlue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "التطبيقات المجمدة حالياً: $frozenCount",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenFreezer,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IceBlue,
                                contentColor = Color(0xFF062030)
                            )
                        ) {
                            Text(text = "فتح", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    )
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    buttonText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text(
                text = subtitle,
                color = subtitleColor,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(text = buttonText, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
