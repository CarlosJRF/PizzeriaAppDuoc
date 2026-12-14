package com.example.pizzeriaapp.ui.registro

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.util.Validaciones

/** Lo que el usuario eligió y escribió en el formulario de pedido (los campos de texto se guardan tal cual). */
data class FormularioPedido(
    /** null: se usa el último cliente registrado. */
    val idCliente: Int? = null,
    val idProducto: Int? = null,
    val cantidad: String = "1",
    val notas: String = "",
)

/**
 * Resultado de validar el [FormularioPedido] mientras se escribe: un error por campo (null si está bien),
 * los datos ya interpretados y el total que se cobraría. Un campo sin elegir no es un error (no se marca en
 * rojo apenas se abre la pantalla), pero impide confirmar.
 */
data class ValidacionPedido(
    val cliente: Cliente? = null,
    val producto: ProductoDisponible? = null,
    val cantidad: Int? = null,
    val notas: String? = null,
    val errorCliente: String? = null,
    val errorProducto: String? = null,
    val errorCantidad: String? = null,
    val errorNotas: String? = null,
    /** Total con descuentos e IVA, o null mientras el pedido no sea válido. */
    val total: Int? = null,
) {
    val errores: List<String>
        get() = listOfNotNull(errorCliente, errorProducto, errorCantidad, errorNotas)

    val esValido: Boolean
        get() = errores.isEmpty() && cliente != null && producto != null && cantidad != null
}

/** Valida el formulario contra los [clientes] registrados y el [catalogo] con su stock actual. */
fun FormularioPedido.validar(clientes: List<Cliente>, catalogo: List<ProductoDisponible>): ValidacionPedido {
    val cliente: Cliente? = clientes.find { it.id == idCliente } ?: clientes.lastOrNull()
    val errorCliente: String? = if (clientes.isEmpty()) "Registra un cliente en la sección Clientes para poder pedir" else null

    val producto: ProductoDisponible? = catalogo.find { it.producto.id == idProducto }
    val errorProducto: String? = if (producto?.agotado == true) "${producto.producto.nombre} está agotado" else null

    val numero: Int? = cantidad.trim().toIntOrNull()
    val rango: IntRange = Validaciones.CANTIDAD_PERMITIDA
    val errorCantidad: String? = when {
        cantidad.isBlank() -> "Ingresa la cantidad"
        numero == null -> "Ingresa solo números enteros"
        !Validaciones.esCantidadValida(numero) -> "La cantidad debe estar entre ${rango.first} y ${rango.last}"
        producto != null && !producto.agotado && numero > producto.unidades ->
            "Solo hay stock para ${producto.unidades} unidades"
        else -> null
    }

    val notasLimpias: String? = notas.trim().ifBlank { null }
    val errorNotas: String? = if (notas.trim().length > Pedido.LARGO_MAXIMO_NOTAS) {
        "Máximo ${Pedido.LARGO_MAXIMO_NOTAS} caracteres (llevas ${notas.trim().length})"
    } else {
        null
    }

    val sinErrores: Boolean = listOfNotNull(errorCliente, errorProducto, errorCantidad, errorNotas).isEmpty()
    val total: Int? = if (sinErrores && cliente != null && producto != null && numero != null) {
        Pedido(0, cliente).apply { agregar(producto.producto, numero) }.total
    } else {
        null
    }
    return ValidacionPedido(
        cliente = cliente,
        producto = producto,
        cantidad = numero?.takeIf { errorCantidad == null },
        notas = notasLimpias,
        errorCliente = errorCliente,
        errorProducto = errorProducto,
        errorCantidad = errorCantidad,
        errorNotas = errorNotas,
        total = total,
    )
}
