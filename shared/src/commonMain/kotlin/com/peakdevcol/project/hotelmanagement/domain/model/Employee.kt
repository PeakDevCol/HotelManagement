package com.peakdevcol.project.hotelmanagement.domain.model

/**
 * What any employee may know of another one: an entry of the employee directory, without the
 * email (RNF-12, decision 3A of the reads plan). Only the administrators read the whole profile.
 */
data class Employee(
    val id: String,
    val fullName: String,
    val type: UserType,
    val area: UserArea,
    val active: Boolean,
)

fun User.toEmployee(): Employee = Employee(id = id, fullName = fullName, type = type, area = area, active = active)

/** The names of the employees by id, to say who did what. */
fun List<Employee>.namesById(): Map<String, String> = associate { it.id to it.fullName }
