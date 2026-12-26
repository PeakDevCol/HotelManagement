package com.peakdevcol.project.hotelmanagement.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.AppSection
import com.peakdevcol.project.hotelmanagement.domain.model.HotelDay
import com.peakdevcol.project.hotelmanagement.domain.model.RoomStatus
import com.peakdevcol.project.hotelmanagement.domain.model.formatPesos
import com.peakdevcol.project.hotelmanagement.domain.model.formatThousands
import com.peakdevcol.project.hotelmanagement.domain.model.formatWeekday
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.home_collected_failed
import com.peakdevcol.project.hotelmanagement.resources.home_collected_loading
import com.peakdevcol.project.hotelmanagement.resources.home_collected_payments
import com.peakdevcol.project.hotelmanagement.resources.home_collected_today
import com.peakdevcol.project.hotelmanagement.resources.home_error_title
import com.peakdevcol.project.hotelmanagement.resources.home_hotel_today
import com.peakdevcol.project.hotelmanagement.resources.home_money
import com.peakdevcol.project.hotelmanagement.resources.home_money_failed
import com.peakdevcol.project.hotelmanagement.resources.home_no_rooms
import com.peakdevcol.project.hotelmanagement.resources.home_pending_collection
import com.peakdevcol.project.hotelmanagement.resources.home_pending_summary
import com.peakdevcol.project.hotelmanagement.resources.home_reservations_summary
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_available
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_needing_work
import com.peakdevcol.project.hotelmanagement.resources.home_rooms_occupied
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_late
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_none
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_unassigned
import com.peakdevcol.project.hotelmanagement.resources.home_tasks_urgent
import com.peakdevcol.project.hotelmanagement.resources.home_today
import com.peakdevcol.project.hotelmanagement.resources.home_working_now
import com.peakdevcol.project.hotelmanagement.resources.nav_home
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BrandFigureCard
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SectionLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatEmphasis
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.StatTileData
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.icon
import com.peakdevcol.project.hotelmanagement.ui.main.title
import com.peakdevcol.project.hotelmanagement.ui.tasks.TasksRequest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** RF-EMP-08: only administrators open it (PRD, section 3). */
@Composable
fun HomeScreen(
    onOpenSection: (AppSection) -> Unit,
    onOpenTasks: (TasksRequest) -> Unit,
    onOpenCashClosing: () -> Unit,
    onOpenLowStock: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.onIntent(HomeIntent.Shown)
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenSection -> onOpenSection(effect.section)
                is HomeEffect.OpenTasks -> onOpenTasks(effect.request)
                HomeEffect.OpenCashClosing -> onOpenCashClosing()
                HomeEffect.OpenLowStock -> onOpenLowStock()
            }
        }
    }

    HomeContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/** [onBack] is the arrow back to "Más", for an administrator of another area (decision 4A). */
@Composable
fun HomeContent(state: HomeState, onIntent: (HomeIntent) -> Unit, onBack: (() -> Unit)? = null) {
    val today = state.today
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val twoColumns = maxWidth >= MajesticSizes.twoColumnsWidth
        Scaffold(
            topBar = { HomeTopBar(state = state, showsSummary = twoColumns, onBack = onBack) },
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
                twoColumns -> TwoColumns(state = state, today = today, onIntent = onIntent, modifier = Modifier.padding(padding))
                else -> OneColumn(state = state, today = today, onIntent = onIntent, modifier = Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeTopBar(state: HomeState, showsSummary: Boolean, onBack: (() -> Unit)?) {
    val matters = state.pendingMatters.size
    MajesticTopBar(
        title = state.sources?.reservations?.today?.let { stringResource(Res.string.home_today, formatWeekday(it)) } ?: stringResource(Res.string.nav_home),
        subtitle = if (showsSummary && matters > 0) pluralStringResource(Res.plurals.home_pending_summary, matters, matters) else null,
        onBack = onBack,
    )
}

@Composable
private fun OneColumn(state: HomeState, today: HotelDay, onIntent: (HomeIntent) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = MajesticSizes.content)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(MajesticSpacing.space4),
            verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space6),
        ) {
            PendingSection(matters = state.pendingMatters, now = state.now, roomy = false, onIntent = onIntent)
            MoneySection(money = state.money, today = today, onIntent = onIntent)
            HotelSection(today = today, onIntent = onIntent)
        }
    }
}

/** From [MajesticSizes.twoColumnsWidth] on, under the title and not centered, so both start at the same edge. */
@Composable
private fun TwoColumns(state: HomeState, today: HotelDay, onIntent: (HomeIntent) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .widthIn(max = MajesticSizes.wideContent)
            .padding(MajesticSpacing.space4),
        horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space6),
    ) {
        Column(modifier = Modifier.weight(LEFT_COLUMN_WEIGHT), verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space6)) {
            PendingSection(matters = state.pendingMatters, now = state.now, roomy = true, onIntent = onIntent)
            HotelSection(today = today, onIntent = onIntent)
        }
        MoneySection(money = state.money, today = today, onIntent = onIntent, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MoneySection(money: MoneyLoad, today: HotelDay, onIntent: (HomeIntent) -> Unit, modifier: Modifier = Modifier) {
    val pending = today.pendingCollection
    val pendingOrders = pending.inProgressCount + pending.closedCount
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.home_money))
        BrandFigureCard(
            figure = collectedToday(money),
            secondaryLabel = pluralStringResource(Res.plurals.home_pending_collection, pendingOrders, formatThousands(pendingOrders.toLong())),
            secondaryAmount = pending.totalAmount,
            onClick = { onIntent(HomeIntent.OpenSection(AppSection.BALANCE)) },
        )
        if (money == MoneyLoad.Failed) {
            Banner(
                tone = BannerTone.Danger,
                message = stringResource(Res.string.home_money_failed),
                actionText = stringResource(Res.string.retry),
                onAction = { onIntent(HomeIntent.RetryMoney) },
            )
        }
    }
}

@Composable
private fun collectedToday(money: MoneyLoad): StatTileData {
    val (value, detail) = when (money) {
        is MoneyLoad.Loaded -> {
            val received = money.money.today
            formatPesos(received.received) to pluralStringResource(Res.plurals.home_collected_payments, received.count, formatThousands(received.count.toLong()))
        }
        MoneyLoad.Loading -> "…" to stringResource(Res.string.home_collected_loading)
        MoneyLoad.Failed -> "—" to stringResource(Res.string.home_collected_failed)
    }
    return StatTileData(label = stringResource(Res.string.home_collected_today), value = value, detail = detail, emphasis = StatEmphasis.Brand)
}

@Composable
private fun HotelSection(today: HotelDay, onIntent: (HomeIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        SectionLabel(text = stringResource(Res.string.home_hotel_today))
        ListGroup {
            SectionRow(section = AppSection.ROOMS, subtitle = roomsSummary(today), onIntent = onIntent)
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

/** The occupied and the free ones, and together the ones someone has to clean or repair. */
@Composable
private fun roomsSummary(today: HotelDay): String {
    val occupied = today.roomsByStatus[RoomStatus.OCCUPIED] ?: 0
    val available = today.roomsByStatus[RoomStatus.AVAILABLE] ?: 0
    val parts = listOfNotNull(
        occupied.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.home_rooms_occupied, it, it) },
        available.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.home_rooms_available, it, it) },
        today.roomsNeedingWork.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.home_rooms_needing_work, it, it) },
    )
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

private const val LEFT_COLUMN_WEIGHT = 1.6f
