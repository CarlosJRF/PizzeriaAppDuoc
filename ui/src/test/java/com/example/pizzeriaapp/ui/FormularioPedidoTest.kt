package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.modelo.Bebida
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pizza
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.registro.FormularioPedido
import com.example.pizzeriaapp.ui.registro.validar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Validación en tiempo real del formulario de pedido (función pura: no necesita ViewModel). */
class FormularioPedidoTest {

    private val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123")
    private val luis = Cliente(2, "Luis Soto", "luis@duoc.cl", "hash", "+56 9 8765-4321", "Los Aromos 45")
    private val margarita = ProductoDisponible(Pizza(1, "Margarita", 5990), unidades = 8)
    private val agua = ProductoDisponible(Bebida(2, "Agua", 1290), unidades = 0)
    private val catalogo = listOf(margarita, agua)

    private fun validar(formulario: FormularioPedido, clientes: List<Cliente> = listOf(ana, luis)) = formulario.validar(clientes, catalogo)

    @Test
    fun `un formulario recien abierto no marca errores pero no se puede confirmar`() {
        val validacion = validar(FormularioPedido())

        assertTrue(validacion.errores.isEmpty())
        assertFalse(validacion.esValido, "falta elegir el producto")
        assertEquals(luis, validacion.cliente, "por defecto, el último cliente registrado")
    }

    @Test
    fun `sin clientes registrados lo indica`() {
        assertEquals("Registra un cliente en la sección Clientes para poder pedir", validar(FormularioPedido(), emptyList()).errorCliente)
    }

    @Test
    fun `valida la cantidad mientras se escribe`() {
        fun error(cantidad: String): String? = validar(FormularioPedido(idProducto = 1, cantidad = cantidad)).errorCantidad

        assertEquals("Ingresa la cantidad", error(""))
        assertEquals("Ingresa solo números enteros", error("2.5"))
        assertEquals("La cantidad debe estar entre 1 y 100", error("0"))
        assertEquals("La cantidad debe estar entre 1 y 100", error("101"))
        assertEquals("Solo hay stock para 8 unidades", error("9"))
        assertNull(error(" 8 "))
    }

    @Test
    fun `un producto agotado es un error`() {
        assertEquals("Agua está agotado", validar(FormularioPedido(idProducto = 2)).errorProducto)
    }

    @Test
    fun `las notas tienen un largo maximo`() {
        assertEquals("Máximo 200 caracteres (llevas 201)", validar(FormularioPedido(idProducto = 1, notas = "x".repeat(201))).errorNotas)
        assertNull(validar(FormularioPedido(idProducto = 1, notas = "   ")).notas, "las notas en blanco no se guardan")
    }

    @Test
    fun `un formulario valido calcula el total con IVA`() {
        val validacion = validar(FormularioPedido(idCliente = 1, idProducto = 1, cantidad = "2", notas = "sin albahaca"))

        assertTrue(validacion.esValido)
        assertEquals(ana, validacion.cliente)
        assertEquals(2, validacion.cantidad)
        assertEquals("sin albahaca", validacion.notas)
        assertNotNull(validacion.total)
        assertTrue(validacion.total!! > 2 * 5990, "el total incluye IVA")
    }
}
