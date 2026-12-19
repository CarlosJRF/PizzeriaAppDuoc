package com.example.pizzeriaapp.modelo

import com.example.pizzeriaapp.util.Seguridad

/** Administrador de la pizzería: gestiona inventario, pedidos y repartos. */
class Administrador(
    id: Int,
    nombre: String,
    email: String,
    private var passwordHash: String,
) : Usuario(id, nombre, telefono = "", email) {

    override fun descripcion(): String = "Administrador: ${super.descripcion()}"

    override fun validarPassword(password: String): Boolean = Seguridad.verificarPassword(password, passwordHash)

    override fun cambiarPasswordHash(nuevoHash: String) {
        passwordHash = nuevoHash
    }
}
