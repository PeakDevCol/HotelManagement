package com.peakdevcol.project.hotelmanagement.ui.reservations

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.peakdevcol.project.hotelmanagement.domain.usecase.UPCOMING_LIVE_DAYS
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.day_panel_back
import com.peakdevcol.project.hotelmanagement.resources.day_panel_hide
import com.peakdevcol.project.hotelmanagement.resources.day_panel_stays
import com.peakdevcol.project.hotelmanagement.resources.day_panel_title
import com.peakdevcol.project.hotelmanagement.resources.day_panel_upcoming
import com.peakdevcol.project.hotelmanagement.resources.reservations_tab_in_house
import com.peakdevcol.project.hotelmanagement.resources.reservations_tab_upcoming
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIcon
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * RF-RES-09 with the redesign of 2026-12-26: the day beside the calendar, on wide windows. "En casa"
 * and "Próximas" open inside it, with an arrow back to the day.
 */
@Composable
internal fun DayPanel(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit, modifier: Modifier = Modifier) {
    val contentPadding = PaddingValues(bottom = MajesticSpacing.space4)
    Column(modifier = modifier) {
        when (state.tab) {
            ReservationsTab.TODAY, ReservationsTab.CALENDAR -> {
                PanelHeader(title = stringResource(Res.string.day_panel_title)) {
                    MajesticIconButton(
                        icon = MajesticIcons.dayPanel,
                        contentDescription = stringResource(Res.string.day_panel_hide),
                        onClick = { onIntent(ReservationsIntent.HideDayPanel(hidden = true)) },
                    )
                }
                TodayReservationsList(state = state, onIntent = onIntent, contentPadding = contentPadding, inPanel = true) {
                    item(key = "more") { MoreOfTheDay(state, onIntent) }
                }
            }
            ReservationsTab.IN_HOUSE -> {
                PanelHeader(title = stringResource(Res.string.reservations_tab_in_house), onBack = { onIntent(ReservationsIntent.SelectTab(ReservationsTab.TODAY)) })
                GuestsInHouse(state = state, onIntent = onIntent, contentPadding = contentPadding)
            }
            ReservationsTab.UPCOMING -> {
                PanelHeader(title = stringResource(Res.string.reservations_tab_upcoming), onBack = { onIntent(ReservationsIntent.SelectTab(ReservationsTab.TODAY)) })
                UpcomingReservations(state = state, onIntent = onIntent, contentPadding = contentPadding)
            }
        }
    }
}

@Composable
private fun PanelHeader(title: String, onBack: (() -> Unit)? = null, action: @Composable () -> Unit = {}) {
    Row(modifier = Modifier.fillMaxWidth().height(MajesticSizes.control), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            MajesticIconButton(icon = MajesticIcons.arrowBack, contentDescription = stringResource(Res.string.day_panel_back), onClick = onBack)
        }
        Text(
            text = title,
            style = MajesticTheme.typography.title,
            color = MajesticTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        action()
    }
}

@Composable
private fun MoreOfTheDay(state: ReservationsState, onIntent: (ReservationsIntent) -> Unit) {
    val inHouse = state.today?.inHouse?.size ?: 0
    ListGroup(modifier = Modifier.padding(top = MajesticSpacing.space2)) {
        MoreRow(
            title = stringResource(Res.string.reservations_tab_in_house),
            subtitle = pluralStringResource(Res.plurals.day_panel_stays, inHouse, inHouse),
            icon = MajesticIcons.person,
            onClick = { onIntent(ReservationsIntent.SelectTab(ReservationsTab.IN_HOUSE)) },
        )
        ListDivider()
        MoreRow(
            title = stringResource(Res.string.reservations_tab_upcoming),
            // The ones already listened to: counting further would read more (RNF-12).
            subtitle = if (state.isLoading || state.loadFailed) null else pluralStringResource(Res.plurals.day_panel_upcoming, state.reservations.size, state.reservations.size, UPCOMING_LIVE_DAYS),
            icon = MajesticIcons.reservation,
            onClick = { onIntent(ReservationsIntent.SelectTab(ReservationsTab.UPCOMING)) },
        )
    }
}

@Composable
private fun MoreRow(title: String, subtitle: String?, icon: DrawableResource, onClick: () -> Unit) {
    ListRow(
        title = title,
        subtitle = subtitle,
        leading = { MajesticIcon(icon = icon, contentDescription = null, tint = MajesticTheme.colors.primary) },
        trailing = { MajesticIcon(icon = MajesticIcons.chevronRight, contentDescription = null, tint = MajesticTheme.colors.inkMuted) },
        onClick = onClick,
    )
}
