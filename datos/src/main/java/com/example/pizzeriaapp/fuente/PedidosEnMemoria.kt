package com.example.pizzeriaapp.fuente

import com.example.pizzeriaapp.modelo.Pedido

/** Fuente de datos local de pedidos (en memoria). Las reglas de los pedidos están en PedidoServicio. */
class PedidosEnMemoria {
    private val pedidos: MutableMap<Int, Pedido> = mutableMapOf<Int, Pedido>()
    private var ultimoId: Int = 0

    fun siguienteId(): Int = ++ultimoId

    fun guardar(pedido: Pedido) {
        pedidos[pedido.id] = pedido
        ultimoId = maxOf(ultimoId, pedido.id)
    }

    fun buscarPorId(id: Int): Pedido? = pedidos[id]

    fun eliminar(id: Int) {
        pedidos.remove(id)
    }

    fun listarPorCliente(idCliente: Int): List<Pedido> =
        listar().filter { it.cliente.id == idCliente }

    fun listar(): List<Pedido> = pedidos.values.sortedBy { it.id }
}
