package com.example.pizzeriaapp.ui.pedidos

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FiltroPedidos
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Listado de pedidos: los muestra con su estado, los filtra (estado y búsqueda) y ordena, los lleva a la
 * siguiente etapa (actualizar) o los cancela. También destaca un pedido puntual, por ejemplo el que se abrió
 * desde un enlace de confirmación o una notificación.
 */
class PedidosViewModel(
    private val pedidoRepositorio: PedidoRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        const val MENSAJE_ACTUALIZANDO = "Actualizando pedido..."
        const val MENSAJE_CANCELANDO = "Cancelando pedido..."

        fun factory(repositorios: ContenedorRepositorios): ViewModelProvider.Factory = viewModelFactory {
            initializer { PedidosViewModel(repositorios.pedidoRepositorio) }
        }
    }

    private val _pedidos: MutableLiveData<List<FichaPedido>> = MutableLiveData(emptyList())
    /** Pedidos confirmados, del más antiguo al más reciente. */
    val pedidos: LiveData<List<FichaPedido>> = _pedidos

    private val filtroActual: MutableStateFlow<FiltroPedidos> = MutableStateFlow(FiltroPedidos())

    private val _filtro: MutableLiveData<FiltroPedidos> = MutableLiveData(FiltroPedidos())
    val filtro: LiveData<FiltroPedidos> = _filtro

    private val _pedidosVisibles: MutableLiveData<List<FichaPedido>> = MutableLiveData(emptyList())
    /** Pedidos que cumplen el filtro, en el orden elegido (por defecto, del más reciente al más antiguo). */
    val pedidosVisibles: LiveData<List<FichaPedido>> = _pedidosVisibles

    private val _destacado: MutableLiveData<Int?> = MutableLiveData(null)
    /** Id del pedido que se resalta en la lista, o null. */
    val destacado: LiveData<Int?> = _destacado

    init {
        observar(pedidoRepositorio.pedidos, _pedidos)
        observar(filtroActual, _filtro)
        observar(combine(pedidoRepositorio.pedidos, filtroActual) { pedidos, filtro -> filtro.aplicar(pedidos) }, _pedidosVisibles)
        conProgreso(MENSAJE_CARGANDO) {
            pedidoRepositorio.cargar()
            null
        }
    }

    fun actualizarFiltro(filtro: FiltroPedidos) {
        filtroActual.value = filtro
    }

    /** Lleva el pedido a su siguiente etapa (listo, en camino con un repartidor o entregado). */
    fun actualizar(idPedido: Int) = conProgreso(MENSAJE_ACTUALIZANDO) {
        val pedido: FichaPedido = pedidoRepositorio.actualizarEstado(idPedido)
        _destacado.value = idPedido
        val repartidor: String = if (pedido.enCamino) " con ${pedido.repartidor}" else ""
        Aviso("Pedido #$idPedido de ${pedido.cliente.nombre}: ${pedido.estadoVisible.lowercase()}$repartidor")
    }

    fun cancelar(idPedido: Int) = conProgreso(MENSAJE_CANCELANDO) {
        pedidoRepositorio.cancelar(idPedido)
        if (_destacado.value == idPedido) _destacado.value = null
        Aviso("Pedido #$idPedido cancelado; sus ingredientes volvieron al inventario")
    }

    /** Resalta el pedido [idPedido] y avisa su estado, o avisa que no existe (por ejemplo, un enlace antiguo). */
    fun mostrarPedido(idPedido: Int) {
        viewModelScope.launch {
            pedidoRepositorio.cargar()
            val pedido: FichaPedido? = pedidoRepositorio.pedidos.value.find { it.id == idPedido }
            if (pedido == null) {
                _destacado.value = null
                avisar(Aviso("No se encontró el pedido #$idPedido", esError = true))
            } else {
                // Si el filtro actual lo oculta, se quita el filtro para que el pedido se vea.
                if (!filtroActual.value.aplicar(listOf(pedido)).any()) filtroActual.value = FiltroPedidos(orden = filtroActual.value.orden)
                _destacado.value = idPedido
                avisar(Aviso("Pedido #$idPedido de ${pedido.cliente.nombre}: ${pedido.estadoVisible.lowercase()}"))
            }
        }
    }
}
