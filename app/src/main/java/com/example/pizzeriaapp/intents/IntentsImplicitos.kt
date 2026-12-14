package com.example.pizzeriaapp.intents

import android.content.Intent
import android.net.Uri
import com.example.pizzeriaapp.modelo.FichaPedido

/**
 * Intents implícitos: piden una acción (compartir, marcar un número) sin nombrar la app que la hace;
 * Android ofrece las apps instaladas que la saben hacer (correo, mensajería, teléfono...).
 */
object IntentsImplicitos {

    /** Comparte el comprobante del pedido como texto; si el cliente tiene email, el correo lo trae como destinatario. */
    fun compartirPedido(pedido: FichaPedido): Intent {
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "DuocPizza · Pedido #${pedido.id} (${pedido.estadoVisible})")
            putExtra(Intent.EXTRA_TEXT, "${pedido.comprobante}\n\nVer el pedido en la app: ${EnlacePedido.de(pedido.id)}")
            pedido.cliente.emailNotificaciones?.let { putExtra(Intent.EXTRA_EMAIL, arrayOf(it)) }
        }
        return Intent.createChooser(enviar, "Compartir pedido #${pedido.id}")
    }

    /** Comparte la exportación CSV de los pedidos (leída del Content Provider) para gestionarla en otra app. */
    fun compartirExportacion(csv: String, cantidad: Int): Intent {
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "DuocPizza · Exportación de $cantidad pedidos (CSV)")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        return Intent.createChooser(enviar, "Exportar pedidos")
    }

    /** Abre el marcador del teléfono con el número del repartidor (no llama sin que el usuario lo confirme). */
    fun llamar(telefono: String): Intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${telefono.filter { it.isDigit() || it == '+' }}"))
}
