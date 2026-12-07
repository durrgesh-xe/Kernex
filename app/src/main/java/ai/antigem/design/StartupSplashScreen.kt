package ai.antigem.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val SPLASH_APP_NAME = "Kernex"

/**
 * Viaura-style launch animation shown right after Kernex opens from the home screen.
 * Displays the background-removed twin-sparkle icon (no square launcher backing) gliding in with a
 * soft spring tilt, an aurora glow bloom behind it, a single light streak sweep, letter-by-letter
 * rising gradient title, and a tapered accent underline. Touching anywhere skips it immediately.
 */
@Composable
fun AppLaunchSplash(
    isDark: Boolean,
    onBlurBackground: (Boolean) -> Unit = {},
    onFinished: () -> Unit
) {
    var visible by remember { mutableStateOf(true) }
    var skipRequested by remember { mutableStateOf(false) }

    val logoScale = remember { Animatable(0.55f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoTilt = remember { Animatable(-9f) }
    val bloom = remember { Animatable(0f) }
    val streak = remember { Animatable(0f) }
    val underline = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        onBlurBackground(true)
        coroutineScope {
            val intro = launch {
                launch { bloom.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
                launch { logoAlpha.animateTo(1f, tween(380, easing = LinearEasing)) }
                launch { logoTilt.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessVeryLow)) }
                launch {
                    delay(560)
                    streak.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(1000)
                    underline.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                }
                logoScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
                )
                delay(1700)
            }
            val watcher = launch {
                snapshotFlow { skipRequested }.first { it }
                intro.cancel()
            }
            intro.join()
            watcher.cancel()
        }
        visible = false
        onBlurBackground(false)
        delay(if (skipRequested) 280 else 440)
        onFinished()
    }

    val transition = rememberInfiniteTransition(label = "launchSplash")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splashPhase"
    )
    val glow by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splashGlow"
    )

    val colors = AccentGradientColors
    val loopColors = colors + colors.first()
    val veilBase = if (isDark) Color(0xFF090D16) else Color(0xFFF8FAFF)
    val appFont = LocalAppFontFamily.current

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(if (skipRequested) 260 else 420)) +
            scaleOut(targetScale = 1.05f, animationSpec = tween(if (skipRequested) 260 else 420))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures(onPress = { skipRequested = true }) }
                .background(
                    Brush.verticalGradient(
                        listOf(veilBase.copy(alpha = 0.72f), veilBase.copy(alpha = 0.86f))
                    )
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(colors.first().copy(alpha = 0.16f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(190.dp)) {
                    Box(
                        modifier = Modifier
                            .size(190.dp)
                            .graphicsLayer {
                                val s = (0.7f + 0.3f * bloom.value) * (0.94f + 0.1f * glow)
                                scaleX = s
                                scaleY = s
                            }
                            .alpha(bloom.value * 0.65f * glow)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        colors.last().copy(alpha = 0.55f),
                                        colors.first().copy(alpha = 0.28f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                    // Background-removed twin-sparkle foreground icon with sweeping shimmer streak
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = SPLASH_APP_NAME,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(152.dp)
                            .graphicsLayer {
                                scaleX = logoScale.value
                                scaleY = logoScale.value
                                rotationZ = logoTilt.value
                                alpha = logoAlpha.value
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                val w = size.width
                                val h = size.height
                                if (streak.value > 0f && streak.value < 1f) {
                                    val bandX = -w * 0.6f + streak.value * w * 2.2f
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                                            start = Offset(bandX, 0f),
                                            end = Offset(bandX + w * 0.7f, h)
                                        ),
                                        blendMode = BlendMode.SrcAtop
                                    )
                                }
                            }
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    SPLASH_APP_NAME.forEachIndexed { index, ch ->
                        val reveal = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            delay(480L + index * 90L)
                            reveal.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
                        }
                        Text(
                            text = ch.toString(),
                            style = TextStyle(
                                fontFamily = appFont,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 3.sp,
                                brush = Brush.linearGradient(
                                    colors = loopColors,
                                    start = Offset(-200f * phase + index * 40f, 0f),
                                    end = Offset(400f * (1f + (1f - phase)) + index * 40f, 80f)
                                )
                            ),
                            modifier = Modifier.graphicsLayer {
                                alpha = (reveal.value * 1.6f).coerceIn(0f, 1f)
                                translationY = (1f - reveal.value) * 48f
                                val s = 0.75f + 0.25f * reveal.value
                                scaleX = s
                                scaleY = s
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Canvas(modifier = Modifier.width(190.dp).height(6.dp)) {
                    val full = size.width
                    val w = full * underline.value
                    if (w <= 1f) return@Canvas
                    val x0 = (full - w) / 2f
                    val cy = size.height / 2f
                    val maxHalf = size.height / 2f
                    val steps = 64
                    fun half(t: Float): Float {
                        val edge = 0.5f
                        val e = minOf(t, 1f - t)
                        val k = (e / edge).coerceIn(0f, 1f)
                        val smooth = k * k * (3f - 2f * k)
                        return maxHalf * (0.45f + 0.55f * smooth)
                    }
                    val path = Path()
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = x0 + w * t
                        if (i == 0) path.moveTo(x, cy - half(t)) else path.lineTo(x, cy - half(t))
                    }
                    for (i in steps downTo 0) {
                        val t = i / steps.toFloat()
                        path.lineTo(x0 + w * t, cy + half(t))
                    }
                    path.close()
                    val capR = maxHalf * 0.45f
                    val lineBrush = Brush.horizontalGradient(
                        colors = loopColors.map { it.copy(alpha = 0.95f) },
                        startX = x0 - w * 0.35f * phase,
                        endX = x0 + w * (1f + 0.35f * (1f - phase))
                    )
                    drawPath(path = path, brush = lineBrush)
                    drawCircle(brush = lineBrush, radius = capR, center = Offset(x0, cy))
                    drawCircle(brush = lineBrush, radius = capR, center = Offset(x0 + w, cy))
                }
            }
        }
    }
}
