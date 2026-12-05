package com.peakdevcol.project.hotelmanagement.ui.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.model.MaintenanceReport
import com.peakdevcol.project.hotelmanagement.domain.model.OpenTasksOfPriority
import com.peakdevcol.project.hotelmanagement.domain.model.TaskPriority
import com.peakdevcol.project.hotelmanagement.domain.model.formatMonth
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatShortMonth
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.destination_room_number
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.report_blocked_none
import com.peakdevcol.project.hotelmanagement.resources.report_blocked_title
import com.peakdevcol.project.hotelmanagement.resources.report_costs_help
import com.peakdevcol.project.hotelmanagement.resources.report_costs_title
import com.peakdevcol.project.hotelmanagement.resources.report_error
import com.peakdevcol.project.hotelmanagement.resources.report_month_cost
import com.peakdevcol.project.hotelmanagement.resources.report_month_next
import com.peakdevcol.project.hotelmanagement.resources.report_month_previous
import com.peakdevcol.project.hotelmanagement.resources.report_on_time_none
import com.peakdevcol.project.hotelmanagement.resources.report_on_time_percent
import com.peakdevcol.project.hotelmanagement.resources.report_on_time_title
import com.peakdevcol.project.hotelmanagement.resources.report_open_help
import com.peakdevcol.project.hotelmanagement.resources.report_open_none
import com.peakdevcol.project.hotelmanagement.resources.report_open_by_priority
import com.peakdevcol.project.hotelmanagement.resources.report_open_oldest_days
import com.peakdevcol.project.hotelmanagement.resources.report_open_oldest_hours
import com.peakdevcol.project.hotelmanagement.resources.report_open_title
import com.peakdevcol.project.hotelmanagement.resources.report_room_unknown
import com.peakdevcol.project.hotelmanagement.resources.report_updating
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AmountRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileData
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskPriorityBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import kotlin.time.Duration
import com.peakdevcol.project.hotelmanagement.resources.report_blocked_nights
import com.peakdevcol.project.hotelmanagement.resources.report_finished_tasks
import com.peakdevcol.project.hotelmanagement.resources.report_on_time_detail
import com.peakdevcol.project.hotelmanagement.resources.report_open_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * RF-TAR-09 for maintenance with decision 4A of the fifth PR of M14: a month with arrows to change
 * it, the open tasks of now, the share that started in time, the blocked nights and the costs.
 */
@Composable
fun MaintenanceReportContent(state: MaintenanceReportState, onIntent: (MaintenanceReportIntent) -> Unit, modifier: Modifier = Modifier) {
    val report = state.report
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(MajesticSpacing.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space4),
    ) {
        val content = Modifier.widthIn(max = MajesticSizes.content).fillMaxWidth()
        MonthHeader(state = state, onIntent = onIntent, modifier = content)
        when {
            state.loadFailed -> Banner(
                tone = BannerTone.Danger,
                title = stringResource(Res.string.report_error),
                message = stringResource(Res.string.error_check_connection),
                actionText = stringResource(Res.string.retry),
                onAction = { onIntent(MaintenanceReportIntent.Retry) },
                modifier = content,
            )
            report == null || report.month != state.month -> if (state.isLoading) MajesticLoading(content) else EmptyState(
                icon = MajesticIcons.error,
                title = stringResource(Res.string.report_error),
                message = stringResource(Res.string.error_check_connection),
                modifier = content,
            )
            else -> ReportSections(report = report, modifier = content)
        }
    }
}

@Composable
private fun MonthHeader(state: MaintenanceReportState, onIntent: (MaintenanceReportIntent) -> Unit, modifier: Modifier) {
    val month = state.month
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MajesticIconButton(
                icon = MajesticIcons.chevronLeft,
                contentDescription = stringResource(Res.string.report_month_previous),
                onClick = { onIntent(MaintenanceReportIntent.PreviousMonth) },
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
                onClick = { onIntent(MaintenanceReportIntent.NextMonth) },
                tint = MajesticTheme.colors.ink,
                enabled = state.canGoForward,
            )
        }
        if (state.isLoading && state.report != null) {
            Text(
                text = stringResource(Res.string.report_updating),
                style = MajesticTheme.typography.caption,
                color = MajesticTheme.colors.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ReportSections(report: MaintenanceReport, modifier: Modifier) {
    val finishedThisMonth = report.costs.lastOrNull()?.finishedTasks ?: 0
    val urgent = report.openByPriority.firstOrNull { it.priority == TaskPriority.URGENT }?.count ?: 0
    StatTileRow(
        tiles = listOf(
            StatTileData(
                label = stringResource(Res.string.report_open_title),
                value = report.openCount.toString(),
                detail = pluralStringResource(Res.plurals.report_open_count, urgent, urgent),
            ),
            StatTileData(
                label = stringResource(Res.string.report_on_time_title),
                value = report.startedOnTimePercent?.let { stringResource(Res.string.report_on_time_percent, it) } ?: "—",
                detail = if (report.startedOnTimePercent == null) stringResource(Res.string.report_on_time_none) else stringResource(Res.string.report_on_time_detail, report.startedOnTime, report.startedLate),
            ),
            StatTileData(
                label = stringResource(Res.string.report_month_cost),
                value = formatPesos(report.monthCost),
                detail = pluralStringResource(Res.plurals.report_finished_tasks, finishedThisMonth, finishedThisMonth),
            ),
        ),
        modifier = modifier,
    )
    SectionCard(title = stringResource(Res.string.report_open_by_priority), help = stringResource(Res.string.report_open_help), modifier = modifier) {
        report.openByPriority.forEach { open -> OpenRow(open, report) }
    }
    SectionCard(title = stringResource(Res.string.report_blocked_title), modifier = modifier) {
        if (report.blockedNights.isEmpty()) {
            Text(text = stringResource(Res.string.report_blocked_none), style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted)
        }
        report.blockedNights.forEach { blocked ->
            ReportLine(
                label = blocked.roomNumber?.let { stringResource(Res.string.destination_room_number, it) } ?: stringResource(Res.string.report_room_unknown),
                value = pluralStringResource(Res.plurals.report_blocked_nights, blocked.nights, blocked.nights),
            )
        }
    }
    SectionCard(title = stringResource(Res.string.report_costs_title), help = stringResource(Res.string.report_costs_help), modifier = modifier) {
        // The month alone next to the amount, so a big amount never squeezes it; the tasks go below.
        report.costs.forEach { cost ->
            Column {
                AmountRow(label = formatShortMonth(cost.month.year, cost.month.month), amount = cost.cost)
                Text(
                    text = pluralStringResource(Res.plurals.report_finished_tasks, cost.finishedTasks, cost.finishedTasks),
                    style = MajesticTheme.typography.caption,
                    color = MajesticTheme.colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun OpenRow(open: OpenTasksOfPriority, report: MaintenanceReport) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
        TaskPriorityBadge(open.priority)
        val oldest = open.oldestReportedAt
        Text(
            text = if (open.count == 0 || oldest == null) stringResource(Res.string.report_open_none) else oldestLabel(open.count, report.readAt - oldest),
            style = MajesticTheme.typography.body,
            color = MajesticTheme.colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Section 6.13: how long the oldest one has waited, in days, or in hours on its first day. */
@Composable
private fun oldestLabel(count: Int, waiting: Duration): String {
    val days = waiting.inWholeDays.toInt()
    return if (days >= 1) {
        pluralStringResource(Res.plurals.report_open_oldest_days, days, count, days)
    } else {
        stringResource(Res.string.report_open_oldest_hours, count, waiting.inWholeHours.coerceAtLeast(1))
    }
}

@Composable
private fun ReportLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space3)) {
        Text(text = label, style = MajesticTheme.typography.body, color = MajesticTheme.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(text = value, style = MajesticTheme.typography.body, color = MajesticTheme.colors.inkMuted, maxLines = 1)
    }
}
