package com.example.pizzeriaapp.modelo

// Criterios para filtrar y ordenar las listas de pedidos y de clientes. Son data classes inmutables: la
// pantalla guarda el filtro elegido y lo aplica a la lista que expone el repositorio.

/** Filtro por estado de los pedidos. [TODOS] no filtra. */
enum class FiltroEstado(val nombreVisible: String) {
    TODOS("Todos"),
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    ;

    fun incluye(pedido: FichaPedido): Boolean = when (this) {
        TODOS -> true
        EN_PREPARACION -> !pedido.entregado && pedido.estado == EstadoPedido.EN_PREPARACION
        LISTO -> !pedido.entregado && pedido.estado == EstadoPedido.LISTO
        EN_CAMINO -> pedido.enCamino
        ENTREGADO -> pedido.entregado
    }
}

enum class OrdenPedidos(val nombreVisible: String) {
    MAS_RECIENTES("Más recientes"),
    MAS_ANTIGUOS("Más antiguos"),
    MAYOR_TOTAL("Mayor total"),
}

/** Filtro de la lista de pedidos: por estado, por texto (cliente, número o productos) y con un orden. */
data class FiltroPedidos(
    val estado: FiltroEstado = FiltroEstado.TODOS,
    val texto: String = "",
    val orden: OrdenPedidos = OrdenPedidos.MAS_RECIENTES,
) {
    /** ¿Hay algún filtro que oculte pedidos? (el orden no cuenta) */
    val activo: Boolean
        get() = estado != FiltroEstado.TODOS || texto.isNotBlank()

    fun aplicar(pedidos: List<FichaPedido>): List<FichaPedido> {
        val buscado: String = texto.trim().removePrefix("#")
        val filtrados: List<FichaPedido> = pedidos.filter { pedido ->
            estado.incluye(pedido) && (
                buscado.isEmpty() ||
                    pedido.cliente.nombre.contains(buscado, ignoreCase = true) ||
                    pedido.detalle.contains(buscado, ignoreCase = true) ||
                    pedido.id.toString() == buscado
                )
        }
        return when (orden) {
            OrdenPedidos.MAS_RECIENTES -> filtrados.sortedWith(compareByDescending<FichaPedido> { it.fecha }.thenByDescending { it.id })
            OrdenPedidos.MAS_ANTIGUOS -> filtrados.sortedWith(compareBy<FichaPedido> { it.fecha }.thenBy { it.id })
            OrdenPedidos.MAYOR_TOTAL -> filtrados.sortedWith(compareByDescending<FichaPedido> { it.total }.thenByDescending { it.id })
        }
    }
}

enum class OrdenClientes(val nombreVisible: String) {
    NOMBRE("Nombre (A-Z)"),
    RECIENTES("Más recientes"),
    MAS_PEDIDOS("Más pedidos"),
}

/** Filtro de la lista de clientes: búsqueda por nombre, email, teléfono o dirección, y orden. */
data class FiltroClientes(
    val texto: String = "",
    val orden: OrdenClientes = OrdenClientes.NOMBRE,
) {
    fun aplicar(clientes: List<FichaCliente>): List<FichaCliente> {
        val buscado: String = texto.trim()
        val filtrados: List<FichaCliente> = if (buscado.isEmpty()) {
            clientes
        } else {
            clientes.filter { cliente ->
                listOf(cliente.nombre, cliente.email, cliente.telefono, cliente.direccion).any { it.contains(buscado, ignoreCase = true) }
            }
        }
        return when (orden) {
            OrdenClientes.NOMBRE -> filtrados.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.nombre })
            OrdenClientes.RECIENTES -> filtrados.sortedByDescending { it.id }
            OrdenClientes.MAS_PEDIDOS -> filtrados.sortedWith(compareByDescending<FichaCliente> { it.totalPedidos }.thenBy { it.nombre })
        }
    }
}
