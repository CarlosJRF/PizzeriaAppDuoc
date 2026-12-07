package com.example.pizzeriaapp.ui.consulta

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Categoria
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.comun.ListaPantalla
import com.example.pizzeriaapp.ui.comun.TarjetaProducto
import com.example.pizzeriaapp.ui.comun.Titulo
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Conecta la pantalla de productos con su [ConsultaViewModel]. */
@Composable
fun RutaProductos(viewModel: ConsultaViewModel) {
    val productos: List<ProductoDisponible> by viewModel.productos.observeAsState(emptyList())
    val categoria: Categoria? by viewModel.categoriaSeleccionada.observeAsState()
    PantallaProductos(
        productos = productos,
        categorias = viewModel.categorias,
        categoriaSeleccionada = categoria,
        promocionVigente = viewModel.promocionVigente,
        onElegirCategoria = viewModel::seleccionarCategoria,
    )
}

/** Catálogo con precio, categoría y disponibilidad según el stock, con filtro por categoría. */
@Composable
fun PantallaProductos(
    productos: List<ProductoDisponible>,
    categorias: List<Categoria>,
    categoriaSeleccionada: Categoria?,
    promocionVigente: Boolean,
    onElegirCategoria: (Categoria?) -> Unit,
) {
    ListaPantalla {
        item { FiltroCategorias(categorias, categoriaSeleccionada, onElegirCategoria) }
        item { Titulo("Catálogo (${productos.size} productos)") }
        items(productos, key = { it.producto.id }) { disponible -> TarjetaProducto(disponible, promocionVigente) }
    }
}

/** Fila de chips: "Todos" y una por categoría. Tocar la categoría elegida vuelve a mostrar todos. */
@Composable
private fun FiltroCategorias(categorias: List<Categoria>, seleccionada: Categoria?, onElegir: (Categoria?) -> Unit) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = seleccionada == null, onClick = { onElegir(null) }, label = { Text("Todos") })
        categorias.forEach { categoria ->
            FilterChip(
                selected = categoria == seleccionada,
                onClick = { onElegir(if (categoria == seleccionada) null else categoria) },
                label = { Text(categoria.nombreVisible) },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaProductosPreview() {
    PizzeriaAppTheme {
        PantallaProductos(
            productos = DatosIniciales.productos.take(4).map { ProductoDisponible(it, unidades = 10) },
            categorias = Categoria.entries,
            categoriaSeleccionada = Categoria.PIZZA,
            promocionVigente = true,
            onElegirCategoria = {},
        )
    }
}
