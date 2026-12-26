package id.peta.nav.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes

/** Top-level destinations of the floating pill navigation. */
enum class PetaTab {
    HOME,
    CONNECTION,
    SETTINGS,
    ;

    val icon: ImageVector
        get() = when (this) {
            HOME -> PetaIcons.Home
            CONNECTION -> PetaIcons.Signal
            SETTINGS -> PetaIcons.Gear
        }
}

/**
 * Floating pill 3-tab bar. Callers pass localized [labels]; the bar only adds
 * runtime navigation-bar insets so it clears the system gesture area.
 */
@Composable
fun PetaFloatingBottomNav(
    selectedTab: PetaTab,
    labels: Map<PetaTab, String>,
    onSelectTab: (PetaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = PetaDp.bottomNavMargin, vertical = PetaDp.sm),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PetaShapes.pill,
            color = PetaColor.NavBarSurface,
            border = BorderStroke(PetaDp.border, PetaColor.NavBarBorder),
        ) {
            Row(
                modifier = Modifier
                    .height(PetaDp.bottomNavHeight)
                    .padding(PetaDp.bottomNavInset)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PetaTab.entries.forEach { tab ->
                    PetaNavTab(
                        tab = tab,
                        label = labels[tab].orEmpty(),
                        selected = tab == selectedTab,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PetaNavTab(
    tab: PetaTab,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) PetaColor.Accent else PetaColor.TextSecondary
    Column(
        modifier = modifier
            .height(PetaDp.bottomNavHeight - PetaDp.bottomNavInset * 2)
            .clip(PetaShapes.pill)
            .background(if (selected) PetaColor.AccentSoft else PetaColor.NavBarSurface)
            .then(
                if (selected) {
                    Modifier.border(PetaDp.border, PetaColor.AccentBorder, PetaShapes.pill)
                } else {
                    Modifier
                },
            )
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(PetaDp.icon),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}

/** Elevated bottom sheet surface with grabber and safe bottom inset. */
@Composable
fun PetaBottomSheetContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        shape = PetaShapes.sheet,
        color = PetaColor.ModalSurface,
        border = BorderStroke(PetaDp.border, PetaColor.SheetBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PetaDp.lg, vertical = PetaDp.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(PetaDp.sheetGrabberWidth, PetaDp.sheetGrabberHeight)
                    .clip(PetaShapes.pill)
                    .background(PetaColor.SheetGrabber),
            )
            Spacer(modifier = Modifier.height(PetaDp.md))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(PetaDp.md),
                content = content,
            )
        }
    }
}
