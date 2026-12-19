package com.example.pizzeriaapp.fuente

import com.example.pizzeriaapp.modelo.Usuario

/**
 * Fuente de datos local de usuarios (clientes y administrador): una lista en memoria.
 * Solo guarda y busca; las reglas de registro e inicio de sesión están en UsuarioServicio.
 */
class UsuariosEnMemoria(usuariosIniciales: List<Usuario> = emptyList()) {
    private val usuarios: MutableMap<Int, Usuario> = mutableMapOf<Int, Usuario>()
    private var ultimoId: Int = 0

    init {
        usuariosIniciales.forEach { guardar(it) }
    }

    fun siguienteId(): Int = ++ultimoId

    fun guardar(usuario: Usuario) {
        usuarios[usuario.id] = usuario
        ultimoId = maxOf(ultimoId, usuario.id)
    }

    /** La búsqueda por email no distingue mayúsculas de minúsculas. */
    fun buscarPorEmail(email: String): Usuario? =
        usuarios.values.find { it.email.equals(email.trim(), ignoreCase = true) }

    fun buscarPorId(id: Int): Usuario? = usuarios[id]

    fun eliminar(id: Int) {
        usuarios.remove(id)
    }

    fun listar(): List<Usuario> = usuarios.values.toList()
}
