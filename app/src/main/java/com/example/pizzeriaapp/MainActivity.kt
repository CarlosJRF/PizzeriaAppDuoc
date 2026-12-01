package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.pizzeriaapp.servicio.Pizzeria
import com.example.pizzeriaapp.ui.AppPizzeria
import com.example.pizzeriaapp.ui.PizzeriaViewModel
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/**
 * Conecta la lógica Kotlin con la UI: crea el [PizzeriaViewModel] (que sobrevive a rotaciones), que carga
 * la [Pizzeria] del módulo :datos fuera del hilo principal, y muestra la app de Compose.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: PizzeriaViewModel by viewModels { PizzeriaViewModel.factory { Pizzeria.crear() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                AppPizzeria(viewModel)
            }
        }
    }
}
