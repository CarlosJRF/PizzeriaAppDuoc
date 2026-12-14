package com.example.pizzeriaapp.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.modelo.Categoria
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.EstadoPedido
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.modelo.Pizza
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.ui.consulta.PantallaProductos
import com.example.pizzeriaapp.ui.inicio.PantallaInicio
import com.example.pizzeriaapp.ui.inicio.ResumenSistema
import com.example.pizzeriaapp.ui.pedidos.PantallaPedidos
import com.example.pizzeriaapp.ui.registro.FormularioPedido
import com.example.pizzeriaapp.ui.registro.PantallaNuevoPedido
import com.example.pizzeriaapp.ui.registro.validar
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.ui.registro.RutaClientes
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de las vistas (se ejecutan en un emulador o dispositivo: `./gradlew :ui:connectedAndroidTest`).
 * Las pantallas sin estado se prueban con datos fijos; la última prueba recorre Vista -> ViewModel -> Modelo.
 */
@RunWith(AndroidJUnit4::class)
class VistasTest {

    @get:Rule
    val compose = createComposeRule()

    private val ana = Cliente(1, "Ana Pérez", "ana@duoc.cl", "hash", "+56 9 1234-5678", "Av. Siempre Viva 123")

    @Test
    fun inicioMuestraElResumen() {
        compose.setContent {
            PizzeriaAppTheme {
                PantallaInicio(ResumenSistema(2, 3, "Ana Pérez"), promocionVigente = false, ocupado = false, onGenerarResumen = {}, onNavegar = {})
            }
        }

        compose.onNodeWithText("Clientes registrados: 2").assertIsDisplayed()
        compose.onNodeWithText("Pedidos realizados: 3").assertIsDisplayed()
        compose.onNodeWithText("Último cliente registrado: Ana Pérez").assertIsDisplayed()
    }

    @Test
    fun inicioSeActualizaCuandoCambiaElResumen() {
        var resumen: ResumenSistema? by mutableStateOf(null)
        compose.setContent {
            PizzeriaAppTheme {
                PantallaInicio(resumen, promocionVigente = false, ocupado = false, onGenerarResumen = {}, onNavegar = {})
            }
        }
        compose.onNodeWithText("Clientes registrados: …").assertIsDisplayed()

        resumen = ResumenSistema(1, 0, "Ana Pérez")

        compose.onNodeWithText("Clientes registrados: 1").assertIsDisplayed()
        compose.onNodeWithText("Último cliente registrado: Ana Pérez").assertIsDisplayed()
    }

    @Test
    fun elFiltroDeProductosAvisaLaCategoriaElegida() {
        var elegida: Categoria? = null
        compose.setContent {
            PizzeriaAppTheme {
                PantallaProductos(
                    productos = emptyList(),
                    categorias = Categoria.entries,
                    categoriaSeleccionada = null,
                    promocionVigente = false,
                    onElegirCategoria = { elegida = it },
                )
            }
        }

        compose.onNodeWithText("Bebida").performClick()

        assertEquals(Categoria.BEBIDA, elegida)
    }

    @Test
    fun elFormularioDePedidoMarcaErroresMientrasSeEscribe() {
        val catalogo = listOf(ProductoDisponible(Pizza(2, "Margarita", 5990), unidades = 5))
        var formulario: FormularioPedido by mutableStateOf(FormularioPedido(idProducto = 2))
        compose.setContent {
            PizzeriaAppTheme {
                PantallaNuevoPedido(
                    formulario = formulario,
                    validacion = formulario.validar(listOf(ana), catalogo),
                    clientes = listOf(ana),
                    catalogo = catalogo,
                    promocionVigente = false,
                    habilitado = true,
                    onCambio = { formulario = it },
                    onConfirmar = {},
                )
            }
        }
        compose.onNodeWithText("Confirmar pedido").assertIsEnabled()

        compose.onNodeWithText("Cantidad").performTextReplacement("9")

        compose.onNodeWithText("Solo hay stock para 5 unidades").assertIsDisplayed()
        compose.onNodeWithText("Confirmar pedido").assertIsNotEnabled()

        compose.onNodeWithText("Cantidad").performTextReplacement("2")

        compose.onNodeWithText("Solo hay stock para 5 unidades").assertDoesNotExist()
        compose.onNodeWithText("Confirmar pedido").assertIsEnabled()
    }

    @Test
    fun cadaPedidoMuestraClienteEstadoYSusAcciones() {
        var actualizado: Int? = null
        var compartido: FichaPedido? = null
        val enPreparacion = FichaPedido(1, ana, LocalDateTime.now(), "1 x Margarita", 1, 7128, EstadoPedido.EN_PREPARACION, null, false, null, "")
        val enCamino = enPreparacion.copy(id = 2, estado = EstadoPedido.EN_CAMINO, repartidor = "Camila Rojas")
        compose.setContent {
            PizzeriaAppTheme {
                PantallaPedidos(
                    pedidos = listOf(enPreparacion, enCamino),
                    destacado = null,
                    habilitado = true,
                    onActualizar = { actualizado = it },
                    onCancelar = {},
                    onCompartir = { compartido = it },
                )
            }
        }

        compose.onNodeWithText("Estado: En preparación").assertIsDisplayed()
        compose.onNodeWithText("Estado: En camino").assertIsDisplayed()
        compose.onAllNodesWithText("Cancelar").assertCountEquals(1) // solo el que está en preparación

        compose.onNodeWithText("Marcar listo").performClick()
        compose.onNodeWithContentDescription("Compartir pedido #2").performClick()

        assertEquals(1, actualizado)
        assertEquals(enCamino, compartido)
    }

    @Test
    fun cancelarPideConfirmacion() {
        var cancelado: Int? = null
        val pedido = FichaPedido(4, ana, LocalDateTime.now(), "1 x Margarita", 1, 7128, EstadoPedido.EN_PREPARACION, null, false, null, "")
        compose.setContent {
            PizzeriaAppTheme {
                PantallaPedidos(listOf(pedido), null, true, onActualizar = {}, onCancelar = { cancelado = it }, onCompartir = {})
            }
        }

        compose.onNodeWithText("Cancelar").performClick()
        assertNull("todavía no confirma", cancelado)
        compose.onNodeWithText("Sí, cancelar").performClick()

        assertEquals(4, cancelado)
    }

    @Test
    fun laPantallaPrincipalSeAdaptaAlAnchoDisponible() {
        var ancho: Dp by mutableStateOf(360.dp)
        compose.setContent {
            PizzeriaAppTheme {
                Box(modifier = Modifier.requiredWidth(ancho)) {
                    PantallaInicio(ResumenSistema(0, 0, null), promocionVigente = false, ocupado = false, onGenerarResumen = {}, onNavegar = {})
                }
            }
        }
        val logo = compose.onNodeWithContentDescription("Logotipo de la pizzería")
        val pedidos = compose.onNodeWithText("Pedidos")

        // Teléfono: una columna (el botón queda debajo del logo).
        logo.assertIsDisplayed()
        assertTrue(logo.getBoundsInRoot().bottom <= pedidos.getBoundsInRoot().top)

        // Tablet u horizontal: dos columnas (el botón queda a la derecha del logo).
        ancho = 840.dp
        compose.waitForIdle()
        assertTrue(logo.getBoundsInRoot().right <= pedidos.getBoundsInRoot().left)
        listOf("Nuevo pedido", "Pedidos", "Clientes", "Repartidores", "Productos").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun registrarDesdeElFormularioMuestraAlClienteEnLaLista() {
        val repositorios = ContenedorRepositorios()
        // LiveData exige crear y usar el ViewModel en el hilo principal.
        val viewModel: RegistroViewModel = compose.runOnUiThread {
            RegistroViewModel(repositorios.clienteRepositorio, repositorios.pedidoRepositorio, repositorios.productoRepositorio, tiempoMinimoProgresoMs = 0)
        }
        compose.setContent { PizzeriaAppTheme { RutaClientes(viewModel) } }
        compose.waitUntil(timeoutMillis = 10_000) { viewModel.progreso.value == null } // datos cargados

        compose.onNodeWithText("Nombre").performTextInput("Ana Pérez")
        compose.onNodeWithText("Email").performTextInput("ana@duoc.cl")
        compose.onNodeWithText("Teléfono").performTextInput("912345678")
        compose.onNodeWithText("Dirección").performTextInput("Av. Siempre Viva 123")
        compose.onNodeWithText("Contraseña").performTextInput("secreta1")
        compose.onNodeWithText("Registrar").performClick()
        compose.waitUntil(timeoutMillis = 10_000) { viewModel.clientes.value?.size == 1 }

        val titulo = hasText("Clientes registrados (1)")
        compose.onNode(hasScrollAction()).performScrollToNode(titulo)
        compose.onNode(titulo).assertIsDisplayed()

        val tarjeta = hasText("ana@duoc.cl · +56 9 1234-5678") // el Modelo formateó el teléfono
        compose.onNode(hasScrollAction()).performScrollToNode(tarjeta)
        compose.onNode(tarjeta).assertIsDisplayed()
    }
}
