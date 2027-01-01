package com.mom.launcher

enum class RiskLevel {
    CRITICAL,
    WARNING,
    SAFE
}

data class RiskAssessment(
    val level: RiskLevel,
    val title: String,
    val message: String
)

object RiskAnalyzer {

    private val safeBloatwareExact = setOf(
        "com.google.android.youtube",
        "com.android.chrome",
        "com.google.android.gm",
        "com.google.android.apps.maps",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.google.android.googlequicksearchbox",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.facebook.orca",
        "com.facebook.mlite"
    )

    private val safeBloatwarePrefixes = listOf(
        "com.google.android.youtube",
        "com.google.android.apps.youtube.",
        "com.chrome.",
        "com.facebook.",
        "com.netflix."
    )

    fun analyze(packageName: String, isSystemApp: Boolean): RiskAssessment {
        val pkg = packageName.lowercase()

        // 1. CRITICAL checks (always checked first)
        if (pkg == "android" || pkg == "com.android.systemui" || pkg.contains("systemui")) {
            return RiskAssessment(
                level = RiskLevel.CRITICAL,
                title = "🔴 خطر حرج جداً (النظام)",
                message = "تجميد هذا التطبيق الأساسي سيعطل شاشة النظام والإشعارات وقد يسبب توقف الهاتف عن الإقلاع (Bootloop). لا يُنصح بتجميده أبداً!"
            )
        }

        if (
            pkg == "com.android.phone" ||
            pkg.contains("telecom") ||
            pkg.contains("telephony") ||
            pkg.contains("dialer") ||
            pkg.contains("incallui") ||
            pkg.contains(".phone")
        ) {
            return RiskAssessment(
                level = RiskLevel.CRITICAL,
                title = "🔴 خطر حرج (المكالمات والشبكة)",
                message = "تجميد هذا التطبيق قد يوقف المكالمات الهاتفية وشبكة الاتصال والإنترنت الخلوي بالكامل."
            )
        }

        if (pkg == "com.android.settings" || pkg.startsWith("com.android.settings.")) {
            return RiskAssessment(
                level = RiskLevel.CRITICAL,
                title = "🔴 خطر حرج (الإعدادات)",
                message = "تجميد تطبيق الإعدادات سيمنعك من الوصول إلى الواي فاي والبلوتوث وإعدادات الهاتف، وقد يصعب إلغاء التجميد لاحقاً."
            )
        }

        if (
            pkg.contains("inputmethod") ||
            pkg.contains("keyboard") ||
            pkg.contains("gboard") ||
            pkg.contains("latinime") ||
            pkg.contains("swiftkey")
        ) {
            return RiskAssessment(
                level = RiskLevel.CRITICAL,
                title = "🔴 خطر حرج (لوحة المفاتيح)",
                message = "تجميد لوحة المفاتيح سيمنعك من الكتابة داخل أي تطبيق أو البحث أو إدخال كلمات المرور."
            )
        }

        if (pkg.contains("packageinstaller")) {
            return RiskAssessment(
                level = RiskLevel.CRITICAL,
                title = "🔴 خطر حرج (مثبّت التطبيقات)",
                message = "تجميد مثبّت الحزم سيمنعك من تثبيت أو إزالة التطبيقات وتحديثاتها مستقبلاً."
            )
        }

        // 2. Known safe bloatware (checked BEFORE warning so e.g. com.netflix.mediaclient isn't matched by "media")
        if (pkg in safeBloatwareExact || safeBloatwarePrefixes.any { pkg.startsWith(it) }) {
            return RiskAssessment(
                level = RiskLevel.SAFE,
                title = "🟢 آمن للتجميد",
                message = "تطبيق إضافي غير أساسي، يمكن تجميده بأمان لتسريع الهاتف وتوفير الذاكرة والبطارية."
            )
        }

        // 3. WARNING checks
        if (
            pkg == "com.google.android.gms" ||
            pkg.startsWith("com.google.android.gms.") ||
            pkg == "com.google.android.gsf" ||
            pkg.startsWith("com.google.android.gsf.")
        ) {
            return RiskAssessment(
                level = RiskLevel.WARNING,
                title = "🟡 تنبيه مهم (خدمات Google)",
                message = "تجميد خدمات Google سيجعل الهاتف أسرع وأخف بشكل ملحوظ، لكن متجر Play وبعض إشعارات التطبيقات ستتوقف. واتساب سيستمر في العمل لكن بدون النسخ الاحتياطي."
            )
        }

        if (pkg == "com.android.vending") {
            return RiskAssessment(
                level = RiskLevel.WARNING,
                title = "🟡 تنبيه (متجر Play)",
                message = "تجميد متجر Google Play سيمنعك من تحميل التطبيقات الجديدة أو تحديثها حتى تقوم بإلغاء التجميد."
            )
        }

        if (pkg.contains("camera")) {
            return RiskAssessment(
                level = RiskLevel.WARNING,
                title = "🟡 تنبيه (الكاميرا)",
                message = "تجميد هذا التطبيق قد يوقف الكاميرا عن العمل أو يمنع التقاط الصور والفيديو."
            )
        }

        if (pkg.contains("contacts")) {
            return RiskAssessment(
                level = RiskLevel.WARNING,
                title = "🟡 تنبيه (جهات الاتصال)",
                message = "تجميد تطبيق جهات الاتصال قد يمنع عرض أسماء المتصلين أو حفظ الأرقام الجديدة."
            )
        }

        if (pkg.contains("mms") || pkg.contains("messaging")) {
            return RiskAssessment(
                level = RiskLevel.WARNING,
                title = "🟡 تنبيه (الرسائل النصية)",
                message = "تجميد هذا التطبيق قد يوقف استقبال وإرسال رسائل SMS/MMS بما فيها رموز التحقق."
            )
        }

        if (pkg.contains("gallery") || pkg.contains("photos") || pkg.contains("media")) {
            return RiskAssessment(
                level = RiskLevel.WARNING,
                title = "🟡 تنبيه (الصور والوسائط)",
                message = "تجميد هذا التطبيق قد يعطل عرض الصور أو الفيديو أو مشاركتها داخل بعض التطبيقات."
            )
        }

        if (isSystemApp) {
            return RiskAssessment(
                level = RiskLevel.WARNING,
                title = "🟡 تنبيه (تطبيق نظام غير معروف)",
                message = "هذا تطبيق نظام غير مصنّف. تجميده قد يؤثر على إحدى ميزات الهاتف. تأكد من ضرورته قبل المتابعة."
            )
        }

        // 4. Regular user apps are SAFE
        return RiskAssessment(
            level = RiskLevel.SAFE,
            title = "🟢 آمن للتجميد",
            message = "تطبيق مستخدم عادي، يمكن تجميده وإعادة تفعيله في أي وقت بدون خطر على النظام."
        )
    }
}
