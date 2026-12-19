package com.example.pizzeriaapp

import android.Manifest
import android.app.Activity
import android.app.Instrumentation
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pizzeriaapp.actividades.MainActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import com.example.pizzeriaapp.componentes.ConexionWifiReceiver
import com.example.pizzeriaapp.componentes.PedidosProvider
import com.example.pizzeriaapp.componentes.SeguimientoPedidosService
import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.intents.EnlacePedido
import com.example.pizzeriaapp.intents.IntentsImplicitos
import com.example.pizzeriaapp.intents.Navegacion
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.servicio.ExportacionPedidos
import com.example.pizzeriaapp.ui.Pantalla
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pruebas de integración de los componentes de Android sobre la app real (emulador o dispositivo):
 * `./gradlew :app:connectedDebugAndroidTest`.
 *
 * Todas comparten el proceso de la app, y con él los repositorios de PizzeriaApp: cada prueba crea sus propios
 * clientes y pedidos y los busca por id.
 */
@RunWith(AndroidJUnit4::class)
class IntegracionComponentesTest {

    private val instrumentacion: Instrumentation = InstrumentationRegistry.getInstrumentation()
    private val contexto: Context = instrumentacion.targetContext
    private val repositorios: ContenedorRepositorios
        get() = (contexto.applicationContext as PizzeriaApp).repositorios

    /**
     * Concede el permiso de notificaciones antes de abrir la app, para que su diálogo no tape la pantalla, e
     * inicia sesión como administrador.
     */
    @get:Rule(order = 0)
    val permisoNotificaciones: TestRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    instrumentacion.uiAutomation.grantRuntimePermission(contexto.packageName, Manifest.permission.POST_NOTIFICATIONS)
                }
                // Las pantallas del personal exigen una sesión iniciada: se ingresa como administrador.
                runBlocking { repositorios.sesionRepositorio.iniciarSesion("admin@duocpizza.cl", "admin123") }
                base.evaluate()
            }
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun nuevoPedido(nombre: String, cantidad: Int = 1): FichaPedido = runBlocking {
        val cliente: Cliente = repositorios.clienteRepositorio.registrar(
            nombre, "${nombre.lowercase().replace(" ", ".")}@duoc.cl", "secreta1", "912345678", "Av. Prueba 123",
        )
        repositorios.pedidoRepositorio.realizarPedido(cliente, DatosIniciales.productos.first(), cantidad)
    }

    private fun pedido(id: Int): FichaPedido? = repositorios.pedidoRepositorio.pedidos.value.find { it.id == id }

    private fun esperarHasta(milisegundos: Long, descripcion: String, condicion: () -> Boolean) {
        val limite: Long = SystemClock.uptimeMillis() + milisegundos
        while (!condicion()) {
            check(SystemClock.uptimeMillis() < limite) { "No se cumplió a tiempo: $descripcion" }
            SystemClock.sleep(100)
        }
    }

    // ------------------------------------------------------------------------------------- Intents explícitos

    @Test
    fun losBotonesDeLaPantallaPrincipalAbrenCadaActivity() {
        val botones: Map<String, Pantalla> = mapOf(
            "Nuevo pedido" to Pantalla.NUEVO_PEDIDO,
            "Pedidos" to Pantalla.PEDIDOS,
            "Clientes" to Pantalla.CLIENTES,
            "Repartidores" to Pantalla.REPARTIDORES,
            "Productos" to Pantalla.PRODUCTOS,
        )
        for ((texto, pantalla) in botones) {
            val monitor: Instrumentation.ActivityMonitor = instrumentacion.addMonitor(Navegacion.actividad(pantalla).name, null, false)
            compose.onNodeWithText(texto).performScrollTo().performClick()

            val abierta: Activity? = instrumentacion.waitForMonitorWithTimeout(monitor, 5_000)

            assertNotNull("El botón $texto debió abrir ${pantalla.name}", abierta)
            abierta!!.finish()
            instrumentacion.removeMonitor(monitor)
            instrumentacion.waitForIdleSync()
        }
    }

    // ---------------------------------------------------------------------------- Intent filter (enlace externo)

    @Test
    fun unEnlaceDeConfirmacionAbreElPedidoEnLaApp() {
        val pedido: FichaPedido = nuevoPedido("Enlace Externo")
        val enlace = Intent(Intent.ACTION_VIEW, Uri.parse(EnlacePedido.de(pedido.id)))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val destinos = contexto.packageManager.queryIntentActivities(enlace, 0).map { it.activityInfo.name }
        assertTrue("El intent-filter debe aceptar el enlace: $destinos", PedidosActivity::class.java.name in destinos)

        val monitor = instrumentacion.addMonitor(PedidosActivity::class.java.name, null, false)
        contexto.startActivity(enlace.setPackage(contexto.packageName))
        val abierta: Activity? = instrumentacion.waitForMonitorWithTimeout(monitor, 5_000)
        assertNotNull(abierta)
        assertEquals(pedido.id, EnlacePedido.idPedido(abierta!!.intent.data))
        abierta.finish()
        instrumentacion.removeMonitor(monitor)
    }

    @Test
    fun soloSeAceptanEnlacesDePedidoValidos() {
        assertEquals(12, EnlacePedido.idPedido(Uri.parse("pizzeriaapp://pedido/12")))
        assertEquals(7, EnlacePedido.idPedido(Uri.parse("pizzeriaapp://pedido?id=7")))
        assertEquals(null, EnlacePedido.idPedido(Uri.parse("pizzeriaapp://pedido/abc")))
        assertEquals(null, EnlacePedido.idPedido(Uri.parse("pizzeriaapp://cliente/12")))
        assertEquals(null, EnlacePedido.idPedido(Uri.parse("https://pedido/12")))
    }

    // ------------------------------------------------------------------------------------- Intents implícitos

    @Test
    fun compartirUnPedidoUsaUnIntentImplicitoConElComprobante() {
        val pedido: FichaPedido = nuevoPedido("Compartir Pedido")

        val selector: Intent = IntentsImplicitos.compartirPedido(pedido)
        @Suppress("DEPRECATION")
        val enviar: Intent = selector.getParcelableExtra(Intent.EXTRA_INTENT)!!

        assertEquals(Intent.ACTION_CHOOSER, selector.action)
        assertEquals(Intent.ACTION_SEND, enviar.action)
        assertEquals(null, enviar.component) // implícito: no nombra a ninguna app
        assertEquals("text/plain", enviar.type)
        assertTrue(enviar.getStringExtra(Intent.EXTRA_TEXT)!!.contains("pizzeriaapp://pedido/${pedido.id}"))
        assertEquals(listOf("compartir.pedido@duoc.cl"), enviar.getStringArrayExtra(Intent.EXTRA_EMAIL)!!.toList())
        assertEquals(Intent.ACTION_DIAL, IntentsImplicitos.llamar("+56 9 2222-2222").action)
        assertEquals("tel:+56922222222", IntentsImplicitos.llamar("+56 9 2222-2222").data.toString())
    }

    // -------------------------------------------------------------------------------------- Content Provider

    @Test
    fun elContentProviderEntregaLosPedidosYEsDeSoloLectura() {
        val pedido: FichaPedido = nuevoPedido("Gestion Externa", cantidad = 2)
        val resolver = contexto.contentResolver

        resolver.query(PedidosProvider.URI_PEDIDOS, null, null, null, null)!!.use { cursor ->
            assertEquals(ExportacionPedidos.COLUMNAS, cursor.columnNames.toList())
            var encontrado = false
            while (cursor.moveToNext()) {
                if (cursor.getInt(cursor.getColumnIndexOrThrow(ExportacionPedidos.ID)) == pedido.id) {
                    encontrado = true
                    assertEquals("Gestion Externa", cursor.getString(cursor.getColumnIndexOrThrow(ExportacionPedidos.CLIENTE)))
                    assertEquals(2, cursor.getInt(cursor.getColumnIndexOrThrow(ExportacionPedidos.UNIDADES)))
                    assertEquals("En preparación", cursor.getString(cursor.getColumnIndexOrThrow(ExportacionPedidos.ESTADO)))
                }
            }
            assertTrue("el pedido #${pedido.id} debe estar en el provider", encontrado)
        }

        val unPedido: Uri = ContentUris.withAppendedId(PedidosProvider.URI_PEDIDOS, pedido.id.toLong())
        resolver.query(unPedido, arrayOf(ExportacionPedidos.CLIENTE, ExportacionPedidos.TOTAL), null, null, null)!!.use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(pedido.total, cursor.getInt(1))
        }
        assertEquals(PedidosProvider.TIPO_LISTA, resolver.getType(PedidosProvider.URI_PEDIDOS))
        assertEquals(PedidosProvider.TIPO_PEDIDO, resolver.getType(unPedido))
        assertThrows(UnsupportedOperationException::class.java) { resolver.delete(unPedido, null, null) }
    }

    @Test
    fun elContentProviderEstaProtegidoConPermisos() {
        val proveedor = contexto.packageManager.resolveContentProvider(PedidosProvider.AUTORIDAD, 0)!!
        assertTrue(proveedor.exported)
        assertEquals(PedidosProvider.PERMISO_LECTURA, proveedor.readPermission)
        assertEquals("com.example.pizzeriaapp.permission.ESCRIBIR_PEDIDOS", proveedor.writePermission)
    }

    // ---------------------------------------------------------------------------------------------- Service

    @Test
    fun alSalirEnCaminoElServicioSigueElPedidoHastaEntregarlo() {
        SeguimientoPedidosService.duracionRepartoMs = 2_000
        val id: Int = nuevoPedido("Seguimiento Servicio").id

        runBlocking {
            repositorios.pedidoRepositorio.actualizarEstado(id) // listo
            repositorios.pedidoRepositorio.actualizarEstado(id) // en camino
        }

        esperarHasta(5_000, "el servicio se inicia") { SeguimientoPedidosService.activo }
        esperarHasta(10_000, "el servicio registra la entrega") { pedido(id)?.entregado == true }
        esperarHasta(5_000, "el servicio se detiene sin pedidos en camino") { !SeguimientoPedidosService.activo }
        assertEquals("Entregado", pedido(id)!!.estadoVisible)
    }

    // ------------------------------------------------------------------------------------ Broadcast Receiver

    @Test
    fun elReceptorDetectaQueElEquipoSeConectaAWifi() {
        val conexiones = AtomicInteger(0)
        val receptor = ConexionWifiReceiver(alConectar = { conexiones.incrementAndGet() })
        instrumentacion.runOnMainSync {
            ContextCompat.registerReceiver(
                contexto, receptor, ConexionWifiReceiver.filtro(), ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        try {
            ejecutar("svc wifi disable")
            esperarHasta(15_000, "el Wi-Fi se apaga") { !ConexionWifiReceiver.wifiConectado(contexto) }
            ejecutar("svc wifi enable")
            esperarHasta(30_000, "el receptor ve la conexión a Wi-Fi") { conexiones.get() > 0 }
        } finally {
            contexto.unregisterReceiver(receptor)
            ejecutar("svc wifi enable")
        }
        assertFalse(conexiones.get() > 1)
    }

    private fun ejecutar(comando: String) {
        instrumentacion.uiAutomation.executeShellCommand(comando).close()
    }
}
