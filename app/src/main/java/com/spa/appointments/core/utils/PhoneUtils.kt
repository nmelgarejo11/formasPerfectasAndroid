package com.spa.appointments.core.utils

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat
import java.util.Locale

/**
 * Utilidades de teléfono. Formato de almacenamiento: E.164 (ej. +573204318493).
 * Números sin prefijo internacional se interpretan con [REGION_DEFAULT] (Colombia).
 */
object PhoneUtils {

    const val REGION_DEFAULT = "CO"

    data class Pais(val region: String, val codigo: Int, val nombre: String) {
        val bandera: String
            get() = region.uppercase().map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
        val etiqueta: String get() = "$bandera +$codigo"
    }

    private val util: PhoneNumberUtil by lazy { PhoneNumberUtil.getInstance() }

    /** Países soportados ordenados por nombre; Colombia primero. */
    val paises: List<Pais> by lazy {
        util.supportedRegions
            .filter { util.getCountryCodeForRegion(it) > 0 }
            .map { r ->
                Pais(r, util.getCountryCodeForRegion(r), Locale("", r).getDisplayCountry(Locale("es")))
            }
            .sortedWith(compareBy<Pais> { it.region != REGION_DEFAULT }.thenBy { it.nombre })
    }

    fun pais(region: String): Pais =
        paises.firstOrNull { it.region == region } ?: paises.first()

    /** Convierte "00..." en "+..." y deja solo dígitos y un "+" inicial. */
    private fun limpiar(raw: String): String {
        val t = raw.trim()
        val conMas = when {
            t.startsWith("+") -> t
            t.startsWith("00") -> "+" + t.drop(2)
            else -> t
        }
        val digitos = conMas.filter { it.isDigit() }
        return if (conMas.startsWith("+")) "+$digitos" else digitos
    }

    private fun parsear(raw: String, region: String) = try {
        val limpio = limpiar(raw)
        if (limpio.isBlank()) null else util.parse(limpio, region)
    } catch (e: NumberParseException) {
        null
    }

    /** E.164 si el número es válido, `null` si no. */
    fun normalizar(raw: String?, region: String = REGION_DEFAULT): String? {
        if (raw.isNullOrBlank()) return null
        val n = parsear(raw, region) ?: return null
        return if (util.isValidNumber(n)) util.format(n, PhoneNumberFormat.E164) else null
    }

    /**
     * País según el prefijo internacional (+ o 00), aunque el número esté incompleto o sea inválido.
     * `null` si no trae prefijo o el código no existe.
     */
    fun regionPorPrefijo(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val l = limpiar(raw)
        if (!l.startsWith("+")) return null
        val n = try { util.parse(l, REGION_DEFAULT) } catch (e: NumberParseException) { return null }
        return util.getRegionCodeForCountryCode(n.countryCode).takeIf { it != "ZZ" }
    }

    fun esValido(raw: String?, region: String = REGION_DEFAULT): Boolean = normalizar(raw, region) != null

    /** Región (ISO) del número, o `null` si no se puede determinar. */
    fun regionDe(raw: String?, regionPorDefecto: String = REGION_DEFAULT): String? {
        if (raw.isNullOrBlank()) return null
        val n = parsear(raw, regionPorDefecto) ?: return null
        return util.getRegionCodeForNumber(n)
    }

    /** Solo dígitos con código de país para wa.me (sin "+"). Vacío si no hay dígitos. */
    fun paraWhatsApp(raw: String?, region: String = REGION_DEFAULT): String {
        if (raw.isNullOrBlank()) return ""
        normalizar(raw, region)?.let { return it.removePrefix("+") }
        return raw.filter { it.isDigit() }
    }

    /**
     * Separa el prefijo internacional del resto para mostrar solo el número nacional en el campo.
     * Devuelve (región a seleccionar, texto sin prefijo). Sin prefijo (+ o 00) deja la región y el texto como están.
     * Válido: número nacional con formato ("9 11 2345-6789"). Incompleto/inválido: los dígitos tras el indicativo.
     */
    fun separar(raw: String?, regionActual: String = REGION_DEFAULT): Pair<String, String> {
        if (raw.isNullOrBlank()) return regionActual to ""
        val l = limpiar(raw)
        if (!l.startsWith("+")) return regionActual to raw
        val n = try { util.parse(l, REGION_DEFAULT) } catch (e: NumberParseException) { return regionActual to raw }

        val prefijo = "+${n.countryCode}"
        if (util.isValidNumber(n)) {
            val region = util.getRegionCodeForNumber(n) ?: util.getRegionCodeForCountryCode(n.countryCode)
            return region to util.format(n, PhoneNumberFormat.INTERNATIONAL).removePrefix(prefijo).trim()
        }
        val region = util.getRegionCodeForCountryCode(n.countryCode).takeIf { it != "ZZ" } ?: regionActual
        return region to l.removePrefix(prefijo)
    }

    /** Para precargar un teléfono guardado en el formulario: (país, número nacional). Sin válido: Colombia y el texto tal cual. */
    fun paraEditar(guardado: String?): Pair<String, String> {
        val e164 = normalizar(guardado) ?: return REGION_DEFAULT to (guardado ?: "")
        return separar(e164)
    }

    /** Para listas: "🇨🇴 +57 320 4318493". Si no es válido, devuelve el texto original. */
    fun paraLista(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val e164 = normalizar(raw) ?: return raw
        val (region, resto) = separar(e164)
        val p = pais(region)
        return "${p.bandera} +${p.codigo} $resto"
    }

    /** Formato legible internacional; si no es válido, devuelve el texto original. */
    fun formatoVisual(raw: String?, region: String = REGION_DEFAULT): String {
        if (raw.isNullOrBlank()) return ""
        val n = parsear(raw, region) ?: return raw
        return if (util.isValidNumber(n)) util.format(n, PhoneNumberFormat.INTERNATIONAL) else raw
    }

    /** Término para buscar en el backend: número nacional (sin código de país), así coincide con formatos antiguos. */
    fun terminoBusqueda(raw: String?, region: String = REGION_DEFAULT): String {
        if (raw.isNullOrBlank()) return ""
        val n = parsear(raw, region) ?: return raw.filter { it.isDigit() }
        return n.nationalNumber.toString()
    }

    /**
     * Clave de comparación: E.164 si es válido; si no, solo dígitos.
     * Sirve para detectar duplicados entre formatos distintos (+57 320…, 320…, 57320…).
     */
    fun clave(raw: String?, region: String = REGION_DEFAULT): String {
        if (raw.isNullOrBlank()) return ""
        return normalizar(raw, region) ?: raw.filter { it.isDigit() }
    }
}
