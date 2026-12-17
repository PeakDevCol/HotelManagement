package com.peakdevcol.project.hotelmanagement.data

import dev.gitlive.firebase.firestore.Timestamp
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.version
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.NO_CATALOG_VERSION
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.CatalogVersionDto
import com.peakdevcol.project.hotelmanagement.data.local.CatalogSync
import com.peakdevcol.project.hotelmanagement.domain.model.Category
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.model.InventoryProduct
import com.peakdevcol.project.hotelmanagement.domain.model.Tax
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Decision 1A of the reads plan: when what the device kept can stand for the catalog of the server. */
class CatalogSyncTest {
    private val catalog = Inventory(
        categories = listOf(Category("drinks", "Bebidas", 0)),
        products = listOf(InventoryProduct("beer", "Cerveza", 6_000, "drinks"), InventoryProduct("water", "Agua", 3_000, "drinks")),
        taxes = listOf(Tax("iva", "IVA", 19_00)),
    )
    private val synced = CatalogSync.of("1765960000.0", catalog)

    @Test
    fun theSameVersionWithEveryDocumentComesFromTheDevice() {
        assertTrue(synced.isServedBy("1765960000.0", catalog))
    }

    @Test
    fun aNewVersionIsReadFromTheServer() {
        assertFalse(synced.isServedBy("1765970000.0", catalog))
    }

    @Test
    fun aDocumentLostFromTheDeviceIsReadFromTheServer() {
        assertFalse(synced.isServedBy("1765960000.0", catalog.copy(products = catalog.products.take(1))))
        assertFalse(synced.isServedBy("1765960000.0", catalog.copy(categories = emptyList())))
        assertFalse(synced.isServedBy("1765960000.0", catalog.copy(taxes = emptyList())))
    }

    @Test
    fun whatTheDeviceKeepsIsReadBackAsItWasWritten() {
        assertEquals(synced, CatalogSync.decode(synced.encode()))
        assertEquals(CatalogSync("none", 0, 0, 0), CatalogSync.decode(CatalogSync("none", 0, 0, 0).encode()))
    }

    @Test
    fun theVersionIsTheTimeOfTheLastChangeOfAnAdministrator() {
        assertEquals("1765960000.500", CatalogVersionDto(Timestamp(1_765_960_000, 500)).version())
        assertEquals(NO_CATALOG_VERSION, CatalogVersionDto(Timestamp.ServerTimestamp).version())
    }

    @Test
    fun nothingKeptOrSomethingUnreadableReadsFromTheServer() {
        assertNull(CatalogSync.decode(null))
        assertNull(CatalogSync.decode(""))
        assertNull(CatalogSync.decode("1765960000.0|2|x|1"))
        assertNull(CatalogSync.decode("1765960000.0|2|1"))
    }
}
