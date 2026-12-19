package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.servicio.ServiciosPizzeria
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.time.Clock

/**
 * Crea los repositorios y los entrega como interfaces (inyección de dependencias manual).
 * La app crea uno solo, para que todas las pantallas vean los mismos datos. Crearlo es barato:
 * los datos se cargan en la primera operación de cualquier repositorio.
 */
class ContenedorRepositorios(
    despachador: CoroutineDispatcher = Dispatchers.Default,
    reloj: Clock = Clock.systemDefaultZone(),
    crearServicios: () -> ServiciosPizzeria = { ServiciosPizzeria(reloj = reloj) },
) {
    private val datos: AccesoDatos = AccesoDatos(despachador, crearServicios)

    val clienteRepositorio: ClienteRepositorio = ClienteRepositorioLocal(datos)
    val productoRepositorio: ProductoRepositorio = ProductoRepositorioLocal(datos, reloj)
    val pedidoRepositorio: PedidoRepositorio = PedidoRepositorioLocal(datos)
    val repartidorRepositorio: RepartidorRepositorio = RepartidorRepositorioLocal(datos)
    val sesionRepositorio: SesionRepositorio = SesionRepositorioLocal(datos)
}
