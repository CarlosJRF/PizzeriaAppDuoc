package com.example.pizzeriaapp.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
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
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Mensaje de una sola vez para el usuario (se muestra en un Snackbar y luego se descarta). */
data class Aviso(val texto: String, val esError: Boolean = false)

/**
 * Conecta la lógica de [Pizzeria] (módulo :datos) con las pantallas de Compose.
 * El resumen y el catálogo llegan como StateFlow y se exponen como [LiveData]; las operaciones
 * se lanzan en [viewModelScope] y la lógica las ejecuta fuera del hilo principal.
 */
class PizzeriaViewModel(private val pizzeria: Pizzeria) : ViewModel() {

    val resumen: LiveData<ResumenSistema> = pizzeria.resumen.asLiveData()
    val catalogo: LiveData<List<ProductoDisponible>> = pizzeria.catalogo.asLiveData()

    private val _ocupado: MutableLiveData<Boolean> = MutableLiveData(false)
    /** true mientras se registra un cliente o se procesa un pedido. */
    val ocupado: LiveData<Boolean> = _ocupado

    private val _aviso: MutableLiveData<Aviso?> = MutableLiveData(null)
    val aviso: LiveData<Aviso?> = _aviso

    val promocionVigente: Boolean = Promociones.vigente(LocalDate.now())

    /** Registra un cliente; si lo logra llama a [alRegistrar] (por ejemplo, para limpiar el formulario). */
    fun registrarCliente(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        direccion: String,
        alRegistrar: () -> Unit = {},
    ) = ejecutar {
        val cliente: Cliente = pizzeria.registrarCliente(nombre, email, password, telefono, direccion)
        alRegistrar()
        val advertencias: List<String> = buildList {
            if (cliente.email == ContactoPredeterminado.EMAIL) add("el email no era válido y se guardó ${cliente.email}")
            if (cliente.telefono == ContactoPredeterminado.TELEFONO) add("el teléfono no era válido y se guardó ${cliente.telefono}")
        }
        val detalle: String = if (advertencias.isEmpty()) "" else " (${advertencias.joinToString("; ")})"
        Aviso("Cliente ${cliente.nombre} registrado$detalle")
    }

    /** Realiza un pedido de una unidad de [producto] a nombre del último cliente registrado. */
    fun pedir(producto: Producto) = ejecutar {
        val cliente: Cliente = pizzeria.clientes().lastOrNull()
            ?: throw ErrorNegocio("Registra un cliente antes de hacer un pedido")
        val pedido: Pedido = pizzeria.realizarPedido(cliente, producto)
        Aviso("Pedido #${pedido.id} de ${cliente.nombre} confirmado: ${producto.nombre} · total ${Formato.precio(pedido.total)}")
    }

    fun avisoMostrado() {
        _aviso.value = null
    }

    private fun ejecutar(operacion: suspend () -> Aviso) {
        if (_ocupado.value == true) return
        _ocupado.value = true
        viewModelScope.launch {
            _aviso.value = try {
                operacion()
            } catch (e: ErrorNegocio) {
                Aviso(e.message ?: "No se pudo completar la operación", esError = true)
            } catch (e: IllegalArgumentException) {
                Aviso(e.message ?: "Datos no válidos", esError = true)
            } finally {
                _ocupado.value = false
            }
        }
    }

    companion object {
        fun factory(pizzeria: Pizzeria): ViewModelProvider.Factory = viewModelFactory {
            initializer { PizzeriaViewModel(pizzeria) }
        }
    }
}
