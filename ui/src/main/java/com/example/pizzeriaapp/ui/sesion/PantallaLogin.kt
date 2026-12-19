package com.example.pizzeriaapp.ui.sesion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.ui.Iconos
import com.example.pizzeriaapp.ui.MostrarAvisos
import com.example.pizzeriaapp.ui.R
import com.example.pizzeriaapp.ui.comun.AparecerConFundido
import com.example.pizzeriaapp.ui.comun.Campo
import com.example.pizzeriaapp.ui.comun.DURACION_FUNDIDO_MS
import com.example.pizzeriaapp.ui.comun.NotificacionProgreso
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Cuenta del personal que viene precargada (ver DatosIniciales), para probar la app. */
const val CUENTA_DE_PRUEBA = "Personal: admin@duocpizza.cl · contraseña admin123"

/** Conecta la pantalla de acceso con el [SesionViewModel]; la navegación al ingresar la resuelve la Activity. */
@Composable
fun RutaLogin(viewModel: SesionViewModel) {
    val modo: ModoAcceso by viewModel.modo.observeAsState(ModoAcceso.INICIAR_SESION)
    val formulario: FormularioAcceso by viewModel.formulario.observeAsState(FormularioAcceso())
    val error: String? by viewModel.error.observeAsState()
    val correo: CorreoSimulado? by viewModel.correo.observeAsState()
    val progreso: String? by viewModel.progreso.observeAsState()
    val snackbar: SnackbarHostState = remember { SnackbarHostState() }
    MostrarAvisos(viewModel, snackbar)

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            NotificacionProgreso(progreso)
            PantallaLogin(
                modo = modo,
                formulario = formulario,
                error = error,
                correo = correo,
                habilitado = progreso == null,
                onCambio = viewModel::actualizarFormulario,
                onIniciarSesion = viewModel::iniciarSesion,
                onOlvide = viewModel::olvideMiPassword,
                onSolicitarCodigo = viewModel::solicitarCodigo,
                onRestablecer = viewModel::restablecerPassword,
                onVolver = viewModel::volverAlInicio,
            )
        }
    }
}

/**
 * Pantalla de acceso: logotipo y una tarjeta que cambia según el [modo] (iniciar sesión, pedir el código o
 * elegir la nueva contraseña). El cambio de tarjeta y los mensajes de error aparecen con un fundido.
 */
@Composable
fun PantallaLogin(
    modo: ModoAcceso,
    formulario: FormularioAcceso,
    error: String?,
    correo: CorreoSimulado?,
    habilitado: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onIniciarSesion: () -> Unit,
    onOlvide: () -> Unit,
    onSolicitarCodigo: () -> Unit,
    onRestablecer: () -> Unit,
    onVolver: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AparecerConFundido {
                Image(
                    painter = painterResource(R.drawable.logo_pizzeria),
                    contentDescription = "Logotipo de la pizzería",
                    modifier = Modifier.size(120.dp),
                )
            }
            AparecerConFundido(retrasoMs = 150) {
                Text(
                    text = "Acceso del personal y clientes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
            AparecerConFundido(retrasoMs = 300) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    AnimatedContent(
                        targetState = modo,
                        transitionSpec = { fadeIn(tween(DURACION_FUNDIDO_MS)) togetherWith fadeOut(tween(DURACION_FUNDIDO_MS / 2)) },
                        label = "modo de acceso",
                    ) { actual ->
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Titulo(actual.titulo)
                            when (actual) {
                                ModoAcceso.INICIAR_SESION -> FormularioIngreso(formulario, habilitado, onCambio, onIniciarSesion, onOlvide)
                                ModoAcceso.SOLICITAR_CODIGO -> FormularioSolicitud(formulario, habilitado, onCambio, onSolicitarCodigo, onVolver)
                                ModoAcceso.RESTABLECER ->
                                    FormularioRestablecer(formulario, correo, habilitado, onCambio, onRestablecer, onSolicitarCodigo, onVolver)
                            }
                            MensajeError(error)
                        }
                    }
                }
            }
            if (modo == ModoAcceso.INICIAR_SESION) {
                Text(CUENTA_DE_PRUEBA, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun CampoEmail(formulario: FormularioAcceso, habilitado: Boolean, onCambio: (FormularioAcceso) -> Unit) {
    Campo("Email", formulario.email, habilitado, KeyboardOptions(keyboardType = KeyboardType.Email)) {
        onCambio(formulario.copy(email = it))
    }
}

@Composable
private fun CampoClave(etiqueta: String, valor: String, habilitado: Boolean, onCambio: (String) -> Unit) {
    Campo(
        etiqueta = etiqueta,
        valor = valor,
        habilitado = habilitado,
        teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
        transformacion = PasswordVisualTransformation(),
        onCambio = onCambio,
    )
}

@Composable
private fun FormularioIngreso(
    formulario: FormularioAcceso,
    habilitado: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onIniciarSesion: () -> Unit,
    onOlvide: () -> Unit,
) {
    CampoEmail(formulario, habilitado, onCambio)
    CampoClave("Contraseña", formulario.password, habilitado) { onCambio(formulario.copy(password = it)) }
    Button(onClick = onIniciarSesion, enabled = habilitado, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Icon(Iconos.Candado, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
        Text("Ingresar")
    }
    TextButton(onClick = onOlvide, enabled = habilitado, modifier = Modifier.fillMaxWidth()) {
        Text("¿Olvidaste tu contraseña?")
    }
}

@Composable
private fun FormularioSolicitud(
    formulario: FormularioAcceso,
    habilitado: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onSolicitarCodigo: () -> Unit,
    onVolver: () -> Unit,
) {
    Text(
        "Ingresa el email con el que inicias sesión y te enviaremos un código de 6 dígitos para elegir una contraseña nueva.",
        style = MaterialTheme.typography.bodyMedium,
    )
    CampoEmail(formulario, habilitado, onCambio)
    Button(onClick = onSolicitarCodigo, enabled = habilitado, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Icon(Iconos.Correo, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
        Text("Enviar código")
    }
    TextButton(onClick = onVolver, enabled = habilitado, modifier = Modifier.fillMaxWidth()) { Text("Volver a iniciar sesión") }
}

@Composable
private fun FormularioRestablecer(
    formulario: FormularioAcceso,
    correo: CorreoSimulado?,
    habilitado: Boolean,
    onCambio: (FormularioAcceso) -> Unit,
    onRestablecer: () -> Unit,
    onReenviar: () -> Unit,
    onVolver: () -> Unit,
) {
    AparecerConFundido(visible = correo != null) {
        correo?.let { CorreoRecibido(it) }
    }
    Campo("Código", formulario.codigo, habilitado, KeyboardOptions(keyboardType = KeyboardType.NumberPassword)) {
        onCambio(formulario.copy(codigo = it.filter(Char::isDigit).take(6)))
    }
    CampoClave("Nueva contraseña", formulario.nuevaPassword, habilitado) { onCambio(formulario.copy(nuevaPassword = it)) }
    CampoClave("Confirmar contraseña", formulario.confirmacion, habilitado) { onCambio(formulario.copy(confirmacion = it)) }
    Button(onClick = onRestablecer, enabled = habilitado, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("Cambiar contraseña")
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onReenviar, enabled = habilitado) { Text("Reenviar código") }
        TextButton(onClick = onVolver, enabled = habilitado) { Text("Volver") }
    }
}

/** Bandeja de entrada simulada: muestra el correo con el código de recuperación. */
@Composable
private fun CorreoRecibido(correo: CorreoSimulado) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Iconos.Correo, contentDescription = null)
            Column {
                Text("Correo simulado para ${correo.para}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(correo.texto, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Error del último intento, en rojo; aparece y desaparece con un fundido. */
@Composable
private fun MensajeError(error: String?) {
    // Se recuerda el último texto para que no desaparezca antes de que termine el fundido de salida.
    var ultimo: String by remember { mutableStateOf("") }
    if (error != null) ultimo = error
    AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text(ultimo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaLoginPreview() {
    PizzeriaAppTheme {
        PantallaLogin(
            modo = ModoAcceso.INICIAR_SESION,
            formulario = FormularioAcceso(email = "admin@duocpizza.cl"),
            error = "Email o contraseña incorrectos (intento 1)",
            correo = null,
            habilitado = true,
            onCambio = {},
            onIniciarSesion = {},
            onOlvide = {},
            onSolicitarCodigo = {},
            onRestablecer = {},
            onVolver = {},
        )
    }
}
