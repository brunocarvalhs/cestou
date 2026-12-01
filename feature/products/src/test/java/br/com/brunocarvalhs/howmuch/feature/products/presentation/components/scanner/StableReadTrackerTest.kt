package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StableReadTrackerTest {

    private val tracker = StableReadTracker(requiredStableReads = 2)

    @Test
    fun `a code shows only after two frames agree`() {
        assertNull(tracker.onRead(CODE))
        assertEquals(CODE, tracker.onRead(CODE))
    }

    @Test
    fun `a stable code keeps being reported`() {
        tracker.onRead(CODE)
        tracker.onRead(CODE)

        assertEquals(CODE, tracker.onRead(CODE))
    }

    @Test
    fun `a different code restarts the count`() {
        tracker.onRead(CODE)
        tracker.onRead(CODE)

        assertNull(tracker.onRead(OTHER))
        assertEquals(OTHER, tracker.onRead(OTHER))
    }

    @Test
    fun `a frame without a code resets it`() {
        tracker.onRead(CODE)
        assertNull(tracker.onRead(null))
        assertNull(tracker.onRead(CODE))
    }

    @Test
    fun `blank values count as no code`() {
        assertNull(tracker.onRead(" "))
        assertNull(tracker.onRead(" "))
    }

    private companion object {
        const val CODE = "7894900011517"
        const val OTHER = "7891962071404"
    }
}
