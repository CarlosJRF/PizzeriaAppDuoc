package com.example.pizzeriaapp.ui.reparto

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FichaRepartidor
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.RepartidorRepositorio
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import kotlinx.coroutines.flow.map

/** Seguimiento de repartidores: quién está disponible, qué pedido lleva cada uno y la entrega de los pedidos en camino. */
class SeguimientoViewModel(
    repartidorRepositorio: RepartidorRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        const val MENSAJE_ENTREGANDO = "Registrando entrega..."

        fun factory(repositorios: ContenedorRepositorios): ViewModelProvider.Factory = viewModelFactory {
            initializer { SeguimientoViewModel(repositorios.repartidorRepositorio, repositorios.pedidoRepositorio) }
        }
    }

    private val _repartidores: MutableLiveData<List<FichaRepartidor>> = MutableLiveData(emptyList())
    val repartidores: LiveData<List<FichaRepartidor>> = _repartidores

    private val _enCamino: MutableLiveData<List<FichaPedido>> = MutableLiveData(emptyList())
    /** Pedidos que van en camino y todavía no se entregan. */
    val enCamino: LiveData<List<FichaPedido>> = _enCamino

    init {
        observar(repartidorRepositorio.repartidores, _repartidores)
        observar(pedidoRepositorio.pedidos.map { pedidos -> pedidos.filter { it.enCamino } }, _enCamino)
        conProgreso(MENSAJE_CARGANDO) {
            repartidorRepositorio.cargar()
            null
        }
    }

    fun entregar(idPedido: Int) = conProgreso(MENSAJE_ENTREGANDO) {
        val pedido: FichaPedido = pedidoRepositorio.entregar(idPedido)
        Aviso("Pedido #$idPedido entregado a ${pedido.cliente.nombre}; ${pedido.repartidor} quedó disponible")
    }
}
