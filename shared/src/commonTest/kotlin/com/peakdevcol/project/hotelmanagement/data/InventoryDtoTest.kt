package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.CategoryDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.InventoryProductDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.ProductCatalogDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.TaxDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toCategory
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toProduct
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toCatalogDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toStockStartDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toTax
import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import kotlin.test.Test
import kotlin.test.assertEquals

class InventoryDtoTest {
    @Test
    fun aProductIsReadWithItsStock() {
        val dto = InventoryProductDto(name = "Cerveza Aguila", unitPrice = 3_500, categoryId = "drinks", taxId = "iva", active = false,
            tracksStock = true, stockQuantity = -2, lowStockThreshold = 10, lastMovementId = "m1")

        assertEquals(
            InventoryProduct(id = "beer", name = "Cerveza Aguila", unitPrice = 3_500, categoryId = "drinks", taxId = "iva", active = false,
                tracksStock = true, stockQuantity = -2, lowStockThreshold = 10),
            dto.toProduct("beer"),
        )
    }

    @Test
    fun aProductSavedBeforeTheStockControlDoesNotKeepStock() {
        val product = InventoryProductDto(name = "Bandeja paisa", unitPrice = 32_000, categoryId = "kitchen").toProduct("paisa")

        assertEquals(Triple(false, 0, null), Triple(product.tracksStock, product.stockQuantity, product.lowStockThreshold))
    }

    // Decision 2A of 2026-12-11: what the form merges never carries the stock, so it cannot overwrite it.
    @Test
    fun theFormWritesTheCatalogWithoutTheStock() {
        val product = InventoryProduct(id = "beer", name = "Cerveza", unitPrice = 3_500, categoryId = "drinks", tracksStock = true, stockQuantity = 47, lowStockThreshold = 10)

        assertEquals(
            ProductCatalogDto(name = "Cerveza", unitPrice = 3_500, categoryId = "drinks", taxId = null, active = true, tracksStock = true, lowStockThreshold = 10),
            product.toCatalogDto(),
        )
    }

    @Test
    fun turningTheControlOnWritesTheCountAndPointsToItsMovement() {
        val product = InventoryProduct(id = "beer", name = "Cerveza", unitPrice = 3_500, categoryId = "drinks", stockQuantity = 50)

        val dto = product.toStockStartDto(movementId = "m1")

        assertEquals(Triple(true, 50, "m1"), Triple(dto.tracksStock, dto.stockQuantity, dto.lastMovementId))
    }

    @Test
    fun aCategoryIsReadBackAsItWasStored() {
        val category = Category(id = "drinks", name = "Bebidas", position = 2)

        assertEquals(CategoryDto(name = "Bebidas", position = 2), category.toDto())
        assertEquals(category, category.toDto().toCategory("drinks"))
    }

    @Test
    fun aTaxIsReadBackAsItWasStoredWithItsRateAsAWholeNumber() {
        val tax = Tax(id = "iva", name = "IVA", rate = 19_00, active = false)

        assertEquals(TaxDto(name = "IVA", rate = 1900, active = false), tax.toDto())
        assertEquals(tax, tax.toDto().toTax("iva"))
    }
}
