package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Bebida
import com.example.pizzeriaapp.modelo.Pizza
import com.example.pizzeriaapp.modelo.Tamano
import com.example.pizzeriaapp.modelo.Cliente
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ReporteDiarioTest {
    private val ana = Cliente(1, "Ana", "ana@duoc.cl", "hash", "912345678", "Av. Siempre Viva 123")
    private val luis = Cliente(2, "Luis", "luis@duoc.cl", "hash", "987654321", "Los Aromos 45")
    private val margarita = Pizza(1, "Margarita", 9990, Tamano.MEDIANA)
    private val bebida = Bebida(2, "Agua", 1290)

    private fun pedido(id: Int, usuario: Cliente, estado: EstadoPedido): Pedido =
        Pedido(id, usuario, LocalDateTime.of(2026, 10, 15, 12, 0)).apply {
            agregar(margarita, 1)
            agregar(bebida, 1)
            val camino: List<EstadoPedido> = EstadoPedido.entries.takeWhile { it != estado } + estado
            camino.forEach { cambiarEstado(it) }
        }

    private val pedidos: Array<Pedido> = arrayOf(
        pedido(1, ana, EstadoPedido.EN_PREPARACION),
        pedido(2, luis, EstadoPedido.LISTO),
        pedido(3, ana, EstadoPedido.EN_CAMINO),
    )

    @Test
    fun `agrupa completados y pendientes`() {
        assertEquals(listOf(2, 3), ReporteDiario.completados(pedidos).map { it.id })
        assertEquals(listOf(1), ReporteDiario.pendientes(pedidos).map { it.id })
    }

    @Test
    fun `el reporte incluye cliente, pizzas, total y estado de cada pedido`() {
        val reporte = ReporteDiario.generar(pedidos, LocalDate.of(2026, 11, 2))

        assertContains(reporte, "Reporte del día 02-11-2026: 3 pedido(s)")
        assertContains(reporte, "#2  Cliente: Luis")
        assertContains(reporte, "Pizzas: 1 x Margarita Mediana")
        assertContains(reporte, "Total: $13.423  Estado: Listo")
        assertContains(reporte, "Completados (2): #2, #3")
        assertContains(reporte, "Pendientes (1): #1")
    }
}
