package com.mamm.mammapps.ui.extension

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.pow

fun Modifier.glow(
    enabled: Boolean = true,
    color: Color = Color.White,
    alpha: Float = 0.8f,
    cornerRadius: Dp = 10.dp,
    glowRadius: Dp = 24.dp,
    layers: Int = 25 // más capas = transición más suave
) = this.drawBehind {
    if (enabled && alpha > 0f) {
        val cornerRadiusPx = cornerRadius.toPx()
        val glowColor = color
        val glowRadiusPx = glowRadius.toPx()

        for (i in 1..layers) {
            // radio con un incremento progresivo no lineal (curva suave)
            val t = i / layers.toFloat()
            val radius = t * glowRadiusPx
            val decay = (1f - t).pow(2.8f) // curva de caída más suave
            val layerAlpha = alpha * decay * 0.8f // atenúa el centro un poco

            drawRoundRect(
                color = glowColor.copy(alpha = layerAlpha),
                topLeft = Offset(-radius, -radius),
                size = Size(size.width + radius * 2, size.height + radius * 2),
                cornerRadius = CornerRadius(cornerRadiusPx + radius)
            )
        }
    }
}

fun Modifier.onTap(onTap: () -> Unit): Modifier {
    return this.onKeyEvent { keyEvent ->
        if (keyEvent.key == Key.DirectionCenter && keyEvent.type == KeyEventType.KeyDown) {
            onTap()
            true
        } else {
            false
        }
    }
}

/** En TV: OK sobre un campo de solo lectura lo hace editable; al perder el foco se avisa con [onLeave]. */
fun Modifier.editOnOk(
    enabled: Boolean,
    editing: Boolean,
    onEdit: () -> Unit,
    onLeave: () -> Unit
): Modifier = if (!enabled) this else this
    .onFocusChanged { if (!it.isFocused) onLeave() }
    .onPreviewKeyEvent { event ->
        val isOk = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
        if (isOk && !editing && event.type == KeyEventType.KeyDown) {
            onEdit()
            true
        } else {
            false
        }
    }
