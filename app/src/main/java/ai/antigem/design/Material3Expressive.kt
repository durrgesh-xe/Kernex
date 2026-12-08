package ai.antigem.design

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.currentCompositeKeyHash
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Position of an item inside a Material 3 Expressive segmented/grouped container.
 */
enum class SegmentPosition {
    Single,
    First,
    Middle,
    Last
}

/** Provides the resolved [SegmentPosition] for the current child inside [M3GroupedColumn]. */
val LocalSegmentPosition = compositionLocalOf { SegmentPosition.Single }

/** Monotonic counter bumped on screen / sheet / dashboard opens so M3 icon badge shapes rotate per visit. */
object ExpressiveShapeClock {
    @Volatile
    private var seq = 1
    fun next(): Int = synchronized(this) { ++seq }
}

/** Visit epoch for Material 3 Expressive icon badge shape rotation. */
val LocalExpressiveShapeEpoch = compositionLocalOf { 0 }

/** Sequential slot inside a [M3GroupedColumn] so sibling rows never share a shape. */
val LocalExpressiveGroupSlot = compositionLocalOf { -1 }

private fun polarLobeShape(lobes: Float, amplitude: Float, phase: Float = 0f): Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val maxR = min(cx, cy)
    if (maxR <= 0f) return@GenericShape
    val steps = 108
    for (i in 0..steps) {
        val theta = (2.0 * PI * i / steps).toFloat()
        val r = maxR * ((1f - amplitude) + amplitude * cos(lobes * theta))
        val angle = theta + phase
        val x = cx + r * cos(angle)
        val y = cy + r * sin(angle)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun superellipseShape(power: Float, rotate45: Boolean): Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val maxR = min(cx, cy)
    if (maxR <= 0f) return@GenericShape
    val steps = 96
    val cornerDiag = 2f.pow(0.5f - 1f / power)
    val scale = if (rotate45) maxR * 0.94f / cornerDiag else maxR * 0.92f
    val phase = if (rotate45) (PI / 4.0).toFloat() else 0f
    for (i in 0..steps) {
        val theta = (2.0 * PI * i / steps).toFloat()
        val c = abs(cos(theta))
        val s = abs(sin(theta))
        val r = scale * (c.pow(power) + s.pow(power)).coerceAtLeast(1e-5f).pow(-1f / power)
        val angle = theta + phase
        val x = cx + r * cos(angle)
        val y = cy + r * sin(angle)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun roundedPolygonShape(sides: Int, rounding: Float, rotationDeg: Float = 0f): Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = min(cx, cy) * 0.96f
    if (r <= 0f || sides < 3) return@GenericShape
    val rot = Math.toRadians(rotationDeg.toDouble() - 90.0)
    val px = FloatArray(sides)
    val py = FloatArray(sides)
    for (i in 0 until sides) {
        val a = rot + 2.0 * PI * i / sides
        px[i] = cx + r * cos(a).toFloat()
        py[i] = cy + r * sin(a).toFloat()
    }
    for (i in 0 until sides) {
        val prev = (i - 1 + sides) % sides
        val next = (i + 1) % sides
        val ax = px[i] + (px[prev] - px[i]) * rounding
        val ay = py[i] + (py[prev] - py[i]) * rounding
        val bx = px[i] + (px[next] - px[i]) * rounding
        val by = py[i] + (py[next] - py[i]) * rounding
        if (i == 0) moveTo(ax, ay) else lineTo(ax, ay)
        quadraticBezierTo(px[i], py[i], bx, by)
    }
    close()
}

private fun burstShape(points: Int, innerRatio: Float, rotationDeg: Float = 0f): Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = min(cx, cy) * 0.98f
    if (r <= 0f) return@GenericShape
    val rot = Math.toRadians(rotationDeg.toDouble() - 90.0)
    val n = points * 2
    for (i in 0 until n) {
        val rr = if (i % 2 == 0) r else r * innerRatio
        val a = rot + 2.0 * PI * i / n
        val x = cx + rr * cos(a).toFloat()
        val y = cy + rr * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun ovalShape(rotationDeg: Float, minorRatio: Float): Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val a = min(cx, cy) * 0.98f
    val b = a * minorRatio
    val rot = Math.toRadians(rotationDeg.toDouble())
    val cr = cos(rot).toFloat()
    val sr = sin(rot).toFloat()
    val steps = 72
    for (i in 0..steps) {
        val t = (2.0 * PI * i / steps).toFloat()
        val ex = a * cos(t)
        val ey = b * sin(t)
        val x = cx + ex * cr - ey * sr
        val y = cy + ex * sr + ey * cr
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val HeartBadgeShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0.5f * w, 0.90f * h)
    cubicTo(0.10f * w, 0.62f * h, 0.00f * w, 0.35f * h, 0.12f * w, 0.22f * h)
    cubicTo(0.24f * w, 0.08f * h, 0.43f * w, 0.10f * h, 0.50f * w, 0.28f * h)
    cubicTo(0.57f * w, 0.10f * h, 0.76f * w, 0.08f * h, 0.88f * w, 0.22f * h)
    cubicTo(1.00f * w, 0.35f * h, 0.90f * w, 0.62f * h, 0.50f * w, 0.90f * h)
    close()
}

private val PillBadgeShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    addRoundRect(
        RoundRect(
            left = 0f, top = h * 0.2f, right = w, bottom = h * 0.8f,
            cornerRadius = CornerRadius(h * 0.3f, h * 0.3f)
        )
    )
}

val ExpressiveCookieShape: Shape = polarLobeShape(9f, 0.085f, (-PI / 2.0).toFloat())

private val ExpressiveIconShapes: List<Shape> = listOf(
    superellipseShape(3.2f, rotate45 = false),
    polarLobeShape(4f, 0.095f, (PI / 4.0).toFloat()),
    polarLobeShape(6f, 0.080f, 0f),
    polarLobeShape(7f, 0.075f, (-PI / 2.0).toFloat()),
    polarLobeShape(8f, 0.088f, (PI / 8.0).toFloat()),
    superellipseShape(2.6f, rotate45 = true),
    polarLobeShape(5f, 0.060f, (-PI / 2.0).toFloat()),
    ExpressiveCookieShape,
    RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 22, bottomEndPercent = 22),
    RoundedCornerShape(topStartPercent = 50, topEndPercent = 22, bottomStartPercent = 22, bottomEndPercent = 50),
    polarLobeShape(12f, 0.060f, 0f),
    CircleShape,
    burstShape(12, 0.86f, 0f),
    burstShape(9, 0.80f, 10f),
    roundedPolygonShape(3, 0.28f, 0f),
    roundedPolygonShape(5, 0.26f, 0f),
    HeartBadgeShape,
    ovalShape(-35f, 0.72f),
    PillBadgeShape,
    RoundedCornerShape(percent = 30),
    polarLobeShape(10f, 0.070f, 0f),
    polarLobeShape(5f, 0.100f, (-PI / 2.0).toFloat())
)

private val epochPermCache = java.util.concurrent.ConcurrentHashMap<Int, IntArray>()

private fun permForEpoch(epoch: Int): IntArray = epochPermCache.getOrPut(epoch) {
    val count = ExpressiveIconShapes.size
    val perm = IntArray(count) { it }
    val rng = Random(epoch.toLong() * 0x9E3779B97F4A7C15UL.toLong() xor 0x517CC1B727220A95L)
    for (i in count - 1 downTo 1) {
        val j = rng.nextInt(i + 1)
        val tmp = perm[i]
        perm[i] = perm[j]
        perm[j] = tmp
    }
    perm
}

@Composable
private fun rememberPermutedExpressiveShape(seed: Any?): Shape {
    val epoch = LocalExpressiveShapeEpoch.current
    val groupSlot = LocalExpressiveGroupSlot.current
    val fallbackHash = currentCompositeKeyHash
    val slot = remember(epoch, groupSlot, seed, fallbackHash) {
        val perm = permForEpoch(epoch)
        val idx = if (groupSlot >= 0) {
            groupSlot
        } else {
            val h = seed?.hashCode() ?: fallbackHash
            (h xor (h ushr 16)) and 0x7FFFFFFF
        }
        perm[(idx and 0x7FFFFFFF) % perm.size]
    }
    return ExpressiveIconShapes[slot]
}

@Composable
fun expressiveIconShape(seed: Any? = null): Shape = rememberPermutedExpressiveShape(seed)

/**
 * Computes [SegmentPosition] from a visible item's index and total visible count.
 */
fun segmentPositionFor(index: Int, count: Int): SegmentPosition = when {
    count <= 1 -> SegmentPosition.Single
    index <= 0 -> SegmentPosition.First
    index >= count - 1 -> SegmentPosition.Last
    else -> SegmentPosition.Middle
}

/**
 * Returns the Material 3 Expressive segmented container shape for [position].
 */
fun segmentShape(
    position: SegmentPosition,
    outer: Dp = 24.dp,
    inner: Dp = 6.dp
): Shape = when (position) {
    SegmentPosition.Single -> RoundedCornerShape(outer)
    SegmentPosition.First -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
    SegmentPosition.Middle -> RoundedCornerShape(inner)
    SegmentPosition.Last -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
}

@Composable
fun rememberAnimatedSegmentShape(
    position: SegmentPosition,
    pressed: Boolean = false,
    outer: Dp = 24.dp,
    inner: Dp = 6.dp,
    pressedCorner: Dp = 14.dp
): Shape {
    val targetTop = when (position) {
        SegmentPosition.Single, SegmentPosition.First -> outer
        SegmentPosition.Middle, SegmentPosition.Last -> if (pressed) pressedCorner else inner
    }
    val targetBottom = when (position) {
        SegmentPosition.Single, SegmentPosition.Last -> outer
        SegmentPosition.First, SegmentPosition.Middle -> if (pressed) pressedCorner else inner
    }
    val topCorner by animateDpAsState(
        targetValue = targetTop,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "m3SegTop"
    )
    val bottomCorner by animateDpAsState(
        targetValue = targetBottom,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "m3SegBot"
    )
    return remember(topCorner, bottomCorner) {
        RoundedCornerShape(topStart = topCorner, topEnd = topCorner, bottomStart = bottomCorner, bottomEnd = bottomCorner)
    }
}

@Composable
fun rememberAnimatedConnectedTabShape(
    index: Int,
    count: Int,
    isSelected: Boolean,
    outer: Dp = 24.dp,
    unselectedInner: Dp = 5.dp,
    selectedInner: Dp = 12.dp
): Shape {
    val targetStart = when {
        count <= 1 || index == 0 -> outer
        isSelected -> selectedInner
        else -> unselectedInner
    }
    val targetEnd = when {
        count <= 1 || index >= count - 1 -> outer
        isSelected -> selectedInner
        else -> unselectedInner
    }
    val startCorner by animateDpAsState(
        targetValue = targetStart,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "m3TabStart"
    )
    val endCorner by animateDpAsState(
        targetValue = targetEnd,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "m3TabEnd"
    )
    return remember(startCorner, endCorner) {
        RoundedCornerShape(topStart = startCorner, bottomStart = startCorner, topEnd = endCorner, bottomEnd = endCorner)
    }
}

/**
 * Applies Viaura's Material 3 translucent panel surface fill + subtle tonal border.
 */
@Composable
fun Modifier.m3PanelSurface(
    shape: Shape,
    isDark: Boolean = isDesignDarkTheme(),
    transparency: Float = LocalPanelTransparency.current,
    borderWidth: Dp = 1.dp
): Modifier {
    val bg = glassPanelColor(isDark, transparency)
    val border = panelBorderColor(isDark)
    return this
        .clip(shape)
        .background(bg)
        .border(borderWidth, border, shape)
}

/**
 * Applies Viaura's Material 3 translucent card / tile surface fill + tonal border.
 */
@Composable
fun Modifier.m3CardSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    isDark: Boolean = isDesignDarkTheme(),
    transparency: Float = LocalPanelTransparency.current,
    selected: Boolean = false
): Modifier {
    val fill = if (selected) {
        if (isDark) AccentSkyBlue.copy(alpha = 0.22f) else AccentSkyBlueStrong.copy(alpha = 0.13f)
    } else {
        panelCardColor(isDark, transparency)
    }
    val borderColor = if (selected) {
        if (isDark) AccentSkyBlue else AccentSkyBlueStrong
    } else {
        panelBorderColor(isDark)
    }
    return this
        .clip(shape)
        .background(fill)
        .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
}

/**
 * Material 3 Expressive section header with a vertical accent pill bar on the left.
 */
@Composable
fun M3SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    isDark: Boolean = isDesignDarkTheme(),
    titleColor: Color = if (isDark) DarkTextPrimary else LightTextPrimary,
    bottomPadding: Dp = 8.dp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, bottom = bottomPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(15.dp)
                .clip(CircleShape)
                .background(AccentGradient)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            letterSpacing = 0.15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Material 3 Expressive shaped icon badge with rotating Expressive silhouette per group/visit.
 */
@Composable
fun M3IconBadge(
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
    isDark: Boolean = isDesignDarkTheme(),
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = if (isDark) AccentSkyBlue else AccentSkyBlueStrong,
    containerColor: Color = if (isDark) AccentSkyBlue.copy(alpha = 0.18f) else AccentSkyBlueStrong.copy(alpha = 0.11f),
    selected: Boolean = false
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(expressiveIconShape())
            .then(if (selected) Modifier.background(AccentGradient) else Modifier.background(containerColor)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (selected) Color.White else tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@DslMarker
annotation class M3GroupDsl

@M3GroupDsl
interface M3GroupScope {
    fun segment(visible: Boolean = true, content: @Composable (SegmentPosition) -> Unit)
}

private class M3GroupScopeImpl : M3GroupScope {
    val entries = ArrayList<@Composable (SegmentPosition) -> Unit>()
    override fun segment(visible: Boolean, content: @Composable (SegmentPosition) -> Unit) {
        if (visible) entries.add(content)
    }
}

/**
 * Material 3 Expressive segmented group container (2dp tight spacing, outer 24dp / inner 6dp corners).
 */
@Composable
fun M3GroupedColumn(
    modifier: Modifier = Modifier,
    title: String? = null,
    isDark: Boolean = isDesignDarkTheme(),
    titleColor: Color = if (isDark) DarkTextPrimary else LightTextPrimary,
    itemSpacing: Dp = 2.dp,
    animateSizeChanges: Boolean = true,
    content: M3GroupScope.() -> Unit
) {
    val scope = M3GroupScopeImpl().apply(content)
    val entries = scope.entries
    if (entries.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            M3SectionHeader(title = title, isDark = isDark, titleColor = titleColor)
        }
        Column(
            modifier = if (animateSizeChanges) {
                Modifier.fillMaxWidth().animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f))
            } else Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(itemSpacing)
        ) {
            val count = entries.size
            val groupSeed = (currentCompositeKeyHash and 0x7FFFFFFF)
            entries.forEachIndexed { index, itemContent ->
                val position = segmentPositionFor(index, count)
                CompositionLocalProvider(
                    LocalSegmentPosition provides position,
                    LocalExpressiveGroupSlot provides (groupSeed + index)
                ) {
                    itemContent(position)
                }
            }
        }
    }
}

/**
 * Single segment inside a [M3GroupedColumn] (or standalone card with [SegmentPosition.Single]).
 */
@Composable
fun M3Segment(
    position: SegmentPosition = LocalSegmentPosition.current,
    isDark: Boolean = isDesignDarkTheme(),
    transparency: Float = LocalPanelTransparency.current,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    selectedFill: Color? = null,
    selectedBorderColor: Color? = null,
    offFill: Color? = null,
    offBorderColor: Color? = null,
    outerCorner: Dp = 24.dp,
    innerCorner: Dp = 6.dp,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val effectivePressed = onClick != null && enabled && isPressed
    val shape = rememberAnimatedSegmentShape(
        position = position,
        pressed = effectivePressed,
        outer = outerCorner,
        inner = innerCorner
    )
    val alphaRatio = (transparency / 100f).coerceIn(0.10f, 1.0f)
    val resolvedFill = when {
        isSelected && selectedFill != null -> selectedFill
        isSelected -> if (isDark) AccentSkyBlue.copy(alpha = 0.22f) else AccentSkyBlueStrong.copy(alpha = 0.13f)
        offFill != null -> offFill
        else -> panelCardColor(isDark, transparency)
    }
    val resolvedBorder = when {
        isSelected -> selectedBorderColor ?: if (isDark) AccentSkyBlue else AccentSkyBlueStrong
        offBorderColor != null -> offBorderColor
        else -> panelBorderColor(isDark)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(
                if (elevation > 0.dp && alphaRatio > 0.35f) {
                    Modifier.shadow(
                        elevation = elevation * alphaRatio,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.16f * alphaRatio),
                        spotColor = Color.Black.copy(alpha = 0.24f * alphaRatio)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(resolvedFill)
            .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, resolvedBorder), shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        enabled = enabled,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(contentPadding)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Equal-width Material 3 Expressive connected segmented tab bar (outer 24dp / unselected inner 5dp / selected inner 12dp).
 */
@Composable
fun <T> M3ConnectedTabBar(
    items: List<T>,
    selectedItem: T,
    label: (T) -> String,
    isDark: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier,
    itemSpacing: Dp = 4.dp,
    idleBg: Color = if (isDark) Color(0x24FFFFFF) else Color(0x12000000),
    icon: (@Composable (T, Boolean) -> Unit)? = null,
    onSelect: (T) -> Unit
) {
    val primaryText = if (isDark) DarkTextPrimary else LightTextPrimary
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item == selectedItem
            val shape = rememberAnimatedConnectedTabShape(index = index, count = items.size, isSelected = isSelected)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 42.dp)
                    .clip(shape)
                    .then(
                        if (isSelected) Modifier.background(AccentGradient)
                        else Modifier.background(idleBg).border(1.dp, borderColor, shape)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        onClick = { onSelect(item) }
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    if (icon != null) {
                        icon(item, isSelected)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = label(item),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) Color.White else primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Scrollable Material 3 Expressive connected tab strip for categories / sections.
 */
@Composable
fun <T> M3ConnectedScrollableTabRow(
    items: List<T>,
    selectedItem: T,
    itemKey: (T) -> Any,
    label: (T) -> String,
    isDark: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    itemSpacing: Dp = 4.dp,
    icon: (@Composable (T, Boolean) -> Unit)? = null,
    itemTestTag: ((T) -> String)? = null,
    onSelect: (T) -> Unit
) {
    val listState = rememberLazyListState()
    val primaryText = if (isDark) DarkTextPrimary else LightTextPrimary
    val idleBg = if (isDark) Color(0x24FFFFFF) else Color(0x12000000)

    LaunchedEffect(selectedItem, items.size) {
        val index = items.indexOf(selectedItem)
        if (index >= 0) {
            // Wait one frame if LazyRow has not laid out its viewport yet
            if (listState.layoutInfo.viewportSize.width <= 0) {
                kotlinx.coroutines.yield()
            }
            val info = listState.layoutInfo
            val viewportWidth = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(0)
            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
            val pad = 24
            val fullyVisible = item != null &&
                item.offset >= info.viewportStartOffset + pad &&
                item.offset + item.size <= info.viewportEndOffset - pad
            if (!fullyVisible) {
                val centerOffset = if (item != null && viewportWidth > item.size) {
                    -((viewportWidth - item.size) / 2)
                } else {
                    -(viewportWidth / 3).coerceAtLeast(0)
                }
                listState.animateScrollToItem(index = index, scrollOffset = centerOffset)
            }
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(items, key = { _, item -> itemKey(item) }) { index, item ->
            val isSelected = item == selectedItem
            val shape = rememberAnimatedConnectedTabShape(index = index, count = items.size, isSelected = isSelected)
            val baseMod = if (itemTestTag != null) Modifier.testTag(itemTestTag(item)) else Modifier
            Row(
                modifier = baseMod
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(shape)
                    .then(
                        if (isSelected) Modifier.background(AccentGradient)
                        else Modifier.background(idleBg).border(1.dp, borderColor, shape)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        onClick = { onSelect(item) }
                    )
                    .padding(horizontal = 15.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    icon(item, isSelected)
                    Spacer(modifier = Modifier.width(7.dp))
                }
                Text(
                    text = label(item),
                    fontSize = 13.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) Color.White else primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
