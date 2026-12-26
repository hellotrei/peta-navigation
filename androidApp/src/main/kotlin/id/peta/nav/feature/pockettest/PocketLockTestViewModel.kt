package id.peta.nav.feature.pockettest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PocketLockTestViewModel(
    private val dispatchers: DispatcherProvider,
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PocketTestUiState.placeholder(sessionStore.state.value.preferences.locale))
    val uiState: StateFlow<PocketTestUiState> = _uiState.asStateFlow()

    private val _events = Channel<PocketTestUiEvent>(Channel.BUFFERED)
    val events: Flow<PocketTestUiEvent> = _events.receiveAsFlow()

    private var runJob: Job? = null

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                val locale = state.preferences.locale
                val current = _uiState.value
                if (locale != current.locale) {
                    _uiState.value = current.copy(
                        locale = locale,
                        hero = pocketTestHero(current.phase, locale),
                    )
                }
            }
        }
    }

    fun onAction(action: PocketTestUiAction) {
        when (action) {
            PocketTestUiAction.StartTest, PocketTestUiAction.RetryTest -> startTest()
            PocketTestUiAction.CancelTest -> cancelTest()
            PocketTestUiAction.Finish -> {
                logger.event(LogCategory.LIFECYCLE, "POCKET_TEST_FINISHED", mapOf("mono_ms" to clock.nowMs()))
                viewModelScope.launch(dispatchers.main) { _events.send(PocketTestUiEvent.OpenHome) }
            }
        }
    }

    private fun startTest() {
        runJob?.cancel()
        logger.event(LogCategory.DIAGNOSTICS, "POCKET_TEST_STARTED", mapOf("mono_ms" to clock.nowMs()))
        runJob = viewModelScope.launch(dispatchers.default) {
            for (second in PocketTestUiState.COUNTDOWN_START downTo 0) {
                applyPhase(PocketTestPhase.COUNTDOWN, second)
                if (second > 0) delay(SECOND_MS)
            }
            delay(SIGNAL_MS)
            applyPhase(PocketTestPhase.SENDING_TURN_1, 0)
            logSignal(1)
            delay(SIGNAL_MS)
            applyPhase(PocketTestPhase.SENDING_TURN_2, 0)
            logSignal(2)
            delay(SIGNAL_MS)
            applyPhase(PocketTestPhase.PASSED, 0)
            sessionStore.setPocketTestPassed(true)
            logger.event(LogCategory.DIAGNOSTICS, "POCKET_TEST_PASSED", mapOf("mono_ms" to clock.nowMs()))
        }
    }

    private fun cancelTest() {
        if (!_uiState.value.isRunning) return
        runJob?.cancel()
        runJob = null
        applyPhase(PocketTestPhase.CANCELLED, 0)
        logger.event(LogCategory.DIAGNOSTICS, "POCKET_TEST_CANCELLED", mapOf("mono_ms" to clock.nowMs()))
    }

    private fun applyPhase(phase: PocketTestPhase, countdownSeconds: Int) {
        _uiState.update { state ->
            state.copy(
                phase = phase,
                countdownSeconds = countdownSeconds,
                hero = pocketTestHero(phase, state.locale),
            )
        }
    }

    private fun logSignal(turn: Int) {
        logger.event(
            LogCategory.DIAGNOSTICS,
            "POCKET_TEST_SIGNAL_SENT",
            mapOf("turn" to turn.toLong(), "mono_ms" to clock.nowMs()),
        )
    }

    private companion object {
        const val SECOND_MS = 1_000L
        const val SIGNAL_MS = 400L
    }
}
