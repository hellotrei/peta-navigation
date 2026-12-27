package id.peta.nav.feature.settings.display

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import id.peta.nav.core.ui.component.PetaCircleIconButton
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.WatchBrand
import id.peta.nav.shared.model.WatchModelCatalog
import id.peta.nav.shared.model.WatchModelOption
import id.peta.nav.shared.model.WatchShape

/** Screen 12: multi-brand grouped smartwatch model picker modal (`Bulat` / `Kotak`). */
@Composable
internal fun WatchModelPickerOverlay(
    locale: AppLocale,
    selectedModel: WatchModelOption,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, locale) }
    val groups = listOf(
        t(LangKeys.WATCH_DISPLAY_MODEL_GROUP_WEAR) to WatchModelCatalog.options.filter { it.brand == WatchBrand.WEAR_OS },
        t(LangKeys.WATCH_DISPLAY_MODEL_GROUP_GARMIN) to WatchModelCatalog.options.filter { it.brand == WatchBrand.GARMIN },
        t(LangKeys.WATCH_DISPLAY_MODEL_GROUP_HUAWEI_AMAZFIT) to WatchModelCatalog.options.filter {
            it.brand == WatchBrand.HUAWEI || it.brand == WatchBrand.AMAZFIT
        },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PetaColor.Background.copy(alpha = PetaDp.modalBackdropAlpha))
            .clickable(onClick = onDismiss)
            .padding(horizontal = PetaDp.lg, vertical = PetaDp.xxl),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {}),
            shape = PetaShapes.sheet,
            color = PetaColor.ModalSurface,
            border = BorderStroke(PetaDp.hairline, PetaColor.SheetBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(PetaDp.xl),
                verticalArrangement = Arrangement.spacedBy(PetaDp.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t(LangKeys.WATCH_DISPLAY_MODEL_TITLE),
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = modelDisplayLabel(selectedModel, locale),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PetaCircleIconButton(
                        icon = PetaIcons.Close,
                        contentDescription = t(LangKeys.COMMON_CLOSE),
                        onClick = onDismiss,
                        containerColor = PetaColor.ModalActionSurface,
                        borderColor = PetaColor.ModalActionBorder,
                    )
                }

                groups.forEach { (groupTitle, models) ->
                    Text(
                        text = groupTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = PetaColor.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = PetaDp.xs),
                    )
                    models.forEach { option ->
                        val isSelected = option.id == selectedModel.id
                        ModelOptionPill(
                            label = modelDisplayLabel(option, locale),
                            selected = isSelected,
                            onClick = { onSelect(option.id) },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(top = PetaDp.xs)
                        .size(PetaDp.modalScrollHint)
                        .clip(CircleShape)
                        .background(PetaColor.ModalActionSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PetaIcons.ChevronDown,
                        contentDescription = null,
                        tint = PetaColor.TextSecondary,
                        modifier = Modifier.size(PetaDp.lg),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(PetaDp.modalRowHeight)
            .clip(PetaShapes.pill)
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = PetaShapes.pill,
        color = if (selected) PetaColor.AccentSoft else PetaColor.SurfaceElevated,
        border = BorderStroke(PetaDp.hairline, if (selected) PetaColor.AccentBorder else PetaColor.Border),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PetaDp.lg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) PetaColor.Accent else PetaColor.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(PetaDp.sm)
                        .clip(CircleShape)
                        .background(PetaColor.Accent),
                )
            }
        }
    }
}

private fun modelDisplayLabel(option: WatchModelOption, locale: AppLocale): String {
    val shapeKey = if (option.shape == WatchShape.SQUARE) {
        LangKeys.WATCH_DISPLAY_SHAPE_SQUARE
    } else {
        LangKeys.WATCH_DISPLAY_SHAPE_ROUND
    }
    return LangProvider.get(LangKeys.WATCH_DISPLAY_MODEL_LABEL_FMT, locale)
        .format(option.displayName, LangProvider.get(shapeKey, locale))
}
