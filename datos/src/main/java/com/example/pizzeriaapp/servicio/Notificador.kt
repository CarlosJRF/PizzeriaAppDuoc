package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.Combo
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.util.Formato
import java.time.LocalDate

/** Arma los textos de las notificaciones para el cliente de un pedido. */
object Notificador {

    /** Texto de la notificación sobre el estado del pedido, o null si el cliente no tiene un email válido. */
    fun notificar(pedido: Pedido): String? =
        pedido.cliente.emailNotificaciones?.let { email ->
            val novedad: String = if (pedido.entregado) "fue entregado" else "está ${pedido.estadoVisible.lowercase()}"
            "✉ Notificación a $email: tu pedido #${pedido.id} $novedad"
        }

    /** Título de la notificación de seguimiento, o null si el pedido no está en camino ni entregado. */
    fun tituloSeguimiento(pedido: FichaPedido): String? = when {
        pedido.entregado -> "¡Tu pedido #${pedido.id} llegó!"
        pedido.enCamino -> "Tu pedido #${pedido.id} va en camino"
        else -> null
    }

    /** Texto de la notificación de seguimiento para el cliente, o null si no corresponde avisar. */
    fun mensajeSeguimiento(pedido: FichaPedido): String? = when {
        pedido.entregado -> "Hola ${pedido.cliente.nombre}, ${pedido.repartidor ?: "nuestro repartidor"} entregó tu pedido " +
            "(${pedido.detalle}). ¡Buen provecho!"
        pedido.enCamino -> "Hola ${pedido.cliente.nombre}, ${pedido.repartidor} lleva tu pedido (${pedido.detalle}) " +
            "a ${pedido.cliente.direccion.ifBlank { "tu dirección" }}."
        else -> null
    }

    /**
     * Texto de la notificación de promociones para los clientes: la promoción de temporada si está vigente
     * en [fecha]; si no, el combo del [catalogo] que más ahorra. null si no hay nada que ofrecer.
     */
    fun promocion(fecha: LocalDate, catalogo: List<Producto>): String? {
        if (Promociones.vigente(fecha)) {
            return "Promoción ${Promociones.NOMBRE}: descuentos en pizzas y combos marcados con ★. ¡Pide la tuya!"
        }
        val combo: Combo = catalogo.filterIsInstance<Combo>().filter { it.ahorro > 0 }.maxByOrNull { it.ahorro } ?: return null
        return "Oferta especial: ${combo.nombre} a ${Formato.precio(combo.precio)} " +
            "(ahorras ${Formato.precio(combo.ahorro)}). Incluye ${combo.componentes.entries.joinToString { "${it.value} x ${it.key.nombre}" }}."
    }
}
