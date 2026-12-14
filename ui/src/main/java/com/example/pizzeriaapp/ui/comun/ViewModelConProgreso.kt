package com.example.pizzeriaapp.ui.comun

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.util.ErrorNegocio
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Mensaje de una sola vez para el usuario (se muestra en un Snackbar y luego se descarta). */
data class Aviso(val texto: String, val esError: Boolean = false)

/**
 * Comportamiento común de los ViewModels de la app: mientras corre una operación, [progreso] tiene el
 * mensaje a mostrar ("Cargando datos...", "Registrando cliente...", etc.) y vuelve a null al terminar;
 * el resultado o el error de la operación se publica en [aviso].
 *
 * El indicador se mantiene al menos [tiempoMinimoProgresoMs] para que no parpadee cuando la operación es
 * muy rápida. Se ejecuta una operación a la vez por ViewModel.
 */
abstract class ViewModelConProgreso(private val tiempoMinimoProgresoMs: Long) : ViewModel() {

    companion object {
        const val MENSAJE_CARGANDO = "Cargando datos..."
        const val TIEMPO_MINIMO_PROGRESO_MS = 600L
    }

    private val _progreso: MutableLiveData<String?> = MutableLiveData(null)
    /** Mensaje de la operación en curso, o null si no hay ninguna. */
    val progreso: LiveData<String?> = _progreso

    private val _aviso: MutableLiveData<Aviso?> = MutableLiveData(null)
    val aviso: LiveData<Aviso?> = _aviso

    /** La vista llama a esta función después de mostrar el aviso. */
    fun avisoMostrado() {
        _aviso.value = null
    }

    /** Publica un aviso sin pasar por una operación con progreso (por ejemplo, al abrir un enlace). */
    protected fun avisar(aviso: Aviso) {
        _aviso.value = aviso
    }

    /** Copia cada valor de [origen] (por ejemplo, un StateFlow de un repositorio) en [destino]. */
    protected fun <T> observar(origen: Flow<T>, destino: MutableLiveData<T>) {
        viewModelScope.launch { origen.collect { destino.value = it } }
    }

    /** Muestra [mensaje] mientras corre [operacion] y publica el aviso que devuelva (o el error de negocio). */
    protected fun conProgreso(mensaje: String, operacion: suspend () -> Aviso?) {
        if (_progreso.value != null) return
        _progreso.value = mensaje
        viewModelScope.launch {
            val inicio: Long = System.currentTimeMillis()
            val aviso: Aviso? = try {
                operacion()
            } catch (e: ErrorNegocio) {
                Aviso(e.message ?: "No se pudo completar la operación", esError = true)
            } catch (e: IllegalArgumentException) {
                Aviso(e.message ?: "Datos no válidos", esError = true)
            }
            val restante: Long = tiempoMinimoProgresoMs - (System.currentTimeMillis() - inicio)
            if (restante > 0) delay(restante)
            _progreso.value = null
            if (aviso != null) _aviso.value = aviso
        }
    }
}
