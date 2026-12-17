package com.peakdevcol.project.hotelmanagement.desktop

import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AppDataDirectoryTest {
    private val temporaryFolder = File(System.getProperty("java.io.tmpdir")).canonicalPath

    @Test
    fun macKeepsTheDataInApplicationSupport() {
        val directory = appDataDirectory(AppEnvironment.Production, osName = "Mac OS X", userHome = "/Users/ana", environmentVariable = { null })

        assertEquals(File("/Users/ana/Library/Application Support/HotelManagement"), directory)
    }

    @Test
    fun windowsKeepsTheDataInAppData() {
        val directory = appDataDirectory(
            AppEnvironment.Production,
            osName = "Windows 11",
            userHome = "C:/Users/ana",
            environmentVariable = { name -> "C:/Users/ana/AppData/Roaming".takeIf { name == "APPDATA" } },
        )

        assertEquals(File("C:/Users/ana/AppData/Roaming/HotelManagement"), directory)
    }

    @Test
    fun linuxKeepsTheDataInTheUserDataFolder() {
        val directory = appDataDirectory(AppEnvironment.Production, osName = "Linux", userHome = "/home/ana", environmentVariable = { null })

        assertEquals(File("/home/ana/.local/share/HotelManagement"), directory)
    }

    // RNF-19: the testing app never mixes its session or pending orders with the hotel's.
    @Test
    fun theDevelopmentAppKeepsItsDataApart() {
        val directory = appDataDirectory(AppEnvironment.Development, osName = "Windows 11", userHome = "C:/Users/ana", environmentVariable = { null })

        assertEquals(File("C:/Users/ana/AppData/Roaming/HotelManagement-dev"), directory)
    }

    @Test
    fun theOfflineDatabaseIsNotStoredInTheTemporaryFolder() {
        val database = DesktopFirebasePlatform(AppEnvironment.Development).getDatabasePath("firestore.db")

        assertFalse(database.canonicalPath.startsWith(temporaryFolder))
    }
}
