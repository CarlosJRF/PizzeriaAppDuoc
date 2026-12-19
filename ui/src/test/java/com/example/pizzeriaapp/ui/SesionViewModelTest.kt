package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.modelo.Administrador
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.sesion.CorreoSimulado
import com.example.pizzeriaapp.ui.sesion.FormularioAcceso
import com.example.pizzeriaapp.ui.sesion.ModoAcceso
import com.example.pizzeriaapp.ui.sesion.SesionViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest : PruebaViewModel() {

    private val admin = Administrador(1, "Administrador", "admin@duocpizza.cl", "hash")
    private val repositorio = SesionRepositorioFalso(mutableMapOf("admin@duocpizza.cl" to ("admin123" to admin)))

    private fun TestScope.ingresar(viewModel: SesionViewModel, email: String, password: String) {
        viewModel.actualizarFormulario(FormularioAcceso(email = email, password = password))
        viewModel.iniciarSesion()
        advanceUntilIdle()
    }

    @Test
    fun `con credenciales correctas inicia sesion y limpia el formulario`() = runTest(despachador) {
        val viewModel = SesionViewModel(repositorio, tiempoMinimoProgresoMs = 0)

        ingresar(viewModel, "admin@duocpizza.cl", "admin123")

        assertEquals(admin, viewModel.usuarioIngresado.value)
        assertEquals(admin, repositorio.usuario.value)
        assertEquals(FormularioAcceso(), viewModel.formulario.value)
        assertNull(viewModel.error.value)
        viewModel.ingresoAtendido()
        assertNull(viewModel.usuarioIngresado.value)
    }

    @Test
    fun `un intento fallido muestra el error junto al formulario y al tercero sugiere recuperar`() = runTest(despachador) {
        val viewModel = SesionViewModel(repositorio, tiempoMinimoProgresoMs = 0)

        ingresar(viewModel, "admin@duocpizza.cl", "mala")
        assertEquals("Email o contraseña incorrectos (intento 1)", viewModel.error.value)
        assertNull(viewModel.usuarioIngresado.value)
        assertNull(viewModel.aviso.value, "el error va junto al formulario, no repetido en un aviso")

        ingresar(viewModel, "admin@duocpizza.cl", "mala")
        ingresar(viewModel, "admin@duocpizza.cl", "mala")
        assertTrue(viewModel.error.value!!.contains("¿Olvidaste tu contraseña?"))
    }

    @Test
    fun `valida el formato del email y que haya contrasena antes de consultar`() = runTest(despachador) {
        val viewModel = SesionViewModel(repositorio, tiempoMinimoProgresoMs = 0)

        ingresar(viewModel, "admin", "admin123")
        assertTrue(viewModel.error.value!!.startsWith("El correo debe tener el formato"))

        ingresar(viewModel, "admin@duocpizza.cl", "")
        assertEquals("Ingresa tu contraseña", viewModel.error.value)

        viewModel.actualizarFormulario(FormularioAcceso(email = "admin@duocpizza.cl"))
        assertNull(viewModel.error.value, "al corregir se quita el error")
    }

    @Test
    fun `recupera la contrasena con el codigo y vuelve al inicio de sesion`() = runTest(despachador) {
        val viewModel = SesionViewModel(repositorio, tiempoMinimoProgresoMs = 0)

        viewModel.actualizarFormulario(FormularioAcceso(email = "admin@duocpizza.cl"))
        viewModel.olvideMiPassword()
        assertEquals(ModoAcceso.SOLICITAR_CODIGO, viewModel.modo.value)
        viewModel.solicitarCodigo()
        advanceUntilIdle()
        assertEquals(ModoAcceso.RESTABLECER, viewModel.modo.value)
        assertEquals(CorreoSimulado("admin@duocpizza.cl", "123456"), viewModel.correo.value)

        viewModel.actualizarFormulario(viewModel.formulario.value!!.copy(codigo = "123456", nuevaPassword = "nueva123", confirmacion = "otra123"))
        viewModel.restablecerPassword()
        advanceUntilIdle()
        assertEquals("Las contraseñas no coinciden", viewModel.error.value)

        viewModel.actualizarFormulario(viewModel.formulario.value!!.copy(confirmacion = "nueva123"))
        viewModel.restablecerPassword()
        advanceUntilIdle()
        assertEquals(ModoAcceso.INICIAR_SESION, viewModel.modo.value)
        assertEquals(Aviso("Contraseña actualizada. Inicia sesión con tu nueva contraseña"), viewModel.aviso.value)
        assertEquals("admin@duocpizza.cl", viewModel.formulario.value!!.email)

        ingresar(viewModel, "admin@duocpizza.cl", "nueva123")
        assertEquals(admin, viewModel.usuarioIngresado.value)
    }

    @Test
    fun `un email desconocido no recibe codigo pero el mensaje no lo revela`() = runTest(despachador) {
        val viewModel = SesionViewModel(repositorio, tiempoMinimoProgresoMs = 0)

        viewModel.actualizarFormulario(FormularioAcceso(email = "nadie@duoc.cl"))
        viewModel.solicitarCodigo()
        advanceUntilIdle()

        assertNull(viewModel.correo.value)
        assertEquals(Aviso("Si nadie@duoc.cl está registrado, recibirá un código para restablecer la contraseña"), viewModel.aviso.value)
    }
}
