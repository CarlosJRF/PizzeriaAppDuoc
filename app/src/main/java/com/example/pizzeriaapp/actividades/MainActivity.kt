package com.example.pizzeriaapp.actividades

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.ui.Pantalla
import com.example.pizzeriaapp.ui.inicio.MainViewModel
import com.example.pizzeriaapp.ui.inicio.RutaInicio

/**
 * Pantalla principal (Activity de arranque): logotipo, resumen de la app y botones que abren con intents
 * explícitos las Activities de pedidos, clientes y repartidores. Pide el permiso de notificaciones, que usa
 * el servicio de seguimiento para avisar a los clientes.
 */
class MainActivity : ActividadBase() {

    override val pantalla: Pantalla = Pantalla.INICIO

    private val viewModel: MainViewModel by viewModels { MainViewModel.factory(repositorios) }

    private val permisoNotificaciones: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* si lo niega, la app funciona sin avisos */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mostrar(listOf(viewModel)) { RutaInicio(viewModel, onNavegar = ::navegar) }
        if (savedInstanceState == null) pedirPermisoNotificaciones()
    }

    private fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
