package com.example.pizzeriaapp.ui.registro

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.repositorio.ClienteRepositorio
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import com.example.pizzeriaapp.util.ErrorNegocio
import com.example.pizzeriaapp.util.Formato
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/** Lo que el usuario escribió en el formulario de registro de cliente. */
data class FormularioCliente(
    val nombre: String = "",
    val email: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val password: String = "",
) {
    /** No muestra la contraseña (por ejemplo, si el formulario aparece en un log). */
    override fun toString(): String = "FormularioCliente(nombre=$nombre, email=$email, telefono=$telefono, direccion=$direccion)"
}

/**
 * Lógica de presentación de los formularios de registro: el de clientes (estado del formulario,
 * registro y advertencias) y el de pedidos (cliente elegido, catálogo para pedir y pedidos realizados).
 */
class RegistroViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val productoRepositorio: ProductoRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        const val MENSAJE_REGISTRANDO = "Registrando cliente..."
        const val MENSAJE_PEDIDO = "Procesando pedido..."

        fun factory(repositorios: ContenedorRepositorios): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RegistroViewModel(repositorios.clienteRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio)
            }
        }
    }

    // ------------------------------------------------------------------------------- Registro de clientes

    private val _formulario: MutableLiveData<FormularioCliente> = MutableLiveData(FormularioCliente())
    val formulario: LiveData<FormularioCliente> = _formulario

    private val _clientes: MutableLiveData<List<Cliente>> = MutableLiveData(emptyList())
    val clientes: LiveData<List<Cliente>> = _clientes

    // -------------------------------------------------------------------------------- Registro de pedidos

    /** Id del cliente elegido en la pantalla de pedidos; null para usar el último registrado. */
    private val idClienteElegido: MutableStateFlow<Int?> = MutableStateFlow(null)

    private val _clienteSeleccionado: MutableLiveData<Cliente?> = MutableLiveData(null)
    /** A nombre de quién se registran los pedidos: el elegido o, por defecto, el último cliente registrado. */
    val clienteSeleccionado: LiveData<Cliente?> = _clienteSeleccionado

    private val _catalogo: MutableLiveData<List<ProductoDisponible>> = MutableLiveData(emptyList())
    val catalogo: LiveData<List<ProductoDisponible>> = _catalogo

    private val _pedidos: MutableLiveData<List<Pedido>> = MutableLiveData(emptyList())
    val pedidos: LiveData<List<Pedido>> = _pedidos

    val promocionVigente: Boolean = productoRepositorio.promocionVigente()

    init {
        observar(clienteRepositorio.clientes, _clientes)
        observar(pedidoRepositorio.pedidos, _pedidos)
        observar(productoRepositorio.catalogo, _catalogo)
        observar(
            combine(clienteRepositorio.clientes, idClienteElegido) { clientes, id -> clientes.find { it.id == id } ?: clientes.lastOrNull() },
            _clienteSeleccionado,
        )
        conProgreso(MENSAJE_CARGANDO) {
            clienteRepositorio.cargar()
            pedidoRepositorio.cargar()
            productoRepositorio.cargar()
            null
        }
    }

    fun actualizarFormulario(formulario: FormularioCliente) {
        _formulario.value = formulario
    }

    /** Registra al cliente del formulario; si lo logra, limpia el formulario y avisa si se corrigió algún dato. */
    fun registrarCliente() = conProgreso(MENSAJE_REGISTRANDO) {
        val datos: FormularioCliente = _formulario.value ?: FormularioCliente()
        val cliente: Cliente = clienteRepositorio.registrar(datos.nombre, datos.email, datos.password, datos.telefono, datos.direccion)
        _formulario.value = FormularioCliente()
        Aviso("Cliente ${cliente.nombre} registrado${advertencias(cliente)}")
    }

    fun seleccionarCliente(cliente: Cliente) {
        idClienteElegido.value = cliente.id
    }

    /** Realiza un pedido de una unidad de [producto] a nombre del [clienteSeleccionado]. */
    fun pedir(producto: Producto) = conProgreso(MENSAJE_PEDIDO) {
        val cliente: Cliente = _clienteSeleccionado.value ?: throw ErrorNegocio("Elige un cliente antes de hacer un pedido")
        val pedido: Pedido = pedidoRepositorio.realizarPedido(cliente, producto)
        Aviso("Pedido #${pedido.id} de ${cliente.nombre} confirmado: ${producto.nombre} · total ${Formato.precio(pedido.total)}")
    }

    /** Explica qué datos de contacto se reemplazaron por el valor predeterminado por no ser válidos. */
    private fun advertencias(cliente: Cliente): String {
        val advertencias: List<String> = buildList {
            if (cliente.email == ContactoPredeterminado.EMAIL) add("el email no era válido y se guardó ${cliente.email}")
            if (cliente.telefono == ContactoPredeterminado.TELEFONO) add("el teléfono no era válido y se guardó ${cliente.telefono}")
        }
        return if (advertencias.isEmpty()) "" else " (${advertencias.joinToString("; ")})"
    }
}
