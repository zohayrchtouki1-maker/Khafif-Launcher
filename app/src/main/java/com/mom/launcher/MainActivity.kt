package com.mom.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mom.launcher.ui.FreezerScreen
import com.mom.launcher.ui.HomeScreen
import com.mom.launcher.ui.theme.KhafifLauncherTheme
import kotlinx.coroutines.launch

private enum class LauncherRoute {
    HOME,
    FREEZER
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                var homeApps by remember { mutableStateOf<List<LauncherApp>>(emptyList()) }
                var freezerApps by remember { mutableStateOf<List<FreezerApp>>(emptyList()) }
                var isDeviceOwner by remember { mutableStateOf(AppRepository.isDeviceOwner(context)) }
                var isHomeLoading by remember { mutableStateOf(true) }
                var isFreezerLoading by remember { mutableStateOf(false) }

                fun refreshHome() {
                    scope.launch {
                        isHomeLoading = homeApps.isEmpty()
                        homeApps = AppRepository.loadLaunchableApps(context)
                        isHomeLoading = false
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

                // Initial load
                LaunchedEffect(Unit) {
                    refreshHome()
                }

                // Refresh on lifecycle ON_RESUME
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            refreshHome()
                            if (route == LauncherRoute.FREEZER) {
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
                            refreshHome()
                            if (route == LauncherRoute.FREEZER) {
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

                when (route) {
                    LauncherRoute.HOME -> {
                        HomeScreen(
                            apps = homeApps,
                            isLoading = isHomeLoading,
                            onOpenFreezer = {
                                route = LauncherRoute.FREEZER
                                refreshFreezer()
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
                                refreshHome()
                            },
                            onBack = {
                                route = LauncherRoute.HOME
                                refreshHome()
                            }
                        )
                    }
                }
            }
        }
    }
}
