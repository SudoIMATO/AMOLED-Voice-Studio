package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Reusable iPhone Liquid Glass surface used exclusively on controls,
 * toolbar icon buttons, dock icons, and floating action pills.
 * NEVER apply this to the main #000000 canvas or inside Voice Note Pills.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    cornerRadiusDp: Dp = 20.dp,
    isCircle: Boolean = false,
    isActive: Boolean = false,
    pressed: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "liquid_glass_scale",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.14f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "liquid_glass_glow",
    )

    val fillColor = if (isActive) {
        Color.White.copy(alpha = 0.18f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }

    val topLeftRim = if (isActive) 0.72f else 0.58f
    val midRim1 = if (isActive) 0.30f else 0.20f
    val midRim2 = if (isActive) 0.10f else 0.05f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawWithContent {
                val w = size.width
                val h = size.height
                val strokePx = 1.dp.toPx()
                val halfStroke = strokePx / 2f
                val cr = if (isCircle) minOf(w, h) / 2f else cornerRadiusDp.toPx()

                // Base dark frosted fill
                drawRoundRect(
                    color = fillColor,
                    cornerRadius = CornerRadius(cr, cr),
                )

                // Soft white press glow
                if (glowAlpha > 0.001f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = glowAlpha),
                                Color.Transparent,
                            ),
                            center = Offset(w / 2f, h / 2f),
                            radius = maxOf(w, h) * 0.75f,
                        ),
                        cornerRadius = CornerRadius(cr, cr),
                    )
                }

                // Faint inner top glass sheen
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isActive) 0.22f else 0.16f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = h * 0.52f,
                    ),
                    cornerRadius = CornerRadius(cr, cr),
                )

                // Diagonal 1.dp specular rim gradient
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White.copy(alpha = topLeftRim),
                            0.32f to Color.White.copy(alpha = midRim1),
                            0.62f to Color.White.copy(alpha = midRim2),
                            1.00f to Color.Black.copy(alpha = 0.55f),
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h),
                    ),
                    topLeft = Offset(halfStroke, halfStroke),
                    size = Size((w - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(
                        (cr - halfStroke).coerceAtLeast(0f),
                        (cr - halfStroke).coerceAtLeast(0f),
                    ),
                    style = Stroke(width = strokePx),
                )

                drawContent()
            },
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Circular Liquid Glass icon button preserving a 48.dp minimum touch target
 * while rendering the crisp visual glass circle at [visualSize] (e.g. 32.dp, 34.dp, 40.dp).
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    visualSize: Dp = 34.dp,
    isActive: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .size(visualSize)
                .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
            shape = CircleShape,
            isCircle = true,
            isActive = isActive,
            pressed = pressed && enabled,
            content = content,
        )
    }
}

/**
 * Pill-shaped Liquid Glass action button with 48.dp minimum touch height.
 */
@Composable
fun LiquidGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualHeight: Dp = 40.dp,
    cornerRadius: Dp = 20.dp,
    horizontalPadding: Dp = 18.dp,
    isActive: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .defaultMinSize(minHeight = visualHeight)
                .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
            shape = RoundedCornerShape(cornerRadius),
            cornerRadiusDp = cornerRadius,
            isActive = isActive,
            pressed = pressed && enabled,
        ) {
            Box(
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 8.dp),
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
    }
}
