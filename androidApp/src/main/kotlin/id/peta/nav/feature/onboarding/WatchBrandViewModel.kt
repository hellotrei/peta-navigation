package id.peta.nav.feature.onboarding

import androidx.lifecycle.ViewModel
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.shared.model.WatchBrand
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class WatchBrandViewModel(
    @Suppress("unused") private val dispatchers: DispatcherProvider,
    private val logger: SafeLogger,
    private val sessionStore: UiSessionStore,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WatchBrandUiState.placeholder(locale = sessionStore.state.value.preferences.locale),
    )
    val uiState: StateFlow<WatchBrandUiState> = _uiState.asStateFlow()

    fun onAction(action: WatchBrandUiAction) {
        when (action) {
            is WatchBrandUiAction.SelectBrand -> selectBrand(action.brand)
        }
    }

    private fun selectBrand(brand: WatchBrand) {
        val row = _uiState.value.brands.firstOrNull { it.brand == brand } ?: return
        sessionStore.selectBrand(brand)
        _uiState.update { it.copy(selectedBrand = brand) }
        logger.event(
            LogCategory.LIFECYCLE,
            "BRAND_PICKED",
            mapOf("brand" to brand.ordinal.toLong(), "mode" to row.mode.ordinal.toLong()),
        )
        navigator.navigate(
            if (row.mode == BrandConnectionMode.RE_POSTER) ConnectionRoute else NearbyWatchesRoute,
        )
    }
}
