package com.peakdevcol.project.hotelmanagement.ui.reservations

import com.peakdevcol.project.hotelmanagement.domain.model.CheckInDetails
import com.peakdevcol.project.hotelmanagement.domain.model.CompanionFields
import com.peakdevcol.project.hotelmanagement.domain.model.DEFAULT_NATIONALITY
import com.peakdevcol.project.hotelmanagement.domain.model.DocumentType
import com.peakdevcol.project.hotelmanagement.domain.model.Guest
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_GUEST_NAME_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_GUEST_TEXT_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.MAX_RESERVATION_NOTES_LENGTH
import com.peakdevcol.project.hotelmanagement.domain.model.companionSlots

/**
 * RF-EST-01: what the reception types at the check-in, with a reservation or without one: the
 * document of the guest, the companions (decision 5A), the authorization of the data (decision 6A)
 * and, for an administrator who hands over a room that is not ready, the reason (RF-EST-03).
 */
data class CheckInForm(
    val documentType: DocumentType? = null,
    val documentNumber: String = "",
    val nationality: String = DEFAULT_NATIONALITY,
    val companions: List<CompanionFields> = emptyList(),
    val dataConsent: Boolean = false,
    val handoverReason: String = "",
) {
    fun toDetails() = CheckInDetails(documentType, documentNumber, nationality, companions, dataConsent, handoverReason)

    /** One companion for each person besides the guest; those already typed stay in their place. */
    fun resizedFor(adults: Int, children: Int): CheckInForm {
        val typedAdults = companions.filter { it.adult }
        val typedChildren = companions.filterNot { it.adult }
        var adultIndex = 0
        var childIndex = 0
        val resized = companionSlots(adults, children).map { adult ->
            if (adult) typedAdults.getOrNull(adultIndex++) ?: CompanionFields(adult = true)
            else typedChildren.getOrNull(childIndex++) ?: CompanionFields(adult = false)
        }
        return copy(companions = resized)
    }

    // S9: personal data never reaches a log through the text of the object.
    override fun toString(): String = "CheckInForm(companions=${companions.size}, dataConsent=$dataConsent)"

    companion object {
        /** The form of the check-in of [guest], with what they already gave, for [adults] and [children]. */
        fun of(guest: Guest?, adults: Int, children: Int) = CheckInForm(
            documentType = guest?.documentType,
            documentNumber = guest?.documentNumber.orEmpty(),
            nationality = guest?.nationality ?: DEFAULT_NATIONALITY,
        ).resizedFor(adults, children)
    }
}

/** What the reception does on the form of the check-in. A companion is named by its place in the list. */
sealed interface CheckInFormIntent {
    data class DocumentTypeSelect(val type: DocumentType) : CheckInFormIntent
    data class DocumentNumberChange(val text: String) : CheckInFormIntent
    data class NationalityChange(val text: String) : CheckInFormIntent
    data class CompanionNameChange(val index: Int, val text: String) : CheckInFormIntent
    data class CompanionDocumentTypeSelect(val index: Int, val type: DocumentType) : CheckInFormIntent
    data class CompanionDocumentNumberChange(val index: Int, val text: String) : CheckInFormIntent
    data class DataConsentChange(val consented: Boolean) : CheckInFormIntent
    data class HandoverReasonChange(val text: String) : CheckInFormIntent
}

/** Touching the type of document already chosen leaves it without one, like the form of the guest. */
fun CheckInForm.reduce(intent: CheckInFormIntent): CheckInForm = when (intent) {
    is CheckInFormIntent.DocumentTypeSelect -> copy(documentType = intent.type.takeIf { it != documentType })
    is CheckInFormIntent.DocumentNumberChange -> copy(documentNumber = intent.text.take(MAX_GUEST_TEXT_LENGTH))
    is CheckInFormIntent.NationalityChange -> copy(nationality = intent.text.take(MAX_GUEST_TEXT_LENGTH))
    is CheckInFormIntent.CompanionNameChange -> withCompanion(intent.index) { it.copy(fullName = intent.text.take(MAX_GUEST_NAME_LENGTH)) }
    is CheckInFormIntent.CompanionDocumentTypeSelect -> withCompanion(intent.index) { it.copy(documentType = intent.type.takeIf { type -> type != it.documentType }) }
    is CheckInFormIntent.CompanionDocumentNumberChange -> withCompanion(intent.index) { it.copy(documentNumber = intent.text.take(MAX_GUEST_TEXT_LENGTH)) }
    is CheckInFormIntent.DataConsentChange -> copy(dataConsent = intent.consented)
    is CheckInFormIntent.HandoverReasonChange -> copy(handoverReason = intent.text.take(MAX_RESERVATION_NOTES_LENGTH))
}

private fun CheckInForm.withCompanion(index: Int, change: (CompanionFields) -> CompanionFields): CheckInForm =
    if (index !in companions.indices) this else copy(companions = companions.mapIndexed { at, companion -> if (at == index) change(companion) else companion })
