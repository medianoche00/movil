package com.unp.emprendepiura.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/*
 * Archivo: SkeletonComponents.kt
 * Proposito: Componentes Skeleton con brillo animado estilo Apple para anticipar la estructura
 *            de cada pantalla mientras cargan los datos y reducir la percepcion de espera.
 */
@Composable
fun rememberShimmerBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val shimmerColors = listOf(
        base.copy(alpha = 0.72f),
        highlight.copy(alpha = 0.92f),
        base.copy(alpha = 0.72f)
    )

    val transition = rememberInfiniteTransition(label = "appleShimmer")
    val translate by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(x = translate - 260f, y = translate - 260f),
        end = Offset(x = translate + 260f, y = translate + 260f)
    )
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    brush: Brush = rememberShimmerBrush()
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun CategoriasChipsSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false,
        modifier = modifier
    ) {
        val widths = listOf(58.dp, 120.dp, 110.dp, 98.dp, 92.dp)
        items(widths.size) { index ->
            SkeletonBlock(
                modifier = Modifier
                    .width(widths[index])
                    .height(32.dp),
                shape = RoundedCornerShape(50),
                brush = brush
            )
        }
    }
}

@Composable
fun ExplorarCatalogSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(6) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        shape = RoundedCornerShape(14.dp),
                        brush = brush
                    )
                    Spacer(Modifier.height(10.dp))
                    SkeletonBlock(
                        modifier = Modifier
                            .width(74.dp)
                            .height(18.dp),
                        shape = RoundedCornerShape(6.dp),
                        brush = brush
                    )
                    Spacer(Modifier.height(8.dp))
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .height(13.dp),
                        shape = RoundedCornerShape(6.dp),
                        brush = brush
                    )
                    Spacer(Modifier.height(5.dp))
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(13.dp),
                        shape = RoundedCornerShape(6.dp),
                        brush = brush
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkeletonBlock(
                            modifier = Modifier
                                .width(86.dp)
                                .height(11.dp),
                            shape = RoundedCornerShape(5.dp),
                            brush = brush
                        )
                        SkeletonBlock(
                            modifier = Modifier
                                .width(44.dp)
                                .height(11.dp),
                            shape = RoundedCornerShape(5.dp),
                            brush = brush
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PedidosListSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(4) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkeletonBlock(
                            modifier = Modifier
                                .width(110.dp)
                                .height(22.dp),
                            shape = RoundedCornerShape(8.dp),
                            brush = brush
                        )
                        SkeletonBlock(
                            modifier = Modifier
                                .width(88.dp)
                                .height(22.dp),
                            shape = RoundedCornerShape(50),
                            brush = brush
                        )
                    }
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(16.dp),
                        shape = RoundedCornerShape(6.dp),
                        brush = brush
                    )
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(12.dp),
                        shape = RoundedCornerShape(6.dp),
                        brush = brush
                    )
                    // Stepper de 4 pasos simulado
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            SkeletonBlock(
                                modifier = Modifier.size(16.dp),
                                shape = CircleShape,
                                brush = brush
                            )
                            if (idx < 3) {
                                SkeletonBlock(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .padding(horizontal = 4.dp),
                                    shape = RoundedCornerShape(4.dp),
                                    brush = brush
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkeletonBlock(
                            modifier = Modifier
                                .width(82.dp)
                                .height(20.dp),
                            shape = RoundedCornerShape(6.dp),
                            brush = brush
                        )
                        SkeletonBlock(
                            modifier = Modifier
                                .width(122.dp)
                                .height(36.dp),
                            shape = RoundedCornerShape(12.dp),
                            brush = brush
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatsListSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(6) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBlock(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        brush = brush
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SkeletonBlock(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(14.dp),
                                shape = RoundedCornerShape(6.dp),
                                brush = brush
                            )
                            SkeletonBlock(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(11.dp),
                                shape = RoundedCornerShape(5.dp),
                                brush = brush
                            )
                        }
                        SkeletonBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .height(12.dp),
                            shape = RoundedCornerShape(6.dp),
                            brush = brush
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatRoomSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    val burbujas = listOf(
        false to 0.68f,
        true to 0.56f,
        false to 0.78f,
        true to 0.44f,
        false to 0.62f,
        true to 0.72f
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SkeletonBlock(
                modifier = Modifier
                    .width(110.dp)
                    .height(22.dp),
                shape = RoundedCornerShape(50),
                brush = brush
            )
        }
        burbujas.forEach { (esMia, ancho) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (esMia) Arrangement.End else Arrangement.Start
            ) {
                SkeletonBlock(
                    modifier = Modifier
                        .fillMaxWidth(ancho)
                        .height(52.dp),
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (esMia) 18.dp else 4.dp,
                        bottomEnd = if (esMia) 4.dp else 18.dp
                    ),
                    brush = brush
                )
            }
        }
    }
}

@Composable
fun AdminDashboardSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(2) {
                    SkeletonBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp),
                        shape = RoundedCornerShape(18.dp),
                        brush = brush
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(2) {
                    SkeletonBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp),
                        shape = RoundedCornerShape(18.dp),
                        brush = brush
                    )
                }
            }
        }
        items(4) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBlock(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        brush = brush
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SkeletonBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(14.dp),
                            shape = RoundedCornerShape(6.dp),
                            brush = brush
                        )
                        SkeletonBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(11.dp),
                            shape = RoundedCornerShape(6.dp),
                            brush = brush
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiTiendaSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(4) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBlock(
                        modifier = Modifier.size(68.dp),
                        shape = RoundedCornerShape(14.dp),
                        brush = brush
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SkeletonBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(14.dp),
                            shape = RoundedCornerShape(6.dp),
                            brush = brush
                        )
                        SkeletonBlock(
                            modifier = Modifier
                                .width(76.dp)
                                .height(15.dp),
                            shape = RoundedCornerShape(6.dp),
                            brush = brush
                        )
                        SkeletonBlock(
                            modifier = Modifier
                                .width(105.dp)
                                .height(11.dp),
                            shape = RoundedCornerShape(5.dp),
                            brush = brush
                        )
                    }
                }
            }
        }
    }
}
