package com.unp.emprendepiura.core.util

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * Archivo: FechaHoraUtil.kt
 * Proposito: Formateo y conversion de fechas y horas locales (Peru/Piura), duraciones
 *            y comparaciones de calendario para pedidos, historial y solicitudes.
 */
object FechaHoraUtil {

    private val zonaPeru: ZoneId = runCatching { ZoneId.of("America/Lima") }
        .getOrElse { ZoneId.systemDefault() }

    private val formatoFechaHora: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm")
    private val formatoCorto: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM · HH:mm")
    private val formatoSoloFechaCorta: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
    private val formatoSoloFechaCompleta: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private val mesesEs = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    private fun parseInstant(iso: String): Instant? {
        val raw = iso.trim()
        if (raw.isBlank()) return null
        return runCatching { Instant.parse(raw) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(raw).toInstant() }.getOrNull()
    }

    fun hoyPeru(): LocalDate = LocalDate.now(zonaPeru)

    fun aFechaLocal(iso: String): LocalDate? {
        val instant = parseInstant(iso) ?: return null
        return instant.atZone(zonaPeru).toLocalDate()
    }

    fun formatearFechaHora(iso: String): String {
        val instant = parseInstant(iso) ?: return ""
        return instant.atZone(zonaPeru).format(formatoFechaHora)
    }

    fun formatearCorto(iso: String): String {
        val instant = parseInstant(iso) ?: return ""
        return instant.atZone(zonaPeru).format(formatoCorto)
    }

    fun formatearSoloFechaCorta(fecha: LocalDate): String = fecha.format(formatoSoloFechaCorta)

    fun formatearSoloFechaCompleta(fecha: LocalDate): String = fecha.format(formatoSoloFechaCompleta)

    fun nombreMesAnio(mes: YearMonth): String {
        val nombre = mesesEs.getOrElse(mes.monthValue - 1) { "" }
        return "$nombre ${mes.year}"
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
