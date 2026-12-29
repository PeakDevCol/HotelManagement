package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.CatalogVersionDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.CategoryDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.InventoryProductDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.NO_CATALOG_VERSION
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.TaxDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toCategory
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toProduct
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toTax
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.version
import com.peakdevcol.project.hotelmanagement.data.local.CatalogSync
import com.peakdevcol.project.hotelmanagement.data.local.LocalTextStore
import com.peakdevcol.project.hotelmanagement.domain.model.Inventory
import com.peakdevcol.project.hotelmanagement.domain.repository.CatalogRepository
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * RNF-12 with decision 1A of the reads plan: one reading of `Settings/catalog` tells whether what the
 * device kept is still the catalog. Only when an administrator changed it are the products,
 * categories and taxes read again from the server, a reading per document.
 */
internal class FirestoreCatalogRepository(
    private val firestore: Lazy<FirebaseFirestore>,
    private val syncStore: Lazy<LocalTextStore>,
) : CatalogRepository {

    private val versionDocument get() = firestore.value.collection(FirestorePaths.SETTINGS).document(SettingsDocuments.CATALOG_VERSION)

    override fun observeCatalog(): Flow<Inventory> =
        versionDocument.snapshots
            .mapInBackground { snapshot -> snapshot.catalogVersion() }
            .distinctUntilChanged()
            .map { version -> catalogAt(version) }

    private fun DocumentSnapshot.catalogVersion(): String =
        if (exists) data<CatalogVersionDto>(ServerTimestampBehavior.ESTIMATE).version() else NO_CATALOG_VERSION

    private suspend fun catalogAt(version: String): Inventory {
        val synced = CatalogSync.decode(syncStore.value.read())
        if (synced != null) {
            val cached = catalogFrom(Source.CACHE)
            if (synced.isServedBy(version, cached)) return cached
        }
        return try {
            catalogFrom(Source.SERVER).also { fresh -> syncStore.value.write(CatalogSync.of(version, fresh).encode()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Without connection, an old catalog lets the orders go on (RNF-04); none at all is a failure.
            catalogFrom(Source.CACHE).takeIf { it.products.isNotEmpty() } ?: throw e
        }
    }

    private suspend fun catalogFrom(source: Source): Inventory {
        val firestore = firestore.value
        val categories = firestore.collection(FirestorePaths.CATEGORIES).get(source)
        val products = firestore.collection(FirestorePaths.PRODUCTS).get(source)
        val taxes = firestore.collection(FirestorePaths.TAXES).get(source)
        return convertInBackground {
            Inventory(
                categories = categories.documents.map { it.data<CategoryDto>().toCategory(it.id) },
                products = products.documents.map { it.data<InventoryProductDto>().toProduct(it.id) },
                taxes = taxes.documents.map { it.data<TaxDto>().toTax(it.id) },
            )
        }
    }
}
