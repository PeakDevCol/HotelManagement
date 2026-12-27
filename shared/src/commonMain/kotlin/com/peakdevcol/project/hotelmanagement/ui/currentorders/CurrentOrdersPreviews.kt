package com.peakdevcol.project.hotelmanagement.ui.currentorders

import androidx.compose.runtime.Composable
import com.peakdevcol.project.hotelmanagement.domain.model.OrderAction
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDetail
import com.peakdevcol.project.hotelmanagement.domain.model.OrderEvent
import com.peakdevcol.project.hotelmanagement.domain.model.OrderEventType
import com.peakdevcol.project.hotelmanagement.domain.model.PaymentMethod
import com.peakdevcol.project.hotelmanagement.ui.main.LocalWideWindow
import com.peakdevcol.project.hotelmanagement.ui.preview.ComponentPreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PhonePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewOrders
import com.peakdevcol.project.hotelmanagement.ui.preview.PreviewPeople
import com.peakdevcol.project.hotelmanagement.ui.preview.ScreenPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.SheetPreview
import com.peakdevcol.project.hotelmanagement.ui.preview.WidePreviews
import com.peakdevcol.project.hotelmanagement.ui.preview.previewNow
import kotlin.time.Duration.Companion.minutes

@PhonePreviews
@WidePreviews
@Composable
private fun CurrentOrdersPreview() = ScreenPreview {
    CurrentOrdersContent(
        state = CurrentOrdersState(isLoading = false, orders = PreviewOrders.listings, selectedOrderId = PreviewOrders.dinner.id.takeIf { LocalWideWindow.current }, now = previewNow),
        onIntent = {},
        orderDetail = { OrderDetailContent(state = orderDetailState, onIntent = {}, onBack = null, onAddProducts = {}) },
    )
}

@PhonePreviews
@Composable
private fun CurrentOrdersEmptyPreview() = ScreenPreview {
    CurrentOrdersContent(state = CurrentOrdersState(isLoading = false, now = previewNow), onIntent = {}, orderDetail = {})
}

@PhonePreviews
@Composable
private fun OrderDetailPreview() = ScreenPreview {
    OrderDetailContent(state = orderDetailState, onIntent = {}, onBack = {}, onAddProducts = {})
}

@ComponentPreviews
@Composable
private fun ChargePreview() = SheetPreview {
    val form = ChargeForm(method = PaymentMethod.CASH)
    ChargeFields(state = orderDetailState.copy(charge = form), form = form, onIntent = {})
}

private val orderDetailState = OrderDetailState.Loaded(
    detail = OrderDetail(
        order = PreviewOrders.dinner,
        employeeName = PreviewPeople.waiter.fullName,
        history = listOf(
            OrderEvent(OrderEventType.CREATED, PreviewPeople.waiter.id, PreviewPeople.waiter.fullName, at = previewNow - 45.minutes),
            OrderEvent(OrderEventType.PRODUCTS_ADDED, PreviewPeople.waiter.id, PreviewPeople.waiter.fullName, at = previewNow - 30.minutes, products = listOf(PreviewOrders.burger)),
        ),
        availableActions = listOf(OrderAction.CLOSE, OrderAction.PAY, OrderAction.CANCEL),
    ),
)
