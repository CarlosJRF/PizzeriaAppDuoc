package com.example.pizzeriaapp.servicio

import com.example.pizzeriaapp.util.ErrorNegocio

/** No alcanzan los ingredientes; [faltantes] detalla cuáles y cuánto falta. */
class StockInsuficiente(val faltantes: List<IngredienteFaltante>, mensaje: String) : ErrorNegocio(mensaje)
