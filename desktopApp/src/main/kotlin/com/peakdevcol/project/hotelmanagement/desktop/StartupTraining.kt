package com.peakdevcol.project.hotelmanagement.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.currentComposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.firebase.FirebasePlatform
import com.peakdevcol.project.hotelmanagement.ui.App
import com.peakdevcol.project.hotelmanagement.ui.AppViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.lang.reflect.Method
import java.util.jar.JarFile
import kotlin.io.path.createTempDirectory
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** True while the packaging opens the app to record the cache that makes the installed one start faster. */
internal val isStartupTraining: Boolean = System.getProperty("compose.aot.training-run") == "true"

/** Time to load the login on a slow build computer. */
private val LOGIN_TIME = 15.seconds

/** Enough for a screen to be drawn more than once, with its images and its letter already loaded. */
private val SCREEN_TIME = 200.milliseconds

/**
 * What the packaging records: the login and then every screen with the sample data of its preview, so
 * the first visit to each section is lighter too. The packaging waits for the app to close by itself.
 */
@Composable
internal fun StartupTraining(onFinish: () -> Unit) {
    val previews = remember { screenPreviews() }
    var shownPreview by remember { mutableStateOf<Method?>(null) }
    LaunchedEffect(Unit) {
        delay(LOGIN_TIME)
        previews.forEach { preview ->
            shownPreview = preview
            delay(SCREEN_TIME)
        }
        onFinish()
    }
    val preview = shownPreview
    if (preview == null) App(usesPointer = true) else key(preview) { preview.invoke(null, currentComposer, 0) }
}

/** Every function `…Preview` of the files `…Previews.kt` of the shared module, which PreviewsTest draws too. */
internal fun screenPreviews(): List<Method> {
    val sharedJar = File(AppViewModel::class.java.protectionDomain.codeSource.location.toURI())
    val previewClasses = JarFile(sharedJar).use { jar ->
        jar.entries().asSequence().map { it.name }.filter { it.endsWith("PreviewsKt.class") }.toList()
    }
    return previewClasses
        .map { Class.forName(it.removeSuffix(".class").replace('/', '.')) }
        .flatMap { it.declaredMethods.asList() }
        .filter { it.name.endsWith("Preview") && it.parameterTypes.contentEquals(arrayOf(Composer::class.java, Int::class.java)) }
        .onEach { it.isAccessible = true }
        .sortedBy { it.name }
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
