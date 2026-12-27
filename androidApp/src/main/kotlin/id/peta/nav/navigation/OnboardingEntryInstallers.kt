package id.peta.nav.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.peta.nav.core.navigation.EntryProviderInstaller
import id.peta.nav.core.navigation.PetaAdaptiveMetadata
import id.peta.nav.core.navigation.PetaNavTransitions
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.disclosure.DisclosureScreen
import id.peta.nav.feature.disclosure.DisclosureViewModel
import id.peta.nav.feature.onboarding.WatchBrandScreen
import id.peta.nav.feature.onboarding.WatchBrandViewModel
import id.peta.nav.feature.pairing.NearbyWatchesScreen
import id.peta.nav.feature.pairing.NearbyWatchesViewModel
import id.peta.nav.feature.welcome.WelcomeScreen
import id.peta.nav.feature.welcome.WelcomeViewModel

fun onboardingEntryInstaller(appContainer: AppContainer): EntryProviderInstaller = {
    entry<WelcomeRoute> {
        val factory = remember(appContainer) {
            viewModelFactory {
                WelcomeViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: WelcomeViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        WelcomeScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<WatchBrandRoute> {
        val factory = remember(appContainer) {
            viewModelFactory {
                WatchBrandViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: WatchBrandViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        WatchBrandScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<NearbyWatchesRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                NearbyWatchesViewModel(
                    dispatchers = appContainer.dispatchers,
                    clock = appContainer.clock,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    sessionStateMachine = appContainer.watchSessionStateMachine,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: NearbyWatchesViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        NearbyWatchesScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<DisclosureRoute>(metadata = PetaNavTransitions.modalMetadata()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                DisclosureViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: DisclosureViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        DisclosureScreen(uiState = uiState, onAction = vm::onAction)
    }
}
