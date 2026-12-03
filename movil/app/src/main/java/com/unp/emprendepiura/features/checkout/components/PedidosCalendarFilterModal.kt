package com.unp.emprendepiura.features.checkout.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unp.emprendepiura.core.theme.pressScale
import com.unp.emprendepiura.core.theme.rememberPressInteraction
import com.unp.emprendepiura.core.util.FechaHoraUtil
import com.unp.emprendepiura.domain.model.Orden
import java.time.LocalDate
import java.time.YearMonth

/*
 * Archivo: PedidosCalendarFilterModal.kt
 * Proposito: Modelo de filtros por fecha (basados en fecha de creacion del pedido) y modal
 *            de calendario estilo Apple con seleccion en 2 pasos (mismo dia o rango) y
 *            boton Limpiar sin cerrar el calendario.
 */
sealed class PedidosFiltroFecha {
    data object Todos : PedidosFiltroFecha()
    data object Hoy : PedidosFiltroFecha()
    data object Ayer : PedidosFiltroFecha()
    data object EstaSemana : PedidosFiltroFecha()
    data object Anteriores : PedidosFiltroFecha()
    data class RangoCalendario(val inicio: LocalDate, val fin: LocalDate) : PedidosFiltroFecha()
}

fun ordenCoincideConFiltroFecha(
    orden: Orden,
    filtro: PedidosFiltroFecha,
    hoy: LocalDate = FechaHoraUtil.hoyPeru()
): Boolean {
    if (filtro is PedidosFiltroFecha.Todos) return true
    val fechaPedido = FechaHoraUtil.aFechaLocal(orden.creadoEn) ?: return false
    return when (filtro) {
        PedidosFiltroFecha.Todos -> true
        PedidosFiltroFecha.Hoy -> fechaPedido == hoy
        PedidosFiltroFecha.Ayer -> fechaPedido == hoy.minusDays(1)
        PedidosFiltroFecha.EstaSemana -> !fechaPedido.isBefore(hoy.minusDays(6)) && !fechaPedido.isAfter(hoy)
        PedidosFiltroFecha.Anteriores -> fechaPedido.isBefore(hoy.minusDays(6))
        is PedidosFiltroFecha.RangoCalendario -> {
            val minFecha = if (filtro.inicio.isAfter(filtro.fin)) filtro.fin else filtro.inicio
            val maxFecha = if (filtro.inicio.isAfter(filtro.fin)) filtro.inicio else filtro.fin
            !fechaPedido.isBefore(minFecha) && !fechaPedido.isAfter(maxFecha)
        }
    }
}

fun describirFiltroFecha(
    filtro: PedidosFiltroFecha,
    hoy: LocalDate = FechaHoraUtil.hoyPeru()
): String = when (filtro) {
    PedidosFiltroFecha.Todos -> "todas las fechas"
    PedidosFiltroFecha.Hoy -> "hoy (${FechaHoraUtil.formatearSoloFechaCompleta(hoy)})"
    PedidosFiltroFecha.Ayer -> "ayer (${FechaHoraUtil.formatearSoloFechaCompleta(hoy.minusDays(1))})"
    PedidosFiltroFecha.EstaSemana -> "los últimos 7 días"
    PedidosFiltroFecha.Anteriores -> "fechas anteriores"
    is PedidosFiltroFecha.RangoCalendario -> {
        if (filtro.inicio == filtro.fin) {
            "el ${FechaHoraUtil.formatearSoloFechaCompleta(filtro.inicio)}"
        } else {
            "del ${FechaHoraUtil.formatearSoloFechaCompleta(filtro.inicio)} al ${FechaHoraUtil.formatearSoloFechaCompleta(filtro.fin)}"
        }
    }
}

fun etiquetaCortaRango(inicio: LocalDate, fin: LocalDate): String {
    return if (inicio == fin) {
        FechaHoraUtil.formatearSoloFechaCorta(inicio)
    } else {
        "${FechaHoraUtil.formatearSoloFechaCorta(inicio)} – ${FechaHoraUtil.formatearSoloFechaCorta(fin)}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidosCalendarFilterModal(
    filtroActual: PedidosFiltroFecha,
    diasConPedidos: Set<LocalDate>,
    onDismiss: () -> Unit,
    onAplicarFiltro: (PedidosFiltroFecha) -> Unit
) {
    val hoy = remember { FechaHoraUtil.hoyPeru() }
    val rangoInicial = filtroActual as? PedidosFiltroFecha.RangoCalendario

    var draftStart by remember(filtroActual) { mutableStateOf<LocalDate?>(rangoInicial?.inicio) }
    var draftEnd by remember(filtroActual) { mutableStateOf<LocalDate?>(rangoInicial?.fin) }
    var mesVisible by remember(filtroActual) {
        mutableStateOf(YearMonth.from(rangoInicial?.inicio ?: hoy))
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun onTapDay(dia: LocalDate) {
        when {
            draftStart == null || (draftStart != null && draftEnd != null) -> {
                // Paso 1 (o reinicio desde rango completo): fija Desde y limpia Hasta
                draftStart = dia
                draftEnd = null
            }
            dia.isBefore(draftStart) -> {
                // Si elige un dia anterior al inicio, reinicia Desde ahi y espera Hasta
                draftStart = dia
                draftEnd = null
            }
            else -> {
                // Paso 2: si toca el mismo dia -> Desde == Hasta (solo ese dia); si es posterior -> rango
                draftEnd = dia
            }
        }
    }

    val subtituloPaso = when {
        draftStart == null -> "1. Selecciona la fecha de inicio (Desde)"
        draftEnd == null -> "2. Elige la fecha fin o toca ${FechaHoraUtil.formatearSoloFechaCorta(draftStart!!)} otra vez"
        draftStart == draftEnd -> "Filtro de un solo día: ${FechaHoraUtil.formatearSoloFechaCompleta(draftStart!!)}"
        else -> "Rango seleccionado: ${etiquetaCortaRango(draftStart!!, draftEnd!!)}"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Filtrar por calendario",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtituloPaso,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar calendario",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tarjetas Desde / Hasta con resaltado de paso activo
                val pasoDesdeActivo = draftStart == null || (draftStart != null && draftEnd != null)
                val pasoHastaActivo = draftStart != null && draftEnd == null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalendarDatePreviewBox(
                        etiqueta = "DESDE",
                        valor = draftStart?.let { FechaHoraUtil.formatearSoloFechaCompleta(it) } ?: "Sin seleccionar",
                        activo = pasoDesdeActivo,
                        modifier = Modifier.weight(1f)
                    )
                    CalendarDatePreviewBox(
                        etiqueta = "HASTA",
                        valor = draftEnd?.let { FechaHoraUtil.formatearSoloFechaCompleta(it) } ?: "Sin seleccionar",
                        activo = pasoHastaActivo,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Atajos rapidos dentro del calendario
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalendarQuickShortcut(
                        texto = "Solo hoy",
                        onClick = {
                            draftStart = hoy
                            draftEnd = hoy
                            mesVisible = YearMonth.from(hoy)
                        }
                    )
                    CalendarQuickShortcut(
                        texto = "Solo ayer",
                        onClick = {
                            val ayer = hoy.minusDays(1)
                            draftStart = ayer
                            draftEnd = ayer
                            mesVisible = YearMonth.from(ayer)
                        }
                    )
                    CalendarQuickShortcut(
                        texto = "Últimos 7 días",
                        onClick = {
                            draftStart = hoy.minusDays(6)
                            draftEnd = hoy
                            mesVisible = YearMonth.from(hoy)
                        }
                    )
                }

                // Navegacion de mes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { mesVisible = mesVisible.minusMonths(1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Mes anterior"
                        )
                    }
                    Text(
                        text = FechaHoraUtil.nombreMesAnio(mesVisible),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    IconButton(onClick = { mesVisible = mesVisible.plusMonths(1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Mes siguiente"
                        )
                    }
                }

                // Encabezado dias de semana (Lunes a Domingo)
                val diasSemana = listOf("L", "M", "M", "J", "V", "S", "D")
                Row(modifier = Modifier.fillMaxWidth()) {
                    diasSemana.forEach { d ->
                        Text(
                            text = d,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Grilla de dias del mes
                val primerDiaSemanaIdx = mesVisible.atDay(1).dayOfWeek.value - 1 // 0 = Lunes
                val totalDias = mesVisible.lengthOfMonth()
                val totalCeldas = primerDiaSemanaIdx + totalDias
                val filas = (totalCeldas + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (fila in 0 until filas) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (col in 0 until 7) {
                                val celda = fila * 7 + col
                                val diaNum = celda - primerDiaSemanaIdx + 1
                                if (diaNum < 1 || diaNum > totalDias) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    )
                                } else {
                                    val fecha = mesVisible.atDay(diaNum)
                                    val esExtremo = fecha == draftStart || (draftEnd != null && fecha == draftEnd)
                                    val enRango = draftStart != null && draftEnd != null &&
                                        fecha.isAfter(draftStart) && fecha.isBefore(draftEnd)
                                    val tienePedido = fecha in diasConPedidos
                                    val esHoy = fecha == hoy

                                    val bgColor = when {
                                        esExtremo -> MaterialTheme.colorScheme.primary
                                        enRango -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else -> Color.Transparent
                                    }
                                    val textColor = when {
                                        esExtremo -> Color.White
                                        enRango -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(if (enRango && !esExtremo) 6.dp else 12.dp))
                                            .background(bgColor)
                                            .clickable { onTapDay(fecha) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$diaNum",
                                                fontSize = 13.sp,
                                                fontWeight = if (esExtremo || esHoy) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = textColor
                                            )
                                            if (tienePedido) {
                                                Spacer(Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (esExtremo) Color.White
                                                            else MaterialTheme.colorScheme.primary
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Los puntos azules indican días con pedidos registrados. Toca el mismo día dos veces para filtrar solo esa fecha.",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Botones inferiores: Limpiar (sin cerrar) y Aplicar filtro (texto fijo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val clearPress = rememberPressInteraction()
                OutlinedButton(
                    onClick = {
                        draftStart = null
                        draftEnd = null
                    },
                    interactionSource = clearPress,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .weight(0.8f)
                        .height(46.dp)
                        .pressScale(clearPress)
                ) {
                    Text("Limpiar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }

                val applyPress = rememberPressInteraction()
                Button(
                    onClick = {
                        val nuevoFiltro = if (draftStart != null) {
                            PedidosFiltroFecha.RangoCalendario(
                                inicio = draftStart!!,
                                fin = draftEnd ?: draftStart!!
                            )
                        } else {
                            PedidosFiltroFecha.Todos
                        }
                        onAplicarFiltro(nuevoFiltro)
                    },
                    interactionSource = applyPress,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(46.dp)
                        .pressScale(applyPress)
                ) {
                    Text("Aplicar filtro", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun CalendarDatePreviewBox(
    etiqueta: String,
    valor: String,
    activo: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (activo) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (activo) 1.5.dp else 1.dp,
            color = if (activo) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = etiqueta,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = if (activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = valor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalendarQuickShortcut(
    texto: String,
    onClick: () -> Unit
) {
    val press = rememberPressInteraction()
    Surface(
        onClick = onClick,
        interactionSource = press,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.pressScale(press)
    ) {
        Text(
            text = texto,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}
