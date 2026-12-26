package com.peakdevcol.project.hotelmanagement.ui

/**
 * RNF-12 with the decision of 2026-12-24 (second PR): a report read once is read again when its
 * screen comes back only if what it watches live changed since it was read, such as the cleanings
 * still open. It reads again at most once each time the screen comes back, so the changes seen while
 * it is shown do not read the whole period again and again.
 *
 * The first value watched after coming back may be the one of the cache, so the change is awaited
 * until the screen is left again.
 */
class ReadAgainOnChange<T : Any>(listeners: ScreenListeners, private val read: () -> Unit) {
    private var latest: T? = null
    private var whenRead: T? = null
    private var cameBack = false

    init {
        listeners.readAgainWhenShown { cameBack = true }
    }

    /** The report is being read: what is watched now is what it will show. */
    fun reading() {
        whenRead = latest
    }

    /** What is watched, each time it changes. */
    fun watched(value: T) {
        latest = value
        val before = whenRead
        when {
            before == null -> whenRead = value
            cameBack && value != before -> {
                cameBack = false
                read()
            }
        }
    }
}
