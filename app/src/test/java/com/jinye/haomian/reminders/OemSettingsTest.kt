package com.jinye.haomian.reminders

import com.jinye.haomian.reminders.OemSettings.Oem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OemSettingsTest {

    @Test
    fun oemDetectedFromManufacturerOrBrandIgnoringCase() {
        assertEquals(Oem.OPLUS, OemSettings.oemOf("OPPO", "OPPO"))
        assertEquals(Oem.OPLUS, OemSettings.oemOf("OnePlus", "OnePlus"))
        assertEquals(Oem.OPLUS, OemSettings.oemOf("realme", "realme"))
        assertEquals(Oem.OPLUS, OemSettings.oemOf("unknown", " OnePlus "))

        assertEquals(Oem.XIAOMI, OemSettings.oemOf("Xiaomi", "Xiaomi"))
        assertEquals(Oem.XIAOMI, OemSettings.oemOf("Xiaomi", "Redmi"))
        assertEquals(Oem.XIAOMI, OemSettings.oemOf("xiaomi", "POCO"))

        assertEquals(Oem.VIVO, OemSettings.oemOf("vivo", "vivo"))
        assertEquals(Oem.VIVO, OemSettings.oemOf("vivo", "iQOO"))

        assertEquals(Oem.HUAWEI, OemSettings.oemOf("HUAWEI", "HUAWEI"))
        assertEquals(Oem.HONOR, OemSettings.oemOf("HONOR", "HONOR"))
        // Pre-split Honor phones report HUAWEI as the manufacturer.
        assertEquals(Oem.HONOR, OemSettings.oemOf("HUAWEI", "HONOR"))

        assertEquals(Oem.SAMSUNG, OemSettings.oemOf("samsung", "samsung"))
        assertEquals(Oem.MEIZU, OemSettings.oemOf("Meizu", "meizu"))
        assertEquals(Oem.OTHER, OemSettings.oemOf("Google", "google"))
        assertEquals(Oem.OTHER, OemSettings.oemOf(null, null))
        assertEquals(Oem.OTHER, OemSettings.oemOf("", ""))
    }

    @Test
    fun everyKnownOemHasAutoStartTargetsAndOthersDoNot() {
        Oem.entries.filter { it != Oem.OTHER }.forEach { oem ->
            assertTrue("$oem has no targets", OemSettings.autoStartTargets(oem).isNotEmpty())
        }
        assertTrue(OemSettings.autoStartTargets(Oem.OTHER).isEmpty())
    }

    @Test
    fun targetsAreWellFormed() {
        Oem.entries.forEach { oem ->
            OemSettings.autoStartTargets(oem).forEach { target ->
                assertTrue(target.packageName.isNotBlank())
                assertTrue(target.className != null || target.action != null)
                if (target.className != null) assertTrue(target.action == null)
            }
        }
    }

    @Test
    fun oplusTargetsKeepColorOsThenOppoOrder() {
        val targets = OemSettings.autoStartTargets(Oem.OPLUS)
        assertEquals("com.coloros.safecenter", targets.first().packageName)
        assertEquals(
            "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            targets.first().className,
        )
        assertEquals(
            "com.coloros.safecenter.startupapp.action.StartupAppListActivity",
            targets[2].action,
        )
        assertEquals("com.oppo.safe", targets.last().packageName)
    }

    @Test
    fun eachBrandStartsWithItsBestKnownPage() {
        assertEquals(
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
            OemSettings.autoStartTargets(Oem.XIAOMI).first().className,
        )
        assertEquals(
            "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
            OemSettings.autoStartTargets(Oem.VIVO).first().className,
        )
        assertEquals(
            "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            OemSettings.autoStartTargets(Oem.HUAWEI).first().className,
        )
        assertEquals(
            "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            OemSettings.autoStartTargets(Oem.HONOR).first().className,
        )
        // Honor also probes the shared Huawei package when MagicOS has no hihonor copy.
        assertTrue(OemSettings.autoStartTargets(Oem.HONOR).any { it.packageName == "com.huawei.systemmanager" })
        assertTrue(OemSettings.autoStartTargets(Oem.SAMSUNG).all { it.packageName == "com.samsung.android.lool" })

        val meizu = OemSettings.autoStartTargets(Oem.MEIZU).single()
        assertEquals("com.meizu.safe", meizu.packageName)
        assertEquals("com.meizu.safe.security.SHOW_APPSEC", meizu.action)
        assertTrue(meizu.withAppPackageExtra)
        Oem.entries.filter { it != Oem.MEIZU }.forEach { oem ->
            assertFalse(OemSettings.autoStartTargets(oem).any { it.withAppPackageExtra })
        }
    }
}
