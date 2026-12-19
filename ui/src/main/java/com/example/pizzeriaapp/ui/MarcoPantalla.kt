package com.example.pizzeriaapp.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.pizzeriaapp.ui.comun.Aviso
import com.example.pizzeriaapp.ui.comun.NotificacionProgreso
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/**
 * Estructura común de las pantallas de cada Activity: barra superior (título, volver y menú de secciones),
 * indicador de progreso y Snackbar con los avisos de los [viewModels] de la pantalla.
 *
 * @param onVolver null en la pantalla principal (no hay a dónde volver).
 * @param onNavegar abre otra sección; la Activity lo resuelve con un intent explícito.
 * @param secciones secciones del menú: las del personal o las de un cliente.
 * @param onCerrarSesion si no es null, el menú ofrece "Cerrar sesión".
 */
@Composable
fun MarcoPantalla(
    pantalla: Pantalla,
    viewModels: List<ViewModelConProgreso>,
    onVolver: (() -> Unit)?,
    onNavegar: (Pantalla) -> Unit,
    modifier: Modifier = Modifier,
    secciones: List<Pantalla> = Pantalla.SECCIONES_PERSONAL,
    onCerrarSesion: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
    botonFlotante: @Composable () -> Unit = {},
    contenido: @Composable () -> Unit,
) {
    val snackbar: SnackbarHostState = remember { SnackbarHostState() }
    viewModels.forEach { MostrarAvisos(it, snackbar) }
    val progresos: List<String?> = viewModels.map { viewModel ->
        val progreso: String? by viewModel.progreso.observeAsState()
        progreso
    }

    Scaffold(
        modifier = modifier,
        topBar = { BarraSuperior(pantalla, onVolver, onNavegar, acciones, secciones, onCerrarSesion) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = botonFlotante,
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            NotificacionProgreso(progresos.firstNotNullOfOrNull { it })
            Box(modifier = Modifier.fillMaxSize()) { contenido() }
        }
    }
}

/** Muestra en el Snackbar cada aviso del ViewModel y le informa cuando ya se mostró. */
@Composable
internal fun MostrarAvisos(viewModel: ViewModelConProgreso, snackbar: SnackbarHostState) {
    val aviso: Aviso? by viewModel.aviso.observeAsState()
    LaunchedEffect(aviso) {
        aviso?.let {
            snackbar.showSnackbar(it.texto, withDismissAction = true, duration = SnackbarDuration.Long)
            viewModel.avisoMostrado()
        }
    }
}

/** Barra superior con el título, la flecha para volver, acciones propias de la pantalla y el menú de secciones. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    pantalla: Pantalla,
    onVolver: (() -> Unit)?,
    onNavegar: (Pantalla) -> Unit,
    acciones: @Composable RowScope.() -> Unit = {},
    secciones: List<Pantalla> = Pantalla.SECCIONES_PERSONAL,
    onCerrarSesion: (() -> Unit)? = null,
) {
    var menuAbierto: Boolean by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text(pantalla.titulo) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) { Icon(Iconos.Volver, contentDescription = "Volver") }
            }
        },
        actions = {
            acciones()
            Box {
                IconButton(onClick = { menuAbierto = true }) { Icon(Iconos.Menu, contentDescription = "Abrir menú") }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    secciones.forEach { destino ->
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
                    if (onCerrarSesion != null) {
                        if (secciones.size > 1) HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Cerrar sesión") },
                            leadingIcon = { Icon(Iconos.Salir, contentDescription = null) },
                            onClick = {
                                menuAbierto = false
                                onCerrarSesion()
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
