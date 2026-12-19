package com.example.pizzeriaapp.intents

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.example.pizzeriaapp.actividades.ClientesActivity
import com.example.pizzeriaapp.actividades.LoginActivity
import com.example.pizzeriaapp.actividades.MainActivity
import com.example.pizzeriaapp.actividades.MisPedidosActivity
import com.example.pizzeriaapp.actividades.NuevoPedidoActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import com.example.pizzeriaapp.actividades.ProductosActivity
import com.example.pizzeriaapp.actividades.RepartidoresActivity
import com.example.pizzeriaapp.modelo.Usuario
import com.example.pizzeriaapp.repositorio.esPersonal
import com.example.pizzeriaapp.ui.Pantalla

/** Intents explícitos entre las Activities de la app: cada [Pantalla] tiene su Activity. */
object Navegacion {

    /** Extra con el id del pedido que la Activity de pedidos debe destacar. */
    const val EXTRA_ID_PEDIDO = "com.example.pizzeriaapp.extra.ID_PEDIDO"

    /** Activity que muestra cada pantalla. */
    fun actividad(pantalla: Pantalla): Class<out Activity> = when (pantalla) {
        Pantalla.INICIO -> MainActivity::class.java
        Pantalla.NUEVO_PEDIDO -> NuevoPedidoActivity::class.java
        Pantalla.PEDIDOS -> PedidosActivity::class.java
        Pantalla.CLIENTES -> ClientesActivity::class.java
        Pantalla.REPARTIDORES -> RepartidoresActivity::class.java
        Pantalla.PRODUCTOS -> ProductosActivity::class.java
        Pantalla.MIS_PEDIDOS -> MisPedidosActivity::class.java
    }

    /**
     * Intent explícito (nombra la clase de la Activity) hacia [pantalla]. Volver al inicio no apila otra
     * pantalla principal: cierra las que están encima de la que ya existe.
     */
    fun intent(context: Context, pantalla: Pantalla): Intent = Intent(context, actividad(pantalla)).apply {
        if (pantalla == Pantalla.INICIO) addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    /** Intent explícito al listado de pedidos con el pedido [idPedido] destacado. */
    fun intentPedido(context: Context, idPedido: Int): Intent =
        intent(context, Pantalla.PEDIDOS).putExtra(EXTRA_ID_PEDIDO, idPedido)

    /**
     * Primera pantalla de [usuario]: el inicio de sesión si nadie ingresó, la pantalla principal para el
     * personal o "Mis pedidos" para un cliente. Empieza una tarea nueva: "volver" no regresa a la sesión anterior.
     */
    fun intentInicio(context: Context, usuario: Usuario?): Intent {
        val destino: Class<out Activity> = when {
            usuario == null -> LoginActivity::class.java
            usuario.esPersonal -> MainActivity::class.java
            else -> MisPedidosActivity::class.java
        }
        return Intent(context, destino).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}
