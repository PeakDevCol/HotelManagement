package com.peakdevcol.project.hotelmanagement.ui.tasks

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The camera writes the photo in a file of the app that the provider declared in the manifest of
 * androidApp shares with it; the photo picker of the system needs no permission.
 */
@Composable
actual fun rememberPhotoPicker(onPicked: (ByteArray) -> Unit): PhotoPicker {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onPicked)
    val scope = rememberCoroutineScope()
    val cameraFile = remember { File(File(context.cacheDir, PHOTOS_FOLDER).apply { mkdirs() }, CAMERA_FILE) }
    val cameraUri = remember { FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", cameraFile) }
    val read: (Uri) -> Unit = { uri ->
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { context.bytesOf(uri) }
            if (bytes != null) latest(bytes)
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken -> if (taken) read(cameraUri) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(read) }
    return remember(camera, gallery) {
        object : PhotoPicker {
            override val canTakePhoto: Boolean = true

            override fun takePhoto() = camera.launch(cameraUri)

            override fun choosePhoto() = gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
}

private fun Context.bytesOf(uri: Uri): ByteArray? = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()

private const val PHOTOS_FOLDER = "photos"
private const val CAMERA_FILE = "camera.jpg"

/** The same authority the provider of androidApp declares. */
private const val AUTHORITY_SUFFIX = ".photos"
