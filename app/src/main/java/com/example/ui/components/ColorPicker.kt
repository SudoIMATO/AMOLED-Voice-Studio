package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.colorToHex
import com.example.model.parseHexColor
import com.example.model.toOpaqueArgb
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

/**
 * Compact HSV spectrum color picker + hex input + optional quick swatches
 * crafted for AMOLED dark modal sheets.
 */
@Composable
fun StudioColorPicker(
    label: String,
    selectedArgb: Int,
    onColorSelected: (Int) -> Unit,
    swatches: List<Color> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val hsv = remember { FloatArray(3) }
    var hue by remember { mutableFloatStateOf(0f) }
    var sat by remember { mutableFloatStateOf(0f) }
    var value by remember { mutableFloatStateOf(0f) }
    var hexText by remember(selectedArgb) { mutableStateOf(colorToHex(selectedArgb)) }
    var showSpectrum by remember { mutableStateOf(false) }

    LaunchedEffect(selectedArgb) {
        android.graphics.Color.colorToHSV(selectedArgb, hsv)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        hexText = colorToHex(selectedArgb)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 13.sp,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Tappable preview circle opens spectrum picker
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable { showSpectrum = !showSpectrum },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(selectedArgb))
                            .border(
                                width = if (showSpectrum) 1.5.dp else 1.dp,
                                color = if (showSpectrum) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape,
                            ),
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Hex input box
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioSurfaceElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            val filtered = raw.uppercase().take(7)
                            hexText = filtered
                            parseHexColor(filtered)?.let { onColorSelected(it) }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        ),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (swatches.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                swatches.forEach { swatch ->
                    val swatchArgb = swatch.toOpaqueArgb()
                    val isSelected = (swatchArgb and 0x00FFFFFF) == (selectedArgb and 0x00FFFFFF)
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { onColorSelected(swatchArgb) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }

        if (showSpectrum) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                // Saturation / Value 2D pad
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pointerInput(hue) {
                            detectTapGestures { offset ->
                                sat = (offset.x / size.width).coerceIn(0f, 1f)
                                value = (1f - offset.y / size.height).coerceIn(0f, 1f)
                                onColorSelected(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
                            }
                        }
                        .pointerInput(hue) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                value = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                                onColorSelected(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
                            }
                        },
                ) {
                    val baseColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                    drawRect(brush = Brush.horizontalGradient(listOf(Color.White, baseColor)))
                    drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawCircle(
                        color = Color.White,
                        radius = 8.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Hue slider bar
                val hueColors = remember {
                    listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red,
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .pointerInput(sat, value) {
                            detectTapGestures { offset ->
                                hue = ((offset.x / size.width) * 360f).coerceIn(0f, 360f)
                                onColorSelected(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
                            }
                        }
                        .pointerInput(sat, value) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                                onColorSelected(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
                            }
                        },
                ) {
                    drawRect(brush = Brush.horizontalGradient(hueColors))
                    val hx = (hue / 360f) * size.width
                    drawCircle(
                        color = Color.White,
                        radius = 9.dp.toPx(),
                        center = Offset(hx, size.height / 2f),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap preview circle to collapse",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
