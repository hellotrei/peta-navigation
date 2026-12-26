package id.peta.nav.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.trip.ActiveTripScreen
import id.peta.nav.feature.trip.ActiveTripUiEvent
import id.peta.nav.feature.trip.ActiveTripViewModel

/** Route entry lives outside [PetaNavGraph] to keep that file under the 400-line ceiling. */
fun NavGraphBuilder.activeTripDestination(navController: NavController, appContainer: AppContainer) {
    composable<ActiveTripRoute> {
        val factory = remember(appContainer) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ActiveTripViewModel(
                        dispatchers = appContainer.dispatchers,
                        clock = appContainer.clock,
                        logger = appContainer.logger,
                        sessionStore = appContainer.sessionStore,
                        sessionStateMachine = appContainer.watchSessionStateMachine,
                    ) as T
            }
        }
        val vm: ActiveTripViewModel = viewModel(factory = factory)
        val uiState by vm.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(vm) {
            vm.events.collect { event ->
                when (event) {
                    ActiveTripUiEvent.ArrivalSummary -> navController.navigate(ArrivalSummaryRoute)
                    ActiveTripUiEvent.TripEnded -> navController.navigate(HomeRoute) {
                        popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }
        }

        ActiveTripScreen(
            uiState = uiState,
            onAction = vm::onAction,
        )
    }
}
