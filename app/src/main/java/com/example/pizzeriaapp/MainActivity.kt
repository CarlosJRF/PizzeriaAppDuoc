package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.ui.AppPizzeria
import com.example.pizzeriaapp.ui.consulta.ConsultaViewModel
import com.example.pizzeriaapp.ui.inicio.MainViewModel
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/**
 * Punto de entrada: crea los ViewModels (que sobreviven a rotaciones) con los repositorios de la
 * aplicación y muestra la app de Compose.
 */
class MainActivity : ComponentActivity() {

    private val repositorios: ContenedorRepositorios
        get() = (application as PizzeriaApp).repositorios

    private val mainViewModel: MainViewModel by viewModels { MainViewModel.factory(repositorios) }
    private val registroViewModel: RegistroViewModel by viewModels { RegistroViewModel.factory(repositorios) }
    private val consultaViewModel: ConsultaViewModel by viewModels { ConsultaViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                AppPizzeria(mainViewModel, registroViewModel, consultaViewModel)
            }
        }
    }
}
