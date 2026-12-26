package id.peta.nav.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.wear.compose.material3.MaterialTheme
import id.peta.nav.shared.i18n.AppLocale

class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                WearHudScreen(
                    locale = AppLocale.ID,
                    isConnected = false,
                    isAmbient = false,
                )
            }
        }
    }
}
