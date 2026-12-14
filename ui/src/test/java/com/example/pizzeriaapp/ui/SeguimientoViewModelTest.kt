package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FichaRepartidor
import com.example.pizzeriaapp.ui.reparto.SeguimientoViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SeguimientoViewModelTest : PruebaViewModel() {

    private val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123")
    private val pedidos = PedidoRepositorioFalso()
    private val repartidores = RepartidorRepositorioFalso(listOf(FichaRepartidor(2, "Camila", "+56922222222", 0.8, true, null)))

    @Test
    fun `solo lista los pedidos en camino y registra su entrega`() = runTest(despachador) {
        val viewModel = SeguimientoViewModel(repartidores, pedidos, tiempoMinimoProgresoMs = 0)
        pedidos.realizarPedido(ana, DatosIniciales.productos.first())
        pedidos.realizarPedido(ana, DatosIniciales.productos.first())
        pedidos.actualizarEstado(2)
        pedidos.actualizarEstado(2) // el #2 va en camino; el #1 sigue en preparación
        advanceUntilIdle()

        assertEquals(1, repartidores.cargas)
        assertEquals(listOf("Camila"), viewModel.repartidores.value!!.map { it.nombre })
        assertEquals(listOf(2), viewModel.enCamino.value!!.map { it.id })

        viewModel.entregar(2)
        advanceUntilIdle()

        assertTrue(viewModel.enCamino.value!!.isEmpty())
        assertEquals("Pedido #2 entregado a Ana Pérez; Camila quedó disponible", viewModel.aviso.value?.texto)
    }
}
