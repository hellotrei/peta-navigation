package id.peta.nav

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.navigation.PetaDeepLinkParser
import id.peta.nav.navigation.PetaNavDisplay

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { (application as PetaApplication).appContainer }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val initialDeepLink = if (savedInstanceState == null) {
            PetaDeepLinkParser.parse(intent?.dataString)
        } else {
            null
        }
        setContent {
            PetaTheme {
                PetaNavDisplay(
                    appContainer = appContainer,
                    initialDeepLink = initialDeepLink,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PetaDeepLinkParser.parse(intent.dataString)?.let { syntheticStack ->
            appContainer.navigator.navigateWithSyntheticStack(syntheticStack)
        }
    }

    override fun onResume() {
        super.onResume()
        appContainer.sessionStore.onAppResumed()
    }
}
