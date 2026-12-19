package com.example.pizzeriaapp.ui.registro

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.FichaCliente
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FiltroClientes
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
    /** Preferencias de compra: ingredientes que evita, forma de pago, horario de entrega, etc. */
    val preferencias: String = "",
) {
    companion object {
        /** Formulario con los datos actuales de un cliente, para editarlo (la contraseña no se edita aquí). */
        fun de(cliente: FichaCliente): FormularioCliente =
            FormularioCliente(cliente.nombre, cliente.email, cliente.telefono, cliente.direccion, preferencias = cliente.preferencias)
    }

    /** No muestra la contraseña (por ejemplo, si el formulario aparece en un log). */
    override fun toString(): String =
        "FormularioCliente(nombre=$nombre, email=$email, telefono=$telefono, direccion=$direccion, preferencias=$preferencias)"
}

/**
 * Lógica de presentación de la gestión de clientes (registrar, editar, eliminar, buscar, ordenar y ver el
 * historial de pedidos de cada uno) y del formulario de pedidos (cliente, producto, cantidad y notas,
 * validados en tiempo real).
 */
class RegistroViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val productoRepositorio: ProductoRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        const val MENSAJE_REGISTRANDO = "Registrando cliente..."
        const val MENSAJE_GUARDANDO = "Guardando cambios..."
        const val MENSAJE_ELIMINANDO = "Eliminando cliente..."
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

    private val _idEditando: MutableLiveData<Int?> = MutableLiveData(null)
    /** Id del cliente que se está editando en el formulario, o null si el formulario registra uno nuevo. */
    val idEditando: LiveData<Int?> = _idEditando

    private val filtroClientesActual: MutableStateFlow<FiltroClientes> = MutableStateFlow(FiltroClientes())

    private val _filtroClientes: MutableLiveData<FiltroClientes> = MutableLiveData(FiltroClientes())
    val filtroClientes: LiveData<FiltroClientes> = _filtroClientes

    private val _fichasVisibles: MutableLiveData<List<FichaCliente>> = MutableLiveData(emptyList())
    /** Clientes que cumplen el filtro (búsqueda), en el orden elegido. */
    val fichasVisibles: LiveData<List<FichaCliente>> = _fichasVisibles

    private val idHistorial: MutableStateFlow<Int?> = MutableStateFlow(null)

    private val _historial: MutableLiveData<FichaCliente?> = MutableLiveData(null)
    /** Cliente cuyo historial de pedidos está abierto, o null. Se actualiza si cambian sus pedidos. */
    val historial: LiveData<FichaCliente?> = _historial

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
        observar(filtroClientesActual, _filtroClientes)
        observar(combine(clienteRepositorio.fichas, filtroClientesActual) { fichas, filtro -> filtro.aplicar(fichas) }, _fichasVisibles)
        observar(combine(clienteRepositorio.fichas, idHistorial) { fichas, id -> fichas.find { it.id == id } }, _historial)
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
        val cliente: Cliente =
            clienteRepositorio.registrar(datos.nombre, datos.email, datos.password, datos.telefono, datos.direccion, datos.preferencias)
        _formulario.value = FormularioCliente()
        Aviso("Cliente ${cliente.nombre} registrado${advertencias(cliente)}")
    }

    /** Botón del formulario: registra un cliente nuevo o guarda los cambios del que se está editando. */
    fun guardarCliente() {
        val id: Int? = _idEditando.value
        if (id == null) registrarCliente() else actualizarCliente(id)
    }

    private fun actualizarCliente(id: Int) = conProgreso(MENSAJE_GUARDANDO) {
        val datos: FormularioCliente = _formulario.value ?: FormularioCliente()
        val cliente: Cliente =
            clienteRepositorio.actualizar(id, datos.nombre, datos.email, datos.telefono, datos.direccion, datos.preferencias)
        _idEditando.value = null
        _formulario.value = FormularioCliente()
        Aviso("Datos de ${cliente.nombre} actualizados${advertencias(cliente)}")
    }

    /** Carga los datos del cliente en el formulario para editarlos. */
    fun editarCliente(cliente: FichaCliente) {
        _idEditando.value = cliente.id
        _formulario.value = FormularioCliente.de(cliente)
    }

    fun cancelarEdicion() {
        _idEditando.value = null
        _formulario.value = FormularioCliente()
    }

    /** Elimina al cliente (la vista pide confirmación antes). Falla con un aviso si tiene pedidos en curso. */
    fun eliminarCliente(id: Int) = conProgreso(MENSAJE_ELIMINANDO) {
        val nombre: String = clienteRepositorio.fichas.value.find { it.id == id }?.nombre ?: "#$id"
        clienteRepositorio.eliminar(id)
        if (_idEditando.value == id) cancelarEdicion()
        if (idHistorial.value == id) idHistorial.value = null
        Aviso("Cliente $nombre eliminado")
    }

    fun actualizarFiltroClientes(filtro: FiltroClientes) {
        filtroClientesActual.value = filtro
    }

    fun verHistorial(idCliente: Int) {
        idHistorial.value = idCliente
    }

    fun cerrarHistorial() {
        idHistorial.value = null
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
