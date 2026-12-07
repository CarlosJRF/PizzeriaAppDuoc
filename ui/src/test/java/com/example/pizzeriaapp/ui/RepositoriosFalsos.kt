package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.repositorio.ClienteRepositorio
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.flow.MutableStateFlow

// Dobles de prueba de los repositorios: como el ViewModel depende de interfaces, se prueba
// su lógica de presentación sin servicios, sin hashes Argon2id y sin fuentes de datos.

class ClienteRepositorioFalso(iniciales: List<Cliente> = emptyList()) : ClienteRepositorio {
    override val clientes: MutableStateFlow<List<Cliente>> = MutableStateFlow(iniciales)
    var cargas: Int = 0
    /** Si no es null, [registrar] lanza este error (simula una regla de negocio que no se cumple). */
    var errorAlRegistrar: ErrorNegocio? = null

    override suspend fun cargar() {
        cargas++
    }

    override suspend fun registrar(nombre: String, email: String, password: String, telefono: String, direccion: String): Cliente {
        errorAlRegistrar?.let { throw it }
        val cliente = Cliente(clientes.value.size + 1, nombre, email, passwordHash = "hash", telefono, direccion)
        clientes.value = clientes.value + cliente
        return cliente
    }
}

class PedidoRepositorioFalso : PedidoRepositorio {
    override val pedidos: MutableStateFlow<List<Pedido>> = MutableStateFlow(emptyList())
    var cargas: Int = 0

    override suspend fun cargar() {
        cargas++
    }

    override suspend fun realizarPedido(cliente: Cliente, producto: Producto, cantidad: Int): Pedido {
        val pedido = Pedido(pedidos.value.size + 1, cliente)
        pedido.agregar(producto, cantidad)
        pedido.cambiarEstado(EstadoPedido.EN_PREPARACION)
        pedidos.value = pedidos.value + pedido
        return pedido
    }
}

class ProductoRepositorioFalso(
    catalogo: List<ProductoDisponible> = emptyList(),
    private val promocion: Boolean = false,
) : ProductoRepositorio {
    override val catalogo: MutableStateFlow<List<ProductoDisponible>> = MutableStateFlow(catalogo)
    var cargas: Int = 0

    override suspend fun cargar() {
        cargas++
    }

    override fun promocionVigente(): Boolean = promocion
}
