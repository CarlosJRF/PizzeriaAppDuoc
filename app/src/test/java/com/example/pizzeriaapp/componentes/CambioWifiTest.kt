package com.example.pizzeriaapp.componentes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Lógica del Broadcast Receiver de Wi-Fi: cuándo avisar al usuario. */
class CambioWifiTest {

    @Test
    fun `el primer evento solo informa el estado inicial`() {
        assertNull(CambioWifi.entre(anterior = null, actual = true))
        assertNull(CambioWifi.entre(anterior = null, actual = false))
    }

    @Test
    fun `avisa al conectarse y al desconectarse`() {
        assertEquals(CambioWifi.CONECTADO, CambioWifi.entre(anterior = false, actual = true))
        assertEquals(CambioWifi.DESCONECTADO, CambioWifi.entre(anterior = true, actual = false))
    }

    @Test
    fun `eventos repetidos con el mismo estado no repiten el aviso`() {
        assertNull(CambioWifi.entre(anterior = true, actual = true))
        assertNull(CambioWifi.entre(anterior = false, actual = false))
    }

    @Test
    fun `el mensaje de conexion dice cuantos pedidos se sincronizaron`() {
        assertEquals("Conectado a Wi-Fi: 1 pedido sincronizado", CambioWifi.mensajeConectado(1))
        assertEquals("Conectado a Wi-Fi: 3 pedidos sincronizados", CambioWifi.mensajeConectado(3))
    }
}
