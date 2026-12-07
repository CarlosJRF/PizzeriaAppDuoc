package com.example.pizzeriaapp

import android.app.Application
import com.example.pizzeriaapp.repositorio.ContenedorRepositorios

/**
 * Aplicación: guarda el único [ContenedorRepositorios], que vive lo mismo que el proceso.
 * Así todas las pantallas (y sus ViewModels) comparten los mismos datos, también al rotar el teléfono.
 */
class PizzeriaApp : Application() {
    val repositorios: ContenedorRepositorios by lazy { ContenedorRepositorios() }
}
