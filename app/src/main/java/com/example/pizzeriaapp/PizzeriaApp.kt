package com.example.pizzeriaapp

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.componentes.CambioWifi
import com.example.pizzeriaapp.componentes.ConexionWifiReceiver
import com.example.pizzeriaapp.componentes.Notificaciones
import com.example.pizzeriaapp.componentes.PedidosProvider
import com.example.pizzeriaapp.componentes.SeguimientoPedidosService
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Aplicación: guarda el único [ContenedorRepositorios], que vive lo mismo que el proceso. Así todas las
 * Activities, el Service y el Content Provider comparten los mismos datos.
 *
 * Además conecta los componentes que no pertenecen a una pantalla:
 * - registra el [ConexionWifiReceiver] (sincroniza los pedidos al conectarse a Wi-Fi);
 * - inicia el [SeguimientoPedidosService] cuando un pedido sale en camino;
 * - avisa a quienes observan el [PedidosProvider] cada vez que cambian los pedidos.
 */
class PizzeriaApp : Application() {

    val repositorios: ContenedorRepositorios by lazy { ContenedorRepositorios() }

    /** Alcance de las tareas de la aplicación (vive mientras viva el proceso). */
    private val alcance: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        Notificaciones.crearCanales(this)
        registrarReceptorWifi()
        vigilarPedidos()
    }

    private fun registrarReceptorWifi() {
        val receptor = ConexionWifiReceiver(alConectar = { context -> sincronizarPedidos(context) })
        // RECEIVER_NOT_EXPORTED: recibe los broadcasts del sistema, pero ninguna otra app puede enviarle eventos falsos.
        ContextCompat.registerReceiver(this, receptor, ConexionWifiReceiver.filtro(), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    /** "Sincroniza" los pedidos al recuperar el Wi-Fi (hoy los datos son locales: se recargan) y lo avisa. */
    private fun sincronizarPedidos(context: Context) {
        alcance.launch {
            val pedidos = repositorios.pedidoRepositorio
            pedidos.cargar()
            Toast.makeText(context, CambioWifi.mensajeConectado(pedidos.pedidos.value.size), Toast.LENGTH_LONG).show()
        }
    }

    private fun vigilarPedidos() {
        val pedidos = repositorios.pedidoRepositorio.pedidos
        alcance.launch {
            pedidos.map { lista -> lista.any { it.enCamino } }.distinctUntilChanged().collect { hayEnCamino ->
                if (hayEnCamino) SeguimientoPedidosService.iniciar(this@PizzeriaApp)
            }
        }
        alcance.launch {
            pedidos.drop(1).collect { contentResolver.notifyChange(PedidosProvider.URI_PEDIDOS, null) }
        }
    }
}
