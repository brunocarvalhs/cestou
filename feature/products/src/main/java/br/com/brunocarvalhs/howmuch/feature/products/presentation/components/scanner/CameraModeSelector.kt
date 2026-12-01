package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.brunocarvalhs.howmuch.feature.products.R
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ModeChangeSource

/** Left to right, as on screen: swiping left moves to the next one. */
private val MODES = listOf(CameraMode.BARCODE, CameraMode.PHOTO)

/** Horizontal travel needed for a swipe to count as a mode change. */
private val SWIPE_THRESHOLD = 48.dp

private val UNSELECTED_LABEL = Color.White.copy(alpha = 0.7f)

/**
 * Mode strip above the shutter (sdd-063), like the Samsung/iPhone camera: tap a label, or drag
 * inside the strip. Dragging only works here, never on the preview, so it can't fight the sheet's
 * vertical drag or the system back gesture on the screen edges. Reads as tabs for TalkBack.
 */
@Composable
internal fun CameraModeSelector(
    selected: CameraMode,
    onSelect: (CameraMode, ModeChangeSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val thresholdPx = with(LocalDensity.current) { SWIPE_THRESHOLD.toPx() }
    val dragged = remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current

    /** Tick when the mode settles, but not on the first composition. */
    val firstSelection = remember { selected }
    LaunchedEffect(selected) {
        if (selected != firstSelection) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    Row(
        modifier = modifier
            .padding(horizontal = 48.dp)
            .heightIn(min = 48.dp)
            .testTag("camera_mode_selector")
            .selectableGroup()
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta -> dragged.floatValue += delta },
                onDragStarted = { dragged.floatValue = 0f },
                onDragStopped = {
                    val index = MODES.indexOf(currentSelected)
                    val target = when {
                        dragged.floatValue <= -thresholdPx -> MODES.getOrNull(index + 1)
                        dragged.floatValue >= thresholdPx -> MODES.getOrNull(index - 1)
                        else -> null
                    }
                    target?.let { currentOnSelect(it, ModeChangeSource.SWIPE) }
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MODES.forEach { mode ->
            ModeLabel(
                mode = mode,
                selected = mode == selected,
                onClick = { if (mode != selected) onSelect(mode, ModeChangeSource.TAP) }
            )
        }
    }
}

@Composable
private fun ModeLabel(mode: CameraMode, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.35f),
        label = "cameraModeBackground"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else UNSELECTED_LABEL,
        label = "cameraModeText"
    )
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .testTag(if (mode == CameraMode.BARCODE) "camera_mode_barcode" else "camera_mode_photo"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(
                when (mode) {
                    CameraMode.BARCODE -> R.string.product_camera_mode_barcode
                    CameraMode.PHOTO -> R.string.product_camera_mode_photo
                }
            ),
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier
                .clip(CircleShape)
                .background(background)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun CameraModeSelectorPreview() {
    CameraModeSelector(selected = CameraMode.BARCODE, onSelect = { _, _ -> })
}
