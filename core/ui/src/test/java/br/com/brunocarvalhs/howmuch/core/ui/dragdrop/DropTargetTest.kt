package br.com.brunocarvalhs.howmuch.core.ui.dragdrop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private const val PAYLOAD = "item"
private const val DRAG_STEPS = 10
private const val LONG_PRESS_EXTRA_MS = 100L

/** Comportamento do arrastar-e-soltar: o drop só acontece quando o dedo é solto sobre o destino. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DropTargetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val dropped = mutableListOf<Any>()

    private fun setContent() {
        composeTestRule.setContent {
            DragAndDropContainer {
                Column {
                    /** A tag fica no DragTarget, não no conteúdo: o overlay de arraste repete o conteúdo. */
                    DragTarget(modifier = Modifier.testTag("source"), dataToDrop = PAYLOAD) {
                        Box(Modifier.size(60.dp)) { Text("arrastar") }
                    }
                    DropTarget(
                        modifier = Modifier.size(200.dp).testTag("target"),
                        onDataDropped = { dropped += it }
                    ) { isHovered, _ ->
                        Text(if (isHovered) "sobre" else "destino")
                    }
                }
            }
        }
    }

    /** Pressiona longo no centro da origem e arrasta em passos até [delta] (relativo à origem). */
    private fun TouchInjectionScope.longPressAndDragBy(delta: Offset) {
        down(center)
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + LONG_PRESS_EXTRA_MS)
        repeat(DRAG_STEPS) { moveBy(delta / DRAG_STEPS.toFloat()) }
    }

    @Test
    fun `releasing over the drop target delivers the payload once`() {
        setContent()

        composeTestRule.onNodeWithTag("source").performTouchInput {
            longPressAndDragBy(Offset(0f, height * 2.5f))
        }
        composeTestRule.onNodeWithText("sobre").assertExists()

        composeTestRule.onNodeWithTag("source").performTouchInput { up() }
        composeTestRule.waitForIdle()

        assertEquals(listOf<Any>(PAYLOAD), dropped)
        composeTestRule.onNodeWithText("destino").assertExists()
    }

    @Test
    fun `releasing outside the drop target does not drop`() {
        setContent()

        composeTestRule.onNodeWithTag("source").performTouchInput {
            longPressAndDragBy(Offset(0f, height * 0.1f))
            up()
        }
        composeTestRule.waitForIdle()

        assertTrue(dropped.isEmpty())
        composeTestRule.onNodeWithText("destino").assertExists()
    }
}
