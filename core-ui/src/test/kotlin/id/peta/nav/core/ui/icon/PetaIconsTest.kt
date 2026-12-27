package id.peta.nav.core.ui.icon

import androidx.compose.ui.graphics.vector.VectorPath
import id.peta.nav.core.ui.component.PetaHudArrows
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.shared.model.ManeuverCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetaIconsTest {
    @Test
    fun rosterHasTwentyFourUniqueCenteredVectors() {
        val icons = PetaIcons.all
        assertEquals(24, icons.size)
        assertEquals(24, icons.map { it.name }.toSet().size)
        icons.forEach { icon ->
            assertEquals(ICON_VIEWPORT, icon.viewportWidth, 0f)
            assertEquals(ICON_VIEWPORT, icon.viewportHeight, 0f)
            assertEquals(ICON_CENTER * 2f, icon.viewportWidth, 0f)
            assertEquals(PetaDp.icon, icon.defaultWidth)
            assertEquals(PetaDp.icon, icon.defaultHeight)
            assertEquals(1, icon.root.size)
            assertTrue((icon.root[0] as VectorPath).pathData.isNotEmpty())
        }
    }

    @Test
    fun everyManeuverRendersLiveAndAmbientArrow() {
        ManeuverCode.entries.forEach { code ->
            val live = PetaHudArrows.of(code, isAmbient = false)
            val ambient = PetaHudArrows.of(code, isAmbient = true)
            assertEquals(ICON_VIEWPORT, live.viewportWidth, 0f)
            assertEquals(ICON_VIEWPORT, ambient.viewportWidth, 0f)

            val liveStroke = (live.root[0] as VectorPath).strokeLineWidth
            val ambientStroke = (ambient.root[0] as VectorPath).strokeLineWidth
            assertEquals(4.5f, liveStroke, 0.001f)
            assertEquals(PetaDp.iconStroke.value, ambientStroke, 0.001f)
            assertTrue(liveStroke > ambientStroke)
            assertTrue((live.root[0] as VectorPath).pathData.isNotEmpty())
            assertTrue((ambient.root[0] as VectorPath).pathData.isNotEmpty())
        }
    }
}
