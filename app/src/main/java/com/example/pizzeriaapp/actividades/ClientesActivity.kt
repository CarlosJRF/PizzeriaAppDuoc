package com.example.pizzeriaapp.actividades

import android.os.Bundle
import androidx.activity.viewModels
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.ui.registro.RutaClientes

/** Registro y listado de clientes. */
class ClientesActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.CLIENTES

    private val viewModel: RegistroViewModel by viewModels { RegistroViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sesionPermitida()) return
        mostrar(listOf(viewModel)) { RutaClientes(viewModel) }
    }
}
