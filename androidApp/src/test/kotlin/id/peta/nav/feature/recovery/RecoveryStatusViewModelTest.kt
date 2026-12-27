package id.peta.nav.feature.recovery

import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.model.WatchBrand
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecoveryStatusViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var sessionStore: UiSessionStore
    private lateinit var viewModel: RecoveryStatusViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val logger = object : SafeLogger {
            override fun event(category: LogCategory, code: String, metrics: Map<String, Long>) = Unit
        }
        sessionStore = UiSessionStore(clock = object : MonotonicClock { override fun nowMs(): Long = 1_000L }, logger = logger)
        viewModel = RecoveryStatusViewModel(
            dispatchers = FakeDispatchers(testDispatcher),
            logger = logger,
            sessionStore = sessionStore,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `state reflects notification missing, link drop, rollback and healthy state`() = runTest {
        assertTrue(viewModel.uiState.value.notificationMissing)
        assertTrue(viewModel.uiState.value.noWatchPaired)
        assertFalse(viewModel.uiState.value.allHealthy)

        sessionStore.pairWatch("w1", WatchBrand.WEAR_OS, "Galaxy Watch 7", 247)
        sessionStore.setNotificationAccess(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.allHealthy)

        sessionStore.setWatchLinked(false)
        sessionStore.updatePreferences { it.copy(rulesetRolledBack = true) }
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.linkDropped)
        assertTrue(viewModel.uiState.value.rulesetRolledBack)
        assertEquals("Galaxy Watch 7", viewModel.uiState.value.pairedWatchName)
    }

    @Test
    fun `actions emit expected recovery events`() = runTest {
        viewModel.onAction(RecoveryStatusUiAction.EnableNotifications)
        advanceUntilIdle()
        assertEquals(RecoveryStatusUiEvent.OpenDisclosure, viewModel.events.first())

        viewModel.onAction(RecoveryStatusUiAction.ReconnectWatch)
        advanceUntilIdle()
        assertEquals(RecoveryStatusUiEvent.OpenNearbyWatches, viewModel.events.first())

        viewModel.onAction(RecoveryStatusUiAction.OpenDemo)
        advanceUntilIdle()
        assertEquals(RecoveryStatusUiEvent.OpenDemoMode, viewModel.events.first())
    }

    private class FakeDispatchers(d: CoroutineDispatcher) : DispatcherProvider {
        override val main: CoroutineDispatcher = d
        override val io: CoroutineDispatcher = d
        override val default: CoroutineDispatcher = d
    }
}
