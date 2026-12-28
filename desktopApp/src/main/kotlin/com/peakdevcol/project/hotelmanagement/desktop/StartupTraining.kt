package com.peakdevcol.project.hotelmanagement.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.google.firebase.FirebasePlatform
import kotlinx.coroutines.delay
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.time.Duration.Companion.seconds

/** True while the packaging opens the app to record the cache that makes the installed one start faster. */
internal val isStartupTraining: Boolean = System.getProperty("compose.aot.training-run") == "true"

/** Time to load the login on a slow build computer. The packaging waits for the app to close by itself. */
private val TRAINING_TIME = 15.seconds

@Composable
internal fun CloseAfterStartupTraining(onClose: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(TRAINING_TIME)
        onClose()
    }
}

internal fun startupTrainingDirectory(): File =
    createTempDirectory("hotelmanagement-training").toFile().also { it.deleteOnExit() }

/**
 * Keeps nothing of the computer that packages the app: without its session, the training always
 * records the login, and never reads the hotel's data nor opens the database of the installed app.
 */
internal class StartupTrainingFirebasePlatform(private val dataDirectory: File) : FirebasePlatform() {

    private val session = mutableMapOf<String, String>()

    override fun store(key: String, value: String) {
        session[key] = value
    }

    override fun retrieve(key: String): String? = session[key]

    override fun clear(key: String) {
        session.remove(key)
    }

    override fun log(msg: String) = println(msg)

    override fun getDatabasePath(name: String): File = File(dataDirectory, name)
}
