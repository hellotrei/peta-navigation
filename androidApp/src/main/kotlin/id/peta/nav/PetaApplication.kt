package id.peta.nav

import android.app.Application
import id.peta.nav.di.AppContainer

/** Application-scoped owner of manual DI graph and the rotation-safe Nav3 [id.peta.nav.core.navigation.Navigator]. */
class PetaApplication : Application() {
    val appContainer: AppContainer by lazy { AppContainer.create(applicationContext) }
}
