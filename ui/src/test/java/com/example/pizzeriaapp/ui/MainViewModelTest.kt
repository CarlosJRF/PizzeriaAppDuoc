package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import com.example.pizzeriaapp.ui.inicio.MainViewModel
import com.example.pizzeriaapp.ui.inicio.ResumenSistema
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest : PruebaViewModel() {

    private val clientes = ClienteRepositorioFalso()
    private val pedidos = PedidoRepositorioFalso()

    private fun crear(promocion: Boolean = false) = MainViewModel(clientes, pedidos, ProductoRepositorioFalso(promocion = promocion))

    private fun cliente(id: Int, nombre: String) = Cliente(id, nombre, "c$id@duoc.cl", "hash", "+56 9 1234-5678", "Calle $id")

    @Test
    fun `muestra Cargando datos y luego el resumen`() = runTest(despachador) {
        val viewModel = crear()

        assertEquals(ViewModelConProgreso.MENSAJE_CARGANDO, viewModel.progreso.value)
        assertNull(viewModel.resumen.value, "sin datos todavía")

        advanceUntilIdle()

        assertNull(viewModel.progreso.value)
        assertEquals(ResumenSistema(totalClientes = 0, totalPedidos = 0, ultimoCliente = null), viewModel.resumen.value)
        assertEquals(1, clientes.cargas)
        assertEquals(1, pedidos.cargas)
    }

    @Test
    fun `el resumen refleja los cambios de los repositorios`() = runTest(despachador) {
        val viewModel = crear()
        advanceUntilIdle()

        val ana = cliente(1, "Ana Pérez")
        clientes.clientes.value = listOf(ana, cliente(2, "Luis Soto"))
        pedidos.realizarPedido(ana, DatosIniciales.productos.first(), 1)
        advanceUntilIdle()

        assertEquals(ResumenSistema(totalClientes = 2, totalPedidos = 1, ultimoCliente = "Luis Soto"), viewModel.resumen.value)
    }

    @Test
    fun `generar resumen muestra el mensaje con los totales`() = runTest(despachador) {
        clientes.clientes.value = listOf(cliente(1, "Ana Pérez"))
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.generarResumen()
        runCurrent()
        assertEquals(MainViewModel.MENSAJE_RESUMEN, viewModel.progreso.value)
        advanceUntilIdle()

        assertNull(viewModel.progreso.value)
        assertEquals("Clientes registrados: 1 · Pedidos realizados: 0 · Último cliente: Ana Pérez", viewModel.aviso.value?.texto)
        viewModel.avisoMostrado()
        assertNull(viewModel.aviso.value)
    }

    @Test
    fun `la promocion viene del repositorio de productos`() = runTest(despachador) {
        assertTrue(crear(promocion = true).promocionVigente)
    }
}
