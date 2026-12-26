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
import id.peta.nav.feature.pockettest.PocketLockTestScreen
import id.peta.nav.feature.pockettest.PocketLockTestViewModel
import id.peta.nav.feature.pockettest.PocketTestUiEvent

/** Route entry lives outside [PetaNavGraph] to keep that file under the 400-line ceiling. */
fun NavGraphBuilder.pocketTestDestination(navController: NavController, appContainer: AppContainer) {
    composable<PocketTestRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PocketLockTestViewModel(
                        dispatchers = appContainer.dispatchers,
                        clock = appContainer.clock,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                    ) as T
            }
        }
        val vm: PocketLockTestViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    PocketTestUiEvent.OpenHome -> navController.navigate(HomeRoute) {
                        popUpTo(HomeRoute) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }

        PocketLockTestScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}
