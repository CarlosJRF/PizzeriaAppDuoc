package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Repartidor
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.repositorio.DatosIniciales
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.repositorio.StockRepositorio
import com.example.pizzeriaapp.repositorio.UsuarioRepositorio
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock

/** Resumen de los datos registrados que se muestra en la pantalla inicial. */
data class ResumenSistema(
    val totalClientes: Int,
    val totalPedidos: Int,
    /** Nombre del último cliente registrado, o null si todavía no hay clientes. */
    val ultimoCliente: String?,
) {
    val mensaje: String
        get() = "Clientes registrados: $totalClientes · Pedidos realizados: $totalPedidos · " +
            "Último cliente: ${ultimoCliente ?: "ninguno"}"
}

/** Producto del catálogo junto con su texto de disponibilidad según el stock actual. */
data class ProductoDisponible(val producto: Producto, val disponibilidad: String)

/**
 * Punto de entrada a la lógica de la pizzería (lo que antes hacía `main()` en la versión de consola):
 * arma los repositorios y servicios, y expone el estado como [StateFlow] para que la UI lo observe.
 *
 * Las operaciones que modifican datos son funciones `suspend`: se ejecutan en [despachador] (fuera del
 * hilo principal, porque el hash Argon2id de la contraseña es costoso) y de a una a la vez con un [Mutex],
 * ya que los repositorios en memoria no son seguros para hilos. Al terminar cada operación se recalculan
 * [resumen] y [catalogo]. Los datos se pierden al cerrar la app.
 */
class Pizzeria(
    usuariosIniciales: List<Usuario> = listOf(DatosIniciales.admin),
    productosIniciales: List<Producto> = DatosIniciales.productos,
    stockInicial: Map<String, Int> = DatosIniciales.ingredientes,
    repartidores: List<Repartidor> = DatosIniciales.repartidores,
    reloj: Clock = Clock.systemDefaultZone(),
    private val despachador: CoroutineDispatcher = Dispatchers.Default,
) {
    val usuarioServicio: UsuarioServicio = UsuarioServicio(UsuarioRepositorio(usuariosIniciales))
    val inventarioServicio: InventarioServicio =
        InventarioServicio(ProductoRepositorio(productosIniciales), StockRepositorio(stockInicial))
    val pedidoServicio: PedidoServicio = PedidoServicio(PedidoRepositorio(), inventarioServicio, reloj)
    val repartoServicio: RepartoServicio = RepartoServicio(repartidores)

    private val mutex: Mutex = Mutex()

    private val _resumen: MutableStateFlow<ResumenSistema> = MutableStateFlow(calcularResumen())
    val resumen: StateFlow<ResumenSistema> = _resumen.asStateFlow()

    private val _catalogo: MutableStateFlow<List<ProductoDisponible>> = MutableStateFlow(calcularCatalogo())
    val catalogo: StateFlow<List<ProductoDisponible>> = _catalogo.asStateFlow()

    private val _clientes: MutableStateFlow<List<Cliente>> = MutableStateFlow(clientes())
    /** Listado de clientes que se actualiza al registrar uno nuevo. */
    val listadoClientes: StateFlow<List<Cliente>> = _clientes.asStateFlow()

    private val _pedidos: MutableStateFlow<List<Pedido>> = MutableStateFlow(pedidoServicio.todosLosPedidos())
    /** Pedidos realizados (confirmados), del más antiguo al más reciente. */
    val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    /** Clientes registrados, del más antiguo al más reciente (los ids son correlativos). */
    fun clientes(): List<Cliente> = usuarioServicio.listar().filterIsInstance<Cliente>().sortedBy { it.id }

    /** Recalcula el resumen de clientes y pedidos fuera del hilo principal y lo devuelve. */
    suspend fun generarResumen(): ResumenSistema = operar { calcularResumen() }

    /** Registra un cliente (ver [UsuarioServicio.registrar]); lanza [ErrorNegocio] si los datos no son válidos. */
    suspend fun registrarCliente(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        direccion: String,
    ): Cliente = operar { usuarioServicio.registrar(nombre, email, password, telefono, direccion) }

    /**
     * Crea y confirma un pedido de [cantidad] x [producto] para [cliente]: valida la cantidad, verifica el
     * stock, calcula el total y descuenta los ingredientes. Si algo falla no deja el carrito a medias.
     */
    suspend fun realizarPedido(cliente: Cliente, producto: Producto, cantidad: Int = 1): Pedido = operar {
        val pedido: Pedido = pedidoServicio.pedidoActual(cliente)
        try {
            pedidoServicio.agregarProducto(pedido, producto, cantidad)
            pedidoServicio.confirmar(pedido)
        } catch (e: ErrorNegocio) {
            if (pedido.estado == null) pedidoServicio.cancelar(pedido)
            throw e
        }
        pedido
    }

    private suspend fun <T> operar(operacion: () -> T): T = withContext(despachador) {
        mutex.withLock {
            try {
                operacion()
            } finally {
                _resumen.value = calcularResumen()
                _catalogo.value = calcularCatalogo()
                _clientes.value = clientes()
                _pedidos.value = pedidoServicio.todosLosPedidos()
            }
        }
    }

    companion object {
        /**
         * Crea la pizzería en [despachador] (fuera del hilo principal): cargar los datos iniciales
         * calcula hashes Argon2id, que tardan lo suficiente como para congelar la pantalla.
         */
        suspend fun crear(despachador: CoroutineDispatcher = Dispatchers.Default): Pizzeria =
            withContext(despachador) { Pizzeria(despachador = despachador) }
    }

    private fun calcularResumen(): ResumenSistema {
        val clientes: List<Cliente> = clientes()
        return ResumenSistema(
            totalClientes = clientes.size,
            totalPedidos = pedidoServicio.todosLosPedidos().size,
            ultimoCliente = clientes.lastOrNull()?.nombre,
        )
    }

    private fun calcularCatalogo(): List<ProductoDisponible> =
        inventarioServicio.catalogo().map { ProductoDisponible(it, inventarioServicio.disponibilidad(it)) }
}
