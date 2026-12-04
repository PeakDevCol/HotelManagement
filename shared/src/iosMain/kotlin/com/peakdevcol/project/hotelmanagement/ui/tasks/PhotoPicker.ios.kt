package com.peakdevcol.project.hotelmanagement.ui.tasks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.peakdevcol.project.hotelmanagement.data.photo.toByteArray
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject

/** The picker of UIKit for the camera and for the photos; the photos need no permission to be chosen. */
@Composable
actual fun rememberPhotoPicker(onPicked: (ByteArray) -> Unit): PhotoPicker {
    val latest by rememberUpdatedState(onPicked)
    val delegate = remember { PhotoPickerDelegate { bytes -> latest(bytes) } }
    return remember(delegate) {
        object : PhotoPicker {
            override val canTakePhoto: Boolean =
                UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)

            override fun takePhoto() = delegate.present(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)

            override fun choosePhoto() = delegate.present(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary)
        }
    }
}

private class PhotoPickerDelegate(private val onPicked: (ByteArray) -> Unit) :
    NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {

    fun present(source: UIImagePickerControllerSourceType) {
        val picker = UIImagePickerController().apply {
            sourceType = source
            delegate = this@PhotoPickerDelegate
        }
        topController()?.presentViewController(picker, animated = true, completion = null)
    }

    // The photo keeps its orientation in the JPEG, so the compressor stands it up.
    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        picker.dismissViewControllerAnimated(true, completion = null)
        val bytes = image?.let { UIImageJPEGRepresentation(it, ORIGINAL_QUALITY) }?.toByteArray() ?: return
        onPicked(bytes)
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
    }

    private fun topController(): UIViewController? {
        var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (controller?.presentedViewController != null) controller = controller.presentedViewController
        return controller
    }
}

/** The photo as picked, almost untouched: the compressor makes it smaller afterwards. */
private const val ORIGINAL_QUALITY = 0.95
