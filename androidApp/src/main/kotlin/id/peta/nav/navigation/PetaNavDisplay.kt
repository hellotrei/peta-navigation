package id.peta.nav.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import id.peta.nav.core.navigation.PetaNavTransitions
import id.peta.nav.core.navigation.aggregateEntryProvider
import id.peta.nav.core.navigation.rememberNavigationState
import id.peta.nav.core.navigation.rememberPetaSceneStrategies
import id.peta.nav.core.navigation.toDecoratedEntries
import id.peta.nav.core.ui.component.PetaFloatingBottomNav
import id.peta.nav.core.ui.component.PetaTab
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.di.AppContainer
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

/** Root Nav3 display owning the multi-backstack [id.peta.nav.core.navigation.NavigationState] and floating tab bar. */
@Composable
fun PetaNavDisplay(
    appContainer: AppContainer,
    initialDeepLink: List<NavKey>? = null,
) {
    val sessionState by appContainer.sessionStore.state.collectAsStateWithLifecycle()
    val locale = sessionState.preferences.locale
    val startRoute = remember(appContainer) {
        PetaRoutes.startDestination(hasPairedWatch = appContainer.sessionStore.state.value.pairedWatch != null)
    }
    val navigationState = rememberNavigationState(
        startRoute = startRoute,
        homeRoute = HomeRoute,
        topLevelRoutes = PetaRoutes.topLevelRoutes,
    )
    SideEffect {
        appContainer.navigator.bind(navigationState)
    }
    LaunchedEffect(initialDeepLink) {
        if (initialDeepLink != null) {
            appContainer.navigator.navigateWithSyntheticStack(initialDeepLink)
        }
    }

    val entryProvider = remember(appContainer) {
        aggregateEntryProvider(appContainer.entryInstallers())
    }
    val entries = navigationState.toDecoratedEntries(entryProvider = entryProvider)
    val sceneStrategies = rememberPetaSceneStrategies()
    val currentTab = PetaRoutes.topLevelTab(navigationState.currentRoute)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = PetaColor.Background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = currentTab != null,
                enter = fadeIn(tween(PetaNavTransitions.BAR_ENTER_MS)) +
                    slideInVertically(tween(PetaNavTransitions.BAR_ENTER_MS)) { it / 2 },
                exit = fadeOut(tween(PetaNavTransitions.BAR_EXIT_MS)) +
                    slideOutVertically(tween(PetaNavTransitions.BAR_EXIT_MS)) { it / 2 },
            ) {
                PetaFloatingBottomNav(
                    selectedTab = currentTab ?: PetaTab.HOME,
                    labels = mapOf(
                        PetaTab.HOME to LangProvider.get(LangKeys.NAV_TAB_HOME, locale),
                        PetaTab.CONNECTION to LangProvider.get(LangKeys.NAV_TAB_CONNECTION, locale),
                        PetaTab.SETTINGS to LangProvider.get(LangKeys.NAV_TAB_SETTINGS, locale),
                    ),
                    onSelectTab = { tab -> appContainer.navigator.selectTab(PetaRoutes.routeForTab(tab)) },
                )
            }
        },
    ) { innerPadding ->
        NavDisplay(
            entries = entries,
            modifier = Modifier.padding(innerPadding),
            sceneStrategies = sceneStrategies,
            transitionSpec = PetaNavTransitions.forwardSpec,
            popTransitionSpec = PetaNavTransitions.popSpec,
            predictivePopTransitionSpec = PetaNavTransitions.predictivePopSpec,
            onBack = { appContainer.navigator.goBack() },
        )
    }
}
