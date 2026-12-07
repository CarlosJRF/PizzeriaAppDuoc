package com.example.pizzeriaapp.repositorio

import com.example.pizzeriaapp.servicio.ServiciosPizzeria
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Punto único por el que los repositorios locales usan los servicios de negocio:
 * - ejecuta cada operación en [despachador] (fuera del hilo principal: Argon2id es costoso);
 * - de a una a la vez con un [Mutex], porque las fuentes en memoria no son seguras para hilos;
 * - crea los servicios en la primera operación (carga diferida);
 * - al terminar cada operación avisa a los oyentes, para que cada repositorio refresque lo que expone
 *   (por ejemplo, un pedido cambia el stock y el catálogo debe mostrarlo).
 */
internal class AccesoDatos(
    private val despachador: CoroutineDispatcher,
    private val crearServicios: () -> ServiciosPizzeria,
) {
    private val mutex: Mutex = Mutex()
    private var servicios: ServiciosPizzeria? = null
    private val oyentes: MutableList<(ServiciosPizzeria) -> Unit> = mutableListOf()

    /** Registra [oyente]; se llama después de cada operación, todavía dentro del candado. */
    fun alCambiar(oyente: (ServiciosPizzeria) -> Unit) {
        oyentes += oyente
    }

    suspend fun <T> ejecutar(operacion: (ServiciosPizzeria) -> T): T = withContext(despachador) {
        mutex.withLock {
            val actuales: ServiciosPizzeria = servicios ?: crearServicios().also { servicios = it }
            try {
                operacion(actuales)
            } finally {
                oyentes.forEach { it(actuales) }
            }
        }
    }
}
