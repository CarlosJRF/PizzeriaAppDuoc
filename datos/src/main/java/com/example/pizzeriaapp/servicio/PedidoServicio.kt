package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.fuente.PedidosEnMemoria
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.util.ErrorNegocio
import com.example.pizzeriaapp.util.Formato
import com.example.pizzeriaapp.util.Validaciones
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

/** [reloj] da la fecha de los pedidos; en los tests se fija para no depender del día (promociones por fecha). */
class PedidoServicio(
    private val pedidos: PedidosEnMemoria,
    private val inventario: InventarioServicio,
    private val reloj: Clock = Clock.systemDefaultZone(),
) {

    /** Devuelve el carrito (pedido sin confirmar) del usuario, o crea uno nuevo si no tiene. */
    fun pedidoActual(cliente: Cliente): Pedido =
        pedidosDe(cliente).find { it.estado == null }
            ?: Pedido(pedidos.siguienteId(), cliente, LocalDateTime.now(reloj)).also { pedidos.guardar(it) }

    /** Unidades que todavía se pueden agregar: lo que alcanza con los ingredientes que no usa ya el pedido. */
    fun disponibleParaAgregar(pedido: Pedido, producto: Producto): Int =
        inventario.unidadesDisponibles(producto, inventario.necesarios(pedido.cantidades))

    /** Lanza ErrorNegocio con los ingredientes insuficientes si no se pueden agregar [cantidad] unidades. */
    fun verificarDisponibilidad(pedido: Pedido, producto: Producto, cantidad: Int) {
        if (cantidad <= disponibleParaAgregar(pedido, producto)) return
        val faltantes: List<IngredienteFaltante> =
            inventario.evaluarDisponibilidad(pedido.cantidades + (producto to pedido.cantidadDe(producto) + cantidad))
        throw ErrorNegocio("No se puede agregar $cantidad x ${producto.nombre}.\n${inventario.mensajeFaltantes(faltantes)}")
    }

    fun agregarProducto(pedido: Pedido, producto: Producto, cantidad: Int) {
        validarCarrito(pedido)
        Validaciones.validarCantidad(cantidad)
        verificarDisponibilidad(pedido, producto, cantidad)
        pedido.agregar(producto, cantidad)
    }

    fun quitarProducto(pedido: Pedido, producto: Producto, cantidad: Int) {
        validarCarrito(pedido)
        if (cantidad <= 0) throw ErrorNegocio("La cantidad debe ser mayor a 0")
        if (pedido.cantidadDe(producto) == 0) throw ErrorNegocio("El producto no está en el pedido")
        pedido.quitar(producto, cantidad)
    }

    /**
     * Descuenta los ingredientes (una sola verificación, todo o nada) y deja el pedido en preparación.
     * Las [notas] en blanco se guardan como null.
     */
    fun confirmar(pedido: Pedido, notas: String? = null) {
        validarCarrito(pedido)
        if (pedido.estaVacio) throw ErrorNegocio("No se puede confirmar un pedido vacío")
        val total: Int = try {
            pedido.total
        } catch (e: IllegalArgumentException) {
            throw ErrorNegocio(e.message ?: "Costo de pedido no válido")
        }
        if (total <= 0) throw ErrorNegocio("Costo de pedido no válido (${Formato.precio(total)})")

        pedido.registrarNotas(notas)

        try {
            inventario.descontar(pedido.cantidades)
        } catch (e: StockInsuficiente) {
            throw ErrorNegocio("No se pudo confirmar el pedido #${pedido.id}.\n${e.message}")
        }
        pedido.cambiarEstado(EstadoPedido.EN_PREPARACION)
    }

    /** Pasa un pedido en preparación a Listo. Para salir En camino se asigna un repartidor (RepartoServicio). */
    fun marcarListo(pedido: Pedido) {
        when (pedido.estado) {
            null -> throw ErrorNegocio("El pedido #${pedido.id} aún no está confirmado")
            EstadoPedido.EN_PREPARACION -> pedido.cambiarEstado(EstadoPedido.LISTO)
            EstadoPedido.LISTO, EstadoPedido.EN_CAMINO ->
                throw ErrorNegocio("El pedido #${pedido.id} ya está ${pedido.estadoVisible.lowercase()}")
        }
    }

    /** Elimina el pedido; si estaba en preparación, devuelve los ingredientes al inventario. */
    fun cancelar(pedido: Pedido) {
        when (pedido.estado) {
            null -> Unit
            EstadoPedido.EN_PREPARACION -> inventario.devolver(pedido.cantidades)
            EstadoPedido.LISTO, EstadoPedido.EN_CAMINO ->
                throw ErrorNegocio("El pedido #${pedido.id} ya está ${pedido.estadoVisible.lowercase()} y no se puede cancelar")
        }
        pedidos.eliminar(pedido.id)
    }

    fun buscarPedido(id: Int): Pedido =
        pedidos.buscarPorId(id) ?: throw ErrorNegocio("No existe un pedido con id $id")

    fun pedidosDe(cliente: Cliente): List<Pedido> = pedidos.listarPorCliente(cliente.id)

    /** Pedidos confirmados del cliente que todavía no se entregan (en preparación, listos o en camino). */
    fun pedidosEnCurso(idCliente: Int): List<Pedido> =
        pedidos.listarPorCliente(idCliente).filter { it.estado != null && !it.entregado }

    /** Después de editar un cliente, sus pedidos (también los entregados) muestran los datos nuevos. */
    fun actualizarCliente(cliente: Cliente) {
        pedidos.listarPorCliente(cliente.id).forEach { it.cliente = cliente }
    }

    /** Descarta el carrito sin confirmar del cliente, si tiene (por ejemplo, al eliminar al cliente). */
    fun descartarCarrito(idCliente: Int) {
        pedidos.listarPorCliente(idCliente).filter { it.estado == null }.forEach { cancelar(it) }
    }

    /** Todos los pedidos confirmados (sin carritos). */
    fun todosLosPedidos(): List<Pedido> = pedidos.listar().filter { it.estado != null }

    /** Pedidos confirmados en la fecha indicada, como arreglo para el reporte diario. */
    fun pedidosDelDia(fecha: LocalDate = LocalDate.now(reloj)): Array<Pedido> =
        todosLosPedidos().filter { it.fecha.toLocalDate() == fecha }.toTypedArray()

    private fun validarCarrito(pedido: Pedido) {
        if (pedido.estado != null) {
            throw ErrorNegocio("El pedido #${pedido.id} ya está confirmado (${pedido.estadoVisible.lowercase()})")
        }
    }
}
