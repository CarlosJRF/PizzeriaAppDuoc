package com.example.pizzeriaapp.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.modelo.Bebida
import com.example.pizzeriaapp.modelo.Categoria
import com.example.pizzeriaapp.modelo.Cliente
import com.example.pizzeriaapp.modelo.Pizza
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios
import com.example.pizzeriaapp.ui.consulta.PantallaProductos
import com.example.pizzeriaapp.ui.inicio.PantallaInicio
import com.example.pizzeriaapp.ui.inicio.ResumenSistema
import com.example.pizzeriaapp.ui.registro.PantallaPedidos
import com.example.pizzeriaapp.ui.registro.RegistroViewModel
import com.example.pizzeriaapp.ui.registro.RutaClientes
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import org.junit.Assert.assertEquals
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
    fun noSePuedePedirUnProductoAgotado() {
        compose.setContent {
            PizzeriaAppTheme {
                PantallaPedidos(
                    clientes = listOf(ana),
                    clienteSeleccionado = ana,
                    catalogo = listOf(
                        ProductoDisponible(Bebida(1, "Agua", 1290), unidades = 0),
                        ProductoDisponible(Pizza(2, "Margarita", 5990), unidades = 5),
                    ),
                    pedidos = emptyList(),
                    promocionVigente = false,
                    habilitado = true,
                    onElegirCliente = {},
                    onPedir = {},
                )
            }
        }

        val botones = compose.onAllNodesWithText("Pedir")
        botones[0].assertIsNotEnabled()
        botones[1].assertIsEnabled()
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
