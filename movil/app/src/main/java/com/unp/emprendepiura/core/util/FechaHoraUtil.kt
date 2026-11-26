package com.unp.emprendepiura.core.util

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * Archivo: FechaHoraUtil.kt
 * Proposito: Formateo limpio de fechas y horas locales (Peru/Piura) y duraciones
 *            para pedidos, historial y solicitudes.
 */
object FechaHoraUtil {

    private val zonaPeru: ZoneId = runCatching { ZoneId.of("America/Lima") }
        .getOrElse { ZoneId.systemDefault() }

    private val formatoFechaHora: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm")
    private val formatoCorto: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM · HH:mm")

    private fun parseInstant(iso: String): Instant? {
        val raw = iso.trim()
        if (raw.isBlank()) return null
        return runCatching { Instant.parse(raw) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(raw).toInstant() }.getOrNull()
    }

    fun formatearFechaHora(iso: String): String {
        val instant = parseInstant(iso) ?: return ""
        return instant.atZone(zonaPeru).format(formatoFechaHora)
    }

    fun formatearCorto(iso: String): String {
        val instant = parseInstant(iso) ?: return ""
        return instant.atZone(zonaPeru).format(formatoCorto)
    }

    fun calcularDuracion(inicioIso: String, finIso: String): String? {
        val ini = parseInstant(inicioIso) ?: return null
        val fin = parseInstant(finIso) ?: return null
        val minutos = Duration.between(ini, fin).toMinutes().coerceAtLeast(1L)
        return when {
            minutos < 60L -> "$minutos min"
            minutos < 24L * 60L -> {
                val h = minutos / 60L
                val m = minutos % 60L
                if (m == 0L) "$h h" else "$h h $m min"
            }
            else -> {
                val d = minutos / (24L * 60L)
                if (d == 1L) "1 día" else "$d días"
            }
        }
    }
}
