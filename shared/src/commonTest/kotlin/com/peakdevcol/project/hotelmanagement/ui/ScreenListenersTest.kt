package com.peakdevcol.project.hotelmanagement.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** RNF-12 with decision 5A of the reads plan. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreenListenersTest {
    private val state = MutableStateFlow(0)

    /** How many times each listener started, and which ones are running. */
    private val starts = mutableMapOf<String, Int>()
    private val running = mutableSetOf<String>()

    private fun ScreenListeners.listenCounting(key: String) = listen(key) {
        starts[key] = (starts[key] ?: 0) + 1
        running += key
        try {
            awaitCancellation()
        } finally {
            running -= key
        }
    }

    private fun TestScope.screen(): Job = backgroundScope.launch { state.collect { } }

    private fun TestScope.listeners(): ScreenListeners = ScreenListeners(backgroundScope, state.subscriptionCount)

    @Test
    fun theListenersRunOnlyWhileTheScreenCollectsTheState() = runTest {
        val listeners = listeners()
        listeners.listenCounting("orders")
        runCurrent()
        assertTrue(running.isEmpty(), "nothing is shown yet")

        val screen = screen()
        runCurrent()
        assertEquals(setOf("orders"), running)

        screen.cancel()
        advanceTimeBy(ScreenListeners.STOP_DELAY.inWholeMilliseconds - 1)
        runCurrent()
        assertEquals(setOf("orders"), running, "a rotation does not stop them")
        advanceTimeBy(2)
        runCurrent()
        assertTrue(running.isEmpty())

        screen()
        runCurrent()
        assertEquals(setOf("orders"), running)
        assertEquals(2, starts["orders"])
    }

    @Test
    fun aQuickReturnKeepsTheSameListenerWithoutStartingItAgain() = runTest {
        val listeners = listeners()
        listeners.listenCounting("orders")
        screen().also { runCurrent() }.cancel()
        advanceTimeBy(1_000)

        screen()
        advanceTimeBy(ScreenListeners.STOP_DELAY.inWholeMilliseconds * 2)
        runCurrent()

        assertEquals(setOf("orders"), running)
        assertEquals(1, starts["orders"])
    }

    @Test
    fun aListenerAddedWhileShownStartsAtOnceAndOneWithTheSameKeyReplacesIt() = runTest {
        val listeners = listeners()
        screen()
        runCurrent()

        listeners.listenCounting("week")
        runCurrent()
        assertEquals(setOf("week"), running)

        listeners.listenCounting("week")
        runCurrent()
        assertEquals(setOf("week"), running)
        assertEquals(2, starts["week"])
    }

    @Test
    fun aReadRunsAgainOnlyWhenTheScreenComesBackAfterItsListenersStopped() = runTest {
        val listeners = listeners()
        var reads = 0
        listeners.readAgainWhenShown { reads++ }

        val screen = screen()
        runCurrent()
        assertEquals(0, reads, "the screen made its first read itself")

        screen.cancel()
        advanceTimeBy(1_000)
        val quickReturn = screen()
        runCurrent()
        assertEquals(0, reads, "a rotation or a quick return does not read again")

        quickReturn.cancel()
        advanceTimeBy(ScreenListeners.STOP_DELAY.inWholeMilliseconds + 1)
        screen()
        runCurrent()
        assertEquals(1, reads)
    }

    @Test
    fun aStoppedListenerDoesNotComeBackWithTheScreen() = runTest {
        val listeners = listeners()
        listeners.listenCounting("rooms")
        val screen = screen()
        runCurrent()

        listeners.stop("rooms")
        runCurrent()
        assertFalse(listeners.isListening("rooms"))
        assertTrue(running.isEmpty())

        screen.cancel()
        advanceTimeBy(ScreenListeners.STOP_DELAY.inWholeMilliseconds + 1)
        screen()
        runCurrent()
        assertTrue(running.isEmpty())
        assertEquals(1, starts["rooms"])
    }
}
