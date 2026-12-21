package com.peakdevcol.project.hotelmanagement.ui.schedules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.peakdevcol.project.hotelmanagement.domain.model.ScheduleError
import com.peakdevcol.project.hotelmanagement.domain.model.UserArea
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.weekDays
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cancel
import com.peakdevcol.project.hotelmanagement.resources.save
import com.peakdevcol.project.hotelmanagement.resources.schedule_area
import com.peakdevcol.project.hotelmanagement.resources.schedule_area_hint
import com.peakdevcol.project.hotelmanagement.resources.schedule_day
import com.peakdevcol.project.hotelmanagement.resources.schedule_days
import com.peakdevcol.project.hotelmanagement.resources.schedule_days_hint
import com.peakdevcol.project.hotelmanagement.resources.schedule_delete
import com.peakdevcol.project.hotelmanagement.resources.schedule_edit_shift
import com.peakdevcol.project.hotelmanagement.resources.schedule_employee
import com.peakdevcol.project.hotelmanagement.resources.schedule_end
import com.peakdevcol.project.hotelmanagement.resources.schedule_new_shift
import com.peakdevcol.project.hotelmanagement.resources.schedule_pick_end
import com.peakdevcol.project.hotelmanagement.resources.schedule_pick_start
import com.peakdevcol.project.hotelmanagement.resources.schedule_start
import com.peakdevcol.project.hotelmanagement.resources.schedule_times_hint
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticChip
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.employees.label
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.main.TimeButton
import com.peakdevcol.project.hotelmanagement.ui.main.TimeDialog
import org.jetbrains.compose.resources.stringResource

/**
 * RF-ASI-01: who, which days of the week shown, from when to when and in which area, which starts
 * as the usual one of the employee. An end before the start ends the next day.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftFormSheet(form: ShiftForm, state: SchedulesState, onIntent: (SchedulesIntent) -> Unit) {
    val dismiss = { onIntent(SchedulesIntent.Dismiss) }
    TaskSheet(
        title = stringResource(if (form.isNew) Res.string.schedule_new_shift else Res.string.schedule_edit_shift),
        onDismiss = dismiss,
        asDialog = LocalWideWindow.current,
    ) {
        ChoiceGroup(title = stringResource(Res.string.schedule_employee), error = form.error.takeIf { it == ScheduleError.MissingEmployee }) {
            // An inactive employee keeps the shift they already have, but gets no new ones.
            val employees = state.activeEmployees + state.employees.filter { it.id == form.employeeId && !it.active }
            employees.forEach { employee ->
                MajesticChip(text = employee.fullName, selected = form.employeeId == employee.id, onClick = { onIntent(SchedulesIntent.SelectEmployee(employee.id)) })
            }
        }
        ChoiceGroup(
            title = stringResource(if (form.isNew) Res.string.schedule_days else Res.string.schedule_day),
            hint = if (form.isNew) stringResource(Res.string.schedule_days_hint) else null,
            error = form.error.takeIf { it == ScheduleError.MissingDay },
        ) {
            weekDays(state.monday).forEach { day ->
                MajesticChip(text = formatWeekday(day), selected = day in form.days, onClick = { onIntent(SchedulesIntent.ToggleDay(day)) })
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
                TimeButton(
                    label = stringResource(Res.string.schedule_start),
                    minuteOfDay = form.startMinutes,
                    onClick = { onIntent(SchedulesIntent.PickTime(ShiftTime.START)) },
                    hasError = form.hasTimeError && form.startMinutes == null,
                    modifier = Modifier.weight(1f),
                )
                TimeButton(
                    label = stringResource(Res.string.schedule_end),
                    minuteOfDay = form.endMinutes,
                    onClick = { onIntent(SchedulesIntent.PickTime(ShiftTime.END)) },
                    hasError = form.hasTimeError && (form.endMinutes == null || form.error == ScheduleError.EmptyShift),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(form.error.takeIf { form.hasTimeError }?.messageRes() ?: Res.string.schedule_times_hint),
                style = MajesticTheme.typography.caption,
                color = if (form.hasTimeError) MajesticTheme.colors.danger else MajesticTheme.colors.inkMuted,
            )
        }
        ChoiceGroup(title = stringResource(Res.string.schedule_area), hint = stringResource(Res.string.schedule_area_hint)) {
            UserArea.entries.forEach { area ->
                MajesticChip(text = stringResource(area.label()), selected = form.area == area, onClick = { onIntent(SchedulesIntent.SelectArea(area)) })
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
        ) {
            if (!form.isNew) {
                MajesticButton(text = stringResource(Res.string.schedule_delete), onClick = { onIntent(SchedulesIntent.DeleteShift) }, style = ButtonStyle.DangerOutline, enabled = !state.isWorking)
            }
            MajesticButton(text = stringResource(Res.string.cancel), onClick = dismiss, style = ButtonStyle.Text)
            MajesticButton(text = stringResource(Res.string.save), onClick = { onIntent(SchedulesIntent.SaveShift) }, enabled = !state.isWorking, loading = state.isWorking)
        }
    }
    form.pickingTime?.let { time -> ShiftTimeDialog(form, time, onIntent) }
}

@Composable
private fun ShiftTimeDialog(form: ShiftForm, time: ShiftTime, onIntent: (SchedulesIntent) -> Unit) {
    val start = form.startMinutes ?: DEFAULT_START_MINUTES
    TimeDialog(
        minuteOfDay = when (time) {
            ShiftTime.START -> start
            ShiftTime.END -> form.endMinutes ?: ((start + DEFAULT_SHIFT_MINUTES) % MINUTES_PER_DAY)
        },
        title = if (time == ShiftTime.START) Res.string.schedule_pick_start else Res.string.schedule_pick_end,
        onConfirm = { onIntent(SchedulesIntent.TimeChosen(it)) },
        onDismiss = { onIntent(SchedulesIntent.DismissTime) },
    )
}

private val ShiftForm.hasTimeError: Boolean get() = error == ScheduleError.InvalidTime || error == ScheduleError.EmptyShift

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceGroup(title: String, hint: String? = null, error: ScheduleError? = null, choices: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        FieldLabel(text = title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            choices()
        }
        when {
            error != null -> Text(text = stringResource(error.messageRes()), style = MajesticTheme.typography.caption, color = MajesticTheme.colors.danger)
            hint != null -> Text(text = hint, style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted)
        }
    }
}

// A day shift of the hotel: 7:00 a. m. to 3:00 p. m., where the dialogs start when nothing is chosen.
private const val DEFAULT_START_MINUTES = 7 * 60
private const val DEFAULT_SHIFT_MINUTES = 8 * 60
private const val MINUTES_PER_DAY = 24 * 60
