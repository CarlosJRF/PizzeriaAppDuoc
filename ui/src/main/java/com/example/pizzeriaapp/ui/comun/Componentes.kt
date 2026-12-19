package com.example.pizzeriaapp.ui.comun

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.util.Formato

// Componentes de presentación que comparten varias pantallas. Solo dibujan lo que reciben.

/** Ancho máximo del contenido: en tablets y en horizontal la lista queda centrada y legible. */
val ANCHO_MAXIMO_CONTENIDO = 640.dp

/**
 * Lista con el espaciado común de todas las pantallas. Se adapta al tamaño de la pantalla: ocupa todo el
 * ancho en teléfonos y como máximo [ANCHO_MAXIMO_CONTENIDO], centrada, en pantallas grandes.
 */
@Composable
fun ListaPantalla(estado: LazyListState = rememberLazyListState(), contenido: LazyListScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = estado,
            modifier = Modifier.widthIn(max = ANCHO_MAXIMO_CONTENIDO).fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp), // espacio para el botón flotante
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = contenido,
        )
    }
}

@Composable
fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

/**
 * Campo de texto que ocupa todo el ancho. Si hay [error] el campo se marca en rojo y lo muestra debajo
 * (validación en tiempo real); si no, muestra la [ayuda], si la hay.
 */
@Composable
fun Campo(
    etiqueta: String,
    valor: String,
    habilitado: Boolean,
    teclado: KeyboardOptions = KeyboardOptions.Default,
    transformacion: VisualTransformation = VisualTransformation.None,
    error: String? = null,
    ayuda: String? = null,
    lineas: Int = 1,
    onCambio: (String) -> Unit,
) {
    val textoInferior: String? = error ?: ayuda
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        enabled = habilitado,
        singleLine = lineas == 1,
        minLines = lineas,
        isError = error != null,
        supportingText = textoInferior?.let { texto -> { Text(texto) } },
        keyboardOptions = teclado,
        visualTransformation = transformacion,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Tarjeta de un producto del catálogo; [accion] es un botón opcional a la derecha (por ejemplo, "Pedir"). */
@Composable
fun TarjetaProducto(
    disponible: ProductoDisponible,
    promocionVigente: Boolean,
    accion: (@Composable () -> Unit)? = null,
) {
    val producto = disponible.producto
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                val estrella: String = if (promocionVigente && producto.esPromocionable) "★ " else ""
                Text(text = "$estrella${producto.nombre}", fontWeight = FontWeight.SemiBold)
                Text(text = "${Formato.precio(producto.precio)} · ${producto.categoria.nombreVisible} · ${disponible.disponibilidad}")
                producto.promocion?.takeIf { promocionVigente }?.let { promocion ->
                    Text(text = promocion.descripcion, style = MaterialTheme.typography.bodySmall)
                }
            }
            accion?.invoke()
        }
    }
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

/**
 * Lista desplegable de Material 3 (campo de solo lectura + menú) para elegir una de las [opciones].
 * Como [Campo], muestra el [error] o la [ayuda] debajo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Selector(
    etiqueta: String,
    opciones: List<T>,
    elegido: T?,
    texto: (T) -> String,
    habilitado: Boolean,
    error: String? = null,
    ayuda: String? = null,
    opcionHabilitada: (T) -> Boolean = { true },
    onElegir: (T) -> Unit,
) {
    var abierto: Boolean by remember { mutableStateOf(false) } // estado solo visual
    val activo: Boolean = habilitado && opciones.isNotEmpty()
    val textoInferior: String? = error ?: ayuda
    ExposedDropdownMenuBox(expanded = abierto && activo, onExpandedChange = { if (activo) abierto = it }) {
        OutlinedTextField(
            value = elegido?.let(texto) ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = activo,
            label = { Text(etiqueta) },
            isError = error != null,
            supportingText = textoInferior?.let { mensaje -> { Text(mensaje) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto && activo) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, activo).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = abierto && activo, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(texto(opcion)) },
                    enabled = opcionHabilitada(opcion),
                    onClick = {
                        abierto = false
                        onElegir(opcion)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** Duración de los fundidos (fade in / fade out) de la app: cortos para no hacer esperar al usuario. */
const val DURACION_FUNDIDO_MS = 450

/**
 * Muestra el [contenido] con un fundido de entrada (fade in) la primera vez que aparece; si [visible] pasa a
 * false, desaparece con un fundido de salida (fade out). Solo anima la opacidad: no cambia el tamaño de
 * nada, así que no obliga a recalcular la disposición de la pantalla en cada cuadro.
 */
@Composable
fun AparecerConFundido(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    retrasoMs: Int = 0,
    contenido: @Composable () -> Unit,
) {
    val estado: MutableTransitionState<Boolean> = remember { MutableTransitionState(false) }
    estado.targetState = visible
    AnimatedVisibility(
        visibleState = estado,
        modifier = modifier,
        enter = fadeIn(tween(DURACION_FUNDIDO_MS, delayMillis = retrasoMs)),
        exit = fadeOut(tween(DURACION_FUNDIDO_MS)),
    ) {
        contenido()
    }
}

/** Fila de chips para elegir una opción (por ejemplo, el estado de los pedidos); se desplaza si no cabe. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChipsFiltro(opciones: List<T>, elegida: T, texto: (T) -> String, onElegir: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        opciones.forEach { opcion ->
            FilterChip(selected = opcion == elegida, onClick = { onElegir(opcion) }, label = { Text(texto(opcion)) })
        }
    }
}

/** Campo de búsqueda con el ícono de lupa y un botón para borrar lo escrito. */
@Composable
fun CampoBusqueda(etiqueta: String, valor: String, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        leadingIcon = { Icon(Iconos.Buscar, contentDescription = null) },
        trailingIcon = {
            AnimatedVisibility(visible = valor.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                IconButton(onClick = { onCambio("") }) { Icon(Iconos.Cancelar, contentDescription = "Borrar búsqueda") }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
