package com.peakdevcol.project.hotelmanagement.ui.cleaningreports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.CleanerSummary
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningOutcome
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningReport
import com.peakdevcol.project.hotelmanagement.domain.model.CleaningTypeSummary
import com.peakdevcol.project.hotelmanagement.domain.model.EndedCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.PendingAtClose
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_average
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_average_none
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_average_value
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_by_person
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_by_person_help
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_by_person_none
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_by_type
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_by_type_help
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_cancelled
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_done
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_done_title
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_ended_cancelled
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_ended_do_not_disturb
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_ended_done
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_ended_not_done
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_measured
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_most_pending
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_not_done
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_pending
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_pending_count
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_pending_help
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_pending_none
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_pending_title
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_pending_today
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_today
import com.peakdevcol.project.hotelmanagement.resources.cleaning_report_type_count
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.nav_cleaning_reports
import com.peakdevcol.project.hotelmanagement.resources.report_error
import com.peakdevcol.project.hotelmanagement.resources.report_room_unknown
import com.peakdevcol.project.hotelmanagement.resources.report_updating
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.ui.attendance.durationLabel
import com.peakdevcol.project.hotelmanagement.ui.currentorders.employeeNameOrUnknown
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MonthSwitcher
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileData
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.tasks.label
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.minutes

/** RF-TAR-09 for cleaning with decision 1A of the fourth PR of M15: only the administrators open it (P37). */
@Composable
fun CleaningReportScreen(onBack: (() -> Unit)? = null, viewModel: CleaningReportViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CleaningReportContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

@Composable
fun CleaningReportContent(state: CleaningReportState, onIntent: (CleaningReportIntent) -> Unit, onBack: (() -> Unit)? = null) {
    val report = state.report
    Scaffold(
        topBar = { MajesticTopBar(title = stringResource(Res.string.nav_cleaning_reports), onBack = onBack) },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(MajesticSpacing.space4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
        ) {
            val content = Modifier.widthIn(max = MajesticSizes.content).fillMaxWidth()
            MonthSwitcher(
                month = state.month,
                canGoForward = state.canGoForward,
                onPrevious = { onIntent(CleaningReportIntent.PreviousMonth) },
                onNext = { onIntent(CleaningReportIntent.NextMonth) },
                note = if (state.isLoading && report != null) stringResource(Res.string.report_updating) else null,
                modifier = content,
            )
            when {
                state.loadFailed -> Banner(
                    tone = BannerTone.Danger,
                    title = stringResource(Res.string.report_error),
                    message = stringResource(Res.string.error_check_connection),
                    actionText = stringResource(Res.string.retry),
                    onAction = { onIntent(CleaningReportIntent.Retry) },
                    modifier = content,
                )
                report == null || report.month != state.month -> if (state.isLoading) MajesticLoading(content) else EmptyState(
                    icon = MajesticIcons.error,
                    title = stringResource(Res.string.report_error),
                    message = stringResource(Res.string.error_check_connection),
                    modifier = content,
                )
                else -> ReportSections(report = report, onIntent = onIntent, modifier = content)
            }
        }
    }
    state.openPending?.let { pending ->
        TaskSheet(title = pendingDayTitle(pending), subtitle = pendingCount(pending), onDismiss = { onIntent(CleaningReportIntent.CloseDay) }, asDialog = LocalWideWindow.current) {
            PendingDayFields(pending = pending)
        }
    }
}

@Composable
private fun ReportSections(report: CleaningReport, onIntent: (CleaningReportIntent) -> Unit, modifier: Modifier) {
    StatTileRow(
        tiles = listOf(
            StatTileData(
                label = stringResource(Res.string.cleaning_report_done_title),
                value = report.done.toString(),
                detail = pluralStringResource(Res.plurals.cleaning_report_not_done, report.notDone, report.notDone),
            ),
            StatTileData(
                label = stringResource(Res.string.cleaning_report_average),
                value = report.averageMinutes?.let { durationLabel(it.minutes) } ?: "—",
                detail = if (report.averageMinutes == null) stringResource(Res.string.cleaning_report_average_none) else pluralStringResource(Res.plurals.cleaning_report_measured, report.measured, report.measured),
            ),
            StatTileData(
                label = stringResource(Res.string.cleaning_report_pending_title),
                value = report.averagePendingAtClose?.toString() ?: "—",
                detail = stringResource(Res.string.cleaning_report_most_pending, report.mostPendingAtClose),
            ),
        ),
        modifier = modifier,
    )
    SectionCard(title = stringResource(Res.string.cleaning_report_by_person), help = stringResource(Res.string.cleaning_report_by_person_help), modifier = modifier) {
        if (report.byPerson.isEmpty()) MutedLine(stringResource(Res.string.cleaning_report_by_person_none))
        report.byPerson.forEachIndexed { index, person ->
            if (index > 0) ListDivider()
            PersonLines(person)
        }
    }
    SectionCard(title = stringResource(Res.string.cleaning_report_by_type), help = stringResource(Res.string.cleaning_report_by_type_help), modifier = modifier) {
        report.byType.forEachIndexed { index, type ->
            if (index > 0) ListDivider()
            TypeLines(type)
        }
    }
    SectionCard(title = stringResource(Res.string.cleaning_report_pending), help = stringResource(Res.string.cleaning_report_pending_help), modifier = modifier) {
        if (report.pendingByDay.isEmpty()) MutedLine(stringResource(Res.string.cleaning_report_pending_none))
        report.pendingByDay.forEachIndexed { index, pending ->
            if (index > 0) ListDivider()
            PendingDayLine(pending = pending, onClick = { onIntent(CleaningReportIntent.OpenDay(pending.day)) })
        }
    }
}

@Composable
private fun PersonLines(person: CleanerSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        ReportLine(label = employeeNameOrUnknown(person.name), value = pluralStringResource(Res.plurals.cleaning_report_done, person.done, person.done))
        val byType = person.doneByType.entries.map { (type, count) -> stringResource(Res.string.cleaning_report_type_count, stringResource(type.label()), count) }
        if (byType.isNotEmpty()) Caption(byType.joinToString(" · "))
        Caption(averageAndNotDone(person.averageMinutes, person.notDone))
    }
}

@Composable
private fun TypeLines(type: CleaningTypeSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space1)) {
        ReportLine(label = stringResource(type.type.label()), value = pluralStringResource(Res.plurals.cleaning_report_done, type.done, type.done))
        val cancelled = if (type.cancelled > 0) " · " + pluralStringResource(Res.plurals.cleaning_report_cancelled, type.cancelled, type.cancelled) else ""
        Caption(averageAndNotDone(type.averageMinutes, type.notDone) + cancelled)
    }
}

@Composable
private fun averageAndNotDone(averageMinutes: Int?, notDone: Int): String {
    val average = averageMinutes?.let { stringResource(Res.string.cleaning_report_average_value, durationLabel(it.minutes)) } ?: stringResource(Res.string.cleaning_report_average_none)
    return average + " · " + pluralStringResource(Res.plurals.cleaning_report_not_done, notDone, notDone)
}

@Composable
private fun PendingDayLine(pending: PendingAtClose, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = pending.count > 0, onClick = onClick).padding(vertical = MajesticSpacing.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        Text(text = pendingDayTitle(pending), style = MajesticTheme.typography.body, color = MajesticTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(
            text = pendingCount(pending),
            style = MajesticTheme.typography.body,
            color = if (pending.count > 0) MajesticTheme.colors.ink else MajesticTheme.colors.inkMuted,
            maxLines = 1,
        )
        if (pending.count > 0) MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = MajesticTheme.colors.inkMuted)
    }
}

/** Decision 5A of the fourth PR of M15: the rooms of a day and the kind of each cleaning. */
@Composable
fun PendingDayFields(pending: PendingAtClose) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        if (pending.isToday) Caption(stringResource(Res.string.cleaning_report_pending_today))
        pending.cleanings.forEach { cleaning ->
            Column {
                ReportLine(
                    label = cleaning.roomNumber?.let { stringResource(Res.string.destination_room_number, it) } ?: stringResource(Res.string.report_room_unknown),
                    value = stringResource(cleaning.type.label()),
                )
                cleaning.endedLater?.let { Caption(endedLabel(it)) }
            }
        }
    }
}

@Composable
private fun endedLabel(ended: EndedCleaning): String {
    val label = when (ended.outcome) {
        CleaningOutcome.DONE -> Res.string.cleaning_report_ended_done
        CleaningOutcome.NOT_DONE -> Res.string.cleaning_report_ended_not_done
        CleaningOutcome.DO_NOT_DISTURB -> Res.string.cleaning_report_ended_do_not_disturb
        CleaningOutcome.CANCELLED -> Res.string.cleaning_report_ended_cancelled
    }
    return stringResource(label, formatWeekday(ended.on))
}

@Composable
private fun pendingDayTitle(pending: PendingAtClose): String =
    if (pending.isToday) stringResource(Res.string.cleaning_report_today, formatWeekday(pending.day)) else formatWeekday(pending.day)

@Composable
private fun pendingCount(pending: PendingAtClose): String = pluralStringResource(Res.plurals.cleaning_report_pending_count, pending.count, pending.count)

@Composable
private fun ReportLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
        Text(text = label, style = MajesticTheme.typography.body, color = MajesticTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(text = value, style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted, maxLines = 1)
    }
}

@Composable
private fun Caption(text: String) {
    Text(text = text, style = MajesticTheme.typography.caption, color = MajesticTheme.colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun MutedLine(text: String) {
    Text(text = text, style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted)
}
