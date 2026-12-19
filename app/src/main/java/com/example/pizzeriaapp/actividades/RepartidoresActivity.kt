package com.example.pizzeriaapp.actividades

import android.os.Bundle
import androidx.activity.viewModels
import com.example.pizzeriaapp.intents.IntentsImplicitos
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.reparto.RutaRepartidores
import com.example.pizzeriaapp.ui.reparto.SeguimientoViewModel

/** Seguimiento de repartidores: disponibilidad, pedido que lleva cada uno y registro de entregas. */
class RepartidoresActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.REPARTIDORES

    private val viewModel: SeguimientoViewModel by viewModels { SeguimientoViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sesionPermitida()) return
        mostrar(listOf(viewModel)) {
            RutaRepartidores(viewModel, onLlamar = { abrirExterno(IntentsImplicitos.llamar(it)) })
        }
    }
}
