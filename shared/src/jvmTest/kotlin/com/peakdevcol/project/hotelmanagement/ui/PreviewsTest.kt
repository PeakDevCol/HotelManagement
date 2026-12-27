package com.peakdevcol.project.hotelmanagement.ui

import androidx.compose.runtime.Composer
import androidx.compose.runtime.currentComposer
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import java.lang.reflect.Method
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The previews are only drawn by the IDE, so a change in a state could break one without anybody
 * noticing. Here every function `…Preview` of a file `…Previews.kt` is drawn on a phone and on a
 * wide window. With `MAJESTIC_SNAPSHOTS` they are saved as images, like the ones of the layout tests.
 */
@OptIn(ExperimentalTestApi::class)
class PreviewsTest {
    @Test
    fun everyPreviewIsDrawnOnAPhone() = drawEveryPreview(width = 360, height = 760)

    @Test
    fun everyPreviewIsDrawnOnAWideWindow() = drawEveryPreview(width = 1024, height = 720)

    private fun drawEveryPreview(width: Int, height: Int) {
        val previews = previews()
        assertTrue(previews.isNotEmpty(), "No preview was found")
        val failures = previews.mapNotNull { preview ->
            runCatching { draw(preview, width, height) }.exceptionOrNull()?.let { "${preview.name}: ${it.cause ?: it}" }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    private fun draw(preview: Method, width: Int, height: Int) = runDesktopComposeUiTest(width = width, height = height) {
        setContent { preview.invoke(null, currentComposer, 0) }
        waitForIdle()
        val folder = System.getenv("MAJESTIC_SNAPSHOTS")?.takeIf { it.isNotBlank() } ?: return@runDesktopComposeUiTest
        // A dialog is a root of its own, above the screen.
        val roots = onAllNodes(isRoot())
        val image = roots[roots.fetchSemanticsNodes().lastIndex].captureToImage().toAwtImage()
        val file = File(folder, "previews/${preview.name}-$width.png")
        file.parentFile.mkdirs()
        ImageIO.write(image, "png", file)
    }

    private fun previews(): List<Method> {
        val classes = File(AppViewModel::class.java.protectionDomain.codeSource.location.toURI())
        return classes.walk()
            .filter { it.name.endsWith("PreviewsKt.class") }
            .map { Class.forName(it.relativeTo(classes).path.removeSuffix(".class").replace(File.separatorChar, '.')) }
            .flatMap { it.declaredMethods.asList() }
            .filter { it.name.endsWith("Preview") && it.parameterTypes.contentEquals(arrayOf(Composer::class.java, Int::class.java)) }
            .onEach { it.isAccessible = true }
            .sortedBy { it.name }
            .toList()
    }
}
