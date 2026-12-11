package com.peakdevcol.project.hotelmanagement.ui.inventory

/** Up to six digits are a million units minus one: more than any count of the hotel. */
private const val MAX_UNITS_DIGITS = 6

/** RF-INV-05 and RF-INV-09: stock is typed in whole units, never fractions (decision 7 of 2026-12-11). */
internal fun String.wholeUnits(): String = filter(Char::isDigit).take(MAX_UNITS_DIGITS)
