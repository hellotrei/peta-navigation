package id.peta.nav.feature.oemwizard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OemWizardViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    detectedOem: OemManufacturer,
) : ViewModel() {

    private val checkedByOem = mutableMapOf<OemManufacturer, Set<Int>>()

    private val _uiState = MutableStateFlow(stateFor(detectedOem, sessionStore.state.value.preferences.locale))
    val uiState: StateFlow<OemWizardUiState> = _uiState.asStateFlow()

    private val _events = Channel<OemWizardUiEvent>(Channel.BUFFERED)
    val events: Flow<OemWizardUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                val locale = state.preferences.locale
                if (locale != _uiState.value.locale) {
                    _uiState.update { it.copy(locale = locale) }
                }
            }
        }
    }

    fun onAction(action: OemWizardUiAction) {
        when (action) {
            is OemWizardUiAction.SelectOem -> selectOem(action.oem)
            is OemWizardUiAction.ToggleStep -> toggleStep(action.stepId)
        }
    }

    private fun stateFor(oem: OemManufacturer, locale: AppLocale): OemWizardUiState {
        val checked = checkedByOem[oem].orEmpty()
        return OemWizardUiState(
            locale = locale,
            selectedOem = oem,
            steps = OemWizardContent.stepsFor(oem, checked),
            completed = checked.size == OemWizardContent.STEP_COUNT,
        )
    }

    private fun selectOem(oem: OemManufacturer) {
        val next = stateFor(oem, _uiState.value.locale)
        _uiState.value = next
        sessionStore.setBatteryUnrestricted(next.completed)
        logger.event(
            LogCategory.LIFECYCLE,
            "OEM_WIZARD_TAB_SELECTED",
            mapOf("oem" to oem.ordinal.toLong()),
        )
    }

    private fun toggleStep(stepId: Int) {
        if (stepId !in 0 until OemWizardContent.STEP_COUNT) return
        val current = _uiState.value
        val oem = current.selectedOem
        val checked = checkedByOem[oem].orEmpty()
        val next = if (stepId in checked) checked - stepId else checked + stepId
        checkedByOem[oem] = next
        val completed = next.size == OemWizardContent.STEP_COUNT

        _uiState.update {
            it.copy(
                steps = OemWizardContent.stepsFor(oem, next),
                completed = completed,
            )
        }
        sessionStore.setBatteryUnrestricted(completed)
        logger.event(
            LogCategory.LIFECYCLE,
            "OEM_WIZARD_STEP_TOGGLED",
            mapOf(
                "oem" to oem.ordinal.toLong(),
                "step" to stepId.toLong(),
                "checked" to if (stepId in next) 1L else 0L,
            ),
        )
        if (completed && !current.completed) {
            logger.event(LogCategory.LIFECYCLE, "OEM_WIZARD_COMPLETED", mapOf("oem" to oem.ordinal.toLong()))
            viewModelScope.launch(dispatchers.main) { _events.send(OemWizardUiEvent.Completed) }
        }
    }
}
