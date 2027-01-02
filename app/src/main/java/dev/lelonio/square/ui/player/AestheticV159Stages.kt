package dev.lelonio.square.ui.player

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lelonio.square.ui.components.Artwork
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/* =========================================================================
 * DUAL-LAYER AMBIENT RIM LIGHTING (inspired by theaestheticslyrics PR #1)
 * ========================================================================= */

@Composable
internal fun AestheticRimLighting(
    palette: AestheticPalette,
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    enabled: Boolean,
    intensity: Float,
    thicknessScale: Float,
    pulseEnabled: Boolean,
    pulseStrength: Float,
    sides: AestheticEdgeGlowSides,
    colorMode: AestheticEdgeGlowColor,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled || intensity <= 0.01f) return
    val activeWordIdx by remember(model, songMsState) {
        derivedStateOf { activeWordIndex(model, songMsState.value) }
    }
    val (c1, c2) = remember(colorMode, palette.highlight, palette.activeText) {
        when (colorMode) {
            AestheticEdgeGlowColor.MATCH -> palette.highlight to palette.activeText
            AestheticEdgeGlowColor.WHITE -> Color.White to Color(0xFFD8E0F0)
            AestheticEdgeGlowColor.ROSE -> Color(0xFFFF5C8D) to Color(0xFFFFA3C0)
            AestheticEdgeGlowColor.SKY -> Color(0xFF38BDF8) to Color(0xFF818CF8)
            AestheticEdgeGlowColor.MINT -> Color(0xFF34D399) to Color(0xFF2DD4BF)
            AestheticEdgeGlowColor.GOLD -> Color(0xFFFBBF24) to Color(0xFFFB923C)
            AestheticEdgeGlowColor.VIOLET -> Color(0xFFA78BFA) to Color(0xFFE879F9)
            AestheticEdgeGlowColor.SUNSET -> Color(0xFFFF6B4A) to Color(0xFFFFC15E)
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val wallSec = wallMsState.value.toFloat() / 1000f
        val shouldPulse = pulseEnabled && animationsEnabled
        val breathe = if (shouldPulse) 0.78f + 0.22f * sin(wallSec * 1.15f) else 0.90f
        val wordPulse = if (shouldPulse && pulseStrength > 0.01f && activeWordIdx in model.words.indices) {
            val age = (songMsState.value - model.words[activeWordIdx].startMs).coerceAtLeast(0L).toFloat()
            1f + 0.55f * pulseStrength.coerceIn(0f, 2f) * (1f - easeOutCubic(age / 360f))
        } else {
            1f
        }
        val thickness = min(w, h) * 0.14f * thicknessScale.coerceIn(0.35f, 2.2f)
        val eff = intensity.coerceIn(0f, 2.5f)
        val a1 = (0.16f * eff * breathe * wordPulse).coerceIn(0f, 0.58f)
        val a2 = (0.12f * eff * breathe * wordPulse).coerceIn(0f, 0.48f)
        if (sides != AestheticEdgeGlowSides.LEFT_RIGHT) {
            drawRect(Brush.verticalGradient(listOf(c1.copy(alpha = a1), Color.Transparent), 0f, thickness), size = Size(w, thickness))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, c2.copy(alpha = a2)), h - thickness, h), topLeft = Offset(0f, h - thickness), size = Size(w, thickness))
        }
        if (sides != AestheticEdgeGlowSides.TOP_BOTTOM) {
            drawRect(Brush.horizontalGradient(listOf(c2.copy(alpha = a2 * 0.92f), Color.Transparent), 0f, thickness), size = Size(thickness, h))
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, c1.copy(alpha = a1 * 0.92f)), w - thickness, w), topLeft = Offset(w - thickness, 0f), size = Size(thickness, h))
        }
    }
}

/* =========================================================================
 * INSTRUMENTAL BREAK SHOWCASE (smooth gap art from theaestheticslyrics PR #1)
 * ========================================================================= */

internal fun isInstrumentalBreak(model: AestheticModel, songMs: Long): Boolean {
    val lines = model.lines
    if (lines.isEmpty()) return false
    val leadMs = 2_200L
    val minGapMs = 6_500L
    // Before first line if intro is long
    val first = lines.first()
    if (songMs < first.startMs - leadMs && first.startMs >= minGapMs) return true
    for (i in 0 until lines.lastIndex) {
        val cur = lines[i]
        val next = lines[i + 1]
        val gap = next.startMs - cur.endMs
        if (gap >= minGapMs && songMs > cur.endMs + 900L && songMs < next.startMs - leadMs) {
            return true
        }
    }
    return false
}

@Composable
internal fun InstrumentalBreakOverlay(
    visible: Boolean,
    artworkUrl: String?,
    title: String?,
    artist: String?,
    palette: AestheticPalette,
    wallMsState: State<Long>,
    animationsEnabled: Boolean,
    showTrackInfo: Boolean = true,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(520)),
        exit = fadeOut(tween(420)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(210.dp)) {
                        val t = wallMsState.value.toFloat() / 1000f
                        val pulse = if (animationsEnabled) 0.92f + 0.08f * sin(t * 2.2f) else 1f
                        drawCircle(
                            Brush.radialGradient(
                                listOf(palette.highlight.copy(alpha = 0.42f), Color.Transparent),
                                center,
                                size.minDimension * 0.52f * pulse,
                            ),
                            radius = size.minDimension * 0.52f * pulse,
                        )
                    }
                    if (!artworkUrl.isNullOrBlank()) {
                        Artwork(
                            url = artworkUrl,
                            title = title.orEmpty(),
                            corner = 24.dp,
                            modifier = Modifier
                                .size(152.dp)
                                .graphicsLayer {
                                    val t = wallMsState.value.toFloat() / 1000f
                                    val s = if (animationsEnabled) 1f + 0.025f * sin(t * 1.4f) else 1f
                                    scaleX = s; scaleY = s
                                },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, palette.highlight.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("♪", color = palette.highlight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Instrumental",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (showTrackInfo && !title.isNullOrBlank()) {
                    Text(
                        text = listOfNotNull(title, artist?.takeIf { it.isNotBlank() }).joinToString(" · "),
                        color = palette.secondary.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: VISUAL — Exact port of `theaestheticslyrics` `visual.ts`
 * One word at a time, with a matching icon or emoji ONLY when it has one.
 * ========================================================================= */

private const val VISUAL_POP_MS = 280f
private const val VISUAL_ICON_DELAY_MS = 70f
private const val VISUAL_ICON_POP_MS = 340f
private const val VISUAL_EXIT_MS = 240f
private const val VISUAL_PREVIEW_MS = 1_200L

@Composable
internal fun VisualStage(
    model: AestheticModel,
    songMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    motionFeel: AestheticMotionFeel,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val words = model.words
    if (words.isEmpty()) return
    val density = LocalDensity.current
    val statePair by remember(model, songMsState) {
        derivedStateOf {
            val t = songMsState.value
            val idx = activeWordIndex(model, t)
            if (idx >= 0) {
                idx.coerceIn(0, words.lastIndex) to false
            } else if (t >= words.first().startMs - VISUAL_PREVIEW_MS) {
                0 to true
            } else {
                -1 to false
            }
        }
    }
    val c = statePair.first
    val preview = statePair.second
    if (c !in words.indices) return

    val cur = words[c]
    val next = words.getOrNull(c + 1)
    val prev = if (!preview && c > 0) words[c - 1] else null
    val curIcon = remember(cur.text) { AestheticWordIcons.resolve(cur.text) }
    val prevIcon = remember(prev?.text) { prev?.let { AestheticWordIcons.resolve(it.text) } }

    val basePx = min(heightPx * (if (isWide) 0.175f else 0.135f), widthPx * (if (isWide) 0.135f else 0.155f)) * textScale
    val estW = basePx * max(1.8f, cur.text.length * 0.60f + (if (curIcon != null) 1.32f else 0f))
    val fit = if (estW > widthPx * 0.90f) (widthPx * 0.90f / estW).coerceIn(0.42f, 1f) else 1f
    val fontPx = basePx * fit
    val wordSp = with(density) { fontPx.toSp() }
    val iconDp = with(density) { (fontPx * 0.86f).toDp() }
    val gapDp = with(density) { (fontPx * 0.26f).toDp() }
    val prevEstW = if (prev != null) basePx * max(1.8f, prev.text.length * 0.60f + (if (prevIcon != null) 1.32f else 0f)) else 0f
    val prevFit = if (prev != null && prevEstW > widthPx * 0.90f) (widthPx * 0.90f / prevEstW).coerceIn(0.42f, 1f) else 1f
    val prevFontPx = basePx * prevFit
    val prevWordSp = with(density) { prevFontPx.toSp() }
    val prevIconDp = with(density) { (prevFontPx * 0.86f).toDp() }
    val prevGapDp = with(density) { (prevFontPx * 0.26f).toDp() }
    val speedMul = motionFeel.speedMul.coerceIn(0.75f, 1.35f)
    val topCenterBias = if (topClockActive) 0.58f else 0.50f

    Box(modifier.fillMaxSize()) {
        // Previous word lifts upward, shrinks slightly, blurs out, and fades over EXIT_MS (240ms)
        if (prev != null && animationsEnabled) {
            key(c - 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(prevGapDp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer {
                            val since = (songMsState.value - cur.startMs).coerceAtLeast(0L).toFloat()
                            val x = easeOutCubic(since / (VISUAL_EXIT_MS / speedMul))
                            if (x >= 1f) {
                                alpha = 0f
                                return@graphicsLayer
                            }
                            alpha = 1f - x
                            translationY = heightPx * topCenterBias - prevFontPx * 0.62f - 0.45f * prevFontPx * x
                            val s = 1f - 0.08f * x
                            scaleX = s
                            scaleY = s
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && x > 0.02f) {
                                val bp = (x * 6f * density.density).coerceIn(0.5f, 24f)
                                renderEffect = runCatching {
                                    RenderEffect.createBlurEffect(bp, bp, Shader.TileMode.DECAL).asComposeRenderEffect()
                                }.getOrNull()
                            } else {
                                renderEffect = null
                            }
                        },
                ) {
                    Text(
                        prev.text,
                        color = palette.lyric,
                        fontSize = prevWordSp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02f * prevWordSp.value).sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                    )
                    if (prevIcon != null) {
                        WordIconGlyph(ref = prevIcon, tint = palette.highlight, size = prevIconDp)
                    }
                }
            }
        }

        // Current word pops in (scale 0.6 -> 1 easeOutBack, lift 0.18em -> 0, blur 8px -> 0)
        key(c) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gapDp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val t = songMsState.value
                        val since = (t - cur.startMs).coerceAtLeast(0L).toFloat()
                        val idle = if (preview) 0f else (t - cur.endMs).toFloat()
                        val gapToNext = if (next != null) (next.startMs - t).toFloat() else Float.POSITIVE_INFINITY
                        val dim = clamp01((idle - 2500f) / 1500f) * clamp01((gapToNext - 400f) / 1200f)
                        val p = if (preview) 0f else if (animationsEnabled) clamp01(since / (VISUAL_POP_MS / speedMul)) else 1f
                        val e = easeOutCubic(p)
                        val previewFade = if (preview) clamp01((t - (cur.startMs - VISUAL_PREVIEW_MS)).toFloat() / 600f) else 1f
                        val s = if (preview) 0.90f else lerpFloat(0.60f, 1.0f, easeOutBack(p))
                        alpha = if (preview) 0.25f * previewFade else e * (1f - 0.60f * dim)
                        translationY = heightPx * topCenterBias - fontPx * 0.62f + (1f - e) * 0.18f * fontPx
                        scaleX = s
                        scaleY = s
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && animationsEnabled && e < 0.995f) {
                            val bp = ((1f - e) * 8f * density.density).coerceIn(0.5f, 28f)
                            renderEffect = runCatching {
                                RenderEffect.createBlurEffect(bp, bp, Shader.TileMode.DECAL).asComposeRenderEffect()
                            }.getOrNull()
                        } else {
                            renderEffect = null
                        }
                    },
            ) {
                Text(
                    cur.text,
                    color = if (preview) palette.secondary else palette.activeText,
                    fontSize = wordSp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02f * wordSp.value).sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = if (!preview && glow > 0.05f) {
                        TextStyle(shadow = Shadow(palette.highlight.copy(alpha = (0.55f * glow).coerceAtMost(0.85f)), blurRadius = 18f * glow))
                    } else TextStyle.Default,
                )
                if (curIcon != null) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            val since = (songMsState.value - cur.startMs).coerceAtLeast(0L).toFloat()
                            val q = if (preview) 0f else if (animationsEnabled) clamp01((since - VISUAL_ICON_DELAY_MS) / (VISUAL_ICON_POP_MS / speedMul)) else 1f
                            val qe = easeOutCubic(q)
                            val qs = easeOutBack(q).coerceAtLeast(0.01f)
                            alpha = qe
                            rotationZ = (1f - qe) * -14f
                            scaleX = qs
                            scaleY = qs
                        },
                    ) {
                        WordIconGlyph(ref = curIcon, tint = palette.highlight, size = iconDp)
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: CASCADES — Waterfall columns of drifting glowing lyric waves
 * ========================================================================= */

@Composable
internal fun CascadesStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val fontSp = (if (isWide) 28f else 24f).sp * textScale

    Box(modifier.clipToBounds()) {
        // Animated falling neon rain / cascade streaks
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f * motionFeel.speedMul else 0f
            val cols = if (isWide) 20 else 13
            for (c in 0 until cols) {
                val x = w * ((c + 0.5f) / cols)
                val speed = 0.22f + 0.18f * ((c * 37) % 10) / 10f
                val phase = (t * speed + c * 0.27f) % 1f
                val yHead = phase * (h + 220f) - 110f
                val len = 110f + 120f * ((c * 13) % 7) / 7f
                val col = if (c % 2 == 0) palette.highlight else palette.lyric
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, col.copy(alpha = (0.28f * glow).coerceAtMost(0.45f)), palette.activeText.copy(alpha = (0.42f * glow).coerceAtMost(0.65f))),
                        startY = yHead - len,
                        endY = yHead,
                    ),
                    start = Offset(x, yHead - len),
                    end = Offset(x, yHead),
                    strokeWidth = if (c % 3 == 0) 3.4f else 1.8f,
                    cap = StrokeCap.Round,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isWide) 0.80f else 0.90f)
                .align(Alignment.Center)
                .padding(top = if (topClockActive) 56.dp else 0.dp, bottom = if (isWide) 40.dp else 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            lines.getOrNull(a - 1)?.let { prev ->
                Text(prev.text, color = palette.secondary.copy(alpha = 0.34f), fontSize = fontSp * 0.68f, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier.graphicsLayer {
                    val age = (songMsState.value - line.startMs).coerceAtLeast(0L).toFloat()
                    val p = if (animationsEnabled) easeOutBack(age / 320f) else 1f
                    translationY = if (animationsEnabled) (1f - easeOutCubic(age / 280f)) * -26f else 0f
                    scaleX = lerpFloat(0.92f, 1f, p)
                    scaleY = lerpFloat(0.92f, 1f, p)
                    alpha = st.previewFade
                },
                contentAlignment = Alignment.Center,
            ) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.ExtraBold, lineHeightMul = 1.24f, fillMaxWidth = false)
                    }
                } else {
                    Text(
                        line.text.ifBlank { "♪" },
                        color = palette.activeText,
                        fontSize = fontSp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = fontSp * 1.24f,
                        style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.85f), blurRadius = 24f * glow)) else TextStyle.Default,
                    )
                }
            }
            lines.getOrNull(a + 1)?.let { next ->
                Text(next.text, color = palette.secondary.copy(alpha = 0.42f), fontSize = fontSp * 0.70f, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: PRISM — Rotating iridescent light shards & chromatic sweep
 * ========================================================================= */

@Composable
internal fun PrismStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val fontSp = (if (isWide) 30f else 25f).sp * textScale

    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val cx = w * 0.5f; val cy = h * (if (topClockActive) 0.56f else 0.50f)
            val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f * motionFeel.speedMul else 0f
            val baseR = min(w, h) * 0.56f
            // Rotating crystal light rays
            val shards = 6
            for (s in 0 until shards) {
                val angle = t * (9f + s * 2.1f) + s * 60f
                val col = when (s % 3) {
                    0 -> palette.highlight
                    1 -> palette.lyric
                    else -> palette.activeText
                }
                rotate(degrees = angle, pivot = Offset(cx, cy)) {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color.Transparent, col.copy(alpha = (0.14f * glow).coerceAtMost(0.24f)), Color.Transparent),
                            start = Offset(cx - baseR, cy),
                            end = Offset(cx + baseR, cy),
                        ),
                        topLeft = Offset(cx - baseR, cy - 38f - s * 8f),
                        size = Size(baseR * 2f, 76f + s * 16f),
                    )
                }
            }
            // Soft diagonal diamond prism outline
            rotate(degrees = t * 14f, pivot = Offset(cx, cy)) {
                val r = min(w, h) * 0.30f
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.85f, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r * 0.85f, cy)
                    close()
                }
                drawPath(path, palette.activeText.copy(alpha = 0.16f), style = Stroke(width = 2.2f))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isWide) 0.78f else 0.88f)
                .padding(top = if (topClockActive) 56.dp else 0.dp, bottom = if (isWide) 42.dp else 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.graphicsLayer {
                    val age = (songMsState.value - line.startMs).coerceAtLeast(0L).toFloat()
                    val p = if (animationsEnabled) easeOutBack(age / 300f) else 1f
                    scaleX = lerpFloat(0.88f, 1f, p)
                    scaleY = lerpFloat(0.88f, 1f, p)
                    alpha = st.previewFade
                },
                contentAlignment = Alignment.Center,
            ) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.Black, lineHeightMul = 1.22f, fillMaxWidth = false)
                    }
                } else {
                    Text(
                        line.text.ifBlank { "♪" },
                        color = palette.activeText,
                        fontSize = fontSp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        lineHeight = fontSp * 1.22f,
                        style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.85f), blurRadius = 22f * glow)) else TextStyle.Default,
                    )
                }
            }
            lines.getOrNull(a + 1)?.let { next ->
                Text(next.text, color = palette.secondary.copy(alpha = 0.45f), fontSize = fontSp * 0.62f, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: PULSE RINGS — Concentric shockwave rings firing on every word
 * ========================================================================= */

@Composable
internal fun PulseRingsStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val curWordIdx by remember(model, songMsState) { derivedStateOf { activeWordIndex(model, songMsState.value) } }
    val fontSp = (if (isWide) 29f else 24f).sp * textScale

    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val cx = w * 0.5f; val cy = h * (if (topClockActive) 0.56f else 0.50f)
            val maxR = max(w, h) * 0.58f
            val t = songMsState.value
            val wallSec = wallMsState.value.toFloat() / 1000f

            // Ambient breathing base rings
            for (r in 1..4) {
                val p = ((wallSec * 0.25f * motionFeel.speedMul + r * 0.25f) % 1f)
                val rad = p * maxR
                drawCircle(
                    color = palette.highlight.copy(alpha = ((1f - p) * 0.22f * glow).coerceAtMost(0.32f)),
                    radius = rad,
                    center = Offset(cx, cy),
                    style = Stroke(width = lerpFloat(3.5f, 1.0f, p)),
                )
            }
            // Explosive shockwave rings tied to the last 3 sung words!
            if (animationsEnabled && curWordIdx in model.words.indices) {
                for (offset in 0..2) {
                    val idx = curWordIdx - offset
                    if (idx !in model.words.indices) continue
                    val age = (t - model.words[idx].startMs).toFloat()
                    if (age in 0f..950f) {
                        val p = easeOutCubic(age / 950f)
                        val rad = lerpFloat(28f, maxR * 0.92f, p)
                        drawCircle(
                            color = (if (offset == 0) palette.activeText else palette.highlight).copy(alpha = (1f - p) * 0.45f),
                            radius = rad,
                            center = Offset(cx, cy),
                            style = Stroke(width = lerpFloat(6f, 1.2f, p)),
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isWide) 0.78f else 0.88f)
                .padding(top = if (topClockActive) 56.dp else 0.dp, bottom = if (isWide) 42.dp else 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.graphicsLayer {
                    val wAge = if (curWordIdx in model.words.indices) (songMsState.value - model.words[curWordIdx].startMs).coerceAtLeast(0L).toFloat() else 500f
                    val kick = if (animationsEnabled) 1f + 0.055f * (1f - easeOutCubic(wAge / 240f)) else 1f
                    scaleX = kick; scaleY = kick
                    alpha = st.previewFade
                },
                contentAlignment = Alignment.Center,
            ) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.ExtraBold, lineHeightMul = 1.22f, fillMaxWidth = false)
                    }
                } else {
                    Text(
                        line.text.ifBlank { "♪" },
                        color = palette.activeText,
                        fontSize = fontSp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = fontSp * 1.22f,
                        style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.85f), blurRadius = 22f * glow)) else TextStyle.Default,
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: STARDUST — Parallax bokeh nebula & glowing floating lyric
 * ========================================================================= */

@Composable
internal fun StardustStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val fontSp = (if (isWide) 28f else 24f).sp * textScale
    val orbs = remember {
        List(32) { i ->
            FloatArray(4) { j ->
                when (j) {
                    0 -> ((hashSigned(seedOf(i, 1, 7)) + 1f) * 0.5f)
                    1 -> ((hashSigned(seedOf(i, 2, 7)) + 1f) * 0.5f)
                    2 -> 0.06f + 0.16f * ((hashSigned(seedOf(i, 3, 7)) + 1f) * 0.5f)
                    else -> 8f + 34f * ((hashSigned(seedOf(i, 4, 7)) + 1f) * 0.5f)
                }
            }
        }
    }

    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f * motionFeel.speedMul else 0f
            orbs.forEachIndexed { idx, o ->
                val x = ((o[0] + sin(t * o[2] + idx) * 0.08f) * w)
                val y = (((o[1] - t * o[2] * 0.28f) % 1f + 1f) % 1f) * h
                val r = o[3] * (0.85f + 0.22f * sin(t * 1.3f + idx * 0.7f))
                val c = if (idx % 3 == 0) palette.highlight else if (idx % 3 == 1) palette.lyric else palette.activeText
                drawCircle(
                    Brush.radialGradient(listOf(c.copy(alpha = (0.28f * glow).coerceAtMost(0.42f)), Color.Transparent), Offset(x, y), r),
                    radius = r,
                    center = Offset(x, y),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isWide) 0.78f else 0.88f)
                .padding(top = if (topClockActive) 56.dp else 0.dp, bottom = if (isWide) 42.dp else 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            lines.getOrNull(a - 1)?.let { prev ->
                Text(prev.text, color = palette.secondary.copy(alpha = 0.34f), fontSize = fontSp * 0.66f, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier.graphicsLayer {
                    val age = (songMsState.value - line.startMs).coerceAtLeast(0L).toFloat()
                    val p = if (animationsEnabled) easeOutCubic(age / 340f) else 1f
                    translationY = if (animationsEnabled) lerpFloat(22f, 0f, p) + sin(wallMsState.value.toFloat() / 900f) * 4f else 0f
                    alpha = lerpFloat(0.2f, 1f, p) * st.previewFade
                },
                contentAlignment = Alignment.Center,
            ) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.ExtraBold, lineHeightMul = 1.24f, fillMaxWidth = false)
                    }
                } else {
                    Text(
                        line.text.ifBlank { "♪" },
                        color = palette.activeText,
                        fontSize = fontSp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = fontSp * 1.24f,
                        style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.8f), blurRadius = 22f * glow)) else TextStyle.Default,
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: WAVE RIBBON — Flowing sinusoidal ribbon spectrum behind lyrics
 * ========================================================================= */

@Composable
internal fun WaveRibbonStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val fontSp = (if (isWide) 28f else 24f).sp * textScale
    val curWordIdx by remember(model, songMsState) { derivedStateOf { activeWordIndex(model, songMsState.value) } }
    val path = remember { Path() }

    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val cy = h * (if (topClockActive) 0.56f else 0.50f)
            val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f * motionFeel.speedMul else 0f
            val wordEnergy = if (animationsEnabled && curWordIdx in model.words.indices) {
                val age = (songMsState.value - model.words[curWordIdx].startMs).coerceAtLeast(0L).toFloat()
                1f + 0.85f * (1f - easeOutCubic(age / 320f))
            } else 1f
            val ribbons = 5
            for (r in 0 until ribbons) {
                path.reset()
                val amp = (24f + r * 14f) * wordEnergy
                val freq = 1.6f + r * 0.45f
                val speed = 1.8f + r * 0.55f
                val steps = 56
                for (s in 0..steps) {
                    val u = s.toFloat() / steps
                    val x = u * w
                    val env = sin(u * PI.toFloat())
                    val y = cy + sin(u * freq * 2f * PI.toFloat() + t * speed + r * 0.8f) * amp * env
                    if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                val col = when (r % 3) {
                    0 -> palette.highlight
                    1 -> palette.lyric
                    else -> palette.activeText
                }
                drawPath(
                    path,
                    color = col.copy(alpha = ((0.18f + 0.10f * r / ribbons) * glow).coerceAtMost(0.55f)),
                    style = Stroke(width = 2.6f + (ribbons - r) * 1.4f, cap = StrokeCap.Round),
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth(if (isWide) 0.78f else 0.88f)
                .padding(top = if (topClockActive) 56.dp else 0.dp, bottom = if (isWide) 42.dp else 88.dp)
                .graphicsLayer {
                    val age = (songMsState.value - line.startMs).coerceAtLeast(0L).toFloat()
                    val p = if (animationsEnabled) easeOutBack(age / 300f) else 1f
                    scaleX = lerpFloat(0.92f, 1f, p)
                    scaleY = lerpFloat(0.92f, 1f, p)
                    alpha = st.previewFade
                },
            contentAlignment = Alignment.Center,
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.ExtraBold, lineHeightMul = 1.24f, fillMaxWidth = false)
                }
            } else {
                Text(
                    line.text.ifBlank { "♪" },
                    color = palette.activeText,
                    fontSize = fontSp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = fontSp * 1.24f,
                    style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.85f), blurRadius = 22f * glow)) else TextStyle.Default,
                )
            }
        }
    }
}

/* =========================================================================
 * UPGRADED TEMPLATE: REFLECTION — Live animated water reflection!
 * (mirrors the exact same live MainLyricsText animation with rippling waves)
 * ========================================================================= */

@Composable
internal fun WaterMirrorStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val curWordIdx by remember(model, songMsState) { derivedStateOf { activeWordIndex(model, songMsState.value) } }
    val fontSp = (if (isWide) 28f else 25f).sp * textScale
    val density = LocalDensity.current

    val waterBlur = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val px = with(density) { 1.4.dp.toPx() }
                val py = with(density) { 2.8.dp.toPx() }
                RenderEffect.createBlurEffect(px, py, Shader.TileMode.DECAL).asComposeRenderEffect()
            }.getOrNull()
        } else null
    }
    val waterFadeMask = remember {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.45f to Color.Black.copy(alpha = 0.36f),
            1.0f to Color.Black.copy(alpha = 0.80f),
        )
    }

    @Composable
    fun LyricContent(isReflection: Boolean) {
        if (useMainAnim && line.words.isNotEmpty()) {
            key(a, line.startMs, isReflection) {
                MainLyricsText(
                    line = line,
                    songMsState = songMsState,
                    preview = st.preview,
                    lyricAnim = lyricAnim,
                    motionFeel = motionFeel,
                    glow = if (isReflection) glow * 0.7f else glow,
                    color = palette.activeText,
                    fontSp = fontSp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeightMul = 1.22f,
                    fillMaxWidth = false,
                )
            }
        } else {
            Text(
                line.text.ifBlank { "♪" },
                color = palette.activeText,
                fontSize = fontSp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                lineHeight = fontSp * 1.22f,
                style = if (glow > 0.05f) {
                    TextStyle(shadow = Shadow(palette.activeText.copy(alpha = if (isReflection) 0.45f else 0.72f), blurRadius = 20f * glow))
                } else TextStyle.Default,
            )
        }
    }

    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth(if (isWide) 0.78f else 0.88f)
                .padding(top = if (topClockActive) 56.dp else 0.dp, bottom = if (isWide) 48.dp else 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Main live animated lyric above the water
            Box(
                Modifier.graphicsLayer {
                    val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (260f / motionFeel.speedMul))
                    alpha = lerpFloat(0.2f, 1f, p) * st.previewFade
                    translationY = (1f - p) * 12f
                },
                contentAlignment = Alignment.Center,
            ) {
                LyricContent(isReflection = false)
            }

            // Shimmering water horizon line with expanding droplet ripples on every word!
            Spacer(Modifier.height(6.dp))
            Canvas(Modifier.fillMaxWidth(0.92f).height(14.dp)) {
                val w = size.width; val cy = size.height * 0.5f
                val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f * motionFeel.speedMul else 0f
                // Subtle glossy surface sheen
                drawLine(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, palette.activeText.copy(alpha = 0.52f), Color.Transparent)),
                    start = Offset(0f, cy),
                    end = Offset(w, cy),
                    strokeWidth = 2.0f,
                )
                // Moving horizontal water sparkle streaks
                for (s in 0 until 6) {
                    val u = ((s * 0.19f + t * 0.08f * (if (s % 2 == 0) 1f else -1f)) % 1f + 1f) % 1f
                    val segW = w * (0.08f + 0.05f * (s % 3))
                    val sx = u * w - segW * 0.5f
                    drawLine(
                        color = palette.highlight.copy(alpha = 0.34f * (0.5f + 0.5f * sin(t * 2.5f + s))),
                        start = Offset(sx, cy + (s - 2.5f) * 1.4f),
                        end = Offset(sx + segW, cy + (s - 2.5f) * 1.4f),
                        strokeWidth = 1.4f,
                        cap = StrokeCap.Round,
                    )
                }
                // Expanding elliptical droplet ripple on active word onset
                if (animationsEnabled && curWordIdx in model.words.indices) {
                    val age = (songMsState.value - model.words[curWordIdx].startMs).toFloat()
                    if (age in 0f..750f) {
                        val p = easeOutCubic(age / 750f)
                        val rx = lerpFloat(16f, w * 0.42f, p)
                        val ry = lerpFloat(2f, 6.5f, p)
                        drawOval(
                            color = palette.activeText.copy(alpha = (1f - p) * 0.42f),
                            topLeft = Offset(w * 0.5f - rx, cy - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = lerpFloat(2.2f, 0.7f, p)),
                        )
                    }
                }
            }

            // Inverted live animated water reflection with sinusoidal ripple sway + depth fade!
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f * motionFeel.speedMul else 0f
                        val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (260f / motionFeel.speedMul))
                        val swayX = if (animationsEnabled) sin(t * 2.6f) * 5.5f * density.density else 0f
                        val rippleSkew = if (animationsEnabled) sin(t * 1.9f + 0.6f) * 0.018f else 0f
                        val rippleY = if (animationsEnabled) -0.84f + 0.045f * sin(t * 3.1f) else -0.84f
                        scaleX = 1f + rippleSkew
                        scaleY = rippleY
                        translationX = swayX
                        translationY = -(1f - p) * 10f
                        alpha = lerpFloat(0.14f, 0.52f, p) * st.previewFade
                        renderEffect = waterBlur
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        // Animated horizontal water shimmer bands sliding down the reflection
                        val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f * motionFeel.speedMul else 0f
                        val bands = 5
                        for (b in 0 until bands) {
                            val by = (((b.toFloat() / bands) + t * 0.22f) % 1f) * size.height
                            drawRect(
                                color = palette.highlight.copy(alpha = 0.09f),
                                topLeft = Offset(0f, by),
                                size = Size(size.width, 4f),
                            )
                        }
                        drawRect(brush = waterFadeMask, blendMode = BlendMode.DstIn)
                    },
                contentAlignment = Alignment.Center,
            ) {
                LyricContent(isReflection = true)
            }
        }
    }
}
