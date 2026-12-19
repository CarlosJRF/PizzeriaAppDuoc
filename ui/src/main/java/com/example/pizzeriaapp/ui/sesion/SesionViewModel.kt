package com.example.pizzeriaapp.ui.sesion

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.SesionRepositorio
import com.example.pizzeriaapp.servicio.UsuarioServicio
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import com.example.pizzeriaapp.util.ErrorNegocio
import com.example.pizzeriaapp.util.Validaciones

/** Paso del acceso que se muestra: iniciar sesión o uno de los dos pasos de la recuperación de contraseña. */
enum class ModoAcceso(val titulo: String) {
    INICIAR_SESION("Iniciar sesión"),
    SOLICITAR_CODIGO("Recuperar contraseña"),
    RESTABLECER("Nueva contraseña"),
}

/** Lo que el usuario escribió en la pantalla de acceso. */
data class FormularioAcceso(
    val email: String = "",
    val password: String = "",
    val codigo: String = "",
    val nuevaPassword: String = "",
    val confirmacion: String = "",
) {
    /** No muestra contraseñas ni el código (por ejemplo, si el formulario aparece en un log). */
    override fun toString(): String = "FormularioAcceso(email=$email)"
}

/** Correo de recuperación simulado: la app no envía correos, así que muestra el código en pantalla y en una notificación. */
data class CorreoSimulado(val para: String, val codigo: String) {
    val texto: String
        get() = "Tu código para restablecer la contraseña es $codigo. Vence en ${UsuarioServicio.VIGENCIA_CODIGO.toMinutes()} minutos."
}

/**
 * Acceso a la app: inicio de sesión con email y contraseña, y recuperación de la contraseña en dos pasos
 * (pedir un código y usarlo para elegir una contraseña nueva). Los errores se muestran junto al formulario.
 */
class SesionViewModel(
    private val sesionRepositorio: SesionRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        const val MENSAJE_INGRESANDO = "Verificando credenciales..."
        const val MENSAJE_ENVIANDO = "Enviando código..."
        const val MENSAJE_RESTABLECIENDO = "Guardando la nueva contraseña..."

        /** Desde este número de intentos fallidos se sugiere recuperar la contraseña. */
        const val INTENTOS_ANTES_DE_SUGERIR = 3

        fun factory(repositorios: ContenedorRepositorios): ViewModelProvider.Factory = viewModelFactory {
            initializer { SesionViewModel(repositorios.sesionRepositorio) }
        }
    }

    private val _modo: MutableLiveData<ModoAcceso> = MutableLiveData(ModoAcceso.INICIAR_SESION)
    val modo: LiveData<ModoAcceso> = _modo

    private val _formulario: MutableLiveData<FormularioAcceso> = MutableLiveData(FormularioAcceso())
    val formulario: LiveData<FormularioAcceso> = _formulario

    private val _error: MutableLiveData<String?> = MutableLiveData(null)
    /** Error del último intento, que se muestra bajo el formulario; null si no hay. */
    val error: LiveData<String?> = _error

    private val _correo: MutableLiveData<CorreoSimulado?> = MutableLiveData(null)
    /** Último código de recuperación "enviado", o null. */
    val correo: LiveData<CorreoSimulado?> = _correo

    private val _usuarioIngresado: MutableLiveData<Usuario?> = MutableLiveData(null)
    /** Usuario que acaba de iniciar sesión: la Activity abre su pantalla y llama a [ingresoAtendido]. */
    val usuarioIngresado: LiveData<Usuario?> = _usuarioIngresado

    private var intentosFallidos: Int = 0

    private val datos: FormularioAcceso
        get() = _formulario.value ?: FormularioAcceso()

    fun actualizarFormulario(formulario: FormularioAcceso) {
        _formulario.value = formulario
        _error.value = null // al corregir los datos se quita el error anterior
    }

    fun iniciarSesion() = conValidacion(MENSAJE_INGRESANDO) {
        validarEmail(datos.email)
        if (datos.password.isEmpty()) throw ErrorNegocio("Ingresa tu contraseña")
        val usuario: Usuario = try {
            sesionRepositorio.iniciarSesion(datos.email, datos.password)
        } catch (e: ErrorNegocio) {
            intentosFallidos++
            val sugerencia: String =
                if (intentosFallidos >= INTENTOS_ANTES_DE_SUGERIR) ". ¿La olvidaste? Usa \"¿Olvidaste tu contraseña?\"" else ""
            throw ErrorNegocio("${e.message} (intento $intentosFallidos)$sugerencia")
        }
        intentosFallidos = 0
        _formulario.value = FormularioAcceso()
        _usuarioIngresado.value = usuario
        Aviso("Bienvenido, ${usuario.nombre}")
    }

    /** La vista llama a esta función después de abrir la pantalla del usuario que ingresó. */
    fun ingresoAtendido() {
        _usuarioIngresado.value = null
    }

    /** Pasa al primer paso de la recuperación, con el email que ya estaba escrito. */
    fun olvideMiPassword() = cambiarModo(ModoAcceso.SOLICITAR_CODIGO)

    fun volverAlInicio() {
        _correo.value = null
        cambiarModo(ModoAcceso.INICIAR_SESION)
    }

    /** Pide el código; el mensaje no dice si el email existe, para no revelar qué emails están registrados. */
    fun solicitarCodigo() = conValidacion(MENSAJE_ENVIANDO) {
        validarEmail(datos.email)
        val codigo: String? = sesionRepositorio.solicitarRecuperacion(datos.email)
        _correo.value = codigo?.let { CorreoSimulado(datos.email.trim().lowercase(), it) }
        _formulario.value = datos.copy(codigo = "", nuevaPassword = "", confirmacion = "")
        _modo.value = ModoAcceso.RESTABLECER
        Aviso("Si ${datos.email.trim()} está registrado, recibirá un código para restablecer la contraseña")
    }

    fun restablecerPassword() = conValidacion(MENSAJE_RESTABLECIENDO) {
        if (datos.codigo.isBlank()) throw ErrorNegocio("Ingresa el código que recibiste")
        if (datos.nuevaPassword.length < UsuarioServicio.LARGO_MINIMO_PASSWORD) {
            throw ErrorNegocio("La contraseña debe tener al menos ${UsuarioServicio.LARGO_MINIMO_PASSWORD} caracteres")
        }
        if (datos.nuevaPassword != datos.confirmacion) throw ErrorNegocio("Las contraseñas no coinciden")
        sesionRepositorio.restablecerPassword(datos.email, datos.codigo, datos.nuevaPassword)
        intentosFallidos = 0
        _correo.value = null
        _formulario.value = FormularioAcceso(email = datos.email)
        _modo.value = ModoAcceso.INICIAR_SESION
        Aviso("Contraseña actualizada. Inicia sesión con tu nueva contraseña")
    }

    private fun cambiarModo(modo: ModoAcceso) {
        _error.value = null
        _modo.value = modo
    }

    private fun validarEmail(email: String) {
        if (email.isBlank()) throw ErrorNegocio("Ingresa tu email")
        if (!Validaciones.esEmailValido(email)) throw ErrorNegocio(Validaciones.MENSAJE_EMAIL)
    }

    /**
     * Ejecuta [operacion] con el indicador de progreso. Si falla, el error queda en [error]: se muestra junto
     * al formulario, que es donde el usuario lo corrige (no como aviso, para no repetirlo dos veces).
     */
    private fun conValidacion(mensaje: String, operacion: suspend () -> Aviso) {
        _error.value = null
        conProgreso(mensaje) {
            try {
                operacion()
            } catch (e: ErrorNegocio) {
                _error.value = e.message
                null
            }
        }
    }
}
