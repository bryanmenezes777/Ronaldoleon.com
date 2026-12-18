package com.bryan.ia

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Liquid Glass v2: corpo translúcido + brilho especular no canto + reflexo ciano embaixo
 * + borda de luz (rim light) + sombra suave quando "strong".
 */
fun Modifier.glass(shape: Shape = RoundedCornerShape(24.dp), strong: Boolean = false): Modifier {
    val k = if (strong) 1f else 0.7f
    var m: Modifier = this
    if (strong) {
        m = m.shadow(10.dp, shape, clip = false, ambientColor = Color(0x22000000), spotColor = Color(0x55000000))
    }
    return m.clip(shape)
        .drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            // corpo do vidro
            drawOutline(
                outline,
                Brush.verticalGradient(listOf(Color.White.copy(0.30f * k), Color.White.copy(0.06f * k), Color.White.copy(0.12f * k)))
            )
            // brilho especular (luz vindo de cima à esquerda)
            drawOutline(
                outline,
                Brush.radialGradient(
                    listOf(Color.White.copy(0.38f * k), Color.Transparent),
                    center = Offset(size.width * 0.18f, 0f), radius = size.maxDimension * 0.75f
                )
            )
            // reflexo colorido na base
            drawOutline(
                outline,
                Brush.radialGradient(
                    listOf(Color(0xFF00E5FF).copy(0.20f * k), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height), radius = size.maxDimension * 0.6f
                )
            )
            drawOutline(
                outline,
                Brush.radialGradient(
                    listOf(Color(0xFFFF4081).copy(0.12f * k), Color.Transparent),
                    center = Offset(0f, size.height), radius = size.maxDimension * 0.5f
                )
            )
        }
        .border(
            1.dp,
            Brush.linearGradient(listOf(Color.White.copy(0.8f), Color.White.copy(0.06f), Color.White.copy(0.4f))),
            shape
        )
}

@Composable
fun LiquidBackground(content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(1f, 0f, infiniteRepeatable(tween(19000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by t.animateFloat(0f, 1f, infiniteRepeatable(tween(23000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "c")
    Box(Modifier.fillMaxSize().background(Color(0xFF070816))) {
        Canvas(Modifier.fillMaxSize()) {
            fun blob(col: Color, cx: Float, cy: Float, r: Float, alpha: Float = 0.55f) {
                drawCircle(
                    Brush.radialGradient(listOf(col.copy(alpha = alpha), Color.Transparent), center = Offset(cx, cy), radius = r),
                    radius = r, center = Offset(cx, cy)
                )
            }
            blob(Color(0xFF7C4DFF), size.width * (0.1f + 0.7f * a), size.height * (0.12f + 0.2f * b), size.width * 0.9f)
            blob(Color(0xFF00E5FF), size.width * (0.9f - 0.6f * a), size.height * (0.55f + 0.2f * a), size.width * 0.8f)
            blob(Color(0xFFFF4081), size.width * (0.2f + 0.5f * b), size.height * (0.9f - 0.25f * b), size.width * 0.85f)
            blob(Color(0xFF69F0AE), size.width * (0.8f - 0.5f * c), size.height * (0.3f + 0.3f * c), size.width * 0.55f, 0.28f)
        }
        content()
    }
}

@Composable
fun LiquidBar(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val sel by rememberUpdatedState(selected)
    BoxWithConstraints(
        Modifier.padding(horizontal = 10.dp, vertical = 8.dp).fillMaxWidth().height(64.dp)
            .glass(RoundedCornerShape(32.dp), strong = true)
            .pointerInput(items.size) {
                detectHorizontalDragGestures { change, _ ->
                    val idx = (change.position.x / (size.width.toFloat() / items.size)).toInt().coerceIn(0, items.size - 1)
                    if (idx != sel) onSelect(idx)
                }
            }
    ) {
        val w = maxWidth / items.size
        val target = w * selected
        val x by animateDpAsState(target, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), label = "pill")
        // a "gota" estica enquanto viaja, igual líquido
        val stretch by animateFloatAsState(if (x != target) 1.22f else 1f, spring(0.5f, Spring.StiffnessMedium), label = "stretch")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().padding(5.dp)
                .graphicsLayer { scaleX = stretch; scaleY = 1f + (1f - stretch) * 0.5f }
                .glass(RoundedCornerShape(27.dp), strong = true)
        )
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, e ->
                val s by animateFloatAsState(if (i == selected) 1.3f else 1f, spring(0.4f, Spring.StiffnessMedium), label = "s")
                val al by animateFloatAsState(if (i == selected) 1f else 0.6f, label = "al")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null
                    ) { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) { Text(e, fontSize = 21.sp, modifier = Modifier.scale(s).graphicsLayer { alpha = al }) }
            }
        }
    }
}

@Composable
fun GlassButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.90f else 1f, spring(0.45f), label = "btn")
    Box(
        modifier.scale(sc).glass(RoundedCornerShape(20.dp), strong = !pressed)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun GlassField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, single: Boolean = false) {
    TextField(
        value = value, onValueChange = onChange, singleLine = single,
        placeholder = { Text(hint, color = Color.White.copy(0.5f)) },
        modifier = modifier.glass(RoundedCornerShape(20.dp)),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Color.White
        )
    )
}
