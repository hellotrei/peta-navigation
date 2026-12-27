package id.peta.nav.core.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EntryProviderAggregatorTest {
    private data object Alpha : NavKey
    private data class Beta(val id: Int) : NavKey

    @Test
    fun `aggregateEntryProvider resolves entries from independent module installers`() {
        val alphaInstaller: EntryProviderInstaller = {
            entry<Alpha>(metadata = mapOf("module" to "alpha")) { }
        }
        val betaInstaller: EntryProviderInstaller = {
            entry<Beta>(metadata = mapOf("module" to "beta")) { }
        }

        val provider = aggregateEntryProvider(setOf(alphaInstaller, betaInstaller))
        val alphaEntry = provider(Alpha)
        val betaEntry = provider(Beta(42))

        assertEquals("alpha", alphaEntry.metadata["module"])
        assertEquals("beta", betaEntry.metadata["module"])
        assertNotEquals(alphaEntry.contentKey, betaEntry.contentKey)
    }

    @Test(expected = IllegalStateException::class)
    fun `aggregateEntryProvider throws on unregistered key`() {
        val provider = aggregateEntryProvider(emptySet())
        provider(Alpha)
    }
}
