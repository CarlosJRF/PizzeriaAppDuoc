package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.Cliente
import kotlinx.coroutines.flow.StateFlow

/**
 * Acceso a los clientes para los ViewModels. Es una interfaz para que el ViewModel no dependa de dónde
 * se guardan los datos (lista en memoria hoy, una base de datos mañana) y se pueda probar con un doble.
 */
interface ClienteRepositorio {

    /** Clientes registrados, del más antiguo al más reciente. Vacío hasta que se cargan los datos. */
    val clientes: StateFlow<List<Cliente>>

    /** Carga los datos si todavía no están cargados y actualiza [clientes]. */
    suspend fun cargar()

    /**
     * Registra un cliente y lo agrega a [clientes]. Lanza ErrorNegocio si los datos no son válidos.
     * Un email o teléfono con formato inválido se reemplaza por el valor de ContactoPredeterminado.
     */
    suspend fun registrar(nombre: String, email: String, password: String, telefono: String, direccion: String): Cliente
}
