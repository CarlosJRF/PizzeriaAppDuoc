package com.example.pizzeriaapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.repositorio.DatosIniciales
import com.example.pizzeriaapp.servicio.ProductoDisponible
import com.example.pizzeriaapp.servicio.ResumenSistema
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.util.Formato

/** Pantalla inicial conectada al [PizzeriaViewModel]: observa sus LiveData y le envía las acciones del usuario. */
@Composable
fun PantallaInicio(viewModel: PizzeriaViewModel, modifier: Modifier = Modifier) {
    val resumen: ResumenSistema? by viewModel.resumen.observeAsState()
    val catalogo: List<ProductoDisponible> by viewModel.catalogo.observeAsState(emptyList())
    val ocupado: Boolean by viewModel.ocupado.observeAsState(false)
    val aviso: Aviso? by viewModel.aviso.observeAsState()

    val snackbar: SnackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(aviso) {
        aviso?.let {
            snackbar.showSnackbar(it.texto, withDismissAction = true, duration = SnackbarDuration.Long)
            viewModel.avisoMostrado()
        }
    }

    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbar) }) { innerPadding ->
        PantallaPrincipal(
            resumen = resumen ?: ResumenSistema(0, 0, null),
            catalogo = catalogo,
            promocionVigente = viewModel.promocionVigente,
            ocupado = ocupado,
            onRegistrar = viewModel::registrarCliente,
            onPedir = viewModel::pedir,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
fun Greeting(modifier: Modifier = Modifier) {
    Text(
        text = "Bienvenidos a la mejor pizzería de la ciudad",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = modifier,
    )
}

/** Bienvenida, resumen de datos, registro de clientes y catálogo con botón para pedir. */
@Composable
fun PantallaPrincipal(
    resumen: ResumenSistema,
    catalogo: List<ProductoDisponible>,
    promocionVigente: Boolean,
    ocupado: Boolean,
    onRegistrar: (nombre: String, email: String, password: String, telefono: String, direccion: String, alRegistrar: () -> Unit) -> Unit,
    onPedir: (Producto) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column {
                Greeting()
                if (promocionVigente) {
                    Text(
                        text = "Promoción ${Promociones.NOMBRE} vigente: los productos ★ tienen descuento",
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item { TarjetaResumen(resumen) }
        item { FormularioCliente(habilitado = !ocupado, onRegistrar = onRegistrar) }
        item {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text("Catálogo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = resumen.ultimoCliente?.let { "Los pedidos se registran a nombre de $it" }
                        ?: "Registra un cliente para poder hacer pedidos",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        items(catalogo, key = { it.producto.id }) { (producto, disponibilidad) ->
            TarjetaProducto(
                producto = producto,
                disponibilidad = disponibilidad,
                promocionVigente = promocionVigente,
                puedePedir = !ocupado && resumen.ultimoCliente != null && disponibilidad != "AGOTADO",
                onPedir = { onPedir(producto) },
            )
        }
    }
}

/** Mensaje de resumen: total de clientes, total de pedidos y último cliente registrado. */
@Composable
fun TarjetaResumen(resumen: ResumenSistema, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Resumen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Clientes registrados: ${resumen.totalClientes}")
            Text("Pedidos realizados: ${resumen.totalPedidos}")
            Text("Último cliente registrado: ${resumen.ultimoCliente ?: "ninguno"}")
        }
    }
}

@Composable
fun FormularioCliente(
    habilitado: Boolean,
    onRegistrar: (nombre: String, email: String, password: String, telefono: String, direccion: String, alRegistrar: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var nombre: String by rememberSaveable { mutableStateOf("") }
    var email: String by rememberSaveable { mutableStateOf("") }
    var telefono: String by rememberSaveable { mutableStateOf("") }
    var direccion: String by rememberSaveable { mutableStateOf("") }
    var password: String by remember { mutableStateOf("") } // no se guarda en el estado de la Activity

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Registrar cliente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Campo("Nombre", nombre, habilitado) { nombre = it }
            Campo("Email", email, habilitado, KeyboardOptions(keyboardType = KeyboardType.Email)) { email = it }
            Campo("Teléfono", telefono, habilitado, KeyboardOptions(keyboardType = KeyboardType.Phone)) { telefono = it }
            Campo("Dirección", direccion, habilitado) { direccion = it }
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña") },
                enabled = habilitado,
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onRegistrar(nombre, email, password, telefono, direccion) {
                        nombre = ""; email = ""; telefono = ""; direccion = ""; password = ""
                    }
                },
                enabled = habilitado,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(if (habilitado) "Registrar" else "Procesando…")
            }
        }
    }
}

@Composable
private fun Campo(
    etiqueta: String,
    valor: String,
    habilitado: Boolean,
    teclado: KeyboardOptions = KeyboardOptions.Default,
    onCambio: (String) -> Unit,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        enabled = habilitado,
        singleLine = true,
        keyboardOptions = teclado,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun TarjetaProducto(
    producto: Producto,
    disponibilidad: String,
    promocionVigente: Boolean,
    puedePedir: Boolean,
    onPedir: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                val estrella: String = if (promocionVigente && producto.esPromocionable) "★ " else ""
                Text(text = "$estrella${producto.nombre}", fontWeight = FontWeight.SemiBold)
                Text(text = "${Formato.precio(producto.precio)} · ${producto.categoria.nombreVisible} · $disponibilidad")
                producto.promocion?.takeIf { promocionVigente }?.let { promocion ->
                    Text(text = promocion.descripcion, style = MaterialTheme.typography.bodySmall)
                }
            }
            FilledTonalButton(onClick = onPedir, enabled = puedePedir) { Text("Pedir") }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaPrincipalPreview() {
    PizzeriaAppTheme {
        PantallaPrincipal(
            resumen = ResumenSistema(totalClientes = 2, totalPedidos = 3, ultimoCliente = "Ana Pérez"),
            catalogo = DatosIniciales.productos.take(4).map { ProductoDisponible(it, "stock: 10") },
            promocionVigente = true,
            ocupado = false,
            onRegistrar = { _, _, _, _, _, _ -> },
            onPedir = {},
        )
    }
}
