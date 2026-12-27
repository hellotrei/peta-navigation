package id.peta.nav.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.guide.IllustratedGuideScreen
import id.peta.nav.feature.guide.IllustratedGuideUiEvent
import id.peta.nav.feature.guide.IllustratedGuideViewModel
import id.peta.nav.feature.recovery.RecoveryStatusScreen
import id.peta.nav.feature.recovery.RecoveryStatusUiEvent
import id.peta.nav.feature.recovery.RecoveryStatusViewModel
import id.peta.nav.feature.settings.display.FullWatchPreviewScreen
import id.peta.nav.feature.settings.display.MapModeScreen
import id.peta.nav.feature.settings.display.ScreenInfoScreen
import id.peta.nav.feature.settings.display.TextColorScreen
import id.peta.nav.feature.settings.display.WatchCustomizationUiEvent
import id.peta.nav.feature.settings.display.WatchCustomizationViewModel

/** Page 5 routes kept outside [PetaNavGraph] to stay well below the 400-line ceiling. */
fun NavGraphBuilder.watchCustomizationDestinations(navController: NavController, appContainer: AppContainer) {
    composable<TextColorSettingsRoute> {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        HandleCustomizationEvents(vm, navController)
        TextColorScreen(uiState = uiState, onAction = vm::onAction)
    }
    composable<ScreenInfoSettingsRoute> {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        HandleCustomizationEvents(vm, navController)
        ScreenInfoScreen(uiState = uiState, onAction = vm::onAction)
    }
    composable<MapModeSettingsRoute> {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        HandleCustomizationEvents(vm, navController)
        MapModeScreen(uiState = uiState, onAction = vm::onAction)
    }
    composable<FullWatchPreviewRoute> {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        HandleCustomizationEvents(vm, navController)
        FullWatchPreviewScreen(uiState = uiState, onAction = vm::onAction)
    }
    composable<IllustratedGuideRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    IllustratedGuideViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: IllustratedGuideViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    IllustratedGuideUiEvent.Finished,
                    IllustratedGuideUiEvent.Dismiss,
                    -> navController.safePopBackStack()
                }
            }
        }

        IllustratedGuideScreen(uiState = uiState, onAction = vm::onAction)
    }
    composable<RecoveryStatusRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    RecoveryStatusViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: RecoveryStatusViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    RecoveryStatusUiEvent.OpenDisclosure -> navController.navigateSingleTop(DisclosureRoute)
                    RecoveryStatusUiEvent.OpenNearbyWatches -> navController.navigateSingleTop(NearbyWatchesRoute)
                    RecoveryStatusUiEvent.OpenDemoMode -> navController.navigateSingleTop(DemoModeRoute)
                    RecoveryStatusUiEvent.Dismiss -> navController.safePopBackStack()
                }
            }
        }

        RecoveryStatusScreen(uiState = uiState, onAction = vm::onAction)
    }
}

@androidx.compose.runtime.Composable
private fun rememberCustomizationVm(
    appContainer: AppContainer,
): Pair<WatchCustomizationViewModel, id.peta.nav.feature.settings.display.WatchCustomizationUiState> {
    val factory = remember(appContainer) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                WatchCustomizationViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                ) as T
        }
    }
    val vm: WatchCustomizationViewModel = viewModel(factory = factory)
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    return vm to uiState
}

@androidx.compose.runtime.Composable
private fun HandleCustomizationEvents(
    vm: WatchCustomizationViewModel,
    navController: NavController,
) {
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                WatchCustomizationUiEvent.OpenGuidance -> navController.navigateSingleTop(GuidanceSettingsRoute)
                WatchCustomizationUiEvent.OpenDemoMode -> navController.navigateSingleTop(DemoModeRoute)
                WatchCustomizationUiEvent.Dismiss -> navController.safePopBackStack()
            }
        }
    }
}
