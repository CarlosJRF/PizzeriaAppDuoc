package com.example.pizzeriaapp.actividades

import android.os.Bundle
import androidx.activity.viewModels
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.consulta.ConsultaViewModel
import com.example.pizzeriaapp.ui.consulta.RutaProductos

/** Catálogo de productos con su disponibilidad. */
class ProductosActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.PRODUCTOS

    private val viewModel: ConsultaViewModel by viewModels { ConsultaViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sesionPermitida()) return
        mostrar(listOf(viewModel)) { RutaProductos(viewModel) }
    }
}
