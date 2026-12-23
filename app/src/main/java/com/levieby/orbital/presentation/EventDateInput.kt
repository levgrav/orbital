package com.levieby.orbital.presentation

import java.time.DateTimeException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * The keyboard supplies eight digits. Also accept a pasted ISO date, including a padded CE year.
 */
internal object EventDateInput {
    private val iso = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

    fun digits(value: String): String? {
        val raw = if (iso.matches(value)) value.replace("-", "") else value
        if (raw.length > 8 || !raw.all(Char::isDigit)) return null
        return raw.map { it.digitToInt().digitToChar() }.joinToString("")
    }

    fun parse(digits: String): LocalDate? {
        if (digits.length != 8) return null
        return try {
            LocalDate.parse(digits, DateTimeFormatter.BASIC_ISO_DATE).takeIf { it.year > 0 }
        } catch (_: DateTimeException) {
            null
        }
    }

    fun format(date: LocalDate): String = date.format(DateTimeFormatter.BASIC_ISO_DATE)
}
