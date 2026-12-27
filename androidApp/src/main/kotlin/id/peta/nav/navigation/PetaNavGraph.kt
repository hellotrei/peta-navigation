package id.peta.nav.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.peta.nav.core.ui.component.PetaFloatingBottomNav
import id.peta.nav.core.ui.component.PetaTab
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.connection.ConnectionScreen
import id.peta.nav.feature.connection.ConnectionUiEvent
import id.peta.nav.feature.connection.ConnectionViewModel
import id.peta.nav.feature.diagnostics.DiagnosticsScreen
import id.peta.nav.feature.diagnostics.DiagnosticsUiEvent
import id.peta.nav.feature.diagnostics.DiagnosticsViewModel
import id.peta.nav.feature.disclosure.DisclosureScreen
import id.peta.nav.feature.disclosure.DisclosureUiEvent
import id.peta.nav.feature.disclosure.DisclosureViewModel
import id.peta.nav.feature.home.HomeScreen
import id.peta.nav.feature.home.HomeUiEvent
import id.peta.nav.feature.home.HomeViewModel
import id.peta.nav.feature.oemwizard.OemWizardScreen
import id.peta.nav.feature.oemwizard.OemWizardUiEvent
import id.peta.nav.feature.oemwizard.OemWizardViewModel
import id.peta.nav.feature.onboarding.WatchBrandScreen
import id.peta.nav.feature.onboarding.WatchBrandUiEvent
import id.peta.nav.feature.onboarding.WatchBrandViewModel
import id.peta.nav.feature.pairing.NearbyWatchesScreen
import id.peta.nav.feature.pairing.NearbyWatchesUiEvent
import id.peta.nav.feature.pairing.NearbyWatchesViewModel
import id.peta.nav.feature.welcome.WelcomeScreen
import id.peta.nav.feature.welcome.WelcomeUiEvent
import id.peta.nav.feature.welcome.WelcomeViewModel
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun PetaNavGraph(appContainer: AppContainer) {
    val navController = rememberNavController()
    val sessionState by appContainer.sessionStore.state.collectAsStateWithLifecycle()
    val locale = sessionState.preferences.locale
    val startDestination = remember(appContainer) {
        PetaRoutes.startDestination(hasPairedWatch = appContainer.sessionStore.state.value.pairedWatch != null)
    }
    val currentTab = navController.currentBackStackEntryAsState().value?.destination?.petaTab()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = PetaColor.Background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = currentTab != null,
                enter = fadeIn(tween(PetaNavTransitions.BAR_ENTER_MS)) +
                    slideInVertically(tween(PetaNavTransitions.BAR_ENTER_MS)) { it / 2 },
                exit = fadeOut(tween(PetaNavTransitions.BAR_EXIT_MS)) +
                    slideOutVertically(tween(PetaNavTransitions.BAR_EXIT_MS)) { it / 2 },
            ) {
                PetaFloatingBottomNav(
                    selectedTab = currentTab ?: PetaTab.HOME,
                    labels = mapOf(
                        PetaTab.HOME to LangProvider.get(LangKeys.NAV_TAB_HOME, locale),
                        PetaTab.CONNECTION to LangProvider.get(LangKeys.NAV_TAB_CONNECTION, locale),
                        PetaTab.SETTINGS to LangProvider.get(LangKeys.NAV_TAB_SETTINGS, locale),
                    ),
                    onSelectTab = { tab -> navController.navigateToTab(tab) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { PetaNavTransitions.enter(this) },
            exitTransition = { PetaNavTransitions.exit(this) },
            popEnterTransition = { PetaNavTransitions.popEnter(this) },
            popExitTransition = { PetaNavTransitions.popExit(this) },
        ) {
            composable<HomeRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            HomeViewModel(
                                dispatchers = appContainer.dispatchers,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                            ) as T
                    }
                }
                val vm: HomeViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            HomeUiEvent.OpenTripStart -> navController.navigateSingleTop(TripStartRoute)
                            HomeUiEvent.OpenConnection -> navController.navigateToTab(PetaTab.CONNECTION)
                            HomeUiEvent.OpenDiagnostics -> navController.navigateSingleTop(DiagnosticsRoute)
                            HomeUiEvent.OpenMirroring -> navController.navigateSingleTop(
                                PetaRoutes.mirroringDestination(
                                    notificationAccess = vm.uiState.value.notificationAccess,
                                    hasActiveTrip = appContainer.sessionStore.state.value.activeDemo != null,
                                ),
                            )
                        }
                    }
                }

                HomeScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            composable<WelcomeRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            WelcomeViewModel(
                                dispatchers = appContainer.dispatchers,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                            ) as T
                    }
                }
                val vm: WelcomeViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            WelcomeUiEvent.OpenNearbyWatches -> navController.navigateSingleTop(NearbyWatchesRoute)
                            WelcomeUiEvent.OpenWatchBrand -> navController.navigateSingleTop(WatchBrandRoute)
                            WelcomeUiEvent.OpenReposterSettings -> navController.navigateSingleTop(ReposterSettingsRoute)
                            WelcomeUiEvent.OpenDemoMode -> navController.navigateSingleTop(DemoModeRoute)
                        }
                    }
                }

                WelcomeScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            composable<NearbyWatchesRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            NearbyWatchesViewModel(
                                dispatchers = appContainer.dispatchers,
                                clock = appContainer.clock,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                                sessionStateMachine = appContainer.watchSessionStateMachine,
                            ) as T
                    }
                }
                val vm: NearbyWatchesViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            NearbyWatchesUiEvent.OpenDisclosure -> navController.navigateSingleTop(DisclosureRoute)
                            NearbyWatchesUiEvent.OpenConnection -> navController.navigateToTab(PetaTab.CONNECTION)
                            NearbyWatchesUiEvent.Dismiss -> navController.safePopBackStack()
                        }
                    }
                }

                NearbyWatchesScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            composable<WatchBrandRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            WatchBrandViewModel(
                                dispatchers = appContainer.dispatchers,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                            ) as T
                    }
                }
                val vm: WatchBrandViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            WatchBrandUiEvent.OpenNearbyWatches -> navController.navigateSingleTop(NearbyWatchesRoute)
                            WatchBrandUiEvent.OpenConnection -> navController.navigateToTab(PetaTab.CONNECTION)
                        }
                    }
                }

                WatchBrandScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            composable<DisclosureRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            DisclosureViewModel(
                                dispatchers = appContainer.dispatchers,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                            ) as T
                    }
                }
                val vm: DisclosureViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            DisclosureUiEvent.OpenConnection -> navController.navigateToTab(PetaTab.CONNECTION)
                            DisclosureUiEvent.Dismiss -> navController.safePopBackStack()
                        }
                    }
                }

                DisclosureScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            composable<ConnectionRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            ConnectionViewModel(
                                dispatchers = appContainer.dispatchers,
                                clock = appContainer.clock,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                            ) as T
                    }
                }
                val vm: ConnectionViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            ConnectionUiEvent.OpenNearbyWatches -> navController.navigateSingleTop(NearbyWatchesRoute)
                            ConnectionUiEvent.OpenOemWizard -> navController.navigateSingleTop(OemWizardRoute)
                            ConnectionUiEvent.OpenPocketTest -> navController.navigateSingleTop(PocketTestRoute)
                            ConnectionUiEvent.OpenDisclosure -> navController.navigateSingleTop(DisclosureRoute)
                            ConnectionUiEvent.OpenIllustratedGuide -> navController.navigateSingleTop(IllustratedGuideRoute)
                            ConnectionUiEvent.OpenRecovery -> navController.navigateSingleTop(RecoveryStatusRoute)
                        }
                    }
                }

                ConnectionScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            settingsDestination(navController, appContainer)
            composable<OemWizardRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            OemWizardViewModel(
                                dispatchers = appContainer.dispatchers,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                                detectedOem = appContainer.oemManufacturer,
                            ) as T
                    }
                }
                val vm: OemWizardViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            OemWizardUiEvent.Completed -> navController.safePopBackStack()
                        }
                    }
                }

                OemWizardScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            composable<DiagnosticsRoute> {
                val factory = remember(appContainer) {
                    object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            DiagnosticsViewModel(
                                dispatchers = appContainer.dispatchers,
                                clock = appContainer.clock,
                                logger = appContainer.logger,
                                sessionStore = appContainer.sessionStore,
                            ) as T
                    }
                }
                val vm: DiagnosticsViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            DiagnosticsUiEvent.OpenNearbyWatches -> navController.navigateSingleTop(NearbyWatchesRoute)
                            DiagnosticsUiEvent.OpenDisclosure -> navController.navigateSingleTop(DisclosureRoute)
                            DiagnosticsUiEvent.OpenOemWizard -> navController.navigateSingleTop(OemWizardRoute)
                        }
                    }
                }

                DiagnosticsScreen(uiState = uiState, onAction = vm::onAction)
            }
            pocketTestDestination(navController, appContainer)
            tripStartDestination(navController, appContainer)
            activeTripDestination(navController, appContainer)
            arrivalSummaryDestination(navController, appContainer)
            paywallDestination(navController, appContainer)
            guidanceSettingsDestination(navController, appContainer)
            watchDisplaySettingsDestination(navController, appContainer)
            reposterSettingsDestination(navController, appContainer)
            languageSettingsDestination(navController, appContainer)
            privacySettingsDestination(navController, appContainer)
            otaUpdatesDestination(navController, appContainer)
            aboutDestination(navController, appContainer)
            demoModeDestination(navController, appContainer)
            watchCustomizationDestinations(navController, appContainer)
        }
    }
}

private fun NavDestination.petaTab(): PetaTab? = when {
    hasRoute<HomeRoute>() -> PetaTab.HOME
    hasRoute<ConnectionRoute>() -> PetaTab.CONNECTION
    hasRoute<SettingsRoute>() -> PetaTab.SETTINGS
    else -> null
}
