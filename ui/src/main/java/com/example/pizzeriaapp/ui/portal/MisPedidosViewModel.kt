package com.example.pizzeriaapp.ui.portal

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.repositorio.SesionRepositorio
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import kotlinx.coroutines.flow.map

/** Pedidos de un cliente separados para su portal: los que siguen en curso y los ya entregados. */
data class PedidosCliente(
    val enCurso: List<FichaPedido> = emptyList(),
    val historial: List<FichaPedido> = emptyList(),
) {
    companion object {
        /** Toma los pedidos de [idCliente], del más reciente al más antiguo. */
        fun de(pedidos: List<FichaPedido>, idCliente: Int?): PedidosCliente {
            val propios: List<FichaPedido> = pedidos.filter { it.cliente.id == idCliente }.sortedByDescending { it.fecha }
            val (entregados: List<FichaPedido>, enCurso: List<FichaPedido>) = propios.partition { it.entregado }
            return PedidosCliente(enCurso, entregados)
        }
    }
}

/**
 * Portal del cliente con la sesión iniciada: el estado de sus pedidos en curso (se actualiza solo, a medida
 * que el personal los avanza), su historial y la promoción del momento. Solo ve sus propios pedidos.
 */
class MisPedidosViewModel(
    sesionRepositorio: SesionRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val productoRepositorio: ProductoRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        fun factory(repositorios: ContenedorRepositorios): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MisPedidosViewModel(repositorios.sesionRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio)
            }
        }
    }

    /** Cliente con la sesión iniciada (null si la sesión se cerró). */
    val usuario: Usuario? = sesionRepositorio.usuario.value

    private val _pedidos: MutableLiveData<PedidosCliente> = MutableLiveData(PedidosCliente())
    val pedidos: LiveData<PedidosCliente> = _pedidos

    private val _promocion: MutableLiveData<String?> = MutableLiveData(null)
    /** Texto de la promoción para el cliente, o null si hoy no hay. */
    val promocion: LiveData<String?> = _promocion

    init {
        observar(pedidoRepositorio.pedidos.map { PedidosCliente.de(it, usuario?.id) }, _pedidos)
        conProgreso(MENSAJE_CARGANDO) {
            pedidoRepositorio.cargar()
            productoRepositorio.cargar()
            _promocion.value = productoRepositorio.mensajePromocion()
            null
        }
    }
}
