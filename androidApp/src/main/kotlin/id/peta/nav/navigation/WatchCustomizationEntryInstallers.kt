package id.peta.nav.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.peta.nav.core.navigation.EntryProviderInstaller
import id.peta.nav.core.navigation.PetaAdaptiveMetadata
import id.peta.nav.core.navigation.PetaNavTransitions
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.settings.display.FullWatchPreviewScreen
import id.peta.nav.feature.settings.display.MapModeScreen
import id.peta.nav.feature.settings.display.ScreenInfoScreen
import id.peta.nav.feature.settings.display.TextColorScreen
import id.peta.nav.feature.settings.display.WatchCustomizationUiState
import id.peta.nav.feature.settings.display.WatchCustomizationViewModel

fun watchCustomizationEntryInstaller(appContainer: AppContainer): EntryProviderInstaller = {
    entry<TextColorSettingsRoute>(metadata = PetaAdaptiveMetadata.extraPane()) {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        TextColorScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<ScreenInfoSettingsRoute>(metadata = PetaAdaptiveMetadata.extraPane()) {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        ScreenInfoScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<MapModeSettingsRoute>(metadata = PetaAdaptiveMetadata.extraPane()) {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        MapModeScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<FullWatchPreviewRoute>(metadata = PetaNavTransitions.modalMetadata() + PetaAdaptiveMetadata.extraPane()) {
        val (vm, uiState) = rememberCustomizationVm(appContainer)
        FullWatchPreviewScreen(uiState = uiState, onAction = vm::onAction)
    }
}

@Composable
private fun rememberCustomizationVm(
    appContainer: AppContainer,
): Pair<WatchCustomizationViewModel, WatchCustomizationUiState> {
    val factory = remember(appContainer) {
        viewModelFactory {
            WatchCustomizationViewModel(
                dispatchers = appContainer.dispatchers,
                logger = appContainer.logger,
                sessionStore = appContainer.sessionStore,
                navigator = appContainer.navigator,
            )
        }
    }
    val vm: WatchCustomizationViewModel = viewModel(factory = factory)
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    return vm to uiState
}
