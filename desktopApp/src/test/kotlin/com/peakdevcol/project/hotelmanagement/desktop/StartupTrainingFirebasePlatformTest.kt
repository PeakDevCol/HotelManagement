package com.peakdevcol.project.hotelmanagement.desktop

import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class StartupTrainingFirebasePlatformTest {
    private val directory = startupTrainingDirectory()

    @Test
    fun theSessionOfATrainingIsNotKeptForTheNextOne() {
        StartupTrainingFirebasePlatform(directory).store("session", "ana")

        assertNull(StartupTrainingFirebasePlatform(directory).retrieve("session"))
    }

    @Test
    fun aTrainingNeverOpensTheDatabaseOfTheInstalledApp() {
        val database = StartupTrainingFirebasePlatform(directory).getDatabasePath("firestore.db")

        assertEquals(File(directory, "firestore.db"), database)
        AppEnvironment.entries.forEach { environment ->
            assertFalse(database.startsWith(appDataDirectory(environment)))
        }
    }
}
