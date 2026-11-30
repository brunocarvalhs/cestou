package br.com.brunocarvalhs.howmuch.feature.cart.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import coil.compose.AsyncImage
import br.com.brunocarvalhs.howmuch.core.ui.R as CoreR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CartDetailHeader(
    modifier: Modifier = Modifier,
    iconUrl: String? = null,
    emoji: String? = null,
    title: String = "",
    description: String = "",
    onBack: () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    footer: @Composable () -> Unit = {},
    actions: @Composable (RowScope.() -> Unit) = {}
) {
    Column(modifier = modifier) {
        LargeTopAppBar(
            scrollBehavior = scrollBehavior,
            /** Same background expanded and collapsed: scrolling must not change the header colour. */
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surface
            ),
            title = {
                /** Collapsed (scrolled): just the list name in one line; the icon and description fade out. */
                val collapsed = (scrollBehavior?.state?.collapsedFraction ?: 0f) > COLLAPSED_THRESHOLD
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!collapsed) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(HEADER_ICON_BACKGROUND)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconUrl != null) {
                                AsyncImage(
                                    model = iconUrl,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                            } else {
                                Text(
                                    text = emoji ?: Shopping.DEFAULT_EMOJI,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!collapsed && description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("cart_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(CoreR.string.content_description_back),
                    )
                }
            },
            actions = actions
        )
        footer()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun CartDetailHeaderPreview() {
    CartDetailHeader(title = "Compras da Semana")
}

private const val HEADER_ICON_BACKGROUND = 0xFFF0F0F0
private const val COLLAPSED_THRESHOLD = 0.5f
