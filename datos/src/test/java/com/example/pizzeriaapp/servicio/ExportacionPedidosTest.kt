package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Pizza
import kotlin.test.Test
import kotlin.test.assertEquals

class ExportacionPedidosTest {

    private val pedido: FichaPedido = FichaPedido.de(
        Pedido(3, Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123, Depto 4")).apply {
            agregar(Pizza(1, "Margarita", 5990), 1)
            cambiarEstado(EstadoPedido.EN_PREPARACION)
        },
    )

    @Test
    fun `la fila sigue el orden de las columnas`() {
        val fila: List<Any?> = ExportacionPedidos.fila(pedido)

        assertEquals(ExportacionPedidos.COLUMNAS.size, fila.size)
        assertEquals(3, fila[ExportacionPedidos.COLUMNAS.indexOf(ExportacionPedidos.ID)])
        assertEquals("Ana Pérez", fila[ExportacionPedidos.COLUMNAS.indexOf(ExportacionPedidos.CLIENTE)])
        assertEquals("En preparación", fila[ExportacionPedidos.COLUMNAS.indexOf(ExportacionPedidos.ESTADO)])
        assertEquals(null, fila[ExportacionPedidos.COLUMNAS.indexOf(ExportacionPedidos.REPARTIDOR)])
    }

    @Test
    fun `el csv escapa comas y comillas`() {
        val csv: String = ExportacionPedidos.csv(listOf("a", "b", "c"), listOf(listOf(1, "x, y", "dijo \"hola\""), listOf(2, null, "z")))

        assertEquals("a,b,c\n1,\"x, y\",\"dijo \"\"hola\"\"\"\n2,,z", csv)
    }
}
