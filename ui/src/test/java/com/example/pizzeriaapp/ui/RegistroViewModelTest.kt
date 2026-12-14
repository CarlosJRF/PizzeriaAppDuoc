package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.registro.FormularioCliente
import com.example.pizzeriaapp.ui.registro.FormularioPedido
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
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
    fun `al crearse carga clientes y catalogo`() = runTest(despachador) {
        val viewModel = cargado()

        assertEquals(listOf(1, 1), listOf(clientes.cargas, productos.cargas))
        assertEquals(productos.catalogo.value, viewModel.catalogo.value)
        assertNull(viewModel.validacionPedido.value?.cliente, "sin clientes no hay a quién pedir")
        assertNotNull(viewModel.validacionPedido.value?.errorCliente)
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
        assertEquals("Luis Soto", viewModel.validacionPedido.value?.cliente?.nombre)

        val ana: Cliente = viewModel.clientes.value!!.first()
        viewModel.seleccionarCliente(ana)
        advanceUntilIdle()

        assertEquals(ana, viewModel.validacionPedido.value?.cliente)
    }

    @Test
    fun `el formulario de pedido se valida en tiempo real`() = runTest(despachador) {
        val viewModel = cargado()
        registrar(viewModel, formularioAna)

        viewModel.actualizarPedido(FormularioPedido(idProducto = margarita.id, cantidad = "abc"))
        advanceUntilIdle()
        assertEquals("Ingresa solo números enteros", viewModel.validacionPedido.value?.errorCantidad)
        assertFalse(viewModel.validacionPedido.value!!.esValido)

        viewModel.actualizarPedido(FormularioPedido(idProducto = margarita.id, cantidad = "11"))
        advanceUntilIdle()
        assertEquals("Solo hay stock para 10 unidades", viewModel.validacionPedido.value?.errorCantidad)

        viewModel.actualizarPedido(FormularioPedido(idProducto = margarita.id, cantidad = "2"))
        advanceUntilIdle()
        assertTrue(viewModel.validacionPedido.value!!.esValido)
        assertNotNull(viewModel.validacionPedido.value?.total)
    }

    @Test
    fun `confirmar registra el pedido, limpia el formulario y avisa el id`() = runTest(despachador) {
        val viewModel = cargado()
        registrar(viewModel, formularioAna)
        viewModel.actualizarPedido(FormularioPedido(idProducto = margarita.id, cantidad = "2", notas = "  sin albahaca "))

        viewModel.confirmarPedido()
        assertEquals(RegistroViewModel.MENSAJE_PEDIDO, viewModel.progreso.value)
        advanceUntilIdle()

        val pedido = pedidos.pedidos.value.single()
        assertEquals("Ana Pérez", pedido.cliente.nombre)
        assertEquals("2 x ${margarita.nombre}", pedido.detalle)
        assertEquals("sin albahaca", pedidos.ultimasNotas)
        assertEquals(pedido.id, viewModel.pedidoConfirmado.value)
        assertEquals(FormularioPedido(), viewModel.formularioPedido.value)
        assertFalse(viewModel.aviso.value!!.esError)
        assertTrue(viewModel.aviso.value!!.texto.startsWith("Pedido #1 de Ana Pérez confirmado"))

        viewModel.confirmacionAtendida()
        assertNull(viewModel.pedidoConfirmado.value)
    }

    @Test
    fun `confirmar un formulario invalido muestra el error y no pide nada`() = runTest(despachador) {
        val viewModel = cargado()
        registrar(viewModel, formularioAna)
        viewModel.actualizarPedido(FormularioPedido(idProducto = margarita.id, cantidad = "0"))

        viewModel.confirmarPedido()
        advanceUntilIdle()

        assertEquals(Aviso("La cantidad debe estar entre 1 y 100", esError = true), viewModel.aviso.value)
        assertTrue(pedidos.pedidos.value.isEmpty())
    }

    @Test
    fun `confirmar sin clientes muestra un error`() = runTest(despachador) {
        val viewModel = cargado()
        viewModel.actualizarPedido(FormularioPedido(idProducto = margarita.id))

        viewModel.confirmarPedido()
        advanceUntilIdle()

        assertTrue(viewModel.aviso.value!!.esError)
        assertTrue(pedidos.pedidos.value.isEmpty())
    }

    @Test
    fun `no inicia otra operacion mientras hay una en curso`() = runTest(despachador) {
        val viewModel = cargado()

        viewModel.actualizarFormulario(formularioAna)
        viewModel.registrarCliente()
        viewModel.confirmarPedido() // se ignora: todavía se está registrando
        advanceUntilIdle()

        assertEquals(1, viewModel.clientes.value?.size)
        assertTrue(pedidos.pedidos.value.isEmpty())
    }
}
