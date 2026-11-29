package com.cletaeats.app.core.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CardGatewayTest {

    private val today: Calendar = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 28) }
    private val valid = CardGateway.CardInput("4242 4242 4242 4242", "12/30", "123", "Cliente Demo")

    @Test
    fun `la tarjeta de prueba es válida`() {
        assertTrue(CardGateway.validate(valid, today).isEmpty())
    }

    @Test
    fun `detecta la marca y limita el largo según la marca`() {
        assertEquals(CardGateway.Brand.VISA, CardGateway.detectBrand("4242"))
        assertEquals(CardGateway.Brand.MASTERCARD, CardGateway.detectBrand("5555"))
        assertEquals(CardGateway.Brand.AMEX, CardGateway.detectBrand("3782"))
        assertEquals("4242 4242 4242 4242", CardGateway.formatNumber("4242424242424242999"))
        assertEquals("3782 822463 10005", CardGateway.formatNumber("37828224631000599"))
    }

    @Test
    fun `rechaza números mal digitados, vencidas y códigos incompletos`() {
        assertFalse(CardGateway.passesLuhn("4242424242424241"))
        val errors = CardGateway.validate(valid.copy(number = "4242 4242 4242 4241", expiry = "10/26", cvc = "12"), today)
        assertEquals(setOf("number", "expiry", "cvc"), errors.keys)
    }

    @Test
    fun `American Express pide 15 dígitos y código de 4`() {
        val amex = valid.copy(number = "3782 822463 10005", cvc = "1234")
        assertTrue(CardGateway.validate(amex, today).isEmpty())
        assertEquals(setOf("cvc"), CardGateway.validate(amex.copy(cvc = "123"), today).keys)
    }
}
