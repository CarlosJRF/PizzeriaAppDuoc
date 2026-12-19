package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FichaCliente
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
    suspend fun registrar(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        direccion: String,
        preferencias: String = "",
    ): Cliente

    /**
     * Fichas de los clientes con su historial de pedidos, del más antiguo al más reciente. A diferencia de
     * [clientes], cambia con cualquier dato editado (teléfono, dirección, preferencias) y con cada pedido.
     */
    val fichas: StateFlow<List<FichaCliente>>

    /** Edita los datos del cliente [id] (no su contraseña). Lanza ErrorNegocio si los datos no son válidos. */
    suspend fun actualizar(id: Int, nombre: String, email: String, telefono: String, direccion: String, preferencias: String): Cliente

    /** Elimina al cliente [id]. Lanza ErrorNegocio si tiene pedidos en curso. */
    suspend fun eliminar(id: Int)
}
