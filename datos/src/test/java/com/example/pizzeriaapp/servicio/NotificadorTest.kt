package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Pizza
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
