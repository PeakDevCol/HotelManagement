package com.peakdevcol.project.hotelmanagement.data.firebase

import com.peakdevcol.project.hotelmanagement.data.firebase.dto.RoomTaskDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.code
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDepartureDto
import com.peakdevcol.project.hotelmanagement.data.firebase.dto.toNewDto
import com.peakdevcol.project.hotelmanagement.domain.model.DepartureCleaning
import com.peakdevcol.project.hotelmanagement.domain.model.NotDoneReason
import com.peakdevcol.project.hotelmanagement.domain.model.TaskState
import dev.gitlive.firebase.firestore.CollectionReference
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.Transaction

/** What the transaction of a stay found of the cleaning of the room it leaves, read before it writes. */
internal data class DepartureReads(val departureExists: Boolean, val stayoverStillOpen: Boolean)

/**
 * RF-LIM-01 with decision 6A of M15: read inside the transaction of the check-out or of the move of
 * the stay, so a departure already created is kept and a stayover closed meanwhile is left as it is.
 */
internal suspend fun Transaction.readDeparture(tasks: CollectionReference, cleaning: DepartureCleaning): DepartureReads {
    val departureExists = get(tasks.document(cleaning.departure.id)).exists
    val stayoverStillOpen = cleaning.closedStayover?.let { stayover ->
        val snapshot = get(tasks.document(stayover.id))
        snapshot.exists && snapshot.data<RoomTaskDto>().state in OPEN_STATE_CODES
    } ?: false
    return DepartureReads(departureExists, stayoverStillOpen)
}

/** Decision 1A of the first PR of M15: the departure, and the stayover closed because the guest left. */
internal fun Transaction.writeDeparture(tasks: CollectionReference, cleaning: DepartureCleaning, reads: DepartureReads) {
    if (!reads.departureExists) set(tasks.document(cleaning.departure.id), cleaning.departure.toNewDepartureDto())
    val stayover = cleaning.closedStayover ?: return
    val event = cleaning.closingEvent ?: return
    if (!reads.stayoverStillOpen) return
    val reference = tasks.document(stayover.id)
    update(
        reference,
        "state" to TaskState.NOT_DONE.code(),
        "notDoneReason" to NotDoneReason.GUEST_LEFT.code(),
        "notDoneAt" to FieldValue.serverTimestamp,
        "updatedBy" to event.by,
        "updatedAt" to FieldValue.serverTimestamp,
        "lastEventId" to event.id,
    )
    set(reference.collection(TASK_EVENTS).document(event.id), event.toNewDto())
}

private val OPEN_STATE_CODES = listOf(TaskState.PENDING.code(), TaskState.IN_PROGRESS.code())
