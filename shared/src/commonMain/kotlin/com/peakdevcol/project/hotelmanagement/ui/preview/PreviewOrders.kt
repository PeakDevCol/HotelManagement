package com.peakdevcol.project.hotelmanagement.ui.preview

import com.peakdevcol.project.hotelmanagement.domain.model.CatalogGroup
import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.Order
import com.peakdevcol.project.hotelmanagement.domain.model.OrderDestination
import com.peakdevcol.project.hotelmanagement.domain.model.OrderListing
import com.peakdevcol.project.hotelmanagement.domain.model.OrderState
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.model.ProductSelection
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import com.peakdevcol.project.hotelmanagement.ui.addorder.ProductPickerState
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Made-up products and orders. */
internal object PreviewOrders {
    val beer = Product(id = "beer", name = "Cerveza Club Colombia", unitPrice = 7_000, quantity = 2, lineId = "beer-line")
    val burger = Product(id = "burger", name = "Hamburguesa de la casa", unitPrice = 32_000, lineId = "burger-line", taxRate = 800)
    private val lemonade = Product(id = "lemonade", name = "Limonada de coco", unitPrice = 9_500)

    val categories = listOf(Category("drinks", "Bebidas", 0), Category("kitchen", "Cocina", 1))
    val taxes = listOf(Tax("consumption", "Impuesto al consumo", 800), Tax("vat", "IVA", 1_900, active = false))

    val dinner = order("dinner", OrderDestination.Room(204), listOf(beer, burger), createdAt = previewNow - 45.minutes)
    val listings = listOf(
        OrderListing(dinner, PreviewPeople.waiter.fullName, isMine = true),
        OrderListing(order("table", OrderDestination.Table(4), listOf(burger), previewNow - 20.minutes, OrderState.CLOSED), PreviewPeople.receptionist.fullName, isMine = false),
        OrderListing(order("pool", OrderDestination.Pool(3), listOf(beer), previewNow - 5.minutes).copy(isPendingToSend = true), PreviewPeople.waiter.fullName, isMine = true),
    )

    val picker = ProductPickerState(
        catalog = listOf(
            CatalogGroup("Bebidas", listOf(beer, lemonade).map { it.copy(quantity = 1, lineId = null) }, stockByProductId = mapOf(beer.id to 24, lemonade.id to 0)),
            CatalogGroup("Cocina", listOf(burger.copy(lineId = null))),
        ),
        catalogLoaded = true,
        selection = ProductSelection().add(beer).increase(beer.id),
    )

    private fun order(id: String, destination: OrderDestination, products: List<Product>, createdAt: Instant, state: OrderState = OrderState.IN_PROGRESS) = Order(
        id = id,
        employeeId = PreviewPeople.waiter.id,
        products = products,
        destination = destination,
        state = state,
        createdAt = createdAt,
    )
}
