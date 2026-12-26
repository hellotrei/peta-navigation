package id.peta.nav.di

import id.peta.nav.core.platform.AndroidDispatcherProvider
import id.peta.nav.core.platform.AndroidMonotonicClock
import id.peta.nav.core.platform.AndroidSafeLogger
import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger

// ponytail: manual AppContainer, upgrade to Hilt/Koin when > 15 screens or > 4 DI levels
class AppContainer {
    val dispatchers: DispatcherProvider = AndroidDispatcherProvider()
    val clock: MonotonicClock = AndroidMonotonicClock()
    val logger: SafeLogger = AndroidSafeLogger()
    val oemManufacturer: OemManufacturer = OemManufacturer.detect()
    val sessionStore: UiSessionStore = UiSessionStore(clock = clock, logger = logger)
    val watchSessionStateMachine: WatchSessionStateMachine = WatchSessionStateMachine()
}
