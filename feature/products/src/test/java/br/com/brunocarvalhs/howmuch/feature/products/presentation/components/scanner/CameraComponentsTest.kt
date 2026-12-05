package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.theme.CestouTheme
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.BarcodeHint
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ModeChangeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Layout tests (Robolectric) for the camera mode pieces added in sdd-063. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CameraComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the selector marks the current mode and taps the other one`() {
        var picked: Pair<CameraMode, ModeChangeSource>? = null
        composeTestRule.setContent {
            CestouTheme {
                CameraModeSelector(
                    selected = CameraMode.BARCODE,
                    onSelect = { mode, source -> picked = mode to source }
                )
            }
        }

        composeTestRule.onNodeWithTag("camera_mode_barcode").assertIsSelected()
        composeTestRule.onNodeWithTag("camera_mode_photo").performClick()

        assertEquals(CameraMode.PHOTO to ModeChangeSource.TAP, picked)
    }

    @Test
    fun `tapping the mode already selected does nothing`() {
        var calls = 0
        composeTestRule.setContent {
            CestouTheme { CameraModeSelector(selected = CameraMode.PHOTO, onSelect = { _, _ -> calls++ }) }
        }

        composeTestRule.onNodeWithTag("camera_mode_photo").performClick()

        assertEquals(0, calls)
    }

    @Test
    fun `swiping the strip moves to the neighbour mode`() {
        val picked = mutableListOf<Pair<CameraMode, ModeChangeSource>>()
        composeTestRule.setContent {
            CestouTheme {
                CameraModeSelector(
                    selected = CameraMode.BARCODE,
                    onSelect = { mode, source -> picked += mode to source }
                )
            }
        }

        composeTestRule.onNodeWithTag("camera_mode_selector").performTouchInput { swipeLeft() }
        composeTestRule.onNodeWithTag("camera_mode_selector").performTouchInput { swipeRight() }

        assertTrue(picked.contains(CameraMode.PHOTO to ModeChangeSource.SWIPE))
    }

    @Test
    fun `the hint offers the AI and can be dismissed`() {
        var usedAi = false
        var dismissed = false
        composeTestRule.setContent {
            CestouTheme {
                BarcodeHintBanner(
                    hint = BarcodeHint.NOT_FOUND,
                    onUseAi = { usedAi = true },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("photo_barcode_hint").assertExists()
        composeTestRule.onNodeWithTag("photo_barcode_use_ai").performClick()
        composeTestRule.onNodeWithTag("photo_barcode_hint_close").performClick()

        assertTrue(usedAi)
        assertTrue(dismissed)
    }

    @Test
    fun `the no barcode hint renders`() {
        composeTestRule.setContent {
            CestouTheme { BarcodeHintBanner(hint = BarcodeHint.NO_BARCODE, onUseAi = {}, onDismiss = {}) }
        }

        composeTestRule.onNodeWithTag("photo_barcode_hint").assertExists()
    }

    @Test
    fun `the detected chip shows the code read`() {
        composeTestRule.setContent { CestouTheme { DetectedBarcodeChip(code = "7891962071404") } }

        composeTestRule.onNodeWithTag("photo_barcode_detected").assertExists()
    }

    @Test
    fun `the framing guide draws in both shapes and highlighted`() {
        composeTestRule.setContent {
            CestouTheme {
                PriceTagScannerCanvas(aspect = { GUIDE_ASPECT_PHOTO })
                PriceTagScannerCanvas(aspect = { GUIDE_ASPECT_BARCODE }, highlighted = true)
            }
        }

        composeTestRule.onRoot().assertExists()
    }
}
