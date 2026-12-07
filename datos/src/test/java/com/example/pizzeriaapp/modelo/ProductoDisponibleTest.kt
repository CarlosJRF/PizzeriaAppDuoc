package com.example.pizzeriaapp.modelo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProductoDisponibleTest {
    private val agua = Bebida(1, "Agua", 1290)

    @Test
    fun `el texto de disponibilidad depende de las unidades`() {
        assertEquals("AGOTADO", ProductoDisponible(agua, 0).disponibilidad)
        assertEquals("¡Quedan 5!", ProductoDisponible(agua, ProductoDisponible.UMBRAL_STOCK_BAJO).disponibilidad)
        assertEquals("stock: 6", ProductoDisponible(agua, 6).disponibilidad)
    }

    @Test
    fun `solo esta agotado sin unidades`() {
        assertTrue(ProductoDisponible(agua, 0).agotado)
        assertFalse(ProductoDisponible(agua, 1).agotado)
    }

    @Test
    fun `no acepta unidades negativas`() {
        assertFailsWith<IllegalArgumentException> { ProductoDisponible(agua, -1) }
    }
}
