package com.example.pizzeriaapp.ui.consulta

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.modelo.Categoria
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/** Consulta del catálogo: productos con su disponibilidad, filtrados por la categoría elegida. */
class ConsultaViewModel(
    productoRepositorio: ProductoRepositorio,
    tiempoMinimoProgresoMs: Long = TIEMPO_MINIMO_PROGRESO_MS,
) : ViewModelConProgreso(tiempoMinimoProgresoMs) {

    companion object {
        fun factory(repositorios: ContenedorRepositorios): ViewModelProvider.Factory = viewModelFactory {
            initializer { ConsultaViewModel(repositorios.productoRepositorio) }
        }
    }

    /** Categorías que se pueden elegir en el filtro. */
    val categorias: List<Categoria> = Categoria.entries

    /** null muestra todas las categorías. */
    private val categoria: MutableStateFlow<Categoria?> = MutableStateFlow(null)

    private val _categoriaSeleccionada: MutableLiveData<Categoria?> = MutableLiveData(null)
    val categoriaSeleccionada: LiveData<Categoria?> = _categoriaSeleccionada

    private val _productos: MutableLiveData<List<ProductoDisponible>> = MutableLiveData(emptyList())
    /** Productos del catálogo de la categoría elegida (todos si no hay una elegida). */
    val productos: LiveData<List<ProductoDisponible>> = _productos

    val promocionVigente: Boolean = productoRepositorio.promocionVigente()

    init {
        observar(categoria, _categoriaSeleccionada)
        observar(
            combine(productoRepositorio.catalogo, categoria) { catalogo, elegida ->
                if (elegida == null) catalogo else catalogo.filter { it.producto.categoria == elegida }
            },
            _productos,
        )
        conProgreso(MENSAJE_CARGANDO) {
            productoRepositorio.cargar()
            null
        }
    }

    /** Elige la categoría a mostrar; null muestra todas. */
    fun seleccionarCategoria(categoria: Categoria?) {
        this.categoria.value = categoria
    }
}
