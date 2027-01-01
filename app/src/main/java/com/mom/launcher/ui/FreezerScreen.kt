package com.mom.launcher.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mom.launcher.AppRepository
import com.mom.launcher.FreezerApp
import com.mom.launcher.RiskLevel
import com.mom.launcher.ui.components.AppIcon

private enum class FreezerFilter(val label: String) {
    ALL("الكل"),
    FROZEN("مجمدة"),
    USER("تطبيقاتي"),
    SYSTEM("النظام")
}

private val ColorGreen = Color(0xFF22C55E)
private val ColorGreenBg = Color(0xFF143523)
private val ColorAmber = Color(0xFFF59E0B)
private val ColorAmberBg = Color(0xFF3A2B0E)
private val ColorRed = Color(0xFFEF4444)
private val ColorRedBg = Color(0xFF3B1517)
private val ColorIce = Color(0xFF38BDF8)
private val ColorIceBg = Color(0xFF102A3A)

@Composable
fun FreezerScreen(
    apps: List<FreezerApp>,
    isDeviceOwner: Boolean,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(FreezerFilter.ALL) }
    var pendingRiskApp by remember { mutableStateOf<FreezerApp?>(null) }

    BackHandler(enabled = true) { onBack() }

    val filteredApps = remember(apps, searchQuery, selectedFilter) {
        val query = searchQuery.trim().lowercase()
        apps.filter { app ->
            val matchesFilter = when (selectedFilter) {
                FreezerFilter.ALL -> true
                FreezerFilter.FROZEN -> app.isFrozen
                FreezerFilter.USER -> !app.isSystemApp
                FreezerFilter.SYSTEM -> app.isSystemApp
            }
            val matchesQuery = query.isEmpty() ||
                app.label.lowercase().contains(query) ||
                app.packageName.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
    }

    fun applyFreezeChange(app: FreezerApp, freeze: Boolean) {
        val result = AppRepository.setAppFrozen(context, app.packageName, freeze)
        result.onSuccess {
            val message = if (freeze) "تم تجميد ${app.label}" else "تم إلغاء تجميد ${app.label}"
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            onRefresh()
        }.onFailure { err ->
            Toast.makeText(
                context,
                err.message ?: "تعذر تغيير حالة التطبيق",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
                text = "تجميد التطبيقات",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "تحديث",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Device Owner status card
        DeviceOwnerStatusBanner(
            isDeviceOwner = isDeviceOwner,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Fast search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = {
                Text(
                    text = "ابحث بالاسم أو اسم الحزمة...",
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "مسح البحث"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(FreezerFilter.entries) { filter ->
                val count = when (filter) {
                    FreezerFilter.ALL -> apps.size
                    FreezerFilter.FROZEN -> apps.count { it.isFrozen }
                    FreezerFilter.USER -> apps.count { !it.isSystemApp }
                    FreezerFilter.SYSTEM -> apps.count { it.isSystemApp }
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = {
                        Text(
                            text = "${filter.label} ($count)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (isLoading && apps.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد تطبيقات مطابقة للبحث",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredApps,
                    key = { it.packageName }
                ) { app ->
                    FreezerAppRow(
                        app = app,
                        isSelf = app.packageName == context.packageName ||
                            app.packageName == AppRepository.SELF_PACKAGE,
                        onToggleFreeze = {
                            if (app.isFrozen) {
                                applyFreezeChange(app, freeze = false)
                            } else if (app.risk.level == RiskLevel.SAFE) {
                                applyFreezeChange(app, freeze = true)
                            } else {
                                pendingRiskApp = app
                            }
                        }
                    )
                }
            }
        }
    }

    val riskDialogApp = pendingRiskApp
    if (riskDialogApp != null) {
        val isCritical = riskDialogApp.risk.level == RiskLevel.CRITICAL
        AlertDialog(
            onDismissRequest = { pendingRiskApp = null },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (isCritical) ColorRed else ColorAmber,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = riskDialogApp.risk.title,
                    color = if (isCritical) ColorRed else ColorAmber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = riskDialogApp.label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = riskDialogApp.packageName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = riskDialogApp.risk.message,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = riskDialogApp
                        pendingRiskApp = null
                        applyFreezeChange(target, freeze = true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ColorRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "جمدو على مسؤوليتي",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRiskApp = null }) {
                    Text(
                        text = "إلغاء",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun DeviceOwnerStatusBanner(
    isDeviceOwner: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isDeviceOwner) ColorGreenBg else ColorRedBg
    val fgColor = if (isDeviceOwner) ColorGreen else ColorRed

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bgColor,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isDeviceOwner) {
                    "Device Owner: مفعل ✅"
                } else {
                    "Device Owner: غير مفعل ❌ (خاص ADB)"
                },
                color = fgColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            if (!isDeviceOwner) {
                Text(
                    text = "adb shell dpm set-device-owner com.mom.launcher/.MyDeviceAdminReceiver",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun FreezerAppRow(
    app: FreezerApp,
    isSelf: Boolean,
    onToggleFreeze: () -> Unit
) {
    val (riskLabel, riskFg, riskBg) = when (app.risk.level) {
        RiskLevel.CRITICAL -> Triple("🔴 حرج", ColorRed, ColorRedBg)
        RiskLevel.WARNING -> Triple("🟡 تنبيه", ColorAmber, ColorAmberBg)
        RiskLevel.SAFE -> Triple("🟢 آمن", ColorGreen, ColorGreenBg)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(
                packageName = app.packageName,
                label = app.label,
                modifier = Modifier.size(46.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = riskLabel, fg = riskFg, bg = riskBg)
                    if (app.isFrozen) {
                        StatusPill(text = "❄️ مجمد", fg = ColorIce, bg = ColorIceBg)
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            when {
                isSelf -> {
                    StatusPill(
                        text = "🛡️ محمي",
                        fg = MaterialTheme.colorScheme.onSurfaceVariant,
                        bg = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                app.isFrozen -> {
                    Button(
                        onClick = onToggleFreeze,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ColorGreenBg,
                            contentColor = ColorGreen
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "إلغاء التجميد",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                else -> {
                    Button(
                        onClick = onToggleFreeze,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "تجميد",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    fg: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
