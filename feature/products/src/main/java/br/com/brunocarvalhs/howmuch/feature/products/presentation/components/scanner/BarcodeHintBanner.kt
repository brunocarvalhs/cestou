package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.brunocarvalhs.howmuch.feature.products.R
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.BarcodeHint
import br.com.brunocarvalhs.howmuch.core.ui.R as CoreR

/**
 * Way out of the barcode camera (sdd-063): the code wasn't in the catalog, or nothing was read for
 * a while. "Use AI" switches to the photo mode; it never takes a photo by itself. Announced politely
 * by TalkBack when it appears.
 */
@Composable
internal fun BarcodeHintBanner(
    hint: BarcodeHint,
    onUseAi: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("photo_barcode_hint"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    when (hint) {
                        BarcodeHint.NOT_FOUND -> R.string.product_barcode_hint_not_found
                        BarcodeHint.NOTHING_READ -> R.string.product_barcode_hint_nothing_read
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onUseAi, modifier = Modifier.testTag("photo_barcode_use_ai")) {
                Text(
                    text = stringResource(R.string.product_barcode_use_ai),
                    color = MaterialTheme.colorScheme.inversePrimary
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("photo_barcode_hint_close")) {
                Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(CoreR.string.action_close))
            }
        }
    }
}

@Preview
@Composable
private fun BarcodeHintBannerPreview() {
    BarcodeHintBanner(hint = BarcodeHint.NOT_FOUND, onUseAi = {}, onDismiss = {})
}
