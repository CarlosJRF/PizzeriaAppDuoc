package com.example.pizzeriaapp.componentes

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.intents.Navegacion
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.servicio.Notificador
import com.example.pizzeriaapp.ui.Pantalla

/** Canales y notificaciones de la app: avisos de pedidos para el cliente y la notificación fija del servicio. */
object Notificaciones {

    const val CANAL_PEDIDOS = "estado_pedidos"
    const val CANAL_SERVICIO = "seguimiento_reparto"
    const val CANAL_PROMOCIONES = "promociones"
    const val CANAL_CUENTA = "cuenta"
    const val ID_SERVICIO = 1
    const val ID_PROMOCION = 2
    const val ID_CODIGO = 3

    /** Cada pedido usa su propio id: el aviso "llegó" reemplaza al de "en camino" del mismo pedido. */
    private fun idDe(pedido: FichaPedido): Int = 1000 + pedido.id

    /** Crea los canales (Android 8+). Se puede llamar varias veces: si ya existen no cambia nada. */
    fun crearCanales(context: Context) {
        val gestor: NotificationManager = context.getSystemService(NotificationManager::class.java)
        gestor.createNotificationChannel(
            NotificationChannel(CANAL_PEDIDOS, "Estado de los pedidos", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisa a los clientes cuando su pedido va en camino y cuando llega"
            },
        )
        gestor.createNotificationChannel(
            NotificationChannel(CANAL_SERVICIO, "Seguimiento del reparto", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Indica que la app sigue los pedidos en camino en segundo plano"
            },
        )
        gestor.createNotificationChannel(
            NotificationChannel(CANAL_PROMOCIONES, "Promociones", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Ofertas y promociones especiales para los clientes"
            },
        )
        gestor.createNotificationChannel(
            NotificationChannel(CANAL_CUENTA, "Cuenta", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Códigos para restablecer la contraseña"
            },
        )
    }

    /** Notificación fija del servicio en primer plano; al tocarla abre el seguimiento de repartidores. */
    fun servicio(context: Context, enCamino: Int): Notification =
        NotificationCompat.Builder(context, CANAL_SERVICIO)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Siguiendo el reparto")
            .setContentText(if (enCamino == 1) "1 pedido en camino" else "$enCamino pedidos en camino")
            .setContentIntent(abrir(context, Navegacion.intent(context, Pantalla.REPARTIDORES), 0))
            .setOngoing(true)
            .setSilent(true)
            .build()

    /** Avisa el estado del pedido (en camino o entregado); al tocarla abre el pedido en la app. */
    fun avisarPedido(context: Context, pedido: FichaPedido) {
        val titulo: String = Notificador.tituloSeguimiento(pedido) ?: return
        val texto: String = Notificador.mensajeSeguimiento(pedido) ?: return
        if (!puedeNotificar(context)) return
        val notificacion: Notification = NotificationCompat.Builder(context, CANAL_PEDIDOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrir(context, Navegacion.intentPedido(context, pedido.id), pedido.id))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(idDe(pedido), notificacion)
    }

    /** Promoción especial para el cliente; al tocarla abre sus pedidos. */
    fun avisarPromocion(context: Context, texto: String) {
        if (!puedeNotificar(context)) return
        val notificacion: Notification = NotificationCompat.Builder(context, CANAL_PROMOCIONES)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Promoción especial para ti")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setCategory(NotificationCompat.CATEGORY_PROMO)
            .setContentIntent(abrir(context, Navegacion.intent(context, Pantalla.MIS_PEDIDOS), ID_PROMOCION))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_PROMOCION, notificacion)
    }

    /** "Correo" con el código de recuperación de contraseña (el envío de correos se simula con esta notificación). */
    fun avisarCodigo(context: Context, para: String, texto: String) {
        if (!puedeNotificar(context)) return
        val notificacion: Notification = NotificationCompat.Builder(context, CANAL_CUENTA)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Código de recuperación para $para")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setCategory(NotificationCompat.CATEGORY_EMAIL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_CODIGO, notificacion)
    }

    /** En Android 13+ hace falta el permiso POST_NOTIFICATIONS (lo pide la pantalla principal). */
    private fun puedeNotificar(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun abrir(context: Context, intent: Intent, codigo: Int): PendingIntent =
        PendingIntent.getActivity(context, codigo, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
