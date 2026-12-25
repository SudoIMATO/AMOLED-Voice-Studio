package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CanvasMode
import com.example.model.PillStylePreset
import com.example.model.StudioSettings
import com.example.model.TimerDisplay
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.StudioColorPicker
import com.example.ui.theme.EdgeColorSwatches
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StyleSheet(
    settings: StudioSettings,
    onCanvasModeChange: (CanvasMode) -> Unit,
    onEnterCleanMode: () -> Unit,
    onApplyPreset: (PillStylePreset) -> Unit,
    onPillWidthChange: (Float) -> Unit,
    onEdgeWidthChange: (Float) -> Unit,
    onEdgeColorChange: (Int) -> Unit,
    onFillColorChange: (Int) -> Unit,
    onAmoledTextBubblesChange: (Boolean) -> Unit,
    onTimerDisplayChange: (TimerDisplay) -> Unit,
    onWatchTutorial: () -> Unit,
    isCheckingUpdate: Boolean,
    onCheckForUpdates: () -> Unit,
    onDismiss: () -> Unit,
) {
    StudioModalSheet(
        title = stringResource(R.string.sheet_style_title),
        onDismiss = onDismiss,
    ) {
        // Canvas Mode switch
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetSectionLabel(stringResource(R.string.label_canvas_mode))
            StudioSegmentedRow(
                options = listOf(
                    CanvasMode.DM to stringResource(R.string.mode_dm),
                    CanvasMode.SOLO to stringResource(R.string.mode_solo),
                ),
                selected = settings.canvasMode,
                onSelect = onCanvasModeChange,
                modifier = Modifier.testTag("canvas_mode_toggle"),
            )
        }

        // Enter Clean Record Mode LiquidGlass button
        LiquidGlassPillButton(
            onClick = onEnterCleanMode,
            isActive = true,
            visualHeight = 46.dp,
            cornerRadius = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("enter_clean_mode_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FiberManualRecord,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.clean_mode_enter),
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Quick Style Presets
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetSectionLabel(stringResource(R.string.label_quick_presets))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PresetChipCard(
                    title = stringResource(R.string.preset_amoled_edge),
                    fillColor = Color(PillStylePreset.AMOLED_EDGE.fillArgb),
                    borderColor = Color(PillStylePreset.AMOLED_EDGE.edgeColorArgb),
                    borderWidth = 1f,
                    isSelected = settings.fillColorArgb == PillStylePreset.AMOLED_EDGE.fillArgb &&
                        settings.edgeWidthDp == 1f &&
                        settings.edgeColorArgb == PillStylePreset.AMOLED_EDGE.edgeColorArgb,
                    onClick = { onApplyPreset(PillStylePreset.AMOLED_EDGE) },
                    modifier = Modifier.weight(1f),
                )
                PresetChipCard(
                    title = stringResource(R.string.preset_floating_pure),
                    fillColor = Color(PillStylePreset.FLOATING_PURE.fillArgb),
                    borderColor = Color.Transparent,
                    borderWidth = 0f,
                    isSelected = settings.fillColorArgb == PillStylePreset.FLOATING_PURE.fillArgb &&
                        settings.edgeWidthDp == 0f,
                    onClick = { onApplyPreset(PillStylePreset.FLOATING_PURE) },
                    modifier = Modifier.weight(1f),
                )
                PresetChipCard(
                    title = stringResource(R.string.preset_ig_filled),
                    fillColor = Color(PillStylePreset.IG_FILLED.fillArgb),
                    borderColor = Color.Transparent,
                    borderWidth = 0f,
                    isSelected = settings.fillColorArgb == PillStylePreset.IG_FILLED.fillArgb &&
                        settings.edgeWidthDp == 0f,
                    onClick = { onApplyPreset(PillStylePreset.IG_FILLED) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Pill Width Slider (55% - 95%)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.label_pill_width),
                    color = TextPrimary,
                    fontSize = 13.sp,
                )
                Text(
                    text = "${(settings.pillWidthFraction * 100f).roundToInt()}%",
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }
            Slider(
                value = settings.pillWidthFraction,
                onValueChange = onPillWidthChange,
                valueRange = 0.55f..0.95f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = StudioBorder,
                ),
                modifier = Modifier.testTag("pill_width_slider"),
            )
        }

        // Outer Edge Width Slider (0 - 3.dp in 0.5.dp steps)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.label_edge_width),
                    color = TextPrimary,
                    fontSize = 13.sp,
                )
                Text(
                    text = String.format(Locale.US, "%.1f dp", settings.edgeWidthDp),
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }
            Slider(
                value = settings.edgeWidthDp,
                onValueChange = { raw ->
                    val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(0f, 3f)
                    onEdgeWidthChange(snapped)
                },
                valueRange = 0f..3f,
                steps = 5, // 0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = StudioBorder,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier.testTag("edge_width_slider"),
            )
        }

        // Edge Color picker + swatches + hex
        StudioColorPicker(
            label = stringResource(R.string.label_edge_color),
            selectedArgb = settings.edgeColorArgb,
            onColorSelected = onEdgeColorChange,
            swatches = EdgeColorSwatches,
        )

        // Interior Fill picker + hex
        StudioColorPicker(
            label = stringResource(R.string.label_interior_fill),
            selectedArgb = settings.fillColorArgb,
            onColorSelected = onFillColorChange,
        )

        // AMOLED Text Bubbles toggle
        StudioToggleRow(
            title = stringResource(R.string.label_amoled_text_bubbles),
            subtitle = stringResource(R.string.label_amoled_text_bubbles_desc),
            checked = settings.amoledTextBubbles,
            onCheckedChange = onAmoledTextBubblesChange,
            modifier = Modifier.testTag("amoled_text_bubbles_toggle"),
        )

        // Timer Display mode
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetSectionLabel(stringResource(R.string.label_timer_display))
            StudioSegmentedRow(
                options = listOf(
                    TimerDisplay.COUNTDOWN to stringResource(R.string.timer_countdown),
                    TimerDisplay.ELAPSED to stringResource(R.string.timer_elapsed),
                ),
                selected = settings.timerDisplay,
                onSelect = onTimerDisplayChange,
                modifier = Modifier.testTag("timer_display_toggle"),
            )
        }

        // Replay Tutorial button
        LiquidGlassPillButton(
            onClick = onWatchTutorial,
            visualHeight = 44.dp,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("watch_tutorial_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircleOutline,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_watch_tutorial),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Check for Updates button (opens GitHub Release / APK download in browser)
        LiquidGlassPillButton(
            onClick = onCheckForUpdates,
            enabled = !isCheckingUpdate,
            visualHeight = 44.dp,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("check_updates_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (isCheckingUpdate) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdateAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (isCheckingUpdate) R.string.update_checking else R.string.action_check_updates,
                    ),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Subtle studio credit
        Text(
            text = stringResource(R.string.made_by_imato_version),
            color = TextMuted.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.1.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun PresetChipCard(
    title: String,
    fillColor: Color,
    borderColor: Color,
    borderWidth: Float,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(StudioSurfaceElevated)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color.White else StudioBorder,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(18.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(fillColor)
                .then(
                    if (borderWidth > 0f) {
                        Modifier.border(borderWidth.dp, borderColor, RoundedCornerShape(7.dp))
                    } else {
                        Modifier.border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(7.dp))
                    },
                ),
        )
        Text(
            text = title,
            color = if (isSelected) TextPrimary else TextMuted,
            fontSize = 10.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
