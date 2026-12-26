package id.peta.nav.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.peta.nav.core.ui.component.PetaFloatingBottomNav
import id.peta.nav.core.ui.component.PetaTab
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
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
import id.peta.nav.shared.i18n.AppLocale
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
            if (currentTab != null) {
                PetaFloatingBottomNav(
                    selectedTab = currentTab,
                    labels = mapOf(
                        PetaTab.HOME to LangProvider.get(LangKeys.NAV_TAB_HOME, locale),
                        PetaTab.CONNECTION to LangProvider.get(LangKeys.NAV_TAB_CONNECTION, locale),
                        PetaTab.SETTINGS to LangProvider.get(LangKeys.NAV_TAB_SETTINGS, locale),
                    ),
                    onSelectTab = { tab ->
                        navController.navigate(PetaRoutes.routeForTab(tab)) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding),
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
                            HomeUiEvent.OpenTripStart -> navController.navigate(TripStartRoute)
                            HomeUiEvent.OpenConnection -> navController.navigate(ConnectionRoute)
                            HomeUiEvent.OpenDiagnostics -> navController.navigate(DiagnosticsRoute)
                            HomeUiEvent.OpenMirroring -> navController.navigate(
                                if (vm.uiState.value.notificationAccess) ActiveTripRoute else DisclosureRoute,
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
                            ) as T
                    }
                }
                val vm: WelcomeViewModel = viewModel(factory = factory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            WelcomeUiEvent.OpenNearbyWatches -> navController.navigate(NearbyWatchesRoute)
                            WelcomeUiEvent.OpenWatchBrand -> navController.navigate(WatchBrandRoute)
                            WelcomeUiEvent.OpenReposterSettings -> navController.navigate(ReposterSettingsRoute)
                            WelcomeUiEvent.OpenDemoMode -> navController.navigate(DemoModeRoute)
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
                            NearbyWatchesUiEvent.OpenDisclosure -> navController.navigate(DisclosureRoute)
                            NearbyWatchesUiEvent.OpenConnection -> navController.navigate(ConnectionRoute)
                            NearbyWatchesUiEvent.Dismiss -> navController.popBackStack()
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
                            WatchBrandUiEvent.OpenNearbyWatches -> navController.navigate(NearbyWatchesRoute)
                            WatchBrandUiEvent.OpenConnection -> navController.navigate(ConnectionRoute)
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
                            DisclosureUiEvent.OpenConnection -> navController.navigate(ConnectionRoute)
                            DisclosureUiEvent.Dismiss -> navController.popBackStack()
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
                            ConnectionUiEvent.OpenNearbyWatches -> navController.navigate(NearbyWatchesRoute)
                            ConnectionUiEvent.OpenOemWizard -> navController.navigate(OemWizardRoute)
                            ConnectionUiEvent.OpenPocketTest -> navController.navigate(PocketTestRoute)
                            ConnectionUiEvent.OpenDisclosure -> navController.navigate(DisclosureRoute)
                        }
                    }
                }

                ConnectionScreen(
                    uiState = uiState,
                    onAction = vm::onAction,
                )
            }
            composable<SettingsRoute> { PetaRoutePlaceholder(locale) }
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
                            OemWizardUiEvent.Completed -> navController.popBackStack()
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
                            DiagnosticsUiEvent.OpenNearbyWatches -> navController.navigate(NearbyWatchesRoute)
                            DiagnosticsUiEvent.OpenDisclosure -> navController.navigate(DisclosureRoute)
                            DiagnosticsUiEvent.OpenOemWizard -> navController.navigate(OemWizardRoute)
                        }
                    }
                }

                DiagnosticsScreen(uiState = uiState, onAction = vm::onAction)
            }
            pocketTestDestination(navController, appContainer)
            composable<TripStartRoute> { PetaRoutePlaceholder(locale) }
            composable<ActiveTripRoute> { PetaRoutePlaceholder(locale) }
            composable<ArrivalSummaryRoute> { PetaRoutePlaceholder(locale) }
            composable<PaywallRoute> { PetaRoutePlaceholder(locale) }
            composable<GuidanceSettingsRoute> { PetaRoutePlaceholder(locale) }
            composable<WatchDisplaySettingsRoute> { PetaRoutePlaceholder(locale) }
            composable<ReposterSettingsRoute> { PetaRoutePlaceholder(locale) }
            composable<LanguageSettingsRoute> { PetaRoutePlaceholder(locale) }
            composable<PrivacySettingsRoute> { PetaRoutePlaceholder(locale) }
            composable<OtaUpdatesRoute> { PetaRoutePlaceholder(locale) }
            composable<AboutRoute> { PetaRoutePlaceholder(locale) }
            composable<DemoModeRoute> { PetaRoutePlaceholder(locale) }
        }
    }
}

private fun NavDestination.petaTab(): PetaTab? = when {
    hasRoute<HomeRoute>() -> PetaTab.HOME
    hasRoute<ConnectionRoute>() -> PetaTab.CONNECTION
    hasRoute<SettingsRoute>() -> PetaTab.SETTINGS
    else -> null
}

// ponytail: shared placeholder until each [UI-06]-[UI-25] issue swaps in its real screen
@Composable
private fun PetaRoutePlaceholder(locale: AppLocale, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PetaColor.Background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(PetaDp.lg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = LangProvider.get(LangKeys.COMMON_COMING_SOON, locale),
                style = MaterialTheme.typography.bodyMedium,
                color = PetaColor.TextSecondary,
            )
        }
    }
}
