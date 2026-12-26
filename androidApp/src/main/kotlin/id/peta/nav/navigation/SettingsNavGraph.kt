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
import id.peta.nav.feature.settings.SettingsScreen
import id.peta.nav.feature.settings.SettingsUiEvent
import id.peta.nav.feature.settings.SettingsViewModel

/** Top-level tab entry kept out of [PetaNavGraph] to stay under the 400-line ceiling. */
fun NavGraphBuilder.settingsDestination(navController: NavController, appContainer: AppContainer) {
    composable<SettingsRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SettingsViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: SettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    SettingsUiEvent.OpenPaywall -> navController.navigate(PaywallRoute)
                    SettingsUiEvent.OpenGuidance -> navController.navigate(GuidanceSettingsRoute)
                    SettingsUiEvent.OpenWatchDisplay -> navController.navigate(WatchDisplaySettingsRoute)
                    SettingsUiEvent.OpenReposter -> navController.navigate(ReposterSettingsRoute)
                    SettingsUiEvent.OpenStability -> navController.navigate(OemWizardRoute)
                    SettingsUiEvent.OpenLanguage -> navController.navigate(LanguageSettingsRoute)
                    SettingsUiEvent.OpenPrivacy -> navController.navigate(PrivacySettingsRoute)
                    SettingsUiEvent.OpenUpdates -> navController.navigate(OtaUpdatesRoute)
                    SettingsUiEvent.OpenAbout -> navController.navigate(AboutRoute)
                }
            }
        }

        SettingsScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}
