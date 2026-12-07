package com.example.pizzeriaapp.ui

import com.example.pizzeriaapp.fuente.DatosIniciales
import com.example.pizzeriaapp.modelo.Categoria
import com.example.pizzeriaapp.modelo.ProductoDisponible
import com.example.pizzeriaapp.ui.consulta.ConsultaViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ConsultaViewModelTest : PruebaViewModel() {

    private val catalogo: List<ProductoDisponible> = DatosIniciales.productos.map { ProductoDisponible(it, unidades = 10) }
    private val productos = ProductoRepositorioFalso(catalogo, promocion = true)

    private fun TestScope.cargado(): ConsultaViewModel {
        val viewModel = ConsultaViewModel(productos)
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `sin categoria elegida muestra todo el catalogo`() = runTest(despachador) {
        val viewModel = cargado()

        assertEquals(1, productos.cargas)
        assertNull(viewModel.categoriaSeleccionada.value)
        assertEquals(catalogo, viewModel.productos.value)
        assertEquals(Categoria.entries, viewModel.categorias)
        assertTrue(viewModel.promocionVigente)
    }

    @Test
    fun `filtra por la categoria elegida y vuelve a todos con null`() = runTest(despachador) {
        val viewModel = cargado()

        viewModel.seleccionarCategoria(Categoria.BEBIDA)
        advanceUntilIdle()

        assertEquals(Categoria.BEBIDA, viewModel.categoriaSeleccionada.value)
        val bebidas = viewModel.productos.value!!
        assertTrue(bebidas.isNotEmpty())
        assertTrue(bebidas.all { it.producto.categoria == Categoria.BEBIDA })

        viewModel.seleccionarCategoria(null)
        advanceUntilIdle()
        assertEquals(catalogo, viewModel.productos.value)
    }

    @Test
    fun `refleja los cambios de stock del repositorio manteniendo el filtro`() = runTest(despachador) {
        val viewModel = cargado()
        viewModel.seleccionarCategoria(Categoria.PIZZA)
        advanceUntilIdle()

        productos.catalogo.value = catalogo.map { if (it.producto.categoria == Categoria.PIZZA) it.copy(unidades = 0) else it }
        advanceUntilIdle()

        assertTrue(viewModel.productos.value!!.all { it.agotado && it.producto.categoria == Categoria.PIZZA })
    }
}
