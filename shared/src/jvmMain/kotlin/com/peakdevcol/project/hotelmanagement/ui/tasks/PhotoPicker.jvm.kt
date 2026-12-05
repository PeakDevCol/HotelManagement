package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/** Decision 9A of M14: the desktop has no camera, so a JPG or PNG file is chosen. */
@Composable
actual fun rememberPhotoPicker(onPicked: (ByteArray) -> Unit): PhotoPicker {
    val latest by rememberUpdatedState(onPicked)
    return remember {
        object : PhotoPicker {
            override val canTakePhoto: Boolean = false

            override fun takePhoto() = choosePhoto()

            override fun choosePhoto() {
                val dialog = FileDialog(null as Frame?, DIALOG_TITLE, FileDialog.LOAD).apply {
                    // Windows ignores the filter and takes the pattern of the name instead.
                    file = WINDOWS_PATTERN
                    setFilenameFilter { _, name -> name.substringAfterLast('.').lowercase() in EXTENSIONS }
                    isVisible = true
                }
                val name = dialog.file ?: return
                val bytes = runCatching { File(dialog.directory, name).readBytes() }.getOrNull() ?: return
                latest(bytes)
            }
        }
    }
}

private const val DIALOG_TITLE = "Elegir foto"
private const val WINDOWS_PATTERN = "*.jpg;*.jpeg;*.png"
private val EXTENSIONS = setOf("jpg", "jpeg", "png")
