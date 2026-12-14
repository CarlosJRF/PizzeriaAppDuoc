package com.example.pizzeriaapp.actividades

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import com.example.pizzeriaapp.PizzeriaApp
import com.example.pizzeriaapp.intents.Navegacion
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.ui.MarcoPantalla
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/**
 * Lo común de las Activities de la app: acceso a los repositorios compartidos, navegación con intents
 * explícitos y la estructura de pantalla (barra, menú, progreso y avisos) con el tema de la pizzería.
 */
abstract class ActividadBase : ComponentActivity() {

    /** Pantalla que muestra esta Activity. */
    protected abstract val pantalla: Pantalla

    /** Repositorios de la aplicación: todas las Activities (y el Service y el Provider) ven los mismos datos. */
    protected val repositorios: ContenedorRepositorios
        get() = (application as PizzeriaApp).repositorios

    /** Abre la Activity de [destino] con un intent explícito. */
    protected fun navegar(destino: Pantalla) {
        startActivity(Navegacion.intent(this, destino))
    }

    /** Lanza un intent implícito; si ninguna app instalada puede atenderlo, lo avisa. */
    protected fun abrirExterno(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No hay una app instalada para esta acción", Toast.LENGTH_LONG).show()
        }
    }

    protected fun mostrar(
        viewModels: List<ViewModelConProgreso>,
        acciones: @Composable RowScope.() -> Unit = {},
        botonFlotante: @Composable () -> Unit = {},
        contenido: @Composable () -> Unit,
    ) {
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                MarcoPantalla(
                    pantalla = pantalla,
                    viewModels = viewModels,
                    onVolver = if (pantalla == Pantalla.INICIO) null else ::finish,
                    onNavegar = ::navegar,
                    acciones = acciones,
                    botonFlotante = botonFlotante,
                    contenido = contenido,
                )
            }
        }
    }
}
