package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.decodeToImageBitmap

/** How tall a photo shows inside a detail or a form, so the buttons below it stay in sight. */
val PhotoThumbnailMaxHeight: Dp = 220.dp

/** A JPEG ready to draw, or null when its bytes are not an image. Decoded once per photo. */
@Composable
fun rememberPhotoBitmap(jpeg: ByteArray): ImageBitmap? = remember(jpeg) { runCatching { jpeg.decodeToImageBitmap() }.getOrNull() }

/**
 * RF-TAR-07: a photo inside a detail or a form, whole and never cut, on the sunken color, with
 * rounded corners. Touching it opens it large.
 */
@Composable
fun PhotoThumbnail(jpeg: ByteArray, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MajesticTheme.colors
    val shape = RoundedCornerShape(MajesticRadius.large)
    val bitmap = rememberPhotoBitmap(jpeg)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp, max = PhotoThumbnailMaxHeight)
            .clip(shape)
            .border(1.dp, colors.line, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = contentDescription, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = PhotoThumbnailMaxHeight))
        } else {
            MajesticIcon(icon = MajesticIcons.image, contentDescription = contentDescription, tint = colors.inkMuted)
        }
    }
}

/** RF-TAR-07: the photo as large as the window, on the dark of the scrim, with a button to close it. */
@Composable
fun PhotoViewer(jpeg: ByteArray, contentDescription: String, closeText: String, onDismiss: () -> Unit) {
    val bitmap = rememberPhotoBitmap(jpeg)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxSize().background(MajesticTheme.colors.surface).padding(MajesticSpacing.space4),
            horizontalAlignment = Alignment.End,
        ) {
            MajesticButton(text = closeText, onClick = onDismiss, style = ButtonStyle.Text)
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (bitmap != null) {
                    Image(bitmap = bitmap, contentDescription = contentDescription, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}
