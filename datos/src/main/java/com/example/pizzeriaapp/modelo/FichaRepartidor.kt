package com.example.pizzeriaapp.modelo

/** Foto inmutable de un repartidor para el seguimiento (ver [FichaPedido] sobre por qué no se usa la entidad). */
data class FichaRepartidor(
    val id: Int,
    val nombre: String,
    val telefono: String,
    val distanciaKm: Double,
    val disponible: Boolean,
    /** Pedido que lleva en este momento, o null si está libre. */
    val pedidoEnCurso: FichaPedido?,
) {
    companion object {
        fun de(repartidor: Repartidor, pedidos: List<FichaPedido>): FichaRepartidor = FichaRepartidor(
            id = repartidor.id,
            nombre = repartidor.nombre,
            telefono = repartidor.telefono,
            distanciaKm = repartidor.distanciaKm,
            disponible = repartidor.disponible,
            pedidoEnCurso = pedidos.find { it.enCamino && it.repartidor == repartidor.nombre },
        )
    }

    val estadoVisible: String
        get() = pedidoEnCurso?.let { "En reparto: pedido #${it.id} para ${it.cliente.nombre}" } ?: "Disponible"
}
