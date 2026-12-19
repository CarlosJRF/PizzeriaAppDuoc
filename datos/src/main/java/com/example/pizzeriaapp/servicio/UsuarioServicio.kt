package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.fuente.UsuariosEnMemoria
import com.example.pizzeriaapp.modelo.Administrador
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.util.ErrorNegocio
import com.example.pizzeriaapp.util.Seguridad
import com.example.pizzeriaapp.util.Validaciones
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Reglas de los usuarios: registro, edición y eliminación de clientes, inicio de sesión y recuperación de
 * contraseña con un código de un solo uso (el envío del correo se simula: la app muestra el código).
 */
class UsuarioServicio(
    private val usuarios: UsuariosEnMemoria,
    private val reloj: Clock = Clock.systemDefaultZone(),
    private val generarCodigo: () -> String = { String.format("%06d", aleatorio.nextInt(1_000_000)) },
) {

    companion object {
        const val LARGO_MINIMO_PASSWORD = 6
        /** Tiempo que dura un código de recuperación. */
        val VIGENCIA_CODIGO: Duration = Duration.ofMinutes(15)
        /** Intentos fallidos con un mismo código antes de anularlo. */
        const val INTENTOS_CODIGO = 3
        private val HASH_DE_RELLENO: String = Seguridad.hashPassword("relleno-sin-usuario")
        private val aleatorio: SecureRandom = SecureRandom()
    }

    /** Código de recuperación pendiente de un usuario (por id). */
    private class CodigoRecuperacion(val codigo: String, val vence: Instant, var intentosFallidos: Int = 0)

    private val codigos: MutableMap<Int, CodigoRecuperacion> = mutableMapOf()

    /** Email en minúsculas si el formato es válido; si no, [ContactoPredeterminado.EMAIL]. */
    fun validarEmail(email: String): String {
        val normalizado: String = email.trim().lowercase()
        return if (Validaciones.esEmailValido(normalizado)) normalizado else ContactoPredeterminado.EMAIL
    }

    /** Teléfono formateado por [Validaciones.formatearTelefono]; si no se puede, [ContactoPredeterminado.TELEFONO]. */
    fun validarTelefono(telefono: String): String =
        Validaciones.formatearTelefono(telefono) ?: ContactoPredeterminado.TELEFONO

    /**
     * Registra un cliente. Si el email o el teléfono no tienen un formato válido no se rechaza el registro:
     * se guardan los valores predeterminados y la UI avisa al usuario.
     */
    fun registrar(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        direccion: String,
        preferencias: String = "",
    ): Cliente {
        val emailValidado: String = validarEmail(email)

        if (nombre.isBlank()) throw ErrorNegocio("El nombre es obligatorio")
        val emailOcupado: Boolean = usuarios.buscarPorEmail(emailValidado) != null
        if (emailOcupado && emailValidado == ContactoPredeterminado.EMAIL) {
            throw ErrorNegocio(
                "El email no tiene un formato válido y ya hay un usuario con ${ContactoPredeterminado.EMAIL}; ingresa un email correcto",
            )
        }
        // Cliente provisorio solo para comparar: equals usa nombre y email (ver Cliente.equals).
        val candidato: Cliente = Cliente(0, nombre.trim(), emailValidado, passwordHash = "", telefono = "", direccion = "")
        if (candidato in usuarios.listar()) {
            throw ErrorNegocio("Ya existe un cliente registrado con el nombre ${candidato.nombre} y el email ${candidato.email}")
        }
        // Otra persona con el mismo email: no se permite porque el email es el usuario para iniciar sesión.
        if (emailOcupado) throw ErrorNegocio("Ya existe un usuario con ese email")
        if (password.length < LARGO_MINIMO_PASSWORD) {
            throw ErrorNegocio("La contraseña debe tener al menos $LARGO_MINIMO_PASSWORD caracteres")
        }
        if (direccion.isBlank()) throw ErrorNegocio("La dirección es obligatoria")

        val cliente: Cliente = Cliente(
            id = usuarios.siguienteId(),
            nombre = nombre.trim(),
            email = emailValidado,
            passwordHash = Seguridad.hashPassword(password),
            telefono = validarTelefono(telefono),
            direccion = direccion.trim(),
            preferencias = preferencias.trim(),
        )
        usuarios.guardar(cliente)
        return cliente
    }

    fun buscarCliente(id: Int): Cliente =
        usuarios.buscarPorId(id) as? Cliente ?: throw ErrorNegocio("No existe un cliente con id $id")

    /**
     * Cambia los datos de un cliente (la contraseña no se toca). Como en el registro, un email o teléfono con
     * formato inválido se reemplaza por el valor predeterminado. Devuelve el cliente actualizado (otra instancia).
     */
    fun actualizarCliente(id: Int, nombre: String, email: String, telefono: String, direccion: String, preferencias: String): Cliente {
        val actual: Cliente = buscarCliente(id)
        if (nombre.isBlank()) throw ErrorNegocio("El nombre es obligatorio")
        if (direccion.isBlank()) throw ErrorNegocio("La dirección es obligatoria")
        val emailValidado: String = validarEmail(email)
        val otro: Usuario? = usuarios.buscarPorEmail(emailValidado)
        if (otro != null && otro.id != id) {
            throw ErrorNegocio(
                if (emailValidado == ContactoPredeterminado.EMAIL) {
                    "El email no tiene un formato válido; ingresa un email correcto"
                } else {
                    "Ya existe otro usuario con el email $emailValidado"
                },
            )
        }
        val actualizado: Cliente = actual.conDatos(
            nombre = nombre.trim(),
            email = emailValidado,
            telefono = validarTelefono(telefono),
            direccion = direccion.trim(),
            preferencias = preferencias.trim(),
        )
        usuarios.guardar(actualizado)
        return actualizado
    }

    /** Elimina al cliente. Quien llama verifica antes que no tenga pedidos en curso (ver ServiciosPizzeria). */
    fun eliminarCliente(id: Int): Cliente {
        val cliente: Cliente = buscarCliente(id)
        usuarios.eliminar(id)
        codigos.remove(id)
        return cliente
    }

    fun listar(): List<Usuario> = usuarios.listar()

    /** Solo los clientes (sin el administrador), del más antiguo al más reciente: los ids son correlativos. */
    fun clientes(): List<Cliente> = listar().filterIsInstance<Cliente>().sortedBy { it.id }

    fun iniciarSesion(email: String, password: String): Usuario {
        val usuario: Usuario? = usuarios.buscarPorEmail(email)
        if (usuario == null) {
            // Se verifica igual contra un hash de relleno para que un email inexistente tarde lo mismo
            // que una contraseña incorrecta y no se pueda saber qué emails están registrados.
            Seguridad.verificarPassword(password, HASH_DE_RELLENO)
            throw ErrorNegocio("Email o contraseña incorrectos")
        }
        if (!usuario.validarPassword(password)) {
            throw ErrorNegocio("Email o contraseña incorrectos")
        }
        return usuario
    }

    /**
     * Genera un código de recuperación para el usuario con ese [email] y lo devuelve para "enviarlo por correo"
     * (en esta versión la app lo muestra). Devuelve null si el email no pertenece a nadie que pueda iniciar
     * sesión; la pantalla muestra el mismo mensaje en ambos casos para no revelar qué emails existen.
     */
    fun solicitarRecuperacion(email: String): String? {
        val usuario: Usuario = usuarios.buscarPorEmail(email)?.takeIf { it is Cliente || it is Administrador } ?: return null
        val codigo: String = generarCodigo()
        codigos[usuario.id] = CodigoRecuperacion(codigo, Instant.now(reloj) + VIGENCIA_CODIGO)
        return codigo
    }

    /** Cambia la contraseña si el [codigo] es el último enviado a ese [email], no venció y no se agotaron los intentos. */
    fun restablecerPassword(email: String, codigo: String, nuevaPassword: String) {
        val usuario: Usuario = usuarios.buscarPorEmail(email) ?: throw ErrorNegocio("Solicita primero un código de recuperación")
        val pendiente: CodigoRecuperacion = codigos[usuario.id] ?: throw ErrorNegocio("Solicita primero un código de recuperación")
        if (Instant.now(reloj).isAfter(pendiente.vence)) {
            codigos.remove(usuario.id)
            throw ErrorNegocio("El código venció; solicita uno nuevo")
        }
        if (pendiente.codigo != codigo.trim()) {
            pendiente.intentosFallidos++
            val restantes: Int = INTENTOS_CODIGO - pendiente.intentosFallidos
            if (restantes <= 0) {
                codigos.remove(usuario.id)
                throw ErrorNegocio("Código incorrecto. Se agotaron los intentos; solicita un código nuevo")
            }
            throw ErrorNegocio("Código incorrecto; te quedan $restantes intentos")
        }
        if (nuevaPassword.length < LARGO_MINIMO_PASSWORD) {
            throw ErrorNegocio("La contraseña debe tener al menos $LARGO_MINIMO_PASSWORD caracteres")
        }
        usuario.cambiarPasswordHash(Seguridad.hashPassword(nuevaPassword))
        codigos.remove(usuario.id)
    }
}
