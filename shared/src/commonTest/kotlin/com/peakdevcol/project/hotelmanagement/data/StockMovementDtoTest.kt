package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.StockMovementDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.initialCountDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.saleMovementId
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toMovement
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toMovementDto
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovement
import com.peakdevcol.project.hotelmanagement.domain.model.StockMovementType
import com.peakdevcol.project.hotelmanagement.domain.model.StockSale
import dev.gitlive.firebase.firestore.Timestamp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class StockMovementDtoTest {
    // RF-INV-08: the rules let a sale be created once, with this id.
    @Test
    fun aSaleHasTheIdOfItsOrderAndProduct() {
        assertEquals("order_o1_beer", saleMovementId(orderId = "o1", productId = "beer"))
    }

    @Test
    fun aSaleIsStoredBelowZeroWithItsOrder() {
        val dto = StockSale(productId = "beer", quantity = 3, stockBefore = 50).toMovementDto(orderId = "o1", employeeId = "ana")

        assertEquals(StockMovementDto(productId = "beer", type = "sale", quantity = -3, orderId = "o1", createdBy = "ana"), dto)
    }

    @Test
    fun anInitialCountCarriesTheUnitsCounted() {
        val dto = initialCountDto(productId = "beer", countedQuantity = 50, employeeId = "admin")

        assertEquals(StockMovementDto(productId = "beer", type = "initial_count", quantity = 50, createdBy = "admin"), dto)
    }

    @Test
    fun aMovementIsReadWithItsTypeAndDate() {
        val dto = StockMovementDto(productId = "beer", type = "adjustment", quantity = -4, note = "Rotas", createdBy = "admin",
            createdAt = Timestamp(1_765_000_000, 0))

        assertEquals(
            StockMovement(id = "m1", productId = "beer", type = StockMovementType.ADJUSTMENT, quantity = -4, note = "Rotas", createdBy = "admin",
                createdAt = Instant.fromEpochSeconds(1_765_000_000)),
            dto.toMovement("m1"),
        )
    }

    @Test
    fun aMovementOfAnUnknownTypeIsLeftOut() {
        assertNull(StockMovementDto(productId = "beer", type = "transfer", quantity = 1, createdBy = "admin").toMovement("m1"))
    }
}
