package com.example.pizzeriaapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pedido
import com.example.pizzeriaapp.servicio.ProductoDisponible
import com.example.pizzeriaapp.servicio.ResumenSistema
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Duración de los fundidos (Fade In/Out) entre pantallas, en milisegundos. */
private const val DURACION_FUNDIDO = 400

/**
 * Raíz de la app: barra superior con menú, indicador de progreso y la pantalla actual.
 * Observa los LiveData del [PizzeriaViewModel] y le envía las acciones del usuario.
 */
@Composable
fun AppPizzeria(viewModel: PizzeriaViewModel, modifier: Modifier = Modifier) {
    val pantalla: Pantalla by viewModel.pantalla.observeAsState(Pantalla.INICIO)
    val progreso: String? by viewModel.progreso.observeAsState()
    val resumen: ResumenSistema? by viewModel.resumen.observeAsState()
    val catalogo: List<ProductoDisponible> by viewModel.catalogo.observeAsState(emptyList())
    val clientes: List<Cliente> by viewModel.clientes.observeAsState(emptyList())
    val pedidos: List<Pedido> by viewModel.pedidos.observeAsState(emptyList())
    val aviso: Aviso? by viewModel.aviso.observeAsState()

    // El botón Atrás del sistema vuelve al inicio (con fundido) en lugar de cerrar la app.
    BackHandler(enabled = pantalla != Pantalla.INICIO) { viewModel.volver() }

    val snackbar: SnackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(aviso) {
        aviso?.let {
            snackbar.showSnackbar(it.texto, withDismissAction = true, duration = SnackbarDuration.Long)
            viewModel.avisoMostrado()
        }
    }

    val ocupado: Boolean = progreso != null
    // Fade In al abrir la app: el estado parte invisible y cambia a visible en el primer cuadro.
    val aparicion: MutableTransitionState<Boolean> = remember { MutableTransitionState(false).apply { targetState = true } }

    AnimatedVisibility(visibleState = aparicion, enter = fadeIn(tween(durationMillis = 800)), modifier = modifier) {
        Scaffold(
            topBar = { BarraSuperior(pantalla, onVolver = { viewModel.volver() }, onNavegar = viewModel::navegarA) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                NotificacionProgreso(progreso)
                Box(modifier = Modifier.fillMaxSize()) {
                    PantallaAnimada(visible = pantalla == Pantalla.INICIO) {
                        PantallaInicio(
                            resumen = resumen,
                            promocionVigente = viewModel.promocionVigente,
                            ocupado = ocupado,
                            onGenerarResumen = viewModel::generarResumen,
                            onNavegar = viewModel::navegarA,
                        )
                    }
                    PantallaAnimada(visible = pantalla == Pantalla.CLIENTES) {
                        PantallaClientes(clientes = clientes, habilitado = !ocupado, onRegistrar = viewModel::registrarCliente)
                    }
                    PantallaAnimada(visible = pantalla == Pantalla.PRODUCTOS) {
                        PantallaProductos(catalogo = catalogo, promocionVigente = viewModel.promocionVigente)
                    }
                    PantallaAnimada(visible = pantalla == Pantalla.PEDIDOS) {
                        PantallaPedidos(
                            clientes = clientes,
                            catalogo = catalogo,
                            pedidos = pedidos,
                            promocionVigente = viewModel.promocionVigente,
                            habilitado = !ocupado,
                            onPedir = viewModel::pedir,
                        )
                    }
                }
            }
        }
    }
}

/** Muestra una pantalla con Fade In al entrar y Fade Out al salir. */
@Composable
private fun PantallaAnimada(visible: Boolean, contenido: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(DURACION_FUNDIDO)),
        exit = fadeOut(tween(DURACION_FUNDIDO)),
    ) {
        contenido()
    }
}

/** Barra superior con el título, la flecha para volver y el menú desplegable de funcionalidades. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(pantalla: Pantalla, onVolver: () -> Unit, onNavegar: (Pantalla) -> Unit) {
    var menuAbierto: Boolean by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text(pantalla.titulo) },
        navigationIcon = {
            if (pantalla != Pantalla.INICIO) {
                IconButton(onClick = onVolver) { Icon(Iconos.Volver, contentDescription = "Volver al inicio") }
            }
        },
        actions = {
            Box {
                IconButton(onClick = { menuAbierto = true }) { Icon(Iconos.Menu, contentDescription = "Abrir menú") }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    Pantalla.entries.forEach { destino ->
                        DropdownMenuItem(
                            text = { Text(destino.titulo) },
                            leadingIcon = { Icon(destino.icono, contentDescription = null) },
                            enabled = destino != pantalla,
                            onClick = {
                                menuAbierto = false
                                onNavegar(destino)
                            },
                        )
                    }
                }
            }
        },
    )
}

/** Notificación de progreso: barra lineal y círculo con el mensaje; aparece y desaparece con un fundido. */
@Composable
fun NotificacionProgreso(mensaje: String?) {
    // Se recuerda el último mensaje para que el texto no desaparezca antes de que termine el Fade Out.
    var ultimoMensaje: String by remember { mutableStateOf("") }
    if (mensaje != null) ultimoMensaje = mensaje
    AnimatedVisibility(visible = mensaje != null, enter = fadeIn(), exit = fadeOut()) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
            Column(modifier = Modifier.fillMaxWidth().semantics { contentDescription = ultimoMensaje }) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(ultimoMensaje, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BarraSuperiorPreview() {
    PizzeriaAppTheme {
        Column {
            BarraSuperior(Pantalla.PEDIDOS, onVolver = {}, onNavegar = {})
            NotificacionProgreso(PizzeriaViewModel.MENSAJE_RESUMEN)
        }
    }
}
