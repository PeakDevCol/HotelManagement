package com.peakdevcol.project.hotelmanagement.domain.usecase

import com.peakdevcol.project.hotelmanagement.domain.repository.DayPanelPreference

/** RF-RES-04 with the redesign of 2026-12-26: how the panel of the day was left on this device. */
class IsDayPanelHiddenUseCase(private val preference: DayPanelPreference) {
    operator fun invoke(): Boolean = preference.isHidden()
}

class SaveDayPanelHiddenUseCase(private val preference: DayPanelPreference) {
    operator fun invoke(hidden: Boolean) = preference.setHidden(hidden)
}
