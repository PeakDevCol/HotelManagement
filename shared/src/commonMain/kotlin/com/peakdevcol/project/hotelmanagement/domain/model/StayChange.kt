package com.peakdevcol.project.hotelmanagement.domain.model

/**
 * RF-EST-05 with decision 3A of M11 and 9A of M12: the stay leaving on the morning of [checkOut],
 * every night at the rate of the reservation. Its tax follows in proportion, rounded down, as the
 * rules compute it, so extending, shortening and leaving early all keep the rate of tax of the
 * stay. It is never below the tax already paid: after several changes the roundings could leave
 * it a peso short, and what was paid must fit in the stay.
 */
fun Reservation.withCheckOut(checkOut: CalendarDate): Reservation {
    if (checkOut == stay.checkOut) return this
    val nights = (checkOut.epochDay - stay.checkIn.epochDay).toInt().coerceAtLeast(0)
    val rates = List(nights) { nightlyRates.first() }
    val share = if (total == 0L) 0 else rates.sum() * taxAmount / total
    return copy(stay = stay.copy(checkOut = checkOut), nightlyRates = rates, taxAmount = maxOf(share, paidTaxAmount))
}

/** RF-EST-05: the fewest nights the stay can have on [today]: until tomorrow, since leaving today is the check-out. */
fun Reservation.fewestNightsOn(today: CalendarDate): Int = (today.plusDays(1).epochDay - stay.checkIn.epochDay).toInt().coerceAtLeast(1)

/** RF-EST-06: the nights that move when the stay changes room on [today]: from tonight to the last one. */
fun Reservation.nightsLeftOn(today: CalendarDate): Stay? = Stay(maxOf(today, stay.checkIn), stay.checkOut).takeIf { it.nightCount > 0 }
