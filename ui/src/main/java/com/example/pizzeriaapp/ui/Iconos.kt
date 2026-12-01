package com.example.pizzeriaapp.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Íconos de la app definidos como vectores (trazos de Material Icons, licencia Apache 2.0).
 * Se dibujan aquí para no agregar la librería material-icons solo por siete íconos.
 */
object Iconos {
    val Menu: ImageVector = icono("Menu", "M3,18h18v-2H3v2zM3,13h18v-2H3v2zM3,6v2h18V6H3z")
    val Inicio: ImageVector = icono("Inicio", "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z")
    val Cliente: ImageVector = icono(
        "Cliente",
        "M12,12c2.21,0 4,-1.79 4,-4s-1.79,-4 -4,-4 -4,1.79 -4,4 1.79,4 4,4zM12,14c-2.67,0 -8,1.34 -8,4v2h16v-2c0,-2.66 -5.33,-4 -8,-4z",
    )
    val Productos: ImageVector = icono(
        "Productos",
        "M3,13h2v-2H3v2zM3,17h2v-2H3v2zM3,9h2V7H3v2zM7,13h14v-2H7v2zM7,17h14v-2H7v2zM7,7v2h14V7H7z",
    )
    val Pedidos: ImageVector = icono(
        "Pedidos",
        "M7,18c-1.1,0 -1.99,0.9 -1.99,2S5.9,22 7,22s2,-0.9 2,-2 -0.9,-2 -2,-2zM1,2v2h2l3.6,7.59 -1.35,2.45c-0.16,0.28 " +
            "-0.25,0.61 -0.25,0.96 0,1.1 0.9,2 2,2h12v-2H7.42c-0.14,0 -0.25,-0.11 -0.25,-0.25l0.03,-0.12 0.9,-1.63h7.45c0.75,0 " +
            "1.41,-0.41 1.75,-1.03l3.58,-6.49C21.25,4.82 20.78,4 20.09,4H5.21l-0.94,-2H1zM17,18c-1.1,0 -1.99,0.9 -1.99,2s0.89,2 " +
            "1.99,2 2,-0.9 2,-2 -0.9,-2 -2,-2z",
    )
    val Volver: ImageVector = icono("Volver", "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z")
    val Actualizar: ImageVector = icono(
        "Actualizar",
        "M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82," +
            "2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z",
    )

    /** Ícono de 24dp; Icon() lo tiñe con el color de contenido, así que el relleno negro es solo la forma. */
    private fun icono(nombre: String, trazo: String): ImageVector =
        ImageVector.Builder(name = nombre, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(pathData = addPathNodes(trazo), fill = SolidColor(Color.Black))
            .build()
}

/** Ícono que representa cada pantalla en el menú. */
val Pantalla.icono: ImageVector
    get() = when (this) {
        Pantalla.INICIO -> Iconos.Inicio
        Pantalla.CLIENTES -> Iconos.Cliente
        Pantalla.PRODUCTOS -> Iconos.Productos
        Pantalla.PEDIDOS -> Iconos.Pedidos
    }
