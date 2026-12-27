package id.peta.nav.di

import id.peta.nav.core.navigation.EntryProviderInstaller
import id.peta.nav.core.navigation.NavigationState
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.core.platform.AndroidDispatcherProvider
import id.peta.nav.core.platform.AndroidMonotonicClock
import id.peta.nav.core.platform.AndroidSafeLogger
import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.demo.demoModeEntryInstaller
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.PetaRoutes
import id.peta.nav.navigation.mainTabEntryInstaller
import id.peta.nav.navigation.onboardingEntryInstaller
import id.peta.nav.navigation.settingsEntryInstaller
import id.peta.nav.navigation.tripEntryInstaller
import id.peta.nav.navigation.watchCustomizationEntryInstaller
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger

// ponytail: manual AppContainer, upgrade to Koin when > 4 DI levels or multiple build flavors require binding swaps
class AppContainer {
    val dispatchers: DispatcherProvider = AndroidDispatcherProvider()
    val clock: MonotonicClock = AndroidMonotonicClock()
    val logger: SafeLogger = AndroidSafeLogger()
    val oemManufacturer: OemManufacturer = OemManufacturer.detect()
    val sessionStore: UiSessionStore = UiSessionStore(clock = clock, logger = logger)
    val watchSessionStateMachine: WatchSessionStateMachine = WatchSessionStateMachine()
    val navigator: Navigator = Navigator(
        NavigationState.inMemory(
            startRoute = PetaRoutes.startDestination(hasPairedWatch = false),
            homeRoute = HomeRoute,
            topLevelRoutes = PetaRoutes.topLevelRoutes,
        ),
    )

    /** Manual multibinding equivalent aggregating every module's Nav3 [EntryProviderInstaller]. */
    fun entryInstallers(): Set<EntryProviderInstaller> = setOf(
        onboardingEntryInstaller(this),
        mainTabEntryInstaller(this),
        tripEntryInstaller(this),
        settingsEntryInstaller(this),
        watchCustomizationEntryInstaller(this),
        demoModeEntryInstaller(
            dispatchers = dispatchers,
            clock = clock,
            logger = logger,
            navigator = navigator,
        ),
    )
}
