package com.jinye.haomian.reminders

import com.jinye.haomian.reminders.SystemIsland.Brand
import com.jinye.haomian.reminders.SystemIsland.DeviceFacts
import com.jinye.haomian.reminders.SystemIsland.Support
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemIslandTest {

    private fun facts(
        sdkInt: Int = 36,
        manufacturer: String = "Google",
        brand: String = "google",
        oneUiVersion: Int? = null,
        hyperOsVersion: Int? = null,
    ) = DeviceFacts(sdkInt, manufacturer, brand, oneUiVersion, hyperOsVersion)

    @Test
    fun oplusBrandsDetectedFromEitherField() {
        assertEquals(Brand.OPLUS, SystemIsland.brandOf("OPPO", "OPPO"))
        assertEquals(Brand.OPLUS, SystemIsland.brandOf("OnePlus", "OnePlus"))
        assertEquals(Brand.OPLUS, SystemIsland.brandOf("realme", "realme"))
        assertEquals(Brand.OPLUS, SystemIsland.brandOf("unknown", "OnePlus"))
    }

    @Test
    fun xiaomiBrandsDetectedCaseInsensitively() {
        assertEquals(Brand.XIAOMI, SystemIsland.brandOf("Xiaomi", "Xiaomi"))
        assertEquals(Brand.XIAOMI, SystemIsland.brandOf("Xiaomi", "Redmi"))
        assertEquals(Brand.XIAOMI, SystemIsland.brandOf("Xiaomi", "POCO"))
        assertEquals(Brand.XIAOMI, SystemIsland.brandOf("poco", "poco"))
    }

    @Test
    fun honorVivoSamsungAndOthersDetected() {
        assertEquals(Brand.HONOR, SystemIsland.brandOf("HONOR", "HONOR"))
        assertEquals(Brand.VIVO, SystemIsland.brandOf("vivo", "vivo"))
        assertEquals(Brand.SAMSUNG, SystemIsland.brandOf("samsung", "samsung"))
        assertEquals(Brand.OTHER, SystemIsland.brandOf("Google", "google"))
        assertEquals(Brand.OTHER, SystemIsland.brandOf("", ""))
    }

    @Test
    fun beforeAndroid16NoIslandOnAnyBrand() {
        assertFalse(SystemIsland.chipAvailable(facts(sdkInt = 35)))
        assertEquals(Support.UNSUPPORTED, SystemIsland.support(facts(sdkInt = 35), canPostPromoted = true))
        assertEquals(Support.UNSUPPORTED, SystemIsland.support(facts(sdkInt = 35, manufacturer = "OPPO", brand = "OPPO"), canPostPromoted = true))
    }

    @Test
    fun android16PlatformDecidesOnOtherBrands() {
        assertEquals(Support.SUPPORTED, SystemIsland.support(facts(), canPostPromoted = true))
        assertEquals(Support.NEEDS_USER_SWITCH, SystemIsland.support(facts(), canPostPromoted = false))
    }

    @Test
    fun colorOsNeedsUserSwitchUntilAllowed() {
        val oplus = facts(manufacturer = "OPPO", brand = "OPPO")
        assertEquals(Support.NEEDS_USER_SWITCH, SystemIsland.support(oplus, canPostPromoted = false))
        assertEquals(Support.SUPPORTED, SystemIsland.support(oplus, canPostPromoted = true))
    }

    @Test
    fun samsungOneUi80NeverPromotes() {
        val fold4 = facts(manufacturer = "samsung", brand = "samsung", oneUiVersion = 80000)
        assertFalse(SystemIsland.chipAvailable(fold4))
        assertEquals(Support.UNSUPPORTED, SystemIsland.support(fold4, canPostPromoted = true))
    }

    @Test
    fun samsungOneUi85And90Promote() {
        val a26 = facts(manufacturer = "samsung", brand = "samsung", oneUiVersion = 80500)
        val s26 = facts(manufacturer = "samsung", brand = "samsung", oneUiVersion = 90000)
        assertEquals(Support.SUPPORTED, SystemIsland.support(a26, canPostPromoted = true))
        assertEquals(Support.SUPPORTED, SystemIsland.support(s26, canPostPromoted = true))
        assertEquals(Support.NEEDS_USER_SWITCH, SystemIsland.support(a26, canPostPromoted = false))
        assertTrue(SystemIsland.chipAvailable(facts(manufacturer = "samsung", brand = "samsung", oneUiVersion = null)))
    }

    @Test
    fun hyperOsBefore3HasNoIsland() {
        val oldXiaomi = facts(manufacturer = "Xiaomi", brand = "POCO", hyperOsVersion = 2)
        assertFalse(SystemIsland.chipAvailable(oldXiaomi))
        assertEquals(Support.UNSUPPORTED, SystemIsland.support(oldXiaomi, canPostPromoted = true))

        val poco = facts(manufacturer = "Xiaomi", brand = "POCO", hyperOsVersion = 3)
        assertEquals(Support.SUPPORTED, SystemIsland.support(poco, canPostPromoted = true))
        assertEquals(Support.NEEDS_USER_SWITCH, SystemIsland.support(poco, canPostPromoted = false))
        assertTrue(SystemIsland.chipAvailable(facts(manufacturer = "Xiaomi", brand = "Redmi", hyperOsVersion = null)))
    }

    @Test
    fun islandNamesMatchEachSkin() {
        assertEquals("流体云", SystemIsland.islandName(Brand.OPLUS))
        assertEquals("超级岛", SystemIsland.islandName(Brand.XIAOMI))
        assertEquals("灵动胶囊", SystemIsland.islandName(Brand.HONOR))
        assertEquals("原子岛", SystemIsland.islandName(Brand.VIVO))
        assertEquals("Now Bar", SystemIsland.islandName(Brand.SAMSUNG))
        assertEquals("实时更新", SystemIsland.islandName(Brand.OTHER))
    }

    @Test
    fun samsungNowBarExtrasOnlyOnSamsung() {
        assertTrue(SystemIsland.needsSamsungNowBarExtras(Brand.SAMSUNG))
        Brand.entries.filter { it != Brand.SAMSUNG }.forEach { brand ->
            assertFalse(SystemIsland.needsSamsungNowBarExtras(brand))
        }
        assertEquals("android.ongoingActivityNoti.automation", SystemIsland.SAMSUNG_NOW_BAR_AUTOMATION)
        assertEquals("android.ongoingActivityNoti.automationPackage", SystemIsland.SAMSUNG_NOW_BAR_AUTOMATION_PACKAGE)
    }

    @Test
    fun bitmapSmallIconOnlyOnHonor() {
        assertTrue(SystemIsland.needsBitmapSmallIcon(Brand.HONOR))
        Brand.entries.filter { it != Brand.HONOR }.forEach { brand ->
            assertFalse(SystemIsland.needsBitmapSmallIcon(brand))
        }
    }

    @Test
    fun colorOsPromotionPageHighlightsLiveAlertSwitch() {
        assertEquals("shown_as_live_alert_enable_key", SystemIsland.promotionSwitchHighlightKey(Brand.OPLUS))
        Brand.entries.filter { it != Brand.OPLUS }.forEach { brand ->
            assertNull(SystemIsland.promotionSwitchHighlightKey(brand))
        }
        assertEquals(":settings:fragment_args_key", SystemIsland.EXTRA_FRAGMENT_ARG_KEY)
    }
}
