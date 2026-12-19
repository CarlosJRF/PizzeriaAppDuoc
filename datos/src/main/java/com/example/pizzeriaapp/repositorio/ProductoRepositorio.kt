package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.ProductoDisponible
import kotlinx.coroutines.flow.StateFlow

/** Acceso al catálogo de productos para los ViewModels (ver [ClienteRepositorio] sobre el uso de interfaces). */
interface ProductoRepositorio {

    /** Catálogo con la disponibilidad de cada producto según el stock actual. Vacío hasta que se cargan los datos. */
    val catalogo: StateFlow<List<ProductoDisponible>>

    /** Carga los datos si todavía no están cargados y actualiza [catalogo]. */
    suspend fun cargar()

    /** ¿Está vigente hoy la promoción de temporada? */
    fun promocionVigente(): Boolean

    /** Texto de la notificación de promociones para los clientes, o null si hoy no hay ninguna. */
    fun mensajePromocion(): String? = null
}
