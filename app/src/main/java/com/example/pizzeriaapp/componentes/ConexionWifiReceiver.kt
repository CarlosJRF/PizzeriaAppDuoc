package com.example.pizzeriaapp.componentes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.widget.Toast

/**
 * Responde a los eventos del sistema sobre la red: cuando el equipo se conecta a una red Wi-Fi sincroniza los
 * pedidos ([alConectar]) y cuando se desconecta lo avisa con un mensaje emergente (Toast).
 *
 * Desde Android 8 las apps no pueden recibir estos broadcasts del sistema con un receiver declarado en el
 * manifest, así que PizzeriaApp lo registra en código con el IntentFilter de [filtro] mientras la app vive.
 */
class ConexionWifiReceiver(private val alConectar: (Context) -> Unit) : BroadcastReceiver() {

    companion object {
        /** Eventos que escucha: cambios de conectividad y encendido/apagado del Wi-Fi. */
        @Suppress("DEPRECATION") // CONNECTIVITY_ACTION sigue enviándose a los receivers registrados en código
        fun filtro(): IntentFilter = IntentFilter().apply {
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        }

        /** ¿La red activa del equipo es una Wi-Fi? */
        fun wifiConectado(context: Context): Boolean {
            val conectividad: ConnectivityManager = context.getSystemService(ConnectivityManager::class.java)
            return conectividad.getNetworkCapabilities(conectividad.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }

    /** Último estado conocido; null hasta el primer evento (que solo informa el estado inicial). */
    private var conectadoAntes: Boolean? = null

    override fun onReceive(context: Context, intent: Intent) {
        val conectado: Boolean = wifiConectado(context)
        val cambio: CambioWifi? = CambioWifi.entre(conectadoAntes, conectado)
        conectadoAntes = conectado
        when (cambio) {
            CambioWifi.CONECTADO -> alConectar(context)
            CambioWifi.DESCONECTADO -> Toast.makeText(context, CambioWifi.MENSAJE_DESCONECTADO, Toast.LENGTH_LONG).show()
            null -> Unit
        }
    }
}

/** Cambio en la conexión Wi-Fi que merece avisar al usuario. Lógica pura, probada en src/test. */
enum class CambioWifi {
    CONECTADO,
    DESCONECTADO,
    ;

    companion object {
        const val MENSAJE_DESCONECTADO = "Wi-Fi desconectado: los pedidos se sincronizarán al volver a conectarse"

        fun mensajeConectado(pedidos: Int): String =
            "Conectado a Wi-Fi: ${if (pedidos == 1) "1 pedido sincronizado" else "$pedidos pedidos sincronizados"}"

        /**
         * Compara el estado [anterior] con el [actual]. El primer evento (anterior null) solo informa el estado
         * inicial y varios eventos seguidos con el mismo estado (por ejemplo, Wi-Fi encendido y luego conectado)
         * no repiten el aviso.
         */
        fun entre(anterior: Boolean?, actual: Boolean): CambioWifi? = when {
            anterior == null || anterior == actual -> null
            actual -> CONECTADO
            else -> DESCONECTADO
        }
    }
}
