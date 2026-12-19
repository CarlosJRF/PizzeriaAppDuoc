package com.example.pizzeriaapp.actividades

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.pizzeriaapp.componentes.Notificaciones
import com.example.pizzeriaapp.intents.Navegacion
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.sesion.RutaLogin
import com.example.pizzeriaapp.ui.sesion.SesionViewModel
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/**
 * Activity de arranque: inicio de sesión y recuperación de contraseña. Al ingresar abre la pantalla que
 * corresponde al usuario (el personal, la pantalla principal; un cliente, sus pedidos) y se cierra, para que
 * "volver" no regrese al formulario de acceso. El código de recuperación llega como notificación (correo simulado).
 */
class LoginActivity : ActividadBase() {

    /** No se muestra: el acceso no tiene barra ni menú de secciones. */
    override val pantalla: Pantalla = Pantalla.INICIO

    private val viewModel: SesionViewModel by viewModels { SesionViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val actual: Usuario? = repositorios.sesionRepositorio.usuario.value
        if (actual != null) { // ya había una sesión iniciada (por ejemplo, al tocar el ícono de nuevo)
            entrar(actual)
            return
        }
        enableEdgeToEdge()
        setContent { PizzeriaAppTheme { RutaLogin(viewModel) } }

        viewModel.usuarioIngresado.observe(this) { usuario ->
            if (usuario != null) {
                viewModel.ingresoAtendido()
                entrar(usuario)
            }
        }
        viewModel.correo.observe(this) { correo ->
            correo?.let { Notificaciones.avisarCodigo(this, it.para, it.texto) }
        }
        if (savedInstanceState == null) pedirPermisoNotificaciones()
    }

    private fun entrar(usuario: Usuario) {
        abrir(Navegacion.intentInicio(this, usuario))
        finish()
    }
}
