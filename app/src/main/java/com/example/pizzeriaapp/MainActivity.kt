package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.pizzeriaapp.servicio.Pizzeria
import com.example.pizzeriaapp.ui.PantallaInicio
import com.example.pizzeriaapp.ui.PizzeriaViewModel
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Una sola instancia de la lógica (módulo :datos) para toda la app; los datos siguen en memoria. */
object Dependencias {
    val pizzeria: Pizzeria by lazy { Pizzeria() }
}

/**
 * Conecta la lógica Kotlin con la UI: crea el [PizzeriaViewModel] (que sobrevive a rotaciones)
 * con la [Pizzeria] compartida y muestra la pantalla inicial de Compose, que observa sus LiveData.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: PizzeriaViewModel by viewModels { PizzeriaViewModel.factory(Dependencias.pizzeria) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                PantallaInicio(viewModel)
            }
        }
    }
}
