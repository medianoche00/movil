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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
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
import androidx.compose.ui.text.style.TextAlign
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
import com.unp.emprendepiura.core.ui.PedidosListSkeleton
import com.unp.emprendepiura.core.util.CodigoEntregaUtil
import com.unp.emprendepiura.core.util.FechaHoraUtil
import com.unp.emprendepiura.core.util.PiuraConstants
import com.unp.emprendepiura.domain.model.EstadoOrden
import com.unp.emprendepiura.domain.model.Orden
import com.unp.emprendepiura.features.checkout.components.OrdenCompraCard
import com.unp.emprendepiura.features.checkout.components.OrdenVentaCard
import com.unp.emprendepiura.features.checkout.components.PedidoDetallesModal
import com.unp.emprendepiura.features.checkout.components.PedidosCalendarFilterModal
import com.unp.emprendepiura.features.checkout.components.PedidosFiltroFecha
import com.unp.emprendepiura.features.checkout.components.ValidarPinEntregaDialog
import com.unp.emprendepiura.features.checkout.components.describirFiltroFecha
import com.unp.emprendepiura.features.checkout.components.etiquetaCortaRango
import com.unp.emprendepiura.features.checkout.components.ordenCoincideConFiltroFecha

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
    var filtroFecha by remember { mutableStateOf<PedidosFiltroFecha>(PedidosFiltroFecha.Todos) }
    var mostrarCalendario by remember { mutableStateOf(false) }

    // Todos los pedidos arrancan contraidos por defecto (Actuales e Historial)
    var expandedOrderIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var ordenDetalleModal by remember { mutableStateOf<Pair<Orden, Boolean>?>(null) }
    var accionAConfirmar by remember { mutableStateOf<AccionOrdenConfirmable?>(null) }
    var ordenParaValidarPin by remember { mutableStateOf<Orden?>(null) }
    var comprobanteVerUrl by remember { mutableStateOf<String?>(null) }

    val tabEfectiva = if (tieneTiendaAprobada) subTabActual else PedidosSubTab.MIS_COMPRAS

    val entregasActivasCount = remember(ordenesVenta) { ordenesVenta.count { !it.estaFinalizada } }
    val comprasActivasCount = remember(ordenesCompra) { ordenesCompra.count { !it.estaFinalizada } }

    val listaBase = if (tabEfectiva == PedidosSubTab.POR_ENTREGAR) ordenesVenta else ordenesCompra
    val hoy = remember { FechaHoraUtil.hoyPeru() }

    val diasConPedidos = remember(listaBase) {
        listaBase.mapNotNull { FechaHoraUtil.aFechaLocal(it.creadoEn) }.toSet()
    }

    val listaFiltradaPorFecha = remember(listaBase, filtroFecha, hoy) {
        listaBase.filter { ordenCoincideConFiltroFecha(it, filtroFecha, hoy) }
    }
    val listaActuales = remember(listaFiltradaPorFecha) { listaFiltradaPorFecha.filterNot { it.estaFinalizada } }
    val listaHistorial = remember(listaFiltradaPorFecha) { listaFiltradaPorFecha.filter { it.estaFinalizada } }

    val calendarioActivo = filtroFecha is PedidosFiltroFecha.RangoCalendario

    fun copiarPin(pin: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val formateado = CodigoEntregaUtil.formatearPin6(pin)
        clipboard.setPrimaryClip(ClipData.newPlainText("PIN de Entrega", pin))
        Toast.makeText(context, "PIN dinámico $formateado copiado", Toast.LENGTH_SHORT).show()
    }

    fun toggleOrderExpanded(orderId: String) {
        expandedOrderIds = if (orderId in expandedOrderIds) {
            expandedOrderIds - orderId
        } else {
            expandedOrderIds + orderId
        }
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
                // Acceso directo al calendario justo a la izquierda de Refrescar
                val calPress = rememberPressInteraction()
                Surface(
                    onClick = { mostrarCalendario = true },
                    interactionSource = calPress,
                    shape = RoundedCornerShape(12.dp),
                    color = if (calendarioActivo) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .pressScale(calPress)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Filtrar por calendario",
                            tint = if (calendarioActivo) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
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

            // Nivel 3: Chips rapidos de fecha (sin boton duplicado de Calendario)
            val chipsRapidos = listOf(
                PedidosFiltroFecha.Todos to "Todos",
                PedidosFiltroFecha.Hoy to "Hoy",
                PedidosFiltroFecha.Ayer to "Ayer",
                PedidosFiltroFecha.EstaSemana to "Esta semana",
                PedidosFiltroFecha.Anteriores to "Anteriores"
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(chipsRapidos, key = { it.second }) { (filtro, etiqueta) ->
                    val selected = filtroFecha == filtro
                    val chipPress = rememberPressInteraction()
                    Surface(
                        onClick = { filtroFecha = filtro },
                        interactionSource = chipPress,
                        shape = RoundedCornerShape(50),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            }
                        ),
                        modifier = Modifier.pressScale(chipPress)
                    ) {
                        Text(
                            text = etiqueta,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = Triple(tabEfectiva, filtroCiclo, filtroFecha),
            transitionSpec = {
                fadeIn(tween(210, easing = AppleNavigationEasing)) togetherWith fadeOut(tween(140))
            },
            modifier = Modifier.weight(1f),
            label = "pedidosDualCycleAndDate"
        ) { (tab, ciclo, fechaActiva) ->
            val itemsMostrados = if (ciclo == PedidosFiltroCiclo.ACTUALES) listaActuales else listaHistorial
            val hayAlgunoExpandido = itemsMostrados.any { it.id in expandedOrderIds }

            when {
                loading && listaBase.isEmpty() -> {
                    PedidosListSkeleton()
                }

                itemsMostrados.isEmpty() -> {
                    if (fechaActiva != PedidosFiltroFecha.Todos) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyDateFilterCard(
                                ciclo = ciclo,
                                filtroFecha = fechaActiva,
                                hoy = hoy,
                                onElegirOtraFecha = { mostrarCalendario = true },
                                onQuitarFiltro = { filtroFecha = PedidosFiltroFecha.Todos }
                            )
                        }
                    } else {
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
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Barra ligera: conteo + pill de rango activo (si aplica) + Expandir/Contraer todo
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (itemsMostrados.size == 1) "1 pedido" else "${itemsMostrados.size} pedidos",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (fechaActiva is PedidosFiltroFecha.RangoCalendario) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 9.dp, end = 5.dp, top = 3.dp, bottom = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = etiquetaCortaRango(fechaActiva.inicio, fechaActiva.fin),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                                                    .clickable { filtroFecha = PedidosFiltroFecha.Todos },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Quitar fecha",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val toggleAllPress = rememberPressInteraction()
                            Surface(
                                onClick = {
                                    val idsVisibles = itemsMostrados.map { it.id }.toSet()
                                    expandedOrderIds = if (hayAlgunoExpandido) {
                                        expandedOrderIds - idsVisibles
                                    } else {
                                        expandedOrderIds + idsVisibles
                                    }
                                },
                                interactionSource = toggleAllPress,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                modifier = Modifier.pressScale(toggleAllPress)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hayAlgunoExpandido) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (hayAlgunoExpandido) "Contraer todo" else "Expandir todo",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (tab == PedidosSubTab.POR_ENTREGAR) {
                                items(itemsMostrados, key = { it.id }) { orden ->
                                    OrdenVentaCard(
                                        orden = orden,
                                        expandida = orden.id in expandedOrderIds,
                                        onToggleExpandida = { toggleOrderExpanded(orden.id) },
                                        onAbrirDetalles = { ordenDetalleModal = orden to true },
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
                                            fadeInSpec = tween(220),
                                            placementSpec = applePushSpring()
                                        )
                                    )
                                }
                            } else {
                                items(itemsMostrados, key = { it.id }) { orden ->
                                    OrdenCompraCard(
                                        orden = orden,
                                        expandida = orden.id in expandedOrderIds,
                                        onToggleExpandida = { toggleOrderExpanded(orden.id) },
                                        onAbrirDetalles = { ordenDetalleModal = orden to false },
                                        onCopiarPin = ::copiarPin,
                                        onChatear = { onChatearCompra(orden) },
                                        onSolicitarConfirmarRecepcion = {
                                            accionAConfirmar = AccionOrdenConfirmable.ConfirmarRecepcionComprador(orden)
                                        },
                                        onSolicitarCancelar = {
                                            accionAConfirmar = AccionOrdenConfirmable.CancelarPedidoComprador(orden)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(220),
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
    }

    // Modal de calendario (inicio/fin en 2 pasos, Limpiar sin cerrar, boton "Aplicar filtro")
    if (mostrarCalendario) {
        PedidosCalendarFilterModal(
            filtroActual = filtroFecha,
            diasConPedidos = diasConPedidos,
            onDismiss = { mostrarCalendario = false },
            onAplicarFiltro = { nuevoFiltro ->
                filtroFecha = nuevoFiltro
                mostrarCalendario = false
            }
        )
    }

    // Modal independiente "Detalles del pedido"
    ordenDetalleModal?.let { (orden, esVendedor) ->
        PedidoDetallesModal(
            orden = orden,
            esVendedor = esVendedor,
            onDismiss = { ordenDetalleModal = null },
            onVerComprobante = { url -> comprobanteVerUrl = url },
            onAbrirChat = if (!orden.estaFinalizada) {
                {
                    if (esVendedor) onChatearVenta(orden) else onChatearCompra(orden)
                }
            } else null
        )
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
private fun EmptyDateFilterCard(
    ciclo: PedidosFiltroCiclo,
    filtroFecha: PedidosFiltroFecha,
    hoy: java.time.LocalDate,
    onElegirOtraFecha: () -> Unit,
    onQuitarFiltro: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "No hay pedidos en esta fecha",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.5.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "No encontramos pedidos en ${if (ciclo == PedidosFiltroCiclo.ACTUALES) "Actuales" else "Historial"} para ${describirFiltroFecha(filtroFecha, hoy)}.",
                fontSize = 13.sp,
                lineHeight = 18.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val otherPress = rememberPressInteraction()
                OutlinedButton(
                    onClick = onElegirOtraFecha,
                    interactionSource = otherPress,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .pressScale(otherPress)
                ) {
                    Text("Otra fecha", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                val clearPress = rememberPressInteraction()
                Button(
                    onClick = onQuitarFiltro,
                    interactionSource = clearPress,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .pressScale(clearPress)
                ) {
                    Text("Quitar filtro", fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
