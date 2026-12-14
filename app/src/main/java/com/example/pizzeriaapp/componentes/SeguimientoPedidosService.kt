package com.example.pizzeriaapp.componentes

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.PizzeriaApp
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Servicio de seguimiento de pedidos. Mientras haya pedidos en camino:
 * - notifica al cliente cuando su pedido sale en camino y cuando llega;
 * - simula el recorrido del repartidor y registra la entrega al terminar ([duracionRepartoMs]).
 *
 * Es un servicio en primer plano (foreground service, tipo dataSync): Android no lo detiene aunque la app
 * pase a segundo plano, y muestra una notificación fija mientras trabaja. Se detiene solo cuando ya no
 * quedan pedidos en camino. PizzeriaApp lo inicia cuando un pedido sale a reparto.
 */
class SeguimientoPedidosService : Service() {

    companion object {
        private const val TAG = "SeguimientoPedidos"

        /** Duración simulada de cada reparto. Las pruebas la acortan. */
        @Volatile
        var duracionRepartoMs: Long = 30_000L

        /** ¿Está corriendo? Lo usan las pruebas de integración. */
        @Volatile
        var activo: Boolean = false
            private set

        fun iniciar(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, SeguimientoPedidosService::class.java))
            } catch (e: IllegalStateException) {
                // Android 12+ no deja iniciar servicios en primer plano desde segundo plano. No pasa al usar la
                // app (el reparto lo inicia un botón), pero no debe cerrar la app si ocurre.
                Log.w(TAG, "No se pudo iniciar el seguimiento", e)
            }
        }
    }

    private val alcance: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var vigilancia: Job? = null
    private val recorridos: MutableMap<Int, Job> = mutableMapOf()

    private val pedidos: PedidoRepositorio
        get() = (application as PizzeriaApp).repositorios.pedidoRepositorio

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val tipo: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        val enCamino: Int = pedidos.pedidos.value.count { it.enCamino }
        ServiceCompat.startForeground(this, Notificaciones.ID_SERVICIO, Notificaciones.servicio(this, enCamino), tipo)
        activo = true
        if (vigilancia == null) vigilancia = alcance.launch { vigilar() }
        // Los datos viven en memoria: si Android mata el proceso se pierden, así que no tiene sentido reiniciarlo.
        return START_NOT_STICKY
    }

    /** Observa los pedidos y reacciona a cada cambio de estado. */
    private suspend fun vigilar() {
        pedidos.cargar()
        var anteriores: Map<Int, FichaPedido> = emptyMap()
        pedidos.pedidos.collect { actuales ->
            for (pedido in actuales) {
                val antes: FichaPedido? = anteriores[pedido.id]
                if (pedido.enCamino && antes?.enCamino != true) {
                    Notificaciones.avisarPedido(this, pedido)
                    simularRecorrido(pedido.id)
                }
                if (pedido.entregado && antes != null && !antes.entregado) {
                    Notificaciones.avisarPedido(this, pedido)
                    recorridos.remove(pedido.id)?.cancel()
                }
            }
            anteriores = actuales.associateBy { it.id }

            val enCamino: Int = actuales.count { it.enCamino }
            if (enCamino == 0) {
                detener()
            } else if (NotificationManagerCompat.from(this).areNotificationsEnabled()) {
                NotificationManagerCompat.from(this).notify(Notificaciones.ID_SERVICIO, Notificaciones.servicio(this, enCamino))
            }
        }
    }

    /** Después de [duracionRepartoMs] el repartidor llega y se registra la entrega (si nadie la registró antes). */
    private fun simularRecorrido(idPedido: Int) {
        if (recorridos.containsKey(idPedido)) return
        recorridos[idPedido] = alcance.launch {
            delay(duracionRepartoMs)
            try {
                pedidos.entregar(idPedido)
            } catch (e: ErrorNegocio) {
                Log.i(TAG, "El pedido #$idPedido ya no estaba en camino: ${e.message}")
            }
            recorridos.remove(idPedido)
        }
    }

    private fun detener() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        activo = false
        alcance.cancel()
        super.onDestroy()
    }
}
