package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.runtime.Composable

/**
 * RF-TAR-07 with decision 9A of M14: on a phone the photo is taken with the camera or chosen from
 * the gallery; on the desktop a JPG or PNG file is chosen. What is picked arrives as it is, to be
 * compressed afterwards.
 */
interface PhotoPicker {
    val canTakePhoto: Boolean

    fun takePhoto()

    fun choosePhoto()
}

@Composable
expect fun rememberPhotoPicker(onPicked: (ByteArray) -> Unit): PhotoPicker
