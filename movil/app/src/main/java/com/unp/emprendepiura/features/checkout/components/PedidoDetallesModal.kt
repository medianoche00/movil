package com.unp.emprendepiura.features.checkout.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unp.emprendepiura.core.theme.pressScale
import com.unp.emprendepiura.core.theme.rememberPressInteraction
import com.unp.emprendepiura.core.util.FechaHoraUtil
import com.unp.emprendepiura.core.util.PiuraConstants
import com.unp.emprendepiura.domain.model.EstadoOrden
import com.unp.emprendepiura.domain.model.MetodoPago
import com.unp.emprendepiura.domain.model.Orden

/*
 * Archivo: PedidoDetallesModal.kt
 * Proposito: Hoja modal independiente estilo Apple para mostrar toda la ficha detallada
 *            de un pedido (fechas, modalidad, pago, comprobante, productos y seguimiento)
 *            sin sobrecargar ni estirar verticalmente las tarjetas de la lista.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidoDetallesModal(
    orden: Orden,
    esVendedor: Boolean,
    onDismiss: () -> Unit,
    onVerComprobante: (String) -> Unit,
    onAbrirChat: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nombreContraparte = remember(orden, esVendedor) {
        if (esVendedor) orden.nombreComprador.ifBlank { "Cliente EmprendePiura" }
        else orden.nombreTienda.ifBlank { "Emprendimiento Piura" }
    }
    val creadoTxt = remember(orden.creadoEn) { FechaHoraUtil.formatearFechaHora(orden.creadoEn) }
    val actualizadoTxt = remember(orden.fechaCierreIso) {
        FechaHoraUtil.formatearFechaHora(orden.fechaCierreIso)
    }
    val duracion = remember(orden.creadoEn, orden.fechaCierreIso, orden.estaFinalizada) {
        if (orden.estaFinalizada && orden.fechaCierreIso.isNotBlank()) {
            FechaHoraUtil.calcularDuracion(orden.creadoEn, orden.fechaCierreIso)
        } else null
    }

    val colorEstado = when (orden.estado) {
        EstadoOrden.PENDIENTE -> Color(0xFFD97706)
        EstadoOrden.CONFIRMADO -> Color(0xFF2563EB)
        EstadoOrden.EN_CAMINO -> Color(0xFF0D9488)
        EstadoOrden.ENTREGADO -> Color(0xFF15803D)
        EstadoOrden.CANCELADO -> MaterialTheme.colorScheme.error
    }

    val etiquetaSegundaFecha = when (orden.estado) {
        EstadoOrden.ENTREGADO -> "FECHA ENTREGA"
        EstadoOrden.CANCELADO -> "FECHA CIERRE"
        else -> "ÚLTIMA ACTUALIZACIÓN"
    }

    val textoSeguimiento = when {
        orden.resueltoPor.isNotBlank() && orden.motivoCierre.isNotBlank() ->
            "${orden.resueltoPor} · ${orden.motivoCierre}"
        orden.resueltoPor.isNotBlank() -> orden.resueltoPor
        orden.motivoCierre.isNotBlank() -> "Motivo: ${orden.motivoCierre}"
        orden.estado == EstadoOrden.PENDIENTE -> "Esperando confirmación del emprendimiento"
        orden.estado == EstadoOrden.CONFIRMADO -> "Pedido aceptado · En preparación"
        orden.estado == EstadoOrden.EN_CAMINO -> "En camino · PIN dinámico activo para la entrega"
        orden.estado == EstadoOrden.ENTREGADO -> "Entregado correctamente"
        else -> "Pedido cancelado · Stock restaurado"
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
            // Cabecera modal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Detalles del pedido",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${orden.codigoOrden} · $nombreContraparte",
                        fontSize = 12.5.sp,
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
                        contentDescription = "Cerrar detalles",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Contenido con scroll
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Ficha principal de fechas, modalidad y pago
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ModalDetailCell(
                                etiqueta = "FECHA PEDIDO",
                                valor = creadoTxt.ifBlank { "—" },
                                modifier = Modifier.weight(1f)
                            )
                            ModalDetailCell(
                                etiqueta = etiquetaSegundaFecha,
                                valor = actualizadoTxt.ifBlank { "—" },
                                colorValor = if (orden.estaFinalizada) colorEstado else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ModalDetailCell(
                                etiqueta = "MODALIDAD",
                                valor = orden.tipoEntrega.etiqueta,
                                modifier = Modifier.weight(1f)
                            )
                            ModalDetailCell(
                                etiqueta = "PAGO",
                                valor = buildString {
                                    append(if (orden.metodoPago == MetodoPago.YAPE_PLIN) "Yape / Plin" else "Contra entrega")
                                    if (orden.codigoOperacion.isNotBlank()) append(" (Op. ${orden.codigoOperacion})")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (orden.comprobanteUrl.isNotBlank()) {
                            val compPress = rememberPressInteraction()
                            OutlinedButton(
                                onClick = { onVerComprobante(orden.comprobanteUrl) },
                                interactionSource = compPress,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .pressScale(compPress)
                            ) {
                                Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ver comprobante Yape / Plin", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Punto / direccion de entrega
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "PUNTO / DIRECCIÓN DE ENTREGA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = orden.direccionOPunto.ifBlank { "Por coordinar en chat" },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Resumen de productos y total
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "RESUMEN DE PRODUCTOS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        orden.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.cantidad}x ${item.tituloSnapshot}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = PiuraConstants.formatearSoles(item.subtotal),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = PiuraConstants.formatearSoles(orden.total),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Notas del comprador si existen
                if (orden.notasComprador.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "NOTAS DEL PEDIDO",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = orden.notasComprador,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // Estado y seguimiento
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ESTADO Y SEGUIMIENTO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = textoSeguimiento,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (orden.estaFinalizada) colorEstado else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (duracion != null) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = duracion,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Botones inferiores
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val cerrarPress = rememberPressInteraction()
                if (!orden.estaFinalizada && onAbrirChat != null) {
                    OutlinedButton(
                        onClick = onDismiss,
                        interactionSource = cerrarPress,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(46.dp)
                            .pressScale(cerrarPress)
                    ) {
                        Text("Cerrar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }

                    val chatPress = rememberPressInteraction()
                    Button(
                        onClick = {
                            onDismiss()
                            onAbrirChat()
                        },
                        interactionSource = chatPress,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(46.dp)
                            .pressScale(chatPress)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Abrir chat", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        interactionSource = cerrarPress,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .pressScale(cerrarPress)
                    ) {
                        Text("Cerrar", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalDetailCell(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    colorValor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = etiqueta,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colorValor,
            lineHeight = 17.sp
        )
    }
}
