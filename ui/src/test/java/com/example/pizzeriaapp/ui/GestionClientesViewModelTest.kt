package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FiltroClientes
import com.example.pizzeriaapp.modelo.FiltroEstado
import com.example.pizzeriaapp.modelo.FiltroPedidos
import com.example.pizzeriaapp.modelo.OrdenClientes
import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.pedidos.PedidosViewModel
import com.example.pizzeriaapp.ui.registro.FormularioCliente
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Editar, eliminar, buscar y ordenar clientes; filtrar pedidos. */
@OptIn(ExperimentalCoroutinesApi::class)
class GestionClientesViewModelTest : PruebaViewModel() {

    private val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123")
    private val luis = Cliente(2, "Luis Soto", "luis@duoc.cl", "hash", "+56 9 8765-4321", "Los Aromos 45")
    private val clientes = ClienteRepositorioFalso(listOf(luis, ana))

    private fun crear() = RegistroViewModel(clientes, PedidoRepositorioFalso(), ProductoRepositorioFalso(), tiempoMinimoProgresoMs = 0)

    @Test
    fun `editar carga el formulario y guardar actualiza al cliente`() = runTest(despachador) {
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.editarCliente(viewModel.fichasVisibles.value!!.first { it.id == 1 })
        assertEquals(1, viewModel.idEditando.value)
        assertEquals("Av. Siempre Viva 123", viewModel.formulario.value!!.direccion)

        viewModel.actualizarFormulario(viewModel.formulario.value!!.copy(direccion = "Los Olmos 9", preferencias = "sin cebolla"))
        viewModel.guardarCliente()
        advanceUntilIdle()

        assertNull(viewModel.idEditando.value)
        assertEquals(FormularioCliente(), viewModel.formulario.value)
        assertEquals("Los Olmos 9", viewModel.fichasVisibles.value!!.first { it.id == 1 }.direccion)
        assertEquals(Aviso("Datos de Ana Pérez actualizados"), viewModel.aviso.value)
    }

    @Test
    fun `eliminar quita al cliente y si tiene pedidos en curso avisa el error`() = runTest(despachador) {
        val viewModel = crear()
        advanceUntilIdle()
        clientes.conPedidosEnCurso = setOf(2)

        viewModel.eliminarCliente(2)
        advanceUntilIdle()
        assertEquals(Aviso("No se puede eliminar a Luis Soto: tiene 1 pedido en curso", esError = true), viewModel.aviso.value)

        viewModel.eliminarCliente(1)
        advanceUntilIdle()
        assertEquals(listOf("Luis Soto"), viewModel.fichasVisibles.value!!.map { it.nombre })
        assertEquals(Aviso("Cliente Ana Pérez eliminado"), viewModel.aviso.value)
    }

    @Test
    fun `busca y ordena la lista de clientes`() = runTest(despachador) {
        val viewModel = crear()
        advanceUntilIdle()

        assertEquals(listOf("Ana Pérez", "Luis Soto"), viewModel.fichasVisibles.value!!.map { it.nombre })
        viewModel.actualizarFiltroClientes(FiltroClientes(orden = OrdenClientes.RECIENTES))
        advanceUntilIdle()
        assertEquals(listOf("Luis Soto", "Ana Pérez"), viewModel.fichasVisibles.value!!.map { it.nombre })
        viewModel.actualizarFiltroClientes(FiltroClientes(texto = "aromos"))
        advanceUntilIdle()
        assertEquals(listOf("Luis Soto"), viewModel.fichasVisibles.value!!.map { it.nombre })
    }

    @Test
    fun `los pedidos se filtran por estado y los mas recientes van primero`() = runTest(despachador) {
        val repositorio = PedidoRepositorioFalso()
        val viewModel = PedidosViewModel(repositorio, tiempoMinimoProgresoMs = 0)
        advanceUntilIdle()
        repeat(3) { repositorio.realizarPedido(ana, DatosIniciales.productos.first()) }
        repositorio.actualizarEstado(2)
        advanceUntilIdle()

        assertEquals(3, viewModel.pedidosVisibles.value!!.size)
        viewModel.actualizarFiltro(FiltroPedidos(estado = FiltroEstado.LISTO))
        advanceUntilIdle()
        assertEquals(listOf(2), viewModel.pedidosVisibles.value!!.map { it.id })

        viewModel.mostrarPedido(3) // por ejemplo, desde una notificación: se quita el filtro para que se vea
        advanceUntilIdle()
        assertEquals(FiltroEstado.TODOS, viewModel.filtro.value!!.estado)
        assertTrue(viewModel.pedidosVisibles.value!!.any { it.id == 3 })
    }
}
