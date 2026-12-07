package com.example.pizzeriaapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.comun.NotificacionProgreso
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import com.example.pizzeriaapp.ui.consulta.ConsultaViewModel
import com.example.pizzeriaapp.ui.consulta.RutaProductos
import com.example.pizzeriaapp.ui.inicio.MainViewModel
import com.example.pizzeriaapp.ui.inicio.RutaInicio
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.ui.registro.RutaClientes
import com.example.pizzeriaapp.ui.registro.RutaPedidos
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Duración de los fundidos (Fade In/Out) entre pantallas, en milisegundos. */
private const val DURACION_FUNDIDO = 400

/**
 * Raíz de la app: barra superior con menú, indicador de progreso y la pantalla actual.
 * Cada pantalla recibe su ViewModel; aquí solo se navega y se muestran el progreso y los avisos de todos.
 */
@Composable
fun AppPizzeria(
    mainViewModel: MainViewModel,
    registroViewModel: RegistroViewModel,
    consultaViewModel: ConsultaViewModel,
    modifier: Modifier = Modifier,
) {
    // La pantalla actual es estado de la vista (no un dato de negocio); rememberSaveable la conserva al rotar.
    var pantalla: Pantalla by rememberSaveable { mutableStateOf(Pantalla.INICIO) }

    // El botón Atrás del sistema vuelve al inicio (con fundido) en lugar de cerrar la app.
    BackHandler(enabled = pantalla != Pantalla.INICIO) { pantalla = Pantalla.INICIO }

    val snackbar: SnackbarHostState = remember { SnackbarHostState() }
    MostrarAvisos(mainViewModel, snackbar)
    MostrarAvisos(registroViewModel, snackbar)
    MostrarAvisos(consultaViewModel, snackbar)

    val progresoInicio: String? by mainViewModel.progreso.observeAsState()
    val progresoRegistro: String? by registroViewModel.progreso.observeAsState()
    val progresoConsulta: String? by consultaViewModel.progreso.observeAsState()

    // Fade In al abrir la app: el estado parte invisible y cambia a visible en el primer cuadro.
    val aparicion: MutableTransitionState<Boolean> = remember { MutableTransitionState(false).apply { targetState = true } }

    AnimatedVisibility(visibleState = aparicion, enter = fadeIn(tween(durationMillis = 800)), modifier = modifier) {
        Scaffold(
            topBar = { BarraSuperior(pantalla, onVolver = { pantalla = Pantalla.INICIO }, onNavegar = { pantalla = it }) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                NotificacionProgreso(progresoInicio ?: progresoRegistro ?: progresoConsulta)
                Box(modifier = Modifier.fillMaxSize()) {
                    PantallaAnimada(visible = pantalla == Pantalla.INICIO) {
                        RutaInicio(mainViewModel, onNavegar = { pantalla = it })
                    }
                    PantallaAnimada(visible = pantalla == Pantalla.CLIENTES) { RutaClientes(registroViewModel) }
                    PantallaAnimada(visible = pantalla == Pantalla.PRODUCTOS) { RutaProductos(consultaViewModel) }
                    PantallaAnimada(visible = pantalla == Pantalla.PEDIDOS) { RutaPedidos(registroViewModel) }
                }
            }
        }
    }
}

/** Muestra en el Snackbar cada aviso del ViewModel y le informa cuando ya se mostró. */
@Composable
private fun MostrarAvisos(viewModel: ViewModelConProgreso, snackbar: SnackbarHostState) {
    val aviso: Aviso? by viewModel.aviso.observeAsState()
    LaunchedEffect(aviso) {
        aviso?.let {
            snackbar.showSnackbar(it.texto, withDismissAction = true, duration = SnackbarDuration.Long)
            viewModel.avisoMostrado()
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

@Preview(showBackground = true)
@Composable
fun BarraSuperiorPreview() {
    PizzeriaAppTheme {
        Column {
            BarraSuperior(Pantalla.PEDIDOS, onVolver = {}, onNavegar = {})
            NotificacionProgreso(ViewModelConProgreso.MENSAJE_CARGANDO)
        }
    }
}
