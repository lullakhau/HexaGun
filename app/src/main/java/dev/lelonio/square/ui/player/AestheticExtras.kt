package dev.lelonio.square.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.lelonio.square.ui.components.Artwork
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/* =========================================================================
 * ENUMS & TYPOGRAPHY OVERRIDE LOCAL
 * ========================================================================= */

enum class AestheticCinemaMedia(val label: String) {
    AUTO("Auto"),
    ART("Art"),
    CANVAS("Canvas"),
    VIDEO("Video"),
}

enum class AestheticLyricFont(val label: String) {
    DEFAULT("Default"),
    SERIF("Serif"),
    MONO("Mono"),
    ITALIC("Italic"),
}

enum class AestheticLyricWeight(val label: String, val weight: FontWeight) {
    MEDIUM("Medium", FontWeight.Medium),
    SEMIBOLD("SemiBold", FontWeight.SemiBold),
    BOLD("Bold", FontWeight.Bold),
    BLACK("Black", FontWeight.Black),
}

@Immutable
internal data class AestheticTypeStyle(
    val font: AestheticLyricFont = AestheticLyricFont.DEFAULT,
    val weight: AestheticLyricWeight? = null,
    val letterSpacingEm: Float = 0f,
)

internal val LocalAestheticTypeStyle = compositionLocalOf { AestheticTypeStyle() }

/* =========================================================================
 * CUSTOM BACKGROUND FILE STORAGE (persisted inside app filesDir)
 * ========================================================================= */

internal object CustomBgStorage {
    private const val FILE_NAME = "aesthetic_custom_bg.jpg"
    private const val MAX_DIM_PX = 1920

    fun fileFor(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean = fileFor(context).let { it.exists() && it.length() > 0L }

    suspend fun saveFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > MAX_DIM_PX) sampleSize *= 2

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching false

            val scale = min(1f, MAX_DIM_PX.toFloat() / max(decoded.width, decoded.height).toFloat())
            val finalBmp = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).roundToInt().coerceAtLeast(1),
                    (decoded.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            val target = fileFor(context)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            FileOutputStream(tmp).use { out ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (finalBmp !== decoded && !decoded.isRecycled) decoded.recycle()
            if (!finalBmp.isRecycled) finalBmp.recycle()
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }

    suspend fun loadBitmap(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        val f = fileFor(context)
        if (!f.exists() || f.length() <= 0L) return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxDim / sample > 1600) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(f.absolutePath, opts)
        }.getOrNull()
    }

    fun delete(context: Context) {
        runCatching { fileFor(context).delete() }
    }
}

/* =========================================================================
 * UNIFIED BACKGROUND RENDERER (Custom, Album Blur, Mesh, Aura, Stars, Black)
 * ========================================================================= */

@Composable
internal fun AestheticBackgroundLayer(
    bgMode: AestheticBgMode,
    palette: AestheticPalette,
    artworkUrl: String?,
    customBgVersion: Long,
    bgBlur: Float,
    bgDim: Float,
    bgOpacity: Float,
    bgScale: Float,
    bgSaturation: Float,
    bgVignette: Float,
    bgTint: Float,
    bgKenBurns: Boolean,
    animationsEnabled: Boolean,
    isPlaying: Boolean,
    wallMsState: State<Long>,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = LocalDensity.current

    val blurEffect = remember(bgBlur, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bgBlur > 0.5f) {
            runCatching {
                val px = with(density) { bgBlur.dp.toPx() }.coerceIn(1f, 120f)
                RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
            }.getOrNull()
        } else {
            null
        }
    }

    val satFilter = remember(bgSaturation) {
        if (abs(bgSaturation - 1f) < 0.02f) null
        else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(bgSaturation.coerceIn(0f, 1.8f)) })
    }

    var customBmp by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(bgMode, customBgVersion) {
        customBmp = if (bgMode == AestheticBgMode.CUSTOM) CustomBgStorage.loadBitmap(context) else null
    }
    val customImageBitmap = remember(customBmp) { customBmp?.asImageBitmap() }

    val motionModifier = Modifier.graphicsLayer {
        val drift = bgKenBurns && animationsEnabled && isPlaying
        val t = wallMsState.value.toFloat() / 1000f
        val kbScale = if (drift) 1f + 0.055f * (0.5f + 0.5f * sin(t * 0.14f)) else 1f
        val totalScale = (bgScale.coerceIn(1f, 1.8f) * kbScale)
        scaleX = totalScale
        scaleY = totalScale
        if (drift) {
            translationX = size.width * 0.018f * sin(t * 0.09f)
            translationY = size.height * 0.014f * cos(t * 0.11f)
        }
        alpha = bgOpacity.coerceIn(0.15f, 1f)
        renderEffect = blurEffect
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (bgMode) {
            AestheticBgMode.BLACK -> Unit
            AestheticBgMode.AURA -> Canvas(Modifier.fillMaxSize()) {
                val t = wallMsState.value.toFloat() / 1000f
                val cx = size.width * (0.55f + 0.14f * sin(t * 0.18f))
                val cy = size.height * (0.52f + 0.08f * sin(t * 0.13f + 1.2f))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(palette.highlight.copy(alpha = 0.24f), palette.lyric.copy(alpha = 0.09f), Color.Black),
                        center = Offset(cx, cy),
                        radius = max(size.width, size.height) * 0.80f,
                    ),
                )
            }
            AestheticBgMode.STARS -> {
                val stars = remember {
                    List(110) { s ->
                        val ux = (hashFloat(s * 7919 + 1) + 1f) / 2f
                        val uy = (hashFloat(s * 104_729 + 2) + 1f) / 2f
                        val ba = 0.15f + 0.50f * ((hashFloat(s * 1_299_709 + 3) + 1f) / 2f)
                        Triple(ux, uy, ba)
                    }
                }
                Canvas(Modifier.fillMaxSize()) {
                    val t = wallMsState.value.toFloat() / 1000f
                    stars.forEachIndexed { idx, (ux, uy, baseA) ->
                        val tw = if (animationsEnabled) 0.55f + 0.45f * sin(t * 0.9f + idx * 0.7f) else 0.85f
                        drawCircle(
                            palette.secondary.copy(alpha = baseA * tw),
                            1.3f + (idx % 3) * 0.75f,
                            Offset(ux * size.width, uy * size.height),
                        )
                    }
                }
            }
            AestheticBgMode.GRADIENT -> Canvas(Modifier.fillMaxSize()) {
                val t = if (animationsEnabled) wallMsState.value.toFloat() / 1000f else 0f
                val r = max(size.width, size.height) * 0.72f
                drawRect(
                    Brush.radialGradient(
                        listOf(palette.highlight.copy(alpha = 0.36f), Color.Transparent),
                        Offset(size.width * (0.28f + 0.16f * sin(t * 0.19f)), size.height * (0.26f + 0.10f * cos(t * 0.14f))),
                        r,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(palette.lyric.copy(alpha = 0.30f), Color.Transparent),
                        Offset(size.width * (0.74f + 0.14f * cos(t * 0.16f)), size.height * (0.72f + 0.12f * sin(t * 0.13f))),
                        r * 0.95f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(palette.secondary.copy(alpha = 0.18f), Color.Transparent),
                        Offset(size.width * (0.50f + 0.12f * sin(t * 0.11f + 2f)), size.height * (0.52f + 0.10f * cos(t * 0.17f))),
                        r * 0.85f,
                    ),
                )
            }
            AestheticBgMode.ALBUM_BLUR -> {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = satFilter,
                        modifier = Modifier.fillMaxSize().then(motionModifier),
                    )
                }
            }
            AestheticBgMode.CUSTOM -> {
                if (customImageBitmap != null) {
                    Image(
                        bitmap = customImageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = satFilter,
                        modifier = Modifier.fillMaxSize().then(motionModifier),
                    )
                } else if (!artworkUrl.isNullOrBlank()) {
                    // Graceful fallback until user picks a custom image
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = satFilter,
                        modifier = Modifier.fillMaxSize().then(motionModifier),
                    )
                }
            }
        }

        // Theme color tint wash
        if (bgMode != AestheticBgMode.BLACK && bgTint > 0.01f) {
            Box(Modifier.fillMaxSize().background(palette.highlight.copy(alpha = bgTint.coerceIn(0f, 0.6f))))
        }

        // Dim / contrast scrim (stronger slightly on pre-S when blur RenderEffect isn't available)
        val dimAlpha = if (bgMode == AestheticBgMode.BLACK) 0f else {
            val preSBoost = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && (bgMode == AestheticBgMode.CUSTOM || bgMode == AestheticBgMode.ALBUM_BLUR) && bgBlur > 6f) 0.16f else 0f
            (bgDim + preSBoost).coerceIn(0f, 0.92f)
        }
        if (dimAlpha > 0.01f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
        }

        // Soft cinematic edge vignette
        if (bgMode != AestheticBgMode.BLACK && bgVignette > 0.01f) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.15f * bgVignette),
                            1.0f to Color.Black.copy(alpha = (0.85f * bgVignette).coerceAtMost(0.92f)),
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = max(size.width, size.height) * 0.72f,
                    ),
                )
            }
        }
    }
}

private fun hashFloat(seed: Int): Float {
    var x = seed * 0x45d9f3b
    x = ((x ushr 16) xor x) * 0x45d9f3b
    x = (x ushr 16) xor x
    return ((x and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()) * 2f - 1f
}

/* =========================================================================
 * TEMPLATE 21: HORIZON — Glowing horizon line & pulsing waveform bars
 * ========================================================================= */
@Composable
internal fun HorizonStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    isPlaying: Boolean,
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
    val nextLine = lines.getOrNull(a + 1)
    val fontSp = (if (isWide) 28f else 25f).sp * textScale

    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val t = if (animationsEnabled && isPlaying) wallMsState.value.toFloat() / 1000f else 0f
            val horizonY = size.height * (if (topClockActive) 0.62f else 0.58f)
            // Soft sunrise halo above horizon
            drawCircle(
                Brush.radialGradient(
                    listOf(palette.highlight.copy(alpha = (0.28f * glow).coerceAtMost(0.45f)), Color.Transparent),
                    Offset(size.width * 0.5f, horizonY),
                    size.width * 0.60f,
                ),
                radius = size.width * 0.60f,
                center = Offset(size.width * 0.5f, horizonY),
            )
            // Horizon line
            drawLine(
                Brush.horizontalGradient(listOf(Color.Transparent, palette.activeText.copy(alpha = 0.65f), Color.Transparent)),
                start = Offset(size.width * 0.08f, horizonY),
                end = Offset(size.width * 0.92f, horizonY),
                strokeWidth = 2.5f,
            )
            // Minimal mirrored wave ticks
            val count = if (isWide) 44 else 28
            val span = size.width * 0.72f
            val startX = (size.width - span) * 0.5f
            val step = span / (count - 1).coerceAtLeast(1)
            for (i in 0 until count) {
                val edge = sin(PI.toFloat() * i / (count - 1).coerceAtLeast(1))
                val wave = 0.25f + 0.75f * abs(sin(t * 2.4f + i * 0.42f) * cos(t * 1.1f - i * 0.17f))
                val amp = edge * wave * (if (isWide) 36f else 28f) * (if (isPlaying) 1f else 0.3f)
                val x = startX + i * step
                drawLine(
                    palette.activeText.copy(alpha = 0.38f * edge + 0.12f),
                    Offset(x, horizonY - amp),
                    Offset(x, horizonY + amp * 0.45f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
        }
        Column(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth(if (isWide) 0.80f else 0.86f)
                .padding(top = if (topClockActive) 18.dp else 0.dp, bottom = if (isWide) 60.dp else 110.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            Box(
                Modifier.graphicsLayer {
                    val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (280f / motionFeel.speedMul))
                    alpha = lerpFloat(0.25f, 1f, p) * st.previewFade
                    translationY = (1f - p) * 14f
                },
                contentAlignment = Alignment.Center,
            ) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.Bold, lineHeightMul = 1.24f, fillMaxWidth = false)
                    }
                } else {
                    Text(
                        line.text.ifBlank { "♪" },
                        color = palette.activeText,
                        fontSize = fontSp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = fontSp * 1.24f,
                        style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.activeText.copy(alpha = 0.65f), blurRadius = 18f * glow)) else TextStyle.Default,
                    )
                }
            }
            if (nextLine != null && nextLine.text.isNotBlank()) {
                Text(
                    nextLine.text,
                    color = Color.White.copy(alpha = 0.36f),
                    fontSize = (fontSp.value * 0.58f).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 22: GLASS CARD — Floating frosted lyric card with album badge
 * ========================================================================= */
@Composable
internal fun GlassCardStage(
    model: AestheticModel,
    songMsState: State<Long>,
    durationMs: Long,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    title: String?,
    artist: String?,
    artworkUrl: String?,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val nextLine = lines.getOrNull(a + 1)
    val fontSp = (if (isWide) 24f else 21f).sp * textScale

    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .padding(
                    top = if (topClockActive) 110.dp else 20.dp,
                    bottom = if (isWide) 56.dp else 110.dp,
                    start = 24.dp,
                    end = 24.dp,
                )
                .fillMaxWidth(if (isWide) 0.72f else 0.94f)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.42f))))
                .border(1.dp, Brush.linearGradient(listOf(palette.activeText.copy(alpha = 0.42f), Color.White.copy(alpha = 0.10f))), RoundedCornerShape(28.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!artworkUrl.isNullOrBlank()) {
                    Artwork(url = artworkUrl, title = title.orEmpty(), corner = 10.dp, modifier = Modifier.size(42.dp))
                } else {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(palette.highlight.copy(alpha = 0.35f)))
                }
                Column(Modifier.weight(1f)) {
                    Text(title.orEmpty().ifBlank { "Now Playing" }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!artist.isNullOrBlank()) {
                        Text(artist, color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(formatClockMs(songMsState.value), color = palette.activeText.copy(alpha = 0.8f), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
            Box(
                Modifier.fillMaxWidth().graphicsLayer {
                    val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (240f / motionFeel.speedMul))
                    alpha = lerpFloat(0.2f, 1f, p) * st.previewFade
                    translationY = (1f - p) * 10f
                },
            ) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.ExtraBold, lineHeightMul = 1.24f, fillMaxWidth = true)
                    }
                } else {
                    Text(line.text.ifBlank { "♪" }, color = palette.activeText, fontSize = fontSp, fontWeight = FontWeight.ExtraBold, lineHeight = fontSp * 1.24f)
                }
            }
            if (nextLine != null && nextLine.text.isNotBlank()) {
                Text(nextLine.text, color = Color.White.copy(alpha = 0.42f), fontSize = (fontSp.value * 0.64f).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (durationMs > 0L) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.14f))) {
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            scaleX = (songMsState.value.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }.background(palette.activeText),
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 23: KINETIC — Oversized editorial index + alternating alignment
 * ========================================================================= */
@Composable
internal fun KineticStage(
    model: AestheticModel,
    songMsState: State<Long>,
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
    val prevLine = lines.getOrNull(a - 1)
    val nextLine = lines.getOrNull(a + 1)
    val alignRight = a % 2 == 1
    val fontSp = (if (isWide) 32f else 28f).sp * textScale

    Box(modifier.padding(horizontal = 24.dp)) {
        // Oversized translucent index number behind active lyric
        Text(
            String.format(java.util.Locale.US, "%02d", (a + 1) % 100),
            color = palette.highlight.copy(alpha = 0.14f),
            fontSize = (if (isWide) 150f else 132f).sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(if (alignRight) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(bottom = if (isWide) 30.dp else 80.dp),
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(top = if (topClockActive) 70.dp else 0.dp, bottom = if (isWide) 52.dp else 100.dp),
            horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (prevLine != null && prevLine.text.isNotBlank()) {
                Text(
                    prevLine.text,
                    color = palette.activeText.copy(alpha = 0.28f),
                    fontSize = (fontSp.value * 0.56f).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (alignRight) TextAlign.End else TextAlign.Start,
                )
            }
            Box(
                Modifier.graphicsLayer {
                    val p = if (!animationsEnabled || st.preview) 1f else easeOutBack((songMsState.value - line.startMs).toFloat() / (340f / motionFeel.speedMul))
                    alpha = clamp01(p) * st.previewFade
                    val dir = if (alignRight) 1f else -1f
                    translationX = dir * (1f - clamp01(p)) * 34f
                    scaleX = lerpFloat(0.92f, 1f, clamp01(p))
                    scaleY = lerpFloat(0.92f, 1f, clamp01(p))
                    transformOrigin = if (alignRight) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
                },
            ) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.Black, lineHeightMul = 1.18f, oppositeAligned = alignRight, fillMaxWidth = false)
                    }
                } else {
                    Text(
                        line.text.ifBlank { "♪" },
                        color = palette.activeText,
                        fontSize = fontSp,
                        fontWeight = FontWeight.Black,
                        lineHeight = fontSp * 1.18f,
                        textAlign = if (alignRight) TextAlign.End else TextAlign.Start,
                    )
                }
            }
            if (nextLine != null && nextLine.text.isNotBlank()) {
                Text(
                    nextLine.text,
                    color = Color.White.copy(alpha = 0.34f),
                    fontSize = (fontSp.value * 0.56f).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (alignRight) TextAlign.End else TextAlign.Start,
                )
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 24: ORBIT — Concentric glowing planetary rings around lyric
 * ========================================================================= */
@Composable
internal fun OrbitStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    isPlaying: Boolean,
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
    val fontSp = (if (isWide) 26f else 23f).sp * textScale

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = if (animationsEnabled && isPlaying) wallMsState.value.toFloat() / 1000f else 0f
            val center = Offset(size.width * 0.5f, size.height * (if (topClockActive) 0.54f else 0.50f))
            val baseR = min(size.width, size.height) * 0.28f
            for (ring in 0..2) {
                val r = baseR * (0.85f + ring * 0.32f)
                drawCircle(
                    color = (if (ring == 0) palette.activeText else palette.highlight).copy(alpha = (0.20f - ring * 0.045f) * glow.coerceIn(0.4f, 1.8f)),
                    radius = r,
                    center = center,
                    style = Stroke(width = if (ring == 0) 2.5f else 1.5f),
                )
                val speed = (if (ring % 2 == 0) 1f else -1f) * (0.45f - ring * 0.1f)
                val angle = t * speed + ring * 2.1f
                val dot = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
                drawCircle(palette.activeText.copy(alpha = 0.35f * glow.coerceIn(0.4f, 1.6f)), radius = 12f - ring * 2f, center = dot)
                drawCircle(palette.activeText, radius = 4.5f - ring * 0.7f, center = dot)
            }
        }
        Box(
            Modifier
                .fillMaxWidth(if (isWide) 0.74f else 0.84f)
                .padding(top = if (topClockActive) 40.dp else 0.dp, bottom = if (isWide) 20.dp else 40.dp)
                .graphicsLayer {
                    val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (280f / motionFeel.speedMul))
                    alpha = lerpFloat(0.2f, 1f, p) * st.previewFade
                    val s = lerpFloat(0.95f, 1f, p)
                    scaleX = s; scaleY = s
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
                )
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 25: TRANSCRIPT — Monospace timestamped live roll
 * ========================================================================= */
@Composable
internal fun TranscriptStage(
    model: AestheticModel,
    songMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val fontSp = (if (isWide) 17f else 15f).sp * textScale
    val lo = max(0, a - 3)
    val hi = min(lines.lastIndex, a + 3)

    Column(
        modifier
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = if (topClockActive) 136.dp else 28.dp,
                bottom = if (isWide) 64.dp else 118.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        for (i in lo..hi) {
            key(i) {
                val line = lines[i]
                val isCur = i == a
                val isPast = i < a
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCur) palette.activeText.copy(alpha = 0.14f) else Color.Transparent)
                        .border(if (isCur) 1.dp else 0.dp, if (isCur) palette.activeText.copy(alpha = 0.38f) else Color.Transparent, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = if (isCur) 10.dp else 6.dp)
                        .alpha(if (isCur) 1f else max(0.24f, 0.72f - abs(i - a) * 0.16f)),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "[${formatClockMs(line.startMs)}]",
                        color = if (isCur) palette.activeText else palette.secondary.copy(alpha = 0.65f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = (fontSp.value * 0.78f).sp,
                        fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    if (isCur && useMainAnim && line.words.isNotEmpty()) {
                        Box(Modifier.weight(1f)) {
                            MainLyricsText(line, songMsState, st.preview, lyricAnim, motionFeel, glow, palette.activeText, fontSp, FontWeight.Bold, fontFamily = FontFamily.Monospace, lineHeightMul = 1.3f, fillMaxWidth = true)
                        }
                    } else {
                        Text(
                            line.text.ifBlank { "♪" },
                            color = if (isPast) palette.activeText.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSp,
                            fontWeight = if (isCur) FontWeight.Bold else FontWeight.Normal,
                            lineHeight = fontSp * 1.3f,
                            maxLines = if (isCur) 4 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 26: REFLECTION — Glowing lyric above blurred mirror reflection
 * ========================================================================= */
@Composable
internal fun MirrorStage(
    model: AestheticModel,
    songMsState: State<Long>,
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
    val fontSp = (if (isWide) 28f else 25f).sp * textScale
    val density = LocalDensity.current
    val mirrorBlur = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val px = with(density) { 2.4.dp.toPx() }
            RenderEffect.createBlurEffect(px, px, Shader.TileMode.DECAL).asComposeRenderEffect()
        } else null
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth(if (isWide) 0.78f else 0.88f)
                .padding(top = if (topClockActive) 56.dp else 0.dp, bottom = if (isWide) 48.dp else 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.graphicsLayer {
                    val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (260f / motionFeel.speedMul))
                    alpha = lerpFloat(0.2f, 1f, p) * st.previewFade
                    translationY = (1f - p) * 12f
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
                        style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.activeText.copy(alpha = 0.7f), blurRadius = 20f * glow)) else TextStyle.Default,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth(0.75f).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, palette.activeText.copy(alpha = 0.45f), Color.Transparent))))
            Spacer(Modifier.height(4.dp))
            Text(
                line.text.ifBlank { "♪" },
                color = palette.activeText.copy(alpha = 0.28f),
                fontSize = fontSp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                lineHeight = fontSp * 1.22f,
                modifier = Modifier.graphicsLayer {
                    scaleY = -0.82f
                    alpha = 0.34f * st.previewFade
                    renderEffect = mirrorBlur
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                },
            )
        }
    }
}
