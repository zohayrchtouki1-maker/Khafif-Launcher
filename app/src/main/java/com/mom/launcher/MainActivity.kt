package com.mom.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mom.launcher.ui.AppDrawerScreen
import com.mom.launcher.ui.FreezerScreen
import com.mom.launcher.ui.HomeScreen
import com.mom.launcher.ui.LauncherSettingsScreen
import com.mom.launcher.ui.components.AppContextMenuDialog
import com.mom.launcher.ui.components.RiskWarningDialog
import com.mom.launcher.ui.theme.KhafifLauncherTheme
import kotlinx.coroutines.launch

private enum class LauncherRoute {
    HOME,
    SETTINGS,
    FREEZER
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            KhafifLauncherTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val scope = rememberCoroutineScope()

                var route by rememberSaveable { mutableStateOf(LauncherRoute.HOME) }
                var isDrawerOpen by rememberSaveable { mutableStateOf(false) }

                var settings by remember { mutableStateOf(LauncherPreferences.loadSettings(context)) }
                var allLaunchableApps by remember { mutableStateOf<List<LauncherApp>>(emptyList()) }
                var homePackageList by remember { mutableStateOf<List<String>>(emptyList()) }
                var dockPackageList by remember { mutableStateOf<List<String>>(emptyList()) }

                var freezerApps by remember { mutableStateOf<List<FreezerApp>>(emptyList()) }
                var isDeviceOwner by remember { mutableStateOf(AppRepository.isDeviceOwner(context)) }
                var isDefaultHome by remember { mutableStateOf(AppRepository.isDefaultHomeApp(context)) }
                var isFreezerLoading by remember { mutableStateOf(false) }

                var contextMenuApp by remember { mutableStateOf<LauncherApp?>(null) }
                var pendingFreezeApp by remember { mutableStateOf<Pair<LauncherApp, RiskAssessment>?>(null) }

                fun refreshLauncherData() {
                    scope.launch {
                        val loaded = AppRepository.loadLaunchableApps(context)
                        allLaunchableApps = loaded
                        val (homePkgs, dockPkgs) = LauncherPreferences.loadPinnedPackages(context, loaded)
                        homePackageList = homePkgs
                        dockPackageList = dockPkgs
                        isDeviceOwner = AppRepository.isDeviceOwner(context)
                        isDefaultHome = AppRepository.isDefaultHomeApp(context)
                    }
                }

                fun refreshFreezer() {
                    scope.launch {
                        isFreezerLoading = true
                        isDeviceOwner = AppRepository.isDeviceOwner(context)
                        freezerApps = AppRepository.loadAllAppsForFreezer(context)
                        isFreezerLoading = false
                    }
                }

                fun executeFreeze(app: LauncherApp) {
                    val result = AppRepository.setAppFrozen(context, app.packageName, freeze = true)
                    result.onSuccess {
                        Toast.makeText(context, "تم تجميد ${app.label}", Toast.LENGTH_SHORT).show()
                        refreshLauncherData()
                        refreshFreezer()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "تعذر تجميد التطبيق",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                // Initial load
                LaunchedEffect(Unit) {
                    refreshLauncherData()
                    refreshFreezer()
                }

                // Refresh on lifecycle ON_RESUME
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            refreshLauncherData()
                            if (route == LauncherRoute.FREEZER || route == LauncherRoute.SETTINGS) {
                                refreshFreezer()
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                // Auto-refresh on package add/remove/change
                DisposableEffect(context) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(ctx: Context?, intent: Intent?) {
                            val changedPkg = intent?.data?.schemeSpecificPart
                            if (!changedPkg.isNullOrEmpty()) {
                                IconCache.remove(changedPkg)
                            }
                            refreshLauncherData()
                            if (route == LauncherRoute.FREEZER || route == LauncherRoute.SETTINGS) {
                                refreshFreezer()
                            }
                        }
                    }
                    val filter = IntentFilter().apply {
                        addAction(Intent.ACTION_PACKAGE_ADDED)
                        addAction(Intent.ACTION_PACKAGE_REMOVED)
                        addAction(Intent.ACTION_PACKAGE_CHANGED)
                        addDataScheme("package")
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

                val appByPkg = remember(allLaunchableApps) {
                    allLaunchableApps.associateBy { it.packageName }
                }
                val homeApps = remember(homePackageList, appByPkg) {
                    homePackageList.mapNotNull { appByPkg[it] }
                }
                val dockApps = remember(dockPackageList, appByPkg) {
                    dockPackageList.mapNotNull { appByPkg[it] }.take(LauncherPreferences.MAX_DOCK_APPS)
                }
                val frozenCount = remember(freezerApps) {
                    freezerApps.count { it.isFrozen }
                }

                when (route) {
                    LauncherRoute.HOME -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HomeScreen(
                                homeApps = homeApps,
                                dockApps = dockApps,
                                settings = settings,
                                onOpenDrawer = { isDrawerOpen = true },
                                onOpenSettings = {
                                    isDrawerOpen = false
                                    refreshFreezer()
                                    route = LauncherRoute.SETTINGS
                                },
                                onAppLongPress = { app -> contextMenuApp = app }
                            )

                            AnimatedVisibility(
                                visible = isDrawerOpen,
                                enter = slideInVertically(
                                    initialOffsetY = { it / 2 },
                                    animationSpec = tween(220)
                                ) + fadeIn(tween(180)),
                                exit = slideOutVertically(
                                    targetOffsetY = { it / 2 },
                                    animationSpec = tween(180)
                                ) + fadeOut(tween(150))
                            ) {
                                AppDrawerScreen(
                                    allApps = allLaunchableApps,
                                    settings = settings,
                                    onClose = { isDrawerOpen = false },
                                    onOpenSettings = {
                                        isDrawerOpen = false
                                        refreshFreezer()
                                        route = LauncherRoute.SETTINGS
                                    },
                                    onAppLongPress = { app -> contextMenuApp = app }
                                )
                            }
                        }
                    }

                    LauncherRoute.SETTINGS -> {
                        LauncherSettingsScreen(
                            settings = settings,
                            isDeviceOwner = isDeviceOwner,
                            isDefaultHome = isDefaultHome,
                            frozenCount = frozenCount,
                            onUpdateSettings = { updated ->
                                settings = updated
                                LauncherPreferences.saveSettings(context, updated)
                            },
                            onOpenFreezer = {
                                refreshFreezer()
                                route = LauncherRoute.FREEZER
                            },
                            onBack = {
                                route = LauncherRoute.HOME
                                refreshLauncherData()
                            }
                        )
                    }

                    LauncherRoute.FREEZER -> {
                        FreezerScreen(
                            apps = freezerApps,
                            isDeviceOwner = isDeviceOwner,
                            isLoading = isFreezerLoading,
                            onRefresh = {
                                refreshFreezer()
                                refreshLauncherData()
                            },
                            onBack = {
                                route = LauncherRoute.HOME
                                refreshLauncherData()
                            }
                        )
                    }
                }

                // Shared Long-Press App Context Menu
                val selectedApp = contextMenuApp
                if (selectedApp != null) {
                    val isPinnedOnHome = selectedApp.packageName in homePackageList
                    val isPinnedInDock = selectedApp.packageName in dockPackageList

                    AppContextMenuDialog(
                        app = selectedApp,
                        isPinnedOnHome = isPinnedOnHome,
                        isPinnedInDock = isPinnedInDock,
                        onToggleHomePin = {
                            val updated = if (isPinnedOnHome) {
                                homePackageList - selectedApp.packageName
                            } else {
                                homePackageList + selectedApp.packageName
                            }
                            homePackageList = updated
                            LauncherPreferences.saveHomePackages(context, updated)
                            Toast.makeText(
                                context,
                                if (isPinnedOnHome) "تمت الإزالة من الشاشة الرئيسية" else "تم التثبيت في الشاشة الرئيسية",
                                Toast.LENGTH_SHORT
                            ).show()
                            contextMenuApp = null
                        },
                        onToggleDockPin = {
                            if (!isPinnedInDock && dockPackageList.size >= LauncherPreferences.MAX_DOCK_APPS) {
                                Toast.makeText(
                                    context,
                                    "الشريط السفلي ممتلئ (الحد الأقصى ${LauncherPreferences.MAX_DOCK_APPS} تطبيقات)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val updated = if (isPinnedInDock) {
                                    dockPackageList - selectedApp.packageName
                                } else {
                                    dockPackageList + selectedApp.packageName
                                }
                                dockPackageList = updated
                                LauncherPreferences.saveDockPackages(context, updated)
                                Toast.makeText(
                                    context,
                                    if (isPinnedInDock) "تمت الإزالة من الشريط السفلي" else "تم التثبيت في الشريط السفلي",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            contextMenuApp = null
                        },
                        onFreezeApp = {
                            contextMenuApp = null
                            val assessment = RiskAnalyzer.analyze(
                                selectedApp.packageName,
                                selectedApp.isSystemApp
                            )
                            if (assessment.level == RiskLevel.SAFE) {
                                executeFreeze(selectedApp)
                            } else {
                                pendingFreezeApp = selectedApp to assessment
                            }
                        },
                        onOpenAppInfo = {
                            contextMenuApp = null
                            AppRepository.openAppInfo(context, selectedApp.packageName)
                        },
                        onDismiss = { contextMenuApp = null }
                    )
                }

                // Risk Analyzer Confirmation Dialog for Freezing from Home/Drawer
                val riskTarget = pendingFreezeApp
                if (riskTarget != null) {
                    val (app, assessment) = riskTarget
                    RiskWarningDialog(
                        appLabel = app.label,
                        packageName = app.packageName,
                        risk = assessment,
                        onConfirmFreeze = {
                            pendingFreezeApp = null
                            executeFreeze(app)
                        },
                        onDismiss = { pendingFreezeApp = null }
                    )
                }
            }
        }
    }
}
