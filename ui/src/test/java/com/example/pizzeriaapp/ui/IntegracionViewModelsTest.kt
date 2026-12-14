package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.ui.consulta.ConsultaViewModel
import com.example.pizzeriaapp.ui.inicio.MainViewModel
import com.example.pizzeriaapp.ui.inicio.ResumenSistema
import com.example.pizzeriaapp.ui.pedidos.PedidosViewModel
import com.example.pizzeriaapp.ui.registro.FormularioCliente
import com.example.pizzeriaapp.ui.registro.FormularioPedido
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.ui.reparto.SeguimientoViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pruebas de integración Modelo <-> ViewModel: los ViewModels usan los repositorios reales de un mismo
 * [ContenedorRepositorios] (servicios de negocio y fuentes en memoria), igual que en la app.
 * Lo que hace uno debe verse en los otros.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IntegracionViewModelsTest : PruebaViewModel() {

    private val margarita: Producto = DatosIniciales.productos.first()

    @Test
    fun `registrar y pedir en Registro se refleja en Inicio y en Consulta`() = runTest(despachador) {
        val repositorios = ContenedorRepositorios(despachador)
        val main = MainViewModel(repositorios.clienteRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio)
        val registro = RegistroViewModel(repositorios.clienteRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio)
        val consulta = ConsultaViewModel(repositorios.productoRepositorio)
        advanceUntilIdle()

        assertEquals(ResumenSistema(totalClientes = 0, totalPedidos = 0, ultimoCliente = null), main.resumen.value)
        val stockInicial: Int = consulta.productos.value!!.first { it.producto == margarita }.unidades

        registro.actualizarFormulario(FormularioCliente("Ana Pérez", "ana@duoc.cl", "912345678", "Av. Siempre Viva 123", "secreta1"))
        registro.registrarCliente()
        advanceUntilIdle()
        registro.actualizarPedido(FormularioPedido(idProducto = margarita.id, cantidad = "1"))
        advanceUntilIdle()
        registro.confirmarPedido()
        advanceUntilIdle()

        assertEquals(ResumenSistema(totalClientes = 1, totalPedidos = 1, ultimoCliente = "Ana Pérez"), main.resumen.value)
        assertEquals("+56 9 1234-5678", registro.clientes.value!!.single().telefono, "el servicio formateó el teléfono")
        assertEquals(stockInicial - 1, consulta.productos.value!!.first { it.producto == margarita }.unidades)
        assertEquals(stockInicial - 1, registro.catalogo.value!!.first { it.producto == margarita }.unidades)
    }

    @Test
    fun `las reglas de negocio del modelo llegan como avisos de error`() = runTest(despachador) {
        val repositorios = ContenedorRepositorios(despachador)
        val registro = RegistroViewModel(repositorios.clienteRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio)
        advanceUntilIdle()

        registro.actualizarFormulario(FormularioCliente("Ana Pérez", "ana@duoc.cl", "912345678", "Av. Siempre Viva 123", password = "123"))
        registro.registrarCliente()
        advanceUntilIdle()

        assertTrue(registro.aviso.value!!.esError)
        assertEquals("La contraseña debe tener al menos 6 caracteres", registro.aviso.value!!.texto)
        assertTrue(registro.clientes.value!!.isEmpty())
        assertNull(registro.validacionPedido.value?.cliente)
    }

    @Test
    fun `un pedido creado en el formulario se actualiza en Pedidos y se sigue en Repartidores`() = runTest(despachador) {
        val repositorios = ContenedorRepositorios(despachador)
        val registro = RegistroViewModel(repositorios.clienteRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio)
        val pedidos = PedidosViewModel(repositorios.pedidoRepositorio)
        val seguimiento = SeguimientoViewModel(repositorios.repartidorRepositorio, repositorios.pedidoRepositorio)
        advanceUntilIdle()
        registro.actualizarFormulario(FormularioCliente("Ana Pérez", "ana@duoc.cl", "912345678", "Av. Siempre Viva 123", "secreta1"))
        registro.registrarCliente()
        advanceUntilIdle()
        registro.actualizarPedido(FormularioPedido(idProducto = margarita.id, cantidad = "2"))
        advanceUntilIdle()
        registro.confirmarPedido()
        advanceUntilIdle()
        val id: Int = registro.pedidoConfirmado.value!!

        pedidos.actualizar(id) // listo
        advanceUntilIdle()
        pedidos.actualizar(id) // en camino
        advanceUntilIdle()

        assertEquals("En camino", pedidos.pedidos.value!!.single().estadoVisible)
        assertEquals(listOf(id), seguimiento.enCamino.value!!.map { it.id })
        assertEquals(id, seguimiento.repartidores.value!!.first { it.nombre == "Camila Rojas" }.pedidoEnCurso?.id)

        seguimiento.entregar(id)
        advanceUntilIdle()

        assertEquals("Entregado", pedidos.pedidos.value!!.single().estadoVisible)
        assertTrue(seguimiento.enCamino.value!!.isEmpty())
        assertTrue(seguimiento.repartidores.value!!.all { it.disponible })
    }
}
