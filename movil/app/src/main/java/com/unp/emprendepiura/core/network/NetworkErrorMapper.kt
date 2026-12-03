package com.unp.emprendepiura.core.network

import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/*
 * Archivo: NetworkErrorMapper.kt
 * Proposito: Traducir cualquier excepcion tecnica (red, HTTP, Supabase, timeout) a mensajes
 *            cortos, claros y amigables en espanol, evitando mostrar URLs o trazas al usuario.
 */
object NetworkErrorMapper {

    const val MENSAJE_SIN_INTERNET =
        "Sin conexión a internet. Verifica tu Wi-Fi o datos móviles e intenta nuevamente."

    const val MENSAJE_TIMEOUT =
        "La conexión tardó demasiado. Verifica tu señal e intenta otra vez."

    const val MENSAJE_SERVIDOR =
        "El servicio está temporalmente ocupado. Intenta nuevamente en unos segundos."

    private val PATRONES_CONEXION = listOf(
        "unable to resolve host",
        "no address associated with hostname",
        "failed to connect",
        "network is unreachable",
        "software caused connection abort",
        "connection reset",
        "connection refused",
        "unexpected end of stream",
        "unresolvedaddress",
        "unknownhost",
        "connectexception",
        "no route to host",
        "sin conexión",
        "sin conexion",
        "internet",
        "wi-fi",
        "datos móviles",
        "datos moviles"
    )

    private val PATRONES_TIMEOUT = listOf(
        "timeout",
        "timed out",
        "sockettimeout",
        "request timeout"
    )

    private val PATRONES_TECNICOS_PROHIBIDOS = listOf(
        "http://",
        "https://",
        "supabase.co",
        "rest/v1/",
        "failed with message",
        "http request to",
        "java.",
        "kotlin.",
        "io.ktor",
        "postgrest",
        "exception",
        "sqlstate",
        "pgrst",
        "select=",
        "hostname"
    )

    fun esErrorDeConexion(error: Throwable?): Boolean {
        var actual: Throwable? = error
        var profundidad = 0
        while (actual != null && profundidad < 6) {
            if (actual is UnknownHostException ||
                actual is ConnectException ||
                actual is NoRouteToHostException ||
                actual is SocketTimeoutException ||
                actual is SSLException ||
                actual is IOException
            ) {
                return true
            }
            val msg = actual.message.orEmpty().lowercase()
            if (PATRONES_CONEXION.any { msg.contains(it) } ||
                PATRONES_TIMEOUT.any { msg.contains(it) }
            ) {
                return true
            }
            actual = actual.cause
            profundidad++
        }
        return false
    }

    fun esMensajeDeConexion(mensaje: String?): Boolean {
        val norm = mensaje.orEmpty().lowercase()
        return PATRONES_CONEXION.any { norm.contains(it) } ||
            PATRONES_TIMEOUT.any { norm.contains(it) }
    }

    fun esTimeout(error: Throwable?): Boolean {
        var actual: Throwable? = error
        var profundidad = 0
        while (actual != null && profundidad < 6) {
            if (actual is SocketTimeoutException) return true
            val msg = actual.message.orEmpty().lowercase()
            if (PATRONES_TIMEOUT.any { msg.contains(it) }) return true
            actual = actual.cause
            profundidad++
        }
        return false
    }

    /**
     * Convierte cualquier excepcion en un mensaje seguro y entendible para el usuario final.
     */
    fun traducir(error: Throwable?, fallback: String): String {
        if (error == null) return fallback
        if (esTimeout(error)) return MENSAJE_TIMEOUT
        if (esErrorDeConexion(error)) return MENSAJE_SIN_INTERNET

        val msg = error.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            lower.contains("500") || lower.contains("502") || lower.contains("503") || lower.contains("504") ->
                MENSAJE_SERVIDOR
            contieneDetalleTecnico(msg) -> fallback
            msg.isBlank() -> fallback
            msg.length > 140 -> fallback
            else -> msg
        }
    }

    /**
     * Ultima linea de defensa en los banners visuales: nunca permite mostrar URLs,
     * nombres de host ni texto de excepciones HTTP crudas.
     */
    fun sanitizarMensajeParaUsuario(mensaje: String): String {
        val limpio = mensaje.trim()
        if (limpio.isEmpty()) return "Ocurrió un inconveniente. Intenta nuevamente."
        val lower = limpio.lowercase()
        if (PATRONES_TIMEOUT.any { lower.contains(it) }) return MENSAJE_TIMEOUT
        if (PATRONES_CONEXION.any { lower.contains(it) } && contieneDetalleTecnico(limpio)) {
            return MENSAJE_SIN_INTERNET
        }
        if (contieneDetalleTecnico(limpio)) {
            return "No pudimos completar esta acción. Revisa tu conexión e intenta nuevamente."
        }
        return limpio
    }

    private fun contieneDetalleTecnico(texto: String): Boolean {
        val lower = texto.lowercase()
        return PATRONES_TECNICOS_PROHIBIDOS.any { lower.contains(it) }
    }
}
