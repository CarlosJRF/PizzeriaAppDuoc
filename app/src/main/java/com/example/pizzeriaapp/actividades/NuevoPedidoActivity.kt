package com.example.pizzeriaapp.actividades

import android.os.Bundle
import androidx.activity.viewModels
import com.example.pizzeriaapp.intents.Navegacion
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.ui.registro.RutaNuevoPedido

/** Formulario de pedido. Al confirmar, abre el listado de pedidos con el pedido nuevo destacado (intent explícito con extra). */
class NuevoPedidoActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.NUEVO_PEDIDO

    private val viewModel: RegistroViewModel by viewModels { RegistroViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sesionPermitida()) return
        mostrar(listOf(viewModel)) {
            RutaNuevoPedido(viewModel) { idPedido ->
                startActivity(Navegacion.intentPedido(this, idPedido))
                finish()
            }
        }
    }
}
