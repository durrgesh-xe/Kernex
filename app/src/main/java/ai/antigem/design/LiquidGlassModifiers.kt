package ai.antigem.design

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import ai.antigem.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun glassSliderFraction(transparency: Float): Float = ((transparency - 10f) / 90f).coerceIn(0f, 1f)

fun liquidGlassBase(isDark: Boolean): Color = when {
    isDark -> if (AixenSurfaceStyle.amoled) Color(0xFF000000) else Neutral.D1B2630
    AixenSurfaceStyle.systemMode -> Neutral.F8FAFC
    else -> Neutral.DAE3E9
}

fun liquidGlassPanelFill(isDark: Boolean, transparency: Float): Color {
    val f = glassSliderFraction(transparency)
    val alpha = if (isDark) 0.34f + 0.60f * f else 0.58f + 0.38f * f
    return liquidGlassBase(isDark).copy(alpha = alpha.coerceIn(0f, 1f))
}

fun liquidGlassFill(isDark: Boolean, transparency: Float, tint: Float = 50f): Color {
    val f = glassSliderFraction(transparency)
    val alpha = (if (isDark) 0.22f + 0.66f * f else 0.40f + 0.52f * f) * (tint / 50f).coerceIn(0f, 2f)
    return liquidGlassBase(isDark).copy(alpha = alpha.coerceIn(0f, 1f))
}

fun liquidGlassPlayerFill(isDark: Boolean, transparency: Float, tint: Float = 50f): Color {
    val t = (tint / 100f).coerceIn(0f, 1f)
    val base = if (isDark) (if (AixenSurfaceStyle.amoled) Color(0xFF000000) else Color(0xFF0B1220)) else Color.White
    val alpha = if (isDark) 0.04f + 0.46f * t else 0.10f + 0.55f * t
    return base.copy(alpha = alpha.coerceIn(0f, 1f))
}

fun liquidGlassBorderBrush(isDark: Boolean, scale: Float = 1f): Brush {
    val s = scale.coerceIn(0f, 2f)
    fun a(v: Float) = (v * s).coerceIn(0f, 1f)
    return when (AixenSurfaceStyle.highlightStyle) {
        2 -> Brush.linearGradient(
            0.0f to Color.White.copy(alpha = a(if (isDark) 0.38f else 0.60f)),
            0.5f to Color.White.copy(alpha = a(if (isDark) 0.20f else 0.38f)),
            1.0f to Color.White.copy(alpha = a(if (isDark) 0.38f else 0.60f))
        )
        3 -> Brush.linearGradient(
            0.0f to Color.White.copy(alpha = a(if (isDark) 0.45f else 0.70f)),
            1.0f to Color.White.copy(alpha = a(if (isDark) 0.45f else 0.70f))
        )
        else -> Brush.linearGradient(
            0.00f to Color.White.copy(alpha = a(if (isDark) 0.80f else 0.95f)),
            0.30f to Color.White.copy(alpha = a(if (isDark) 0.24f else 0.50f)),
            0.70f to Color.White.copy(alpha = a(if (isDark) 0.07f else 0.20f)),
            1.00f to Color.White.copy(alpha = a(if (isDark) 0.42f else 0.72f))
        )
    }
}

fun glassBorderWidth(base: Dp): Dp = base * (AixenSurfaceStyle.highlightWidth / 100f).coerceIn(0f, 2f)

fun Modifier.liquidGlassBorder(shape: Shape, isDark: Boolean, base: Dp = 1.dp): Modifier {
    val strength = (AixenSurfaceStyle.highlightStrength / 100f).coerceIn(0f, 2f)
    val width = glassBorderWidth(base)
    val blur = (AixenSurfaceStyle.highlightBlur / 100f).coerceIn(0f, 2f)
    var m = this
    if (blur > 0.05f && strength > 0f) {
        m = m.border(width * (1f + 1.6f * blur), liquidGlassBorderBrush(isDark, strength * 0.22f * blur), shape)
    }
    if (width.value > 0.01f && strength > 0f) {
        m = m.border(width, liquidGlassBorderBrush(isDark, strength), shape)
    }
    if (!isDark) {
        m = m.border(0.8.dp, Neutral.S64748B.copy(alpha = 0.26f), shape)
    }
    return m
}

fun liquidGlassSheenBrush(isDark: Boolean): Brush = Brush.linearGradient(
    0.00f to Color.White.copy(alpha = if (isDark) 0.16f else 0.38f),
    0.45f to Color.White.copy(alpha = 0f),
    1.00f to if (isDark) Color.White.copy(alpha = 0.06f) else Neutral.S64748B.copy(alpha = 0.09f)
)

@Stable
class LiquidBackdropState(val layer: GraphicsLayer) {
    var origin: Offset by mutableStateOf(Offset.Zero)
}

val LocalLiquidBackdrop = compositionLocalOf<LiquidBackdropState?> { null }

@Composable
fun rememberLiquidBackdropState(): LiquidBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidBackdropState(layer) }
}

fun Modifier.liquidBackdropSource(state: LiquidBackdropState): Modifier = this
    .onGloballyPositioned { state.origin = it.positionInWindow() }
    .drawWithContent {
        state.layer.record {
            this@drawWithContent.drawContent()
        }
        drawLayer(state.layer)
    }

@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    isDark: Boolean = isDesignDarkTheme(),
    transparency: Float = LocalPanelTransparency.current,
    backdropBlur: Boolean = true,
    fill: Color? = null,
    borderWidth: Dp = 1.dp
): Modifier {
    if (!LocalLiquidGlass.current) return this
    val backdrop = LocalLiquidBackdrop.current
    val useBlur = backdropBlur && backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val params = LocalLiquidGlassParams.current
    val tint = fill ?: liquidGlassFill(isDark, transparency, params.tint)
    var origin by remember { mutableStateOf(Offset.Zero) }
    val blurLayer = rememberGraphicsLayer()

    var m: Modifier = this.clip(shape)
    if (useBlur && backdrop != null) {
        m = m
            .onGloballyPositioned { origin = it.positionInWindow() }
            .drawWithCache {
                val radius = (2f + 34f * params.blur / 200f).dp.toPx()
                blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                onDrawBehind {
                    if (size.width > 0f && size.height > 0f) {
                        blurLayer.record {
                            translate(left = backdrop.origin.x - origin.x, top = backdrop.origin.y - origin.y) {
                                drawLayer(backdrop.layer)
                            }
                        }
                        drawLayer(blurLayer)
                    }
                }
            }
    }
    return m
        .background(tint)
        .background(liquidGlassSheenBrush(isDark), shape)
        .liquidGlassBorder(shape, isDark, borderWidth)
}

@Composable
fun Modifier.liquidGlassOr(
    shape: Shape,
    isDark: Boolean = isDesignDarkTheme(),
    transparency: Float = LocalPanelTransparency.current,
    backdropBlur: Boolean = true,
    off: Modifier.() -> Modifier
): Modifier {
    return if (LocalLiquidGlass.current) {
        this.liquidGlass(shape, isDark, transparency, backdropBlur)
    } else {
        this.off()
    }
}

@Composable
fun Modifier.glassPanelSurface(
    shape: Shape,
    isDark: Boolean = isDesignDarkTheme(),
    transparency: Float = LocalPanelTransparency.current
): Modifier {
    val bg = glassPanelColor(isDark, transparency)
    return if (LocalLiquidGlass.current) {
        this
            .clip(shape)
            .background(bg)
            .background(liquidGlassSheenBrush(isDark))
            .liquidGlassBorder(shape, isDark, 1.dp)
    } else {
        this.clip(shape).background(bg)
    }
}

@Composable
fun Modifier.glassCardBorder(width: Dp, offColor: Color, shape: Shape, isDark: Boolean = isDesignDarkTheme()): Modifier {
    return if (LocalLiquidGlass.current) {
        this.background(liquidGlassSheenBrush(isDark), shape).liquidGlassBorder(shape, isDark, 1.dp)
    } else {
        this.border(width, offColor, shape)
    }
}

@Composable
fun Modifier.liquidGlassEdge(shape: Shape, isDark: Boolean = isDesignDarkTheme()): Modifier {
    return if (LocalLiquidGlass.current) {
        this.liquidGlassBorder(shape, isDark, 1.dp)
    } else {
        this
    }
}

fun liquidWindowBlurRadius(blurParam: Float, slider: Float): Int {
    val sliderFactor = ((slider - 10f) / 90f).coerceIn(0f, 1f)
    return ((4f + 36f * blurParam / 200f) * sliderFactor).toInt().coerceAtLeast(0)
}

fun applyLiquidWindowBlur(window: Window) {
    if (!AixenSurfaceStyle.liquidGlass || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    try {
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        val attrs = window.attributes
        attrs.blurBehindRadius = liquidWindowBlurRadius(AixenSurfaceStyle.glassBlur, AixenSurfaceStyle.glassTransparency)
        window.attributes = attrs
    } catch (_: Throwable) {
    }
}

@Composable
fun LiquidDialogBlur() {
    val liquid = LocalLiquidGlass.current
    val blurStrength = LocalLiquidGlassParams.current.blur
    val sliderValue = LocalPanelTransparency.current
    val view = LocalView.current
    DisposableEffect(liquid, blurStrength, sliderValue, view) {
        if (!liquid || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@DisposableEffect onDispose { }
        try {
            var provider: DialogWindowProvider? = view as? DialogWindowProvider
            var parent: ViewParent? = view.parent
            while (provider == null && parent != null) {
                provider = parent as? DialogWindowProvider
                parent = parent.parent
            }
            val window = provider?.window
            if (window != null) {
                val radius = liquidWindowBlurRadius(blurStrength, sliderValue)
                val attrs = window.attributes
                if (attrs.blurBehindRadius != radius || (attrs.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND) == 0) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    attrs.blurBehindRadius = radius
                    window.attributes = attrs
                }
            }
        } catch (_: Throwable) {
        }
        onDispose { }
    }
}

@Stable
class GlassBackdropSource {
    var frame: ImageBitmap? by mutableStateOf(null)
    var bounds: Rect by mutableStateOf(Rect.Zero)
}

val LocalGlassBackdropSource = staticCompositionLocalOf<GlassBackdropSource?> { null }

private const val LENS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float height;
uniform float amount;
uniform float ca;
uniform float depth;
half4 main(float2 coord) {
    float2 c = size * 0.5;
    float2 pc = coord - c;
    float2 q = abs(pc) - (c - float2(radius));
    float sd = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
    float d = -sd;
    if (d >= height) {
        return content.eval(coord);
    }
    float t = clamp(1.0 - max(d, 0.0) / height, 0.0, 1.0);
    float2 s = float2(pc.x < 0.0 ? -1.0 : 1.0, pc.y < 0.0 ? -1.0 : 1.0);
    float2 g;
    if (q.x > 0.0 && q.y > 0.0) {
        g = normalize(q) * s;
    } else if (q.x > q.y) {
        g = float2(s.x, 0.0);
    } else {
        g = float2(0.0, s.y);
    }
    float shift = amount * (depth > 0.5 ? t * t * (0.6 + 0.8 * t) : t * t);
    float2 src = coord - g * shift;
    half4 cr = content.eval(src - g * shift * ca);
    half4 cg = content.eval(src);
    half4 cb = content.eval(src + g * shift * ca);
    half4 outc = half4(cr.r, cg.g, cb.b, cg.a);
    if (depth > 0.5) {
        outc.rgb *= half(1.0 - 0.16 * t);
    }
    return outc;
}
"""

private val sharedLensShader: RuntimeShader? by lazy(LazyThreadSafetyMode.NONE) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RuntimeShader(LENS_AGSL) else null
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun Modifier.glassBackdrop(shape: Shape): Modifier {
    val source = LocalGlassBackdropSource.current ?: return this
    if (!LocalLiquidGlass.current || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    val params = LocalLiquidGlassParams.current
    val layer = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    val lens = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) sharedLensShader else null

    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .drawWithCache {
            val w = size.width
            val h = size.height
            var effect: RenderEffect? = null
            try {
                if (w > 0f && h > 0f) {
                    var e: RenderEffect? = null
                    val sat = (params.saturation / 100f).coerceIn(0f, 2f) * (if (params.vibrancy) 1.35f else 1f)
                    val contrast = (params.contrast / 100f).coerceIn(0f, 2f)
                    val bright = (params.brightness / 100f).coerceIn(-1f, 1f) * 255f
                    if (kotlin.math.abs(sat - 1f) > 0.02f || kotlin.math.abs(contrast - 1f) > 0.02f || kotlin.math.abs(bright) > 1f) {
                        val cm = ColorMatrix().apply { setSaturation(sat) }
                        val off = (1f - contrast) * 128f + bright
                        cm.postConcat(
                            ColorMatrix(
                                floatArrayOf(
                                    contrast, 0f, 0f, 0f, off,
                                    0f, contrast, 0f, 0f, off,
                                    0f, 0f, contrast, 0f, off,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                        )
                        e = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
                    }
                    val blurPx = 19f * (params.blur / 100f) * density
                    if (blurPx >= 0.5f) {
                        val blurEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                        e = if (e == null) blurEffect else RenderEffect.createChainEffect(blurEffect, e)
                    }
                    if (lens != null && params.refractionHeight > 0f && params.refractionAmount > 0f &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        val outline = shape.createOutline(size, layoutDirection, this)
                        val corner = if (outline is Outline.Rounded) outline.roundRect.topLeftCornerRadius.x else 0f
                        val lensHeight = (12f * density * params.refractionHeight / 100f).coerceAtMost(minOf(w, h) * 0.5f)
                        val lensAmount = (20f * density * params.refractionAmount / 100f).coerceAtMost(minOf(w, h) * 0.45f)
                        lens.setFloatUniform("size", w, h)
                        lens.setFloatUniform("radius", corner.coerceAtMost(minOf(w, h) * 0.5f))
                        lens.setFloatUniform("height", lensHeight)
                        lens.setFloatUniform("amount", lensAmount)
                        lens.setFloatUniform("ca", if (params.chromaticAberration) 0.08f else 0f)
                        lens.setFloatUniform("depth", if (params.depthEffect) 1f else 0f)
                        val lensEffect = RenderEffect.createRuntimeShaderEffect(lens, "content")
                        e = if (e == null) lensEffect else RenderEffect.createChainEffect(lensEffect, e)
                    }
                    effect = e
                }
            } catch (_: Throwable) {
                effect = null
            }
            layer.renderEffect = effect?.asComposeRenderEffect()

            onDrawBehind {
                val frame = source.frame
                val b = source.bounds
                if (frame == null || b.width <= 1f || b.height <= 1f) return@onDrawBehind
                layer.alpha = (params.opacity / 100f).coerceIn(0f, 1f)
                layer.record {
                    translate(left = b.left - origin.x, top = b.top - origin.y) {
                        drawImage(
                            image = frame,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(frame.width, frame.height),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(b.width.toInt().coerceAtLeast(1), b.height.toInt().coerceAtLeast(1)),
                            filterQuality = FilterQuality.Medium
                        )
                    }
                }
                drawLayer(layer)
            }
        }
}

private fun buildCheckerBitmap(isDark: Boolean): Bitmap {
    val colors = if (isDark) {
        intArrayOf(0xFF1D4ED8.toInt(), 0xFFDB2777.toInt(), 0xFF0F766E.toInt(), 0xFFD97706.toInt(), 0xFF7C3AED.toInt())
    } else {
        intArrayOf(0xFF93C5FD.toInt(), 0xFFF9A8D4.toInt(), 0xFF86EFAC.toInt(), 0xFFFDE68A.toInt(), 0xFFC4B5FD.toInt())
    }
    val bmp = Bitmap.createBitmap(16 * 14, 8 * 14, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val p = AndroidPaint()
    for (y in 0 until 8) for (x in 0 until 16) {
        p.color = colors[(x * 3 + y * 2 + (x * y) % 3) % colors.size]
        c.drawRect(x * 14f, y * 14f, (x + 1) * 14f, (y + 1) * 14f, p)
    }
    return bmp
}

@Composable
fun LiquidGlassPreview(modifier: Modifier = Modifier) {
    val isDark = isDesignDarkTheme()
    val params = LocalLiquidGlassParams.current
    val imageState = produceState<ImageBitmap?>(null, isDark) {
        value = withContext(Dispatchers.Default) { buildCheckerBitmap(isDark).asImageBitmap() }
    }
    val image = imageState.value
    if (image == null) {
        Box(modifier = modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(24.dp)))
        return
    }
    val source = remember { GlassBackdropSource() }
    source.frame = image

    val cardShape = RoundedCornerShape(30.dp)
    val fill = liquidGlassPlayerFill(isDark, 85f, params.tint)
    val textColor = if (isDark) Color.White else Color(0xFF111827)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(24.dp))
            .onGloballyPositioned { source.bounds = it.boundsInWindow() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawImage(
                image = image,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(image.width, image.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                filterQuality = FilterQuality.None
            )
        }

        CompositionLocalProvider(LocalGlassBackdropSource provides source) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .clip(cardShape)
                    .glassBackdrop(cardShape)
                    .background(fill)
                    .background(liquidGlassSheenBrush(isDark), cardShape)
                    .liquidGlassBorder(cardShape, isDark, 1.2.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                    Text("Aixen", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val circle = CircleShape
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(circle)
                                .glassBackdrop(circle)
                                .background(fill)
                                .background(liquidGlassSheenBrush(isDark), circle)
                                .liquidGlassBorder(circle, isDark, 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(painterResource(R.drawable.sicon_star), contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.sicon_refresh), contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(14.dp))
                            val pill = CircleShape
                            val ringColors = glassGradientColors()
                            Box(
                                modifier = Modifier
                                    .width(54.dp)
                                    .height(30.dp)
                                    .clip(pill)
                                    .glassBackdrop(pill)
                                    .background(fill)
                                    .background(liquidGlassSheenBrush(isDark), pill)
                                    .liquidGlassBorder(pill, isDark, 1.dp)
                                    .border(1.5.dp, Brush.horizontalGradient(ringColors), pill),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 3.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(ringColors))
                                        .background(liquidGlassSheenBrush(isDark), CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
