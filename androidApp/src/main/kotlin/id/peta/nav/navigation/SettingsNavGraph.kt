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
import id.peta.nav.feature.settings.display.WatchDisplayScreen
import id.peta.nav.feature.settings.display.WatchDisplayUiEvent
import id.peta.nav.feature.settings.display.WatchDisplayViewModel
import id.peta.nav.feature.settings.guidance.GuidanceSettingsScreen
import id.peta.nav.feature.settings.guidance.GuidanceSettingsUiEvent
import id.peta.nav.feature.settings.guidance.GuidanceSettingsViewModel
import id.peta.nav.feature.settings.language.LanguageSettingsScreen
import id.peta.nav.feature.settings.language.LanguageSettingsUiEvent
import id.peta.nav.feature.settings.language.LanguageSettingsViewModel
import id.peta.nav.feature.settings.reposter.ReposterSettingsScreen
import id.peta.nav.feature.settings.reposter.ReposterSettingsUiEvent
import id.peta.nav.feature.settings.reposter.ReposterSettingsViewModel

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

/** "Panduan & Getaran" route: haptic toggle, pattern previews, fixed reminder distances. */
fun NavGraphBuilder.guidanceSettingsDestination(navController: NavController, appContainer: AppContainer) {
    composable<GuidanceSettingsRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    GuidanceSettingsViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: GuidanceSettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    // ponytail: simulated vibration until the paired watch haptic transport lands
                    is GuidanceSettingsUiEvent.Vibrate -> Unit
                    GuidanceSettingsUiEvent.Dismiss -> navController.popBackStack()
                }
            }
        }

        GuidanceSettingsScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}

/** "Tampilan di Jam" route: live HUD preview plus display, street-line, and unit toggles. */
fun NavGraphBuilder.watchDisplaySettingsDestination(navController: NavController, appContainer: AppContainer) {
    composable<WatchDisplaySettingsRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    WatchDisplayViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: WatchDisplayViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    WatchDisplayUiEvent.Dismiss -> navController.popBackStack()
                }
            }
        }

        WatchDisplayScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}

/** "Notifikasi untuk Jam Lain" route: universal re-poster toggle plus live arrow preview. */
fun NavGraphBuilder.reposterSettingsDestination(navController: NavController, appContainer: AppContainer) {
    composable<ReposterSettingsRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ReposterSettingsViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: ReposterSettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    ReposterSettingsUiEvent.Dismiss -> navController.popBackStack()
                }
            }
        }

        ReposterSettingsScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}

/** "Bahasa & Tampilan" route: live Indonesian / English switch across the whole app. */
fun NavGraphBuilder.languageSettingsDestination(navController: NavController, appContainer: AppContainer) {
    composable<LanguageSettingsRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    LanguageSettingsViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: LanguageSettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    LanguageSettingsUiEvent.Dismiss -> navController.popBackStack()
                }
            }
        }

        LanguageSettingsScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}
