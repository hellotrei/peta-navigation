package id.peta.nav.feature.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.peta.nav.core.navigation.EntryProviderInstaller
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.core.navigation.PetaNavTransitions
import id.peta.nav.feature.demo.api.DemoModeRoute
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger

/** Modular Nav3 entry installer for `:feature-demo:impl` (zero dependency on `:androidApp`). */
fun demoModeEntryInstaller(
    dispatchers: DispatcherProvider,
    clock: MonotonicClock,
    logger: SafeLogger,
    navigator: Navigator,
): EntryProviderInstaller = {
    entry<DemoModeRoute>(metadata = PetaNavTransitions.modalMetadata()) { key ->
        val factory = remember(key.localeName, dispatchers, clock, logger, navigator) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DemoModeViewModel(
                        dispatchers = dispatchers,
                        clock = clock,
                        logger = logger,
                        navigator = navigator,
                        locale = key.appLocale,
                    ) as T
            }
        }
        val vm: DemoModeViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        DemoModeScreen(uiState = uiState, onAction = vm::onAction)
    }
}
