package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import java.time.LocalDate

// Implementaciones de los repositorios sobre las fuentes de datos locales (en memoria).
// Cada una solo traduce entre su interfaz y los servicios de negocio, y mantiene su StateFlow al día.

internal class ClienteRepositorioLocal(private val datos: AccesoDatos) : ClienteRepositorio {

    private val _clientes: MutableStateFlow<List<Cliente>> = MutableStateFlow(emptyList())
    override val clientes: StateFlow<List<Cliente>> = _clientes.asStateFlow()

    init {
        datos.alCambiar { servicios -> _clientes.value = servicios.usuarios.clientes() }
    }

    override suspend fun cargar() = datos.ejecutar { }

    override suspend fun registrar(nombre: String, email: String, password: String, telefono: String, direccion: String): Cliente =
        datos.ejecutar { servicios -> servicios.usuarios.registrar(nombre, email, password, telefono, direccion) }
}

internal class ProductoRepositorioLocal(private val datos: AccesoDatos, private val reloj: Clock) : ProductoRepositorio {

    private val _catalogo: MutableStateFlow<List<ProductoDisponible>> = MutableStateFlow(emptyList())
    override val catalogo: StateFlow<List<ProductoDisponible>> = _catalogo.asStateFlow()

    init {
        datos.alCambiar { servicios -> _catalogo.value = servicios.inventario.catalogoDisponible() }
    }

    override suspend fun cargar() = datos.ejecutar { }

    override fun promocionVigente(): Boolean = Promociones.vigente(LocalDate.now(reloj))
}

internal class PedidoRepositorioLocal(private val datos: AccesoDatos) : PedidoRepositorio {

    private val _pedidos: MutableStateFlow<List<Pedido>> = MutableStateFlow(emptyList())
    override val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    init {
        datos.alCambiar { servicios -> _pedidos.value = servicios.pedidos.todosLosPedidos() }
    }

    override suspend fun cargar() = datos.ejecutar { }

    override suspend fun realizarPedido(cliente: Cliente, producto: Producto, cantidad: Int): Pedido =
        datos.ejecutar { servicios ->
            val pedidoServicio = servicios.pedidos
            val pedido: Pedido = pedidoServicio.pedidoActual(cliente)
            try {
                pedidoServicio.agregarProducto(pedido, producto, cantidad)
                pedidoServicio.confirmar(pedido)
            } catch (e: ErrorNegocio) {
                if (pedido.estado == null) pedidoServicio.cancelar(pedido) // no dejar el carrito a medias
                throw e
            }
            pedido
        }
}
