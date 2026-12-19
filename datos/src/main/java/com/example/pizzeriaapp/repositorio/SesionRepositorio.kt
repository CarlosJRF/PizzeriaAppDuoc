package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.Administrador
import com.example.pizzeriaapp.modelo.Usuario
import kotlinx.coroutines.flow.StateFlow

/**
 * Sesión del usuario que usa la app: inicio y cierre de sesión, y recuperación de contraseña.
 * El personal (un [Administrador]) gestiona la pizzería; un cliente solo ve sus propios pedidos.
 */
interface SesionRepositorio {

    /** Usuario con la sesión iniciada, o null si nadie inició sesión. */
    val usuario: StateFlow<Usuario?>

    /** Verifica las credenciales y deja la sesión iniciada. Lanza ErrorNegocio si no son correctas. */
    suspend fun iniciarSesion(email: String, password: String): Usuario

    fun cerrarSesion()

    /**
     * Genera un código para restablecer la contraseña de [email] y lo devuelve para "enviarlo por correo"
     * (el envío se simula). null si el email no tiene acceso al sistema.
     */
    suspend fun solicitarRecuperacion(email: String): String?

    /** Cambia la contraseña con el código recibido. Lanza ErrorNegocio si el código o la contraseña no sirven. */
    suspend fun restablecerPassword(email: String, codigo: String, nuevaPassword: String)
}

/** ¿El usuario es parte del personal autorizado (puede gestionar pedidos, clientes y repartos)? */
val Usuario?.esPersonal: Boolean
    get() = this is Administrador
