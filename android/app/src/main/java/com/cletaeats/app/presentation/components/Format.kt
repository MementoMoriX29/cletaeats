package com.cletaeats.app.presentation.components

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

// Formatos de Costa Rica, iguales a los de la web (web/src/lib/format.ts).

private val costaRica: ZoneId = ZoneId.of("America/Costa_Rica")
private val MONTHS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sept", "oct", "nov", "dic")

/** ₡12 500: colones sin decimales, miles separados con espacio que no se corta de línea */
fun money(amount: Int): String = "₡" + String.format(Locale.US, "%,d", amount).replace(',', ' ')

private fun parse(iso: String?): ZonedDateTime? =
    iso?.let { runCatching { Instant.parse(it).atZone(costaRica) }.getOrNull() }

/** "7:45 p. m." */
fun clock(iso: String?): String {
    val time = parse(iso) ?: return ""
    val hour = time.hour % 12
    val suffix = if (time.hour < 12) "a. m." else "p. m."
    return "${if (hour == 0) 12 else hour}:${time.minute.toString().padStart(2, '0')} $suffix"
}

/** "Hoy, 7:45 p. m.", "Ayer, 1:10 p. m." o "28 oct, 12:30 p. m." */
fun dateTime(iso: String?): String {
    val time = parse(iso) ?: return ""
    val today = LocalDate.now(costaRica)
    val prefix = when (time.toLocalDate()) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> "${time.dayOfMonth} ${MONTHS[time.monthValue - 1]}"
    }
    return "$prefix, ${clock(iso)}"
}

private val kmFormat = DecimalFormat("#,##0.#", DecimalFormatSymbols(Locale.forLanguageTag("es-CR")))

/** "1,3 km" */
fun km(value: Double): String = "${kmFormat.format(value)} km"

/** "1,3" (sin la unidad) */
fun kmNumber(value: Double): String = kmFormat.format(value)

/** "María García" -> "MG" */
fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }

/** Primer nombre: "Andrés Jiménez" -> "Andrés" */
fun firstName(name: String?): String? = name?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.isNotBlank() }

/** "1 producto" / "3 productos" */
fun plural(count: Int, one: String, many: String) = "$count ${if (count == 1) one else many}"

/** Teléfono de Costa Rica: 8888-8888. Si se pega con el código de país (+506 8888 8888), se lo quita. */
fun formatPhone(value: String): String {
    var digits = value.filter(Char::isDigit)
    if (digits.length > 8 && digits.startsWith("506")) digits = digits.drop(3)
    digits = digits.take(8)
    return if (digits.length > 4) "${digits.take(4)}-${digits.drop(4)}" else digits
}
