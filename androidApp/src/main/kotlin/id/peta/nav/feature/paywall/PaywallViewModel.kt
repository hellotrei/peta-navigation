package id.peta.nav.feature.paywall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.PaywallPlan
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class PaywallViewModel(
    private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(sessionStore.state.value.toPaywallUiState())
    val uiState: StateFlow<PaywallUiState> = _uiState.asStateFlow()

    /** Non-navigation billing side effects only; dismissal mutates [navigator]. */
    private val _events = Channel<PaywallUiEvent>(Channel.BUFFERED)
    val events: Flow<PaywallUiEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch(dispatchers.default) {
            sessionStore.state.collect { state ->
                _uiState.value = _uiState.value.copy(
                    locale = state.preferences.locale,
                    entitlement = state.entitlement,
                )
            }
        }
    }

    fun onAction(action: PaywallUiAction) {
        when (action) {
            is PaywallUiAction.SelectPlan -> selectPlan(action.plan)
            PaywallUiAction.ConfirmSelection -> confirmSelection()
            PaywallUiAction.RestorePurchase -> restorePurchase()
            PaywallUiAction.Dismiss -> navigator.goBack()
        }
    }

    private fun selectPlan(plan: PaywallPlan) {
        _uiState.value = _uiState.value.copy(selectedPlan = plan)
        logger.event(
            LogCategory.LIFECYCLE,
            "PAYWALL_PLAN_SELECTED",
            mapOf("plan" to plan.ordinal.toLong()),
        )
    }

    private fun confirmSelection() {
        val plan = _uiState.value.selectedPlan
        sessionStore.setEntitlement(plan)
        logger.event(
            LogCategory.LIFECYCLE,
            "PAYWALL_PLAN_SIMULATED",
            mapOf("plan" to plan.ordinal.toLong()),
        )
        emit(PaywallUiEvent.EntitlementSimulated(plan))
    }

    private fun restorePurchase() {
        logger.event(LogCategory.LIFECYCLE, "PAYWALL_RESTORE_TAPPED")
        emit(PaywallUiEvent.RestoreRequested)
    }

    private fun emit(event: PaywallUiEvent) {
        viewModelScope.launch(dispatchers.main) { _events.send(event) }
    }
}
