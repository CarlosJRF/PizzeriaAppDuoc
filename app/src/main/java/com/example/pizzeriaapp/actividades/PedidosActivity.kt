package com.example.pizzeriaapp.actividades

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.lifecycle.lifecycleScope
import com.example.pizzeriaapp.componentes.PedidosProvider
import com.example.pizzeriaapp.intents.EnlacePedido
import com.example.pizzeriaapp.intents.IntentsImplicitos
import com.example.pizzeriaapp.intents.Navegacion
import com.example.pizzeriaapp.servicio.ExportacionPedidos
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.pedidos.PedidosViewModel
import com.example.pizzeriaapp.ui.pedidos.RutaPedidos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Gestión de pedidos: listado con actualizar, cancelar y compartir (intent implícito), exportación desde el
 * Content Provider y botón para tomar un pedido nuevo.
 *
 * También se abre desde fuera de la app: su intent-filter (AndroidManifest) acepta enlaces de confirmación
 * `pizzeriaapp://pedido/{id}`, y las notificaciones del servicio de seguimiento la abren con el id del pedido.
 */
class PedidosActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.PEDIDOS

    private val viewModel: PedidosViewModel by viewModels { PedidosViewModel.factory(repositorios) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sesionPermitida()) return
        mostrar(
            viewModels = listOf(viewModel),
            acciones = {
                IconButton(onClick = ::exportar) { Icon(Iconos.Exportar, contentDescription = "Exportar pedidos") }
            },
            botonFlotante = {
                ExtendedFloatingActionButton(
                    onClick = { navegar(Pantalla.NUEVO_PEDIDO) },
                    icon = { Icon(Iconos.Agregar, contentDescription = null) },
                    text = { Text("Nuevo pedido") },
                )
            },
        ) {
            RutaPedidos(viewModel, onCompartir = { abrirExterno(IntentsImplicitos.compartirPedido(it)) })
        }
        if (savedInstanceState == null) mostrarPedidoDe(intent)
    }

    /** launchMode="singleTop": si ya está abierta, un enlace o una notificación llegan aquí en vez de abrir otra. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        mostrarPedidoDe(intent)
    }

    /** Destaca el pedido que pide el intent: por extra (intent explícito) o por enlace de confirmación (intent-filter). */
    private fun mostrarPedidoDe(intent: Intent) {
        val porExtra: Int? = intent.getIntExtra(Navegacion.EXTRA_ID_PEDIDO, 0).takeIf { it > 0 }
        val idPedido: Int? = porExtra ?: EnlacePedido.idPedido(intent.data)
        when {
            idPedido != null -> viewModel.mostrarPedido(idPedido)
            intent.data != null -> Toast.makeText(this, "El enlace ${intent.data} no es de un pedido válido", Toast.LENGTH_LONG).show()
        }
    }

    /** Lee los pedidos a través del Content Provider (como lo haría otra app) y los comparte en CSV. */
    private fun exportar() {
        lifecycleScope.launch {
            val (columnas: List<String>, filas: List<List<Any?>>) = withContext(Dispatchers.IO) { leerProvider() }
            if (filas.isEmpty()) {
                Toast.makeText(this@PedidosActivity, "No hay pedidos para exportar", Toast.LENGTH_SHORT).show()
            } else {
                abrirExterno(IntentsImplicitos.compartirExportacion(ExportacionPedidos.csv(columnas, filas), filas.size))
            }
        }
    }

    private fun leerProvider(): Pair<List<String>, List<List<Any?>>> =
        contentResolver.query(PedidosProvider.URI_PEDIDOS, null, null, null, null)?.use { cursor ->
            val columnas: List<String> = cursor.columnNames.toList()
            val filas: List<List<Any?>> = buildList {
                while (cursor.moveToNext()) add(columnas.indices.map { cursor.getString(it) })
            }
            columnas to filas
        } ?: (ExportacionPedidos.COLUMNAS to emptyList())
}
