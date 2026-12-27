package id.peta.nav.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.peta.nav.core.navigation.EntryProviderInstaller
import id.peta.nav.core.navigation.PetaAdaptiveMetadata
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.trip.ActiveTripScreen
import id.peta.nav.feature.trip.ActiveTripViewModel
import id.peta.nav.feature.trip.ArrivalSummaryScreen
import id.peta.nav.feature.trip.ArrivalSummaryViewModel
import id.peta.nav.feature.trip.TripStartScreen
import id.peta.nav.feature.trip.TripStartViewModel

fun tripEntryInstaller(appContainer: AppContainer): EntryProviderInstaller = {
    entry<TripStartRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                TripStartViewModel(
                    dispatchers = appContainer.dispatchers,
                    clock = appContainer.clock,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    sessionStateMachine = appContainer.watchSessionStateMachine,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: TripStartViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        TripStartScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<ActiveTripRoute> {
        val factory = remember(appContainer) {
            viewModelFactory {
                ActiveTripViewModel(
                    dispatchers = appContainer.dispatchers,
                    clock = appContainer.clock,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    sessionStateMachine = appContainer.watchSessionStateMachine,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: ActiveTripViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        ActiveTripScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<ArrivalSummaryRoute> {
        val factory = remember(appContainer) {
            viewModelFactory {
                ArrivalSummaryViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    sessionStateMachine = appContainer.watchSessionStateMachine,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: ArrivalSummaryViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        ArrivalSummaryScreen(uiState = uiState, onAction = vm::onAction)
    }
}
