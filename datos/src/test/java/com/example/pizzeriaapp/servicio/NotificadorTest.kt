package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Pizza
import com.example.pizzeriaapp.modelo.Repartidor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificadorTest {
    private fun pedidoDe(email: String): Pedido =
        Pedido(4, Cliente(1, "Ana", email, "hash", "912345678", "Av. Siempre Viva 123")).apply {
            agregar(Pizza(1, "Margarita", 9990), 1)
            cambiarEstado(EstadoPedido.EN_PREPARACION)
        }

    @Test
    fun `notifica al cliente con email valido`() {
        assertEquals("✉ Notificación a ana@duoc.cl: tu pedido #4 está en preparación", Notificador.notificar(pedidoDe("ana@duoc.cl")))
    }

    @Test
    fun `no notifica si el cliente quedo con el email predeterminado`() {
        assertNull(Notificador.notificar(pedidoDe(ContactoPredeterminado.EMAIL)))
    }
}

class NotificadorSeguimientoTest {
    private val ana = Cliente(1, "Ana", "ana@duoc.cl", "hash", "912345678", "Av. Siempre Viva 123")
    private val camila = Repartidor(2, "Camila Rojas", "+56922222222", "camila@duocpizza.cl", 0.8)
    private val pedido: Pedido = Pedido(4, ana).apply {
        agregar(Pizza(1, "Margarita", 9990), 1)
        cambiarEstado(EstadoPedido.EN_PREPARACION)
    }

    @Test
    fun `solo avisa cuando el pedido va en camino o llega`() {
        assertNull(Notificador.mensajeSeguimiento(FichaPedido.de(pedido)))

        pedido.cambiarEstado(EstadoPedido.LISTO)
        camila.tomarPedido(pedido)
        val enCamino = FichaPedido.de(pedido)
        assertEquals("Tu pedido #4 va en camino", Notificador.tituloSeguimiento(enCamino))
        assertEquals("Hola Ana, Camila Rojas lleva tu pedido (1 x Margarita) a Av. Siempre Viva 123.", Notificador.mensajeSeguimiento(enCamino))

        camila.entregarPedido(pedido)
        val entregado = FichaPedido.de(pedido)
        assertEquals("¡Tu pedido #4 llegó!", Notificador.tituloSeguimiento(entregado))
        assertEquals("Hola Ana, Camila Rojas entregó tu pedido (1 x Margarita). ¡Buen provecho!", Notificador.mensajeSeguimiento(entregado))
    }
}

class NotificadorPromocionTest {
    private val catalogo = com.example.pizzeriaapp.fuente.DatosIniciales.productos

    @Test
    fun `en temporada avisa la promocion y fuera de ella el combo que mas ahorra`() {
        val enNoviembre = Notificador.promocion(java.time.LocalDate.of(2026, 11, 10), catalogo)!!
        kotlin.test.assertTrue(enNoviembre.startsWith("Promoción Noviembre Pizzero"))

        // Combo Familiar: 14.990 + 2.490 + 3.490 = 20.970 por separado, el combo cuesta 18.990
        val enDiciembre = Notificador.promocion(java.time.LocalDate.of(2026, 12, 19), catalogo)!!
        kotlin.test.assertTrue(enDiciembre.startsWith("Oferta especial: Combo Familiar a \$18.990 (ahorras \$1.980)"), enDiciembre)
        kotlin.test.assertNull(Notificador.promocion(java.time.LocalDate.of(2026, 12, 19), emptyList()))
    }
}
