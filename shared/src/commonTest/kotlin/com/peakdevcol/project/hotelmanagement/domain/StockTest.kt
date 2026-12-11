package com.peakdevcol.project.hotelmanagement.domain

import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Product
import com.peakdevcol.project.hotelmanagement.domain.model.StockSale
import com.peakdevcol.project.hotelmanagement.domain.model.stockSalesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StockTest {
    private val beer = InventoryProduct(id = "beer", name = "Cerveza", unitPrice = 6_000, categoryId = "drinks", tracksStock = true, stockQuantity = 50, lowStockThreshold = 10)
    private val paisa = InventoryProduct(id = "paisa", name = "Bandeja paisa", unitPrice = 32_000, categoryId = "kitchen")

    private fun line(product: InventoryProduct, quantity: Int, lineId: String = "l-${product.id}-$quantity") =
        Product(id = product.id, name = product.name, unitPrice = product.unitPrice, quantity = quantity, lineId = lineId)

    // ---- RF-INV-08: what a payment takes from the stock

    @Test
    fun aPaymentTakesTheBeersButNotTheDish() {
        val sales = stockSalesOf(listOf(line(beer, 3), line(paisa, 1)), listOf(beer, paisa))

        assertEquals(listOf(StockSale(productId = "beer", quantity = 3, stockBefore = 50)), sales)
        assertEquals(47, sales.single().stockAfter)
    }

    @Test
    fun linesOfTheSameProductAreSummed() {
        val sales = stockSalesOf(listOf(line(beer, 2, "l1"), line(paisa, 1), line(beer, 1, "l2")), listOf(beer, paisa))

        assertEquals(3, sales.single().quantity)
    }

    @Test
    fun aProductWhoseControlWasTurnedOffTakesNothing() {
        assertTrue(stockSalesOf(listOf(line(beer, 3)), listOf(beer.copy(tracksStock = false))).isEmpty())
    }

    @Test
    fun aProductThatNoLongerExistsTakesNothing() {
        assertTrue(stockSalesOf(listOf(line(beer, 3)), emptyList()).isEmpty())
    }

    // Decision 2 of 2026-12-11: charging is never blocked by the stock.
    @Test
    fun sellingMoreThanThereIsLeavesTheStockBelowZero() {
        assertEquals(-2, stockSalesOf(listOf(line(beer, 3)), listOf(beer.copy(stockQuantity = 1))).single().stockAfter)
    }

    // ---- RF-INV-10

    @Test
    fun aProductIsLowOnStockAtItsMinimumOrBelow() {
        assertFalse(beer.copy(stockQuantity = 11).isLowStock)
        assertTrue(beer.copy(stockQuantity = 10).isLowStock)
        assertTrue(beer.copy(stockQuantity = -1).isLowStock)
    }

    @Test
    fun withoutAMinimumAProductIsNeverLowButIsOutAtZero() {
        val noMinimum = beer.copy(lowStockThreshold = null, stockQuantity = 0)

        assertFalse(noMinimum.isLowStock)
        assertTrue(noMinimum.isOutOfStock)
    }

    @Test
    fun aDishIsNeitherLowNorOut() {
        assertFalse(paisa.isLowStock)
        assertFalse(paisa.isOutOfStock)
    }

    // Decision 6A: an inactive product cannot be sold, so it does not ask for more.
    @Test
    fun anInactiveProductDoesNotNeedRestock() {
        val low = beer.copy(stockQuantity = 3)

        assertTrue(low.needsRestock)
        assertFalse(low.copy(active = false).needsRestock)
    }
}
