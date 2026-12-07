package com.example.pizzeriaapp.modelo

/**
 * Producto del catálogo junto con las [unidades] que se pueden preparar con el stock actual.
 * Concentra la regla de disponibilidad para que la vista solo muestre [disponibilidad] y [agotado].
 */
data class ProductoDisponible(val producto: Producto, val unidades: Int) {

    companion object {
        /** Con esta cantidad de unidades o menos se avisa que quedan pocas. */
        const val UMBRAL_STOCK_BAJO = 5
    }

    init {
        require(unidades >= 0) { "Las unidades disponibles no pueden ser negativas ($unidades)" }
    }

    val agotado: Boolean
        get() = unidades == 0

    /** Texto para el catálogo: agotado, stock bajo o unidades que se pueden preparar. */
    val disponibilidad: String
        get() = when {
            agotado -> "AGOTADO"
            unidades <= UMBRAL_STOCK_BAJO -> "¡Quedan $unidades!"
            else -> "stock: $unidades"
        }
}
