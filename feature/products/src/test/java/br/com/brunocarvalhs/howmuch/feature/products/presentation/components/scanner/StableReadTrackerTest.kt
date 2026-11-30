package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StableReadTrackerTest {

    @Test
    fun `reports a code only after two equal reads in a row`() {
        val tracker = StableReadTracker(requiredStableReads = 2)

        assertNull(tracker.onRead("A"))
        assertEquals("A", tracker.onRead("A"))
    }

    @Test
    fun `a different read or an empty frame restarts the count`() {
        val tracker = StableReadTracker(requiredStableReads = 2)

        tracker.onRead("A")
        assertNull(tracker.onRead("B"))
        assertNull(tracker.onRead(null))
        assertNull(tracker.onRead("B"))
        assertEquals("B", tracker.onRead("B"))
    }

    @Test
    fun `the same code is not reported again until another one shows up`() {
        val tracker = StableReadTracker(requiredStableReads = 2)
        tracker.onRead("A")
        tracker.onRead("A")

        assertNull(tracker.onRead("A"))
        tracker.onRead("B")
        assertEquals("B", tracker.onRead("B"))
        tracker.onRead("A")
        assertEquals("A", tracker.onRead("A"))
    }
}
