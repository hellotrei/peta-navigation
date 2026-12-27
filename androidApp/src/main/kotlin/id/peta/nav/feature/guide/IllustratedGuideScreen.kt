package id.peta.nav.feature.guide

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCircleIconButton
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.component.PetaTonalButton
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.GuideOemBrand

/** Screen 16: Illustrated 3-step OEM background battery setup guide. */
@Composable
fun IllustratedGuideScreen(
    uiState: IllustratedGuideUiState,
    onAction: (IllustratedGuideUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val step = uiState.currentStep
    val stepNumber = uiState.stepIndex + 1

    Scaffold(modifier = modifier.fillMaxSize(), containerColor = PetaColor.Background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(PetaDp.lg),
            verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                PetaCircleIconButton(
                    icon = PetaIcons.ChevronLeft,
                    contentDescription = t(LangKeys.COMMON_BACK),
                    onClick = { onAction(IllustratedGuideUiAction.Dismiss) },
                )
                Text(
                    text = t(LangKeys.GUIDE_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = t(LangKeys.GUIDE_STEP_COUNTER_FMT).format(stepNumber),
                    style = MaterialTheme.typography.labelLarge,
                    color = PetaColor.TextSecondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
            ) {
                listOf(
                    GuideOemBrand.XIAOMI to LangKeys.GUIDE_OEM_XIAOMI,
                    GuideOemBrand.SAMSUNG to LangKeys.GUIDE_OEM_SAMSUNG,
                    GuideOemBrand.OPPO to LangKeys.GUIDE_OEM_OPPO,
                    GuideOemBrand.VIVO to LangKeys.GUIDE_OEM_VIVO,
                ).forEach { (brand, key) ->
                    val active = uiState.selectedBrand == brand
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PetaShapes.pill)
                            .clickable(role = Role.Tab, onClick = { onAction(IllustratedGuideUiAction.SelectBrand(brand)) }),
                        shape = PetaShapes.pill,
                        color = if (active) PetaColor.AccentSoft else PetaColor.Surface,
                        border = BorderStroke(PetaDp.hairline, if (active) PetaColor.AccentBorder else PetaColor.BorderSoft),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = PetaDp.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t(key),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) PetaColor.Accent else PetaColor.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = PetaShapes.cardPreview,
                color = PetaColor.Surface,
                border = BorderStroke(PetaDp.hairline, PetaColor.BorderSoft),
            ) {
                Column(
                    modifier = Modifier.padding(PetaDp.lg),
                    verticalArrangement = Arrangement.spacedBy(PetaDp.md),
                ) {
                    PhoneMockupIllustration(t = t, activeIndex = uiState.stepIndex)
                    PetaStatusBadge(
                        text = t(LangKeys.GUIDE_STEP_BADGE_FMT).format(stepNumber),
                        color = PetaColor.Accent,
                    )
                    Text(text = t(step.titleKey), style = MaterialTheme.typography.titleMedium)
                    Text(text = t(step.bodyKey), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = t(step.tipKey),
                        style = MaterialTheme.typography.labelSmall,
                        color = PetaColor.TextMuted,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
                repeat(uiState.totalSteps) { index ->
                    val active = index == uiState.stepIndex
                    Box(
                        modifier = Modifier
                            .height(PetaDp.guideDotSize)
                            .width(if (active) PetaDp.guideDotActiveW else PetaDp.guideDotSize)
                            .clip(PetaShapes.pill)
                            .background(if (active) PetaColor.Accent else PetaColor.Border),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                PetaTonalButton(
                    text = t(LangKeys.GUIDE_CTA_SKIP),
                    onClick = { onAction(IllustratedGuideUiAction.Skip) },
                    modifier = Modifier.weight(1f),
                )
                PetaButton(
                    text = t(if (uiState.isLastStep) LangKeys.GUIDE_CTA_DONE else LangKeys.GUIDE_CTA_NEXT),
                    onClick = { onAction(IllustratedGuideUiAction.NextStep) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PhoneMockupIllustration(t: (LangKeys) -> String, activeIndex: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PetaShapes.cardLarge)
            .background(PetaColor.StageBg)
            .border(PetaDp.hairline, PetaColor.BorderSoft, PetaShapes.cardLarge)
            .padding(vertical = PetaDp.lg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(PetaDp.guidePhoneW)
                .height(PetaDp.guidePhoneH)
                .clip(PetaShapes.cardPreview)
                .background(PetaColor.Surface)
                .border(PetaDp.hairline, PetaColor.BezelStroke, PetaShapes.cardPreview)
                .padding(PetaDp.md),
            verticalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            Text(text = t(LangKeys.GUIDE_MOCK_BATTERY_HEADER), style = MaterialTheme.typography.labelSmall, color = PetaColor.TextPrimary)
            listOf(
                LangKeys.GUIDE_MOCK_UNRESTRICTED,
                LangKeys.GUIDE_MOCK_OPTIMIZED,
                LangKeys.GUIDE_MOCK_RESTRICTED,
            ).forEachIndexed { idx, labelKey ->
                val highlighted = idx == activeIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PetaShapes.card)
                        .background(if (highlighted) PetaColor.AccentSoft else PetaColor.SurfaceElevated)
                        .border(
                            PetaDp.hairline,
                            if (highlighted) PetaColor.Accent else PetaColor.BorderSoft,
                            PetaShapes.card,
                        )
                        .padding(PetaDp.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(PetaDp.radioDot)
                            .border(PetaDp.iconStroke, if (highlighted) PetaColor.Accent else PetaColor.TextMuted, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (highlighted) {
                            Box(modifier = Modifier.size(PetaDp.radioInner).clip(CircleShape).background(PetaColor.Accent))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t(labelKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (highlighted) PetaColor.TextPrimary else PetaColor.TextSecondary,
                            maxLines = 1,
                        )
                        if (highlighted) {
                            Text(
                                text = t(LangKeys.GUIDE_MOCK_RECOMMENDED),
                                style = MaterialTheme.typography.labelSmall,
                                color = PetaColor.Accent,
                                maxLines = 1,
                            )
                        }
                    }
                    if (highlighted) {
                        Box(
                            modifier = Modifier
                                .size(PetaDp.tapRing)
                                .clip(CircleShape)
                                .background(PetaColor.Accent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.size(PetaDp.tapDot).clip(CircleShape).background(PetaColor.Accent))
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IllustratedGuideScreenPreview() {
    PetaTheme {
        IllustratedGuideScreen(uiState = IllustratedGuideUiState.placeholder(), onAction = {})
    }
}
