package com.example.pizzeriaapp.ui

/**
 * Pantallas de la app. Cada una vive en su propia Activity (módulo :app); la vista solo avisa a qué
 * pantalla quiere ir y la Activity la abre con un intent explícito. El inicio de sesión no es una
 * [Pantalla] del menú: es la puerta de entrada (LoginActivity).
 */
enum class Pantalla(val titulo: String) {
    INICIO("Pizzería"),
    NUEVO_PEDIDO("Nuevo pedido"),
    PEDIDOS("Pedidos"),
    CLIENTES("Clientes"),
    REPARTIDORES("Repartidores"),
    PRODUCTOS("Productos"),

    /** Portal del cliente: el estado y el historial de sus propios pedidos. */
    MIS_PEDIDOS("Mis pedidos"),
    ;

    companion object {
        /** Secciones del menú para el personal autorizado. */
        val SECCIONES_PERSONAL: List<Pantalla> = listOf(INICIO, NUEVO_PEDIDO, PEDIDOS, CLIENTES, REPARTIDORES, PRODUCTOS)

        /** Secciones del menú para un cliente. */
        val SECCIONES_CLIENTE: List<Pantalla> = listOf(MIS_PEDIDOS)
    }
}
