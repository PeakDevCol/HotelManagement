package com.peakdevcol.project.hotelmanagement.data.firebase.dto

import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/**
 * `Settings/catalog`: when an administrator last changed a product, a category or a tax. The rules
 * make every change of the catalog write it in the same request (decision 2A of the reads plan).
 */
@Serializable
internal data class CatalogVersionDto(
    val updatedAt: BaseTimestamp = Timestamp.ServerTimestamp,
)

/** The version the devices compare, or [NO_CATALOG_VERSION] while no administrator has changed the catalog since it exists. */
internal fun CatalogVersionDto.version(): String =
    (updatedAt as? Timestamp)?.let { "${it.seconds}.${it.nanoseconds}" } ?: NO_CATALOG_VERSION

internal const val NO_CATALOG_VERSION = "none"
