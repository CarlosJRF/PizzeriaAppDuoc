package com.example.pizzeriaapp.ui.registro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.comun.Campo
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.Selector
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.util.Formato

/**
 * Conecta el formulario de pedido con el [RegistroViewModel]. Cuando se confirma un pedido llama a
 * [onPedidoConfirmado] con su id (la Activity abre el listado de pedidos).
 */
@Composable
fun RutaNuevoPedido(viewModel: RegistroViewModel, onPedidoConfirmado: (Int) -> Unit) {
    val formulario: FormularioPedido by viewModel.formularioPedido.observeAsState(FormularioPedido())
    val validacion: ValidacionPedido by viewModel.validacionPedido.observeAsState(ValidacionPedido())
    val clientes: List<Cliente> by viewModel.clientes.observeAsState(emptyList())
    val catalogo: List<ProductoDisponible> by viewModel.catalogo.observeAsState(emptyList())
    val progreso: String? by viewModel.progreso.observeAsState()
    val confirmado: Int? by viewModel.pedidoConfirmado.observeAsState()

    LaunchedEffect(confirmado) {
        confirmado?.let { id ->
            viewModel.confirmacionAtendida()
            onPedidoConfirmado(id)
        }
    }
    PantallaNuevoPedido(
        formulario = formulario,
        validacion = validacion,
        clientes = clientes,
        catalogo = catalogo,
        promocionVigente = viewModel.promocionVigente,
        habilitado = progreso == null,
        onCambio = viewModel::actualizarPedido,
        onConfirmar = viewModel::confirmarPedido,
    )
}

/** Formulario de pedido: cliente, producto, cantidad y notas, validados mientras se escriben. */
@Composable
fun PantallaNuevoPedido(
    formulario: FormularioPedido,
    validacion: ValidacionPedido,
    clientes: List<Cliente>,
    catalogo: List<ProductoDisponible>,
    promocionVigente: Boolean,
    habilitado: Boolean,
    onCambio: (FormularioPedido) -> Unit,
    onConfirmar: () -> Unit,
) {
    ListaPantalla {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Titulo("Datos del pedido")
                    Selector(
                        etiqueta = "Cliente",
                        opciones = clientes,
                        elegido = validacion.cliente,
                        texto = { it.nombre },
                        habilitado = habilitado,
                        error = validacion.errorCliente,
                        ayuda = validacion.cliente?.let { "Despacho a ${it.direccion.ifBlank { "dirección no informada" }}" },
                    ) { onCambio(formulario.copy(idCliente = it.id)) }
                    Selector(
                        etiqueta = "Producto",
                        opciones = catalogo,
                        elegido = validacion.producto,
                        texto = { disponible ->
                            val estrella: String = if (promocionVigente && disponible.producto.esPromocionable) "★ " else ""
                            "$estrella${disponible.producto.nombre} · ${Formato.precio(disponible.producto.precio)}"
                        },
                        habilitado = habilitado,
                        error = validacion.errorProducto,
                        ayuda = validacion.producto?.disponibilidad?.let { "Disponibilidad: $it" } ?: "Elige qué se va a pedir",
                        opcionHabilitada = { !it.agotado },
                    ) { onCambio(formulario.copy(idProducto = it.producto.id)) }
                    Campo(
                        etiqueta = "Cantidad",
                        valor = formulario.cantidad,
                        habilitado = habilitado,
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Number),
                        error = validacion.errorCantidad,
                        ayuda = "Unidades del producto (1 a 100)",
                    ) { onCambio(formulario.copy(cantidad = it)) }
                    Campo(
                        etiqueta = "Notas (opcional)",
                        valor = formulario.notas,
                        habilitado = habilitado,
                        error = validacion.errorNotas,
                        ayuda = "${formulario.notas.trim().length}/${Pedido.LARGO_MAXIMO_NOTAS} · por ejemplo, \"sin cebolla\"",
                        lineas = 3,
                    ) { onCambio(formulario.copy(notas = it)) }
                    Text(
                        text = validacion.total?.let { "Total a pagar (IVA incluido): ${Formato.precio(it)}" }
                            ?: "Completa el formulario para ver el total",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (validacion.total != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Button(
                        onClick = onConfirmar,
                        enabled = habilitado && validacion.esValido,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        Icon(Iconos.Agregar, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text("Confirmar pedido")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaNuevoPedidoPreview() {
    val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "", "+56 9 1234-5678", "Av. Siempre Viva 123")
    val catalogo: List<ProductoDisponible> = DatosIniciales.productos.take(3).map { ProductoDisponible(it, unidades = 4) }
    val formulario = FormularioPedido(idProducto = catalogo.first().producto.id, cantidad = "6")
    PizzeriaAppTheme {
        PantallaNuevoPedido(
            formulario = formulario,
            validacion = formulario.validar(listOf(ana), catalogo),
            clientes = listOf(ana),
            catalogo = catalogo,
            promocionVigente = false,
            habilitado = true,
            onCambio = {},
            onConfirmar = {},
        )
    }
}
