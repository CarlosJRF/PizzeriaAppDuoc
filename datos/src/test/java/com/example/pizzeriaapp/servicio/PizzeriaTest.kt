package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.repositorio.DatosIniciales
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PizzeriaTest {

    private val margarita: Producto = DatosIniciales.productos.first()

    @Test
    fun `sin datos el resumen no tiene clientes ni pedidos`() {
        val resumen: ResumenSistema = Pizzeria().resumen.value

        assertEquals(ResumenSistema(totalClientes = 0, totalPedidos = 0, ultimoCliente = null), resumen)
        assertTrue("Último cliente: ninguno" in resumen.mensaje)
    }

    @Test
    fun `el resumen se actualiza al registrar clientes y realizar pedidos`() = runTest {
        val pizzeria = Pizzeria(despachador = UnconfinedTestDispatcher(testScheduler))

        val ana = pizzeria.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")
        pizzeria.registrarCliente("Luis Soto", "luis@duoc.cl", "secreta2", "987654321", "Los Aromos 45")
        val pedido = pizzeria.realizarPedido(ana, margarita, cantidad = 2)

        assertEquals(EstadoPedido.EN_PREPARACION, pedido.estado)
        assertEquals(2, pedido.cantidadDe(margarita))
        assertEquals(ResumenSistema(totalClientes = 2, totalPedidos = 1, ultimoCliente = "Luis Soto"), pizzeria.resumen.value)
        assertEquals(
            "Clientes registrados: 2 · Pedidos realizados: 1 · Último cliente: Luis Soto",
            pizzeria.resumen.value.mensaje,
        )
    }

    @Test
    fun `el administrador no cuenta como cliente`() = runTest {
        val pizzeria = Pizzeria(despachador = UnconfinedTestDispatcher(testScheduler))

        pizzeria.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")

        assertEquals(1, pizzeria.resumen.value.totalClientes)
        assertEquals(listOf("Ana Pérez"), pizzeria.clientes().map { it.nombre })
    }

    @Test
    fun `un pedido rechazado no se cuenta ni deja el carrito a medias`() = runTest {
        val pizzeria = Pizzeria(despachador = UnconfinedTestDispatcher(testScheduler))
        val ana = pizzeria.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")

        assertFailsWith<ErrorNegocio> { pizzeria.realizarPedido(ana, margarita, cantidad = 0) }

        assertEquals(0, pizzeria.resumen.value.totalPedidos)
        assertTrue(pizzeria.pedidoServicio.pedidosDe(ana).isEmpty())
    }

    @Test
    fun `un registro invalido no cambia el resumen`() = runTest {
        val pizzeria = Pizzeria(despachador = UnconfinedTestDispatcher(testScheduler))

        assertFailsWith<ErrorNegocio> { pizzeria.registrarCliente("", "ana@duoc.cl", "secreta1", "912345678", "Calle 1") }

        assertEquals(0, pizzeria.resumen.value.totalClientes)
        assertNull(pizzeria.resumen.value.ultimoCliente)
    }

    @Test
    fun `el catalogo refleja el stock despues de un pedido`() = runTest {
        val pizzeria = Pizzeria(despachador = UnconfinedTestDispatcher(testScheduler))
        val ana = pizzeria.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")
        val antes: String = pizzeria.catalogo.value.first { it.producto == margarita }.disponibilidad

        pizzeria.realizarPedido(ana, margarita)

        val despues: String = pizzeria.catalogo.value.first { it.producto == margarita }.disponibilidad
        assertEquals(pizzeria.inventarioServicio.disponibilidad(margarita), despues)
        assertTrue(antes != despues, "antes=$antes, después=$despues")
    }

    @Test
    fun `generar resumen devuelve los totales actuales`() = runTest {
        val pizzeria = Pizzeria.crear(UnconfinedTestDispatcher(testScheduler))
        val ana = pizzeria.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")
        pizzeria.realizarPedido(ana, margarita)

        assertEquals(ResumenSistema(totalClientes = 1, totalPedidos = 1, ultimoCliente = "Ana Pérez"), pizzeria.generarResumen())
    }

    @Test
    fun `los listados de clientes y pedidos se actualizan`() = runTest {
        val pizzeria = Pizzeria(despachador = UnconfinedTestDispatcher(testScheduler))
        assertTrue(pizzeria.listadoClientes.value.isEmpty())
        assertTrue(pizzeria.pedidos.value.isEmpty())

        val ana = pizzeria.registrarCliente("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123")
        val pedido = pizzeria.realizarPedido(ana, margarita)

        assertEquals(listOf(ana), pizzeria.listadoClientes.value)
        assertEquals(listOf(pedido), pizzeria.pedidos.value)
    }
}
