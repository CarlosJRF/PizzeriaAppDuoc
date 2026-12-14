package com.example.pizzeriaapp.ui.inicio

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.repositorio.ClienteRepositorio
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import kotlinx.coroutines.flow.combine

/** Resumen de los datos registrados que se muestra en la pantalla de inicio. */
data class ResumenSistema(
    val totalClientes: Int,
    val totalPedidos: Int,
    /** Nombre del último cliente registrado, o null si todavía no hay clientes. */
    val ultimoCliente: String?,
) {
    companion object {
        fun de(clientes: List<Cliente>, pedidos: List<FichaPedido>): ResumenSistema =
            ResumenSistema(totalClientes = clientes.size, totalPedidos = pedidos.size, ultimoCliente = clientes.lastOrNull()?.nombre)
    }

    val mensaje: String
        get() = "Clientes registrados: $totalClientes · Pedidos realizados: $totalPedidos · " +
            "Último cliente: ${ultimoCliente ?: "ninguno"}"
}

/**
 * Datos de la pantalla de inicio: el resumen de clientes y pedidos (que se actualiza solo cuando cambian
 * los repositorios) y si hay una promoción vigente. Al crearse carga los datos de la app.
 */
class MainViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    productoRepositorio: ProductoRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        const val MENSAJE_RESUMEN = "Generando resumen..."

        fun factory(repositorios: ContenedorRepositorios): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(repositorios.clienteRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio)
            }
        }
    }

    private val _resumen: MutableLiveData<ResumenSistema?> = MutableLiveData(null)
    /** null hasta que terminan de cargarse los datos. */
    val resumen: LiveData<ResumenSistema?> = _resumen

    val promocionVigente: Boolean = productoRepositorio.promocionVigente()

    init {
        conProgreso(MENSAJE_CARGANDO) {
            cargarDatos()
            observar(combine(clienteRepositorio.clientes, pedidoRepositorio.pedidos) { clientes, pedidos -> ResumenSistema.de(clientes, pedidos) }, _resumen)
            null
        }
    }

    /** Vuelve a leer los datos y muestra el resumen como aviso. */
    fun generarResumen() = conProgreso(MENSAJE_RESUMEN) {
        cargarDatos()
        Aviso(ResumenSistema.de(clienteRepositorio.clientes.value, pedidoRepositorio.pedidos.value).mensaje)
    }

    private suspend fun cargarDatos() {
        clienteRepositorio.cargar()
        pedidoRepositorio.cargar()
    }
}
