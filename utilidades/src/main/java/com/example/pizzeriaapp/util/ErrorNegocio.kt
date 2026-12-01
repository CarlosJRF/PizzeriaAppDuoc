package com.example.pizzeriaapp.util

/** Error de una regla de negocio; su mensaje se muestra tal cual al usuario. */
open class ErrorNegocio(mensaje: String) : Exception(mensaje)
