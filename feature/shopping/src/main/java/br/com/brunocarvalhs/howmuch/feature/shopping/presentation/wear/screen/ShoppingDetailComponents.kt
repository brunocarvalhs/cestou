package br.com.brunocarvalhs.howmuch.feature.shopping.presentation.wear.screen

import android.app.RemoteInput
import android.view.inputmethod.EditorInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.input.wearableExtender
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.ui.extensions.formatPrice
import br.com.brunocarvalhs.howmuch.feature.shopping.R

private const val ITEM_INPUT_KEY = "item_name"

/** Opens the system text input, which offers both voice and keyboard on Wear OS. */
@Composable
internal fun rememberItemInput(onText: (String) -> Unit): () -> Unit {
    val label = stringResource(R.string.shopping_wear_add_item_hint)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data
            ?.let { RemoteInput.getResultsFromIntent(it) }
            ?.getCharSequence(ITEM_INPUT_KEY)
            ?.let { onText(it.toString()) }
    }
    return {
        val remoteInput = RemoteInput.Builder(ITEM_INPUT_KEY)
            .setLabel(label)
            .wearableExtender {
                setEmojisAllowed(false)
                setInputActionType(EditorInfo.IME_ACTION_DONE)
            }
            .build()
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
        launcher.launch(intent)
    }
}

@Composable
internal fun ProductButton(
    product: Product,
    onClick: () -> Unit,
    transformation: SurfaceTransformation,
    modifier: Modifier = Modifier
) {
    val decoration = if (product.isPurchased) TextDecoration.LineThrough else null
    val details = buildString {
        append("${product.quantity.toInt()}x")
        product.price?.let { append(" · ${it.formatPrice()}") }
    }
    val colors = if (product.isPurchased) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors()
    Button(
        onClick = onClick,
        modifier = modifier,
        transformation = transformation,
        colors = colors,
        label = {
            Text(
                text = if (product.isPurchased) "✓ ${product.name}" else product.name,
                textDecoration = decoration,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        secondaryLabel = {
            Text(text = details, style = MaterialTheme.typography.bodySmall, textDecoration = decoration)
        }
    )
}
