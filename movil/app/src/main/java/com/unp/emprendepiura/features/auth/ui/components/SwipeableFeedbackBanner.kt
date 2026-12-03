package com.unp.emprendepiura.features.auth.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.unp.emprendepiura.core.network.NetworkErrorMapper
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class BannerTipo {
    SIN_CONEXION,
    ERROR,
    EXITO
}

private data class BannerSnapshot(
    val tipo: BannerTipo,
    val titulo: String,
    val mensaje: String
)

/*
 * Archivo: SwipeableFeedbackBanner.kt
 * Proposito: Banner flotante deslizable estilo Apple para avisos de conexion, error y exito.
 *            Sanitiza automaticamente mensajes tecnicos y congela el ultimo estado al salir.
 */
@Composable
fun SwipeableFeedbackBanner(
    errorMessage: String?,
    successMessage: String?,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSnapshot = remember(errorMessage, successMessage) {
        when {
            !errorMessage.isNullOrBlank() -> {
                val limpio = NetworkErrorMapper.sanitizarMensajeParaUsuario(errorMessage)
                val esRed = NetworkErrorMapper.esMensajeDeConexion(limpio)
                BannerSnapshot(
                    tipo = if (esRed) BannerTipo.SIN_CONEXION else BannerTipo.ERROR,
                    titulo = if (esRed) "Sin conexión" else "Algo salió mal",
                    mensaje = limpio
                )
            }
            !successMessage.isNullOrBlank() -> BannerSnapshot(
                tipo = BannerTipo.EXITO,
                titulo = "Listo",
                mensaje = successMessage.trim()
            )
            else -> null
        }
    }

    var ultimoSnapshot by remember { mutableStateOf<BannerSnapshot?>(null) }
    if (activeSnapshot != null) {
        ultimoSnapshot = activeSnapshot
    }

    var dragX by remember(activeSnapshot) { mutableFloatStateOf(0f) }
    var dragY by remember(activeSnapshot) { mutableFloatStateOf(0f) }

    val animX by animateFloatAsState(
        targetValue = dragX,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "bannerDragX"
    )
    val animY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "bannerDragY"
    )

    LaunchedEffect(activeSnapshot) {
        if (activeSnapshot != null) {
            delay(4200)
            onClearMessages()
        }
    }

    val visible = activeSnapshot != null
    val fadeProgress = (1f - (abs(animX) / 320f) - (abs(animY.coerceAtMost(0f)) / 180f)).coerceIn(0.25f, 1f)

    AnimatedVisibility(
        visible = visible,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .zIndex(120f),
        enter = slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { -it } + fadeIn(tween(180)),
        exit = slideOutVertically(animationSpec = tween(220)) { -it } + fadeOut(tween(200))
    ) {
        val snap = ultimoSnapshot ?: return@AnimatedVisibility
        val containerColor = when (snap.tipo) {
            BannerTipo.SIN_CONEXION -> Color(0xFF1E293B)
            BannerTipo.ERROR -> Color(0xFFDC2626)
            BannerTipo.EXITO -> Color(0xFF15803D)
        }
        val iconBadgeBg = when (snap.tipo) {
            BannerTipo.SIN_CONEXION -> Color(0xFFF59E0B).copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.18f)
        }
        val iconTint = when (snap.tipo) {
            BannerTipo.SIN_CONEXION -> Color(0xFFFBBF24)
            else -> Color.White
        }
        val iconVector = when (snap.tipo) {
            BannerTipo.SIN_CONEXION -> Icons.Default.WifiOff
            BannerTipo.ERROR -> Icons.Default.ErrorOutline
            BannerTipo.EXITO -> Icons.Default.CheckCircle
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = containerColor,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animX.roundToInt(), animY.roundToInt()) }
                .alpha(fadeProgress)
                .pointerInput(snap) {
                    detectDragGestures(
                        onDragEnd = {
                            if (dragY < -40f || abs(dragX) > 75f) {
                                onClearMessages()
                            } else {
                                dragX = 0f
                                dragY = 0f
                            }
                        },
                        onDragCancel = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragX += dragAmount.x
                            dragY = (dragY + dragAmount.y).coerceAtMost(18f)
                        }
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snap.titulo,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = snap.mensaje,
                        fontSize = 12.5.sp,
                        lineHeight = 16.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Spacer(Modifier.width(8.dp))

                IconButton(
                    onClick = onClearMessages,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar notificación",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
