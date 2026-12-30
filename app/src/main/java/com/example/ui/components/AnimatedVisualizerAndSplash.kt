package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AppleRose
import com.example.ui.theme.AppleRoseBright
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.delay

/**
 * Subtle animated 4-bar audio equalizer visualizer for active track rows and Mini Player.
 * Reads frame-synced rememberInfiniteTransition states directly inside the Canvas draw phase
 * so 60Hz bar animation runs on the render thread with zero recompositions.
 */
@Composable
fun AnimatedEqBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = LocalSonoraAccent.current.bright,
    barWidth: Dp = 3.dp,
    maxBarHeight: Dp = 16.dp,
    barCount: Int = 4
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eq_bars_visualizer")
    val phase1State = infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_1"
    )
    val phase2State = infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_2"
    )
    val phase3State = infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(510, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_3"
    )
    val phase4State = infiniteTransition.animateFloat(
        initialValue = 0.80f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(390, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_4"
    )

    val restingFactorState = animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.26f,
        animationSpec = SonoraMotionSpecs.floatSpring,
        label = "eq_resting_factor"
    )

    Canvas(
        modifier = modifier
            .size(width = (barWidth * barCount) + (2.5.dp * (barCount - 1)), height = maxBarHeight)
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val w = barWidth.toPx()
        val gap = if (barCount > 1) (size.width - w * barCount) / (barCount - 1) else 0f
        val corner = CornerRadius(w / 2f, w / 2f)
        val restingFactor = restingFactorState.value

        for (i in 0 until barCount) {
            val rawFrac = if (isPlaying) {
                when (i % 4) {
                    0 -> phase1State.value
                    1 -> phase2State.value
                    2 -> phase3State.value
                    else -> phase4State.value
                }
            } else {
                0.28f + (i % 2) * 0.14f
            }
            val h = size.height * (rawFrac * restingFactor).coerceIn(0.18f, 1f)
            val x = i * (w + gap)
            val y = size.height - h
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(w, h),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Sleek dark glassmorphism animated launch screen showing the Sonora app icon
 * and "By Dara" with a smooth GPU-accelerated 60fps spring/fade transition into the Library/Home.
 */
@Composable
fun SonoraGlassSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf(false) }
    var fadingOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        revealed = true
        delay(1050L)
        fadingOut = true
        delay(420L)
        onFinished()
    }

    val containerAlphaState = animateFloatAsState(
        targetValue = if (fadingOut) 0f else 1f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "splash_alpha"
    )
    val contentScaleState = animateFloatAsState(
        targetValue = when {
            fadingOut -> 1.06f
            revealed -> 1.0f
            else -> 0.88f
        },
        animationSpec = SonoraMotionSpecs.floatSpring,
        label = "splash_scale"
    )
    val contentAlphaState = animateFloatAsState(
        targetValue = if (revealed && !fadingOut) 1f else 0f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "splash_content_alpha"
    )

    val glowTransition = rememberInfiniteTransition(label = "splash_glow")
    val glowPulseState = glowTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_glow_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = containerAlphaState.value }
            .background(Color(0xFF060608))
            .testTag("glass_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle stealth obsidian-graphite ambient radial mist
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val cx = size.width * 0.5f
            val cy = size.height * 0.44f
            val radius = (size.minDimension * 0.62f * glowPulseState.value).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3A3A44).copy(alpha = 0.26f),
                        Color(0xFF16161C).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
        }

        Column(
            modifier = Modifier
                .graphicsLayer {
                    val s = contentScaleState.value
                    scaleX = s
                    scaleY = s
                    alpha = contentAlphaState.value
                }
                .padding(horizontal = 32.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF060608).copy(alpha = 0.92f),
                            Color(0xFF0A0A0D).copy(alpha = 0.96f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(32.dp))
                .padding(horizontal = 40.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Stealth dark monochrome metallic/glass rounded app icon frame
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = Color.Black.copy(alpha = 0.72f),
                        spotColor = Color.Black.copy(alpha = 0.92f)
                    )
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF2C2C30),
                                Color(0xFF141416)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_sonora_logo_glyph),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(72.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = Color(0xFFF2F2F7)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedEqBars(
                    isPlaying = true,
                    barColor = Color(0xFFF2F2F7),
                    barWidth = 2.5.dp,
                    maxBarHeight = 12.dp,
                    barCount = 3
                )
                Text(
                    text = stringResource(R.string.creator_credit),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}
