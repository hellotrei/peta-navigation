package id.peta.nav.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/** Eliminates repetitive anonymous `ViewModelProvider.Factory` boilerplate across entry installers. */
internal inline fun <reified VM : ViewModel> viewModelFactory(
    crossinline create: () -> VM,
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
}
