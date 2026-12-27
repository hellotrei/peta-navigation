package id.peta.nav.core.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.SceneStrategy

/** Adaptive pane metadata helpers backed by Material 3 `ListDetailSceneStrategy` (Nav3). */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
object PetaAdaptiveMetadata {
    fun listPane(
        detailPlaceholder: @Composable () -> Unit = {},
    ): Map<String, Any> = ListDetailSceneStrategy.listPane(
        detailPlaceholder = { detailPlaceholder() },
    )

    fun detailPane(): Map<String, Any> = ListDetailSceneStrategy.detailPane()

    fun extraPane(): Map<String, Any> = ListDetailSceneStrategy.extraPane()
}

/** Provides adaptive scene strategies for `NavDisplay` (single-pane on phones, multi-pane on wide screens). */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun rememberPetaSceneStrategies(): List<SceneStrategy<NavKey>> =
    listOf(rememberListDetailSceneStrategy<NavKey>())
