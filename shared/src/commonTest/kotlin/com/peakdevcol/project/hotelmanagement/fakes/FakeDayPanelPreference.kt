package com.peakdevcol.project.hotelmanagement.fakes

import com.peakdevcol.project.hotelmanagement.domain.repository.DayPanelPreference

class FakeDayPanelPreference(private var hidden: Boolean = false) : DayPanelPreference {
    override fun isHidden(): Boolean = hidden

    override fun setHidden(hidden: Boolean) {
        this.hidden = hidden
    }
}
