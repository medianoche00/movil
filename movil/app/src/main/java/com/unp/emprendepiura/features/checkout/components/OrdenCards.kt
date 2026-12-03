package com.unp.emprendepiura.features.checkout.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unp.emprendepiura.core.theme.AppleNavigationEasing
import com.unp.emprendepiura.core.theme.pressScale
import com.unp.emprendepiura.core.theme.rememberPressInteraction
import com.unp.emprendepiura.core.ui.StatusPillBadge
import com.unp.emprendepiura.core.util.FechaHoraUtil
import com.unp.emprendepiura.core.util.PiuraConstants
import com.unp.emprendepiura.domain.model.EstadoOrden
import com.unp.emprendepiura.domain.model.MetodoPago
import com.unp.emprendepiura.domain.model.Orden

/*
 * Archivo: OrdenCards.kt
 * Proposito: Tarjetas contraibles y expandibles estilo Apple para pedidos como Comprador
 *            (Mis Compras) y como Emprendedor (Por Entregar), manteniendo su diseno original
 *            y delegando los detalles completos a un modal independiente.
 */
@Composable
fun OrdenCompraCard(
    orden: Orden,
    expandida: Boolean,
    onToggleExpandida: () -> Unit,
    onAbrirDetalles: () -> Unit,
    onCopiarPin: (String) -> Unit,
    onChatear: () -> Unit,
    onSolicitarConfirmarRecepcion: () -> Unit,
    onSolicitarCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorEstado = colorParaEstado(orden.estado)
    val finalizado = orden.estaFinalizada

    ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (finalizado) {
                Box(modifier = Modifier.clickable(onClick = onToggleExpandida)) {
                    OrderStatusRibbon(orden = orden)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpandida)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OrderCardHeader(
                    titulo = orden.nombreTienda.ifBlank { "Emprendimiento Piura" },
                    esVendedor = false,
                    orden = orden,
                    colorEstado = colorEstado,
                    mostrarBadge = !finalizado,
                    expandida = expandida
                )

                AnimatedVisibility(
                    visible = !expandida,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                ) {
                    OrderCompactSummaryStrip(
                        orden = orden,
                        onAbrirDetalles = onAbrirDetalles
                    )
                }
            }

            AnimatedVisibility(
                visible = expandida,
                enter = expandVertically(tween(240, easing = AppleNavigationEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(190)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    if (!finalizado) {
                        OrderProgressStepper(estado = orden.estado)
                    }

                    // PIN dinamico EXCLUSIVO en estado EN_CAMINO (en CONFIRMADO solo muestra preparacion)
                    when (orden.estado) {
                        EstadoOrden.CONFIRMADO -> OrderPreparingCallout()
                        EstadoOrden.EN_CAMINO -> DynamicDeliveryPinCard(
                            ordenId = orden.id,
                            codigoOrden = orden.codigoOrden,
                            onCopiarPin = onCopiarPin
                        )
                        else -> Unit
                    }

                    OrderItemsSummaryBox(orden = orden)

                    OrderLocationAndModalRow(
                        orden = orden,
                        onAbrirDetalles = onAbrirDetalles
                    )

                    if (!finalizado) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (orden.estado == EstadoOrden.EN_CAMINO) {
                                val confirmPress = rememberPressInteraction()
                                Button(
                                    onClick = onSolicitarConfirmarRecepcion,
                                    interactionSource = confirmPress,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF15803D),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .pressScale(confirmPress)
                                ) {
                                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = "Confirmar Pedido (Ya recibí)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChatActionButton(onClick = onChatear, modifier = Modifier.weight(1f))
                                DestructiveOrderButton(
                                    texto = "Cancelar Pedido",
                                    onClick = onSolicitarCancelar,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrdenVentaCard(
    orden: Orden,
    expandida: Boolean,
    onToggleExpandida: () -> Unit,
    onAbrirDetalles: () -> Unit,
    onChatearComprador: () -> Unit,
    onSolicitarConfirmar: () -> Unit,
    onSolicitarRechazar: () -> Unit,
    onSolicitarMarcarEnCamino: () -> Unit,
    onSolicitarCancelar: () -> Unit,
    onAbrirValidacionPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorEstado = colorParaEstado(orden.estado)
    val finalizado = orden.estaFinalizada

    ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (finalizado) {
                Box(modifier = Modifier.clickable(onClick = onToggleExpandida)) {
                    OrderStatusRibbon(orden = orden)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpandida)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OrderCardHeader(
                    titulo = orden.nombreComprador.ifBlank { "Comprador EmprendePiura" },
                    esVendedor = true,
                    orden = orden,
                    colorEstado = colorEstado,
                    mostrarBadge = !finalizado,
                    expandida = expandida
                )

                AnimatedVisibility(
                    visible = !expandida,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                ) {
                    OrderCompactSummaryStrip(
                        orden = orden,
                        onAbrirDetalles = onAbrirDetalles
                    )
                }
            }

            AnimatedVisibility(
                visible = expandida,
                enter = expandVertically(tween(240, easing = AppleNavigationEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(190)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    if (!finalizado) {
                        OrderProgressStepper(estado = orden.estado)
                    }

                    if (orden.estado == EstadoOrden.EN_CAMINO) {
                        SellerEnCaminoPinHint()
                    }

                    OrderItemsSummaryBox(orden = orden)

                    OrderLocationAndModalRow(
                        orden = orden,
                        onAbrirDetalles = onAbrirDetalles
                    )

                    if (!finalizado) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val primaryPress = rememberPressInteraction()
                            when (orden.estado) {
                                EstadoOrden.PENDIENTE -> {
                                    Button(
                                        onClick = onSolicitarConfirmar,
                                        interactionSource = primaryPress,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2563EB),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .pressScale(primaryPress)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text("Confirmar Pedido", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                EstadoOrden.CONFIRMADO -> {
                                    Button(
                                        onClick = onSolicitarMarcarEnCamino,
                                        interactionSource = primaryPress,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0D9488),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .pressScale(primaryPress)
                                    ) {
                                        Icon(Icons.Default.LocalShipping, null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text("Marcar En Camino", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                EstadoOrden.EN_CAMINO -> {
                                    Button(
                                        onClick = onAbrirValidacionPin,
                                        interactionSource = primaryPress,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF15803D),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .pressScale(primaryPress)
                                    ) {
                                        Icon(Icons.Default.Lock, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text("Validar PIN (6 dígitos)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                else -> Unit
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChatActionButton(onClick = onChatearComprador, modifier = Modifier.weight(1f))
                                if (orden.estado == EstadoOrden.PENDIENTE) {
                                    DestructiveOrderButton(
                                        texto = "Rechazar",
                                        onClick = onSolicitarRechazar,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    DestructiveOrderButton(
                                        texto = "Cancelar Pedido",
                                        onClick = onSolicitarCancelar,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCardHeader(
    titulo: String,
    esVendedor: Boolean,
    orden: Orden,
    colorEstado: Color,
    mostrarBadge: Boolean,
    expandida: Boolean
) {
    val iniciales = remember(titulo) {
        titulo.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "EP" }
    }
    val creadoCorto = remember(orden.creadoEn) { FechaHoraUtil.formatearCorto(orden.creadoEn) }
    val chevRotation by animateFloatAsState(
        targetValue = if (expandida) 180f else 0f,
        animationSpec = tween(220, easing = AppleNavigationEasing),
        label = "orderCardChevron"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorEstado.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                if (esVendedor) {
                    Text(
                        text = iniciales,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = colorEstado
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = colorEstado,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = titulo,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (esVendedor) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "Cliente",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        append(orden.codigoOrden)
                        if (creadoCorto.isNotBlank()) append(" · $creadoCorto")
                    },
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (mostrarBadge) {
                StatusPillBadge(texto = orden.estado.etiqueta, color = colorEstado)
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (expandida) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expandida) "Contraer pedido" else "Expandir pedido",
                    tint = if (expandida) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(17.dp)
                        .rotate(chevRotation)
                )
            }
        }
    }
}

@Composable
private fun OrderCompactSummaryStrip(
    orden: Orden,
    onAbrirDetalles: () -> Unit
) {
    val primerItem = orden.items.firstOrNull()
    val extras = (orden.items.size - 1).coerceAtLeast(0)
    val resumenTexto = if (primerItem != null) {
        buildString {
            append("${primerItem.cantidad}x ${primerItem.tituloSnapshot}")
            if (extras > 0) append(" (+$extras más)")
        }
    } else {
        "Pedido ${orden.codigoOrden}"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = resumenTexto,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = PiuraConstants.formatearSoles(orden.total),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            val detPress = rememberPressInteraction()
            Surface(
                onClick = onAbrirDetalles,
                interactionSource = detPress,
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.pressScale(detPress)
            ) {
                Text(
                    text = "Detalles",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun OrderItemsSummaryBox(orden: Orden) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            orden.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "${item.cantidad}x",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = item.tituloSnapshot,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = PiuraConstants.formatearSoles(item.subtotal),
                        fontSize = 12.5.sp,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Wallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = buildString {
                            append(if (orden.metodoPago == MetodoPago.YAPE_PLIN) "Yape / Plin" else "Contra entrega")
                            if (orden.codigoOperacion.isNotBlank()) append(" · Op. ${orden.codigoOperacion}")
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = PiuraConstants.formatearSoles(orden.total),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun OrderLocationAndModalRow(
    orden: Orden,
    onAbrirDetalles: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = orden.direccionOPunto.ifBlank { "Punto por coordinar" },
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(8.dp))

        val modalPress = rememberPressInteraction()
        Surface(
            onClick = onAbrirDetalles,
            interactionSource = modalPress,
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            modifier = Modifier.pressScale(modalPress)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Ver detalles",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ChatActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val press = rememberPressInteraction()
    OutlinedButton(
        onClick = onClick,
        interactionSource = press,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        modifier = modifier
            .height(41.dp)
            .pressScale(press)
    ) {
        Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text("Chatear", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun DestructiveOrderButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val press = rememberPressInteraction()
    OutlinedButton(
        onClick = onClick,
        interactionSource = press,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
            contentColor = MaterialTheme.colorScheme.error
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        modifier = modifier
            .height(41.dp)
            .pressScale(press)
    ) {
        Icon(Icons.Default.Cancel, null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = texto,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun colorParaEstado(estado: EstadoOrden): Color = when (estado) {
    EstadoOrden.PENDIENTE -> Color(0xFFD97706)
    EstadoOrden.CONFIRMADO -> Color(0xFF2563EB)
    EstadoOrden.EN_CAMINO -> Color(0xFF0D9488)
    EstadoOrden.ENTREGADO -> Color(0xFF15803D)
    EstadoOrden.CANCELADO -> MaterialTheme.colorScheme.error
}
