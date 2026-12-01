package com.example.pizzeriaapp.ui

import androidx.arch.core.executor.ArchTaskExecutor
import androidx.arch.core.executor.TaskExecutor
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.repositorio.DatosIniciales
import com.example.pizzeriaapp.servicio.Pizzeria
import com.example.pizzeriaapp.servicio.ResumenSistema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pruebas del ViewModel en la JVM (sin emulador). LiveData exige el hilo principal de Android, así que
 * se reemplaza su ejecutor por uno inmediato (lo mismo que hace InstantTaskExecutorRule, sin agregar
 * la dependencia core-testing) y Dispatchers.Main por un despachador de prueba con tiempo virtual.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PizzeriaViewModelTest {

    private val despachador = StandardTestDispatcher()

    @BeforeTest
    fun preparar() {
        ArchTaskExecutor.getInstance().setDelegate(object : TaskExecutor() {
            override fun executeOnDiskIO(runnable: Runnable) = runnable.run()
            override fun postToMainThread(runnable: Runnable) = runnable.run()
            override fun isMainThread(): Boolean = true
        })
        Dispatchers.setMain(despachador)
    }

    @AfterTest
    fun limpiar() {
        Dispatchers.resetMain()
        ArchTaskExecutor.getInstance().setDelegate(null)
    }

    /** ViewModel cuya pizzería se crea en el despachador de prueba, ya cargado. */
    private fun TestScope.viewModelCargado(): PizzeriaViewModel {
        val viewModel = PizzeriaViewModel(crearPizzeria = { Pizzeria(despachador = despachador) })
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.registrarAna(viewModel: PizzeriaViewModel) {
        viewModel.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")
        advanceUntilIdle()
    }

    @Test
    fun `muestra Cargando datos mientras carga y luego el resumen`() = runTest(despachador) {
        val viewModel = PizzeriaViewModel(crearPizzeria = { Pizzeria(despachador = despachador) })

        assertEquals(PizzeriaViewModel.MENSAJE_CARGANDO, viewModel.progreso.value)
        assertNull(viewModel.resumen.value)

        advanceUntilIdle()

        assertNull(viewModel.progreso.value)
        assertEquals(ResumenSistema(totalClientes = 0, totalPedidos = 0, ultimoCliente = null), viewModel.resumen.value)
        assertEquals(DatosIniciales.productos.size, viewModel.catalogo.value?.size)
    }

    @Test
    fun `el progreso dura al menos el tiempo minimo para no parpadear`() = runTest(despachador) {
        val viewModel = viewModelCargado()

        viewModel.generarResumen()
        runCurrent()
        assertEquals(PizzeriaViewModel.MENSAJE_RESUMEN, viewModel.progreso.value)

        advanceUntilIdle()
        assertNull(viewModel.progreso.value)
    }

    @Test
    fun `generar resumen muestra el mensaje con los totales`() = runTest(despachador) {
        val viewModel = viewModelCargado()
        registrarAna(viewModel)
        viewModel.avisoMostrado()

        viewModel.generarResumen()
        advanceUntilIdle()

        assertEquals("Clientes registrados: 1 · Pedidos realizados: 0 · Último cliente: Ana Pérez", viewModel.aviso.value?.texto)
    }

    @Test
    fun `registrar un cliente actualiza el resumen y el listado`() = runTest(despachador) {
        val viewModel = viewModelCargado()
        var formularioLimpio = false

        viewModel.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123") {
            formularioLimpio = true
        }
        assertEquals(PizzeriaViewModel.MENSAJE_REGISTRANDO, viewModel.progreso.value)
        advanceUntilIdle()

        assertTrue(formularioLimpio)
        assertEquals(listOf("Ana Pérez"), viewModel.clientes.value?.map { it.nombre })
        assertEquals(ResumenSistema(totalClientes = 1, totalPedidos = 0, ultimoCliente = "Ana Pérez"), viewModel.resumen.value)
        assertEquals("Cliente Ana Pérez registrado", viewModel.aviso.value?.texto)
    }

    @Test
    fun `un registro invalido muestra un aviso de error`() = runTest(despachador) {
        val viewModel = viewModelCargado()

        viewModel.registrarCliente("", "ana@duoc.cl", "secreta1", "912345678", "Calle 1")
        advanceUntilIdle()

        val aviso: Aviso? = viewModel.aviso.value
        assertNotNull(aviso)
        assertTrue(aviso.esError)
        assertEquals(0, viewModel.resumen.value?.totalClientes)
    }

    @Test
    fun `pedir registra el pedido y actualiza el resumen`() = runTest(despachador) {
        val viewModel = viewModelCargado()
        registrarAna(viewModel)
        val ana: Cliente = viewModel.clientes.value!!.single()

        viewModel.pedir(ana, DatosIniciales.productos.first())
        assertEquals(PizzeriaViewModel.MENSAJE_PEDIDO, viewModel.progreso.value)
        advanceUntilIdle()

        assertEquals(1, viewModel.pedidos.value?.size)
        assertEquals(1, viewModel.resumen.value?.totalPedidos)
        assertFalse(viewModel.aviso.value!!.esError)
    }

    @Test
    fun `pedir sin cliente muestra un error`() = runTest(despachador) {
        val viewModel = viewModelCargado()

        viewModel.pedir(null, DatosIniciales.productos.first())
        advanceUntilIdle()

        assertEquals(Aviso("Elige un cliente antes de hacer un pedido", esError = true), viewModel.aviso.value)
        assertEquals(0, viewModel.resumen.value?.totalPedidos)
    }

    @Test
    fun `no inicia otra operacion mientras hay una en curso`() = runTest(despachador) {
        val viewModel = viewModelCargado()

        viewModel.generarResumen()
        viewModel.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")
        advanceUntilIdle()

        assertEquals(0, viewModel.resumen.value?.totalClientes)
    }

    @Test
    fun `el menu navega entre pantallas y volver regresa al inicio`() = runTest(despachador) {
        val viewModel = viewModelCargado()
        assertEquals(Pantalla.INICIO, viewModel.pantalla.value)

        viewModel.navegarA(Pantalla.PEDIDOS)
        assertEquals(Pantalla.PEDIDOS, viewModel.pantalla.value)

        assertTrue(viewModel.volver())
        assertEquals(Pantalla.INICIO, viewModel.pantalla.value)
        assertFalse(viewModel.volver())
    }
}
