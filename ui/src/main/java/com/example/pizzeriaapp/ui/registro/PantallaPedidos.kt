package com.example.pizzeriaapp.ui.registro

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.TarjetaProducto
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.util.Formato

/** Conecta la pantalla de pedidos con el [RegistroViewModel]. */
@Composable
fun RutaPedidos(viewModel: RegistroViewModel) {
    val clientes: List<Cliente> by viewModel.clientes.observeAsState(emptyList())
    val clienteSeleccionado: Cliente? by viewModel.clienteSeleccionado.observeAsState()
    val catalogo: List<ProductoDisponible> by viewModel.catalogo.observeAsState(emptyList())
    val pedidos: List<Pedido> by viewModel.pedidos.observeAsState(emptyList())
    val progreso: String? by viewModel.progreso.observeAsState()
    PantallaPedidos(
        clientes = clientes,
        clienteSeleccionado = clienteSeleccionado,
        catalogo = catalogo,
        pedidos = pedidos,
        promocionVigente = viewModel.promocionVigente,
        habilitado = progreso == null,
        onElegirCliente = viewModel::seleccionarCliente,
        onPedir = viewModel::pedir,
    )
}

/** Registro de pedidos: elegir cliente, pedir productos y ver los pedidos realizados. */
@Composable
fun PantallaPedidos(
    clientes: List<Cliente>,
    clienteSeleccionado: Cliente?,
    catalogo: List<ProductoDisponible>,
    pedidos: List<Pedido>,
    promocionVigente: Boolean,
    habilitado: Boolean,
    onElegirCliente: (Cliente) -> Unit,
    onPedir: (Producto) -> Unit,
) {
    ListaPantalla {
        item { SelectorCliente(clientes, clienteSeleccionado, onElegirCliente) }
        item { Titulo("Pedidos realizados (${pedidos.size})") }
        if (pedidos.isEmpty()) item { Text("Todavía no hay pedidos.") }
        items(pedidos.asReversed(), key = { it.id }) { pedido -> TarjetaPedido(pedido) }
        item { Titulo("Agregar pedido") }
        items(catalogo, key = { "producto-${it.producto.id}" }) { disponible ->
            TarjetaProducto(disponible, promocionVigente) {
                FilledTonalButton(
                    onClick = { onPedir(disponible.producto) },
                    enabled = habilitado && clienteSeleccionado != null && !disponible.agotado,
                ) { Text("Pedir") }
            }
        }
    }
}

@Composable
private fun TarjetaPedido(pedido: Pedido) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Pedido #${pedido.id} · ${pedido.cliente.nombre}", fontWeight = FontWeight.SemiBold)
            Text(pedido.cantidades.entries.joinToString { (producto, unidades) -> "$unidades x ${producto.nombre}" })
            Text("${Formato.precio(pedido.total)} · ${pedido.estadoVisible}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Elige a nombre de qué cliente se registran los pedidos (menú desplegable). */
@Composable
private fun SelectorCliente(clientes: List<Cliente>, elegido: Cliente?, onElegir: (Cliente) -> Unit) {
    var abierto: Boolean by remember { mutableStateOf(false) } // estado solo visual: si el menú está abierto
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Titulo("Cliente del pedido")
            if (elegido == null) {
                Text("Registra un cliente en la sección Clientes para poder hacer pedidos.")
            } else {
                Box {
                    OutlinedButton(onClick = { abierto = true }) {
                        Icon(Iconos.Cliente, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text(elegido.nombre)
                    }
                    DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                        clientes.forEach { cliente ->
                            DropdownMenuItem(
                                text = { Text(cliente.nombre) },
                                leadingIcon = { Icon(Iconos.Cliente, contentDescription = null) },
                                onClick = {
                                    abierto = false
                                    onElegir(cliente)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
