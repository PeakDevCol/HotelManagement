package com.peakdevcol.project.hotelmanagement.ui.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.ReportMonth
import com.peakdevcol.project.hotelmanagement.domain.model.formatMonth
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.report_month_next
import com.peakdevcol.project.hotelmanagement.resources.report_month_previous
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The month of a report, with arrows to the one before and the one after; a report never goes past
 * the current month. [note] goes below, for example while the month is read again.
 */
@Composable
fun MonthSwitcher(
    month: ReportMonth?,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MajesticIconButton(
                icon = MajesticIcons.chevronLeft,
                contentDescription = stringResource(Res.string.report_month_previous),
                onClick = onPrevious,
                tint = MajesticTheme.colors.ink,
                enabled = month != null,
            )
            Text(
                text = month?.let { formatMonth(it.year, it.month) }.orEmpty(),
                style = MajesticTheme.typography.title,
                color = MajesticTheme.colors.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            MajesticIconButton(
                icon = MajesticIcons.chevronRight,
                contentDescription = stringResource(Res.string.report_month_next),
                onClick = onNext,
                tint = MajesticTheme.colors.ink,
                enabled = canGoForward,
            )
        }
        note?.let {
            Text(
                text = it,
                style = MajesticTheme.typography.caption,
                color = MajesticTheme.colors.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
