package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AvatarPreset
import com.example.model.SpeakerProfile
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.StoryRingOrange
import com.example.ui.theme.StoryRingPink
import com.example.ui.theme.StoryRingPurple
import java.io.File

/**
 * Renders a speaker avatar with optional 2.dp Instagram gradient story ring
 * and 1.5.dp black inner gap. Supports uploaded gallery images and
 * 4 built-in minimalist presets: eclipse, monolith, waveform, initial.
 */
@Composable
fun SpeakerAvatar(
    profile: SpeakerProfile,
    size: Dp,
    showStoryRing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val contentDesc = stringResource(R.string.cd_speaker_avatar)
    val ringPadding = if (showStoryRing) 3.5.dp else 0.dp // 2.dp ring + 1.5.dp gap

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showStoryRing) {
                    Modifier
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(StoryRingOrange, StoryRingPink, StoryRingPurple),
                            ),
                            shape = CircleShape,
                        )
                        .padding(2.dp)
                        .background(color = AmoledBlack, shape = CircleShape)
                        .padding(1.5.dp)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val imageFile = profile.avatarImagePath?.let { File(it) }?.takeIf { it.exists() }
        val innerSize = (size - ringPadding * 2).coerceAtLeast(16.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (imageFile != null) {
                AsyncImage(
                    model = imageFile,
                    contentDescription = contentDesc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PresetAvatarGraphic(
                    preset = profile.avatarPreset,
                    displayName = profile.displayName,
                    innerSize = innerSize,
                )
            }
        }
    }
}

@Composable
fun PresetAvatarGraphic(
    preset: AvatarPreset,
    displayName: String,
    innerSize: Dp,
    modifier: Modifier = Modifier,
) {
    when (preset) {
        AvatarPreset.ECLIPSE -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF202026), Color(0xFF0A0A0D)),
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF5F5F7), Color(0xFF6E6E73).copy(alpha = 0.25f)),
                        center = Offset(c.x - r * 0.16f, c.y - r * 0.16f),
                        radius = r * 0.65f,
                    ),
                    radius = r * 0.56f,
                    center = c,
                )
                drawCircle(
                    color = Color(0xFF0E0E12),
                    radius = r * 0.44f,
                    center = Offset(c.x + r * 0.17f, c.y - r * 0.08f),
                )
            }
        }

        AvatarPreset.MONOLITH -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF2E2E34), Color(0xFF101013)),
                    ),
                )
                val barW = size.width * 0.34f
                val barH = size.height * 0.58f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFF7D7D84)),
                    ),
                    topLeft = Offset((size.width - barW) / 2f, (size.height - barH) / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW * 0.22f, barW * 0.22f),
                )
            }
        }

        AvatarPreset.WAVEFORM -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                drawRect(color = Color(0xFF17171B))
                val heights = listOf(0.24f, 0.52f, 0.72f, 0.44f, 0.28f)
                val barW = size.width * 0.085f
                val gap = size.width * 0.06f
                val totalW = heights.size * barW + (heights.size - 1) * gap
                var x = (size.width - totalW) / 2f
                val cy = size.height / 2f
                heights.forEach { frac ->
                    val h = size.height * frac
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(x, cy - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                    x += barW + gap
                }
            }
        }

        AvatarPreset.INITIAL -> {
            val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF34343A), Color(0xFF18181C)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (innerSize.value * 0.42f).coerceIn(10f, 24f).sp,
                )
            }
        }
    }
}
