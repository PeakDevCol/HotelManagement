package com.peakdevcol.project.hotelmanagement.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.AndroidUiModes.UI_MODE_NIGHT_YES
import androidx.compose.ui.tooling.preview.AndroidUiModes.UI_MODE_TYPE_NORMAL
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.main.rememberAppMessages

/** The size a phone and a wide window are drawn with in the previews. */
private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 760
private const val WIDE_WIDTH = 1024
private const val WIDE_HEIGHT = 720

/** A whole screen on a phone, in the light and the dark theme. */
@Preview(name = "Teléfono, claro", widthDp = PHONE_WIDTH, heightDp = PHONE_HEIGHT)
@Preview(name = "Teléfono, oscuro", widthDp = PHONE_WIDTH, heightDp = PHONE_HEIGHT, uiMode = UI_MODE_NIGHT_YES or UI_MODE_TYPE_NORMAL)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
annotation class PhonePreviews

/** A screen that changes with the room it has, as on a tablet or on the computer of the reception. */
@Preview(name = "Ventana ancha, claro", widthDp = WIDE_WIDTH, heightDp = WIDE_HEIGHT)
@Preview(name = "Ventana ancha, oscuro", widthDp = WIDE_WIDTH, heightDp = WIDE_HEIGHT, uiMode = UI_MODE_NIGHT_YES or UI_MODE_TYPE_NORMAL)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
annotation class WidePreviews

/** A form or a component, as tall as what it holds, in the light and the dark theme. */
@Preview(name = "Claro", widthDp = PHONE_WIDTH)
@Preview(name = "Oscuro", widthDp = PHONE_WIDTH, uiMode = UI_MODE_NIGHT_YES or UI_MODE_TYPE_NORMAL)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
annotation class ComponentPreviews

/** What a screen gets from the app around it: the theme, the messages and the kind of window. */
@Composable
internal fun ScreenPreview(content: @Composable () -> Unit) = MajesticTheme {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MajesticTheme.colors.surface)) {
        CompositionLocalProvider(
            LocalAppMessages provides rememberAppMessages(),
            LocalWideWindow provides (maxWidth >= MajesticSizes.mediumWidth),
            content = content,
        )
    }
}

/** The inside of a sheet: the sheet itself opens in a window of its own, which the previews do not draw well. */
@Composable
internal fun SheetPreview(content: @Composable ColumnScope.() -> Unit) = MajesticTheme {
    CompositionLocalProvider(LocalAppMessages provides rememberAppMessages()) {
        PreviewColumn(background = MajesticTheme.colors.surfaceRaised, padding = MajesticSpacing.space6, content = content)
    }
}

/** Components of the design system, one below the other. */
@Composable
internal fun ComponentPreview(content: @Composable ColumnScope.() -> Unit) = MajesticTheme {
    PreviewColumn(background = MajesticTheme.colors.surface, padding = MajesticSpacing.space4, content = content)
}

@Composable
private fun PreviewColumn(background: Color, padding: Dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(background).padding(padding),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
        content = content,
    )
}
