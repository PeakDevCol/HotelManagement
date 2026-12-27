package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticRadius
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme

/** What the header of a sheet may have besides its title: a [badge] with the state, and an [action] like editing. */
data class SheetHeaderExtras(val badge: (@Composable () -> Unit)? = null, val action: (@Composable () -> Unit)? = null)

/**
 * The title of a sheet, a dialog or the detail beside a list. The badge goes at the end of the
 * line while it fits, and below the title otherwise, so the title is never cut because of it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SheetHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, extras: SheetHeaderExtras = SheetHeaderExtras()) {
    val colors = MajesticTheme.colors
    Row(modifier = modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(text = title, style = MajesticTheme.typography.titleLarge, color = colors.ink)
                if (subtitle != null) Text(text = subtitle, style = MajesticTheme.typography.body, color = colors.inkMuted)
            }
            extras.badge?.invoke()
        }
        extras.action?.invoke()
    }
}

/**
 * A short task without leaving the screen, like choosing the destination or charging an order.
 * The main action goes last, large; after a list that can grow it goes in the [footer], which
 * stays in place while the rest scrolls. On desktop the same task is shown as a dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MajesticBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    header: SheetHeaderExtras = SheetHeaderExtras(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MajesticTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = MajesticRadius.extraLarge, topEnd = MajesticRadius.extraLarge),
        containerColor = colors.surfaceRaised,
        contentColor = colors.ink,
        scrimColor = colors.scrim,
        dragHandle = {
            Box(Modifier.padding(top = MajesticSpacing.space3, bottom = MajesticSpacing.space2).size(width = 32.dp, height = 4.dp).background(colors.lineStrong, RoundedCornerShape(percent = 50)))
        },
    ) {
        // A long task, like the filters of the balance, scrolls inside the sheet.
        ScrollingTask(
            footer = footer,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = MajesticSpacing.space6, end = MajesticSpacing.space6, bottom = MajesticSpacing.space6),
        ) {
            SheetHeader(title = title, subtitle = subtitle, extras = header)
            content()
        }
    }
}

/** The [content] of a task, which scrolls when it does not fit, over a [footer] that is always in sight. */
@Composable
private fun ScrollingTask(footer: (@Composable ColumnScope.() -> Unit)?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space4)) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
            content = content,
        )
        footer?.invoke(this)
    }
}

/**
 * Asks to confirm a decision that cannot be undone. The title is a question, the message says the
 * consequence with the figures that matter.
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    val colors = MajesticTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MajesticRadius.extraLarge),
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.ink,
        textContentColor = colors.inkMuted,
        title = { Text(text = title, style = MajesticTheme.typography.titleLarge) },
        text = { Text(text = message, style = MajesticTheme.typography.body) },
        confirmButton = {
            MajesticButton(text = confirmText, onClick = onConfirm, style = if (destructive) ButtonStyle.Danger else ButtonStyle.Primary)
        },
        dismissButton = {
            MajesticButton(text = dismissText, onClick = onDismiss, style = ButtonStyle.Text)
        },
    )
}

/** A short task as a bottom sheet on the phone, or as a dialog when [asDialog], on wide windows. The [footer] does not scroll. */
@Composable
fun TaskSheet(
    title: String,
    onDismiss: () -> Unit,
    asDialog: Boolean,
    subtitle: String? = null,
    header: SheetHeaderExtras = SheetHeaderExtras(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (asDialog) {
        TaskDialog(title = title, onDismiss = onDismiss, subtitle = subtitle, header = header, footer = footer, content = content)
    } else {
        MajesticBottomSheet(title = title, onDismiss = onDismiss, subtitle = subtitle, header = header, footer = footer, content = content)
    }
}

/** A dialog version of a short task for wide windows, with the same title and content as the sheet. */
@Composable
fun TaskDialog(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    header: SheetHeaderExtras = SheetHeaderExtras(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MajesticTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MajesticRadius.extraLarge),
        containerColor = colors.surfaceRaised,
        title = { SheetHeader(title = title, subtitle = subtitle, extras = header) },
        text = {
            ScrollingTask(footer = footer, content = content)
        },
        confirmButton = {},
    )
}
