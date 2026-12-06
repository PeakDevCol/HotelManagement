package com.peakdevcol.project.hotelmanagement.domain.model

/** RF-LIM-04: a point of the list of a kind of cleaning. A [required] one is checked before finishing. */
data class ChecklistItem(val text: String, val required: Boolean)

/** A point of the list a cleaning got when it was created (decision 5A of the second PR of M15), checked or not. */
data class TaskChecklistItem(val text: String, val required: Boolean, val done: Boolean = false)

const val MAX_CHECKLIST_ITEMS = 30
const val MAX_CHECKLIST_TEXT_LENGTH = 100

/** The kinds of cleaning that have a list, in the order the administrator sees them. */
val CHECKLIST_TYPES = listOf(TaskType.DEPARTURE, TaskType.STAYOVER, TaskType.DEEP, TaskType.TOUCH_UP)

/** Decision 3A of the second PR of M15: the point a stayover gets when its sheets are due. */
val SHEET_CHANGE_ITEM = ChecklistItem("Cambiar sábanas", required = true)

private val DEPARTURE_ITEMS = listOf(
    ChecklistItem("Retirar ropa de cama y toallas", required = true),
    ChecklistItem("Tender con sábanas limpias", required = true),
    ChecklistItem("Limpiar y desinfectar el baño", required = true),
    ChecklistItem("Reponer toallas y amenities", required = true),
    ChecklistItem("Barrer y trapear", required = true),
    ChecklistItem("Sacar la basura", required = true),
    ChecklistItem("Revisar si quedaron objetos olvidados", required = true),
    ChecklistItem("Revisar el minibar", required = false),
)

/**
 * Decision 2A of the second PR of M15: the basic list of each kind, until an administrator saves
 * their own. They are the hotel's words, so they stay in Spanish.
 */
val DEFAULT_CHECKLISTS: Map<TaskType, List<ChecklistItem>> = mapOf(
    TaskType.DEPARTURE to DEPARTURE_ITEMS,
    TaskType.STAYOVER to listOf(
        ChecklistItem("Tender la cama", required = true),
        ChecklistItem("Limpiar el baño", required = true),
        ChecklistItem("Cambiar las toallas usadas", required = false),
        ChecklistItem("Reponer amenities", required = false),
        ChecklistItem("Sacar la basura", required = true),
    ),
    TaskType.DEEP to DEPARTURE_ITEMS + listOf(
        ChecklistItem("Limpiar ventanas y cortinas", required = false),
        ChecklistItem("Limpiar detrás y debajo de los muebles", required = false),
        ChecklistItem("Limpiar las rejillas del aire", required = false),
    ),
    TaskType.TOUCH_UP to listOf(
        ChecklistItem("Retirar los residuos del trabajo", required = true),
        ChecklistItem("Limpiar superficies", required = true),
        ChecklistItem("Barrer y trapear", required = true),
    ),
)

/** The lists an administrator saved, by kind of cleaning, and the basic ones for the kinds they did not. */
data class ChecklistTemplates(val saved: Map<TaskType, List<ChecklistItem>> = emptyMap()) {
    fun itemsFor(type: TaskType): List<ChecklistItem> = saved[type] ?: DEFAULT_CHECKLISTS[type].orEmpty()

    /** Decision 5A of the second PR of M15: a new cleaning takes the list of its kind as it is now. */
    fun forNewTask(type: TaskType, extra: List<ChecklistItem> = emptyList()): List<TaskChecklistItem> =
        (itemsFor(type) + extra).map { TaskChecklistItem(it.text, it.required) }
}

/** RF-LIM-04: a required point is still unchecked, so the cleaning cannot finish. */
val RoomTask.hasRequiredPending: Boolean get() = checklist.any { it.required && !it.done }

/**
 * Decision 3A of the second PR of M15: the sheets are due once the nights of the parameter passed
 * since they were last changed. A room that never counted starts on the first day of the cleanings.
 */
fun Room.needsSheetChange(today: CalendarDate, settings: HotelSettings): Boolean =
    sheetsChangedOn?.let { today >= it.plusDays(settings.sheetChangeEveryNights.toLong()) } == true

/** Whether finishing [this] cleaning leaves its room with clean sheets: departures and deep ones always, a stayover when its sheet point was checked. */
val RoomTask.changesSheets: Boolean
    get() = type == TaskType.DEPARTURE || type == TaskType.DEEP ||
        (type == TaskType.STAYOVER && checklist.any { it.text == SHEET_CHANGE_ITEM.text && it.done })
