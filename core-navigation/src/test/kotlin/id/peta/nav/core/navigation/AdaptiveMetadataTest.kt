package id.peta.nav.core.navigation

import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveMetadataTest {

    @Test
    fun `adaptive metadata helpers produce non-empty maps without colliding with transition keys`() {
        val listMeta = PetaAdaptiveMetadata.listPane()
        val detailMeta = PetaAdaptiveMetadata.detailPane()
        val extraMeta = PetaAdaptiveMetadata.extraPane()
        val tabMeta = PetaNavTransitions.tabMetadata()
        val modalMeta = PetaNavTransitions.modalMetadata()

        assertTrue(listMeta.isNotEmpty())
        assertTrue(detailMeta.isNotEmpty())
        assertTrue(extraMeta.isNotEmpty())
        assertTrue(tabMeta.keys.intersect(listMeta.keys).isEmpty())
        assertTrue(modalMeta.keys.intersect(detailMeta.keys).isEmpty())
        assertTrue(modalMeta.keys.intersect(extraMeta.keys).isEmpty())
    }
}
