package com.example.pizzeriaapp.ui

/**
 * Pantallas de la app. Cada una vive en su propia Activity (módulo :app); la vista solo avisa a qué
 * pantalla quiere ir y la Activity la abre con un intent explícito.
 */
enum class Pantalla(val titulo: String) {
    INICIO("Pizzería"),
    NUEVO_PEDIDO("Nuevo pedido"),
    PEDIDOS("Pedidos"),
    CLIENTES("Clientes"),
    REPARTIDORES("Repartidores"),
    PRODUCTOS("Productos"),
}
