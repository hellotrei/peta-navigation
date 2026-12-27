package id.peta.nav.navigation

import androidx.navigation3.runtime.NavKey
import id.peta.nav.core.navigation.NavigationState
import id.peta.nav.core.navigation.Navigator

internal fun testNavigator(startRoute: NavKey = HomeRoute): Navigator = Navigator(
    NavigationState.inMemory(
        startRoute = startRoute,
        homeRoute = HomeRoute,
        topLevelRoutes = PetaRoutes.topLevelRoutes,
    ),
)
