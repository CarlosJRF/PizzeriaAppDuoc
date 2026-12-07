package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.servicio.ServiciosPizzeria
import com.example.pizzeriaapp.util.ErrorNegocio
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/**
 * Pruebas de integración del modelo: repositorios -> servicios de negocio -> fuentes en memoria.
 * Todos los repositorios de un mismo contenedor comparten los datos.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RepositoriosLocalesTest {

    private val margarita: Producto = DatosIniciales.productos.first()

    private fun TestScope.contenedor(reloj: Clock = Clock.systemDefaultZone()) =
        ContenedorRepositorios(UnconfinedTestDispatcher(testScheduler), reloj)

    private suspend fun ContenedorRepositorios.registrarAna() =
        clienteRepositorio.registrar("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")

    @Test
    fun `antes de cargar los flujos estan vacios y al cargar se llenan`() = runTest {
        val repositorios = contenedor()
        assertTrue(repositorios.productoRepositorio.catalogo.value.isEmpty())

        repositorios.productoRepositorio.cargar()

        assertEquals(DatosIniciales.productos, repositorios.productoRepositorio.catalogo.value.map { it.producto })
        assertTrue(repositorios.clienteRepositorio.clientes.value.isEmpty(), "el administrador no es cliente")
        assertTrue(repositorios.pedidoRepositorio.pedidos.value.isEmpty())
    }

    @Test
    fun `registrar un cliente lo agrega al listado observable`() = runTest {
        val repositorios = contenedor()

        val ana = repositorios.registrarAna()
        val luis = repositorios.clienteRepositorio.registrar("Luis Soto", "luis@duoc.cl", "secreta2", "987654321", "Los Aromos 45")

        assertEquals(listOf(ana, luis), repositorios.clienteRepositorio.clientes.value)
        assertEquals("+56 9 1234-5678", ana.telefono)
    }

    @Test
    fun `un registro invalido lanza ErrorNegocio y no cambia el listado`() = runTest {
        val repositorios = contenedor()

        assertFailsWith<ErrorNegocio> { repositorios.clienteRepositorio.registrar("", "ana@duoc.cl", "secreta1", "912345678", "Calle 1") }

        assertTrue(repositorios.clienteRepositorio.clientes.value.isEmpty())
    }

    @Test
    fun `realizar un pedido lo confirma y actualiza pedidos y catalogo`() = runTest {
        val repositorios = contenedor()
        val ana = repositorios.registrarAna()
        val antes: ProductoDisponible = repositorios.productoRepositorio.catalogo.value.first { it.producto == margarita }

        val pedido = repositorios.pedidoRepositorio.realizarPedido(ana, margarita, cantidad = 2)

        assertEquals(EstadoPedido.EN_PREPARACION, pedido.estado)
        assertEquals(2, pedido.cantidadDe(margarita))
        assertEquals(listOf(pedido), repositorios.pedidoRepositorio.pedidos.value)
        val despues: ProductoDisponible = repositorios.productoRepositorio.catalogo.value.first { it.producto == margarita }
        assertEquals(antes.unidades - 2, despues.unidades)
    }

    @Test
    fun `un pedido rechazado no se lista ni deja el carrito a medias`() = runTest {
        val repositorios = contenedor()
        val ana = repositorios.registrarAna()

        assertFailsWith<ErrorNegocio> { repositorios.pedidoRepositorio.realizarPedido(ana, margarita, cantidad = 0) }
        val pedido = repositorios.pedidoRepositorio.realizarPedido(ana, margarita)

        assertEquals(listOf(pedido), repositorios.pedidoRepositorio.pedidos.value)
        assertEquals(1, pedido.cantidadUnidades, "el intento fallido no quedó en el carrito")
    }

    @Test
    fun `la promocion depende de la fecha del reloj`() = runTest {
        fun reloj(fecha: String) = Clock.fixed(Instant.parse("${fecha}T12:00:00Z"), ZoneId.of("UTC"))

        assertTrue(contenedor(reloj("2026-11-15")).productoRepositorio.promocionVigente())
        assertFalse(contenedor(reloj("2026-12-15")).productoRepositorio.promocionVigente())
    }

    @Test
    fun `los datos se crean una sola vez aunque carguen varios repositorios`() = runTest {
        var creaciones = 0
        val repositorios = ContenedorRepositorios(UnconfinedTestDispatcher(testScheduler)) {
            creaciones++
            ServiciosPizzeria()
        }
        assertEquals(0, creaciones, "crear el contenedor no carga datos")

        repositorios.clienteRepositorio.cargar()
        repositorios.productoRepositorio.cargar()
        repositorios.pedidoRepositorio.cargar()

        assertEquals(1, creaciones)
    }
}
