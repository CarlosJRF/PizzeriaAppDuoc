package com.example.pizzeriaapp.modelo

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FiltrosTest {
    private val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123")
    private val luis = Cliente(2, "Luis Soto", "luis@duoc.cl", "hash", "+56 9 8765-4321", "Los Aromos 45")
    private val hoy: LocalDateTime = LocalDateTime.of(2026, 12, 19, 20, 0)

    private fun ficha(id: Int, cliente: Cliente, estado: EstadoPedido, total: Int, entregado: Boolean = false, detalle: String = "1 x Margarita") =
        FichaPedido(id, cliente, hoy.plusMinutes(id.toLong()), detalle, 1, total, estado, null, entregado, null, "")

    private val pedidos = listOf(
        ficha(1, ana, EstadoPedido.EN_CAMINO, 9000, entregado = true),
        ficha(2, luis, EstadoPedido.EN_PREPARACION, 15000, detalle = "1 x Hawaiana"),
        ficha(3, ana, EstadoPedido.LISTO, 7000),
        ficha(4, luis, EstadoPedido.EN_CAMINO, 12000),
    )

    @Test
    fun `filtra por estado`() {
        assertEquals(listOf(2), FiltroPedidos(estado = FiltroEstado.EN_PREPARACION).aplicar(pedidos).map { it.id })
        assertEquals(listOf(3), FiltroPedidos(estado = FiltroEstado.LISTO).aplicar(pedidos).map { it.id })
        assertEquals(listOf(4), FiltroPedidos(estado = FiltroEstado.EN_CAMINO).aplicar(pedidos).map { it.id }, "el entregado no va en camino")
        assertEquals(listOf(1), FiltroPedidos(estado = FiltroEstado.ENTREGADO).aplicar(pedidos).map { it.id })
    }

    @Test
    fun `busca por cliente, numero o producto y ordena`() {
        assertEquals(listOf(3, 1), FiltroPedidos(texto = "pérez").aplicar(pedidos).map { it.id })
        assertEquals(listOf(4), FiltroPedidos(texto = "#4").aplicar(pedidos).map { it.id })
        assertEquals(listOf(2), FiltroPedidos(texto = "hawaiana").aplicar(pedidos).map { it.id })
        assertEquals(listOf(1, 2, 3, 4), FiltroPedidos(orden = OrdenPedidos.MAS_ANTIGUOS).aplicar(pedidos).map { it.id })
        assertEquals(listOf(2, 4, 1, 3), FiltroPedidos(orden = OrdenPedidos.MAYOR_TOTAL).aplicar(pedidos).map { it.id })
        assertTrue(FiltroPedidos(texto = "x").activo)
        assertFalse(FiltroPedidos(orden = OrdenPedidos.MAYOR_TOTAL).activo)
    }

    @Test
    fun `filtra y ordena clientes`() {
        val carla = Cliente(3, "carla Díaz", "carla@duoc.cl", "hash", "+56 9 5555-5555", "Pasaje Uno 1")
        val fichas = listOf(FichaCliente.de(luis, pedidos), FichaCliente.de(ana, pedidos), FichaCliente.de(carla, pedidos))

        assertEquals(listOf("Ana Pérez", "carla Díaz", "Luis Soto"), FiltroClientes().aplicar(fichas).map { it.nombre })
        assertEquals(listOf(3, 2, 1), FiltroClientes(orden = OrdenClientes.RECIENTES).aplicar(fichas).map { it.id })
        assertEquals(listOf(1, 2, 3), FiltroClientes(orden = OrdenClientes.MAS_PEDIDOS).aplicar(fichas).map { it.id })
        assertEquals(listOf("Luis Soto"), FiltroClientes(texto = "aromos").aplicar(fichas).map { it.nombre })
        assertEquals(listOf("carla Díaz"), FiltroClientes(texto = "5555").aplicar(fichas).map { it.nombre })
    }
}
