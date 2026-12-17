package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.IslamicOrnamentStyle
import com.example.data.model.OrnamentFrameStyle
import com.example.ui.theme.BackdropStyle
import com.example.ui.theme.LocalBackdropStyle
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.MasajidunPalette

@Composable
fun MasajidunBackdrop(
    backgroundImageUri: String,
    patternOpacity: Float,
    modifier: Modifier = Modifier,
    backdropStyle: BackdropStyle = LocalBackdropStyle.current,
    paletteOverride: MasajidunPalette? = null,
    animate: Boolean = backdropStyle.animationEnabled,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val palette = paletteOverride ?: LocalMasajidunPalette.current
    val shouldAnimateGlow = animate && backdropStyle.ambientGlowEnabled
    val shouldAnimateRotation = animate && (
        backdropStyle.ornamentStyle == IslamicOrnamentStyle.OCTAGRAM_CORNERS ||
            backdropStyle.ornamentStyle == IslamicOrnamentStyle.ARABESQUE_MANDALA
        )

    val glowPulse = if (shouldAnimateGlow) {
        val transition = rememberInfiniteTransition(label = "ambient_glow")
        val value by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(6000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_pulse"
        )
        value
    } else {
        1.0f
    }

    val ornamentRotation = if (shouldAnimateRotation) {
        val transition = rememberInfiniteTransition(label = "ornament_spin")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(90_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ornament_rotation"
        )
        value
    } else {
        0f
    }

    val clampedOpacity = patternOpacity.coerceIn(0f, 0.85f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        // 1. Base gradient or solid color matching mosque interior
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = buildBackdropBrush(
                    top = palette.backgroundTop,
                    bottom = palette.backgroundBottom,
                    style = backdropStyle.gradientStyle,
                    size = size
                )
            )
        }

        // 2. Optional custom uploaded mosque photo or bundled Masajid architectural photography
        val usingBundledMosquePhoto = backgroundImageUri.isBlank() && backdropStyle.showTexture
        if (backgroundImageUri.isNotBlank()) {
            AsyncImage(
                model = backgroundImageUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val dim = backdropStyle.imageDimAlpha.coerceIn(0.25f, 0.90f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.backgroundBottom.copy(alpha = (dim + 0.16f).coerceAtMost(0.92f)),
                            0.45f to palette.backgroundTop.copy(alpha = (dim * 0.68f).coerceAtLeast(0.18f)),
                            1.0f to palette.backgroundBottom.copy(alpha = (dim + 0.24f).coerceAtMost(0.94f))
                        )
                    )
            )
        } else if (usingBundledMosquePhoto) {
            val photoRes = if (palette.isDark) {
                R.drawable.img_masjid_twilight_1797473941601
            } else {
                R.drawable.img_masjid_dawn_1797473942101
            }
            Image(
                painter = painterResource(id = photoRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = androidx.compose.ui.BiasAlignment(0.52f, 0.88f),
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (palette.isDark) 0.94f else 0.96f)
            )
            // Orientation-aware scrim: on landscape TV darken the left clock sky while letting the
            // illuminated right dome shine; on portrait use balanced vertical shading with a bright
            // middle window so the golden dome glows evenly between the clock and prayer dock.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val isLandscape = size.width > size.height
                if (isLandscape) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to palette.backgroundTop.copy(alpha = if (palette.isDark) 0.70f else 0.44f),
                            0.46f to palette.backgroundTop.copy(alpha = if (palette.isDark) 0.36f else 0.20f),
                            1.0f to palette.backgroundTop.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                            startX = 0f,
                            endX = size.width
                        )
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to palette.backgroundBottom.copy(alpha = if (palette.isDark) 0.68f else 0.48f),
                            0.24f to palette.backgroundTop.copy(alpha = if (palette.isDark) 0.06f else 0.02f),
                            0.68f to palette.backgroundBottom.copy(alpha = if (palette.isDark) 0.14f else 0.06f),
                            1.0f to palette.backgroundBottom.copy(alpha = if (palette.isDark) 0.86f else 0.72f),
                            startY = 0f,
                            endY = size.height
                        )
                    )
                } else {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to palette.backgroundBottom.copy(alpha = if (palette.isDark) 0.78f else 0.56f),
                            0.28f to palette.backgroundTop.copy(alpha = if (palette.isDark) 0.34f else 0.24f),
                            0.48f to palette.backgroundTop.copy(alpha = if (palette.isDark) 0.12f else 0.06f),
                            0.72f to palette.backgroundBottom.copy(alpha = if (palette.isDark) 0.54f else 0.42f),
                            1.0f to palette.backgroundBottom.copy(alpha = if (palette.isDark) 0.88f else 0.78f),
                            startY = 0f,
                            endY = size.height
                        )
                    )
                }
            }
        }

        // 3. Subtle ambient dome glow + procedural Islamic geometric ornament
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (backdropStyle.ambientGlowEnabled) {
                val glowScale = if (usingBundledMosquePhoto) 0.45f else 1.0f
                val topLightCenter = Offset(size.width * 0.5f, size.height * 0.12f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.ornamentColor.copy(alpha = (if (palette.isDark) 0.11f else 0.06f) * glowScale),
                            Color.Transparent
                        ),
                        center = topLightCenter,
                        radius = size.maxDimension * 0.45f
                    ),
                    center = topLightCenter,
                    radius = size.maxDimension * 0.45f
                )

                val center = Offset(size.width * 0.36f, size.height * 0.48f)
                val radius = size.minDimension * 0.50f * glowPulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.ambientGlow.copy(alpha = palette.ambientGlow.alpha * glowScale),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    center = center,
                    radius = radius
                )
            }

            if (clampedOpacity > 0.005f) {
                // Whisper-subtle over photographic backdrop; crisp & rich on solid/vector interior presets
                val densityBoost = when {
                    usingBundledMosquePhoto -> if (palette.isDark) 0.28f else 0.22f
                    !palette.isDark -> 0.82f
                    !backdropStyle.showTexture -> 0.76f
                    else -> 0.46f
                }
                val ornamentAlpha = (clampedOpacity * densityBoost).coerceIn(0f, 0.68f)
                drawBackdropOrnament(
                    style = backdropStyle.ornamentStyle,
                    color = palette.ornamentColor.copy(alpha = ornamentAlpha),
                    accentColor = palette.primary.copy(alpha = ornamentAlpha),
                    scale = backdropStyle.ornamentScale.factor,
                    rotationDeg = ornamentRotation
                )
            }
        }

        content()
    }
}

@Composable
fun MihrabFrameBox(
    modifier: Modifier = Modifier,
    highlightGold: Boolean = false,
    frameStyle: OrnamentFrameStyle = LocalBackdropStyle.current.frameStyle,
    paletteOverride: MasajidunPalette? = null,
    cornerRadius: Dp = 26.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = paletteOverride ?: LocalMasajidunPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            if (highlightGold) palette.goldAccent.copy(alpha = 0.42f) else palette.borderSubtle,
            palette.borderSubtle,
            if (highlightGold) palette.primary.copy(alpha = 0.28f) else palette.borderSubtle
        )
    )
    val topAlpha = if (palette.isDark) 0.58f else 0.78f
    val bottomAlpha = if (palette.isDark) 0.72f else 0.88f

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.surfaceElevated.copy(alpha = topAlpha),
                        palette.surfaceCard.copy(alpha = bottomAlpha)
                    )
                )
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawMihrabFrameOrnament(
                frameStyle = frameStyle,
                ornamentColor = palette.ornamentColor,
                accentColor = palette.primary
            )
        }
        content()
    }
}

@Composable
fun MosqueLogoAvatar(
    logoUri: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.surfaceElevated)
            .border(
                width = 1.2.dp,
                color = palette.goldAccent.copy(alpha = 0.58f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (logoUri.isNotBlank()) {
            AsyncImage(
                model = logoUri,
                contentDescription = stringResource(R.string.cd_mosque_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_masajidun_icon_1797120743366),
                contentDescription = stringResource(R.string.cd_masajidun_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(CircleShape)
            )
        }
    }
}
