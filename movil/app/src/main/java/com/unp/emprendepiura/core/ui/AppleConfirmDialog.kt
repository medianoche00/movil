package com.unp.emprendepiura.core.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.unp.emprendepiura.core.theme.AppleNavigationEasing
import com.unp.emprendepiura.core.theme.pressScale
import com.unp.emprendepiura.core.theme.rememberPressInteraction

/*
 * Archivo: AppleConfirmDialog.kt
 * Proposito: Modal uniforme estilo Apple para confirmaciones, rechazos y cancelaciones
 *            en toda la app, con combobox desplegable de motivos y opcion "Otro" libre.
 */
enum class ConfirmDialogTone {
    PRIMARY,
    TEAL,
    SUCCESS,
    DANGER
}

object MotivosEstandar {
    const val OPCION_OTRO = "Otro"

    val RECHAZAR_PEDIDO_VENDEDOR = listOf(
        "Sin stock disponible",
        "Fuera de zona de entrega",
        "Horario de entrega no disponible",
        "Pago o comprobante no verificado",
        "Dirección o punto de encuentro poco claro",
        "Tienda cerrada temporalmente",
        OPCION_OTRO
    )

    val CANCELAR_PEDIDO_VENDEDOR = listOf(
        "Imprevisto en el camino o entrega",
        "El comprador no responde",
        "Producto dañado o sin stock",
        "Acuerdo mutuo por chat",
        "Retraso importante en la preparación",
        "Error en el pedido o dirección",
        OPCION_OTRO
    )

    val CANCELAR_PEDIDO_COMPRADOR = listOf(
        "Cambio de planes u horario",
        "Error en el producto o cantidad",
        "Error en la dirección o punto de entrega",
        "Tiempo de espera mayor al esperado",
        "Coordinado con el emprendedor por chat",
        "Encontré otra opción",
        OPCION_OTRO
    )

    val CANCELAR_SOLICITUD_TIENDA = listOf(
        "Quiero corregir los datos enviados",
        "Cambiaré el nombre o categoría de la tienda",
        "Aún no estoy listo para vender",
        "Me equivoqué al enviar la solicitud",
        OPCION_OTRO
    )

    val RECHAZAR_TIENDA_ADMIN = listOf(
        "Información del emprendimiento incompleta",
        "Datos de contacto o Yape/Plin inválidos",
        "Categoría o productos no permitidos",
        "Emprendimiento duplicado",
        "Fuera de cobertura Piura / UNP",
        OPCION_OTRO
    )
}

@Composable
fun AppleConfirmDialog(
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    textoCancelar: String = "No, volver",
    tono: ConfirmDialogTone = ConfirmDialogTone.PRIMARY,
    icono: ImageVector? = null,
    motivos: List<String>? = null,
    onDismiss: () -> Unit,
    onConfirm: (motivoSeleccionado: String) -> Unit
) {
    val accentColor = when (tono) {
        ConfirmDialogTone.PRIMARY -> Color(0xFF2563EB)
        ConfirmDialogTone.TEAL -> Color(0xFF0D9488)
        ConfirmDialogTone.SUCCESS -> Color(0xFF15803D)
        ConfirmDialogTone.DANGER -> Color(0xFFDC2626)
    }
    val iconToUse = icono ?: when (tono) {
        ConfirmDialogTone.PRIMARY -> Icons.Default.Shield
        ConfirmDialogTone.TEAL -> Icons.Default.LocalShipping
        ConfirmDialogTone.SUCCESS -> Icons.Default.CheckCircle
        ConfirmDialogTone.DANGER -> Icons.Default.WarningAmber
    }

    val listaMotivos = remember(motivos) {
        if (motivos.isNullOrEmpty()) emptyList()
        else if (motivos.contains(MotivosEstandar.OPCION_OTRO)) motivos
        else motivos + MotivosEstandar.OPCION_OTRO
    }

    var motivoElegido by remember(listaMotivos) { mutableStateOf(listaMotivos.firstOrNull().orEmpty()) }
    var textoOtro by remember { mutableStateOf("") }
    var comboAbierto by remember { mutableStateOf(false) }

    val chevRotation by animateFloatAsState(
        targetValue = if (comboAbierto) 180f else 0f,
        animationSpec = tween(200, easing = AppleNavigationEasing),
        label = "comboChevron"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accentColor.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconToUse,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = titulo,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = mensaje,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (listaMotivos.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "MOTIVO (OPCIONAL)",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp)
                        )

                        // Selector combobox uniforme estilo Apple
                        Surface(
                            onClick = { comboAbierto = !comboAbierto },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (comboAbierto) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = motivoElegido,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Desplegar motivos",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(chevRotation)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = comboAbierto,
                            enter = expandVertically(tween(200, easing = AppleNavigationEasing)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(170)) + fadeOut(tween(140))
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    listaMotivos.forEachIndexed { index, opcion ->
                                        val activa = opcion == motivoElegido
                                        if (index > 0) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (activa) accentColor.copy(alpha = 0.11f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    motivoElegido = opcion
                                                    comboAbierto = false
                                                }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = opcion,
                                                fontSize = 13.sp,
                                                fontWeight = if (activa) FontWeight.Bold else FontWeight.Medium,
                                                color = if (activa) accentColor else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (activa) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = accentColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = motivoElegido == MotivosEstandar.OPCION_OTRO,
                            enter = expandVertically(tween(200, easing = AppleNavigationEasing)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            OutlinedTextField(
                                value = textoOtro,
                                onValueChange = { if (it.length <= 120) textoOtro = it },
                                placeholder = { Text("Escribe brevemente el motivo...", fontSize = 13.sp) },
                                singleLine = false,
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentColor,
                                    unfocusedBorderColor = accentColor.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cancelPress = rememberPressInteraction()
                    OutlinedButton(
                        onClick = onDismiss,
                        interactionSource = cancelPress,
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .pressScale(cancelPress)
                    ) {
                        Text(
                            text = textoCancelar,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val okPress = rememberPressInteraction()
                    Button(
                        onClick = {
                            val resuelto = when {
                                listaMotivos.isEmpty() -> ""
                                motivoElegido == MotivosEstandar.OPCION_OTRO ->
                                    textoOtro.trim().ifBlank { "Otro motivo" }
                                else -> motivoElegido
                            }
                            onConfirm(resuelto)
                        },
                        interactionSource = okPress,
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .pressScale(okPress)
                    ) {
                        Text(
                            text = textoConfirmar,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
