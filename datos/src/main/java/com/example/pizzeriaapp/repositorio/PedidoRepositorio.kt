package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.Producto
import kotlinx.coroutines.flow.StateFlow

/** Acceso a los pedidos para los ViewModels y los componentes de Android (ver [ClienteRepositorio] sobre el uso de interfaces). */
interface PedidoRepositorio {

    /** Pedidos confirmados, del más antiguo al más reciente. Vacío hasta que se cargan los datos. */
    val pedidos: StateFlow<List<FichaPedido>>

    /** Carga los datos si todavía no están cargados y actualiza [pedidos]. */
    suspend fun cargar()

    /**
     * Crea y confirma un pedido de [cantidad] x [producto] para [cliente]: verifica el stock y descuenta
     * los ingredientes. Lanza ErrorNegocio si no se puede; en ese caso no deja un carrito a medias.
     */
    suspend fun realizarPedido(cliente: Cliente, producto: Producto, cantidad: Int = 1, notas: String? = null): FichaPedido

    /**
     * Lleva el pedido a su siguiente etapa: En preparación -> Listo -> En camino (con el repartidor disponible
     * más cercano) -> Entregado. Lanza ErrorNegocio si no existe, ya fue entregado o no hay repartidores.
     */
    suspend fun actualizarEstado(idPedido: Int): FichaPedido

    /** Registra la entrega de un pedido en camino (lo usa el servicio de seguimiento al terminar el reparto). */
    suspend fun entregar(idPedido: Int): FichaPedido

    /** Cancela un pedido en preparación y devuelve sus ingredientes al inventario. Lanza ErrorNegocio si no se puede. */
    suspend fun cancelar(idPedido: Int)
}
