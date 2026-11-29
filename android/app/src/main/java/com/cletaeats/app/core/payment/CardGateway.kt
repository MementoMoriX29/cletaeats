package com.cletaeats.app.core.payment

import kotlinx.coroutines.delay
import java.security.SecureRandom
import java.util.Calendar

/**
 * Pasarela de pago simulada, con la misma forma que una real (Stripe, BAC Credomatic) y que la de la web:
 * el número de la tarjeta se valida y se "tokeniza" en el celular y nunca llega al servidor de CletaEats.
 * Al servidor solo viajan el token, la marca y los últimos 4 dígitos.
 */
object CardGateway {

    enum class Brand(val apiName: String, val label: String, val length: Int, val cvcLength: Int) {
        VISA("visa", "Visa", 16, 3),
        MASTERCARD("mastercard", "Mastercard", 16, 3),
        AMEX("amex", "American Express", 15, 4)
    }

    data class CardInput(val number: String, val expiry: String, val cvc: String, val name: String)

    data class Token(val token: String, val brand: Brand, val last4: String)

    class DeclinedException(message: String) : Exception(message)

    /** Tarjeta de prueba (como las de Stripe): pasa siempre. Terminada en 0002 simula un rechazo del banco. */
    const val DEMO_CARD = "4242 4242 4242 4242"

    fun digits(value: String): String = value.filter { it.isDigit() }

    fun detectBrand(digits: String): Brand? = when {
        digits.startsWith("4") -> Brand.VISA
        Regex("^(5[1-5]|2(2[2-9]|[3-6]\\d|7[01]|720))").containsMatchIn(digits) -> Brand.MASTERCARD
        Regex("^3[47]").containsMatchIn(digits) -> Brand.AMEX
        else -> null
    }

    /** 4242 4242 4242 4242, o 3782 822463 10005 para American Express. No deja escribir de más. */
    fun formatNumber(value: String): String {
        val raw = digits(value)
        val brand = detectBrand(raw)
        val number = raw.take(brand?.length ?: 16)
        return if (brand == Brand.AMEX) {
            listOf(number.take(4), number.drop(4).take(6), number.drop(10)).filter { it.isNotEmpty() }.joinToString(" ")
        } else {
            number.chunked(4).joinToString(" ")
        }
    }

    /** Largo del código de seguridad según la marca: 4 en American Express, 3 en las demás (4 mientras no se sepa). */
    fun cvcLength(number: String): Int = detectBrand(digits(number))?.cvcLength ?: 4

    fun formatExpiry(value: String): String {
        val raw = digits(value).take(4)
        return if (raw.length > 2) "${raw.take(2)}/${raw.drop(2)}" else raw
    }

    // Algoritmo de Luhn: detecta errores de digitación
    fun passesLuhn(digits: String): Boolean {
        if (digits.isEmpty()) return false
        var sum = 0
        digits.reversed().forEachIndexed { index, char ->
            var digit = char - '0'
            if (index % 2 == 1) {
                digit *= 2
                if (digit > 9) digit -= 9
            }
            sum += digit
        }
        return sum % 10 == 0
    }

    /** Errores por campo ("number", "expiry", "cvc", "name"); vacío si la tarjeta es válida. */
    fun validate(card: CardInput, today: Calendar = Calendar.getInstance()): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        val number = digits(card.number)
        val brand = detectBrand(number)
        when {
            brand == null -> errors["number"] = "Aceptamos Visa, Mastercard y American Express"
            number.length != brand.length || !passesLuhn(number) -> errors["number"] = "Revisá el número de la tarjeta"
        }

        val parts = card.expiry.split("/")
        val month = parts.getOrNull(0)?.toIntOrNull()
        val year = parts.getOrNull(1)?.toIntOrNull()
        if (month == null || year == null || parts[1].length != 2) {
            errors["expiry"] = "Usá el formato MM/AA"
        } else if (month !in 1..12) {
            errors["expiry"] = "El mes tiene que estar entre 01 y 12"
        } else {
            val currentYear = today.get(Calendar.YEAR) % 100
            val currentMonth = today.get(Calendar.MONTH) + 1
            if (year < currentYear || (year == currentYear && month < currentMonth)) errors["expiry"] = "La tarjeta está vencida"
        }

        val cvcLength = brand?.cvcLength ?: 3
        if (card.cvc.length != cvcLength || card.cvc.any { !it.isDigit() }) errors["cvc"] = "Revisá el código de seguridad"
        if (card.name.trim().length < 3) errors["name"] = "Escribí el nombre como aparece en la tarjeta"
        return errors
    }

    private val random = SecureRandom()
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

    /** "Envía" la tarjeta a la pasarela y recibe un token de un solo uso. */
    suspend fun tokenize(card: CardInput): Token {
        delay(700) // lo que tarda una pasarela real
        val number = digits(card.number)
        if (number.endsWith("0002")) throw DeclinedException("El banco rechazó la tarjeta. Probá con otra.")
        val brand = detectBrand(number) ?: throw DeclinedException("Aceptamos Visa, Mastercard y American Express")
        val id = (1..24).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
        return Token("tok_$id", brand, number.takeLast(4))
    }
}
