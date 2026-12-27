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
import id.peta.nav.feature.demo.DemoModeScreen
import id.peta.nav.feature.demo.DemoModeUiEvent
import id.peta.nav.feature.demo.DemoModeViewModel

/** Route entry lives outside [PetaNavGraph] to keep that file under the 400-line ceiling. */
fun NavGraphBuilder.demoModeDestination(navController: NavController, appContainer: AppContainer) {
    composable<DemoModeRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DemoModeViewModel(
                        dispatchers = appContainer.dispatchers,
                        clock = appContainer.clock,
                        logger = appContainer.logger,
                        locale = appContainer.sessionStore.state.value.preferences.locale,
                    ) as T
            }
        }
        val vm: DemoModeViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    DemoModeUiEvent.Dismiss -> navController.safePopBackStack()
                }
            }
        }

        DemoModeScreen(uiState = uiState, onAction = vm::onAction)
    }
}
