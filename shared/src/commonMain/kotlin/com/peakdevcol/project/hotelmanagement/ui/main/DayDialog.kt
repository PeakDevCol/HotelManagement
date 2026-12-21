package com.peakdevcol.project.hotelmanagement.ui.main

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.CalendarDate
import com.peakdevcol.project.hotelmanagement.domain.model.formatCalendarDate
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cancel
import com.peakdevcol.project.hotelmanagement.resources.dialog_accept
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Chooses one day, like the first day of a preventive plan (RF-MAN-06), from [firstSelectableDay] on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDialog(
    day: CalendarDate,
    title: StringResource,
    onConfirm: (epochDay: Long) -> Unit,
    onDismiss: () -> Unit,
    firstSelectableDay: CalendarDate? = null,
    lastSelectableDay: CalendarDate? = null,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = day.epochDay * MILLIS_PER_DAY,
        selectableDates = when {
            lastSelectableDay != null -> BetweenDays(firstSelectableDay, lastSelectableDay)
            firstSelectableDay != null -> FromDay(firstSelectableDay)
            else -> DatePickerDefaults.AllDates
        },
    )
    val chosen = pickerState.selectedDateMillis
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            MajesticButton(
                text = stringResource(Res.string.dialog_accept),
                onClick = { if (chosen != null) onConfirm(chosen / MILLIS_PER_DAY) },
                style = ButtonStyle.Text,
                enabled = chosen != null,
            )
        },
        dismissButton = {
            MajesticButton(text = stringResource(Res.string.cancel), onClick = onDismiss, style = ButtonStyle.Text)
        },
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = stringResource(title),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = MajesticSpacing.space6, end = MajesticSpacing.space3, top = MajesticSpacing.space4),
                )
            },
            // Like the range of days, written the way the hotel reads them so it fits the dialog.
            headline = {
                Text(
                    text = chosen?.let { formatCalendarDate(CalendarDate.fromEpochDay(it / MILLIS_PER_DAY)) }.orEmpty(),
                    style = MajesticTheme.typography.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = MajesticSpacing.space6, end = MajesticSpacing.space3, bottom = MajesticSpacing.space3),
                )
            },
            showModeToggle = false,
        )
    }
}

/** Only the days from [firstDay], when given, to [lastDay]. */
@OptIn(ExperimentalMaterial3Api::class)
private class BetweenDays(private val firstDay: CalendarDate?, private val lastDay: CalendarDate) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val day = utcTimeMillis / MILLIS_PER_DAY
        return (firstDay == null || day >= firstDay.epochDay) && day <= lastDay.epochDay
    }

    override fun isSelectableYear(year: Int): Boolean = (firstDay == null || year >= firstDay.year) && year <= lastDay.year
}
