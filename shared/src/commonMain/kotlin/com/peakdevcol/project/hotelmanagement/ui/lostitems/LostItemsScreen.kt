package com.peakdevcol.project.hotelmanagement.ui.lostitems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemListing
import com.peakdevcol.project.hotelmanagement.domain.model.LostItemState
import com.peakdevcol.project.hotelmanagement.domain.model.formatBogotaDateTime
import com.peakdevcol.project.hotelmanagement.domain.model.formatMonth
import com.peakdevcol.project.hotelmanagement.resources.Res
import com.peakdevcol.project.hotelmanagement.resources.error_check_connection
import com.peakdevcol.project.hotelmanagement.resources.lost_item_closed_by
import com.peakdevcol.project.hotelmanagement.resources.lost_item_contact
import com.peakdevcol.project.hotelmanagement.resources.lost_item_discard
import com.peakdevcol.project.hotelmanagement.resources.lost_item_discard_due
import com.peakdevcol.project.hotelmanagement.resources.lost_item_discard_reason
import com.peakdevcol.project.hotelmanagement.resources.lost_item_discard_title
import com.peakdevcol.project.hotelmanagement.resources.lost_item_discarded
import com.peakdevcol.project.hotelmanagement.resources.lost_item_discarded_reason
import com.peakdevcol.project.hotelmanagement.resources.lost_item_found_by
import com.peakdevcol.project.hotelmanagement.resources.lost_item_kept_at
import com.peakdevcol.project.hotelmanagement.resources.lost_item_photo
import com.peakdevcol.project.hotelmanagement.resources.lost_item_receiver
import com.peakdevcol.project.hotelmanagement.resources.lost_item_return
import com.peakdevcol.project.hotelmanagement.resources.lost_item_return_title
import com.peakdevcol.project.hotelmanagement.resources.lost_item_returned
import com.peakdevcol.project.hotelmanagement.resources.lost_item_returned_to
import com.peakdevcol.project.hotelmanagement.resources.lost_items_closed_empty
import com.peakdevcol.project.hotelmanagement.resources.lost_items_empty_message
import com.peakdevcol.project.hotelmanagement.resources.lost_items_empty_title
import com.peakdevcol.project.hotelmanagement.resources.lost_items_error
import com.peakdevcol.project.hotelmanagement.resources.lost_items_new
import com.peakdevcol.project.hotelmanagement.resources.lost_items_search
import com.peakdevcol.project.hotelmanagement.resources.lost_items_tab_closed
import com.peakdevcol.project.hotelmanagement.resources.lost_items_tab_stored
import com.peakdevcol.project.hotelmanagement.resources.nav_lost_items
import com.peakdevcol.project.hotelmanagement.resources.report_month_next
import com.peakdevcol.project.hotelmanagement.resources.report_month_previous
import com.peakdevcol.project.hotelmanagement.resources.retry
import com.peakdevcol.project.hotelmanagement.resources.task_form_back
import com.peakdevcol.project.hotelmanagement.resources.task_photo_failed
import com.peakdevcol.project.hotelmanagement.resources.task_photo_gone
import com.peakdevcol.project.hotelmanagement.resources.task_photo_loading
import com.peakdevcol.project.hotelmanagement.resources.task_photo_description
import com.peakdevcol.project.hotelmanagement.ui.currentorders.employeeNameOrUnknown
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.Banner
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.BannerTone
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonSize
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ButtonStyle
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.EmptyState
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.FieldLabel
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListDivider
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListGroup
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.ListRow
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.LostItemStateBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticFloatingActionButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticIconButton
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticLoading
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTabs
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTextField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.MajesticTopBar
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PendingToSendBadge
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.PhotoThumbnail
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.SearchField
import com.peakdevcol.project.hotelmanagement.ui.designsystem.components.TaskSheet
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticIcons
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSizes
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticSpacing
import com.peakdevcol.project.hotelmanagement.ui.designsystem.theme.MajesticTheme
import com.peakdevcol.project.hotelmanagement.ui.main.AppMessagesHost
import com.peakdevcol.project.hotelmanagement.ui.main.LocalAppMessages
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.tasks.PhotoLoad
import com.peakdevcol.project.hotelmanagement.ui.tasks.TaskPhotoViewer
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** RF-LIM-07 with decision 2A of the third PR of M15: only reception and the administrators open it. */
@Composable
fun LostItemsScreen(onBack: (() -> Unit)? = null, viewModel: LostItemsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messages = LocalAppMessages.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is LostItemsEffect.Returned -> messages.show(getString(Res.string.lost_item_returned, effect.description))
                is LostItemsEffect.Discarded -> messages.show(getString(Res.string.lost_item_discarded, effect.description))
                is LostItemsEffect.Failed -> messages.show(getString(effect.error.message()))
            }
        }
    }

    LostItemsContent(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    if (state.isRegistering) RegisterLostItemSheet(roomNumber = null, onClose = { viewModel.onIntent(LostItemsIntent.CloseRegister) })
}

@Composable
fun LostItemsContent(state: LostItemsState, onIntent: (LostItemsIntent) -> Unit, onBack: (() -> Unit)? = null) {
    val wide = LocalWideWindow.current
    Scaffold(
        topBar = {
            Column {
                MajesticTopBar(title = stringResource(Res.string.nav_lost_items), onBack = onBack) {
                    if (wide) {
                        MajesticButton(
                            text = stringResource(Res.string.lost_items_new),
                            onClick = { onIntent(LostItemsIntent.Register) },
                            icon = MajesticIcons.add,
                            modifier = Modifier.padding(end = MajesticSpacing.space3),
                        )
                    }
                }
                MajesticTabs(
                    tabs = listOf(stringResource(Res.string.lost_items_tab_stored), stringResource(Res.string.lost_items_tab_closed)),
                    selectedIndex = state.tab.ordinal,
                    onSelect = { index -> onIntent(LostItemsIntent.SelectTab(LostItemsTab.entries[index])) },
                    modifier = Modifier.padding(horizontal = MajesticSpacing.space4),
                )
            }
        },
        floatingActionButton = {
            if (!wide) MajesticFloatingActionButton(text = stringResource(Res.string.lost_items_new), icon = MajesticIcons.add, onClick = { onIntent(LostItemsIntent.Register) })
        },
        snackbarHost = { AppMessagesHost() },
        containerColor = MajesticTheme.colors.surface,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> MajesticLoading()
                state.loadFailed -> EmptyState(
                    icon = MajesticIcons.error,
                    title = stringResource(Res.string.lost_items_error),
                    message = stringResource(Res.string.error_check_connection),
                    actionText = stringResource(Res.string.retry),
                    onAction = { onIntent(LostItemsIntent.Retry) },
                )
                else -> LostItemList(state = state, onIntent = onIntent, bottomClearance = if (wide) MajesticSpacing.space4 else MajesticSizes.floatingActionButtonClearance)
            }
        }
    }
    state.openItem?.let { listing -> LostItemDetailSheet(listing = listing, state = state, onIntent = onIntent) }
    state.form?.let { form -> LostItemFormSheet(form = form, state = state, onIntent = onIntent) }
    val photo = state.loadedPhoto
    if (state.isViewingPhoto && photo != null) TaskPhotoViewer(photo = photo, onDismiss = { onIntent(LostItemsIntent.ClosePhoto) })
}

@Composable
private fun LostItemList(state: LostItemsState, onIntent: (LostItemsIntent) -> Unit, bottomClearance: androidx.compose.ui.unit.Dp) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(start = MajesticSpacing.space4, end = MajesticSpacing.space4, top = MajesticSpacing.space3, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space3),
    ) {
        val content = Modifier.widthIn(max = MajesticSizes.content).fillMaxWidth()
        item(key = "search") {
            SearchField(query = state.search, onQueryChange = { onIntent(LostItemsIntent.SearchChange(it)) }, placeholder = stringResource(Res.string.lost_items_search), modifier = content)
        }
        if (state.tab == LostItemsTab.CLOSED) {
            item(key = "month") { MonthHeader(state = state, onIntent = onIntent, modifier = content) }
        }
        val shown = state.shown
        when {
            state.tab == LostItemsTab.CLOSED && state.closedFailed -> item(key = "failed") {
                Banner(tone = BannerTone.Danger, message = stringResource(Res.string.error_check_connection), actionText = stringResource(Res.string.retry), onAction = { onIntent(LostItemsIntent.RetryClosed) }, modifier = content)
            }
            state.tab == LostItemsTab.CLOSED && state.isLoadingClosed -> item(key = "loading") { MajesticLoading(content) }
            shown.isEmpty() -> item(key = "empty") {
                EmptyState(
                    icon = MajesticIcons.search,
                    title = stringResource(if (state.tab == LostItemsTab.STORED) Res.string.lost_items_empty_title else Res.string.lost_items_closed_empty),
                    message = stringResource(Res.string.lost_items_empty_message),
                    modifier = content,
                )
            }
            else -> item(key = "items") {
                ListGroup(modifier = content) {
                    shown.forEachIndexed { index, listing ->
                        if (index > 0) ListDivider()
                        ListRow(
                            title = listing.item.description,
                            subtitle = listing.summary(),
                            trailing = { LostItemStateBadge(listing.item.state, dueToDiscard = state.isDueToDiscard(listing)) },
                            onClick = { onIntent(LostItemsIntent.OpenItem(listing.item.id)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(state: LostItemsState, onIntent: (LostItemsIntent) -> Unit, modifier: Modifier) {
    val month = state.month
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        MajesticIconButton(icon = MajesticIcons.chevronLeft, contentDescription = stringResource(Res.string.report_month_previous), onClick = { onIntent(LostItemsIntent.PreviousMonth) }, tint = MajesticTheme.colors.ink, enabled = month != null)
        Text(
            text = month?.let { formatMonth(it.year, it.month) }.orEmpty(),
            style = MajesticTheme.typography.title,
            color = MajesticTheme.colors.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        MajesticIconButton(icon = MajesticIcons.chevronRight, contentDescription = stringResource(Res.string.report_month_next), onClick = { onIntent(LostItemsIntent.NextMonth) }, tint = MajesticTheme.colors.ink, enabled = state.canGoForward)
    }
}

@Composable
private fun LostItemDetailSheet(listing: LostItemListing, state: LostItemsState, onIntent: (LostItemsIntent) -> Unit) {
    TaskSheet(title = listing.item.description, subtitle = listing.roomLabel(), onDismiss = { onIntent(LostItemsIntent.CloseItem) }, asDialog = LocalWideWindow.current) {
        LostItemDetailFields(listing = listing, state = state, onIntent = onIntent)
    }
}

/** RF-LIM-07: what was found, who found it and when, where it is kept, its photo and how it left. */
@Composable
fun LostItemDetailFields(listing: LostItemListing, state: LostItemsState, onIntent: (LostItemsIntent) -> Unit) {
    val colors = MajesticTheme.colors
    val typography = MajesticTheme.typography
    val item = listing.item
    Row(horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
        LostItemStateBadge(item.state, dueToDiscard = state.isDueToDiscard(listing))
        if (item.isPendingToSend) PendingToSendBadge()
    }
    Text(
        text = stringResource(Res.string.lost_item_found_by, employeeNameOrUnknown(listing.foundByName), item.foundAt?.let(::formatBogotaDateTime).orEmpty()),
        style = typography.body,
        color = colors.inkMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Text(text = stringResource(Res.string.lost_item_kept_at, item.storedAt), style = typography.body, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
    if (item.photoId != null) {
        Column(verticalArrangement = Arrangement.spacedBy(MajesticSpacing.space2)) {
            FieldLabel(text = stringResource(Res.string.lost_item_photo))
            when (val photo = state.photo) {
                is PhotoLoad.Loaded -> PhotoThumbnail(jpeg = photo.jpeg, contentDescription = stringResource(Res.string.task_photo_description), onClick = { onIntent(LostItemsIntent.ViewPhoto) })
                is PhotoLoad.Failed -> {
                    Text(text = stringResource(Res.string.task_photo_failed), style = typography.body, color = colors.inkMuted)
                    MajesticButton(text = stringResource(Res.string.retry), onClick = { onIntent(LostItemsIntent.RetryPhoto) }, style = ButtonStyle.Text)
                }
                is PhotoLoad.Missing -> Text(text = stringResource(Res.string.task_photo_gone), style = typography.body, color = colors.inkMuted)
                else -> Text(text = stringResource(Res.string.task_photo_loading), style = typography.body, color = colors.inkMuted)
            }
        }
    }
    val closedAt = item.closedAt?.let(::formatBogotaDateTime).orEmpty()
    when (item.state) {
        LostItemState.RETURNED -> {
            Text(text = stringResource(Res.string.lost_item_returned_to, item.returnedTo.orEmpty(), item.returnedContact.orEmpty()), style = typography.body, color = colors.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(text = stringResource(Res.string.lost_item_closed_by, employeeNameOrUnknown(listing.closedByName), closedAt), style = typography.caption, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        LostItemState.DISCARDED -> {
            item.discardReason?.let { Text(text = stringResource(Res.string.lost_item_discarded_reason, it), style = typography.body, color = colors.ink, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            Text(text = stringResource(Res.string.lost_item_closed_by, employeeNameOrUnknown(listing.closedByName), closedAt), style = typography.caption, color = colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        LostItemState.STORED -> {
            MajesticButton(
                text = stringResource(Res.string.lost_item_return),
                onClick = { onIntent(LostItemsIntent.OpenReturn(item.id)) },
                size = ButtonSize.Large,
                icon = MajesticIcons.checkCircle,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
            )
            MajesticButton(
                text = stringResource(Res.string.lost_item_discard),
                onClick = { onIntent(LostItemsIntent.OpenDiscard(item.id)) },
                style = ButtonStyle.Outline,
                icon = MajesticIcons.delete,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LostItemFormSheet(form: LostItemForm, state: LostItemsState, onIntent: (LostItemsIntent) -> Unit) {
    val title = if (form is LostItemForm.Return) Res.string.lost_item_return_title else Res.string.lost_item_discard_title
    val subtitle = state.board.stored.firstOrNull { it.item.id == form.itemId }?.item?.description
    TaskSheet(title = stringResource(title), subtitle = subtitle, onDismiss = { onIntent(LostItemsIntent.DismissForm) }, asDialog = LocalWideWindow.current) {
        LostItemFormFields(form = form, state = state, onIntent = onIntent)
    }
}

/** Decisions 4A and 5A of the third PR of M15: who receives it, or why it is discarded before its days. */
@Composable
fun LostItemFormFields(form: LostItemForm, state: LostItemsState, onIntent: (LostItemsIntent) -> Unit) {
    when (form) {
        is LostItemForm.Return -> {
            MajesticTextField(
                value = form.receiver,
                onValueChange = { onIntent(LostItemsIntent.ReceiverChange(it)) },
                label = stringResource(Res.string.lost_item_receiver),
                error = form.error?.let { stringResource(it.message()) },
                modifier = Modifier.fillMaxWidth(),
            )
            MajesticTextField(
                value = form.contact,
                onValueChange = { onIntent(LostItemsIntent.ContactChange(it)) },
                label = stringResource(Res.string.lost_item_contact),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is LostItemForm.Discard -> if (form.needsReason) {
            MajesticTextField(
                value = form.reason,
                onValueChange = { onIntent(LostItemsIntent.ReasonChange(it)) },
                label = stringResource(Res.string.lost_item_discard_reason),
                error = form.error?.let { stringResource(it.message()) },
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(text = stringResource(Res.string.lost_item_discard_due), style = MajesticTheme.typography.body, color = MajesticTheme.colors.ink)
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MajesticSpacing.space2, Alignment.End)) {
        MajesticButton(text = stringResource(Res.string.task_form_back), onClick = { onIntent(LostItemsIntent.DismissForm) }, style = ButtonStyle.Text)
        MajesticButton(
            text = stringResource(if (form is LostItemForm.Return) Res.string.lost_item_return else Res.string.lost_item_discard),
            onClick = { onIntent(LostItemsIntent.SubmitForm) },
            enabled = !state.isWorking,
            loading = state.isWorking,
        )
    }
}
