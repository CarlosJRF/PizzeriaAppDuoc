package com.example.pizzeriaapp.modelo

import com.example.pizzeriaapp.fuente.DatosIniciales
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FichaPedidoTest {

    private val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123")
    private val camila = Repartidor(2, "Camila Rojas", "+56922222222", "camila@duocpizza.cl", 0.8)

    private fun confirmado(): Pedido = Pedido(7, ana).apply {
        agregar(Pizza(1, "Margarita", 5990), 2)
        agregar(Bebida(13, "Coca-Cola 1.5L", 2490), 1)
        cambiarEstado(EstadoPedido.EN_PREPARACION)
    }

    @Test
    fun `resume el pedido y ofrece el siguiente paso de cada etapa`() {
        val pedido = confirmado()
        val enPreparacion = FichaPedido.de(pedido)
        assertEquals("2 x Margarita, 1 x Coca-Cola 1.5L", enPreparacion.detalle)
        assertEquals(3, enPreparacion.unidades)
        assertEquals("Marcar listo", enPreparacion.siguientePaso)
        assertTrue(enPreparacion.cancelable)
        assertTrue("Pedido #7" in enPreparacion.comprobante)

        pedido.cambiarEstado(EstadoPedido.LISTO)
        val listo = FichaPedido.de(pedido)
        assertEquals("Enviar a reparto", listo.siguientePaso)
        assertFalse(listo.cancelable)
        assertNotEquals(enPreparacion, listo, "un cambio de estado produce una ficha distinta")

        camila.tomarPedido(pedido)
        val enCamino = FichaPedido.de(pedido)
        assertTrue(enCamino.enCamino)
        assertEquals("Camila Rojas", enCamino.repartidor)
        assertEquals("Marcar entregado", enCamino.siguientePaso)

        camila.entregarPedido(pedido)
        val entregado = FichaPedido.de(pedido)
        assertEquals("Entregado", entregado.estadoVisible)
        assertFalse(entregado.enCamino)
        assertNull(entregado.siguientePaso)
    }

    @Test
    fun `un carrito no tiene ficha`() {
        assertFailsWith<IllegalArgumentException> { FichaPedido.de(Pedido(1, ana)) }
    }

    @Test
    fun `la ficha del repartidor muestra el pedido que lleva`() {
        val pedido = confirmado().apply { cambiarEstado(EstadoPedido.LISTO) }
        camila.tomarPedido(pedido)

        val ficha = FichaRepartidor.de(camila, listOf(FichaPedido.de(pedido)))

        assertEquals("En reparto: pedido #7 para Ana Pérez", ficha.estadoVisible)
        assertEquals("Disponible", FichaRepartidor.de(DatosIniciales.repartidores.first(), emptyList()).estadoVisible)
    }
}
