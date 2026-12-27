package id.peta.nav.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.peta.nav.core.navigation.EntryProviderInstaller
import id.peta.nav.core.navigation.PetaAdaptiveMetadata
import id.peta.nav.core.navigation.PetaNavTransitions
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.disclosure.DisclosureScreen
import id.peta.nav.feature.disclosure.DisclosureUiEvent
import id.peta.nav.feature.disclosure.DisclosureViewModel
import id.peta.nav.feature.onboarding.WatchBrandScreen
import id.peta.nav.feature.onboarding.WatchBrandViewModel
import id.peta.nav.feature.pairing.NearbyWatchesScreen
import id.peta.nav.feature.pairing.NearbyWatchesUiAction
import id.peta.nav.feature.pairing.NearbyWatchesUiEvent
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
                    permissionProbe = appContainer.permissionProbe,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: NearbyWatchesViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val btLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { results ->
            val granted = results.isNotEmpty() && results.values.all { it }
            vm.onAction(NearbyWatchesUiAction.PermissionResult(granted))
        }
        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    is NearbyWatchesUiEvent.RequestBluetoothPermissions ->
                        btLauncher.launch(event.permissions.toTypedArray())
                }
            }
        }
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
        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    DisclosureUiEvent.OpenNotificationListenerSettings ->
                        appContainer.settingsLauncher.openNotificationListenerSettings()
                }
            }
        }
        DisclosureScreen(uiState = uiState, onAction = vm::onAction)
    }
}
