package com.example.pizzeriaapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.repositorio.DatosIniciales
import com.example.pizzeriaapp.servicio.ProductoDisponible
import com.example.pizzeriaapp.servicio.ResumenSistema
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.util.Formato

/** Lista con el espaciado común de todas las pantallas. */
@Composable
private fun ListaPantalla(contenido: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = contenido,
    )
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

// ---------------------------------------------------------------------------------------------- Inicio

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

// -------------------------------------------------------------------------------------------- Clientes

/** Registro de clientes y listado dinámico de los registrados. */
@Composable
fun PantallaClientes(
    clientes: List<Cliente>,
    habilitado: Boolean,
    onRegistrar: (nombre: String, email: String, password: String, telefono: String, direccion: String, alRegistrar: () -> Unit) -> Unit,
) {
    ListaPantalla {
        item { FormularioCliente(habilitado, onRegistrar) }
        item { Titulo("Clientes registrados (${clientes.size})") }
        if (clientes.isEmpty()) item { Text("Todavía no hay clientes registrados.") }
        items(clientes.asReversed(), key = { it.id }) { cliente ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(cliente.nombre, fontWeight = FontWeight.SemiBold)
                    Text("${cliente.email} · ${cliente.telefono}", style = MaterialTheme.typography.bodySmall)
                    Text(cliente.direccion, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun FormularioCliente(
    habilitado: Boolean,
    onRegistrar: (nombre: String, email: String, password: String, telefono: String, direccion: String, alRegistrar: () -> Unit) -> Unit,
) {
    var nombre: String by rememberSaveable { mutableStateOf("") }
    var email: String by rememberSaveable { mutableStateOf("") }
    var telefono: String by rememberSaveable { mutableStateOf("") }
    var direccion: String by rememberSaveable { mutableStateOf("") }
    var password: String by remember { mutableStateOf("") } // no se guarda en el estado de la Activity

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Titulo("Registrar cliente")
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
                Text("Registrar")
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

// ------------------------------------------------------------------------------------------- Productos

/** Catálogo con precio, categoría y disponibilidad según el stock. */
@Composable
fun PantallaProductos(catalogo: List<ProductoDisponible>, promocionVigente: Boolean) {
    ListaPantalla {
        item { Titulo("Catálogo (${catalogo.size} productos)") }
        items(catalogo, key = { it.producto.id }) { (producto, disponibilidad) ->
            TarjetaProducto(producto, disponibilidad, promocionVigente)
        }
    }
}

@Composable
fun TarjetaProducto(
    producto: Producto,
    disponibilidad: String,
    promocionVigente: Boolean,
    accion: (@Composable () -> Unit)? = null,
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
            accion?.invoke()
        }
    }
}

// --------------------------------------------------------------------------------------------- Pedidos

/** Registro de pedidos: elegir cliente, pedir productos y ver los pedidos realizados. */
@Composable
fun PantallaPedidos(
    clientes: List<Cliente>,
    catalogo: List<ProductoDisponible>,
    pedidos: List<Pedido>,
    promocionVigente: Boolean,
    habilitado: Boolean,
    onPedir: (Cliente?, Producto) -> Unit,
) {
    // Por defecto se pide a nombre del último cliente registrado.
    var idElegido: Int? by rememberSaveable { mutableStateOf(null) }
    val cliente: Cliente? = clientes.find { it.id == idElegido } ?: clientes.lastOrNull()

    ListaPantalla {
        item { SelectorCliente(clientes, cliente) { idElegido = it.id } }
        item { Titulo("Pedidos realizados (${pedidos.size})") }
        if (pedidos.isEmpty()) item { Text("Todavía no hay pedidos.") }
        items(pedidos.asReversed(), key = { it.id }) { pedido ->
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
        item { Titulo("Agregar pedido") }
        items(catalogo, key = { "producto-${it.producto.id}" }) { (producto, disponibilidad) ->
            TarjetaProducto(producto, disponibilidad, promocionVigente) {
                FilledTonalButton(
                    onClick = { onPedir(cliente, producto) },
                    enabled = habilitado && cliente != null && disponibilidad != "AGOTADO",
                ) { Text("Pedir") }
            }
        }
    }
}

/** Elige a nombre de qué cliente se registran los pedidos (menú desplegable). */
@Composable
private fun SelectorCliente(clientes: List<Cliente>, elegido: Cliente?, onElegir: (Cliente) -> Unit) {
    var abierto: Boolean by remember { mutableStateOf(false) }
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

// -------------------------------------------------------------------------------------------- Previews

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

@Preview(showBackground = true)
@Composable
fun PantallaProductosPreview() {
    PizzeriaAppTheme {
        PantallaProductos(
            catalogo = DatosIniciales.productos.take(4).map { ProductoDisponible(it, "stock: 10") },
            promocionVigente = true,
        )
    }
}
