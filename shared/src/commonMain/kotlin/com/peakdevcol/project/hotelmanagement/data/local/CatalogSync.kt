package com.peakdevcol.project.hotelmanagement.data.local

import com.peakdevcol.project.hotelmanagement.domain.model.Inventory

/**
 * What the device read of the catalog from the server the last time: its version and how many
 * documents of each kind came (decision 1A of the reads plan).
 */
internal data class CatalogSync(
    val version: String,
    val productCount: Int,
    val categoryCount: Int,
    val taxCount: Int,
) {
    fun encode(): String = listOf(version, productCount, categoryCount, taxCount).joinToString(SEPARATOR)

    /**
     * What the device kept stands for the server only while the version is the same and none of its
     * documents was lost: the cache of Firestore may let go of documents nobody listens to.
     */
    fun isServedBy(currentVersion: String, cached: Inventory): Boolean =
        version == currentVersion &&
            cached.products.size >= productCount &&
            cached.categories.size >= categoryCount &&
            cached.taxes.size >= taxCount

    companion object {
        private const val SEPARATOR = "|"

        fun of(version: String, catalog: Inventory) =
            CatalogSync(version, catalog.products.size, catalog.categories.size, catalog.taxes.size)

        /** Null when nothing was kept or it cannot be read, so the catalog comes from the server. */
        fun decode(text: String?): CatalogSync? {
            val parts = text?.split(SEPARATOR) ?: return null
            if (parts.size != 4) return null
            val counts = parts.drop(1).map { it.toIntOrNull() ?: return null }
            return CatalogSync(parts[0], counts[0], counts[1], counts[2])
        }
    }
}
