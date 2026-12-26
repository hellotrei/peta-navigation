package id.peta.nav.core.platform

import org.junit.Assert.assertEquals
import org.junit.Test

class OemManufacturerTest {

    @Test
    fun `detect maps major OEM brands accurately`() {
        assertEquals(OemManufacturer.XIAOMI, OemManufacturer.detect("Xiaomi"))
        assertEquals(OemManufacturer.XIAOMI, OemManufacturer.detect("Redmi"))
        assertEquals(OemManufacturer.XIAOMI, OemManufacturer.detect("POCO"))
        assertEquals(OemManufacturer.SAMSUNG, OemManufacturer.detect("samsung"))
        assertEquals(OemManufacturer.OPPO_REALME, OemManufacturer.detect("OPPO"))
        assertEquals(OemManufacturer.OPPO_REALME, OemManufacturer.detect("realme"))
        assertEquals(OemManufacturer.OPPO_REALME, OemManufacturer.detect("OnePlus"))
        assertEquals(OemManufacturer.VIVO, OemManufacturer.detect("vivo"))
        assertEquals(OemManufacturer.VIVO, OemManufacturer.detect("iQOO"))
        assertEquals(OemManufacturer.HUAWEI, OemManufacturer.detect("HUAWEI"))
        assertEquals(OemManufacturer.HUAWEI, OemManufacturer.detect("HONOR"))
        assertEquals(OemManufacturer.OTHER, OemManufacturer.detect("Google"))
    }
}
