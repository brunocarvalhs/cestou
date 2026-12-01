package br.com.brunocarvalhs.howmuch.core.ui.dragdrop

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntSize

private const val DRAG_SCALE = 1.1f
private const val DRAG_ALPHA = 0.8f

val LocalDragTargetInfo = compositionLocalOf { DragTargetInfo() }

@Stable
class DragTargetInfo {
    var isDragging: Boolean by mutableStateOf(false)
    var dragPosition: Offset by mutableStateOf(Offset.Zero)
    var dragOffset: Offset by mutableStateOf(Offset.Zero)
    var draggableComposable by mutableStateOf<(@Composable () -> Unit)?>(null)
    var dataToDrop by mutableStateOf<Any?>(null)
}

@Composable
fun DragAndDropContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val state = remember { DragTargetInfo() }
    CompositionLocalProvider(
        LocalDragTargetInfo provides state
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
            if (state.isDragging) {
                var targetSize by remember { mutableStateOf(IntSize.Zero) }
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val offset = (state.dragPosition + state.dragOffset)
                            scaleX = DRAG_SCALE
                            scaleY = DRAG_SCALE
                            alpha = if (targetSize == IntSize.Zero) 0f else DRAG_ALPHA
                            translationX = offset.x.minus(targetSize.width / 2)
                            translationY = offset.y.minus(targetSize.height / 2)
                        }
                        .onSizeChanged { targetSize = it }
                ) {
                    state.draggableComposable?.invoke()
                }
            }
        }
    }
}

@Composable
fun <T> DragTarget(
    modifier: Modifier = Modifier,
    dataToDrop: T,
    content: @Composable (() -> Unit)
) {
    /**
     * Guarda as coordenadas sem `MutableState`: a posição só é lida no início do arraste, então não
     * há por que escrever estado (e invalidar snapshot) a cada passada de layout ou rolagem da lista.
     */
    val coordinatesHolder = remember { LayoutCoordinatesHolder() }
    val currentState = LocalDragTargetInfo.current

    /** `pointerInput(Unit)` não reinicia: sem isso, um item atualizado arrastaria o dado antigo. */
    val currentDataToDrop by rememberUpdatedState(dataToDrop)
    val currentContent by rememberUpdatedState(content)

    Box(
        modifier = modifier
            .onPlaced { coordinatesHolder.coordinates = it }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        currentState.dataToDrop = currentDataToDrop
                        currentState.dragOffset = Offset.Zero
                        currentState.dragPosition = coordinatesHolder.positionInWindow() + offset
                        currentState.draggableComposable = currentContent
                        currentState.isDragging = true
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentState.dragOffset += Offset(dragAmount.x, dragAmount.y)
                    },
                    onDragEnd = {
                        /** Mantém o `dragOffset`: o DropTarget lê o ponto de soltura depois do fim. */
                        currentState.isDragging = false
                    },
                    onDragCancel = {
                        currentState.isDragging = false
                        currentState.dragOffset = Offset.Zero
                    }
                )
            }
    ) {
        content()
    }
}

@Composable
fun DropTarget(
    modifier: Modifier = Modifier,
    onDataDropped: (Any) -> Unit,
    content: @Composable (BoxScope.(isHovered: Boolean, data: Any?) -> Unit)
) {
    val dragInfo = LocalDragTargetInfo.current
    val coordinatesHolder = remember { LayoutCoordinatesHolder() }
    val currentOnDataDropped by rememberUpdatedState(onDataDropped)

    /**
     * A posição do arraste é lida aqui dentro, não no corpo do composable: o destino só recompõe
     * quando entra ou sai do hover, e não a cada frame do arraste.
     */
    val isHovered by remember(dragInfo) {
        computedStateOf {
            dragInfo.isDragging && coordinatesHolder.contains(dragInfo.currentPosition())
        }
    }

    /**
     * O drop é decidido pelo ponto de soltura, na transição arrastando → solto, em vez de depender
     * de um `isHovered` que pode ser recalculado antes deste efeito rodar.
     */
    LaunchedEffect(dragInfo) {
        var wasDragging = false
        snapshotFlow { dragInfo.isDragging }.collect { dragging ->
            if (wasDragging && !dragging && coordinatesHolder.contains(dragInfo.currentPosition())) {
                dragInfo.dataToDrop?.let { currentOnDataDropped(it) }
            }
            wasDragging = dragging
        }
    }

    Box(modifier = modifier.onPlaced { coordinatesHolder.coordinates = it }) {
        content(isHovered, if (isHovered) dragInfo.dataToDrop else null)
    }
}

private fun DragTargetInfo.currentPosition(): Offset = dragPosition + dragOffset

private class LayoutCoordinatesHolder {
    var coordinates: LayoutCoordinates? = null

    fun positionInWindow(): Offset =
        coordinates?.takeIf { it.isAttached }?.positionInWindow() ?: Offset.Zero

    fun contains(point: Offset): Boolean =
        coordinates?.takeIf { it.isAttached }?.boundsInWindow()?.contains(point) == true
}

private fun androidx.compose.ui.layout.LayoutCoordinates.boundsInWindow(): androidx.compose.ui.geometry.Rect {
    val position = positionInWindow()
    return androidx.compose.ui.geometry.Rect(
        position.x,
        position.y,
        position.x + size.width,
        position.y + size.height
    )
}
