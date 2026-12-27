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
import id.peta.nav.feature.trip.TripStartScreen
import id.peta.nav.feature.trip.TripStartUiEvent
import id.peta.nav.feature.trip.TripStartViewModel

/** Route entry lives outside [PetaNavGraph] to keep that file under the 400-line ceiling. */
fun NavGraphBuilder.tripStartDestination(navController: NavController, appContainer: AppContainer) {
    composable<TripStartRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TripStartViewModel(
                        dispatchers = appContainer.dispatchers,
                        clock = appContainer.clock,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                        sessionStateMachine = appContainer.watchSessionStateMachine,
                    ) as T
            }
        }
        val vm: TripStartViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    // ponytail: handoff lands on the mirroring screen; real Maps intent lands with the mirroring service
                    TripStartUiEvent.LaunchMapsHandoff -> navController.navigateSingleTop(
                        if (appContainer.sessionStore.state.value.readiness.notificationAccess) {
                            ActiveTripRoute
                        } else {
                            DisclosureRoute
                        },
                    )
                    TripStartUiEvent.OpenActiveTrip -> navController.navigateSingleTop(ActiveTripRoute)
                }
            }
        }

        TripStartScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}
