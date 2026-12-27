package id.peta.nav.feature.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.model.GuideOemBrand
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

class IllustratedGuideViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        IllustratedGuideUiState(
            locale = sessionStore.state.value.preferences.locale,
            selectedBrand = sessionStore.state.value.preferences.guideOemBrand,
        ),
    )
    val uiState: StateFlow<IllustratedGuideUiState> = _uiState.asStateFlow()

    private val _events = Channel<IllustratedGuideUiEvent>(Channel.BUFFERED)
    val events: Flow<IllustratedGuideUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.update {
                    it.copy(
                        locale = state.preferences.locale,
                        selectedBrand = state.preferences.guideOemBrand,
                    )
                }
            }
        }
    }

    fun onAction(action: IllustratedGuideUiAction) {
        when (action) {
            is IllustratedGuideUiAction.SelectBrand -> selectBrand(action.brand)
            IllustratedGuideUiAction.NextStep -> nextStep()
            IllustratedGuideUiAction.Skip -> finish("GUIDE_SKIPPED")
            IllustratedGuideUiAction.Dismiss -> emit(IllustratedGuideUiEvent.Dismiss)
        }
    }

    private fun selectBrand(brand: GuideOemBrand) {
        sessionStore.updatePreferences { it.copy(guideOemBrand = brand) }
        _uiState.update { it.copy(selectedBrand = brand, stepIndex = 0) }
        logger.event(LogCategory.LIFECYCLE, "GUIDE_OEM_SELECTED", mapOf("oem" to brand.ordinal.toLong()))
    }

    private fun nextStep() {
        val current = _uiState.value
        if (current.isLastStep) {
            finish("GUIDE_COMPLETED")
        } else {
            val next = current.stepIndex + 1
            _uiState.update { it.copy(stepIndex = next) }
            logger.event(LogCategory.LIFECYCLE, "GUIDE_STEP_ADVANCED", mapOf("step" to next.toLong()))
        }
    }

    private fun finish(code: String) {
        logger.event(LogCategory.LIFECYCLE, code)
        emit(IllustratedGuideUiEvent.Finished)
    }

    private fun emit(event: IllustratedGuideUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
