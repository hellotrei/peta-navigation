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
import id.peta.nav.feature.settings.privacy.AboutScreen
import id.peta.nav.feature.settings.privacy.AboutUiAction
import id.peta.nav.feature.settings.privacy.AboutUiEvent
import id.peta.nav.feature.settings.privacy.OtaUpdatesScreen
import id.peta.nav.feature.settings.privacy.OtaUpdatesUiAction
import id.peta.nav.feature.settings.privacy.OtaUpdatesUiEvent
import id.peta.nav.feature.settings.privacy.PrivacyAboutViewModel
import id.peta.nav.feature.settings.privacy.PrivacySettingsScreen
import id.peta.nav.feature.settings.privacy.PrivacySettingsUiAction
import id.peta.nav.feature.settings.privacy.PrivacySettingsUiEvent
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
                    SettingsUiEvent.OpenPaywall -> navController.navigateSingleTop(PaywallRoute)
                    SettingsUiEvent.OpenGuidance -> navController.navigateSingleTop(GuidanceSettingsRoute)
                    SettingsUiEvent.OpenWatchDisplay -> navController.navigateSingleTop(WatchDisplaySettingsRoute)
                    SettingsUiEvent.OpenReposter -> navController.navigateSingleTop(ReposterSettingsRoute)
                    SettingsUiEvent.OpenStability -> navController.navigateSingleTop(DiagnosticsRoute)
                    SettingsUiEvent.OpenLanguage -> navController.navigateSingleTop(LanguageSettingsRoute)
                    SettingsUiEvent.OpenPrivacy -> navController.navigateSingleTop(PrivacySettingsRoute)
                    SettingsUiEvent.OpenUpdates -> navController.navigateSingleTop(OtaUpdatesRoute)
                    SettingsUiEvent.OpenAbout -> navController.navigateSingleTop(AboutRoute)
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
                    GuidanceSettingsUiEvent.Dismiss -> navController.safePopBackStack()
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
                    WatchDisplayUiEvent.OpenFullPreview -> navController.navigateSingleTop(FullWatchPreviewRoute)
                    WatchDisplayUiEvent.OpenTextColor -> navController.navigateSingleTop(TextColorSettingsRoute)
                    WatchDisplayUiEvent.OpenScreenInfo -> navController.navigateSingleTop(ScreenInfoSettingsRoute)
                    WatchDisplayUiEvent.OpenMapMode -> navController.navigateSingleTop(MapModeSettingsRoute)
                    WatchDisplayUiEvent.OpenDemoPreview -> navController.navigateSingleTop(DemoModeRoute)
                    WatchDisplayUiEvent.OpenGuidance -> navController.navigateSingleTop(GuidanceSettingsRoute)
                    WatchDisplayUiEvent.Dismiss -> navController.safePopBackStack()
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
                    ReposterSettingsUiEvent.Dismiss -> navController.safePopBackStack()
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
                    LanguageSettingsUiEvent.Dismiss -> navController.safePopBackStack()
                }
            }
        }

        LanguageSettingsScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}

/** "Privasi & Keamanan" route: RAM-only promise, opt-in anonymous diagnostics, clear local settings. */
fun NavGraphBuilder.privacySettingsDestination(navController: NavController, appContainer: AppContainer) {
    composable<PrivacySettingsRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PrivacyAboutViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: PrivacyAboutViewModel = viewModel(factory = factory)
        val uiState by vm.privacyState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.privacyEvents.collect { event ->
                when (event) {
                    PrivacySettingsUiEvent.Dismiss -> navController.safePopBackStack()
                }
            }
        }

        PrivacySettingsScreen(
            uiState = uiState,
            onAction = vm::onPrivacyAction,
        )
    }
}

/** "Pembaruan Otomatis" route: compatibility pack version plus rollback health status. */
fun NavGraphBuilder.otaUpdatesDestination(navController: NavController, appContainer: AppContainer) {
    composable<OtaUpdatesRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PrivacyAboutViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: PrivacyAboutViewModel = viewModel(factory = factory)
        val uiState by vm.otaState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.otaEvents.collect { event ->
                when (event) {
                    OtaUpdatesUiEvent.Dismiss -> navController.safePopBackStack()
                }
            }
        }

        OtaUpdatesScreen(
            uiState = uiState,
            onAction = vm::onOtaAction,
        )
    }
}

/** "Tentang Peta" route: app version, MIT license summary, and clean-room notice. */
fun NavGraphBuilder.aboutDestination(navController: NavController, appContainer: AppContainer) {
    composable<AboutRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PrivacyAboutViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: PrivacyAboutViewModel = viewModel(factory = factory)
        val uiState by vm.aboutState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.aboutEvents.collect { event ->
                when (event) {
                    AboutUiEvent.Dismiss -> navController.safePopBackStack()
                }
            }
        }

        AboutScreen(
            uiState = uiState,
            onAction = vm::onAboutAction,
        )
    }
}
