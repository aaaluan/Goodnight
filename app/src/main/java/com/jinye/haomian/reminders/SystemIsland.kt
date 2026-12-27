package com.jinye.haomian.reminders

import android.os.Build

/**
 * Which skins draw an Android 16+ Live Update as their island, and what this app adds on each.
 *
 * The platform's promoted ongoing notification is the one path an unregistered app can use on
 * every brand; the vendor-only channels (Xiaomi 焦点通知, vivo 原子通知, Honor 灵动胶囊 API, OPPO
 * 流体云 专用通道) all need a business contract or allowlist. Measured brand quirks:
 * - ColorOS 16 (OPPO / OnePlus / realme) keeps the per-app live alert switch off until the user
 *   turns it on, so `canPostPromotedNotifications()` stays false until then; the switch lives on
 *   the app's notification page and is highlighted with [OPLUS_PROMOTION_SWITCH_KEY].
 * - Samsung's Now Bar (One UI 8.5+) ignores a plain promoted notification and opens for
 *   [SAMSUNG_NOW_BAR_AUTOMATION] extras; One UI 8.0 and older never promote anything.
 * - HyperOS shows the island only from HyperOS 3 on; a plain promoted notification is enough.
 * - Honor's MagicOS greys a small icon that is not a bitmap, so the live post carries a bitmap.
 * - OriginOS / AOSP / Pixel / Motorola / Sony take the plain promoted notification.
 */
internal object SystemIsland {

    enum class Brand { OPLUS, XIAOMI, HONOR, VIVO, SAMSUNG, OTHER }

    enum class Support {
        /** The system shows the reminder as its island once promoted. */
        SUPPORTED,

        /** The skin has an island, but the per-app live update switch is off. */
        NEEDS_USER_SWITCH,

        /** No island on this phone; the reminder falls back to the high-importance notification. */
        UNSUPPORTED,
    }

    data class DeviceFacts(
        val sdkInt: Int,
        val manufacturer: String,
        val brand: String,
        val oneUiVersion: Int?,
        val hyperOsVersion: Int?,
    )

    const val FIRST_LIVE_UPDATES_SDK = 36
    const val ONE_UI_8_5 = 80500
    const val HYPER_OS_3 = 3

    /** AOSP Settings' extra naming the preference row to highlight; ColorOS reads it too. */
    const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"

    /** `PreferenceKey.SHOWN_AS_LIVE_ALERT` in ColorOS's notification manager. */
    const val OPLUS_PROMOTION_SWITCH_KEY = "shown_as_live_alert_enable_key"

    /** Samsung's undocumented Now Bar bypass: the allowlist check is skipped when `automation` is set. */
    const val SAMSUNG_NOW_BAR_AUTOMATION = "android.ongoingActivityNoti.automation"
    const val SAMSUNG_NOW_BAR_AUTOMATION_PACKAGE = "android.ongoingActivityNoti.automationPackage"

    private val OPLUS_NAMES = setOf("oppo", "oneplus", "realme")
    private val XIAOMI_NAMES = setOf("xiaomi", "redmi", "poco")

    fun brandOf(manufacturer: String, brand: String): Brand {
        val names = setOf(manufacturer.trim().lowercase(), brand.trim().lowercase())
        return when {
            names.any { it in OPLUS_NAMES } -> Brand.OPLUS
            names.any { it in XIAOMI_NAMES } -> Brand.XIAOMI
            "honor" in names -> Brand.HONOR
            "vivo" in names -> Brand.VIVO
            "samsung" in names -> Brand.SAMSUNG
            else -> Brand.OTHER
        }
    }

    /** Whether this phone's system can draw a Live Update as a chip or island at all. */
    fun chipAvailable(facts: DeviceFacts): Boolean {
        if (facts.sdkInt < FIRST_LIVE_UPDATES_SDK) return false
        return when (brandOf(facts.manufacturer, facts.brand)) {
            Brand.SAMSUNG -> facts.oneUiVersion == null || facts.oneUiVersion >= ONE_UI_8_5
            Brand.XIAOMI -> facts.hyperOsVersion == null || facts.hyperOsVersion >= HYPER_OS_3
            else -> true
        }
    }

    fun support(facts: DeviceFacts, canPostPromoted: Boolean): Support = when {
        !chipAvailable(facts) -> Support.UNSUPPORTED
        canPostPromoted -> Support.SUPPORTED
        else -> Support.NEEDS_USER_SWITCH
    }

    /** What the brand calls its island, for the settings screen. */
    fun islandName(brand: Brand): String = when (brand) {
        Brand.OPLUS -> "流体云"
        Brand.XIAOMI -> "超级岛"
        Brand.HONOR -> "灵动胶囊"
        Brand.VIVO -> "原子岛"
        Brand.SAMSUNG -> "Now Bar"
        Brand.OTHER -> "实时更新"
    }

    fun needsSamsungNowBarExtras(brand: Brand): Boolean = brand == Brand.SAMSUNG

    fun needsBitmapSmallIcon(brand: Brand): Boolean = brand == Brand.HONOR

    fun promotionSwitchHighlightKey(brand: Brand): String? =
        if (brand == Brand.OPLUS) OPLUS_PROMOTION_SWITCH_KEY else null

    val current: DeviceFacts by lazy {
        DeviceFacts(
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            oneUiVersion = systemProperty("ro.build.version.oneui")?.toIntOrNull(),
            hyperOsVersion = systemProperty("ro.mi.os.version.code")?.toIntOrNull(),
        )
    }

    val currentBrand: Brand
        get() = brandOf(current.manufacturer, current.brand)

    private fun systemProperty(key: String): String? = runCatching {
        val properties = Class.forName("android.os.SystemProperties")
        val get = properties.getMethod("get", String::class.java)
        (get.invoke(null, key) as? String)?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
