package id.peta.nav.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider

/** Modular registration hook contributed by feature modules to the host `NavDisplay`. */
typealias EntryProviderInstaller = EntryProviderScope<NavKey>.() -> Unit

/** Combines all feature [EntryProviderInstaller] contributions into one Nav3 entry provider. */
fun aggregateEntryProvider(
    installers: Set<EntryProviderInstaller>,
): (NavKey) -> NavEntry<NavKey> = entryProvider {
    installers.forEach { installer -> installer() }
}
