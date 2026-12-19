package com.example.pizzeriaapp.modelo

import java.time.LocalDateTime

/**
 * Foto inmutable de un cliente con el resumen de sus pedidos, tal como se muestra en la lista de clientes.
 *
 * [Cliente.equals] solo compara nombre y email (regla de negocio), así que si se edita el teléfono o la
 * dirección la lista de clientes sería "igual" y no se redibujaría. Esta data class compara todos los datos.
 */
data class FichaCliente(
    val id: Int,
    val nombre: String,
    val email: String,
    val telefono: String,
    val direccion: String,
    val preferencias: String,
    /** Pedidos confirmados del cliente, del más reciente al más antiguo (su historial). */
    val historial: List<FichaPedido>,
    /** La entidad, para operar con ella (por ejemplo, tomarle un pedido). */
    val cliente: Cliente,
) {
    companion object {
        fun de(cliente: Cliente, pedidos: List<FichaPedido>): FichaCliente = FichaCliente(
            id = cliente.id,
            nombre = cliente.nombre,
            email = cliente.email,
            telefono = cliente.telefono,
            direccion = cliente.direccion,
            preferencias = cliente.preferencias,
            historial = pedidos.filter { it.cliente.id == cliente.id }.sortedByDescending { it.fecha },
            cliente = cliente,
        )
    }

    val totalPedidos: Int
        get() = historial.size

    /** Pedidos que todavía no se entregan; mientras haya alguno, el cliente no se puede eliminar. */
    val pedidosEnCurso: Int
        get() = historial.count { !it.entregado }

    val totalGastado: Int
        get() = historial.sumOf { it.total }

    val ultimoPedido: LocalDateTime?
        get() = historial.firstOrNull()?.fecha

    val eliminable: Boolean
        get() = pedidosEnCurso == 0
}
