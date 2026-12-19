package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.fuente.UsuariosEnMemoria
import com.example.pizzeriaapp.modelo.Administrador
import com.example.pizzeriaapp.modelo.Repartidor
import com.example.pizzeriaapp.util.ErrorNegocio
import com.example.pizzeriaapp.util.Seguridad
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecuperacionPasswordTest {

    /** Reloj que la prueba adelanta a mano para probar el vencimiento del código. */
    private class RelojManual(var ahora: Instant = Instant.parse("2026-12-19T12:00:00Z")) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?): Clock = this
        override fun instant(): Instant = ahora
    }

    private val reloj = RelojManual()
    private val repartidor = Repartidor(50, "Pedro Soto", "+56911111111", "pedro@duocpizza.cl", 2.5)
    private val servicio = UsuarioServicio(
        UsuariosEnMemoria(listOf(Administrador(1, "Administrador", "admin@duocpizza.cl", Seguridad.hashPassword("admin123")), repartidor)),
        reloj,
        generarCodigo = { "123456" },
    )

    private fun registrarAna() = servicio.registrar("Ana Pérez", "ana@duoc.cl", "secreto", "912345678", "Av. Siempre Viva 123")

    @Test
    fun `con el codigo correcto cambia la contrasena y el codigo ya no sirve`() {
        registrarAna()

        assertEquals("123456", servicio.solicitarRecuperacion("ANA@duoc.cl"))
        servicio.restablecerPassword("ana@duoc.cl", " 123456 ", "nueva123")

        assertEquals("Ana Pérez", servicio.iniciarSesion("ana@duoc.cl", "nueva123").nombre)
        assertFailsWith<ErrorNegocio> { servicio.iniciarSesion("ana@duoc.cl", "secreto") }
        val error = assertFailsWith<ErrorNegocio> { servicio.restablecerPassword("ana@duoc.cl", "123456", "otra1234") }
        assertEquals("Solicita primero un código de recuperación", error.message)
    }

    @Test
    fun `el administrador tambien puede recuperar su contrasena`() {
        servicio.solicitarRecuperacion("admin@duocpizza.cl")
        servicio.restablecerPassword("admin@duocpizza.cl", "123456", "admin456")

        assertIs<Administrador>(servicio.iniciarSesion("admin@duocpizza.cl", "admin456"))
    }

    @Test
    fun `un email desconocido o sin acceso no recibe codigo`() {
        assertNull(servicio.solicitarRecuperacion("nadie@duoc.cl"))
        assertNull(servicio.solicitarRecuperacion("pedro@duocpizza.cl"), "los repartidores no inician sesión")
    }

    @Test
    fun `tres codigos incorrectos anulan el codigo`() {
        registrarAna()
        servicio.solicitarRecuperacion("ana@duoc.cl")

        assertEquals("Código incorrecto; te quedan 2 intentos", assertFailsWith<ErrorNegocio> { servicio.restablecerPassword("ana@duoc.cl", "000000", "nueva123") }.message)
        assertEquals("Código incorrecto; te quedan 1 intentos", assertFailsWith<ErrorNegocio> { servicio.restablecerPassword("ana@duoc.cl", "111111", "nueva123") }.message)
        val agotado = assertFailsWith<ErrorNegocio> { servicio.restablecerPassword("ana@duoc.cl", "222222", "nueva123") }
        assertTrue(agotado.message!!.contains("Se agotaron los intentos"))
        assertFailsWith<ErrorNegocio> { servicio.restablecerPassword("ana@duoc.cl", "123456", "nueva123") }
        assertTrue(servicio.iniciarSesion("ana@duoc.cl", "secreto").validarPassword("secreto"), "la contraseña no cambió")
    }

    @Test
    fun `el codigo vence a los 15 minutos`() {
        registrarAna()
        servicio.solicitarRecuperacion("ana@duoc.cl")
        reloj.ahora = reloj.ahora + UsuarioServicio.VIGENCIA_CODIGO + Duration.ofSeconds(1)

        val error = assertFailsWith<ErrorNegocio> { servicio.restablecerPassword("ana@duoc.cl", "123456", "nueva123") }
        assertEquals("El código venció; solicita uno nuevo", error.message)
    }

    @Test
    fun `la nueva contrasena debe tener el largo minimo y el codigo sigue vigente`() {
        registrarAna()
        servicio.solicitarRecuperacion("ana@duoc.cl")

        assertFailsWith<ErrorNegocio> { servicio.restablecerPassword("ana@duoc.cl", "123456", "123") }
        servicio.restablecerPassword("ana@duoc.cl", "123456", "nueva123")
        assertFalse(servicio.iniciarSesion("ana@duoc.cl", "nueva123").validarPassword("secreto"))
    }
}
