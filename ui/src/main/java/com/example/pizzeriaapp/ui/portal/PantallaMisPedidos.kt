package com.example.pizzeriaapp.ui.portal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.comun.AparecerConFundido
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.util.Formato
import java.time.LocalDateTime

/** Conecta el portal del cliente con su [MisPedidosViewModel]. */
@Composable
fun RutaMisPedidos(viewModel: MisPedidosViewModel) {
    val pedidos: PedidosCliente by viewModel.pedidos.observeAsState(PedidosCliente())
    val promocion: String? by viewModel.promocion.observeAsState()
    PantallaMisPedidos(nombre = viewModel.usuario?.nombre ?: "", pedidos = pedidos, promocion = promocion)
}

/** Portal del cliente: saludo, promoción vigente, pedidos en curso con su avance e historial de pedidos entregados. */
@Composable
fun PantallaMisPedidos(nombre: String, pedidos: PedidosCliente, promocion: String?) {
    ListaPantalla {
        item {
            AparecerConFundido {
                Column {
                    Text("Hola, $nombre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Aquí ves el estado de tus pedidos. Te avisaremos con una notificación cuando vayan en camino y cuando lleguen.")
                }
            }
        }
        item {
            AparecerConFundido(visible = promocion != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Promoción especial", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(promocion ?: "")
                    }
                }
            }
        }
        item { Titulo("Pedidos en curso (${pedidos.enCurso.size})") }
        if (pedidos.enCurso.isEmpty()) item { Text("No tienes pedidos en curso.") }
        items(pedidos.enCurso, key = { it.id }) { pedido -> TarjetaSeguimiento(pedido, Modifier.animateItem()) }
        item { Titulo("Historial (${pedidos.historial.size})") }
        if (pedidos.historial.isEmpty()) item { Text("Todavía no tienes pedidos entregados.") }
        items(pedidos.historial, key = { it.id }) { pedido -> TarjetaHistorial(pedido, Modifier.animateItem()) }
    }
}

/** Etapas que recorre un pedido, en orden, para mostrar su avance. */
private val ETAPAS: List<String> = EstadoPedido.entries.map { it.nombreVisible } + FichaPedido.ESTADO_ENTREGADO

@Composable
private fun TarjetaSeguimiento(pedido: FichaPedido, modifier: Modifier = Modifier) {
    val etapa: Int = ETAPAS.indexOf(pedido.estadoVisible)
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pedido #${pedido.id}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(pedido.estadoVisible, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text("${pedido.detalle} · ${Formato.precio(pedido.total)}")
            LinearProgressIndicator(progress = { (etapa + 1f) / ETAPAS.size }, modifier = Modifier.fillMaxWidth())
            Text(ETAPAS.joinToString("  →  "), style = MaterialTheme.typography.bodySmall)
            if (pedido.enCamino) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Iconos.Repartidor, contentDescription = null)
                    Text("${pedido.repartidor} va en camino: ¡tu pedido está por llegar!", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TarjetaHistorial(pedido: FichaPedido, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Pedido #${pedido.id} · ${Formato.fecha(pedido.fecha)}", fontWeight = FontWeight.SemiBold)
            Text("${pedido.detalle} · ${Formato.precio(pedido.total)}", style = MaterialTheme.typography.bodySmall)
            Text("Entregado por ${pedido.repartidor ?: "nuestro repartidor"}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaMisPedidosPreview() {
    val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "", "+56 9 1234-5678", "Av. Siempre Viva 123")
    fun ficha(id: Int, estado: EstadoPedido, entregado: Boolean = false) =
        FichaPedido(id, ana, LocalDateTime.now(), "1 x Margarita", 1, 7128, estado, "Camila Rojas", entregado, null, "")
    PizzeriaAppTheme {
        PantallaMisPedidos(
            nombre = "Ana Pérez",
            pedidos = PedidosCliente(listOf(ficha(3, EstadoPedido.EN_CAMINO)), listOf(ficha(1, EstadoPedido.EN_CAMINO, entregado = true))),
            promocion = "Oferta especial: Combo Familiar a \$18.990 (ahorras \$1.980).",
        )
    }
}
