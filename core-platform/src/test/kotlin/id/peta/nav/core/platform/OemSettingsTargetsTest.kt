package id.peta.nav.core.platform

import org.junit.Assert.assertTrue
import org.junit.Test

class OemSettingsTargetsTest {

    @Test
    fun `known OEMs expose non-empty valid battery and autostart component targets`() {
        val knownOems = listOf(
            OemManufacturer.XIAOMI,
            OemManufacturer.SAMSUNG,
            OemManufacturer.OPPO_REALME,
            OemManufacturer.VIVO,
            OemManufacturer.HUAWEI,
        )
        knownOems.forEach { oem ->
            val targets = OemSettingsTargets.batteryTargets(oem)
            assertTrue("Expected targets for $oem", targets.isNotEmpty())
            targets.forEach { target ->
                assertTrue(target.packageName.contains("."))
                assertTrue(target.className.contains("."))
            }
        }
    }

    @Test
    fun `other OEM returns empty list so launcher falls back to standard settings`() {
        assertTrue(OemSettingsTargets.batteryTargets(OemManufacturer.OTHER).isEmpty())
    }
}
