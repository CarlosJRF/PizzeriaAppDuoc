package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaCliente
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FichaRepartidor
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.repositorio.ClienteRepositorio
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.repositorio.RepartidorRepositorio
import com.example.pizzeriaapp.repositorio.SesionRepositorio
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.flow.MutableStateFlow

// Dobles de prueba de los repositorios: como el ViewModel depende de interfaces, se prueba
// su lógica de presentación sin servicios, sin hashes Argon2id y sin fuentes de datos.

class ClienteRepositorioFalso(iniciales: List<Cliente> = emptyList()) : ClienteRepositorio {
    override val clientes: MutableStateFlow<List<Cliente>> = MutableStateFlow(iniciales)
    override val fichas: MutableStateFlow<List<FichaCliente>> = MutableStateFlow(iniciales.map { FichaCliente.de(it, emptyList()) })
    var cargas: Int = 0
    /** Si no es null, [registrar] lanza este error (simula una regla de negocio que no se cumple). */
    var errorAlRegistrar: ErrorNegocio? = null
    /** Ids de clientes con pedidos en curso: [eliminar] los rechaza. */
    var conPedidosEnCurso: Set<Int> = emptySet()
    private var ultimoId: Int = iniciales.maxOfOrNull { it.id } ?: 0

    override suspend fun cargar() {
        cargas++
    }

    override suspend fun registrar(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        direccion: String,
        preferencias: String,
    ): Cliente {
        errorAlRegistrar?.let { throw it }
        val cliente = Cliente(++ultimoId, nombre, email, passwordHash = "hash", telefono, direccion, preferencias)
        publicar(clientes.value + cliente)
        return cliente
    }

    override suspend fun actualizar(id: Int, nombre: String, email: String, telefono: String, direccion: String, preferencias: String): Cliente {
        if (nombre.isBlank()) throw ErrorNegocio("El nombre es obligatorio")
        val actual: Cliente = clientes.value.find { it.id == id } ?: throw ErrorNegocio("No existe un cliente con id $id")
        val actualizado: Cliente = actual.conDatos(nombre, email, telefono, direccion, preferencias)
        publicar(clientes.value.map { if (it.id == id) actualizado else it })
        return actualizado
    }

    override suspend fun eliminar(id: Int) {
        val cliente: Cliente = clientes.value.find { it.id == id } ?: throw ErrorNegocio("No existe un cliente con id $id")
        if (id in conPedidosEnCurso) throw ErrorNegocio("No se puede eliminar a ${cliente.nombre}: tiene 1 pedido en curso")
        publicar(clientes.value.filter { it.id != id })
    }

    private fun publicar(lista: List<Cliente>) {
        clientes.value = lista
        fichas.value = lista.map { FichaCliente.de(it, emptyList()) }
    }
}

/** Sesión sin hashes: acepta las [credenciales] dadas y entrega siempre el mismo código de recuperación. */
class SesionRepositorioFalso(private val credenciales: MutableMap<String, Pair<String, Usuario>> = mutableMapOf()) : SesionRepositorio {
    override val usuario: MutableStateFlow<Usuario?> = MutableStateFlow(null)
    val codigo: String = "123456"
    private var codigoPendiente: String? = null

    override suspend fun iniciarSesion(email: String, password: String): Usuario {
        val (clave: String, usuario: Usuario) = credenciales[email.trim().lowercase()] ?: throw ErrorNegocio("Email o contraseña incorrectos")
        if (clave != password) throw ErrorNegocio("Email o contraseña incorrectos")
        this.usuario.value = usuario
        return usuario
    }

    override fun cerrarSesion() {
        usuario.value = null
    }

    override suspend fun solicitarRecuperacion(email: String): String? {
        if (email.trim().lowercase() !in credenciales) return null
        codigoPendiente = codigo
        return codigo
    }

    override suspend fun restablecerPassword(email: String, codigo: String, nuevaPassword: String) {
        if (codigoPendiente == null) throw ErrorNegocio("Solicita primero un código de recuperación")
        if (codigo != codigoPendiente) throw ErrorNegocio("Código incorrecto; te quedan 2 intentos")
        val clave: String = email.trim().lowercase()
        val (_, usuario: Usuario) = credenciales.getValue(clave)
        credenciales[clave] = nuevaPassword to usuario
        codigoPendiente = null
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
