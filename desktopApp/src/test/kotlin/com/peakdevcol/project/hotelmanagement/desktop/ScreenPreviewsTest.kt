package com.peakdevcol.project.hotelmanagement.desktop

import kotlin.test.Test
import kotlin.test.assertTrue

class ScreenPreviewsTest {
    // The previews are found by name: if they moved, the training would record only the login without a warning.
    @Test
    fun theTrainingFindsTheMainScreens() {
        val previews = screenPreviews().map { it.declaringClass.simpleName }.toSet()

        listOf("HomePreviewsKt", "RoomsPreviewsKt", "ReservationsPreviewsKt", "TasksPreviewsKt").forEach { screen ->
            assertTrue(screen in previews, "$screen was not found among $previews")
        }
    }
}
