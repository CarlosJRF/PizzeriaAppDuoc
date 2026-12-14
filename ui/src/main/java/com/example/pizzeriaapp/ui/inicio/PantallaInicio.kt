package com.example.pizzeriaapp.ui.inicio

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.R
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.icono
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Desde este ancho la pantalla principal se divide en dos columnas (tablets, teléfonos en horizontal). */
private val ANCHO_DOS_COLUMNAS: Dp = 600.dp

/** Secciones a las que se llega con los botones de la pantalla principal (Nuevo pedido va aparte, destacado). */
val SECCIONES_INICIO: List<Pantalla> = listOf(Pantalla.PEDIDOS, Pantalla.CLIENTES, Pantalla.REPARTIDORES, Pantalla.PRODUCTOS)

const val RESUMEN_APP =
    "Gestiona la pizzería desde un solo lugar: registra clientes, toma pedidos con validación en línea, " +
        "sigue su estado hasta la entrega y revisa en qué anda cada repartidor."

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

/**
 * Pantalla principal: logotipo, resumen breve de la app y del sistema, y botones hacia cada sección.
 * En pantallas angostas todo va en una columna; en anchas, la presentación a la izquierda y las acciones a la derecha.
 */
@Composable
fun PantallaInicio(
    resumen: ResumenSistema?,
    promocionVigente: Boolean,
    ocupado: Boolean,
    onGenerarResumen: () -> Unit,
    onNavegar: (Pantalla) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val dosColumnas: Boolean = maxWidth >= ANCHO_DOS_COLUMNAS
        val desplazamiento = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)
        if (dosColumnas) {
            Row(
                modifier = desplazamiento.widthIn(max = 960.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Presentacion(promocionVigente, Modifier.weight(1f))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TarjetaResumen(resumen, ocupado, onGenerarResumen)
                    BotonesSecciones(onNavegar)
                }
            }
        } else {
            Column(
                modifier = desplazamiento.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Presentacion(promocionVigente, Modifier.fillMaxWidth())
                TarjetaResumen(resumen, ocupado, onGenerarResumen)
                BotonesSecciones(onNavegar)
            }
        }
    }
}

/** Logotipo, nombre y resumen breve de la aplicación. */
@Composable
private fun Presentacion(promocionVigente: Boolean, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Image(
            painter = painterResource(R.drawable.logo_pizzeria),
            contentDescription = "Logotipo de la pizzería",
            modifier = Modifier.size(140.dp),
        )
        Text(
            text = "DuocPizza",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Bienvenidos a la mejor pizzería de la ciudad",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(RESUMEN_APP, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (promocionVigente) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Text(
                    text = "Promoción ${Promociones.NOMBRE} vigente: los productos ★ tienen descuento",
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Botón destacado para tomar un pedido y botones hacia Pedidos, Clientes, Repartidores y Productos. */
@Composable
private fun BotonesSecciones(onNavegar: (Pantalla) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onNavegar(Pantalla.NUEVO_PEDIDO) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Pantalla.NUEVO_PEDIDO.icono, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text(Pantalla.NUEVO_PEDIDO.titulo)
        }
        SECCIONES_INICIO.forEach { destino ->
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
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

@Preview(name = "Teléfono", showBackground = true, device = Devices.PIXEL_7)
@Preview(name = "Teléfono horizontal", showBackground = true, device = "spec:width=891dp,height=411dp")
@Preview(name = "Tablet", showBackground = true, device = Devices.PIXEL_TABLET)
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
