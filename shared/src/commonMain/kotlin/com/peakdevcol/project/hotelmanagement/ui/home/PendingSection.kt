package com.peakdevcol.project.hotelmanagement.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.TaskListing
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaTime
import com.peakdevcol.project.hotelmanagement.domain.model.formatThousands
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_action
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_last_closing
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_never_closed
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_since
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_title
import com.peakdevcol.project.hotelmanagement.resources.home_forgotten_action
import com.peakdevcol.project.hotelmanagement.resources.home_forgotten_exits
import com.peakdevcol.project.hotelmanagement.resources.home_forgotten_exits_detail
import com.peakdevcol.project.hotelmanagement.resources.home_low_stock
import com.peakdevcol.project.hotelmanagement.resources.home_low_stock_action
import com.peakdevcol.project.hotelmanagement.resources.home_low_stock_detail
import com.peakdevcol.project.hotelmanagement.resources.home_low_stock_short
import com.peakdevcol.project.hotelmanagement.resources.home_pending
import com.peakdevcol.project.hotelmanagement.resources.home_urgent_task
import com.peakdevcol.project.hotelmanagement.resources.home_urgent_task_view
import com.peakdevcol.project.hotelmanagement.resources.home_urgent_task_wide_title
import com.peakdevcol.project.hotelmanagement.resources.home_urgent_tasks
import com.peakdevcol.project.hotelmanagement.resources.home_urgent_tasks_action
import com.peakdevcol.project.hotelmanagement.resources.home_urgent_tasks_detail
import com.peakdevcol.project.hotelmanagement.resources.task_assign
import com.peakdevcol.project.hotelmanagement.resources.task_assigned_to
import com.peakdevcol.project.hotelmanagement.ui.currentorders.elapsedLabel
import com.peakdevcol.project.hotelmanagement.ui.currentorders.employeeNameOrUnknown
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AttentionRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.AttentionTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.main.icon
import com.peakdevcol.project.hotelmanagement.ui.tasks.roomLabel
import com.peakdevcol.project.hotelmanagement.ui.tasks.title
import kotlin.time.Instant
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What waits for the administrator, each with the button that deals with it, and nothing when there
 * is nothing. When [roomy], the texts say more: on a phone the button leaves them little room.
 */
@Composable
internal fun PendingSection(matters: List<PendingMatter>, now: Instant, roomy: Boolean, onIntent: (HomeIntent) -> Unit) {
    if (matters.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.home_pending, matters.size))
        ListGroup {
            matters.forEachIndexed { index, matter ->
                if (index > 0) ListDivider()
                PendingMatterRow(matter = matter, now = now, roomy = roomy, onAttend = { onIntent(HomeIntent.Attend(matter)) })
            }
        }
    }
}

@Composable
private fun PendingMatterRow(matter: PendingMatter, now: Instant, roomy: Boolean, onAttend: () -> Unit) = when (matter) {
    is PendingMatter.UrgentTask -> UrgentTaskRow(listing = matter.listing, now = now, roomy = roomy, onAttend = onAttend)
    is PendingMatter.UrgentTasks -> AttentionRow(
        tone = AttentionTone.Urgent,
        icon = MajesticIcons.error,
        title = pluralStringResource(Res.plurals.home_urgent_tasks, matter.count, matter.count),
        subtitle = stringResource(Res.string.home_urgent_tasks_detail),
        actionText = stringResource(Res.string.home_urgent_tasks_action),
        onAction = onAttend,
    )
    is PendingMatter.UnclosedCash -> AttentionRow(
        tone = AttentionTone.Pending,
        icon = MajesticIcons.pointOfSale,
        title = stringResource(Res.string.home_cash_overdue_title),
        subtitle = lastClosing(matter.lastClosingAt, roomy),
        actionText = stringResource(Res.string.home_cash_overdue_action),
        onAction = onAttend,
    )
    is PendingMatter.ForgottenExits -> AttentionRow(
        tone = AttentionTone.Pending,
        icon = MajesticIcons.attendance,
        title = pluralStringResource(Res.plurals.home_forgotten_exits, matter.count, matter.count),
        subtitle = if (roomy) pluralStringResource(Res.plurals.home_forgotten_exits_detail, matter.count) else null,
        actionText = stringResource(Res.string.home_forgotten_action),
        onAction = onAttend,
    )
    is PendingMatter.LowStock -> AttentionRow(
        tone = AttentionTone.Pending,
        icon = MajesticIcons.inventory,
        title = pluralStringResource(if (roomy) Res.plurals.home_low_stock else Res.plurals.home_low_stock_short, matter.count, formatThousands(matter.count.toLong())),
        subtitle = if (roomy) stringResource(Res.string.home_low_stock_detail) else null,
        actionText = stringResource(Res.string.home_low_stock_action),
        onAction = onAttend,
    )
}

/** Decision of 2026-12-26: one that someone already has says who, and opens its detail instead of the assignment. */
@Composable
private fun UrgentTaskRow(listing: TaskListing, now: Instant, roomy: Boolean, onAttend: () -> Unit) {
    val holder = if (listing.task.isFree) null else stringResource(Res.string.task_assigned_to, listing.task.provider?.name ?: employeeNameOrUnknown(listing.assignedToName))
    val detail = if (roomy) {
        listOf(holder ?: listing.task.description, elapsedLabel(listing.task.createdAt, now)).filter(String::isNotBlank).joinToString(" · ")
    } else {
        holder ?: listing.title()
    }
    AttentionRow(
        tone = AttentionTone.Urgent,
        icon = MajesticIcons.error,
        title = if (roomy) stringResource(Res.string.home_urgent_task_wide_title, listing.roomLabel(), listing.title()) else listing.roomLabel(),
        subtitle = stringResource(Res.string.home_urgent_task, detail),
        actionText = stringResource(if (listing.task.isFree) Res.string.task_assign else Res.string.home_urgent_task_view),
        onAction = onAttend,
    )
}

@Composable
private fun lastClosing(at: Instant?, roomy: Boolean): String {
    if (at == null) return stringResource(Res.string.home_cash_overdue_never_closed)
    val day = formatWeekday(operationalDateOf(at, dayStartMinutes = 0))
    return if (roomy) stringResource(Res.string.home_cash_overdue_last_closing, "$day, ${formatBogotaTime(at)}")
    else stringResource(Res.string.home_cash_overdue_since, day)
}
