package com.mom.launcher

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

data class LauncherApp(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean = false
)

data class FreezerApp(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val isFrozen: Boolean,
    val risk: RiskAssessment
)

object AppRepository {
    const val SELF_PACKAGE = "com.mom.launcher"
    const val ADB_DEVICE_OWNER_CMD =
        "adb shell dpm set-device-owner com.mom.launcher/.MyDeviceAdminReceiver"

    fun isDeviceOwner(context: Context): Boolean {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            dpm?.isDeviceOwnerApp(context.packageName) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun isDefaultHomeApp(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val pm = context.packageManager
            val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolveInfo?.activityInfo?.packageName == context.packageName
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun loadLaunchableApps(context: Context): List<LauncherApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos: List<ResolveInfo> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        } catch (_: Throwable) {
            emptyList()
        }

        val collator = Collator.getInstance().apply {
            strength = Collator.PRIMARY
        }

        val seen = HashSet<String>()
        val result = ArrayList<LauncherApp>(resolveInfos.size)
        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val label = try {
                info.loadLabel(pm).toString().trim().ifEmpty { pkg }
            } catch (_: Throwable) {
                pkg
            }
            val appFlags = info.activityInfo?.applicationInfo?.flags ?: 0
            val isSystemApp = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0
            result.add(LauncherApp(packageName = pkg, label = label, isSystemApp = isSystemApp))
        }

        result.sortWith { a, b -> collator.compare(a.label, b.label) }
        result
    }

    suspend fun loadAllAppsForFreezer(context: Context): List<FreezerApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val admin = MyDeviceAdminReceiver.getComponentName(context)
        val deviceOwner = try {
            dpm?.isDeviceOwnerApp(context.packageName) == true
        } catch (_: Throwable) {
            false
        }

        val installed: List<ApplicationInfo> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(
                    PackageManager.ApplicationInfoFlags.of(PackageManager.MATCH_UNINSTALLED_PACKAGES.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES)
            }
        } catch (_: Throwable) {
            emptyList()
        }

        val collator = Collator.getInstance().apply {
            strength = Collator.PRIMARY
        }

        val result = ArrayList<FreezerApp>(installed.size)
        for (info in installed) {
            val pkg = info.packageName ?: continue
            val label = try {
                info.loadLabel(pm).toString().trim().ifEmpty { pkg }
            } catch (_: Throwable) {
                pkg
            }
            val isSystemApp = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isFrozen = if (deviceOwner && dpm != null) {
                try {
                    dpm.isApplicationHidden(admin, pkg)
                } catch (_: Throwable) {
                    false
                }
            } else {
                false
            }
            val risk = RiskAnalyzer.analyze(pkg, isSystemApp)
            result.add(
                FreezerApp(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystemApp,
                    isFrozen = isFrozen,
                    risk = risk
                )
            )
        }

        result.sortWith { a, b ->
            when {
                a.isFrozen && !b.isFrozen -> -1
                !a.isFrozen && b.isFrozen -> 1
                else -> collator.compare(a.label, b.label)
            }
        }
        result
    }

    fun setAppFrozen(context: Context, packageName: String, freeze: Boolean): Result<Unit> {
        if (packageName == context.packageName || packageName == SELF_PACKAGE) {
            return Result.failure(IllegalArgumentException("لا يمكن تجميد خفيف لانشر نفسه للحماية"))
        }

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return Result.failure(IllegalStateException("تعذر الوصول إلى خدمة إدارة الجهاز"))

        if (!isDeviceOwner(context)) {
            return Result.failure(IllegalStateException("ميزة التجميد تحتاج تفعيل Device Owner عبر ADB"))
        }

        val admin = MyDeviceAdminReceiver.getComponentName(context)
        return try {
            val ok = dpm.setApplicationHidden(admin, packageName, freeze)
            if (ok) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("النظام رفض تغيير حالة هذا التطبيق"))
            }
        } catch (t: Throwable) {
            Result.failure(IllegalStateException(t.localizedMessage ?: "حدث خطأ غير متوقع"))
        }
    }

    fun launchApp(context: Context, packageName: String) {
        try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent == null) {
                Toast.makeText(context, "تعذر فتح هذا التطبيق", Toast.LENGTH_SHORT).show()
                return
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        } catch (_: Throwable) {
            Toast.makeText(context, "حدث خطأ أثناء فتح التطبيق", Toast.LENGTH_SHORT).show()
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, "تعذر فتح معلومات التطبيق", Toast.LENGTH_SHORT).show()
        }
    }

    fun openHomeSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            openSystemSettings(context)
        }
    }

    fun openWallpaperPicker(context: Context) {
        try {
            val picker = Intent(Intent.ACTION_SET_WALLPAPER)
            val chooser = Intent.createChooser(picker, "تغيير خلفية الهاتف").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Throwable) {
            Toast.makeText(context, "تعذر فتح منتقي الخلفية", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSystemSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, "تعذر فتح إعدادات الهاتف", Toast.LENGTH_SHORT).show()
        }
    }
}
