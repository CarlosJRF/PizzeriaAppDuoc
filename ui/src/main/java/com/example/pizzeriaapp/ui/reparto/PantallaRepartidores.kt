package com.example.pizzeriaapp.ui.reparto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FichaRepartidor
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Conecta el seguimiento con su [SeguimientoViewModel]; llamar lo resuelve la Activity con un intent implícito. */
@Composable
fun RutaRepartidores(viewModel: SeguimientoViewModel, onLlamar: (String) -> Unit) {
    val repartidores: List<FichaRepartidor> by viewModel.repartidores.observeAsState(emptyList())
    val enCamino: List<FichaPedido> by viewModel.enCamino.observeAsState(emptyList())
    val progreso: String? by viewModel.progreso.observeAsState()
    PantallaRepartidores(repartidores, enCamino, habilitado = progreso == null, onEntregar = viewModel::entregar, onLlamar = onLlamar)
}

/** Repartidores con su estado y pedidos en camino, con el botón para registrar la entrega. */
@Composable
fun PantallaRepartidores(
    repartidores: List<FichaRepartidor>,
    enCamino: List<FichaPedido>,
    habilitado: Boolean,
    onEntregar: (Int) -> Unit,
    onLlamar: (String) -> Unit,
) {
    ListaPantalla {
        item { Titulo("Repartidores (${repartidores.count { it.disponible }} de ${repartidores.size} disponibles)") }
        items(repartidores, key = { "repartidor-${it.id}" }) { repartidor -> TarjetaRepartidor(repartidor, onLlamar) }
        item { Titulo("Pedidos en camino (${enCamino.size})") }
        if (enCamino.isEmpty()) {
            item { Text("No hay pedidos en camino. Envía un pedido listo a reparto desde la sección Pedidos.") }
        } else {
            item {
                Text(
                    "Mientras un pedido va en camino, el servicio de seguimiento notifica al cliente y registra la entrega " +
                        "al terminar el recorrido, aunque la app quede en segundo plano.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        items(enCamino, key = { "pedido-${it.id}" }) { pedido ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pedido #${pedido.id} · ${pedido.cliente.nombre}", fontWeight = FontWeight.SemiBold)
                    Text("${pedido.repartidor} lo lleva a ${pedido.cliente.direccion.ifBlank { "la dirección del cliente" }}")
                    FilledTonalButton(onClick = { onEntregar(pedido.id) }, enabled = habilitado) { Text("Marcar entregado") }
                }
            }
        }
    }
}

@Composable
private fun TarjetaRepartidor(repartidor: FichaRepartidor, onLlamar: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (repartidor.disponible) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Iconos.Repartidor, contentDescription = null, modifier = Modifier.padding(end = 12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(repartidor.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("A ${repartidor.distanciaKm} km de la pizzería", style = MaterialTheme.typography.bodySmall)
                Text(repartidor.estadoVisible, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = { onLlamar(repartidor.telefono) }) {
                Icon(Iconos.Llamar, contentDescription = "Llamar a ${repartidor.nombre}")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaRepartidoresPreview() {
    PizzeriaAppTheme {
        PantallaRepartidores(
            repartidores = listOf(
                FichaRepartidor(1, "Pedro Soto", "+56911111111", 2.5, disponible = true, pedidoEnCurso = null),
                FichaRepartidor(2, "Camila Rojas", "+56922222222", 0.8, disponible = true, pedidoEnCurso = null),
            ),
            enCamino = emptyList(),
            habilitado = true,
            onEntregar = {},
            onLlamar = {},
        )
    }
}
