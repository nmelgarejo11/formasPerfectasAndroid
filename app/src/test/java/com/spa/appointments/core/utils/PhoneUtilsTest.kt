package com.spa.appointments.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneUtilsTest {

    @Test fun colombiaLocalSeNormalizaAE164() {
        assertEquals("+573204318493", PhoneUtils.normalizar("3204318493"))
        assertEquals("+573204318493", PhoneUtils.normalizar("320 431 8493"))
        assertEquals("+573204318493", PhoneUtils.normalizar("57 320 431 8493"))
    }

    @Test fun prefijoDobleCeroEquivaleAMas() {
        assertEquals("+13055551234".length, PhoneUtils.normalizar("001 305 555 1234", "US")!!.length)
        assertEquals("+34612345678", PhoneUtils.normalizar("0034612345678"))
    }

    @Test fun extranjeroConMasSeRespeta() {
        assertEquals("+34612345678", PhoneUtils.normalizar("+34 612 345 678"))
        assertEquals("+12125551234", PhoneUtils.normalizar("+1 (212) 555-1234"))
    }

    @Test fun regionSeleccionadaAplicaASinPrefijo() {
        assertEquals("+12125551234", PhoneUtils.normalizar("2125551234", "US"))
    }

    @Test fun invalidosDevuelvenNull() {
        assertNull(PhoneUtils.normalizar("123"))
        assertNull(PhoneUtils.normalizar("abc"))
        assertNull(PhoneUtils.normalizar(""))
        assertNull(PhoneUtils.normalizar(null))
        assertFalse(PhoneUtils.esValido("12345"))
    }

    @Test fun whatsappNoAgrega57AUsa() {
        // 10 dígitos empezando en 3 en EE. UU. no debe convertirse en 57...
        assertEquals("13055551234", PhoneUtils.paraWhatsApp("+1 305 555 1234"))
        assertEquals("573204318493", PhoneUtils.paraWhatsApp("3204318493"))
    }

    @Test fun claveIgualaFormatosDistintos() {
        assertEquals(PhoneUtils.clave("3204318493"), PhoneUtils.clave("+57 320 431 8493"))
        assertEquals(PhoneUtils.clave("573204318493"), PhoneUtils.clave("320-431-8493"))
    }

    @Test fun terminoBusquedaEsNumeroNacional() {
        assertEquals("3204318493", PhoneUtils.terminoBusqueda("+573204318493"))
        assertEquals("3204318493", PhoneUtils.terminoBusqueda("3204318493"))
    }

    @Test fun regionDetectada() {
        assertEquals("ES", PhoneUtils.regionDe("+34612345678"))
        assertEquals("CO", PhoneUtils.regionDe("3204318493"))
    }

    @Test fun argentinaSeNormalizaConSuPrefijo() {
        assertEquals("+5491123456789", PhoneUtils.normalizar("+54 9 11 2345 6789"))
        assertEquals("AR", PhoneUtils.regionDe("+54 9 11 2345 6789"))
    }

    @Test fun regionPorPrefijoFuncionaConNumeroIncompleto() {
        assertEquals("AR", PhoneUtils.regionPorPrefijo("+54 11 23"))
        assertEquals("ES", PhoneUtils.regionPorPrefijo("0034612"))
        assertNull(PhoneUtils.regionPorPrefijo("3204318493"))
    }

    @Test fun separarQuitaElPrefijoYDetectaElPais() {
        val (region, resto) = PhoneUtils.separar("+54 9 11 2345 6789")
        assertEquals("AR", region)
        assertEquals("9 11 2345-6789", resto)
        assertEquals("+5491123456789", PhoneUtils.normalizar(resto, region))
    }

    @Test fun separarConNumeroIncompletoConservaLosDigitos() {
        assertEquals("AR" to "1123", PhoneUtils.separar("+54 11 23"))
        assertEquals("ES" to "612", PhoneUtils.separar("0034612"))
    }

    @Test fun separarSinPrefijoNoCambiaNada() {
        assertEquals("US" to "212 555", PhoneUtils.separar("212 555", "US"))
    }

    @Test fun paraEditarSeparaElE164Guardado() {
        assertEquals("CO" to "320 4318493", PhoneUtils.paraEditar("+573204318493"))
        assertEquals("CO" to "", PhoneUtils.paraEditar(null))
    }

    @Test fun paraListaMuestraBanderaIndicativoYNumero() {
        assertEquals("🇨🇴 +57 320 4318493", PhoneUtils.paraLista("+573204318493"))
        assertEquals("🇨🇴 +57 320 4318493", PhoneUtils.paraLista("3204318493"))
        assertTrue(PhoneUtils.paraLista("+34612345678").startsWith("🇪🇸 +34 "))
        assertEquals("123", PhoneUtils.paraLista("123"))
        assertEquals("", PhoneUtils.paraLista(null))
    }

    @Test fun listaDePaisesIncluyeColombiaPrimero() {
        assertEquals("CO", PhoneUtils.paises.first().region)
        assertTrue(PhoneUtils.paises.any { it.region == "US" })
    }
}
