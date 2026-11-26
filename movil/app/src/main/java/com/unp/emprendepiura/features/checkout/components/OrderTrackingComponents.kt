package com.unp.emprendepiura.features.checkout.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unp.emprendepiura.core.theme.pressScale
import com.unp.emprendepiura.core.theme.rememberPressInteraction
import com.unp.emprendepiura.core.util.FechaHoraUtil
import com.unp.emprendepiura.domain.model.EstadoOrden
import com.unp.emprendepiura.domain.model.MetodoPago
import com.unp.emprendepiura.domain.model.Orden

/*
 * Archivo: OrderTrackingComponents.kt
 * Proposito: Componentes modulares de seguimiento y detalle para pedidos:
 *            stepper visual de 4 etapas, cinta de estado en historial, aviso de preparacion
 *            (sin PIN en Confirmado) y ficha de detalles claros sin palabras tecnicas.
 */
@Composable
fun OrderProgressStepper(
    estado: EstadoOrden,
    modifier: Modifier = Modifier
) {
    val pasos = listOf(
        EstadoOrden.PENDIENTE to "Pendiente",
        EstadoOrden.CONFIRMADO to "Confirmado",
        EstadoOrden.EN_CAMINO to "En camino",
        EstadoOrden.ENTREGADO to "Entregado"
    )
    val pasoActualIdx = pasos.indexOfFirst { it.first == estado }.coerceAtLeast(0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pasos.forEachIndexed { idx, _ ->
                val completado = idx < pasoActualIdx
                val actual = idx == pasoActualIdx
                val colorPunto by animateColorAsState(
                    targetValue = when {
                        actual && estado == EstadoOrden.EN_CAMINO -> Color(0xFF0D9488)
                        completado || actual -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    animationSpec = tween(260),
                    label = "stepDotColor"
                )
                val colorLinea by animateColorAsState(
                    targetValue = if (idx < pasoActualIdx) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                    animationSpec = tween(260),
                    label = "stepLineColor"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (actual) 20.dp else 16.dp)
                        .clip(CircleShape)
                        .background(
                            if (actual) colorPunto.copy(alpha = 0.18f) else Color.Transparent
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (completado || actual) colorPunto
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(1.5.dp, colorPunto, CircleShape)
                    ) {
                        when {
                            completado -> Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(9.dp)
                            )
                            actual -> Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                if (idx < pasos.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colorLinea)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            pasos.forEachIndexed { idx, (_, etiqueta) ->
                val actual = idx == pasoActualIdx
                Text(
                    text = etiqueta,
                    fontSize = 10.sp,
                    fontWeight = if (actual) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (actual) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = when (idx) {
                        0 -> TextAlign.Start
                        pasos.lastIndex -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun OrderStatusRibbon(
    orden: Orden,
    modifier: Modifier = Modifier
) {
    val esEntregado = orden.estado == EstadoOrden.ENTREGADO
    val accent = if (esEntregado) Color(0xFF15803D) else MaterialTheme.colorScheme.error
    val fechaTexto = FechaHoraUtil.formatearFechaHora(orden.fechaCierreIso)
        .ifBlank { FechaHoraUtil.formatearFechaHora(orden.creadoEn) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(accent.copy(alpha = 0.11f))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (esEntregado) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = buildString {
                    append(if (esEntregado) "Entregado" else "Cancelado")
                    if (fechaTexto.isNotBlank()) append(" · $fechaTexto")
                },
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Text(
                text = if (esEntregado) "COMPLETADO" else "CERRADO",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun OrderPreparingCallout(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.26f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Pedido confirmado · En preparación",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
                Text(
                    text = "El emprendedor está alistando tu pedido. Tu PIN dinámico de 6 dígitos se activará recién cuando pase a En Camino.",
                    fontSize = 11.sp,
                    lineHeight = 15.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SellerEnCaminoPinHint(modifier: Modifier = Modifier) {
    val teal = Color(0xFF0D9488)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = teal.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, teal.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = teal,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "PIN dinámico ya activo en el celular del comprador.",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = teal
            )
        }
    }
}

@Composable
fun OrderDetailsPanel(
    orden: Orden,
    esHistorial: Boolean,
    onVerComprobante: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fechaCreacion = FechaHoraUtil.formatearFechaHora(orden.creadoEn).ifBlank { "Reciente" }
    val fechaCierre = FechaHoraUtil.formatearFechaHora(orden.fechaCierreIso).ifBlank { fechaCreacion }
    val duracion = if (esHistorial) FechaHoraUtil.calcularDuracion(orden.creadoEn, orden.fechaCierreIso) else null

    val etiquetaCierre = when (orden.estado) {
        EstadoOrden.ENTREGADO -> "FECHA ENTREGA"
        EstadoOrden.CANCELADO -> "FECHA CIERRE"
        else -> "ÚLTIMA ACTUALIZACIÓN"
    }
    val colorCierre = when (orden.estado) {
        EstadoOrden.ENTREGADO -> Color(0xFF15803D)
        EstadoOrden.CANCELADO -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    val pagoTexto = buildString {
        append(if (orden.metodoPago == MetodoPago.YAPE_PLIN) "Yape / Plin" else "Contra entrega")
        if (orden.codigoOperacion.isNotBlank()) append(" · Op. ${orden.codigoOperacion}")
    }
    val resumenEstado = orden.resueltoPor.ifBlank {
        when (orden.estado) {
            EstadoOrden.PENDIENTE -> "Esperando confirmación de la tienda"
            EstadoOrden.CONFIRMADO -> "Confirmado · En preparación"
            EstadoOrden.EN_CAMINO -> "En camino hacia punto de entrega"
            EstadoOrden.ENTREGADO -> "Pedido entregado con éxito"
            EstadoOrden.CANCELADO -> "Pedido cancelado · Stock restaurado"
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "DETALLES DEL PEDIDO",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (orden.comprobanteUrl.isNotBlank() && onVerComprobante != null) {
                    val compPress = rememberPressInteraction()
                    Surface(
                        onClick = { onVerComprobante(orden.comprobanteUrl) },
                        interactionSource = compPress,
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF7C3AED).copy(alpha = 0.13f),
                        modifier = Modifier.pressScale(compPress)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Receipt,
                                contentDescription = null,
                                tint = Color(0xFF7C3AED),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Ver comprobante",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C3AED)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailMiniCell(
                    label = "FECHA PEDIDO",
                    value = fechaCreacion,
                    monospace = true,
                    modifier = Modifier.weight(1f)
                )
                DetailMiniCell(
                    label = etiquetaCierre,
                    value = fechaCierre,
                    valueColor = colorCierre,
                    monospace = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailMiniCell(
                    label = "MODALIDAD",
                    value = orden.tipoEntrega.etiqueta,
                    modifier = Modifier.weight(1f)
                )
                DetailMiniCell(
                    label = "PAGO",
                    value = pagoTexto,
                    modifier = Modifier.weight(1f)
                )
            }

            DetailMiniCell(
                label = "PUNTO / DIRECCIÓN DE ENTREGA",
                value = orden.direccionOPunto,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = resumenEstado,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (orden.estado) {
                            EstadoOrden.ENTREGADO -> Color(0xFF15803D)
                            EstadoOrden.CANCELADO -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (!duracion.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = duracion,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (orden.motivoCierre.isNotBlank()) {
                    Text(
                        text = "Motivo: ${orden.motivoCierre}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (orden.notasComprador.isNotBlank()) {
                    Text(
                        text = "Nota del comprador: \"${orden.notasComprador}\"",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMiniCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    monospace: Boolean = false
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
