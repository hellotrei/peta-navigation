package id.peta.nav.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes

@Composable
fun PetaCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PetaShapes.card,
        color = PetaColor.Surface,
        border = BorderStroke(PetaDp.border, PetaColor.Border),
    ) {
        Column(
            modifier = Modifier.padding(PetaDp.lg),
            verticalArrangement = Arrangement.spacedBy(PetaDp.md),
            content = content,
        )
    }
}

@Composable
fun PetaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = PetaShapes.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = PetaColor.Accent,
            contentColor = PetaColor.OnAccent,
        ),
        contentPadding = PaddingValues(vertical = PetaDp.md, horizontal = PetaDp.lg),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun PetaOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = PetaShapes.button,
        border = BorderStroke(PetaDp.border, PetaColor.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = PetaColor.TextPrimary),
        contentPadding = PaddingValues(vertical = PetaDp.md, horizontal = PetaDp.lg),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun PetaStatusRow(
    label: String,
    statusText: String,
    isHealthy: Boolean,
    modifier: Modifier = Modifier,
) {
    val dotColor = if (isHealthy) PetaColor.StatusOk else PetaColor.StatusWarn
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(PetaDp.sm)
                    .clip(PetaShapes.pill)
                    .background(dotColor),
            )
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PetaColor.TextPrimary)
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = dotColor,
            modifier = Modifier.padding(start = PetaDp.sm),
        )
    }
}

@Composable
fun PetaDisclosureDialog(
    title: String,
    body: String,
    acceptLabel: String,
    dismissLabel: String,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetaColor.SurfaceElevated,
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(text = body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text(text = acceptLabel, color = PetaColor.Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissLabel, color = PetaColor.TextSecondary)
            }
        },
    )
}
