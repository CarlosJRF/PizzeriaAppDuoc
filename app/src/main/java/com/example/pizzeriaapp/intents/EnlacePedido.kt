package com.example.pizzeriaapp.intents

import android.net.Uri

/**
 * Enlace externo de confirmación de pedido, por ejemplo `pizzeriaapp://pedido/12` (también se acepta
 * `pizzeriaapp://pedido?id=12`). El intent-filter de PedidosActivity en el AndroidManifest hace que, al tocar
 * el enlace en otra app (correo, mensajes), Android abra la app en el pedido.
 */
object EnlacePedido {
    const val ESQUEMA = "pizzeriaapp"
    const val HOST = "pedido"

    fun de(idPedido: Int): String = "$ESQUEMA://$HOST/$idPedido"

    /** Id del pedido del enlace, o null si el enlace no es de confirmación de pedido o no trae un id válido. */
    fun idPedido(uri: Uri?): Int? {
        if (uri == null || uri.scheme != ESQUEMA || uri.host != HOST) return null
        val id: Int? = uri.lastPathSegment?.toIntOrNull() ?: uri.getQueryParameter("id")?.toIntOrNull()
        return id?.takeIf { it > 0 }
    }
}
