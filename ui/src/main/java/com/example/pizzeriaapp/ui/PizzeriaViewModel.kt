package com.example.pizzeriaapp.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.ContactoPredeterminado
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.servicio.Pizzeria
import com.example.pizzeriaapp.servicio.ProductoDisponible
import com.example.pizzeriaapp.servicio.ResumenSistema
import com.example.pizzeriaapp.util.ErrorNegocio
import com.example.pizzeriaapp.util.Formato
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Pantallas de la app; el menú de la barra superior navega entre ellas. */
enum class Pantalla(val titulo: String) {
    INICIO("Pizzería"),
    CLIENTES("Clientes"),
    PRODUCTOS("Productos"),
    PEDIDOS("Pedidos"),
}

/** Mensaje de una sola vez para el usuario (se muestra en un Snackbar y luego se descarta). */
data class Aviso(val texto: String, val esError: Boolean = false)

/**
 * Conecta la lógica de [Pizzeria] (módulo :datos) con las pantallas de Compose mediante [LiveData].
 *
 * Al crearse carga los datos con [crearPizzeria] fuera del hilo principal; mientras tanto, y durante cada
 * operación, [progreso] tiene el mensaje a mostrar ("Cargando datos...", "Generando resumen...", etc.)
 * y vuelve a null al terminar. El indicador se mantiene al menos [tiempoMinimoProgresoMs] para que no
 * parpadee cuando la operación es muy rápida.
 */
class PizzeriaViewModel(
    private val crearPizzeria: suspend () -> Pizzeria,
    private val tiempoMinimoProgresoMs: Long = 600,
) : ViewModel() {

    companion object {
        const val MENSAJE_CARGANDO = "Cargando datos..."
        const val MENSAJE_RESUMEN = "Generando resumen..."
        const val MENSAJE_REGISTRANDO = "Registrando cliente..."
        const val MENSAJE_PEDIDO = "Procesando pedido..."

        fun factory(crearPizzeria: suspend () -> Pizzeria): ViewModelProvider.Factory = viewModelFactory {
            initializer { PizzeriaViewModel(crearPizzeria) }
        }
    }

    private var pizzeria: Pizzeria? = null

    private val _pantalla: MutableLiveData<Pantalla> = MutableLiveData(Pantalla.INICIO)
    val pantalla: LiveData<Pantalla> = _pantalla

    private val _progreso: MutableLiveData<String?> = MutableLiveData(null)
    /** Mensaje de la operación en curso, o null si no hay ninguna. */
    val progreso: LiveData<String?> = _progreso

    private val _resumen: MutableLiveData<ResumenSistema?> = MutableLiveData(null)
    /** null hasta que terminan de cargarse los datos. */
    val resumen: LiveData<ResumenSistema?> = _resumen

    private val _catalogo: MutableLiveData<List<ProductoDisponible>> = MutableLiveData(emptyList())
    val catalogo: LiveData<List<ProductoDisponible>> = _catalogo

    private val _clientes: MutableLiveData<List<Cliente>> = MutableLiveData(emptyList())
    val clientes: LiveData<List<Cliente>> = _clientes

    private val _pedidos: MutableLiveData<List<Pedido>> = MutableLiveData(emptyList())
    val pedidos: LiveData<List<Pedido>> = _pedidos

    private val _aviso: MutableLiveData<Aviso?> = MutableLiveData(null)
    val aviso: LiveData<Aviso?> = _aviso

    val promocionVigente: Boolean = Promociones.vigente(LocalDate.now())

    init {
        conProgreso(MENSAJE_CARGANDO) {
            val cargada: Pizzeria = crearPizzeria()
            pizzeria = cargada
            observar(cargada.resumen, _resumen)
            observar(cargada.catalogo, _catalogo)
            observar(cargada.listadoClientes, _clientes)
            observar(cargada.pedidos, _pedidos)
            null
        }
    }

    fun navegarA(destino: Pantalla) {
        _pantalla.value = destino
    }

    /** Vuelve al inicio; devuelve false si ya estaba ahí (para que el botón Atrás cierre la app). */
    fun volver(): Boolean {
        if (_pantalla.value == Pantalla.INICIO) return false
        _pantalla.value = Pantalla.INICIO
        return true
    }

    fun generarResumen() = conProgreso(MENSAJE_RESUMEN) {
        val resumen: ResumenSistema = requierePizzeria().generarResumen()
        Aviso(resumen.mensaje)
    }

    /** Registra un cliente; si lo logra llama a [alRegistrar] (por ejemplo, para limpiar el formulario). */
    fun registrarCliente(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        direccion: String,
        alRegistrar: () -> Unit = {},
    ) = conProgreso(MENSAJE_REGISTRANDO) {
        val cliente: Cliente = requierePizzeria().registrarCliente(nombre, email, password, telefono, direccion)
        alRegistrar()
        val advertencias: List<String> = buildList {
            if (cliente.email == ContactoPredeterminado.EMAIL) add("el email no era válido y se guardó ${cliente.email}")
            if (cliente.telefono == ContactoPredeterminado.TELEFONO) add("el teléfono no era válido y se guardó ${cliente.telefono}")
        }
        val detalle: String = if (advertencias.isEmpty()) "" else " (${advertencias.joinToString("; ")})"
        Aviso("Cliente ${cliente.nombre} registrado$detalle")
    }

    /** Realiza un pedido de una unidad de [producto] a nombre de [cliente]. */
    fun pedir(cliente: Cliente?, producto: Producto) = conProgreso(MENSAJE_PEDIDO) {
        if (cliente == null) throw ErrorNegocio("Elige un cliente antes de hacer un pedido")
        val pedido: Pedido = requierePizzeria().realizarPedido(cliente, producto)
        Aviso("Pedido #${pedido.id} de ${cliente.nombre} confirmado: ${producto.nombre} · total ${Formato.precio(pedido.total)}")
    }

    fun avisoMostrado() {
        _aviso.value = null
    }

    private fun requierePizzeria(): Pizzeria =
        pizzeria ?: throw ErrorNegocio("Los datos todavía se están cargando")

    private fun <T> observar(origen: StateFlow<T>, destino: MutableLiveData<T>) {
        viewModelScope.launch { origen.collect { destino.value = it } }
    }

    /** Muestra [mensaje] mientras corre [operacion] (una a la vez) y publica el aviso que devuelva. */
    private fun conProgreso(mensaje: String, operacion: suspend () -> Aviso?) {
        if (_progreso.value != null) return
        _progreso.value = mensaje
        viewModelScope.launch {
            val inicio: Long = System.currentTimeMillis()
            val aviso: Aviso? = try {
                operacion()
            } catch (e: ErrorNegocio) {
                Aviso(e.message ?: "No se pudo completar la operación", esError = true)
            } catch (e: IllegalArgumentException) {
                Aviso(e.message ?: "Datos no válidos", esError = true)
            }
            val restante: Long = tiempoMinimoProgresoMs - (System.currentTimeMillis() - inicio)
            if (restante > 0) delay(restante)
            _progreso.value = null
            if (aviso != null) _aviso.value = aviso
        }
    }
}
