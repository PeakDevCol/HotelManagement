package com.peakdevcol.project.hotelmanagement.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingCommand
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * RNF-12 with decision 5A of the reads plan: the listeners of a screen, which run only while its
 * state is collected, that is, while the screen is shown and the app is in the foreground. The
 * sections the navigation keeps alive and the app in the background do not keep listening.
 *
 * They stop [STOP_DELAY] after the screen stops collecting, so a rotation or a quick return does
 * not start them again, and they start again when it collects once more. Writes and reads made
 * once do not go here: they finish even if the screen is left.
 */
class ScreenListeners(scope: CoroutineScope, subscriptionCount: StateFlow<Int>) {
    private val listeners = mutableMapOf<String, suspend CoroutineScope.() -> Unit>()
    private val running = mutableMapOf<String, Job>()
    private var shownScope: CoroutineScope? = null
    private val readsAgain = mutableListOf<() -> Unit>()
    private var wasShown = false

    init {
        scope.launch {
            SharingStarted.WhileSubscribed(STOP_DELAY.inWholeMilliseconds)
                .command(subscriptionCount)
                .collectLatest { command -> if (command == SharingCommand.START) showAgain() }
        }
    }

    /**
     * Decision of 2026-12-24: runs [read] each time the screen is shown again after its listeners
     * stopped, not the first time. It is for what the screen reads once (RNF-12) and someone may
     * have changed meanwhile: the navigation keeps a section with its view model, so no one would
     * read it again.
     */
    fun readAgainWhenShown(read: () -> Unit) {
        readsAgain += read
    }

    private suspend fun showAgain() {
        if (wasShown) readsAgain.forEach { read -> read() }
        wasShown = true
        runWhileShown()
    }

    /** Runs [listener] while the screen is shown, from now if it is, in place of the one with the same [key]. */
    fun listen(key: String, listener: suspend CoroutineScope.() -> Unit) {
        listeners[key] = listener
        running.remove(key)?.cancel()
        shownScope?.let { scope -> running[key] = scope.launch(block = listener) }
    }

    /** Whether the listener with [key] is to run while the screen is shown. */
    fun isListening(key: String): Boolean = key in listeners

    /** Stops the listener with [key] and does not run it again. */
    fun stop(key: String) {
        listeners.remove(key)
        running.remove(key)?.cancel()
    }

    private suspend fun runWhileShown(): Nothing = coroutineScope {
        shownScope = this
        try {
            // By key and skipping the ones running: a listener may start another one as soon as it runs.
            listeners.keys.toList().forEach { key ->
                val listener = listeners[key]
                if (listener != null && running[key]?.isActive != true) running[key] = launch(block = listener)
            }
            awaitCancellation()
        } finally {
            shownScope = null
            running.clear()
        }
    }

    companion object {
        val STOP_DELAY = 5.seconds
    }
}
