package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.fuente.PedidosEnMemoria
import com.example.pizzeriaapp.fuente.ProductosEnMemoria
import com.example.pizzeriaapp.fuente.StockEnMemoria
import com.example.pizzeriaapp.fuente.UsuariosEnMemoria
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FichaCliente
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Repartidor
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.util.ErrorNegocio
import java.time.Clock

/**
 * Arma los servicios de negocio sobre las fuentes de datos locales. Se crean juntos porque comparten
 * datos: los pedidos descuentan del mismo inventario que muestra el catálogo.
 *
 * Crearlos es costoso (los datos iniciales calculan hashes Argon2id), por eso los repositorios
 * los crean recién en la primera operación y fuera del hilo principal (ver AccesoDatos).
 */
class ServiciosPizzeria(
    usuariosIniciales: List<Usuario> = listOf(DatosIniciales.admin),
    productosIniciales: List<Producto> = DatosIniciales.productos,
    stockInicial: Map<String, Int> = DatosIniciales.ingredientes,
    repartidoresIniciales: List<Repartidor> = DatosIniciales.repartidores,
    reloj: Clock = Clock.systemDefaultZone(),
) {
    val usuarios: UsuarioServicio = UsuarioServicio(UsuariosEnMemoria(usuariosIniciales), reloj)
    val inventario: InventarioServicio = InventarioServicio(ProductosEnMemoria(productosIniciales), StockEnMemoria(stockInicial))
    val pedidos: PedidoServicio = PedidoServicio(PedidosEnMemoria(), inventario, reloj)
    val reparto: RepartoServicio = RepartoServicio(repartidoresIniciales)

    // Operaciones que tocan clientes y pedidos a la vez.

    /** Edita al cliente y actualiza sus pedidos para que muestren los datos nuevos. */
    fun actualizarCliente(id: Int, nombre: String, email: String, telefono: String, direccion: String, preferencias: String): Cliente {
        val cliente: Cliente = usuarios.actualizarCliente(id, nombre, email, telefono, direccion, preferencias)
        pedidos.actualizarCliente(cliente)
        return cliente
    }

    /**
     * Elimina al cliente si no tiene pedidos en curso. Sus pedidos entregados se conservan en el historial
     * (y en el reporte diario) con los datos que tenía.
     */
    fun eliminarCliente(id: Int): Cliente {
        val cliente: Cliente = usuarios.buscarCliente(id)
        val enCurso: Int = pedidos.pedidosEnCurso(id).size
        if (enCurso > 0) {
            val pedidosTexto: String = if (enCurso == 1) "1 pedido en curso" else "$enCurso pedidos en curso"
            throw ErrorNegocio("No se puede eliminar a ${cliente.nombre}: tiene $pedidosTexto")
        }
        pedidos.descartarCarrito(id)
        return usuarios.eliminarCliente(id)
    }

    /** Fichas de los clientes con el resumen de sus pedidos, del más antiguo al más reciente. */
    fun fichasClientes(): List<FichaCliente> {
        val porCliente: Map<Int, List<FichaPedido>> = pedidos.todosLosPedidos().map { FichaPedido.de(it) }.groupBy { it.cliente.id }
        return usuarios.clientes().map { FichaCliente.de(it, porCliente[it.id].orEmpty()) }
    }
}
