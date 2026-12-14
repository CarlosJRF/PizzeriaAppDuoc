package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.util.Formato

/**
 * Formato en que se comparten los pedidos con otras aplicaciones: las columnas del Content Provider
 * (una fila por pedido) y el CSV que se genera a partir de ellas para la gestión externa.
 */
object ExportacionPedidos {

    const val ID = "_id" // nombre estándar de Android para la clave de una fila
    const val CLIENTE = "cliente"
    const val EMAIL = "email"
    const val TELEFONO = "telefono"
    const val DIRECCION = "direccion"
    const val DETALLE = "detalle"
    const val UNIDADES = "unidades"
    const val TOTAL = "total"
    const val ESTADO = "estado"
    const val REPARTIDOR = "repartidor"
    const val FECHA = "fecha"

    val COLUMNAS: List<String> = listOf(ID, CLIENTE, EMAIL, TELEFONO, DIRECCION, DETALLE, UNIDADES, TOTAL, ESTADO, REPARTIDOR, FECHA)

    /** Valores de [pedido] en el orden de [COLUMNAS]. */
    fun fila(pedido: FichaPedido): List<Any?> = listOf(
        pedido.id,
        pedido.cliente.nombre,
        pedido.cliente.email,
        pedido.cliente.telefono,
        pedido.cliente.direccion,
        pedido.detalle,
        pedido.unidades,
        pedido.total,
        pedido.estadoVisible,
        pedido.repartidor,
        Formato.fecha(pedido.fecha),
    )

    /** CSV con encabezado; los valores con comas, comillas o saltos de línea van entre comillas. */
    fun csv(columnas: List<String>, filas: List<List<Any?>>): String =
        (listOf(columnas) + filas).joinToString("\n") { fila -> fila.joinToString(",") { celda(it) } }

    private fun celda(valor: Any?): String {
        val texto: String = valor?.toString() ?: ""
        return if (texto.any { it == ',' || it == '"' || it == '\n' }) "\"${texto.replace("\"", "\"\"")}\"" else texto
    }
}
