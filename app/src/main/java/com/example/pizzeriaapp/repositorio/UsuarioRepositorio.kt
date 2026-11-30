package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.Usuario

class UsuarioRepositorio(usuariosIniciales: List<Usuario> = emptyList()) {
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

    fun listar(): List<Usuario> = usuarios.values.toList()
}
