package com.peakdevcol.project.hotelmanagement.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** RNF-12 with the decision of 2026-12-24 (second PR). */
@OptIn(ExperimentalCoroutinesApi::class)
class ReadAgainOnChangeTest {
    private val state = MutableStateFlow(0)
    private val open = MutableStateFlow(setOf("c1", "c2"))
    private var reads = 0

    private fun TestScope.report(): ReadAgainOnChange<Set<String>> {
        val listeners = ScreenListeners(backgroundScope, state.subscriptionCount)
        lateinit var freshness: ReadAgainOnChange<Set<String>>
        freshness = ReadAgainOnChange(listeners) {
            reads++
            freshness.reading()
        }
        listeners.listen("open") { open.collect(freshness::watched) }
        freshness.reading()
        return freshness
    }

    private fun TestScope.screen(): Job = backgroundScope.launch { state.collect { } }

    private fun TestScope.leave(screen: Job) {
        screen.cancel()
        advanceTimeBy(ScreenListeners.STOP_DELAY.inWholeMilliseconds + 1)
        runCurrent()
    }

    @Test
    fun aChangeWhileTheScreenWasLeftReadsAgainWhenItComesBack() = runTest {
        report()
        leave(screen().also { runCurrent() })

        open.value = setOf("c2")
        screen()
        runCurrent()

        assertEquals(1, reads)
    }

    @Test
    fun withNothingChangedComingBackReadsNothing() = runTest {
        report()
        leave(screen().also { runCurrent() })

        screen()
        runCurrent()

        assertEquals(0, reads)
    }

    @Test
    fun whileShownItReadsAtMostOnceAfterComingBackAndNeverBefore() = runTest {
        report()
        val first = screen().also { runCurrent() }
        open.value = setOf("c2")
        runCurrent()
        assertEquals(0, reads, "a change seen before leaving does not read")

        leave(first)
        screen()
        runCurrent()
        assertEquals(1, reads, "what was seen changed since the last read")

        open.value = setOf("c3")
        runCurrent()
        open.value = setOf("c4")
        runCurrent()
        assertEquals(1, reads)
    }

    @Test
    fun aChangeThatArrivesAfterTheCachedValueStillReads() = runTest {
        report()
        leave(screen().also { runCurrent() })

        screen()
        runCurrent()
        assertEquals(0, reads, "the cache showed the same cleanings")
        open.value = setOf("c2")
        runCurrent()

        assertEquals(1, reads)
    }
}
