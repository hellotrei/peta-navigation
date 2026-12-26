package id.peta.nav.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.peta.nav.di.AppContainer
import id.peta.nav.feature.home.HomeScreen
import id.peta.nav.feature.home.HomeUiEvent
import id.peta.nav.feature.home.HomeViewModel
import id.peta.nav.shared.i18n.LangProvider
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Composable
fun PetaNavGraph(appContainer: AppContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
    ) {
        composable<HomeRoute> {
            val factory = remember(appContainer) {
                object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        HomeViewModel(
                            dispatchers = appContainer.dispatchers,
                            clock = appContainer.clock,
                            logger = appContainer.logger,
                            oemManufacturer = appContainer.oemManufacturer,
                        ) as T
                }
            }
            val vm: HomeViewModel = viewModel(factory = factory)
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(vm, uiState.locale) {
                vm.events.collect { event ->
                    when (event) {
                        is HomeUiEvent.ShowMessage -> {
                            snackbarHostState.showSnackbar(LangProvider.get(event.key, uiState.locale))
                        }
                    }
                }
            }

            HomeScreen(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onAction = vm::onAction,
            )
        }
    }
}
