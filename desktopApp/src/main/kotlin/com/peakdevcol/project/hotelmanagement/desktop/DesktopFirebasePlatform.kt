package com.peakdevcol.project.hotelmanagement.desktop

import com.google.firebase.FirebasePlatform
import com.peakdevcol.project.hotelmanagement.domain.model.AppEnvironment
import java.io.File
import java.util.prefs.Preferences

/** Where the JVM Firebase SDK keeps the session and the offline data between launches. */
internal class DesktopFirebasePlatform(
    appEnvironment: AppEnvironment,
    private val dataDirectory: File = appDataDirectory(appEnvironment),
) : FirebasePlatform() {

    private val session = Preferences.userRoot().node(sessionNode(appEnvironment))

    override fun store(key: String, value: String) = session.put(key, value)

    override fun retrieve(key: String): String? = session.get(key, null)

    override fun clear(key: String) = session.remove(key)

    override fun log(msg: String) = println(msg)

    // V2: the SDK defaults to the system temporary folder, which the operating system empties.
    // Orders saved offline wait in this database, so it must live where nothing deletes it.
    override fun getDatabasePath(name: String): File {
        dataDirectory.mkdirs()
        return File(dataDirectory, name)
    }
}

/*
 * RNF-19: each Firebase project keeps its own session and offline data, so a computer that goes from
 * the testing app to the hotel's never sends the pending orders or the session of one to the other.
 * Production keeps the names it always had.
 */
private fun appFolder(appEnvironment: AppEnvironment): String = when (appEnvironment) {
    AppEnvironment.Production -> "HotelManagement"
    AppEnvironment.Development -> "HotelManagement-dev"
}

private fun sessionNode(appEnvironment: AppEnvironment): String = when (appEnvironment) {
    AppEnvironment.Production -> "com/peakdevcol/project/hotelmanagement/firebase"
    AppEnvironment.Development -> "com/peakdevcol/project/hotelmanagement/firebase-dev"
}

/** The folder each operating system reserves for the data of an application. */
internal fun appDataDirectory(
    appEnvironment: AppEnvironment,
    osName: String = System.getProperty("os.name"),
    userHome: String = System.getProperty("user.home"),
    environmentVariable: (String) -> String? = System::getenv,
): File {
    val os = osName.lowercase()
    val base = when {
        "mac" in os -> File(userHome, "Library/Application Support")
        "win" in os -> environmentVariable("APPDATA")?.let(::File) ?: File(userHome, "AppData/Roaming")
        else -> environmentVariable("XDG_DATA_HOME")?.let(::File) ?: File(userHome, ".local/share")
    }
    return File(base, appFolder(appEnvironment))
}
