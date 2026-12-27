package id.peta.nav.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.peta.nav.core.navigation.EntryProviderInstaller
import id.peta.nav.core.navigation.PetaAdaptiveMetadata
import id.peta.nav.core.navigation.PetaNavTransitions
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.paywall.PaywallScreen
import id.peta.nav.feature.paywall.PaywallUiEvent
import id.peta.nav.feature.paywall.PaywallViewModel
import id.peta.nav.feature.settings.display.WatchDisplayScreen
import id.peta.nav.feature.settings.display.WatchDisplayViewModel
import id.peta.nav.feature.settings.guidance.GuidanceSettingsScreen
import id.peta.nav.feature.settings.guidance.GuidanceSettingsUiEvent
import id.peta.nav.feature.settings.guidance.GuidanceSettingsViewModel
import id.peta.nav.feature.settings.language.LanguageSettingsScreen
import id.peta.nav.feature.settings.language.LanguageSettingsViewModel
import id.peta.nav.feature.settings.privacy.AboutScreen
import id.peta.nav.feature.settings.privacy.OtaUpdatesScreen
import id.peta.nav.feature.settings.privacy.PrivacyAboutViewModel
import id.peta.nav.feature.settings.privacy.PrivacySettingsScreen
import id.peta.nav.feature.settings.reposter.ReposterSettingsScreen
import id.peta.nav.feature.settings.reposter.ReposterSettingsViewModel

fun settingsEntryInstaller(appContainer: AppContainer): EntryProviderInstaller = {
    entry<PaywallRoute>(metadata = PetaNavTransitions.modalMetadata() + PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                PaywallViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: PaywallViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    is PaywallUiEvent.EntitlementSimulated -> Unit
                    PaywallUiEvent.RestoreRequested -> Unit
                }
            }
        }
        PaywallScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<GuidanceSettingsRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                GuidanceSettingsViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: GuidanceSettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    // ponytail: simulated vibration until the paired watch haptic transport lands
                    is GuidanceSettingsUiEvent.Vibrate -> Unit
                }
            }
        }
        GuidanceSettingsScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<WatchDisplaySettingsRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                WatchDisplayViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: WatchDisplayViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        WatchDisplayScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<ReposterSettingsRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                ReposterSettingsViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: ReposterSettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        ReposterSettingsScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<LanguageSettingsRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                LanguageSettingsViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: LanguageSettingsViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        LanguageSettingsScreen(uiState = uiState, onAction = vm::onAction)
    }
    entry<PrivacySettingsRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                PrivacyAboutViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: PrivacyAboutViewModel = viewModel(factory = factory)
        val uiState by vm.privacyState.collectAsStateWithLifecycle()
        PrivacySettingsScreen(uiState = uiState, onAction = vm::onPrivacyAction)
    }
    entry<OtaUpdatesRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                PrivacyAboutViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: PrivacyAboutViewModel = viewModel(factory = factory)
        val uiState by vm.otaState.collectAsStateWithLifecycle()
        OtaUpdatesScreen(uiState = uiState, onAction = vm::onOtaAction)
    }
    entry<AboutRoute>(metadata = PetaAdaptiveMetadata.detailPane()) {
        val factory = remember(appContainer) {
            viewModelFactory {
                PrivacyAboutViewModel(
                    dispatchers = appContainer.dispatchers,
                    logger = appContainer.logger,
                    sessionStore = appContainer.sessionStore,
                    navigator = appContainer.navigator,
                )
            }
        }
        val vm: PrivacyAboutViewModel = viewModel(factory = factory)
        val uiState by vm.aboutState.collectAsStateWithLifecycle()
        AboutScreen(uiState = uiState, onAction = vm::onAboutAction)
    }
}
