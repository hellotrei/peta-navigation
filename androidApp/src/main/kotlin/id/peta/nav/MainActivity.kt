package id.peta.nav

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.di.AppContainer
import id.peta.nav.navigation.PetaNavGraph

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AppContainer() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PetaTheme {
                PetaNavGraph(appContainer = appContainer)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        appContainer.sessionStore.onAppResumed()
    }
}
