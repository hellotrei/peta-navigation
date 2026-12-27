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
import id.peta.nav.feature.paywall.PaywallScreen
import id.peta.nav.feature.paywall.PaywallUiEvent
import id.peta.nav.feature.paywall.PaywallViewModel

/** Plan & paywall destination kept out of [PetaNavGraph] to stay under the 400-line ceiling. */
fun NavGraphBuilder.paywallDestination(navController: NavController, appContainer: AppContainer) {
    composable<PaywallRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PaywallViewModel(
                        dispatchers = appContainer.dispatchers,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: PaywallViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    is PaywallUiEvent.EntitlementSimulated -> Unit
                    PaywallUiEvent.RestoreRequested -> Unit
                    PaywallUiEvent.Dismiss -> navController.safePopBackStack()
                }
            }
        }

        PaywallScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}
