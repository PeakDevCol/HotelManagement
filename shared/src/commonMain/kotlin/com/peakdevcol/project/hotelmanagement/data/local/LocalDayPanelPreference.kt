package com.peakdevcol.project.hotelmanagement.data.local

import com.peakdevcol.project.hotelmanagement.domain.repository.DayPanelPreference

/** Kept in a small file of the device. Without it, the panel shows. */
internal class LocalDayPanelPreference(private val store: Lazy<LocalTextStore>) : DayPanelPreference {
    override fun isHidden(): Boolean = store.value.read()?.trim() == HIDDEN

    override fun setHidden(hidden: Boolean) = store.value.write(if (hidden) HIDDEN else SHOWN)

    private companion object {
        const val HIDDEN = "hidden"
        const val SHOWN = "shown"
    }
}
