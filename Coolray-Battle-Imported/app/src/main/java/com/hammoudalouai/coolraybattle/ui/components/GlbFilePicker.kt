package com.hammoudalouai.coolraybattle.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified

/**
 * Reusable Liquid Glass file picker component powered by [ActivityResultContracts.GetContent].
 *
 * Lets the user browse Android device storage without broad storage permissions, select a
 * Khronos glTF 2.0 binary (`.glb`) vehicle model, and pass its content [Uri] to be validated
 * and imported into the app-private local 3D digital garage directory.
 */
@Composable
fun GlbFilePickerCard(
    importedFileName: String?,
    importedSummary: String?,
    isImporting: Boolean,
    importStatus: String = "",
    onGlbSelected: (Uri) -> Unit,
    onClearImported: (() -> Unit)? = null,
    mimeType: String = "*/*",
    modifier: Modifier = Modifier
) {
    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onGlbSelected(uri)
        }
    }

    val hasImportedModel = !importedFileName.isNullOrBlank()

    AutomotiveCard(
        modifier = modifier.testTag("glb_file_picker_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewInAr,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.glb_picker_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (hasImportedModel) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = CircleShape,
                    accentGlowColor = StatusVerified
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = StatusVerified,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.glb_picker_local_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (isImporting) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Text(
                    text = importStatus.ifBlank { stringResource(R.string.glb_picker_importing) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else if (!importedFileName.isNullOrBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = importedFileName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!importedSummary.isNullOrBlank()) {
                    Text(
                        text = importedSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.glb_picker_empty_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { getContentLauncher.launch(mimeType) },
                enabled = !isImporting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("glb_file_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = stringResource(R.string.cd_import_glb),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasImportedModel) {
                        stringResource(R.string.glb_picker_replace_cta)
                    } else {
                        stringResource(R.string.glb_picker_select_cta)
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }

            if (hasImportedModel && onClearImported != null) {
                OutlinedButton(
                    onClick = onClearImported,
                    enabled = !isImporting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("glb_file_picker_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_clear_glb_model),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact Liquid Glass pill button using [ActivityResultContracts.GetContent] to select
 * a single `.glb` file from device storage.
 */
@Composable
fun GlbFilePickerButton(
    label: String = stringResource(R.string.glb_picker_select_cta),
    enabled: Boolean = true,
    mimeType: String = "*/*",
    onGlbSelected: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onGlbSelected(uri)
        }
    }

    LiquidGlassSurface(
        onClick = if (enabled) {
            { getContentLauncher.launch(mimeType) }
        } else {
            null
        },
        variant = LiquidGlassVariant.AGENTIC_GLOW,
        shape = CircleShape,
        accentGlowColor = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("glb_file_picker_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.UploadFile,
                contentDescription = stringResource(R.string.cd_import_glb),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
