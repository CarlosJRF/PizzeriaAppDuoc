package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.registro.FormularioCliente
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest : PruebaViewModel() {

    private val margarita: Producto = DatosIniciales.productos.first()
    private val clientes = ClienteRepositorioFalso()
    private val pedidos = PedidoRepositorioFalso()
    private val productos = ProductoRepositorioFalso(listOf(ProductoDisponible(margarita, unidades = 10)))

    private val formularioAna = FormularioCliente("Ana Pérez", "ana@duoc.cl", "+56 9 1234-5678", "Av. Siempre Viva 123", "secreta1")

    private fun TestScope.cargado(): RegistroViewModel {
        val viewModel = RegistroViewModel(clientes, pedidos, productos)
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.registrar(viewModel: RegistroViewModel, formulario: FormularioCliente) {
        viewModel.actualizarFormulario(formulario)
        viewModel.registrarCliente()
        advanceUntilIdle()
    }

    @Test
    fun `al crearse carga los tres repositorios y expone el catalogo`() = runTest(despachador) {
        val viewModel = cargado()

        assertEquals(listOf(1, 1, 1), listOf(clientes.cargas, pedidos.cargas, productos.cargas))
        assertEquals(productos.catalogo.value, viewModel.catalogo.value)
        assertNull(viewModel.clienteSeleccionado.value, "sin clientes no hay a quién pedir")
    }

    @Test
    fun `el formulario guarda lo que escribe el usuario`() = runTest(despachador) {
        val viewModel = cargado()

        viewModel.actualizarFormulario(FormularioCliente(nombre = "Ana"))

        assertEquals("Ana", viewModel.formulario.value?.nombre)
    }

    @Test
    fun `registrar agrega el cliente, limpia el formulario y avisa`() = runTest(despachador) {
        val viewModel = cargado()

        viewModel.actualizarFormulario(formularioAna)
        viewModel.registrarCliente()
        assertEquals(RegistroViewModel.MENSAJE_REGISTRANDO, viewModel.progreso.value)
        advanceUntilIdle()

        assertEquals(listOf("Ana Pérez"), viewModel.clientes.value?.map { it.nombre })
        assertEquals(FormularioCliente(), viewModel.formulario.value)
        assertEquals(Aviso("Cliente Ana Pérez registrado"), viewModel.aviso.value)
    }

    @Test
    fun `avisa cuando se guardaron datos de contacto predeterminados`() = runTest(despachador) {
        val viewModel = cargado()

        registrar(viewModel, formularioAna.copy(email = ContactoPredeterminado.EMAIL, telefono = ContactoPredeterminado.TELEFONO))

        val texto: String = viewModel.aviso.value!!.texto
        assertTrue("el email no era válido" in texto, texto)
        assertTrue("el teléfono no era válido" in texto, texto)
    }

    @Test
    fun `un registro rechazado muestra el error y conserva el formulario`() = runTest(despachador) {
        clientes.errorAlRegistrar = ErrorNegocio("El nombre es obligatorio")
        val viewModel = cargado()

        registrar(viewModel, formularioAna.copy(nombre = ""))

        assertEquals(Aviso("El nombre es obligatorio", esError = true), viewModel.aviso.value)
        assertEquals("ana@duoc.cl", viewModel.formulario.value?.email, "no se pierde lo escrito")
        assertTrue(viewModel.clientes.value!!.isEmpty())
    }

    @Test
    fun `por defecto se pide a nombre del ultimo cliente y se puede elegir otro`() = runTest(despachador) {
        val viewModel = cargado()
        registrar(viewModel, formularioAna)
        registrar(viewModel, formularioAna.copy(nombre = "Luis Soto", email = "luis@duoc.cl"))
        assertEquals("Luis Soto", viewModel.clienteSeleccionado.value?.nombre)

        val ana: Cliente = viewModel.clientes.value!!.first()
        viewModel.seleccionarCliente(ana)
        advanceUntilIdle()

        assertEquals(ana, viewModel.clienteSeleccionado.value)
    }

    @Test
    fun `pedir registra el pedido del cliente seleccionado`() = runTest(despachador) {
        val viewModel = cargado()
        registrar(viewModel, formularioAna)

        viewModel.pedir(margarita)
        assertEquals(RegistroViewModel.MENSAJE_PEDIDO, viewModel.progreso.value)
        advanceUntilIdle()

        val pedido = viewModel.pedidos.value!!.single()
        assertEquals("Ana Pérez", pedido.cliente.nombre)
        assertFalse(viewModel.aviso.value!!.esError)
        assertTrue(viewModel.aviso.value!!.texto.startsWith("Pedido #1 de Ana Pérez confirmado"))
    }

    @Test
    fun `pedir sin clientes muestra un error`() = runTest(despachador) {
        val viewModel = cargado()

        viewModel.pedir(margarita)
        advanceUntilIdle()

        assertEquals(Aviso("Elige un cliente antes de hacer un pedido", esError = true), viewModel.aviso.value)
        assertTrue(viewModel.pedidos.value!!.isEmpty())
    }

    @Test
    fun `no inicia otra operacion mientras hay una en curso`() = runTest(despachador) {
        val viewModel = cargado()

        viewModel.actualizarFormulario(formularioAna)
        viewModel.registrarCliente()
        viewModel.pedir(margarita) // se ignora: todavía se está registrando
        advanceUntilIdle()

        assertEquals(1, viewModel.clientes.value?.size)
        assertTrue(viewModel.pedidos.value!!.isEmpty())
    }
}
