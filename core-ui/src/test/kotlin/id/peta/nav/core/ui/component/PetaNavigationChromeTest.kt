package id.peta.nav.core.ui.component

import id.peta.nav.core.ui.theme.PetaDp
import org.junit.Assert.assertEquals
import org.junit.Test

class PetaNavigationChromeTest {
    @Test
    fun tabsKeepHomeConnectionSettingsOrder() {
        assertEquals(
            listOf(PetaTab.HOME, PetaTab.CONNECTION, PetaTab.SETTINGS),
            PetaTab.entries.toList(),
        )
    }

    @Test
    fun everyTabUsesUniqueCenteredIcon() {
        val icons = PetaTab.entries.map { it.icon }
        assertEquals(PetaTab.entries.size, icons.map { it.name }.toSet().size)
        icons.forEach { icon ->
            assertEquals(PetaDp.icon, icon.defaultWidth)
            assertEquals(PetaDp.icon, icon.defaultHeight)
        }
    }
}
