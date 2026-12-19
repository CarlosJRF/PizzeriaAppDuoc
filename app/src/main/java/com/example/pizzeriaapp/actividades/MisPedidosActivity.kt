package com.example.pizzeriaapp.actividades

import android.os.Bundle
import androidx.activity.viewModels
import com.example.pizzeriaapp.componentes.Notificaciones
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.portal.MisPedidosViewModel
import com.example.pizzeriaapp.ui.portal.RutaMisPedidos

/**
 * Portal del cliente: el estado y el historial de sus propios pedidos. Al entrar, si hay una promoción,
 * se la avisa con una notificación.
 */
class MisPedidosActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.MIS_PEDIDOS

    override val soloPersonal: Boolean = false

    private val viewModel: MisPedidosViewModel by viewModels { MisPedidosViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sesionPermitida()) return
        mostrar(listOf(viewModel)) { RutaMisPedidos(viewModel) }
        if (savedInstanceState == null) {
            var avisada = false
            viewModel.promocion.observe(this) { texto ->
                if (texto != null && !avisada) {
                    avisada = true
                    Notificaciones.avisarPromocion(this, texto)
                }
            }
        }
    }
}
