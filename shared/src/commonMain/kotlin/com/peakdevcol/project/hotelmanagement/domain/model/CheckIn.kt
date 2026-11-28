package com.peakdevcol.project.hotelmanagement.domain.model

/**
 * RF-EST-01 with decision 5A: someone who stays in the room with the guest. They are kept inside
 * the reservation, not as guests: every one has a name, and the adults also their document.
 */
data class StayCompanion(
    val fullName: String,
    val adult: Boolean,
    val documentType: DocumentType? = null,
    val documentNumber: String? = null,
) {
    // S9: personal data never reaches a log through the text of the object.
    override fun toString(): String = "StayCompanion(adult=$adult)"
}

/** What the reception types about a companion. A blank number means the document was not given. */
data class CompanionFields(
    val adult: Boolean,
    val fullName: String = "",
    val documentType: DocumentType? = null,
    val documentNumber: String = "",
) {
    // S9: personal data never reaches a log through the text of the object.
    override fun toString(): String = "CompanionFields(adult=$adult)"
}

/**
 * RF-EST-01: what the check-in asks for. The document of the guest (decision 5A of M11), the
 * people with them (decision 5A) and the authorization of their data (decision 6A). The reason
 * is only for an administrator who hands over a room that is not ready (RF-EST-03).
 */
data class CheckInDetails(
    val documentType: DocumentType?,
    val documentNumber: String,
    val nationality: String,
    val companions: List<CompanionFields>,
    val dataConsent: Boolean,
    val handoverReason: String = "",
) {
    // S9: personal data never reaches a log through the text of the object.
    override fun toString(): String = "CheckInDetails(companions=${companions.size}, dataConsent=$dataConsent)"
}

/** Decision 5A: one companion for each person besides the guest, the adults first. */
fun companionSlots(adults: Int, children: Int): List<Boolean> =
    List((adults - 1).coerceAtLeast(0)) { true } + List(children.coerceAtLeast(0)) { false }

/**
 * Decision 5A: the companions of a stay of [adults] and [children], checked. Each one has a name;
 * an adult also has the type and the number of the document, and a child has both or neither.
 */
fun CheckInDetails.checkedCompanions(adults: Int, children: Int): Result<List<StayCompanion>> {
    val slots = companionSlots(adults, children)
    if (companions.size != slots.size || companions.map { it.adult } != slots) {
        return Result.failure(ReservationError.IncompleteCompanion(companions.size.coerceAtMost(slots.size)))
    }
    return Result.success(
        companions.mapIndexed { index, fields ->
            fields.toCompanion() ?: return Result.failure(ReservationError.IncompleteCompanion(index))
        },
    )
}

private fun CompanionFields.toCompanion(): StayCompanion? {
    val name = fullName.trim().replace(Regex("\\s+"), " ").take(MAX_GUEST_NAME_LENGTH)
    if (name.isEmpty()) return null
    val number = normalizeDocumentNumber(documentNumber).takeIf { it.isNotEmpty() }?.take(MAX_GUEST_TEXT_LENGTH)
    if ((documentType == null) != (number == null)) return null
    if (adult && number == null) return null
    return StayCompanion(fullName = name, adult = adult, documentType = documentType, documentNumber = number)
}

/**
 * RF-EST-01: the guest with the data the check-in completes. The check-in needs the document
 * (decision 5A of M11); the name, the phone and the email stay as they were.
 */
fun Guest.completedFor(details: CheckInDetails): Result<Guest> {
    val fields = GuestFields(
        fullName = fullName,
        phone = phone,
        documentType = details.documentType,
        documentNumber = details.documentNumber,
        nationality = details.nationality,
        email = email.orEmpty(),
    )
    val completed = fields.toGuest(id = id, existing = this).getOrElse { error ->
        return Result.failure(if (error == GuestError.IncompleteDocument) ReservationError.GuestWithoutDocument else error)
    }
    return if (completed.documentNumber == null) Result.failure(ReservationError.GuestWithoutDocument) else Result.success(completed)
}

/**
 * RF-EST-03: why the room cannot be handed over, or null when it is Disponible. An administrator
 * hands over a free room that is still being cleaned, with a reason; an occupied one, never.
 */
fun Room.checkInBlocker(byAdministrator: Boolean, handoverReason: String): ReservationError? = when {
    !active || occupancy == Occupancy.OCCUPIED -> ReservationError.RoomNotReady(RoomStatus.OCCUPIED)
    housekeeping == Housekeeping.CLEAN -> null
    !byAdministrator -> ReservationError.RoomNotReady(status)
    handoverReason.isBlank() -> ReservationError.BlankReason
    else -> null
}

/** Whether an administrator can hand over this room although it is not Disponible (RF-EST-03). */
val Room.canBeHandedOverAnyway: Boolean get() = active && occupancy == Occupancy.VACANT && housekeeping != Housekeeping.CLEAN
