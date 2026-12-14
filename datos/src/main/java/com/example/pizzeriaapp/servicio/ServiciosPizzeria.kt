package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.fuente.PedidosEnMemoria
import com.example.pizzeriaapp.fuente.ProductosEnMemoria
import com.example.pizzeriaapp.fuente.StockEnMemoria
import com.example.pizzeriaapp.fuente.UsuariosEnMemoria
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Repartidor
import com.example.pizzeriaapp.modelo.Usuario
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
    val usuarios: UsuarioServicio = UsuarioServicio(UsuariosEnMemoria(usuariosIniciales))
    val inventario: InventarioServicio = InventarioServicio(ProductosEnMemoria(productosIniciales), StockEnMemoria(stockInicial))
    val pedidos: PedidoServicio = PedidoServicio(PedidosEnMemoria(), inventario, reloj)
    val reparto: RepartoServicio = RepartoServicio(repartidoresIniciales)
}
