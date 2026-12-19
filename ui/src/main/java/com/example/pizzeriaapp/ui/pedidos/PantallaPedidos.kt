package com.example.pizzeriaapp.ui.pedidos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.FiltroEstado
import com.example.pizzeriaapp.modelo.FiltroPedidos
import com.example.pizzeriaapp.modelo.OrdenPedidos
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.comun.CampoBusqueda
import com.example.pizzeriaapp.ui.comun.ChipsFiltro
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.Selector
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.util.Formato
import java.time.LocalDateTime

/** Conecta el listado con su [PedidosViewModel]; compartir lo resuelve la Activity con un intent implícito. */
@Composable
fun RutaPedidos(viewModel: PedidosViewModel, onCompartir: (FichaPedido) -> Unit) {
    val todos: List<FichaPedido> by viewModel.pedidos.observeAsState(emptyList())
    val pedidos: List<FichaPedido> by viewModel.pedidosVisibles.observeAsState(emptyList())
    val filtro: FiltroPedidos by viewModel.filtro.observeAsState(FiltroPedidos())
    val destacado: Int? by viewModel.destacado.observeAsState()
    val progreso: String? by viewModel.progreso.observeAsState()
    PantallaPedidos(
        pedidos = pedidos,
        destacado = destacado,
        habilitado = progreso == null,
        onActualizar = viewModel::actualizar,
        onCancelar = viewModel::cancelar,
        onCompartir = onCompartir,
        totalPedidos = todos.size,
        filtro = filtro,
        onFiltro = viewModel::actualizarFiltro,
    )
}

/**
 * Pedidos en una LazyColumn, en el orden en que llegan (el ViewModel ya los filtró y ordenó). Arriba, si hay
 * [filtro], la búsqueda, los chips de estado y el orden. Cada tarjeta tiene el nombre del cliente (título),
 * el estado y botones para actualizar, cancelar y compartir el pedido; aparece y desaparece con un fundido.
 *
 * @param totalPedidos pedidos que hay en total (sin filtrar).
 * @param filtro null para no mostrar los controles de filtro.
 */
@Composable
fun PantallaPedidos(
    pedidos: List<FichaPedido>,
    destacado: Int?,
    habilitado: Boolean,
    onActualizar: (Int) -> Unit,
    onCancelar: (Int) -> Unit,
    onCompartir: (FichaPedido) -> Unit,
    totalPedidos: Int = pedidos.size,
    filtro: FiltroPedidos? = null,
    onFiltro: (FiltroPedidos) -> Unit = {},
) {
    val recientes: List<FichaPedido> = pedidos
    val lista: LazyListState = rememberLazyListState()
    var porCancelar: FichaPedido? by remember { mutableStateOf(null) } // diálogo de confirmación abierto

    LaunchedEffect(destacado, recientes.size) {
        val indice: Int = recientes.indexOfFirst { it.id == destacado }
        val encabezados: Int = if (filtro != null) 2 else 1 // título y filtros van antes de los pedidos
        if (indice >= 0) lista.animateScrollToItem(indice + encabezados)
    }

    ListaPantalla(lista) {
        item {
            val mostrados: String = if (pedidos.size == totalPedidos) "$totalPedidos" else "${pedidos.size} de $totalPedidos"
            Titulo("Pedidos registrados ($mostrados)")
        }
        if (filtro != null) item { ControlesFiltro(filtro, onFiltro) }
        when {
            totalPedidos == 0 -> item { Text("Todavía no hay pedidos. Toma uno con el botón Nuevo pedido.") }
            pedidos.isEmpty() -> item { Text("Ningún pedido cumple el filtro.") }
        }
        items(recientes, key = { it.id }) { pedido ->
            TarjetaPedido(
                modifier = Modifier.animateItem(),
                pedido = pedido,
                destacado = pedido.id == destacado,
                habilitado = habilitado,
                onActualizar = { onActualizar(pedido.id) },
                onCancelar = { porCancelar = pedido },
                onCompartir = { onCompartir(pedido) },
            )
        }
    }

    porCancelar?.let { pedido ->
        AlertDialog(
            onDismissRequest = { porCancelar = null },
            title = { Text("¿Cancelar el pedido #${pedido.id}?") },
            text = { Text("Se eliminará el pedido de ${pedido.cliente.nombre} (${pedido.detalle}) y los ingredientes volverán al inventario.") },
            confirmButton = {
                TextButton(onClick = {
                    porCancelar = null
                    onCancelar(pedido.id)
                }) { Text("Sí, cancelar") }
            },
            dismissButton = { TextButton(onClick = { porCancelar = null }) { Text("No") } },
        )
    }
}

/** Búsqueda, filtro por estado (chips) y orden de la lista. */
@Composable
private fun ControlesFiltro(filtro: FiltroPedidos, onFiltro: (FiltroPedidos) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CampoBusqueda("Buscar por cliente, número o producto", filtro.texto) { onFiltro(filtro.copy(texto = it)) }
        ChipsFiltro(FiltroEstado.entries, filtro.estado, FiltroEstado::nombreVisible) { onFiltro(filtro.copy(estado = it)) }
        Selector(
            etiqueta = "Ordenar por",
            opciones = OrdenPedidos.entries,
            elegido = filtro.orden,
            texto = OrdenPedidos::nombreVisible,
            habilitado = true,
        ) { onFiltro(filtro.copy(orden = it)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaPedido(
    pedido: FichaPedido,
    destacado: Boolean,
    habilitado: Boolean,
    onActualizar: () -> Unit,
    onCancelar: () -> Unit,
    onCompartir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (destacado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pedido.cliente.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("#${pedido.id}", style = MaterialTheme.typography.labelLarge)
            }
            EtiquetaEstado(pedido)
            Text("${pedido.detalle} · ${Formato.precio(pedido.total)}", style = MaterialTheme.typography.bodyMedium)
            pedido.repartidor?.let { Text("Repartidor: $it", style = MaterialTheme.typography.bodySmall) }
            pedido.notas?.let { Text("Notas: $it", style = MaterialTheme.typography.bodySmall) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                pedido.siguientePaso?.let { paso ->
                    FilledTonalButton(onClick = onActualizar, enabled = habilitado) {
                        Icon(Iconos.Avanzar, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text(paso)
                    }
                }
                if (pedido.cancelable) {
                    OutlinedButton(onClick = onCancelar, enabled = habilitado) {
                        Icon(Iconos.Cancelar, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Cancelar")
                    }
                }
                IconButton(onClick = onCompartir) {
                    Icon(Iconos.Compartir, contentDescription = "Compartir pedido #${pedido.id}")
                }
            }
        }
    }
}

/** Estado del pedido como etiqueta de color: amarillo (preparación), naranja (listo), rojo (en camino), neutro (entregado). */
@Composable
private fun EtiquetaEstado(pedido: FichaPedido) {
    val esquema = MaterialTheme.colorScheme
    val (fondo: Color, texto: Color) = when {
        pedido.entregado -> esquema.surface to esquema.onSurface
        pedido.estado == EstadoPedido.EN_PREPARACION -> esquema.tertiaryContainer to esquema.onTertiaryContainer
        pedido.estado == EstadoPedido.LISTO -> esquema.secondaryContainer to esquema.onSecondaryContainer
        else -> esquema.primary to esquema.onPrimary
    }
    Surface(color = fondo, contentColor = texto, shape = MaterialTheme.shapes.small) {
        Text(
            text = "Estado: ${pedido.estadoVisible}",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaPedidosPreview() {
    val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "", "+56 9 1234-5678", "Av. Siempre Viva 123")
    fun ficha(id: Int, estado: EstadoPedido, repartidor: String? = null, entregado: Boolean = false) = FichaPedido(
        id, ana, LocalDateTime.now(), "2 x Margarita", 2, 14256, estado, repartidor, entregado, notas = null, comprobante = "",
    )
    PizzeriaAppTheme {
        PantallaPedidos(
            pedidos = listOf(
                ficha(3, EstadoPedido.EN_PREPARACION),
                ficha(2, EstadoPedido.LISTO),
                ficha(1, EstadoPedido.EN_CAMINO, "Camila Rojas", entregado = true),
            ),
            destacado = 3,
            habilitado = true,
            onActualizar = {},
            onCancelar = {},
            onCompartir = {},
            filtro = FiltroPedidos(),
        )
    }
}
