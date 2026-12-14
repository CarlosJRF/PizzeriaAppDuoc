package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.pedidos.PedidosViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PedidosViewModelTest : PruebaViewModel() {

    private val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123")
    private val repositorio = PedidoRepositorioFalso()

    private suspend fun TestScope.conUnPedido(): PedidosViewModel {
        val viewModel = PedidosViewModel(repositorio, tiempoMinimoProgresoMs = 0)
        advanceUntilIdle()
        repositorio.realizarPedido(ana, DatosIniciales.productos.first())
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `muestra los pedidos del repositorio`() = runTest(despachador) {
        val viewModel = conUnPedido()

        assertEquals(1, repositorio.cargas)
        assertEquals(listOf("Ana Pérez"), viewModel.pedidos.value!!.map { it.cliente.nombre })
    }

    @Test
    fun `actualizar avanza el estado, lo destaca y avisa`() = runTest(despachador) {
        val viewModel = conUnPedido()

        viewModel.actualizar(1)
        advanceUntilIdle()
        assertEquals("Listo", viewModel.pedidos.value!!.single().estadoVisible)
        assertEquals(1, viewModel.destacado.value)
        assertEquals(Aviso("Pedido #1 de Ana Pérez: listo"), viewModel.aviso.value)

        viewModel.actualizar(1)
        advanceUntilIdle()
        assertEquals(Aviso("Pedido #1 de Ana Pérez: en camino con Camila"), viewModel.aviso.value)
    }

    @Test
    fun `cancelar quita el pedido y un pedido que ya salio no se cancela`() = runTest(despachador) {
        val viewModel = conUnPedido()

        viewModel.cancelar(1)
        advanceUntilIdle()
        assertTrue(viewModel.pedidos.value!!.isEmpty())
        assertEquals(Aviso("Pedido #1 cancelado; sus ingredientes volvieron al inventario"), viewModel.aviso.value)

        viewModel.cancelar(1)
        advanceUntilIdle()
        assertTrue(viewModel.aviso.value!!.esError)
    }

    @Test
    fun `mostrar un pedido desde un enlace lo destaca o avisa que no existe`() = runTest(despachador) {
        val viewModel = conUnPedido()

        viewModel.mostrarPedido(1)
        advanceUntilIdle()
        assertEquals(1, viewModel.destacado.value)
        assertEquals(Aviso("Pedido #1 de Ana Pérez: en preparación"), viewModel.aviso.value)

        viewModel.mostrarPedido(99)
        advanceUntilIdle()
        assertNull(viewModel.destacado.value)
        assertEquals(Aviso("No se encontró el pedido #99", esError = true), viewModel.aviso.value)
    }
}
