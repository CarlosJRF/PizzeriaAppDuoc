package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Administrador
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** Editar y eliminar clientes, su historial de pedidos y la sesión, a través de los repositorios. */
@OptIn(ExperimentalCoroutinesApi::class)
class GestionClientesYSesionTest {

    private val margarita: Producto = DatosIniciales.productos.first()

    private fun TestScope.contenedor() = ContenedorRepositorios(UnconfinedTestDispatcher(testScheduler))

    private suspend fun ContenedorRepositorios.registrarAna(): Cliente =
        clienteRepositorio.registrar("Ana Pérez", "ana@duoc.cl", "secreta1", "912345678", "Av. Siempre Viva 123", "sin cebolla")

    @Test
    fun `editar un cliente actualiza su ficha y los pedidos que ya tenia`() = runTest {
        val repositorios = contenedor()
        val ana = repositorios.registrarAna()
        repositorios.pedidoRepositorio.realizarPedido(ana, margarita)

        repositorios.clienteRepositorio.actualizar(ana.id, "Ana María Pérez", "ana@duoc.cl", "987654321", "Los Aromos 45", "paga con tarjeta")

        val ficha = repositorios.clienteRepositorio.fichas.value.single()
        assertEquals("Ana María Pérez", ficha.nombre)
        assertEquals("+56 9 8765-4321", ficha.telefono)
        assertEquals("Los Aromos 45", ficha.direccion)
        assertEquals("paga con tarjeta", ficha.preferencias)
        assertEquals("Ana María Pérez", repositorios.pedidoRepositorio.pedidos.value.single().cliente.nombre)
        assertTrue(repositorios.clienteRepositorio.clientes.value.single().validarPassword("secreta1"), "la contraseña no cambia")
    }

    @Test
    fun `editar con datos invalidos lanza un error y no cambia nada`() = runTest {
        val repositorios = contenedor()
        val ana = repositorios.registrarAna()
        repositorios.clienteRepositorio.registrar("Luis Soto", "luis@duoc.cl", "secreta2", "987654321", "Los Aromos 45")

        assertEquals("El nombre es obligatorio", assertFailsWith<ErrorNegocio> {
            repositorios.clienteRepositorio.actualizar(ana.id, " ", "ana@duoc.cl", "912345678", "Av. Siempre Viva 123", "")
        }.message)
        assertFailsWith<ErrorNegocio> {
            repositorios.clienteRepositorio.actualizar(ana.id, "Ana Pérez", "luis@duoc.cl", "912345678", "Av. Siempre Viva 123", "")
        }
        assertEquals("ana@duoc.cl", repositorios.clienteRepositorio.fichas.value.first { it.id == ana.id }.email)
    }

    @Test
    fun `no se elimina un cliente con pedidos en curso, si cuando ya se entregaron`() = runTest {
        val repositorios = contenedor()
        val ana = repositorios.registrarAna()
        val pedido = repositorios.pedidoRepositorio.realizarPedido(ana, margarita)

        val error = assertFailsWith<ErrorNegocio> { repositorios.clienteRepositorio.eliminar(ana.id) }
        assertEquals("No se puede eliminar a Ana Pérez: tiene 1 pedido en curso", error.message)

        repeat(3) { repositorios.pedidoRepositorio.actualizarEstado(pedido.id) } // listo, en camino, entregado
        repositorios.clienteRepositorio.eliminar(ana.id)

        assertTrue(repositorios.clienteRepositorio.clientes.value.isEmpty())
        assertTrue(repositorios.pedidoRepositorio.pedidos.value.single().entregado, "el historial de pedidos se conserva")
        assertFailsWith<ErrorNegocio> { repositorios.pedidoRepositorio.realizarPedido(ana, margarita) }
    }

    @Test
    fun `la ficha del cliente tiene su historial del mas reciente al mas antiguo`() = runTest {
        val repositorios = contenedor()
        val ana = repositorios.registrarAna()
        val primero = repositorios.pedidoRepositorio.realizarPedido(ana, margarita)
        val segundo = repositorios.pedidoRepositorio.realizarPedido(ana, margarita, cantidad = 2)

        val ficha = repositorios.clienteRepositorio.fichas.value.single()
        assertEquals(setOf(primero.id, segundo.id), ficha.historial.map { it.id }.toSet())
        assertEquals(2, ficha.pedidosEnCurso)
        assertEquals(primero.total + segundo.total, ficha.totalGastado)
        assertFalse(ficha.eliminable)
    }

    @Test
    fun `iniciar y cerrar sesion`() = runTest {
        val repositorios = contenedor()
        val sesion = repositorios.sesionRepositorio
        repositorios.registrarAna()

        assertIs<Administrador>(sesion.iniciarSesion(" admin@duocpizza.cl ", "admin123"))
        assertTrue(sesion.usuario.value.esPersonal)

        assertEquals("Email o contraseña incorrectos", assertFailsWith<ErrorNegocio> { sesion.iniciarSesion("ana@duoc.cl", "mala123") }.message)
        assertEquals("Ingresa tu email y tu contraseña", assertFailsWith<ErrorNegocio> { sesion.iniciarSesion("", "") }.message)

        val ana = sesion.iniciarSesion("ana@duoc.cl", "secreta1")
        assertEquals(ana, sesion.usuario.value)
        assertFalse(sesion.usuario.value.esPersonal)

        sesion.cerrarSesion()
        assertNull(sesion.usuario.value)
    }

    @Test
    fun `recuperar la contrasena desde el repositorio de sesion`() = runTest {
        val repositorios = contenedor()
        val sesion = repositorios.sesionRepositorio
        repositorios.registrarAna()

        val codigo: String = sesion.solicitarRecuperacion("ana@duoc.cl")!!
        assertEquals(6, codigo.length)
        sesion.restablecerPassword("ana@duoc.cl", codigo, "nueva123")

        assertEquals("Ana Pérez", sesion.iniciarSesion("ana@duoc.cl", "nueva123").nombre)
        assertNull(sesion.solicitarRecuperacion("nadie@duoc.cl"))
    }
}
