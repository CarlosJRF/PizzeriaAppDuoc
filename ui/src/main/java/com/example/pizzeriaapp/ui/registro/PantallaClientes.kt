package com.example.pizzeriaapp.ui.registro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.ui.comun.Campo
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Conecta la pantalla de clientes con el [RegistroViewModel]. */
@Composable
fun RutaClientes(viewModel: RegistroViewModel) {
    val formulario: FormularioCliente by viewModel.formulario.observeAsState(FormularioCliente())
    val clientes: List<Cliente> by viewModel.clientes.observeAsState(emptyList())
    val progreso: String? by viewModel.progreso.observeAsState()
    PantallaClientes(
        formulario = formulario,
        clientes = clientes,
        habilitado = progreso == null,
        onCambio = viewModel::actualizarFormulario,
        onRegistrar = viewModel::registrarCliente,
    )
}

/** Registro de clientes y listado dinámico de los registrados. */
@Composable
fun PantallaClientes(
    formulario: FormularioCliente,
    clientes: List<Cliente>,
    habilitado: Boolean,
    onCambio: (FormularioCliente) -> Unit,
    onRegistrar: () -> Unit,
) {
    ListaPantalla {
        item { TarjetaRegistroCliente(formulario, habilitado, onCambio, onRegistrar) }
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

/** Formulario de registro: muestra los valores del [formulario] y avisa cada cambio con [onCambio]. */
@Composable
fun TarjetaRegistroCliente(
    formulario: FormularioCliente,
    habilitado: Boolean,
    onCambio: (FormularioCliente) -> Unit,
    onRegistrar: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Titulo("Registrar cliente")
            Campo("Nombre", formulario.nombre, habilitado) { onCambio(formulario.copy(nombre = it)) }
            Campo("Email", formulario.email, habilitado, KeyboardOptions(keyboardType = KeyboardType.Email)) {
                onCambio(formulario.copy(email = it))
            }
            Campo("Teléfono", formulario.telefono, habilitado, KeyboardOptions(keyboardType = KeyboardType.Phone)) {
                onCambio(formulario.copy(telefono = it))
            }
            Campo("Dirección", formulario.direccion, habilitado) { onCambio(formulario.copy(direccion = it)) }
            Campo(
                etiqueta = "Contraseña",
                valor = formulario.password,
                habilitado = habilitado,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
                transformacion = PasswordVisualTransformation(),
            ) { onCambio(formulario.copy(password = it)) }
            Button(onClick = onRegistrar, enabled = habilitado, modifier = Modifier.padding(top = 8.dp)) {
                Text("Registrar")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaClientesPreview() {
    PizzeriaAppTheme {
        PantallaClientes(
            formulario = FormularioCliente(nombre = "Luis Soto"),
            clientes = listOf(Cliente(2, "Ana Pérez", "ana@duoc.cl", "", "+56 9 1234-5678", "Av. Siempre Viva 123")),
            habilitado = true,
            onCambio = {},
            onRegistrar = {},
        )
    }
}
