package com.example.pizzeriaapp.actividades

import android.Manifest
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.PizzeriaApp
import com.example.pizzeriaapp.intents.Navegacion
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.repositorio.esPersonal
import com.example.pizzeriaapp.ui.MarcoPantalla
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.comun.ViewModelConProgreso
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/**
 * Lo común de las Activities de la app: acceso a los repositorios compartidos, control de la sesión,
 * navegación con intents explícitos (con transición de fundido) y la estructura de pantalla (barra, menú,
 * progreso y avisos) con el tema de la pizzería.
 */
abstract class ActividadBase : ComponentActivity() {

    /** Pantalla que muestra esta Activity. */
    protected abstract val pantalla: Pantalla

    /** ¿Solo la puede abrir el personal autorizado? Las pantallas del cliente lo cambian a false. */
    protected open val soloPersonal: Boolean = true

    /** Repositorios de la aplicación: todas las Activities (y el Service y el Provider) ven los mismos datos. */
    protected val repositorios: ContenedorRepositorios
        get() = (application as PizzeriaApp).repositorios

    private val permisoNotificaciones: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* si lo niega, la app funciona sin avisos */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usarTransicionDeFundido()
    }

    /**
     * Cada Activity la llama al comienzo de onCreate. Si nadie inició sesión (o un cliente intenta abrir una
     * pantalla del personal) abre la pantalla que le corresponde, cierra esta y devuelve false.
     */
    protected fun sesionPermitida(): Boolean {
        val usuario: Usuario? = repositorios.sesionRepositorio.usuario.value
        val permitida: Boolean = usuario != null && (!soloPersonal || usuario.esPersonal)
        if (!permitida) {
            if (usuario == null) Toast.makeText(this, "Inicia sesión para continuar", Toast.LENGTH_SHORT).show()
            startActivity(Navegacion.intentInicio(this, usuario))
            finish()
        }
        return permitida
    }

    /** Abre la Activity de [destino] con un intent explícito. */
    protected fun navegar(destino: Pantalla) {
        abrir(Navegacion.intent(this, destino))
    }

    /** Abre una Activity de la app con un fundido (fade in / fade out) en vez del deslizamiento del sistema. */
    protected fun abrir(intent: Intent) {
        val fundido: Bundle = ActivityOptions.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out).toBundle()
        startActivity(intent, fundido)
    }

    /** Cierra la sesión y vuelve a la pantalla de acceso, sin dejar pantallas atrás. */
    protected fun cerrarSesion() {
        repositorios.sesionRepositorio.cerrarSesion()
        abrir(Navegacion.intentInicio(this, null))
        finish()
    }

    /** Lanza un intent implícito; si ninguna app instalada puede atenderlo, lo avisa. */
    protected fun abrirExterno(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No hay una app instalada para esta acción", Toast.LENGTH_LONG).show()
        }
    }

    /** Pide el permiso de notificaciones (Android 13+), que usan los avisos de pedidos y promociones. */
    protected fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    protected fun mostrar(
        viewModels: List<ViewModelConProgreso>,
        acciones: @Composable RowScope.() -> Unit = {},
        botonFlotante: @Composable () -> Unit = {},
        contenido: @Composable () -> Unit,
    ) {
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                MarcoPantalla(
                    pantalla = pantalla,
                    viewModels = viewModels,
                    onVolver = if (pantalla == Pantalla.INICIO || pantalla == Pantalla.MIS_PEDIDOS) null else ::finish,
                    onNavegar = ::navegar,
                    secciones = if (soloPersonal) Pantalla.SECCIONES_PERSONAL else Pantalla.SECCIONES_CLIENTE,
                    onCerrarSesion = ::cerrarSesion,
                    acciones = acciones,
                    botonFlotante = botonFlotante,
                    contenido = contenido,
                )
            }
        }
    }

    /** Las transiciones entre Activities (abrir y volver) usan un fundido. En Android 14+ se declara una vez. */
    private fun usarTransicionDeFundido() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, android.R.anim.fade_in, android.R.anim.fade_out)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    override fun finish() {
        super.finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}
