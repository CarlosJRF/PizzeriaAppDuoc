package com.example.pizzeriaapp.ui.registro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FichaCliente
import com.example.pizzeriaapp.modelo.FiltroClientes
import com.example.pizzeriaapp.modelo.OrdenClientes
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.comun.Campo
import com.example.pizzeriaapp.ui.comun.CampoBusqueda
import com.example.pizzeriaapp.ui.comun.ChipsFiltro
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.util.Formato

/** Conecta la pantalla de clientes con el [RegistroViewModel]. */
@Composable
fun RutaClientes(viewModel: RegistroViewModel) {
    val formulario: FormularioCliente by viewModel.formulario.observeAsState(FormularioCliente())
    val idEditando: Int? by viewModel.idEditando.observeAsState()
    val clientes: List<FichaCliente> by viewModel.fichasVisibles.observeAsState(emptyList())
    val todos: List<Cliente> by viewModel.clientes.observeAsState(emptyList())
    val filtro: FiltroClientes by viewModel.filtroClientes.observeAsState(FiltroClientes())
    val historial: FichaCliente? by viewModel.historial.observeAsState()
    val progreso: String? by viewModel.progreso.observeAsState()
    PantallaClientes(
        formulario = formulario,
        editando = idEditando != null,
        clientes = clientes,
        totalClientes = todos.size,
        filtro = filtro,
        historial = historial,
        habilitado = progreso == null,
        acciones = AccionesClientes(
            onCambio = viewModel::actualizarFormulario,
            onGuardar = viewModel::guardarCliente,
            onCancelarEdicion = viewModel::cancelarEdicion,
            onEditar = viewModel::editarCliente,
            onEliminar = viewModel::eliminarCliente,
            onVerHistorial = viewModel::verHistorial,
            onCerrarHistorial = viewModel::cerrarHistorial,
            onFiltro = viewModel::actualizarFiltroClientes,
        ),
    )
}

/** Lo que el usuario puede hacer en la pantalla de clientes (agrupado para no pasar diez parámetros sueltos). */
data class AccionesClientes(
    val onCambio: (FormularioCliente) -> Unit = {},
    val onGuardar: () -> Unit = {},
    val onCancelarEdicion: () -> Unit = {},
    val onEditar: (FichaCliente) -> Unit = {},
    val onEliminar: (Int) -> Unit = {},
    val onVerHistorial: (Int) -> Unit = {},
    val onCerrarHistorial: () -> Unit = {},
    val onFiltro: (FiltroClientes) -> Unit = {},
)

/**
 * Gestión de clientes: formulario para registrar o editar, búsqueda y orden de la lista, y por cada cliente
 * los botones editar, ver historial de pedidos y eliminar (con confirmación). Las tarjetas aparecen y
 * desaparecen con un fundido al filtrar, agregar o eliminar.
 */
@Composable
fun PantallaClientes(
    formulario: FormularioCliente,
    editando: Boolean,
    clientes: List<FichaCliente>,
    totalClientes: Int,
    filtro: FiltroClientes,
    historial: FichaCliente?,
    habilitado: Boolean,
    acciones: AccionesClientes,
) {
    var porEliminar: FichaCliente? by remember { mutableStateOf(null) } // diálogo de confirmación abierto

    ListaPantalla {
        item { TarjetaRegistroCliente(formulario, editando, habilitado, acciones) }
        item { Titulo("Clientes registrados ($totalClientes)") }
        if (totalClientes > 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoBusqueda("Buscar por nombre, email, teléfono o dirección", filtro.texto) { acciones.onFiltro(filtro.copy(texto = it)) }
                    ChipsFiltro(OrdenClientes.entries, filtro.orden, OrdenClientes::nombreVisible) { acciones.onFiltro(filtro.copy(orden = it)) }
                }
            }
        }
        when {
            totalClientes == 0 -> item { Text("Todavía no hay clientes registrados.") }
            clientes.isEmpty() -> item { Text("Ningún cliente coincide con \"${filtro.texto}\".") }
        }
        items(clientes, key = { it.id }) { cliente ->
            TarjetaCliente(
                cliente = cliente,
                habilitado = habilitado,
                onEditar = { acciones.onEditar(cliente) },
                onHistorial = { acciones.onVerHistorial(cliente.id) },
                onEliminar = { porEliminar = cliente },
                modifier = Modifier.animateItem(),
            )
        }
    }

    porEliminar?.let { cliente ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("¿Eliminar a ${cliente.nombre}?") },
            text = {
                Text(
                    if (cliente.eliminable) {
                        "Se borrarán sus datos de contacto. Sus pedidos entregados se conservan en el historial."
                    } else {
                        "Tiene ${cliente.pedidosEnCurso} pedido(s) en curso: no se podrá eliminar hasta que se entreguen o se cancelen."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    porEliminar = null
                    acciones.onEliminar(cliente.id)
                }) { Text("Sí, eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("No") } },
        )
    }

    historial?.let { DialogoHistorial(it, acciones.onCerrarHistorial) }
}

/** Formulario de registro o edición: muestra los valores del [formulario] y avisa cada cambio. */
@Composable
fun TarjetaRegistroCliente(
    formulario: FormularioCliente,
    editando: Boolean,
    habilitado: Boolean,
    acciones: AccionesClientes,
) {
    val onCambio: (FormularioCliente) -> Unit = acciones.onCambio
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (editando) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else CardDefaults.cardColors(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Titulo(if (editando) "Editar cliente" else "Registrar cliente")
            Campo("Nombre", formulario.nombre, habilitado) { onCambio(formulario.copy(nombre = it)) }
            Campo("Email", formulario.email, habilitado, KeyboardOptions(keyboardType = KeyboardType.Email)) {
                onCambio(formulario.copy(email = it))
            }
            Campo("Teléfono", formulario.telefono, habilitado, KeyboardOptions(keyboardType = KeyboardType.Phone)) {
                onCambio(formulario.copy(telefono = it))
            }
            Campo("Dirección", formulario.direccion, habilitado) { onCambio(formulario.copy(direccion = it)) }
            Campo(
                etiqueta = "Preferencias de compra",
                valor = formulario.preferencias,
                habilitado = habilitado,
                ayuda = "Opcional: ingredientes que evita, forma de pago, horario de entrega...",
                lineas = 2,
            ) { onCambio(formulario.copy(preferencias = it)) }
            // La contraseña se pide al registrar; al editar no se cambia (para eso está la recuperación de contraseña).
            AnimatedVisibility(visible = !editando, enter = fadeIn(), exit = fadeOut()) {
                Campo(
                    etiqueta = "Contraseña",
                    valor = formulario.password,
                    habilitado = habilitado,
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
                    transformacion = PasswordVisualTransformation(),
                    ayuda = "Con su email y esta contraseña el cliente entra a ver sus pedidos",
                ) { onCambio(formulario.copy(password = it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Button(onClick = acciones.onGuardar, enabled = habilitado) {
                    Text(if (editando) "Guardar cambios" else "Registrar")
                }
                if (editando) {
                    OutlinedButton(onClick = acciones.onCancelarEdicion, enabled = habilitado) { Text("Descartar cambios") }
                }
            }
        }
    }
}

@Composable
private fun TarjetaCliente(
    cliente: FichaCliente,
    habilitado: Boolean,
    onEditar: () -> Unit,
    onHistorial: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(cliente.nombre, fontWeight = FontWeight.SemiBold)
                Text("${cliente.email} · ${cliente.telefono}", style = MaterialTheme.typography.bodySmall)
                Text(cliente.direccion, style = MaterialTheme.typography.bodySmall)
                if (cliente.preferencias.isNotBlank()) {
                    Text("Preferencias: ${cliente.preferencias}", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = resumenPedidos(cliente),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onHistorial) { Icon(Iconos.Historial, contentDescription = "Historial de ${cliente.nombre}") }
            IconButton(onClick = onEditar, enabled = habilitado) { Icon(Iconos.Editar, contentDescription = "Editar a ${cliente.nombre}") }
            IconButton(onClick = onEliminar, enabled = habilitado) { Icon(Iconos.Eliminar, contentDescription = "Eliminar a ${cliente.nombre}") }
        }
    }
}

private fun resumenPedidos(cliente: FichaCliente): String = when (cliente.totalPedidos) {
    0 -> "Sin pedidos"
    else -> "${cliente.totalPedidos} pedido(s) · ${cliente.pedidosEnCurso} en curso · ${Formato.precio(cliente.totalGastado)} en total"
}

/** Historial de pedidos del cliente, del más reciente al más antiguo. */
@Composable
private fun DialogoHistorial(cliente: FichaCliente, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Historial de ${cliente.nombre}") },
        text = {
            if (cliente.historial.isEmpty()) {
                Text("Todavía no tiene pedidos.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text(resumenPedidos(cliente), fontWeight = FontWeight.SemiBold) }
                    items(cliente.historial, key = { it.id }) { pedido ->
                        Column(modifier = Modifier.animateItem()) {
                            HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
                            Text("#${pedido.id} · ${Formato.fecha(pedido.fecha)} · ${pedido.estadoVisible}", fontWeight = FontWeight.SemiBold)
                            Text("${pedido.detalle} · ${Formato.precio(pedido.total)}", style = MaterialTheme.typography.bodySmall)
                            pedido.notas?.let { Text("Notas: $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } },
    )
}

@Preview(showBackground = true)
@Composable
fun PantallaClientesPreview() {
    val ana = Cliente(2, "Ana Pérez", "ana@duoc.cl", "", "+56 9 1234-5678", "Av. Siempre Viva 123", "Sin cebolla")
    PizzeriaAppTheme {
        PantallaClientes(
            formulario = FormularioCliente(nombre = "Luis Soto"),
            editando = false,
            clientes = listOf(FichaCliente.de(ana, emptyList())),
            totalClientes = 1,
            filtro = FiltroClientes(),
            historial = null,
            habilitado = true,
            acciones = AccionesClientes(),
        )
    }
}
