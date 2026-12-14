package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.FichaRepartidor
import kotlinx.coroutines.flow.StateFlow

/** Seguimiento de los repartidores (ver [ClienteRepositorio] sobre el uso de interfaces). */
interface RepartidorRepositorio {

    /** Repartidores con su disponibilidad y el pedido que llevan. Vacío hasta que se cargan los datos. */
    val repartidores: StateFlow<List<FichaRepartidor>>

    /** Carga los datos si todavía no están cargados y actualiza [repartidores]. */
    suspend fun cargar()
}
