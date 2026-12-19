package com.example.pizzeriaapp.actividades

import android.os.Bundle
import androidx.activity.viewModels
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.inicio.MainViewModel
import com.example.pizzeriaapp.ui.inicio.RutaInicio

/**
 * Pantalla principal del personal (se abre después de iniciar sesión): logotipo, resumen de la app y botones
 * que abren con intents explícitos las Activities de pedidos, clientes, repartidores y productos.
 */
class MainActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.INICIO

    private val viewModel: MainViewModel by viewModels { MainViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sesionPermitida()) return
        mostrar(listOf(viewModel)) { RutaInicio(viewModel, onNavegar = ::navegar) }
    }
}
