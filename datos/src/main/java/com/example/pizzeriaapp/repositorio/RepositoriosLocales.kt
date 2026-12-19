package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaCliente
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FichaRepartidor
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.servicio.Notificador
import com.example.pizzeriaapp.servicio.ServiciosPizzeria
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

    private val _fichas: MutableStateFlow<List<FichaCliente>> = MutableStateFlow(emptyList())
    override val fichas: StateFlow<List<FichaCliente>> = _fichas.asStateFlow()

    init {
        datos.alCambiar { servicios ->
            _clientes.value = servicios.usuarios.clientes()
            _fichas.value = servicios.fichasClientes()
        }
    }

    override suspend fun cargar() = datos.ejecutar { }

    override suspend fun registrar(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        direccion: String,
        preferencias: String,
    ): Cliente = datos.ejecutar { servicios -> servicios.usuarios.registrar(nombre, email, password, telefono, direccion, preferencias) }

    override suspend fun actualizar(id: Int, nombre: String, email: String, telefono: String, direccion: String, preferencias: String): Cliente =
        datos.ejecutar { servicios -> servicios.actualizarCliente(id, nombre, email, telefono, direccion, preferencias) }

    override suspend fun eliminar(id: Int) {
        datos.ejecutar { servicios -> servicios.eliminarCliente(id) }
    }
}

internal class SesionRepositorioLocal(private val datos: AccesoDatos) : SesionRepositorio {

    private val _usuario: MutableStateFlow<Usuario?> = MutableStateFlow(null)
    override val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    override suspend fun iniciarSesion(email: String, password: String): Usuario {
        if (email.isBlank() || password.isEmpty()) throw ErrorNegocio("Ingresa tu email y tu contraseña")
        val usuario: Usuario = datos.ejecutar { servicios -> servicios.usuarios.iniciarSesion(email.trim(), password) }
        _usuario.value = usuario
        return usuario
    }

    override fun cerrarSesion() {
        _usuario.value = null
    }

    override suspend fun solicitarRecuperacion(email: String): String? {
        if (email.isBlank()) throw ErrorNegocio("Ingresa el email con el que inicias sesión")
        return datos.ejecutar { servicios -> servicios.usuarios.solicitarRecuperacion(email.trim()) }
    }

    override suspend fun restablecerPassword(email: String, codigo: String, nuevaPassword: String) {
        datos.ejecutar { servicios -> servicios.usuarios.restablecerPassword(email.trim(), codigo, nuevaPassword) }
    }
}

internal class ProductoRepositorioLocal(private val datos: AccesoDatos, private val reloj: Clock) : ProductoRepositorio {

    private val _catalogo: MutableStateFlow<List<ProductoDisponible>> = MutableStateFlow(emptyList())
    override val catalogo: StateFlow<List<ProductoDisponible>> = _catalogo.asStateFlow()

    init {
        datos.alCambiar { servicios -> _catalogo.value = servicios.inventario.catalogoDisponible() }
    }

    override suspend fun cargar() = datos.ejecutar { }

    override fun promocionVigente(): Boolean = Promociones.vigente(LocalDate.now(reloj))

    override fun mensajePromocion(): String? =
        Notificador.promocion(LocalDate.now(reloj), _catalogo.value.map { it.producto })
}

internal class PedidoRepositorioLocal(private val datos: AccesoDatos) : PedidoRepositorio {

    private val _pedidos: MutableStateFlow<List<FichaPedido>> = MutableStateFlow(emptyList())
    override val pedidos: StateFlow<List<FichaPedido>> = _pedidos.asStateFlow()

    init {
        datos.alCambiar { servicios -> _pedidos.value = servicios.fichasPedidos() }
    }

    override suspend fun cargar() = datos.ejecutar { }

    override suspend fun realizarPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String?): FichaPedido =
        datos.ejecutar { servicios ->
            val pedidoServicio = servicios.pedidos
            // Se busca el cliente guardado: el que llega puede ser una copia anterior a una edición (o ya no existir).
            val pedido: Pedido = pedidoServicio.pedidoActual(servicios.usuarios.buscarCliente(cliente.id))
            try {
                pedidoServicio.agregarProducto(pedido, producto, cantidad)
                pedidoServicio.confirmar(pedido, notas)
            } catch (e: ErrorNegocio) {
                if (pedido.estado == null) pedidoServicio.cancelar(pedido) // no dejar el carrito a medias
                throw e
            } catch (e: IllegalArgumentException) { // por ejemplo, notas demasiado largas
                if (pedido.estado == null) pedidoServicio.cancelar(pedido)
                throw ErrorNegocio(e.message ?: "Datos del pedido no válidos")
            }
            FichaPedido.de(pedido)
        }

    override suspend fun actualizarEstado(idPedido: Int): FichaPedido = datos.ejecutar { servicios ->
        val pedido: Pedido = servicios.pedidos.buscarPedido(idPedido)
        when (pedido.estado) {
            null -> throw ErrorNegocio("El pedido #$idPedido aún no está confirmado")
            EstadoPedido.EN_PREPARACION -> servicios.pedidos.marcarListo(pedido)
            EstadoPedido.LISTO -> servicios.reparto.asignar(pedido)
            EstadoPedido.EN_CAMINO -> servicios.reparto.entregar(pedido)
        }
        FichaPedido.de(pedido)
    }

    override suspend fun entregar(idPedido: Int): FichaPedido = datos.ejecutar { servicios ->
        val pedido: Pedido = servicios.pedidos.buscarPedido(idPedido)
        if (pedido.estado != EstadoPedido.EN_CAMINO) throw ErrorNegocio("El pedido #$idPedido no está en camino")
        servicios.reparto.entregar(pedido)
        FichaPedido.de(pedido)
    }

    override suspend fun cancelar(idPedido: Int) = datos.ejecutar { servicios ->
        servicios.pedidos.cancelar(servicios.pedidos.buscarPedido(idPedido))
    }
}

internal class RepartidorRepositorioLocal(private val datos: AccesoDatos) : RepartidorRepositorio {

    private val _repartidores: MutableStateFlow<List<FichaRepartidor>> = MutableStateFlow(emptyList())
    override val repartidores: StateFlow<List<FichaRepartidor>> = _repartidores.asStateFlow()

    init {
        datos.alCambiar { servicios ->
            val pedidos: List<FichaPedido> = servicios.fichasPedidos()
            _repartidores.value = servicios.reparto.repartidores().map { FichaRepartidor.de(it, pedidos) }
        }
    }

    override suspend fun cargar() = datos.ejecutar { }
}

/** Fichas de los pedidos confirmados (sin carritos), del más antiguo al más reciente. */
private fun ServiciosPizzeria.fichasPedidos(): List<FichaPedido> = pedidos.todosLosPedidos().map { FichaPedido.de(it) }
