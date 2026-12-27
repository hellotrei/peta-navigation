package id.peta.nav.core.navigation

import androidx.navigation3.runtime.result.ResultEventBus
import org.junit.Test

class ResultEventBusTest {
    @Test
    fun `sendResult and removeResult execute cleanly on pure JVM`() {
        val bus = ResultEventBus()
        bus.sendResult(resultKey = "selected_watch", result = "pixel-watch-3")
        bus.removeResult("selected_watch")
        bus.removeResult("selected_watch")
        bus.sendResult(result = "typed-value")
        bus.removeResult<String>()
    }
}
