package id.peta.nav.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.channels.Channel

class WearMainActivity : ComponentActivity() {

    private val events = Channel<WearHudUiEvent>(Channel.BUFFERED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val ambient = rememberAmbientModeManager().currentAmbientMode is AmbientMode.Ambient
                var uiState by remember { mutableStateOf(WearHudUiState.placeholder()) }
                LaunchedEffect(events) {
                    for (event in events) consume(event)
                }
                WearHudScreen(
                    uiState = uiState.copy(ambient = ambient),
                    onAction = { action ->
                        uiState = uiState.reduce(action)
                        events.trySend(action.toEvent())
                    },
                )
            }
        }
    }

    // ponytail: MessageClient send lands with the WatchTransportAdapter issue.
    private fun consume(event: WearHudUiEvent) {
        when (event) {
            is WearHudUiEvent.SendWatchCommand -> Unit
        }
    }
}
