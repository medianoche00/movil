package com.unp.emprendepiura.features.checkout

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.unp.emprendepiura.core.theme.AppleNavigationEasing
import com.unp.emprendepiura.core.theme.applePushSpring
import com.unp.emprendepiura.core.theme.pressScale
import com.unp.emprendepiura.core.theme.rememberPressInteraction
import com.unp.emprendepiura.core.ui.AppleConfirmDialog
import com.unp.emprendepiura.core.ui.ConfirmDialogTone
import com.unp.emprendepiura.core.ui.EmptyStateBox
import com.unp.emprendepiura.core.ui.MotivosEstandar
import com.unp.emprendepiura.core.util.CodigoEntregaUtil
import com.unp.emprendepiura.core.util.PiuraConstants
import com.unp.emprendepiura.domain.model.EstadoOrden
import com.unp.emprendepiura.domain.model.Orden
import com.unp.emprendepiura.features.checkout.components.OrdenCompraCard
import com.unp.emprendepiura.features.checkout.components.OrdenVentaCard
import com.unp.emprendepiura.features.checkout.components.ValidarPinEntregaDialog

enum class PedidosSubTab {
    POR_ENTREGAR,
    MIS_COMPRAS
}

enum class PedidosFiltroCiclo {
    ACTUALES,
    HISTORIAL
}

private sealed interface AccionOrdenConfirmable {
    val orden: Orden

    data class ConfirmarPedidoVendedor(override val orden: Orden) : AccionOrdenConfirmable
    data class RechazarPedidoVendedor(override val orden: Orden) : AccionOrdenConfirmable
    data class MarcarEnCaminoVendedor(override val orden: Orden) : AccionOrdenConfirmable
    data class CancelarPedidoVendedor(override val orden: Orden) : AccionOrdenConfirmable
    data class ConfirmarRecepcionComprador(override val orden: Orden) : AccionOrdenConfirmable
    data class CancelarPedidoComprador(override val orden: Orden) : AccionOrdenConfirmable
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisPedidosScreen(
    ordenesCompra: List<Orden>,
    ordenesVenta: List<Orden>,
    tieneTiendaAprobada: Boolean,
    subTabActual: PedidosSubTab,
    onSelectSubTab: (PedidosSubTab) -> Unit,
    loading: Boolean,
    onRefresh: () -> Unit,
    onChatearCompra: (Orden) -> Unit,
    onCancelarOrdenCompra: (Orden, String) -> Unit,
    onConfirmarRecepcion: (Orden) -> Unit,
    onChatearVenta: (Orden) -> Unit,
    onCambiarEstadoVenta: (Orden, EstadoOrden, String, String) -> Unit,
    onConfirmarEntregaConPin: (Orden, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filtroCiclo by remember { mutableStateOf(PedidosFiltroCiclo.ACTUALES) }
    var accionAConfirmar by remember { mutableStateOf<AccionOrdenConfirmable?>(null) }
    var ordenParaValidarPin by remember { mutableStateOf<Orden?>(null) }
    var comprobanteVerUrl by remember { mutableStateOf<String?>(null) }

    val tabEfectiva = if (tieneTiendaAprobada) subTabActual else PedidosSubTab.MIS_COMPRAS

    val entregasActivasCount = remember(ordenesVenta) { ordenesVenta.count { !it.estaFinalizada } }
    val comprasActivasCount = remember(ordenesCompra) { ordenesCompra.count { !it.estaFinalizada } }

    val listaBase = if (tabEfectiva == PedidosSubTab.POR_ENTREGAR) ordenesVenta else ordenesCompra
    val listaActuales = remember(listaBase) { listaBase.filterNot { it.estaFinalizada } }
    val listaHistorial = remember(listaBase) { listaBase.filter { it.estaFinalizada } }

    fun copiarPin(pin: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val formateado = CodigoEntregaUtil.formatearPin6(pin)
        clipboard.setPrimaryClip(ClipData.newPlainText("PIN de Entrega", pin))
        Toast.makeText(context, "PIN dinámico $formateado copiado", Toast.LENGTH_SHORT).show()
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = if (tieneTiendaAprobada) "Pedidos" else "Mis Pedidos",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp
                    )
                    Text(
                        text = if (tieneTiendaAprobada) {
                            "Entregas de tu tienda, compras e historial"
                        } else {
                            "Pedidos activos e historial de compras"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar pedidos")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (tieneTiendaAprobada) {
                PedidosSegmentedSwitch(
                    tabActiva = tabEfectiva,
                    entregasActivas = entregasActivasCount,
                    comprasActivas = comprasActivasCount,
                    onSelect = onSelectSubTab
                )
            }

            // Nivel 2: Actuales vs Historial
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CicloFilterPill(
                    selected = filtroCiclo == PedidosFiltroCiclo.ACTUALES,
                    icon = Icons.Default.Schedule,
                    titulo = "Actuales",
                    count = listaActuales.size,
                    onClick = { filtroCiclo = PedidosFiltroCiclo.ACTUALES },
                    modifier = Modifier.weight(1f)
                )
                CicloFilterPill(
                    selected = filtroCiclo == PedidosFiltroCiclo.HISTORIAL,
                    icon = Icons.Default.History,
                    titulo = "Historial",
                    count = listaHistorial.size,
                    onClick = { filtroCiclo = PedidosFiltroCiclo.HISTORIAL },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AnimatedContent(
            targetState = tabEfectiva to filtroCiclo,
            transitionSpec = {
                fadeIn(tween(220, easing = AppleNavigationEasing)) togetherWith fadeOut(tween(150))
            },
            modifier = Modifier.weight(1f),
            label = "pedidosDualAndCycle"
        ) { (tab, ciclo) ->
            val itemsMostrados = if (ciclo == PedidosFiltroCiclo.ACTUALES) listaActuales else listaHistorial

            when {
                loading && itemsMostrados.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                itemsMostrados.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStateBox(
                            icon = when {
                                ciclo == PedidosFiltroCiclo.HISTORIAL -> Icons.Default.History
                                tab == PedidosSubTab.POR_ENTREGAR -> Icons.Default.LocalShipping
                                else -> Icons.AutoMirrored.Filled.ReceiptLong
                            },
                            titulo = when {
                                ciclo == PedidosFiltroCiclo.HISTORIAL -> "Sin historial aún"
                                tab == PedidosSubTab.POR_ENTREGAR -> "Sin entregas en curso"
                                else -> "Sin pedidos activos"
                            },
                            subtitulo = when {
                                ciclo == PedidosFiltroCiclo.HISTORIAL ->
                                    "Los pedidos entregados o cancelados se guardarán aquí con su fecha y hora."
                                tab == PedidosSubTab.POR_ENTREGAR ->
                                    "Cuando un cliente envíe un pedido a tu tienda aparecerá aquí."
                                else ->
                                    "Cuando confirmes una compra en el carrito aparecerá aquí para hacer seguimiento."
                            }
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (tab == PedidosSubTab.POR_ENTREGAR) {
                            items(itemsMostrados, key = { it.id }) { orden ->
                                OrdenVentaCard(
                                    orden = orden,
                                    onVerComprobante = { comprobanteVerUrl = it },
                                    onChatearComprador = { onChatearVenta(orden) },
                                    onSolicitarConfirmar = {
                                        accionAConfirmar = AccionOrdenConfirmable.ConfirmarPedidoVendedor(orden)
                                    },
                                    onSolicitarRechazar = {
                                        accionAConfirmar = AccionOrdenConfirmable.RechazarPedidoVendedor(orden)
                                    },
                                    onSolicitarMarcarEnCamino = {
                                        accionAConfirmar = AccionOrdenConfirmable.MarcarEnCaminoVendedor(orden)
                                    },
                                    onSolicitarCancelar = {
                                        accionAConfirmar = AccionOrdenConfirmable.CancelarPedidoVendedor(orden)
                                    },
                                    onAbrirValidacionPin = { ordenParaValidarPin = orden },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(240),
                                        placementSpec = applePushSpring()
                                    )
                                )
                            }
                        } else {
                            items(itemsMostrados, key = { it.id }) { orden ->
                                OrdenCompraCard(
                                    orden = orden,
                                    onCopiarPin = ::copiarPin,
                                    onVerComprobante = { comprobanteVerUrl = it },
                                    onChatear = { onChatearCompra(orden) },
                                    onSolicitarConfirmarRecepcion = {
                                        accionAConfirmar = AccionOrdenConfirmable.ConfirmarRecepcionComprador(orden)
                                    },
                                    onSolicitarCancelar = {
                                        accionAConfirmar = AccionOrdenConfirmable.CancelarPedidoComprador(orden)
                                    },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(240),
                                        placementSpec = applePushSpring()
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal uniforme estilo Apple con combobox de motivos + "Otro" para todas las acciones
    accionAConfirmar?.let { accion ->
        val o = accion.orden
        when (accion) {
            is AccionOrdenConfirmable.ConfirmarPedidoVendedor -> AppleConfirmDialog(
                titulo = "¿Confirmar pedido ${o.codigoOrden}?",
                mensaje = "Aceptarás el pedido de ${o.nombreComprador.ifBlank { "este cliente" }} (${PiuraConstants.formatearSoles(o.total)}). El cliente verá que lo estás preparando; el PIN dinámico se activará cuando marques En Camino.",
                textoConfirmar = "Sí, confirmar",
                tono = ConfirmDialogTone.PRIMARY,
                onDismiss = { accionAConfirmar = null },
                onConfirm = {
                    accionAConfirmar = null
                    onCambiarEstadoVenta(o, EstadoOrden.CONFIRMADO, "", "")
                }
            )

            is AccionOrdenConfirmable.RechazarPedidoVendedor -> AppleConfirmDialog(
                titulo = "¿Rechazar pedido ${o.codigoOrden}?",
                mensaje = "Rechazarás la solicitud de ${o.nombreComprador.ifBlank { "este cliente" }}. El pedido pasará al Historial como Cancelado y el stock volverá a tu tienda.",
                textoConfirmar = "Sí, rechazar",
                tono = ConfirmDialogTone.DANGER,
                motivos = MotivosEstandar.RECHAZAR_PEDIDO_VENDEDOR,
                onDismiss = { accionAConfirmar = null },
                onConfirm = { motivo ->
                    accionAConfirmar = null
                    onCambiarEstadoVenta(
                        o,
                        EstadoOrden.CANCELADO,
                        motivo,
                        "Rechazado por emprendedor · Stock restaurado"
                    )
                }
            )

            is AccionOrdenConfirmable.MarcarEnCaminoVendedor -> AppleConfirmDialog(
                titulo = "¿Marcar ${o.codigoOrden} En Camino?",
                mensaje = "Notificarás a ${o.nombreComprador.ifBlank { "tu cliente" }} que ya vas hacia ${o.direccionOPunto} y se activará su PIN dinámico de 6 dígitos para la entrega.",
                textoConfirmar = "Sí, En Camino",
                tono = ConfirmDialogTone.TEAL,
                onDismiss = { accionAConfirmar = null },
                onConfirm = {
                    accionAConfirmar = null
                    onCambiarEstadoVenta(o, EstadoOrden.EN_CAMINO, "", "")
                }
            )

            is AccionOrdenConfirmable.CancelarPedidoVendedor -> AppleConfirmDialog(
                titulo = "¿Cancelar pedido ${o.codigoOrden}?",
                mensaje = "Cancelarás el pedido de ${o.nombreComprador.ifBlank { "este cliente" }}. Pasará al Historial con su fecha y hora y el stock volverá a tu tienda.",
                textoConfirmar = "Sí, cancelar",
                tono = ConfirmDialogTone.DANGER,
                motivos = MotivosEstandar.CANCELAR_PEDIDO_VENDEDOR,
                onDismiss = { accionAConfirmar = null },
                onConfirm = { motivo ->
                    accionAConfirmar = null
                    onCambiarEstadoVenta(
                        o,
                        EstadoOrden.CANCELADO,
                        motivo,
                        "Cancelado por emprendedor · Stock restaurado"
                    )
                }
            )

            is AccionOrdenConfirmable.ConfirmarRecepcionComprador -> AppleConfirmDialog(
                titulo = "¿Confirmar que ya recibiste el pedido?",
                mensaje = "El pedido ${o.codigoOrden} de ${o.nombreTienda.ifBlank { "la tienda" }} pasará al Historial como Entregado con su fecha y hora de entrega y se cerrará el chat de este pedido.",
                textoConfirmar = "Sí, ya lo recibí",
                tono = ConfirmDialogTone.SUCCESS,
                onDismiss = { accionAConfirmar = null },
                onConfirm = {
                    accionAConfirmar = null
                    onConfirmarRecepcion(o)
                }
            )

            is AccionOrdenConfirmable.CancelarPedidoComprador -> {
                val avisoExtra = if (o.estado == EstadoOrden.EN_CAMINO) {
                    "Ten en cuenta que el emprendedor ya marcó el pedido En Camino. "
                } else ""
                AppleConfirmDialog(
                    titulo = "¿Cancelar pedido ${o.codigoOrden}?",
                    mensaje = "${avisoExtra}El pedido pasará al Historial como Cancelado y el stock se devolverá a la tienda automáticamente.",
                    textoConfirmar = "Sí, cancelar",
                    tono = ConfirmDialogTone.DANGER,
                    motivos = MotivosEstandar.CANCELAR_PEDIDO_COMPRADOR,
                    onDismiss = { accionAConfirmar = null },
                    onConfirm = { motivo ->
                        accionAConfirmar = null
                        onCancelarOrdenCompra(o, motivo)
                    }
                )
            }
        }
    }

    if (ordenParaValidarPin != null) {
        val orden = ordenParaValidarPin!!
        ValidarPinEntregaDialog(
            orden = orden,
            onConfirmarPin = { pin ->
                ordenParaValidarPin = null
                onConfirmarEntregaConPin(orden, pin)
            },
            onDismiss = { ordenParaValidarPin = null }
        )
    }

    if (comprobanteVerUrl != null) {
        Dialog(onDismissRequest = { comprobanteVerUrl = null }) {
            Surface(shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Comprobante de pago", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    AsyncImage(
                        model = comprobanteVerUrl,
                        contentDescription = "Comprobante Yape/Plin",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Button(
                        onClick = { comprobanteVerUrl = null },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cerrar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CicloFilterPill(
    selected: Boolean,
    icon: ImageVector,
    titulo: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val press = rememberPressInteraction()
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        interactionSource = press,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.11f) else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent.copy(alpha = 0.36f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = modifier.pressScale(press)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = titulo,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$count",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PedidosSegmentedSwitch(
    tabActiva: PedidosSubTab,
    entregasActivas: Int,
    comprasActivas: Int,
    onSelect: (PedidosSubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentedTabButton(
                selected = tabActiva == PedidosSubTab.POR_ENTREGAR,
                icon = Icons.Default.LocalShipping,
                titulo = "Por Entregar",
                badgeCount = entregasActivas,
                onClick = { onSelect(PedidosSubTab.POR_ENTREGAR) },
                modifier = Modifier.weight(1f)
            )
            SegmentedTabButton(
                selected = tabActiva == PedidosSubTab.MIS_COMPRAS,
                icon = Icons.Default.LocalMall,
                titulo = "Mis Compras",
                badgeCount = comprasActivas,
                onClick = { onSelect(PedidosSubTab.MIS_COMPRAS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedTabButton(
    selected: Boolean,
    icon: ImageVector,
    titulo: String,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val press = rememberPressInteraction()
    Surface(
        onClick = onClick,
        interactionSource = press,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.pressScale(press)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = titulo,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (badgeCount > 0) {
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$badgeCount",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
