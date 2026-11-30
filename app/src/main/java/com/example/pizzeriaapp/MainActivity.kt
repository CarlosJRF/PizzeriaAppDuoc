package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.modelo.Producto
import com.example.pizzeriaapp.modelo.Promociones
import com.example.pizzeriaapp.repositorio.DatosIniciales
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.repositorio.ProductoRepositorio
import com.example.pizzeriaapp.repositorio.StockRepositorio
import com.example.pizzeriaapp.repositorio.UsuarioRepositorio
import com.example.pizzeriaapp.servicio.InventarioServicio
import com.example.pizzeriaapp.servicio.PedidoServicio
import com.example.pizzeriaapp.servicio.RepartoServicio
import com.example.pizzeriaapp.servicio.UsuarioServicio
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.util.Formato
import java.time.LocalDate

/**
 * Arma las dependencias de la pizzería (lo que antes hacía `main()` en la versión de consola).
 * Los datos siguen en memoria: se pierden al cerrar la app.
 */
object Pizzeria {
    private val usuarioRepositorio: UsuarioRepositorio = UsuarioRepositorio(listOf(DatosIniciales.admin))
    private val productoRepositorio: ProductoRepositorio = ProductoRepositorio(DatosIniciales.productos)
    private val stockRepositorio: StockRepositorio = StockRepositorio(DatosIniciales.ingredientes)
    private val pedidoRepositorio: PedidoRepositorio = PedidoRepositorio()

    val usuarioServicio: UsuarioServicio = UsuarioServicio(usuarioRepositorio)
    val inventarioServicio: InventarioServicio = InventarioServicio(productoRepositorio, stockRepositorio)
    val pedidoServicio: PedidoServicio = PedidoServicio(pedidoRepositorio, inventarioServicio)
    val repartoServicio: RepartoServicio = RepartoServicio(DatosIniciales.repartidores)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val inventario: InventarioServicio = Pizzeria.inventarioServicio
        val promocionVigente: Boolean = Promociones.vigente(LocalDate.now())
        setContent {
            PizzeriaAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PantallaPrincipal(
                        productos = inventario.catalogo(),
                        disponibilidad = inventario::disponibilidad,
                        promocionVigente = promocionVigente,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(modifier: Modifier = Modifier) {
    Text(
        text = "Bienvenidos a la mejor pizzería de la ciudad",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

/** Bienvenida y catálogo de productos con precio, disponibilidad y promoción de temporada (★). */
@Composable
fun PantallaPrincipal(
    productos: List<Producto>,
    disponibilidad: (Producto) -> String,
    promocionVigente: Boolean,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Greeting()
                if (promocionVigente) {
                    Text(
                        text = "Promoción ${Promociones.NOMBRE} vigente: los productos ★ tienen descuento",
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        items(productos, key = { it.id }) { producto ->
            TarjetaProducto(producto, disponibilidad(producto), promocionVigente)
        }
    }
}

@Composable
fun TarjetaProducto(producto: Producto, disponibilidad: String, promocionVigente: Boolean) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            val estrella: String = if (promocionVigente && producto.esPromocionable) "★ " else ""
            Text(text = "$estrella${producto.nombre}", fontWeight = FontWeight.SemiBold)
            Text(text = "${Formato.precio(producto.precio)} · ${producto.categoria.nombreVisible} · $disponibilidad")
            producto.promocion?.takeIf { promocionVigente }?.let { promocion ->
                Text(text = promocion.descripcion, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    PizzeriaAppTheme {
        Greeting()
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaPrincipalPreview() {
    PizzeriaAppTheme {
        PantallaPrincipal(
            productos = DatosIniciales.productos.take(4),
            disponibilidad = { "stock: 10" },
            promocionVigente = true,
        )
    }
}
