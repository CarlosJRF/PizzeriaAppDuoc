package com.example.pizzeriaapp.modelo

/**
 * Promoción de temporada que declara un tipo de producto (pizzas y combos).
 * Es una clase de datos y no una anotación leída con reflection: en Android la reflection
 * es lenta y R8 puede eliminar la metadata en el build release.
 */
data class Promocionable(
    /** Porcentaje de descuento sobre el precio del producto mientras la promoción está vigente. */
    val porcentaje: Int,
    val descripcion: String,
)
