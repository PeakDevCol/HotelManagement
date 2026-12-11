package com.peakdevcol.project.hotelmanagement.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.domain.model.CashStatus
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDay
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaTime
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatThousands
import com.peakdevcol.project.hotelmanagement.domain.model.operationalDateOf
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.balance_pending_title
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.home_cash_all_closed
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_action
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_message
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_since
import com.peakdevcol.project.hotelmanagement.resources.home_cash_overdue_title
import com.peakdevcol.project.hotelmanagement.resources.home_collected_failed
import com.peakdevcol.project.hotelmanagement.resources.home_collected_loading
import com.peakdevcol.project.hotelmanagement.resources.home_collected_payments
import com.peakdevcol.project.hotelmanagement.resources.home_collected_today
import com.peakdevcol.project.hotelmanagement.resources.home_error_title
import com.peakdevcol.project.hotelmanagement.resources.home_forgotten_action
import com.peakdevcol.project.hotelmanagement.resources.home_forgotten_exits
import com.peakdevcol.project.hotelmanagement.resources.home_hotel_today
import com.peakdevcol.project.hotelmanagement.resources.home_money
import com.peakdevcol.project.hotelmanagement.resources.home_money_failed
import com.peakdevcol.project.hotelmanagement.resources.home_no_rooms
import com.peakdevcol.project.hotelmanagement.resources.home_open_orders
import com.peakdevcol.project.hotelmanagement.resources.home_reservations_summary
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_available
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_cleaning
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_dirty
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_maintenance
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_occupied
import com.peakdevcol.project.hotelmanagement.resources.home_shortcuts
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_late
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_none
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_unassigned
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_urgent
import com.peakdevcol.project.hotelmanagement.resources.home_today
import com.peakdevcol.project.hotelmanagement.resources.home_unclosed_payments
import com.peakdevcol.project.hotelmanagement.resources.home_working_now
import com.peakdevcol.project.hotelmanagement.resources.nav_home
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatEmphasis
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileData
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.icon
import com.peakdevcol.project.hotelmanagement.ui.main.title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

/** Decision 2A of 2026-12-10: the sections of the administration one touch away from the panel. */
private val SHORTCUTS = listOf(
    AppSection.SETTINGS,
    AppSection.EMPLOYEES,
    AppSection.INVENTORY,
    AppSection.SCHEDULES,
    AppSection.MAINTENANCE,
    AppSection.CLEANING_REPORTS,
)

/** RF-EMP-08: only administrators open it (PRD, section 3). */
@Composable
fun HomeScreen(onOpenSection: (AppSection) -> Unit, onBack: (() -> Unit)? = null, viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.onIntent(HomeIntent.Shown)
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenSection -> onOpenSection(effect.section)
            }
        }
    }

    HomeContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/** [onBack] is the arrow back to "Más", for an administrator of another area (decision 4A). */
@Composable
fun HomeContent(state: HomeState, onIntent: (HomeIntent) -> Unit, onBack: (() -> Unit)? = null) {
    val today = state.today
    Scaffold(
        topBar = { MajesticTopBar(title = stringResource(Res.string.nav_home), onBack = onBack) },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        when {
            today == null && state.loadFailed -> EmptyState(
                icon = MajesticIcons.error,
                title = stringResource(Res.string.home_error_title),
                message = stringResource(Res.string.error_check_connection),
                actionText = stringResource(Res.string.retry),
                onAction = { onIntent(HomeIntent.RetryLoad) },
                modifier = Modifier.padding(padding),
            )
            today == null -> MajesticLoading(Modifier.padding(padding))
            else -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = MajesticSizes.content)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(MajesticSpacing.space4),
                    verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space6),
                ) {
                    state.sources?.reservations?.today?.let { date ->
                        Text(
                            text = stringResource(Res.string.home_today, formatWeekday(date)),
                            style = MajesticTheme.typography.title,
                            color = MajesticTheme.colors.ink,
                        )
                    }
                    HomeNotices(today = today, cash = (state.money as? MoneyLoad.Loaded)?.money?.cash, onIntent = onIntent)
                    MoneySection(state = state, today = today, onIntent = onIntent)
                    HotelSection(today = today, onIntent = onIntent)
                    Shortcuts(onIntent = onIntent)
                }
            }
        }
    }
}

/** What waits for the administrator, only when there is something. */
@Composable
private fun HomeNotices(today: HotelDay, cash: CashStatus?, onIntent: (HomeIntent) -> Unit) {
    if (cash?.fromBeforeToday == true) {
        Banner(
            tone = BannerTone.Warning,
            title = stringResource(Res.string.home_cash_overdue_title),
            message = cash.lastClosingAt?.let { stringResource(Res.string.home_cash_overdue_since, formatMoment(it)) }
                ?: stringResource(Res.string.home_cash_overdue_message),
            icon = MajesticIcons.pointOfSale,
            actionText = stringResource(Res.string.home_cash_overdue_action),
            onAction = { onIntent(HomeIntent.OpenSection(AppSection.BALANCE)) },
        )
    }
    if (today.forgottenExits > 0) {
        Banner(
            tone = BannerTone.Warning,
            message = pluralStringResource(Res.plurals.home_forgotten_exits, today.forgottenExits, today.forgottenExits),
            icon = MajesticIcons.attendance,
            actionText = stringResource(Res.string.home_forgotten_action),
            onAction = { onIntent(HomeIntent.OpenSection(AppSection.ATTENDANCE_REVIEW)) },
        )
    }
}

@Composable
private fun MoneySection(state: HomeState, today: HotelDay, onIntent: (HomeIntent) -> Unit) {
    val money = state.money
    val pending = today.pendingCollection
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.home_money))
        val collected = when (money) {
            is MoneyLoad.Loaded -> StatTileData(
                label = stringResource(Res.string.home_collected_today),
                value = formatPesos(money.money.today.received),
                detail = pluralStringResource(Res.plurals.home_collected_payments, money.money.today.count, formatThousands(money.money.today.count.toLong())),
                emphasis = StatEmphasis.Brand,
            )
            MoneyLoad.Loading -> StatTileData(
                label = stringResource(Res.string.home_collected_today),
                value = "…",
                detail = stringResource(Res.string.home_collected_loading),
                emphasis = StatEmphasis.Brand,
            )
            MoneyLoad.Failed -> StatTileData(
                label = stringResource(Res.string.home_collected_today),
                value = "—",
                detail = stringResource(Res.string.home_collected_failed),
                emphasis = StatEmphasis.Brand,
            )
        }
        StatTileRow(
            tiles = listOf(
                collected,
                StatTileData(
                    label = stringResource(Res.string.balance_pending_title),
                    value = formatPesos(pending.totalAmount),
                    detail = openOrders(pending.inProgressCount + pending.closedCount),
                ),
            ),
        )
        if (money == MoneyLoad.Failed) {
            Banner(
                tone = BannerTone.Danger,
                message = stringResource(Res.string.home_money_failed),
                actionText = stringResource(Res.string.retry),
                onAction = { onIntent(HomeIntent.RetryMoney) },
            )
        }
        ListGroup {
            SectionRow(section = AppSection.BALANCE, subtitle = (money as? MoneyLoad.Loaded)?.money?.cash?.let { cashSummary(it) }, onIntent = onIntent)
        }
    }
}

// Short enough for one line on the narrowest phone; the date of the last closing goes in the notice.
@Composable
private fun cashSummary(cash: CashStatus): String =
    if (cash.unclosedPayments == 0) stringResource(Res.string.home_cash_all_closed)
    else pluralStringResource(Res.plurals.home_unclosed_payments, cash.unclosedPayments, formatThousands(cash.unclosedPayments.toLong()))

@Composable
private fun openOrders(count: Int): String = pluralStringResource(Res.plurals.home_open_orders, count, formatThousands(count.toLong()))

/** `mié 18 nov, 11:40 p. m.`, in Colombian time. */
private fun formatMoment(instant: Instant): String = "${formatWeekday(operationalDateOf(instant, dayStartMinutes = 0))}, ${formatBogotaTime(instant)}"

@Composable
private fun HotelSection(today: HotelDay, onIntent: (HomeIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.home_hotel_today))
        ListGroup {
            SectionRow(section = AppSection.ROOMS, subtitle = roomsSummary(today.roomsByStatus), onIntent = onIntent)
            ListDivider()
            SectionRow(
                section = AppSection.RESERVATIONS,
                subtitle = stringResource(Res.string.home_reservations_summary, today.arrivalsPending, today.departuresPending),
                onIntent = onIntent,
            )
            ListDivider()
            SectionRow(section = AppSection.TASKS, subtitle = tasksSummary(today), onIntent = onIntent)
            ListDivider()
            SectionRow(
                section = AppSection.ATTENDANCE,
                subtitle = pluralStringResource(Res.plurals.home_working_now, today.workingNow, today.workingNow),
                onIntent = onIntent,
            )
        }
    }
}

/** The states with rooms, in the order of the board. */
@Composable
private fun roomsSummary(roomsByStatus: Map<RoomStatus, Int>): String {
    val parts = RoomStatus.entries.mapNotNull { status ->
        val count = roomsByStatus[status]?.takeIf { it > 0 } ?: return@mapNotNull null
        val plural = when (status) {
            RoomStatus.OCCUPIED -> Res.plurals.home_rooms_occupied
            RoomStatus.AVAILABLE -> Res.plurals.home_rooms_available
            RoomStatus.DIRTY -> Res.plurals.home_rooms_dirty
            RoomStatus.CLEANING -> Res.plurals.home_rooms_cleaning
            RoomStatus.MAINTENANCE -> Res.plurals.home_rooms_maintenance
        }
        pluralStringResource(plural, count, count)
    }
    return parts.joinToString(" · ").ifEmpty { stringResource(Res.string.home_no_rooms) }
}

@Composable
private fun tasksSummary(today: HotelDay): String {
    val parts = listOfNotNull(
        today.urgentTasks.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.home_tasks_urgent, it, it) },
        today.lateTasks.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.home_tasks_late, it, it) },
        today.unassignedTasks.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.home_tasks_unassigned, it, it) },
    )
    return parts.joinToString(" · ").ifEmpty { stringResource(Res.string.home_tasks_none) }
}

@Composable
private fun SectionRow(section: AppSection, subtitle: String?, onIntent: (HomeIntent) -> Unit) {
    ListRow(
        title = stringResource(section.title()),
        subtitle = subtitle,
        leading = { MajesticIcon(icon = section.icon(), contentDescription = null, tint = MajesticTheme.colors.primary) },
        trailing = { MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = MajesticTheme.colors.inkMuted) },
        onClick = { onIntent(HomeIntent.OpenSection(section)) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Shortcuts(onIntent: (HomeIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.home_shortcuts))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2),
        ) {
            SHORTCUTS.forEach { section ->
                MajesticButton(
                    text = stringResource(section.title()),
                    onClick = { onIntent(HomeIntent.OpenSection(section)) },
                    style = ButtonStyle.Tonal,
                    icon = section.icon(),
                )
            }
        }
    }
}
