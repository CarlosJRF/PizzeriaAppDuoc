package com.example.pizzeriaapp.componentes

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.example.pizzeriaapp.PizzeriaApp
import com.example.pizzeriaapp.modelo.FichaPedido
import com.example.pizzeriaapp.repositorio.PedidoRepositorio
import com.example.pizzeriaapp.servicio.ExportacionPedidos
import kotlinx.coroutines.runBlocking

/**
 * Content Provider de solo lectura que comparte los pedidos con otras aplicaciones (por ejemplo, un sistema
 * de gestión externo). URIs:
 * - `content://com.example.pizzeriaapp.pedidos/pedidos`: todos los pedidos (filtro opcional `?estado=En camino`).
 * - `content://com.example.pizzeriaapp.pedidos/pedidos/{id}`: un pedido.
 *
 * Las columnas están en [ExportacionPedidos.COLUMNAS]. Para leer hace falta el permiso [PERMISO_LECTURA]
 * (ver AndroidManifest); insertar, modificar o borrar no está permitido.
 */
class PedidosProvider : ContentProvider() {

    companion object {
        const val AUTORIDAD = "com.example.pizzeriaapp.pedidos"
        const val PERMISO_LECTURA = "com.example.pizzeriaapp.permission.LEER_PEDIDOS"
        const val PARAMETRO_ESTADO = "estado"
        val URI_PEDIDOS: Uri = Uri.parse("content://$AUTORIDAD/pedidos")

        const val TIPO_LISTA = "vnd.android.cursor.dir/vnd.$AUTORIDAD.pedido"
        const val TIPO_PEDIDO = "vnd.android.cursor.item/vnd.$AUTORIDAD.pedido"

        private const val LISTA = 1
        private const val UNO = 2
        private val rutas: UriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTORIDAD, "pedidos", LISTA)
            addURI(AUTORIDAD, "pedidos/#", UNO)
        }
    }

    private val repositorio: PedidoRepositorio
        get() = (requireNotNull(context).applicationContext as PizzeriaApp).repositorios.pedidoRepositorio

    override fun onCreate(): Boolean = true // los datos se cargan en la primera consulta

    override fun getType(uri: Uri): String = when (rutas.match(uri)) {
        LISTA -> TIPO_LISTA
        UNO -> TIPO_PEDIDO
        else -> throw IllegalArgumentException("URI desconocida: $uri")
    }

    /**
     * Devuelve los pedidos pedidos por [uri] con las columnas de [proyeccion] (todas si es null).
     * Se ignoran selection y sortOrder: las filas van del pedido más antiguo al más reciente.
     */
    override fun query(uri: Uri, proyeccion: Array<out String>?, seleccion: String?, argumentos: Array<out String>?, orden: String?): Cursor {
        val tipo: Int = rutas.match(uri)
        require(tipo != UriMatcher.NO_MATCH) { "URI desconocida: $uri" }
        // Se llama desde un hilo de Binder (otra app) o desde un hilo de fondo (esta app): se puede esperar aquí.
        val todos: List<FichaPedido> = runBlocking {
            repositorio.cargar()
            repositorio.pedidos.value
        }
        val estado: String? = uri.getQueryParameter(PARAMETRO_ESTADO)
        val pedidos: List<FichaPedido> = when (tipo) {
            UNO -> todos.filter { it.id.toLong() == ContentUris.parseId(uri) }
            else -> todos.filter { estado == null || it.estadoVisible.equals(estado, ignoreCase = true) }
        }

        val columnas: List<String> = proyeccion?.toList() ?: ExportacionPedidos.COLUMNAS
        val desconocidas: List<String> = columnas - ExportacionPedidos.COLUMNAS.toSet()
        require(desconocidas.isEmpty()) { "Columnas desconocidas: $desconocidas" }
        val indices: List<Int> = columnas.map { ExportacionPedidos.COLUMNAS.indexOf(it) }

        return MatrixCursor(columnas.toTypedArray(), pedidos.size).apply {
            pedidos.forEach { pedido ->
                val fila: List<Any?> = ExportacionPedidos.fila(pedido)
                addRow(indices.map { fila[it] })
            }
            // Quien observe esta URI se entera cuando cambian los pedidos (PizzeriaApp avisa con notifyChange).
            setNotificationUri(requireNotNull(context).contentResolver, URI_PEDIDOS)
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri = soloLectura()

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = soloLectura()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = soloLectura()

    private fun soloLectura(): Nothing =
        throw UnsupportedOperationException("Los pedidos se comparten solo para lectura; se gestionan desde la app")
}
