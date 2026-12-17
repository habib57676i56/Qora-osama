package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalUserSettings
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    accentBorder: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val settings = LocalUserSettings.current
    val shape = RoundedCornerShape(cornerRadius)
    val glassAlpha = settings.glassTransparency.coerceIn(0.45f, 0.98f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = glassAlpha)
    val borderColor = if (accentBorder) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                spotColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
            ),
            shape = shape,
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                spotColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
            ),
            shape = shape,
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun IslamicGeometricBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val settings = LocalUserSettings.current
    val bgColor = MaterialTheme.colorScheme.background
    val goldColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f)
    val emeraldGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        bgColor,
                        MaterialTheme.colorScheme.surface,
                        bgColor
                    )
                )
            )
    ) {
        if (settings.showIslamicPatterns) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(emeraldGlow, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.7f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.7f
                )
                val step = 180f
                var y = 0f
                while (y < size.height + step) {
                    var x = 0f
                    while (x < size.width + step) {
                        drawEightPointStar(
                            center = Offset(x, y),
                            outerRadius = 42f,
                            innerRadius = 18f,
                            color = goldColor
                        )
                        x += step
                    }
                    y += step
                }
            }
        }
        content()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEightPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val points = 16
    for (i in 0 until points) {
        val angle = (i * Math.PI / 8.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val px = center.x + (r * cos(angle)).toFloat()
        val py = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = 1.2f))
}
