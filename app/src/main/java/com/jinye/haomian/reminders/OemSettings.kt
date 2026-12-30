package com.jinye.haomian.reminders

/**
 * Where each OEM ROM keeps its "auto-start / background" switches. Vendors ship no public API
 * and rename or move these activities between releases, so callers probe the brand's known
 * targets in order with startActivity and always fall back to the app details page.
 */
internal object OemSettings {

    enum class Oem { OPLUS, XIAOMI, VIVO, HUAWEI, HONOR, SAMSUNG, MEIZU, OTHER }

    data class Target(
        val packageName: String,
        val className: String? = null,
        val action: String? = null,
        val withAppPackageExtra: Boolean = false,
    )

    private val OPLUS_NAMES = setOf("oppo", "oneplus", "realme")
    private val XIAOMI_NAMES = setOf("xiaomi", "redmi", "poco")
    private val VIVO_NAMES = setOf("vivo", "iqoo")
    private val HONOR_NAMES = setOf("honor")
    private val HUAWEI_NAMES = setOf("huawei")
    private val SAMSUNG_NAMES = setOf("samsung")
    private val MEIZU_NAMES = setOf("meizu")

    fun oemOf(manufacturer: String?, brand: String?): Oem {
        val names = setOf(manufacturer.orEmpty().trim().lowercase(), brand.orEmpty().trim().lowercase())
        return when {
            names.any { it in OPLUS_NAMES } -> Oem.OPLUS
            names.any { it in XIAOMI_NAMES } -> Oem.XIAOMI
            names.any { it in VIVO_NAMES } -> Oem.VIVO
            names.any { it in HONOR_NAMES } -> Oem.HONOR
            names.any { it in HUAWEI_NAMES } -> Oem.HUAWEI
            names.any { it in SAMSUNG_NAMES } -> Oem.SAMSUNG
            names.any { it in MEIZU_NAMES } -> Oem.MEIZU
            else -> Oem.OTHER
        }
    }

    fun autoStartTargets(oem: Oem): List<Target> = when (oem) {
        Oem.OPLUS -> listOf(
            Target("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            Target("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            Target("com.coloros.safecenter", action = "com.coloros.safecenter.startupapp.action.StartupAppListActivity"),
            Target("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
        )
        Oem.XIAOMI -> listOf(
            Target("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        )
        Oem.VIVO -> listOf(
            Target("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            Target("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManagerActivity"),
            Target("com.iqoo.secure", "com.iqoo.secure.safeguard.PurviewTabActivity"),
            Target("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        )
        Oem.HUAWEI -> listOf(
            Target("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            Target("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"),
            Target("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
        )
        Oem.HONOR -> listOf(
            Target("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            Target("com.hihonor.systemmanager", "com.hihonor.systemmanager.appcontrol.activity.StartupAppControlActivity"),
            Target("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            Target("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"),
        )
        Oem.SAMSUNG -> listOf(
            Target("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            Target("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
        )
        Oem.MEIZU -> listOf(
            Target("com.meizu.safe", action = "com.meizu.safe.security.SHOW_APPSEC", withAppPackageExtra = true),
        )
        Oem.OTHER -> emptyList()
    }
}
