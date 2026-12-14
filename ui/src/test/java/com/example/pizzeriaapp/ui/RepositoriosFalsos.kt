package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FichaRepartidor
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.repositorio.ClienteRepositorio
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.repositorio.RepartidorRepositorio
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

/** Lleva los pedidos por sus etapas sin inventario ni repartidores reales (el repartidor siempre es "Camila"). */
class PedidoRepositorioFalso : PedidoRepositorio {
    override val pedidos: MutableStateFlow<List<FichaPedido>> = MutableStateFlow(emptyList())
    var cargas: Int = 0
    /** Notas recibidas en el último pedido. */
    var ultimasNotas: String? = null

    override suspend fun cargar() {
        cargas++
    }

    override suspend fun realizarPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String?): FichaPedido {
        val pedido = Pedido(pedidos.value.size + 1, cliente)
        pedido.agregar(producto, cantidad)
        pedido.cambiarEstado(EstadoPedido.EN_PREPARACION)
        ultimasNotas = notas
        return FichaPedido.de(pedido).copy(notas = notas).also { pedidos.value = pedidos.value + it }
    }

    override suspend fun actualizarEstado(idPedido: Int): FichaPedido {
        val actual: FichaPedido = buscar(idPedido)
        val siguiente: FichaPedido = when {
            actual.entregado -> throw ErrorNegocio("El pedido #$idPedido ya fue entregado")
            actual.estado == EstadoPedido.EN_PREPARACION -> actual.copy(estado = EstadoPedido.LISTO)
            actual.estado == EstadoPedido.LISTO -> actual.copy(estado = EstadoPedido.EN_CAMINO, repartidor = "Camila")
            else -> actual.copy(entregado = true)
        }
        return siguiente.also { reemplazar(it) }
    }

    override suspend fun entregar(idPedido: Int): FichaPedido {
        val actual: FichaPedido = buscar(idPedido)
        if (!actual.enCamino) throw ErrorNegocio("El pedido #$idPedido no está en camino")
        return actual.copy(entregado = true).also { reemplazar(it) }
    }

    override suspend fun cancelar(idPedido: Int) {
        if (!buscar(idPedido).cancelable) throw ErrorNegocio("El pedido #$idPedido no se puede cancelar")
        pedidos.value = pedidos.value.filter { it.id != idPedido }
    }

    private fun buscar(id: Int): FichaPedido = pedidos.value.find { it.id == id } ?: throw ErrorNegocio("No existe un pedido con id $id")

    private fun reemplazar(pedido: FichaPedido) {
        pedidos.value = pedidos.value.map { if (it.id == pedido.id) pedido else it }
    }
}

class RepartidorRepositorioFalso(iniciales: List<FichaRepartidor> = emptyList()) : RepartidorRepositorio {
    override val repartidores: MutableStateFlow<List<FichaRepartidor>> = MutableStateFlow(iniciales)
    var cargas: Int = 0

    override suspend fun cargar() {
        cargas++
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
