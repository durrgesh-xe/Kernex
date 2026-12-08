package ai.antigem.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.R
import ai.antigem.design.background.AnimatedBackground
import ai.antigem.design.background.BackdropDrawingState
import ai.antigem.design.background.BackgroundAnimationSettings
import ai.antigem.design.background.BackgroundType
import ai.antigem.design.background.RandomBackground
import ai.antigem.design.background.RandomInterval
import ai.antigem.design.background.drawBackdrop
import ai.antigem.design.background.rememberActiveBackground
import ai.antigem.design.background.rememberBackdropPalette

@Composable
fun AixenLogoIcon(
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    contentDescription: String? = "Aixen Logo"
) {
    val transition = rememberInfiniteTransition(label = "aixenLogoShine")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoGradientPhase"
    )
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "logoSweep"
    )
    val gradientColors = AccentGradientColors.let { it + it.first() }
    Icon(
        painter = painterResource(R.drawable.ic_notif_antigem),
        contentDescription = contentDescription,
        tint = Color.Black,
        modifier = modifier
            .size(iconSize)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.linearGradient(
                        colors = gradientColors,
                        start = Offset(-w * phase, 0f),
                        end = Offset(w * (2f - phase), h)
                    ),
                    blendMode = BlendMode.SrcIn
                )
                val bandX = -w + sweep * w * 3f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                        start = Offset(bandX, 0f),
                        end = Offset(bandX + w * 0.9f, h)
                    ),
                    blendMode = BlendMode.SrcAtop
                )
            }
    )
}

@Composable
fun SettingsShineSpinIcon(
    spinKey: Int,
    modifier: Modifier = Modifier,
    iconSize: Dp = 30.dp
) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(spinKey) {
        rotation.snapTo(0f)
        rotation.animateTo(360f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
    }
    val transition = rememberInfiniteTransition(label = "settingsIconShine")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "settingsIconGradientPhase"
    )
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "settingsIconSweep"
    )
    val gradientColors = AccentGradientColors.let { it + it.first() }
    Icon(
        painter = painterResource(R.drawable.sicon_settings),
        contentDescription = "Settings",
        tint = Color.Black,
        modifier = modifier
            .size(iconSize)
            .graphicsLayer {
                rotationZ = rotation.value
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.linearGradient(
                        colors = gradientColors,
                        start = Offset(-w * phase, 0f),
                        end = Offset(w * (2f - phase), h)
                    ),
                    blendMode = BlendMode.SrcIn
                )
                val bandX = -w + sweep * w * 3f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.90f), Color.Transparent),
                        start = Offset(bandX, 0f),
                        end = Offset(bandX + w * 0.9f, h)
                    ),
                    blendMode = BlendMode.SrcAtop
                )
            }
    )
}

private fun Float.sd(s: Float): Dp = (this * s).dp

@Composable
fun ThemePreviewControls(
    colors: List<Color>,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    interactive: Boolean = false
) {
    val first = colors.firstOrNull() ?: Color(0xFF38BDF8)
    val last = colors.lastOrNull() ?: Color(0xFFEC4899)
    val stops = if (colors.size >= 2) colors else listOf(first, last)
    val diagonal = Brush.linearGradient(stops)
    val horizontal = Brush.horizontalGradient(stops)

    val s = if (compact) 0.46f else 1f
    val stroke = if (compact) 0.7.dp else 1.dp

    val backdrop = if (isDark) Color(0xFF111A28) else Color(0xFFDBE3EB)
    val glass = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.48f)
    val glassBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f)
    val ink = if (isDark) Color(0xFFE6EDF7) else Color(0xFF1B2433)
    val chipBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE9EEF4)
    var activeTab by remember { mutableIntStateOf(0) }
    val noRipple = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.aspectRatio(240f / 415f) else Modifier)
            .clip(RoundedCornerShape(if (compact) 10.dp else 15f.sd(s)))
            .background(backdrop)
            .padding(8f.sd(s)),
        verticalArrangement = Arrangement.spacedBy(6f.sd(s))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34f.sd(s))
                .clip(RoundedCornerShape(11f.sd(s)))
                .background(glass)
                .border(stroke, glassBorder, RoundedCornerShape(11f.sd(s)))
                .padding(horizontal = 7f.sd(s)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AixenLogoIcon(iconSize = 20f.sd(s), contentDescription = null)
        }

        repeat(2) { index ->
            val shape = RoundedCornerShape(16f.sd(s))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(glass)
                    .then(
                        if (index == 0) Modifier.border(if (compact) 1.dp else 1.6.dp, horizontal, shape)
                        else Modifier.border(stroke, glassBorder, shape)
                    )
                    .padding(7f.sd(s)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34f.sd(s))
                        .clip(RoundedCornerShape(10f.sd(s)))
                        .background(if (isDark) Color(0xFF1E293B) else Color.White.copy(alpha = 0.9f))
                        .border(stroke, first.copy(alpha = 0.55f), RoundedCornerShape(10f.sd(s))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.sicon_folder),
                        contentDescription = null,
                        tint = if (index == 0) first else ink.copy(alpha = 0.7f),
                        modifier = Modifier.size(18f.sd(s))
                    )
                }
                Spacer(modifier = Modifier.width(8f.sd(s)))
                Column(verticalArrangement = Arrangement.spacedBy(5f.sd(s))) {
                    Box(
                        Modifier
                            .width((92f - index * 14f).sd(s))
                            .height(6f.sd(s))
                            .clip(RoundedCornerShape(50))
                            .background(ink.copy(alpha = 0.60f))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4f.sd(s)), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .height(12f.sd(s))
                                .clip(RoundedCornerShape(50))
                                .background(chipBg)
                                .padding(horizontal = 5f.sd(s)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(5f.sd(s)).clip(RoundedCornerShape(50)).background(first))
                            Spacer(Modifier.width(3f.sd(s)))
                            Box(Modifier.width(16f.sd(s)).height(3f.sd(s)).clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.45f)))
                        }
                        Box(
                            Modifier
                                .height(12f.sd(s))
                                .width(26f.sd(s))
                                .clip(RoundedCornerShape(50))
                                .background(last.copy(alpha = if (isDark) 0.22f else 0.16f))
                                .border(stroke, last.copy(alpha = 0.35f), RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.width(14f.sd(s)).height(3f.sd(s)).clip(RoundedCornerShape(50)).background(last))
                        }
                    }
                }
            }
        }

        if (compact) Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34f.sd(s))
                .clip(RoundedCornerShape(17f.sd(s)))
                .background(glass)
                .border(stroke, glassBorder, RoundedCornerShape(17f.sd(s)))
                .padding(3f.sd(s)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val on = activeTab == 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(diagonal)
                    .then(
                        if (interactive) Modifier.clickable(interactionSource = noRipple, indication = null) { activeTab = 0 }
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.sicon_chat),
                        contentDescription = null,
                        tint = if (on) Color.White else ink.copy(alpha = 0.6f),
                        modifier = Modifier.size(14f.sd(s))
                    )
                    Spacer(Modifier.width(4f.sd(s)))
                    Box(Modifier.width(16f.sd(s)).height(3f.sd(s)).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.9f)))
                }
            }
        }
    }
}

@Composable
fun ThemePresetPreview(
    colors: List<Color>,
    isDark: Boolean,
    isSelected: Boolean,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDoubleTap: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (isSelected) Modifier.border(
                    2.5.dp,
                    Brush.horizontalGradient(if (colors.size >= 2) colors else listOf(Color(0xFF38BDF8), Color(0xFFEC4899))),
                    shape
                ) else Modifier.border(1.dp, borderColor, shape)
            )
            .padding(2.dp)
            .pointerInput(onDoubleTap != null) {
                detectTapGestures(
                    onTap = { onClick() },
                    onDoubleTap = { onDoubleTap?.invoke() }
                )
            }
    ) {
        ThemePreviewControls(
            colors = colors,
            isDark = isDark,
            compact = true,
            interactive = false
        )
    }
}

@Composable
private fun BgSectionLabel(text: String, color: Color) {
    M3SectionHeader(title = text, titleColor = color, bottomPadding = 6.dp)
}

@Composable
private fun BgSectionCard(cardBg: Color, borderColor: Color, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) { Column { content() } }
}

@Composable
private fun BgChoiceChip(label: String, selected: Boolean, isDark: Boolean, primaryText: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .then(if (selected) Modifier.background(AccentGradient) else Modifier.background(if (isDark) Neutral.D1E293B else Neutral.F1F5F9))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else primaryText, textAlign = TextAlign.Center)
    }
}

private val BgGeometric = listOf(
    BackgroundType.CIRCLES, BackgroundType.RINGS, BackgroundType.SHAPES, BackgroundType.GRID, BackgroundType.LAVA, BackgroundType.BOKEH,
    BackgroundType.HEXAGONS, BackgroundType.RADAR, BackgroundType.ORBITS, BackgroundType.EQUALIZER,
    BackgroundType.PRISM, BackgroundType.CONFETTI, BackgroundType.MANDALA, BackgroundType.SYNTHWAVE
)
private val BgNature = listOf(
    BackgroundType.SNOW, BackgroundType.RAIN, BackgroundType.SAKURA, BackgroundType.FIREFLIES, BackgroundType.BUBBLES,
    BackgroundType.WAVES, BackgroundType.CLOUDS, BackgroundType.LEAVES, BackgroundType.EMBERS,
    BackgroundType.FLOW, BackgroundType.LANTERNS, BackgroundType.SILK, BackgroundType.RIPPLES
)
private val BgSky = listOf(
    BackgroundType.SPACE, BackgroundType.AURORA, BackgroundType.PARTICLES, BackgroundType.CONSTELLATION,
    BackgroundType.METEORS, BackgroundType.GALAXY, BackgroundType.WARP, BackgroundType.NEBULA
)

@Composable
fun BackgroundAnimationSettingsSection(
    isDark: Boolean,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color,
) {
    val picked = BackgroundAnimationSettings.type
    val active = rememberActiveBackground()
    val choose: (BackgroundType) -> Unit = { t ->
        if (t == BackgroundType.RANDOM) RandomBackground.reroll()
        BackgroundAnimationSettings.markSeen(t)
        BackgroundAnimationSettings.setType(t)
    }

    Spacer(Modifier.height(16.dp))
    M3SectionHeader(title = "Background animation", isDark = isDark, titleColor = primaryText)
    BgSectionCard(cardBg, borderColor) {
        Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(18.dp)).background(if (isDark) Neutral.D0F172A else Neutral.F1F5F9)) {
            AnimatedBackground(type = active.type, parallax = active.parallax)
            if (active.type == BackgroundType.NONE) {
                Text("No animation", color = secondaryText, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Preview \u00b7 ${active.type.label}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryText)
        Text("The animation that plays behind Aixen's screens", fontSize = 12.5.sp, color = secondaryText)
        Spacer(Modifier.height(12.dp))
        val modeChoices = listOf(BackgroundType.NONE to "None", BackgroundType.RANDOM to "Random")
        M3ConnectedTabBar(
            items = modeChoices,
            selectedItem = modeChoices.firstOrNull { it.first == picked } ?: (picked to ""),
            label = { it.second },
            isDark = isDark,
            borderColor = borderColor,
            onSelect = { choose(it.first) }
        )
        if (picked == BackgroundType.RANDOM) {
            Spacer(Modifier.height(14.dp))
            Text("Change background", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = primaryText)
            Spacer(Modifier.height(8.dp))
            M3ConnectedTabBar(
                items = RandomInterval.entries,
                selectedItem = BackgroundAnimationSettings.randomInterval,
                label = { it.label },
                isDark = isDark,
                borderColor = borderColor,
                onSelect = { r ->
                    if (BackgroundAnimationSettings.randomInterval != r) {
                        RandomBackground.reroll()
                        BackgroundAnimationSettings.setRandomInterval(r)
                    }
                }
            )
        }
        if (active.event != null && active.type.isSeasonal) {
            Spacer(Modifier.height(12.dp))
            Text(
                "${active.type.label} is playing for the current festival. Pick any background below, or turn off Seasonal themes, to use your own.",
                fontSize = 12.5.sp,
                color = AccentSkyBlue
            )
        }
    }

    BackgroundGroup("Click effects \u00b7 Touch anywhere", BackgroundType.CLICK_FX, picked, choose, cardBg, borderColor, primaryText, secondaryText)
    BackgroundGroup("New", BackgroundType.FRESH, picked, choose, cardBg, borderColor, primaryText, secondaryText)
    BackgroundGroup("Geometry & glow", BgGeometric, picked, choose, cardBg, borderColor, primaryText, secondaryText)
    BackgroundGroup("Nature", BgNature, picked, choose, cardBg, borderColor, primaryText, secondaryText)
    BackgroundGroup("Sky & stars", BgSky, picked, choose, cardBg, borderColor, primaryText, secondaryText)

    Spacer(Modifier.height(20.dp))
    M3GroupedColumn(title = "Behavior", isDark = isDark, titleColor = primaryText) {
        segment { pos ->
            M3Segment(position = pos, isDark = isDark, offFill = cardBg, offBorderColor = borderColor) {
                AixenSwitchRow(
                    title = "Parallax effect",
                    description = "Smooth background shifting when tilting the device",
                    checked = BackgroundAnimationSettings.parallax,
                    enabled = picked != BackgroundType.NONE,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onChange = { BackgroundAnimationSettings.setParallax(it) }
                )
            }
        }
        segment { pos ->
            M3Segment(position = pos, isDark = isDark, offFill = cardBg, offBorderColor = borderColor) {
                AixenSwitchRow(
                    title = "Show over wallpaper",
                    description = "Also play the animation while Appearance is System (wallpaper colours)",
                    checked = BackgroundAnimationSettings.overWallpaper,
                    enabled = picked != BackgroundType.NONE,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onChange = { BackgroundAnimationSettings.setOverWallpaper(it) }
                )
            }
        }
        segment { pos ->
            M3Segment(position = pos, isDark = isDark, offFill = cardBg, offBorderColor = borderColor) {
                AixenSwitchRow(
                    title = "Seasonal themes",
                    description = "Festive backgrounds during Diwali, Holi, Halloween, New Year and winter holidays",
                    checked = BackgroundAnimationSettings.seasonalThemes,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onChange = { BackgroundAnimationSettings.setSeasonalThemes(it) }
                )
            }
        }
    }
}

@Composable
private fun BackgroundGroup(
    title: String,
    types: List<BackgroundType>,
    picked: BackgroundType,
    choose: (BackgroundType) -> Unit,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color,
) {
    Spacer(Modifier.height(20.dp))
    BgSectionLabel(title, secondaryText)
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        types.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { t ->
                    BackgroundTile(t, picked == t, cardBg, borderColor, primaryText, { choose(t) }, Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BackgroundTile(
    type: BackgroundType,
    selected: Boolean,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val palette = rememberBackdropPalette()
    val drawing = remember { BackdropDrawingState() }
    Column(
        modifier = modifier
            .clip(shape)
            .background(cardBg)
            .border(if (selected) 2.dp else 1.dp, if (selected) AccentSkyBlue else borderColor, shape)
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().height(92.dp)) {
            Canvas(Modifier.fillMaxWidth().height(92.dp).graphicsLayer { }.clipToBounds()) {
                if (size.minDimension > 0f) drawBackdrop(type, 12f, Offset.Zero, palette, drawing)
            }
            if (BackgroundAnimationSettings.isNewBadge(type)) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentGradient)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text("NEW", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            if (type.hasClickEffect) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text("TAP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        Text(
            type.label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = primaryText,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
        )
    }
}
