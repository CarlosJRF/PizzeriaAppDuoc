package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.Categoria
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.util.Formato
import java.time.LocalDate

/** Reporte de los pedidos del día: detalle de cada pedido y agrupación en completados y pendientes. */
object ReporteDiario {

    /** Listos o en camino: ya salieron de cocina. */
    fun completados(pedidos: Array<Pedido>): List<Pedido> =
        pedidos.filter { it.estado == EstadoPedido.LISTO || it.estado == EstadoPedido.EN_CAMINO }

    /** Todavía en preparación. */
    fun pendientes(pedidos: Array<Pedido>): List<Pedido> =
        pedidos.filter { it.estado == EstadoPedido.EN_PREPARACION }

    fun generar(pedidos: Array<Pedido>, fecha: LocalDate = LocalDate.now()): String = buildString {
        appendLine("Reporte del día ${Formato.dia(fecha)}: ${pedidos.size} pedido(s)")
        for (pedido in pedidos) {
            val (cliente: Cliente, productos: Map<Producto, Int>, total: Int) = pedido
            val pizzas: Map<Producto, Int> = productos.filterKeys { it.categoria == Categoria.PIZZA }
            val detallePizzas: String =
                if (pizzas.isEmpty()) "(sin pizzas)" else pizzas.entries.joinToString { "${it.value} x ${it.key.nombre}" }
            appendLine("#${pedido.id}  Cliente: ${cliente.nombre}")
            appendLine("    Pizzas: $detallePizzas")
            appendLine("    Total: ${Formato.precio(total)}  Estado: ${pedido.estadoVisible}")
        }
        val completados: List<Pedido> = completados(pedidos)
        val pendientes: List<Pedido> = pendientes(pedidos)
        appendLine("Completados (${completados.size}): ${numeros(completados)}")
        append("Pendientes (${pendientes.size}): ${numeros(pendientes)}")
    }

    private fun numeros(pedidos: List<Pedido>): String =
        if (pedidos.isEmpty()) "-" else pedidos.joinToString { "#${it.id}" }
}
