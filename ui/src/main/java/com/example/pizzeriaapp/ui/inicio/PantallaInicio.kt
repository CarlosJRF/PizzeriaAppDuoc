package com.example.pizzeriaapp.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.icono
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Conecta la pantalla de inicio con su [MainViewModel]: observa el estado y le pasa las acciones. */
@Composable
fun RutaInicio(viewModel: MainViewModel, onNavegar: (Pantalla) -> Unit) {
    val resumen: ResumenSistema? by viewModel.resumen.observeAsState()
    val progreso: String? by viewModel.progreso.observeAsState()
    PantallaInicio(
        resumen = resumen,
        promocionVigente = viewModel.promocionVigente,
        ocupado = progreso != null,
        onGenerarResumen = viewModel::generarResumen,
        onNavegar = onNavegar,
    )
}

/** Pantalla principal: bienvenida, resumen de clientes y pedidos, y accesos a cada sección. */
@Composable
fun PantallaInicio(
    resumen: ResumenSistema?,
    promocionVigente: Boolean,
    ocupado: Boolean,
    onGenerarResumen: () -> Unit,
    onNavegar: (Pantalla) -> Unit,
) {
    ListaPantalla {
        item {
            Column {
                Text(
                    text = "Bienvenidos a la mejor pizzería de la ciudad",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (promocionVigente) {
                    Text(
                        text = "Promoción ${Promociones.NOMBRE} vigente: los productos ★ tienen descuento",
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item { TarjetaResumen(resumen, ocupado, onGenerarResumen) }
        item {
            Text(
                "Usa el menú de arriba o estos accesos para gestionar la pizzería:",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        items(Pantalla.entries.filter { it != Pantalla.INICIO }) { destino ->
            OutlinedButton(onClick = { onNavegar(destino) }, modifier = Modifier.fillMaxWidth()) {
                Icon(destino.icono, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text(destino.titulo)
            }
        }
    }
}

/** Mensaje de resumen: total de clientes, total de pedidos y último cliente registrado. */
@Composable
fun TarjetaResumen(resumen: ResumenSistema?, ocupado: Boolean, onGenerarResumen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Titulo("Resumen")
            val sinDatos = "…"
            Text("Clientes registrados: ${resumen?.totalClientes ?: sinDatos}")
            Text("Pedidos realizados: ${resumen?.totalPedidos ?: sinDatos}")
            Text("Último cliente registrado: ${resumen?.let { it.ultimoCliente ?: "ninguno" } ?: sinDatos}")
            Button(onClick = onGenerarResumen, enabled = !ocupado, modifier = Modifier.padding(top = 8.dp)) {
                Icon(Iconos.Actualizar, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text("Generar resumen")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaInicioPreview() {
    PizzeriaAppTheme {
        PantallaInicio(
            resumen = ResumenSistema(totalClientes = 2, totalPedidos = 3, ultimoCliente = "Ana Pérez"),
            promocionVigente = true,
            ocupado = false,
            onGenerarResumen = {},
            onNavegar = {},
        )
    }
}
