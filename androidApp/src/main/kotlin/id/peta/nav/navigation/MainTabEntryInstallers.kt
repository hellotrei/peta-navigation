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
import id.peta.nav.core.platform.RuntimePermissions
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.connection.ConnectionScreen
import id.peta.nav.feature.connection.ConnectionViewModel
import id.peta.nav.feature.diagnostics.DiagnosticsScreen
import id.peta.nav.feature.diagnostics.DiagnosticsUiEvent
import id.peta.nav.feature.diagnostics.DiagnosticsViewModel
import id.peta.nav.feature.guide.IllustratedGuideScreen
import id.peta.nav.feature.guide.IllustratedGuideViewModel
import id.peta.nav.feature.home.HomeScreen
import id.peta.nav.feature.home.HomeViewModel
import id.peta.nav.feature.oemwizard.OemWizardScreen
import id.peta.nav.feature.oemwizard.OemWizardUiEvent
import id.peta.nav.feature.oemwizard.OemWizardViewModel
import id.peta.nav.feature.pockettest.PocketLockTestScreen
import id.peta.nav.feature.pockettest.PocketLockTestViewModel
import id.peta.nav.feature.recovery.RecoveryStatusScreen
import id.peta.nav.feature.recovery.RecoveryStatusViewModel
import id.peta.nav.feature.settings.SettingsScreen
import id.peta.nav.feature.settings.SettingsViewModel

fun mainTabEntryInstaller(appContainer: AppContainer): EntryProviderInstaller = {
    entry<HomeRoute>(metadata = PetaNavTransitions.tabMetadata() + PetaAdaptiveMetadata.listPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                HomeViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: HomeViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        HomeScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<ConnectionRoute>(metadata = PetaNavTransitions.tabMetadata() + PetaAdaptiveMetadata.listPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                ConnectionViewModel(
                    dispatchers = appContainer.dispatchers,
                    clock = appContainer.clock,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: ConnectionViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        ConnectionScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<SettingsRoute>(metadata = PetaNavTransitions.tabMetadata() + PetaAdaptiveMetadata.listPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                SettingsViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: SettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        SettingsScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<DiagnosticsRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                DiagnosticsViewModel(
                    dispatchers = appContainer.dispatchers,
                    clock = appContainer.clock,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    permissionProbe = appContainer.permissionProbe,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: DiagnosticsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val notifLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) {
            appContainer.syncSystemReadiness()
        }
        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    DiagnosticsUiEvent.OpenMapsNotificationSettings ->
                        appContainer.settingsLauncher.openAppNotificationSettings(
                            RuntimePermissions.PACKAGE_GOOGLE_MAPS,
                        )
                    DiagnosticsUiEvent.OpenAppDetails ->
                        appContainer.settingsLauncher.openAppDetails()
                    is DiagnosticsUiEvent.RequestNotificationPermissions ->
                        notifLauncher.launch(event.permissions.toTypedArray())
                    DiagnosticsUiEvent.OpenPromotedNotificationSettings ->
                        appContainer.settingsLauncher.openPromotedNotificationSettings()
                }
            }
        }
        DiagnosticsScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<OemWizardRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                OemWizardViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    detectedOem = appContainer.oemManufacturer,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: OemWizardViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    is OemWizardUiEvent.OpenBatterySettings ->
                        appContainer.settingsLauncher.openBatterySettings(event.oem)
                }
            }
        }
        OemWizardScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<PocketTestRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                PocketLockTestViewModel(
                    dispatchers = appContainer.dispatchers,
                    clock = appContainer.clock,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: PocketLockTestViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        PocketLockTestScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<IllustratedGuideRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                IllustratedGuideViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: IllustratedGuideViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        IllustratedGuideScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<RecoveryStatusRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                RecoveryStatusViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: RecoveryStatusViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        RecoveryStatusScreen(uiState = uiState, onAction = vm::onAction)
    }
}
