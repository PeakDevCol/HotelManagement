package com.peakdevcol.project.hotelmanagement.domain.repository

/** RF-RES-04: whether this device keeps the panel of the day hidden, so the calendar takes the whole width. */
interface DayPanelPreference {
    fun isHidden(): Boolean

    fun setHidden(hidden: Boolean)
}
