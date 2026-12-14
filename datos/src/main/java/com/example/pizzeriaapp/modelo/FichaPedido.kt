package com.example.pizzeriaapp.modelo

import com.example.pizzeriaapp.servicio.ResumenPedido
import java.time.LocalDateTime

/**
 * Foto inmutable de un pedido confirmado, tal como se muestra, se comparte y se exporta.
 *
 * [Pedido] es mutable (cambia de estado, se le asigna repartidor); si la UI observara esos mismos objetos,
 * una lista con los mismos pedidos sería "igual" a la anterior y no se redibujaría. Como esta clase es un
 * data class, cualquier cambio (estado, repartidor, entrega) produce una ficha distinta.
 */
data class FichaPedido(
    val id: Int,
    val cliente: Cliente,
    val fecha: LocalDateTime,
    /** Productos del pedido, por ejemplo "2 x Margarita, 1 x Coca-Cola 1.5L". */
    val detalle: String,
    val unidades: Int,
    val total: Int,
    val estado: EstadoPedido,
    /** Nombre del repartidor que lo lleva, o null si todavía no sale. */
    val repartidor: String?,
    val entregado: Boolean,
    val notas: String?,
    /** Comprobante en texto (ver [ResumenPedido]) para compartirlo con otra app. */
    val comprobante: String,
) {
    companion object {
        const val ESTADO_ENTREGADO = "Entregado"

        fun de(pedido: Pedido): FichaPedido {
            val estado: EstadoPedido = requireNotNull(pedido.estado) { "El pedido #${pedido.id} todavía es un carrito" }
            return FichaPedido(
                id = pedido.id,
                cliente = pedido.cliente,
                fecha = pedido.fecha,
                detalle = pedido.cantidades.entries.joinToString { (producto, unidades) -> "$unidades x ${producto.nombre}" },
                unidades = pedido.cantidadUnidades,
                total = pedido.total,
                estado = estado,
                repartidor = pedido.repartidor?.nombre,
                entregado = pedido.entregado,
                notas = pedido.notas,
                comprobante = ResumenPedido.generar(pedido),
            )
        }
    }

    /** Estado para mostrar: "En preparación", "Listo", "En camino" o "Entregado". */
    val estadoVisible: String
        get() = if (entregado) ESTADO_ENTREGADO else estado.nombreVisible

    /** ¿Va en camino y todavía no llega? */
    val enCamino: Boolean
        get() = estado == EstadoPedido.EN_CAMINO && !entregado

    /** Solo se cancela mientras se prepara (después ya se usaron los ingredientes o salió a reparto). */
    val cancelable: Boolean
        get() = estado == EstadoPedido.EN_PREPARACION

    /** Texto del botón que lleva el pedido a su siguiente etapa, o null si ya terminó. */
    val siguientePaso: String?
        get() = when {
            entregado -> null
            estado == EstadoPedido.EN_PREPARACION -> "Marcar listo"
            estado == EstadoPedido.LISTO -> "Enviar a reparto"
            else -> "Marcar entregado"
        }
}
