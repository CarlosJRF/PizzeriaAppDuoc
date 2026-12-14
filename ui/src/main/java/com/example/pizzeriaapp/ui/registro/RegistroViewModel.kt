package com.example.pizzeriaapp.ui.registro

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.FichaPedido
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
 * registro y advertencias) y el de pedidos (cliente, producto, cantidad y notas, validados en tiempo real).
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

    // -------------------------------------------------------------------------------- Formulario de pedido

    private val formularioPedidoActual: MutableStateFlow<FormularioPedido> = MutableStateFlow(FormularioPedido())

    private val _formularioPedido: MutableLiveData<FormularioPedido> = MutableLiveData(FormularioPedido())
    val formularioPedido: LiveData<FormularioPedido> = _formularioPedido

    private val _validacionPedido: MutableLiveData<ValidacionPedido> = MutableLiveData(ValidacionPedido())
    /** Errores de cada campo y total del pedido; se recalcula en cada cambio (validación en tiempo real). */
    val validacionPedido: LiveData<ValidacionPedido> = _validacionPedido

    private val _catalogo: MutableLiveData<List<ProductoDisponible>> = MutableLiveData(emptyList())
    val catalogo: LiveData<List<ProductoDisponible>> = _catalogo

    private val _pedidoConfirmado: MutableLiveData<Int?> = MutableLiveData(null)
    /** Id del último pedido confirmado, para que la vista lo abra en el listado; null cuando ya se atendió. */
    val pedidoConfirmado: LiveData<Int?> = _pedidoConfirmado

    val promocionVigente: Boolean = productoRepositorio.promocionVigente()

    init {
        observar(clienteRepositorio.clientes, _clientes)
        observar(productoRepositorio.catalogo, _catalogo)
        observar(formularioPedidoActual, _formularioPedido)
        observar(
            combine(formularioPedidoActual, clienteRepositorio.clientes, productoRepositorio.catalogo) { formulario, clientes, catalogo ->
                formulario.validar(clientes, catalogo)
            },
            _validacionPedido,
        )
        conProgreso(MENSAJE_CARGANDO) {
            clienteRepositorio.cargar()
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

    fun actualizarPedido(formulario: FormularioPedido) {
        formularioPedidoActual.value = formulario
    }

    fun seleccionarCliente(cliente: Cliente) {
        actualizarPedido(formularioPedidoActual.value.copy(idCliente = cliente.id))
    }

    /** Confirma el pedido del formulario si es válido; si lo logra, limpia el formulario (conserva el cliente). */
    fun confirmarPedido() = conProgreso(MENSAJE_PEDIDO) {
        val formulario: FormularioPedido = formularioPedidoActual.value
        val validacion: ValidacionPedido = formulario.validar(clienteRepositorio.clientes.value, productoRepositorio.catalogo.value)
        val cliente: Cliente = validacion.cliente ?: throw ErrorNegocio(validacion.errorCliente ?: "Elige un cliente")
        val producto: ProductoDisponible = validacion.producto ?: throw ErrorNegocio("Elige un producto")
        validacion.errores.firstOrNull()?.let { throw ErrorNegocio(it) }
        val cantidad: Int = validacion.cantidad ?: throw ErrorNegocio("Ingresa la cantidad")

        val pedido: FichaPedido = pedidoRepositorio.realizarPedido(cliente, producto.producto, cantidad, validacion.notas)
        formularioPedidoActual.value = FormularioPedido(idCliente = formulario.idCliente)
        _pedidoConfirmado.value = pedido.id
        Aviso("Pedido #${pedido.id} de ${cliente.nombre} confirmado: ${pedido.detalle} · total ${Formato.precio(pedido.total)}")
    }

    /** La vista llama a esta función después de abrir el pedido confirmado. */
    fun confirmacionAtendida() {
        _pedidoConfirmado.value = null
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
