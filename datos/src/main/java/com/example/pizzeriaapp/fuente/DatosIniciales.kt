package com.example.pizzeriaapp.fuente

import com.example.pizzeriaapp.modelo.Acompanamiento
import com.example.pizzeriaapp.modelo.Administrador
import com.example.pizzeriaapp.modelo.Bebida
import com.example.pizzeriaapp.modelo.Combo
import com.example.pizzeriaapp.modelo.Pizza
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Repartidor
import com.example.pizzeriaapp.modelo.Tamano
import com.example.pizzeriaapp.util.Seguridad

/** Datos precargados en las fuentes locales al iniciar la app (no hay persistencia todavía). */
object DatosIniciales {
    val admin: Administrador = Administrador(
        id = 1,
        nombre = "Administrador",
        email = "admin@duocpizza.cl",
        passwordHash = Seguridad.hashPassword("admin123"),
    )

    /** Receta base (tamaño personal), en porciones de cada ingrediente. */
    private val base: Map<String, Int> = mapOf("Masa" to 1, "Salsa de tomate" to 1, "Queso mozzarella" to 1)
    private val margarita: Map<String, Int> = base + mapOf("Tomate" to 1, "Albahaca" to 1)
    private val pepperoni: Map<String, Int> = base + mapOf("Pepperoni" to 1)
    private val napolitana: Map<String, Int> = base + mapOf("Tomate" to 1, "Aceitunas" to 1, "Orégano" to 1)
    private val hawaiana: Map<String, Int> = base + mapOf("Jamón" to 1, "Piña" to 1)

    private fun pizza(id: Int, nombre: String, precio: Int, tamano: Tamano, receta: Map<String, Int>): Pizza =
        Pizza(id, nombre, precio, tamano, receta.mapValues { it.value * tamano.porciones })

    private val pizzas: List<Pizza> = listOf(
        pizza(1, "Margarita", 5990, Tamano.PERSONAL, margarita),
        pizza(2, "Margarita", 9990, Tamano.MEDIANA, margarita),
        pizza(3, "Margarita", 13990, Tamano.FAMILIAR, margarita),
        pizza(4, "Pepperoni", 6490, Tamano.PERSONAL, pepperoni),
        pizza(5, "Pepperoni", 10990, Tamano.MEDIANA, pepperoni),
        pizza(6, "Pepperoni", 14990, Tamano.FAMILIAR, pepperoni),
        pizza(7, "Napolitana", 6490, Tamano.PERSONAL, napolitana),
        pizza(8, "Napolitana", 10990, Tamano.MEDIANA, napolitana),
        pizza(9, "Napolitana", 14990, Tamano.FAMILIAR, napolitana),
        pizza(10, "Hawaiana", 6990, Tamano.PERSONAL, hawaiana),
        pizza(11, "Hawaiana", 11490, Tamano.MEDIANA, hawaiana),
        pizza(12, "Hawaiana", 15490, Tamano.FAMILIAR, hawaiana),
    )
    private val cocaCola: Bebida = Bebida(13, "Coca-Cola 1.5L", 2490)
    private val agua: Bebida = Bebida(15, "Agua mineral 500ml", 1290)
    private val palitos: Acompanamiento = Acompanamiento(16, "Palitos de ajo", 3490)

    private val combos: List<Combo> = listOf(
        Combo(18, "Combo Personal", 6490, mapOf(pizzas[0] to 1, agua to 1)),
        Combo(19, "Combo Familiar", 18990, mapOf(pizzas[5] to 1, cocaCola to 1, palitos to 1)),
    )

    val productos: List<Producto> = pizzas + listOf(
        cocaCola,
        Bebida(14, "Sprite 1.5L", 2490),
        agua,
        palitos,
        Acompanamiento(17, "Papas fritas", 2990),
    ) + combos

    /** Repartidores iniciales; cada llamada crea instancias nuevas porque su disponibilidad cambia al repartir. */
    val repartidores: List<Repartidor>
        get() = listOf(
            Repartidor(1, "Pedro Soto", "+56911111111", "pedro@duocpizza.cl", 2.5),
            Repartidor(2, "Camila Rojas", "+56922222222", "camila@duocpizza.cl", 0.8),
            Repartidor(3, "Diego Muñoz", "+56933333333", "diego@duocpizza.cl", 4.1),
        )

    /** Inventario inicial: nombre del ingrediente -> cantidad disponible. */
    val ingredientes: Map<String, Int> = mapOf(
        "Masa" to 60,
        "Salsa de tomate" to 60,
        "Queso mozzarella" to 60,
        "Tomate" to 30,
        "Albahaca" to 20,
        "Pepperoni" to 20,
        "Aceitunas" to 20,
        "Orégano" to 20,
        "Jamón" to 20,
        "Piña" to 20,
        "Coca-Cola 1.5L" to 20,
        "Sprite 1.5L" to 20,
        "Agua mineral 500ml" to 20,
        "Palitos de ajo" to 15,
        "Papas fritas" to 15,
    )
}
