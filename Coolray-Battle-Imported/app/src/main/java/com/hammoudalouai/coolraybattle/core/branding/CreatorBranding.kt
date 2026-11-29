package com.hammoudalouai.coolraybattle.core.branding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.ui.theme.MutedGraphite
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry

/**
 * Centralized official creator branding constants for COOLRAY BATTLE.
 * Used across UI signatures, Settings About panel, and exported JSON/visual assets.
 */
object CreatorBranding {
    const val PRODUCT_NAME = "COOLRAY BATTLE"
    const val APPLICATION_ID = "com.hammoudalouai.coolraybattle"
    const val CREATOR_IDENTITY = "HAMMOUDA LOUAI"
    const val ATTRIBUTION_LINE = "DESIGNED & DEVELOPED BY HAMMOUDA LOUAI"
    const val EXPORT_CREDIT = "COOLRAY BATTLE / HAMMOUDA LOUAI"
}

/**
 * Subtle permanent watermark for Home and secondary workspaces.
 * Restrained typography; never overlaps interactive controls or vehicle imagery.
 */
@Composable
fun CreatorWatermarkFooter(
    modifier: Modifier = Modifier,
    textColor: Color = MutedGraphite
) {
    Row(
        modifier = modifier.testTag("creator_watermark_footer"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.creator_watermark),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Discreet showroom signature badge placed inside Digital Garage metadata bars.
 */
@Composable
fun ShowroomCreatorSignature(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.testTag("showroom_creator_signature"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.creator_showroom_signature),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = SlateTelemetry.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(2.dp))
    }
}
