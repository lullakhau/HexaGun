package dev.lelonio.square.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.media.AudioManager
import android.os.Build
import android.text.format.DateFormat
import android.view.KeyEvent
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.layout.ContentScale
import androidx.media3.common.Player
import coil.compose.AsyncImage
import dev.lelonio.square.data.CanvasClip
import dev.lelonio.square.playback.AdaptivePlaybackBridge
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Pause
import com.adamglin.phosphoricons.fill.Play
import com.adamglin.phosphoricons.fill.SkipBack
import com.adamglin.phosphoricons.fill.SkipForward
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.DeviceRotate
import com.adamglin.phosphoricons.regular.Gear
import com.adamglin.phosphoricons.regular.MusicNotes
import com.adamglin.phosphoricons.regular.Sparkle
import com.adamglin.phosphoricons.regular.X
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lelonio.square.R
import dev.lelonio.square.SquareApplication
import dev.lelonio.square.data.LyricLine
import dev.lelonio.square.data.LyricWord
import dev.lelonio.square.data.Lyrics
import dev.lelonio.square.data.PreferencesStore.LyricsColorMode
import dev.lelonio.square.data.PreferencesStore.LyricsSyncMode
import dev.lelonio.square.ui.components.Artwork
import dev.lelonio.square.ui.haptics.FluidHapticEvent
import dev.lelonio.square.ui.haptics.rememberFluidHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 11 showcase templates: the 7 theaestheticslyrics styles plus Notifications,
 * Typewriter, Neon, and SplitCard.
 */
enum class AestheticLyricsStyle(val label: String, val subtitle: String) {
    CASCADES("Cascades", "Falling liquid light cascades"),
    CINEMA("Cinema", "Letterbox movie subtitle bars"),
    CODE("Code", "Editor typing lyrics live"),
    CONSTELLATION("Constellation", "Comet racing between stars"),
    FISHEYE("Fisheye", "Curved convex glass lens"),
    DUAL_FOCUS("Focus Split", "Hero line + soft next preview"),
    GLASS_CARD("Glass Card", "Floating frosted card with art badge"),
    KINETIC("Kinetic", "Editorial index & alternating punch"),
    LINES("Lines", "Glowing karaoke sheet"),
    MAGAZINE("Magazine", "Editorial poster & serif quotes"),
    MESSAGES("Messages", "Chat bubbles & typing dots"),
    NOTIFICATIONS("Notifications", "Sleek iOS banners sliding away"),
    SPLIT_CARD("Poster", "Album art & live lyric card"),
    PRISM("Prism", "Rotating crystal light shards"),
    PULSE_RINGS("Pulse Rings", "Shockwave rings on every word"),
    PULSE_WAVE("Pulse Wave", "Live equalizer bars behind lyrics"),
    MIRROR("Reflection", "Live lyric over rippling water"),
    SHIP("Ship", "3D drifting word wall"),
    SLOT("Slot", "Spinning slot-machine reels"),
    STARDUST("Stardust", "Parallax bokeh nebula & glow"),
    STOCK("Stock", "Main lyrics tab view & animation"),
    TRANSCRIPT("Transcript", "Monospace timestamped live roll"),
    TYPEWRITER("Typewriter", "Minimal cinema typing"),
    VINYL("Vinyl", "Spinning record & glowing lyric"),
    VISUAL("Visual", "Big word + popping icon glyph"),
    WAVE_RIBBON("Wave Ribbon", "Flowing sinusoidal light ribbons");

    val hasVisualVariant: Boolean
        get() = this == CODE || this == FISHEYE || this == MESSAGES

    companion object {
        /** Curated picker order: core theaestheticslyrics showcase first, then cinematic & atmospheric styles. */
        val orderedForPicker: List<AestheticLyricsStyle> = listOf(
            // Core theaestheticslyrics showcase
            SHIP, VISUAL, FISHEYE, LINES, CODE, MESSAGES, CONSTELLATION, SLOT,
            // Featured & cinematic
            STOCK, CINEMA, MIRROR, NOTIFICATIONS, VINYL, TYPEWRITER,
            // Atmospheric & editorial
            SPLIT_CARD, MAGAZINE, DUAL_FOCUS, GLASS_CARD, KINETIC, TRANSCRIPT,
            PULSE_WAVE, PULSE_RINGS, WAVE_RIBBON, PRISM, CASCADES, STARDUST,
        )
    }
}

enum class AestheticClockStyle(val label: String) {
    CLASSIC("Classic"),
    STACKED("Stacked"),
    MINIMAL("Minimal"),
    CORNER("Corner"),
    NEON("Neon"),
    SERIF("Serif"),
    FLIP("Flip"),
    MONO("Mono"),
    OUTLINE("Thin"),
    GLASS_PILL("Glass Pill"),
    MATRIX("Matrix"),
    DUAL_TONE("Dual Tone"),
}

enum class AestheticClockAnim(val label: String) {
    NONE("Static"),
    BREATHE("Breathe"),
    GLIDE("Glide"),
    FLIP_TICK("Tick Pop"),
    HEARTBEAT("Pulse"),
}

enum class AestheticClockColor(val label: String) {
    WHITE("White"),
    ACCENT("Accent"),
    LYRIC("Lyric"),
}

enum class AestheticHourFormat(val label: String) {
    AUTO("Auto"),
    H12("12h"),
    H24("24h"),
}

enum class AestheticBgMode(val label: String) {
    BLACK("Pure Black"),
    AURA("Ambient Aura"),
    STARS("Starfield"),
    ALBUM_BLUR("Album Art"),
    GRADIENT("Mesh"),
    CUSTOM("Custom"),
}

enum class NotificationSwipe(val label: String) {
    RIGHT("Right"),
    LEFT("Left"),
    ALTERNATE("Alternate"),
}

enum class AestheticLyricAnim(val label: String) {
    SYLLABLE("Syllable"),
    WORD("Word"),
    LINE("Line"),
    NONE("Static"),
}

enum class AestheticMotionFeel(val label: String, val speedMul: Float, val jumpMul: Float) {
    CALM("Calm", 0.72f, 0.45f),
    SMOOTH("Smooth", 1.0f, 0.75f),
    SNAPPY("Snappy", 1.35f, 1.05f),
}

enum class AestheticActiveColor(val label: String, val swatch: Color?) {
    MATCH_TAB("Match Tab", null),
    WHITE("White", Color(0xFFFFFFFF)),
    LYRIC("Lyric", null),
    ACCENT("Accent", null),
    ROSE("Rose", Color(0xFFFB7185)),
    SKY("Sky", Color(0xFF38BDF8)),
    MINT("Mint", Color(0xFF34D399)),
    GOLD("Gold", Color(0xFFFBBF24)),
    VIOLET("Violet", Color(0xFFC084FC)),
    CRIMSON("Crimson", Color(0xFFEF4444)),
    ICE("Ice", Color(0xFF93C5FD)),
    SUNSET("Sunset", Color(0xFFF97316)),
}

enum class AestheticTextAlign(val label: String, val textAlign: TextAlign, val colAlign: Alignment.Horizontal) {
    LEFT("Left", TextAlign.Start, Alignment.Start),
    CENTER("Center", TextAlign.Center, Alignment.CenterHorizontally),
    RIGHT("Right", TextAlign.End, Alignment.End),
}

enum class AestheticColorPreset(
    val label: String,
    val lyric: Color,
    val highlight: Color,
    val secondary: Color,
    val highlightText: Color,
) {
    DEFAULT("Classic", Color(0xFFDC372A), Color(0xFFCA415E), Color(0xFFE7B9C2), Color(0xFFFFF1F3)),
    OCEAN("Ocean", Color(0xFF38BDF8), Color(0xFF0EA5E9), Color(0xFFBAE6FD), Color(0xFFF0F9FF)),
    EMERALD("Emerald", Color(0xFF34D399), Color(0xFF10B981), Color(0xFFA7F3D0), Color(0xFFECFDF5)),
    LAVENDER("Lavender", Color(0xFFC084FC), Color(0xFF9333EA), Color(0xFFE9D5FF), Color(0xFFFAF5FF)),
    AMBER("Amber", Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFFFFFBEB)),
    SUNSET("Sunset", Color(0xFFFB7185), Color(0xFFF97316), Color(0xFFFECDD3), Color(0xFFFFF1F2)),
    ICE("Ice", Color(0xFF93C5FD), Color(0xFF6366F1), Color(0xFFE0E7FF), Color(0xFFFFFFFF)),
    MONO("Mono", Color(0xFFFFFFFF), Color(0xFF52525B), Color(0xFFD4D4D8), Color(0xFFFFFFFF)),
}

internal data class AestheticPalette(
    val lyric: Color,
    val highlight: Color,
    val secondary: Color,
    val highlightText: Color,
    val activeText: Color = highlightText,
)

private fun autoSyncPalette(auraColors: List<Color>, baseColor: Color): AestheticPalette {
    val candidates = (auraColors + baseColor).filter { color ->
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] > 0.14f && hsv[2] > 0.12f
    }
    if (candidates.isEmpty()) {
        return AestheticPalette(
            lyric = Color(0xFFEDEDED),
            highlight = Color(0xFF8E8E93),
            secondary = Color(0xFFC8C8CD),
            highlightText = Color(0xFFFFFFFF),
            activeText = Color(0xFFFFFFFF),
        )
    }
    fun lift(c: Color, minSat: Float, maxSat: Float, targetVal: Float): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(c.toArgb(), hsv)
        hsv[1] = hsv[1].coerceIn(minSat, maxSat)
        hsv[2] = targetVal
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
    val primary = candidates.first()
    val accent = candidates.getOrNull(1) ?: primary
    return AestheticPalette(
        lyric = lift(primary, 0.45f, 0.88f, 0.94f),
        highlight = lift(accent, 0.50f, 0.90f, 0.84f),
        secondary = lift(primary, 0.14f, 0.34f, 0.93f),
        highlightText = Color(0xFFFFF8FA),
        activeText = Color(0xFFFFF8FA),
    )
}

private fun resolveActiveLyricColor(
    mode: AestheticActiveColor,
    base: AestheticPalette,
    mainTabColor: Color,
): Color = when (mode) {
    AestheticActiveColor.MATCH_TAB -> mainTabColor
    AestheticActiveColor.LYRIC -> base.lyric
    AestheticActiveColor.ACCENT -> base.highlight
    else -> mode.swatch ?: Color.White
}

enum class AestheticEdgeGlowColor(val label: String) {
    MATCH("Match Theme"),
    WHITE("White"),
    ROSE("Rose"),
    SKY("Sky"),
    MINT("Mint"),
    GOLD("Gold"),
    VIOLET("Violet"),
    SUNSET("Sunset"),
}

enum class AestheticEdgeGlowSides(val label: String) {
    ALL("All Edges"),
    TOP_BOTTOM("Top & Bottom"),
    LEFT_RIGHT("Sides"),
}

private data class AestheticConfig(
    val style: AestheticLyricsStyle = AestheticLyricsStyle.SHIP,
    val isLandscape: Boolean = false,
    val useAutoColor: Boolean = false,
    val colorPreset: AestheticColorPreset = AestheticColorPreset.DEFAULT,
    val activeColor: AestheticActiveColor = AestheticActiveColor.MATCH_TAB,
    val colorSungOnly: Boolean = false,
    val bgMode: AestheticBgMode = AestheticBgMode.AURA,
    val cinemaMedia: AestheticCinemaMedia = AestheticCinemaMedia.AUTO,
    val customBgVersion: Long = 0L,
    val bgBlur: Float = 14f,
    val bgDim: Float = 0.42f,
    val bgOpacity: Float = 1.0f,
    val bgScale: Float = 1.08f,
    val bgSaturation: Float = 1.0f,
    val bgVignette: Float = 0.45f,
    val bgTint: Float = 0.12f,
    val bgKenBurns: Boolean = true,
    val edgeGlowEnabled: Boolean = true,
    val edgeGlowIntensity: Float = 1.0f,
    val edgeGlowThickness: Float = 1.0f,
    val edgeGlowPulse: Boolean = true,
    val edgeGlowPulseStrength: Float = 1.0f,
    val edgeGlowSides: AestheticEdgeGlowSides = AestheticEdgeGlowSides.ALL,
    val edgeGlowColor: AestheticEdgeGlowColor = AestheticEdgeGlowColor.MATCH,
    val lyricFont: AestheticLyricFont = AestheticLyricFont.DEFAULT,
    val lyricWeight: AestheticLyricWeight? = null,
    val lyricLetterSpacing: Float = 0f,
    val glowIntensity: Float = 1.25f,
    val textScale: Float = 1.0f,
    val textAlign: AestheticTextAlign = AestheticTextAlign.CENTER,
    val showClock: Boolean = true,
    val clockStyle: AestheticClockStyle = AestheticClockStyle.CLASSIC,
    val clockAnim: AestheticClockAnim = AestheticClockAnim.BREATHE,
    val clockColor: AestheticClockColor = AestheticClockColor.WHITE,
    val hourFormat: AestheticHourFormat = AestheticHourFormat.AUTO,
    val showSeconds: Boolean = false,
    val clockSize: Float = 1.0f,
    val clockOpacity: Float = 0.90f,
    val showDate: Boolean = true,
    val showTrackInfo: Boolean = true,
    val showMediaControls: Boolean = true,
    val showBottomProgress: Boolean = true,
    val showHint: Boolean = true,
    val showInstrumentalBreak: Boolean = true,
    val keepScreenOn: Boolean = true,
    val showWhenLocked: Boolean = true,
    val aodDim: Boolean = false,
    val notifSwipe: NotificationSwipe = NotificationSwipe.ALTERNATE,
    val standbyArt: Boolean = true,
    val animationsEnabled: Boolean = true,
    val clockAnimEnabled: Boolean = true,
    val mainLyricsAnimAll: Boolean = true,
    val lyricAnim: AestheticLyricAnim = AestheticLyricAnim.SYLLABLE,
    val motionFeel: AestheticMotionFeel = AestheticMotionFeel.SMOOTH,
    val codeVisual: Boolean = false,
    val fisheyeVisual: Boolean = false,
    val messagesVisual: Boolean = false,
)

private const val PREFS_NAME = "aesthetic_lyrics_prefs"

private fun resolveSavedStyle(raw: String?): AestheticLyricsStyle = when (raw) {
    "SPOTLIGHT" -> AestheticLyricsStyle.PRISM
    "AURORA" -> AestheticLyricsStyle.STARDUST
    "KARAOKE_BAR" -> AestheticLyricsStyle.WAVE_RIBBON
    "NEON" -> AestheticLyricsStyle.PULSE_RINGS
    "HORIZON" -> AestheticLyricsStyle.CASCADES
    "ORBIT" -> AestheticLyricsStyle.SHIP
    else -> AestheticLyricsStyle.entries.firstOrNull { it.name == raw } ?: AestheticLyricsStyle.SHIP
}

private fun loadAestheticConfig(context: Context): AestheticConfig {
    val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return AestheticConfig(
        style = resolveSavedStyle(sp.getString("style", null)),
        isLandscape = sp.getBoolean("landscape", false),
        useAutoColor = sp.getBoolean("auto_color", false),
        colorPreset = AestheticColorPreset.entries.firstOrNull { it.name == sp.getString("preset", null) } ?: AestheticColorPreset.DEFAULT,
        activeColor = AestheticActiveColor.entries.firstOrNull { it.name == sp.getString("active_color", null) } ?: AestheticActiveColor.MATCH_TAB,
        colorSungOnly = sp.getBoolean("color_sung_only", false),
        bgMode = AestheticBgMode.entries.firstOrNull { it.name == sp.getString("bg_mode", null) } ?: AestheticBgMode.AURA,
        cinemaMedia = AestheticCinemaMedia.entries.firstOrNull { it.name == sp.getString("cinema_media", null) } ?: AestheticCinemaMedia.AUTO,
        customBgVersion = sp.getLong("custom_bg_ver", 0L),
        bgBlur = sp.getFloat("bg_blur", 14f).coerceIn(0f, 40f),
        bgDim = sp.getFloat("bg_dim", 0.42f).coerceIn(0f, 0.90f),
        bgOpacity = sp.getFloat("bg_opacity", 1.0f).coerceIn(0.15f, 1f),
        bgScale = sp.getFloat("bg_scale", 1.08f).coerceIn(1f, 1.8f),
        bgSaturation = sp.getFloat("bg_sat", 1.0f).coerceIn(0f, 1.6f),
        bgVignette = sp.getFloat("bg_vignette", 0.45f).coerceIn(0f, 1f),
        bgTint = sp.getFloat("bg_tint", 0.12f).coerceIn(0f, 0.55f),
        bgKenBurns = sp.getBoolean("bg_ken_burns", true),
        edgeGlowEnabled = sp.getBoolean("edge_glow_enabled", true),
        edgeGlowIntensity = sp.getFloat("edge_glow_intensity", 1.0f).coerceIn(0.1f, 2.5f),
        edgeGlowThickness = sp.getFloat("edge_glow_thickness", 1.0f).coerceIn(0.35f, 2.2f),
        edgeGlowPulse = sp.getBoolean("edge_glow_pulse", true),
        edgeGlowPulseStrength = sp.getFloat("edge_glow_pulse_strength", 1.0f).coerceIn(0f, 2.0f),
        edgeGlowSides = AestheticEdgeGlowSides.entries.firstOrNull { it.name == sp.getString("edge_glow_sides", null) } ?: AestheticEdgeGlowSides.ALL,
        edgeGlowColor = AestheticEdgeGlowColor.entries.firstOrNull { it.name == sp.getString("edge_glow_color", null) } ?: AestheticEdgeGlowColor.MATCH,
        lyricFont = AestheticLyricFont.entries.firstOrNull { it.name == sp.getString("lyric_font", null) } ?: AestheticLyricFont.DEFAULT,
        lyricWeight = sp.getString("lyric_weight", null)?.let { name -> AestheticLyricWeight.entries.firstOrNull { it.name == name } },
        lyricLetterSpacing = sp.getFloat("lyric_letter_spacing", 0f).coerceIn(-0.04f, 0.12f),
        glowIntensity = sp.getFloat("glow", 1.25f).coerceIn(0f, 2f),
        textScale = sp.getFloat("text_scale", 1f).coerceIn(0.75f, 1.35f),
        textAlign = AestheticTextAlign.entries.firstOrNull { it.name == sp.getString("text_align", null) } ?: AestheticTextAlign.CENTER,
        showClock = sp.getBoolean("show_clock", true),
        clockStyle = AestheticClockStyle.entries.firstOrNull { it.name == sp.getString("clock_style", null) } ?: AestheticClockStyle.CLASSIC,
        clockAnim = AestheticClockAnim.entries.firstOrNull { it.name == sp.getString("clock_anim", null) } ?: AestheticClockAnim.BREATHE,
        clockColor = AestheticClockColor.entries.firstOrNull { it.name == sp.getString("clock_color", null) } ?: AestheticClockColor.WHITE,
        hourFormat = AestheticHourFormat.entries.firstOrNull { it.name == sp.getString("hour_fmt", null) } ?: AestheticHourFormat.AUTO,
        showSeconds = sp.getBoolean("show_seconds", false),
        clockSize = sp.getFloat("clock_size", 1f).coerceIn(0.6f, 1.4f),
        clockOpacity = sp.getFloat("clock_opacity", 0.90f).coerceIn(0.3f, 1f),
        showDate = sp.getBoolean("show_date", true),
        showTrackInfo = sp.getBoolean("show_track", true),
        showMediaControls = sp.getBoolean("show_media", true),
        showBottomProgress = sp.getBoolean("show_bottom_progress", true),
        showHint = sp.getBoolean("show_hint", true),
        showInstrumentalBreak = sp.getBoolean("show_instrumental_break", true),
        keepScreenOn = sp.getBoolean("keep_awake", true),
        showWhenLocked = sp.getBoolean("show_when_locked", true),
        aodDim = sp.getBoolean("aod_dim", false),
        notifSwipe = NotificationSwipe.entries.firstOrNull { it.name == sp.getString("notif_swipe", null) } ?: NotificationSwipe.ALTERNATE,
        standbyArt = sp.getBoolean("standby_art", true),
        animationsEnabled = sp.getBoolean("anim_enabled", true),
        clockAnimEnabled = sp.getBoolean("clock_anim_enabled", true),
        mainLyricsAnimAll = sp.getBoolean("main_lyrics_anim_all", true),
        lyricAnim = AestheticLyricAnim.entries.firstOrNull { it.name == sp.getString("lyric_anim", null) } ?: AestheticLyricAnim.SYLLABLE,
        motionFeel = AestheticMotionFeel.entries.firstOrNull { it.name == sp.getString("motion_feel", null) } ?: AestheticMotionFeel.SMOOTH,
        codeVisual = sp.getBoolean("code_visual", false),
        fisheyeVisual = sp.getBoolean("fisheye_visual", false),
        messagesVisual = sp.getBoolean("messages_visual", false),
    )
}

private fun saveAestheticConfig(context: Context, c: AestheticConfig) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        .putString("style", c.style.name)
        .putBoolean("landscape", c.isLandscape)
        .putBoolean("auto_color", c.useAutoColor)
        .putString("preset", c.colorPreset.name)
        .putString("active_color", c.activeColor.name)
        .putBoolean("color_sung_only", c.colorSungOnly)
        .putString("bg_mode", c.bgMode.name)
        .putString("cinema_media", c.cinemaMedia.name)
        .putLong("custom_bg_ver", c.customBgVersion)
        .putFloat("bg_blur", c.bgBlur)
        .putFloat("bg_dim", c.bgDim)
        .putFloat("bg_opacity", c.bgOpacity)
        .putFloat("bg_scale", c.bgScale)
        .putFloat("bg_sat", c.bgSaturation)
        .putFloat("bg_vignette", c.bgVignette)
        .putFloat("bg_tint", c.bgTint)
        .putBoolean("bg_ken_burns", c.bgKenBurns)
        .putBoolean("edge_glow_enabled", c.edgeGlowEnabled)
        .putFloat("edge_glow_intensity", c.edgeGlowIntensity)
        .putFloat("edge_glow_thickness", c.edgeGlowThickness)
        .putBoolean("edge_glow_pulse", c.edgeGlowPulse)
        .putFloat("edge_glow_pulse_strength", c.edgeGlowPulseStrength)
        .putString("edge_glow_sides", c.edgeGlowSides.name)
        .putString("edge_glow_color", c.edgeGlowColor.name)
        .putString("lyric_font", c.lyricFont.name)
        .putString("lyric_weight", c.lyricWeight?.name)
        .putFloat("lyric_letter_spacing", c.lyricLetterSpacing)
        .putFloat("glow", c.glowIntensity)
        .putFloat("text_scale", c.textScale)
        .putString("text_align", c.textAlign.name)
        .putBoolean("show_clock", c.showClock)
        .putString("clock_style", c.clockStyle.name)
        .putString("clock_anim", c.clockAnim.name)
        .putString("clock_color", c.clockColor.name)
        .putString("hour_fmt", c.hourFormat.name)
        .putBoolean("show_seconds", c.showSeconds)
        .putFloat("clock_size", c.clockSize)
        .putFloat("clock_opacity", c.clockOpacity)
        .putBoolean("show_date", c.showDate)
        .putBoolean("show_track", c.showTrackInfo)
        .putBoolean("show_media", c.showMediaControls)
        .putBoolean("show_bottom_progress", c.showBottomProgress)
        .putBoolean("show_hint", c.showHint)
        .putBoolean("show_instrumental_break", c.showInstrumentalBreak)
        .putBoolean("keep_awake", c.keepScreenOn)
        .putBoolean("show_when_locked", c.showWhenLocked)
        .putBoolean("aod_dim", c.aodDim)
        .putString("notif_swipe", c.notifSwipe.name)
        .putBoolean("standby_art", c.standbyArt)
        .putBoolean("anim_enabled", c.animationsEnabled)
        .putBoolean("clock_anim_enabled", c.clockAnimEnabled)
        .putBoolean("main_lyrics_anim_all", c.mainLyricsAnimAll)
        .putBoolean("code_visual", c.codeVisual)
        .putBoolean("fisheye_visual", c.fisheyeVisual)
        .putBoolean("messages_visual", c.messagesVisual)
        .putString("lyric_anim", c.lyricAnim.name)
        .putString("motion_feel", c.motionFeel.name)
        .apply()
}

internal data class AestheticWord(val text: String, val startMs: Long, val endMs: Long, val lineIndex: Int)
internal data class AestheticLine(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<AestheticWord>,
    val sourceLine: LyricLine? = null,
)
internal data class AestheticModel(val lines: List<AestheticLine>, val words: List<AestheticWord>, val songWords: List<String>)
internal data class LineState(val index: Int, val preview: Boolean, val previewFade: Float)

private const val DOUBLE_BACK_MS = 2_000L
private const val PREVIEW_MS = 3_000L

private const val FISHEYE_AGSL = """
uniform shader content;
uniform float2 res;
uniform float2 center;
uniform float strength;
uniform float radius;
uniform float aberration;

float2 lensSample(float2 uv, float str) {
    float2 p = uv - center;
    float r = length(p) / radius;
    if (r >= 1.0) return uv;
    float dome = sqrt(max(0.0, 1.0 - r * r));
    float m = mix(1.0, 1.0 - str, pow(dome, 1.35));
    return center + p * m;
}

half4 main(float2 fragCoord) {
    float2 p = fragCoord - center;
    float r = length(p) / radius;
    float fringe = aberration * min(r, 1.0);
    half4 cr = content.eval(lensSample(fragCoord, strength + fringe));
    half4 cg = content.eval(lensSample(fragCoord, strength));
    half4 cb = content.eval(lensSample(fragCoord, strength - fringe));
    half alpha = max(cg.a, max(cr.a, cb.a));
    half3 col = half3(cr.r, cg.g, cb.b);
    col *= half(mix(1.0, 0.45, smoothstep(0.68, 1.02, r)));
    float2 g = (p / radius - float2(-0.32, -0.36)) * float2(1.0, 2.0);
    float glint = exp(-dot(g, g) * 26.0) * 0.055 * step(r, 1.0);
    col += half3(half(glint));
    return half4(col, max(alpha, half(glint)));
}
"""

private val SMALL_GLUE_WORDS = setOf(
    "a", "an", "the", "to", "of", "in", "on", "at", "by", "for", "and", "or", "but", "so",
    "as", "if", "is", "am", "are", "was", "be", "i", "i'm", "im", "i'll", "i've", "i'd",
    "me", "my", "we", "us", "our", "you", "your", "you're", "it", "its", "it's", "he",
    "she", "his", "her", "they", "them", "their", "this", "that", "with", "from", "up",
    "oh", "ooh", "ah", "yeah", "la", "na", "da", "do", "just", "then", "than", "there", "when",
)

private val MEDIUM_WORDS = setOf(
    "could", "would", "should", "will", "can", "have", "has", "had", "been", "were",
    "what", "where", "who", "how", "all", "not", "don't", "dont", "can't", "cant",
    "won't", "wont", "every", "some", "into", "onto", "over", "like", "know", "got",
    "get", "let", "make", "made", "said", "say", "too", "now", "here", "still", "only",
)

private fun shipScale(word: String): Float {
    val clean = word.lowercase(Locale.ROOT).replace('’', '\'').trim { !it.isLetterOrDigit() && it != '\'' }
    return when {
        clean in SMALL_GLUE_WORDS -> 0.52f
        clean in MEDIUM_WORDS -> 0.78f
        clean.length <= 2 -> 0.70f
        else -> 1.0f
    }
}

internal fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)
internal fun easeOutCubic(t: Float): Float { val c = clamp01(t); val i = 1f - c; return 1f - i * i * i }
private fun easeInCubic(t: Float): Float { val c = clamp01(t); return c * c * c }
internal fun easeOutBack(t: Float): Float { val c = clamp01(t); val x = c - 1f; return 1f + 2.70158f * x * x * x + 1.70158f * x * x }
internal fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t
internal fun seedOf(line: Int, word: Int = 0, salt: Int = 0): Int = line * 7919 + word * 104_729 + salt * 1_299_709
internal fun formatClockMs(ms: Long): String { val s = (ms / 1000L).coerceAtLeast(0L); return String.format(Locale.ROOT, "%d:%02d", s / 60L, s % 60L) }

internal fun hashSigned(seed: Int): Float {
    var x = seed * 0x45d9f3b
    x = ((x ushr 16) xor x) * 0x45d9f3b
    x = (x ushr 16) xor x
    return ((x and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()) * 2f - 1f
}

/** In landscape (StandBy), clock sits in the left column — never fade top lyrics! */
private fun clockFade(topClockActive: Boolean, y: Float, height: Float): Float {
    if (!topClockActive || height <= 0f) return 1f
    return clamp01((y - height * 0.16f) / (height * 0.18f))
}

private fun gapDim(line: AestheticLine, next: AestheticLine?, songMs: Long): Float {
    val idle = (songMs - line.endMs).toFloat()
    val nextIn = if (next != null) (next.startMs - songMs).toFloat() else Float.POSITIVE_INFINITY
    return clamp01((idle - 2500f) / 1500f) * clamp01((nextIn - 400f) / 1200f)
}

private fun buildAestheticModel(lyrics: Lyrics): AestheticModel {
    val rawLines = lyrics.lines
    if (rawLines.isEmpty()) return AestheticModel(emptyList(), emptyList(), emptyList())
    val preparedLines = prepareAnimatedLines(lyrics)
    val builtLines = ArrayList<AestheticLine>(rawLines.size)
    val allWords = ArrayList<AestheticWord>(rawLines.size * 6)

    rawLines.forEachIndexed { idx, line ->
        val fallbackStart = idx * 3_200L
        val startMs = if (lyrics.synced) (line.startTimeMs ?: fallbackStart) else fallbackStart
        val nextStart = if (lyrics.synced && idx + 1 < rawLines.size) rawLines[idx + 1].startTimeMs ?: (startMs + 3_200L) else startMs + 3_200L
        val explicitEnd = line.endTimeMs ?: line.words.maxOfOrNull { it.endMs }
        val endMs = max(startMs + 600L, min(if (explicitEnd != null && explicitEnd > startMs) explicitEnd else nextStart - 120L, max(startMs + 600L, nextStart - 40L)))
        val trimmed = line.text.trim()
        val isBreak = trimmed.isEmpty() || trimmed == "♪"

        val words = if (isBreak) {
            emptyList()
        } else if (line.words.isNotEmpty() && !line.isEstimatedWords) {
            val merged = mutableListOf<AestheticWord>()
            val src = line.words
            var sb = StringBuilder()
            var cs = src.first().startMs
            var ce = src.first().endMs
            for ((wi, w) in src.withIndex()) {
                val hasSpace = w.text.endsWith(' ')
                val piece = w.text.trim()
                if (piece.isEmpty()) continue
                if (sb.isEmpty()) { cs = w.startMs; ce = max(w.startMs + 60L, w.endMs); sb.append(piece) }
                else { sb.append(piece); ce = max(ce, w.endMs) }
                if (hasSpace || wi == src.lastIndex) { merged.add(AestheticWord(sb.toString(), cs, ce, idx)); sb = StringBuilder() }
            }
            if (sb.isNotEmpty()) merged.add(AestheticWord(sb.toString(), cs, ce, idx))
            if (merged.size == 1 && src.size > 1 && trimmed.contains(' ')) {
                src.mapNotNull { w -> w.text.trim().takeIf { it.isNotEmpty() }?.let { AestheticWord(it, w.startMs, max(w.startMs + 80L, w.endMs), idx) } }
            } else merged
        } else {
            val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (tokens.isEmpty()) emptyList() else {
                val weights = tokens.mapIndexed { ti, tok ->
                    val letters = tok.filter { it.isLetterOrDigit() }.lowercase()
                    val syllables = if (letters.isEmpty()) 1 else {
                        val groups = Regex("[aeiouy]+").findAll(letters).count().coerceAtLeast(1)
                        val silentE = if (letters.endsWith("e") && letters.length > 3 && groups > 1) 1 else 0
                        (groups - silentE).coerceAtLeast(1)
                    }
                    var w = syllables + 0.35f
                    val tail = tok.trimEnd('"', '\'', '”', '’', ')', ']')
                    when {
                        tail.endsWith('.') || tail.endsWith('!') || tail.endsWith('?') || tail.endsWith('…') -> w += 0.6f
                        tail.endsWith(',') || tail.endsWith(';') || tail.endsWith(':') || tail.endsWith('—') -> w += 0.4f
                    }
                    if (ti == tokens.lastIndex) w *= 1.25f
                    w
                }
                val totalW = max(0.01f, weights.sum())
                val dur = max(400L, endMs - startMs).toFloat()
                var elapsed = 0f
                tokens.mapIndexed { ti, tok ->
                    val ws = startMs + ((elapsed / totalW) * dur).toLong()
                    elapsed += weights[ti]
                    val we = max(ws + 90L, startMs + ((elapsed / totalW) * dur).toLong())
                    AestheticWord(tok, ws, we, idx)
                }
            }
        }
        // Flatten any overlapping word timestamps so animations never jump backward.
        val flattened = if (words.size > 1) {
            val copy = words.toMutableList()
            for (k in 0 until copy.lastIndex) {
                val cur = copy[k]; val next = copy[k + 1]
                if (next.startMs < cur.startMs) {
                    copy[k + 1] = next.copy(startMs = cur.startMs, endMs = max(cur.startMs + 40L, next.endMs))
                } else if (cur.endMs > next.startMs && next.startMs > cur.startMs) {
                    copy[k] = cur.copy(endMs = next.startMs)
                }
            }
            copy
        } else words
        val ls = flattened.firstOrNull()?.startMs ?: startMs
        val le = max(ls + 250L, flattened.lastOrNull()?.endMs ?: endMs)
        builtLines.add(AestheticLine(trimmed, ls, le, flattened, sourceLine = preparedLines.getOrElse(idx) { line }))
        allWords.addAll(flattened)
    }
    return AestheticModel(builtLines, allWords, allWords.map { it.text }.distinct())
}

private fun splitConstellationChunks(lines: List<AestheticLine>, maxPerChunk: Int): List<AestheticLine> {
    val out = ArrayList<AestheticLine>(lines.size)
    lines.forEach { line ->
        val count = ceil(line.words.size.toFloat() / maxPerChunk.toFloat()).toInt()
        if (count <= 1) out.add(line) else {
            val size = line.words.size.toFloat() / count.toFloat()
            for (g in 0 until count) {
                val lo = ceil(g * size).toInt().coerceIn(0, line.words.size)
                val hi = ceil((g + 1) * size).toInt().coerceIn(lo, line.words.size)
                val chunk = line.words.subList(lo, hi)
                if (chunk.isNotEmpty()) out.add(AestheticLine(chunk.joinToString(" ") { it.text }, chunk.first().startMs, chunk.last().endMs, chunk))
            }
        }
    }
    return out
}

private fun activeLineIndex(lines: List<AestheticLine>, songMs: Long): Int {
    var lo = 0; var hi = lines.lastIndex; var found = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (lines[mid].startMs <= songMs) { found = mid; lo = mid + 1 } else hi = mid - 1
    }
    return found
}

internal fun activeWordIndex(model: AestheticModel, songMs: Long): Int {
    val words = model.words
    var lo = 0; var hi = words.lastIndex; var found = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (words[mid].startMs <= songMs) { found = mid; lo = mid + 1 } else hi = mid - 1
    }
    return found
}

/** NEVER returns null when lines exist — shows line 0 softly during intros so no stage ever looks blank! */
internal fun resolveLineState(lines: List<AestheticLine>, songMs: Long): LineState? {
    if (lines.isEmpty()) return null
    val idx = activeLineIndex(lines, songMs)
    if (idx >= 0) return LineState(idx, preview = false, previewFade = 1f)
    val first = lines.first()
    val dist = first.startMs - songMs
    val fade = if (dist <= PREVIEW_MS) clamp01((PREVIEW_MS - dist).toFloat() / 800f).coerceAtLeast(0.45f) else 0.45f
    return LineState(0, preview = true, previewFade = fade)
}

private fun wordInLine(line: AestheticLine, songMs: Long): Int {
    var found = -1
    for (i in line.words.indices) if (line.words[i].startMs <= songMs) found = i else break
    return found
}

private fun findActivity(context: Context): Activity? {
    var cur: Context? = context
    while (cur is ContextWrapper && cur !is Activity) cur = cur.baseContext
    return cur as? Activity
}

private val EMPTY_LYRICS = Lyrics(lines = emptyList(), synced = false)

/** Tracks whether Aesthetic Lyrics AOD is open so landscape video switches do not replace it with FullScreenVideo. */
internal object AestheticModeState {
    var open by mutableStateOf(false)
}

@Composable
fun AestheticLyricsDialog(
    lyrics: Lyrics?,
    positionMs: State<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    title: String?,
    artist: String?,
    artworkUrl: String?,
    canvas: CanvasClip? = null,
    canSwitchVideo: Boolean = false,
    isWatchingVideo: Boolean = false,
    videoOn: Boolean = false,
    videoPlayer: Player? = null,
    videoAttachKey: Any? = null,
    videoProtected: Boolean = false,
    onToggleVideo: () -> Unit = {},
    auraColors: List<Color>,
    auraBaseColor: Color,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { findActivity(context) }
    val haptics = rememberFluidHaptics()
    val coroutineScope = rememberCoroutineScope()
    val safeLyrics = lyrics ?: EMPTY_LYRICS
    val model = remember(safeLyrics) { buildAestheticModel(safeLyrics) }

    var config by remember { mutableStateOf(loadAestheticConfig(context)) }
    fun updateConfig(transform: (AestheticConfig) -> AestheticConfig) {
        val next = transform(config)
        config = next
        saveAestheticConfig(context, next)
    }

    var settingsOpen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsTick by remember { mutableIntStateOf(0) }
    var hintMessage by remember { mutableStateOf<String?>(null) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    val customBgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val ok = CustomBgStorage.saveFromUri(context, uri)
                if (ok) {
                    updateConfig { it.copy(bgMode = AestheticBgMode.CUSTOM, customBgVersion = System.currentTimeMillis()) }
                    hintMessage = "Custom background saved"
                    haptics.play(FluidHapticEvent.Confirm)
                } else {
                    hintMessage = "Could not load that image"
                }
            }
        }
    }

    val smoothSyncedMs = rememberSmoothPosition(source = positionMs, isPlaying = isPlaying, lyrics = safeLyrics)
    val localElapsedState = remember(safeLyrics) { mutableLongStateOf(0L) }
    val wallMsState = remember { mutableLongStateOf(0L) }
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    LaunchedEffect(safeLyrics) {
        val startNanos = withFrameNanos { it }
        var lastNanos = startNanos
        while (true) {
            withFrameNanos { frameNanos ->
                wallMsState.longValue = (frameNanos - startNanos) / 1_000_000L
                val dt = ((frameNanos - lastNanos) / 1_000_000L).coerceIn(0L, 100L)
                lastNanos = frameNanos
                if (currentIsPlaying && !safeLyrics.synced) localElapsedState.longValue += dt
            }
        }
    }
    val songMsState: State<Long> = if (safeLyrics.synced) smoothSyncedMs else localElapsedState

    val preferences = remember(context) {
        (context.applicationContext as SquareApplication).preferences
    }
    val mainColorMode by preferences.lyricsColorMode.collectAsStateWithLifecycle()
    val mainCustomColor by preferences.lyricsCustomColor.collectAsStateWithLifecycle()
    val mainTabColor = remember(mainColorMode, mainCustomColor, auraColors, auraBaseColor) {
        when (mainColorMode) {
            LyricsColorMode.WHITE -> Color.White
            LyricsColorMode.DYNAMIC -> dynamicLyricsColor(auraColors, auraBaseColor)
            LyricsColorMode.CUSTOM -> Color(mainCustomColor)
        }
    }

    val palette = remember(config.useAutoColor, config.colorPreset, config.activeColor, auraColors, auraBaseColor, mainTabColor) {
        val base = if (config.useAutoColor) autoSyncPalette(auraColors, auraBaseColor)
        else AestheticPalette(config.colorPreset.lyric, config.colorPreset.highlight, config.colorPreset.secondary, config.colorPreset.highlightText)
        base.copy(activeText = resolveActiveLyricColor(config.activeColor, base, mainTabColor))
    }

    DisposableEffect(activity) {
        AestheticModeState.open = true
        val original = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onDispose {
            AestheticModeState.open = false
            activity?.requestedOrientation = original
        }
    }
    LaunchedEffect(activity, config.isLandscape) {
        activity?.requestedOrientation = if (config.isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    LaunchedEffect(Unit) {
        if (config.showHint) hintMessage = "Tap for controls · press back twice to exit"
    }
    LaunchedEffect(hintMessage) { if (hintMessage != null) { delay(2_600L); hintMessage = null } }
    LaunchedEffect(controlsVisible, controlsTick, settingsOpen) { if (controlsVisible && !settingsOpen) { delay(5_000L); controlsVisible = false } }

    val handleBack: () -> Unit = {
        if (settingsOpen) { settingsOpen = false; haptics.play(FluidHapticEvent.Tap) } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs <= DOUBLE_BACK_MS) { haptics.play(FluidHapticEvent.Confirm); onDismiss() }
            else { lastBackPressMs = now; hintMessage = "Press back again to exit"; haptics.play(FluidHapticEvent.Tick) }
        }
    }

    Dialog(
        onDismissRequest = handleBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        BackHandler(enabled = true, onBack = handleBack)

        val view = LocalView.current
        val styleBarState = rememberLazyListState()
        DisposableEffect(view, activity, config.keepScreenOn, config.showWhenLocked) {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            val activityWindow = activity?.window
            // Force hardware volume buttons on BOTH the Dialog window and Activity window
            // to always control STREAM_MUSIC even when paused on the lockscreen.
            runCatching { dialogWindow?.setVolumeControlStream(AudioManager.STREAM_MUSIC) }
            runCatching { activityWindow?.setVolumeControlStream(AudioManager.STREAM_MUSIC) }
            val originalCallback = runCatching { dialogWindow?.callback }.getOrNull()
            if (dialogWindow != null && originalCallback != null) {
                val am = runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
                runCatching {
                    dialogWindow.callback = object : Window.Callback by originalCallback {
                        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                            if (am != null && event.action == KeyEvent.ACTION_DOWN) {
                                when (event.keyCode) {
                                    KeyEvent.KEYCODE_VOLUME_UP -> {
                                        runCatching {
                                            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                                            val vol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                            AdaptivePlaybackBridge.notifyVolumeChanged(vol)
                                        }
                                        return true
                                    }
                                    KeyEvent.KEYCODE_VOLUME_DOWN -> {
                                        runCatching {
                                            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                                            val vol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                            AdaptivePlaybackBridge.notifyVolumeChanged(vol)
                                        }
                                        return true
                                    }
                                }
                            }
                            return originalCallback.dispatchKeyEvent(event)
                        }
                    }
                }
            }
            runCatching {
                if (config.keepScreenOn) {
                    dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    activityWindow?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            runCatching {
                if (config.showWhenLocked) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) activity?.setShowWhenLocked(true)
                    else @Suppress("DEPRECATION") activityWindow?.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                    @Suppress("DEPRECATION") dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) activity?.setShowWhenLocked(false)
                    else @Suppress("DEPRECATION") activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                    @Suppress("DEPRECATION") dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                }
            }
            // Never lock the user's system brightness slider — always hand brightness back to Android!
            runCatching {
                activityWindow?.attributes = activityWindow?.attributes?.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                dialogWindow?.attributes = dialogWindow?.attributes?.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
            val dc = runCatching { dialogWindow?.let { WindowCompat.getInsetsController(it, view) } }.getOrNull()
            runCatching {
                dc?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                dc?.hide(WindowInsetsCompat.Type.systemBars())
            }
            val ac = runCatching { activityWindow?.let { WindowCompat.getInsetsController(it, it.decorView) } }.getOrNull()
            runCatching {
                ac?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ac?.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {
                runCatching {
                    if (dialogWindow != null && originalCallback != null) {
                        dialogWindow.callback = originalCallback
                    }
                }
                runCatching { dc?.show(WindowInsetsCompat.Type.systemBars()) }
                runCatching { ac?.show(WindowInsetsCompat.Type.systemBars()) }
                runCatching {
                    dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) activity?.setShowWhenLocked(false)
                    else @Suppress("DEPRECATION") activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                    @Suppress("DEPRECATION") dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                }
                runCatching {
                    activityWindow?.attributes = activityWindow?.attributes?.apply {
                        screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    }
                    dialogWindow?.attributes = dialogWindow?.attributes?.apply {
                        screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    }
                }
            }
        }

        val density = LocalDensity.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(settingsOpen) {
                    if (settingsOpen) return@pointerInput
                    detectTapGestures {
                        controlsVisible = !controlsVisible
                        if (controlsVisible) controlsTick++
                    }
                },
        ) {
            val fullW = with(density) { maxWidth.toPx() }
            val fullH = with(density) { maxHeight.toPx() }
            val isWide = fullW > fullH
            // True StandBy split layout in landscape when clock is enabled (except Poster which has its own split!)
            val useStandBySidebar = isWide && config.showClock && config.clockStyle != AestheticClockStyle.CORNER && config.style != AestheticLyricsStyle.SPLIT_CARD
            // Reclaim extra widescreen room for lyrics when Landscape Album Art is hidden!
            val sidebarFrac = if (config.standbyArt) 0.27f else 0.20f
            val stageStartDp = if (useStandBySidebar) maxWidth * sidebarFrac else 0.dp
            val stageW = if (useStandBySidebar) fullW * (1f - sidebarFrac) else fullW
            val stageH = fullH
            val topClockActive = !isWide && config.showClock && config.clockStyle != AestheticClockStyle.CORNER
            val useMainAnimAll = config.animationsEnabled && config.mainLyricsAnimAll && (config.lyricAnim == AestheticLyricAnim.SYLLABLE || config.lyricAnim == AestheticLyricAnim.WORD)

            // Unified Background Layer (Pure Black, Aura, Stars, Album Art, Mesh, or Custom Image)
            AestheticBackgroundLayer(
                bgMode = config.bgMode,
                palette = palette,
                artworkUrl = artworkUrl,
                customBgVersion = config.customBgVersion,
                bgBlur = config.bgBlur,
                bgDim = config.bgDim,
                bgOpacity = config.bgOpacity,
                bgScale = config.bgScale,
                bgSaturation = config.bgSaturation,
                bgVignette = config.bgVignette,
                bgTint = config.bgTint,
                bgKenBurns = config.bgKenBurns,
                animationsEnabled = config.animationsEnabled,
                isPlaying = isPlaying,
                wallMsState = wallMsState,
            )

            // Dual-layer ambient rim lighting pulsing smoothly with active words (from theaestheticslyrics PR #1)
            AestheticRimLighting(
                palette = palette,
                model = model,
                songMsState = songMsState,
                wallMsState = wallMsState,
                enabled = config.edgeGlowEnabled,
                intensity = config.edgeGlowIntensity,
                thicknessScale = config.edgeGlowThickness,
                pulseEnabled = config.edgeGlowPulse,
                pulseStrength = config.edgeGlowPulseStrength,
                sides = config.edgeGlowSides,
                colorMode = config.edgeGlowColor,
                animationsEnabled = config.animationsEnabled,
            )

            val inInstrumentalBreak by remember(model, songMsState, config.style, config.showInstrumentalBreak) {
                derivedStateOf {
                    config.showInstrumentalBreak &&
                        config.style != AestheticLyricsStyle.CINEMA &&
                        config.style != AestheticLyricsStyle.STOCK &&
                        config.style != AestheticLyricsStyle.SPLIT_CARD &&
                        model.lines.isNotEmpty() &&
                        isInstrumentalBreak(model, songMsState.value)
                }
            }
            val lyricsBreakAlpha by animateFloatAsState(
                targetValue = if (inInstrumentalBreak) 0f else 1f,
                animationSpec = tween(380),
                label = "lyricsBreakAlpha",
            )

            // Main lyrics stage (uses right 73% / 80% in StandBy landscape so clock NEVER overlaps lyrics!)
            Box(Modifier.fillMaxSize().padding(start = stageStartDp)) {
                if (model.lines.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val pulse = if (config.animationsEnabled) 0.55f + 0.45f * sin(wallMsState.value.toFloat() / 420f) else 0.8f
                        Box(
                            Modifier
                                .size(10.dp)
                                .graphicsLayer { alpha = pulse; scaleX = 0.85f + 0.25f * pulse; scaleY = 0.85f + 0.25f * pulse }
                                .background(palette.highlight, CircleShape),
                        )
                        Text(
                            text = if (lyrics == null) "Loading lyrics…" else stringResource(R.string.no_lyrics),
                            color = palette.secondary.copy(alpha = 0.72f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    val typeStyle = remember(config.lyricFont, config.lyricWeight, config.lyricLetterSpacing) {
                        AestheticTypeStyle(config.lyricFont, config.lyricWeight, config.lyricLetterSpacing)
                    }
                    Box(Modifier.fillMaxSize().graphicsLayer { alpha = lyricsBreakAlpha }) {
                    CompositionLocalProvider(
                        LocalLyricsColorSungOnly provides config.colorSungOnly,
                        LocalAestheticTypeStyle provides typeStyle,
                    ) {
                        key(model) {
                            when (config.style) {
                                AestheticLyricsStyle.CASCADES -> CascadesStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                                AestheticLyricsStyle.CINEMA -> CinemaStage(
                                    model = model,
                                    songMsState = songMsState,
                                    wallMsState = wallMsState,
                                    durationMs = durationMs,
                                    palette = palette,
                                    isPlaying = isPlaying,
                                    topClockActive = topClockActive,
                                    isWide = isWide,
                                    controlsVisible = controlsVisible && !settingsOpen,
                                    glow = config.glowIntensity,
                                    textScale = config.textScale,
                                    animationsEnabled = config.animationsEnabled,
                                    useMainAnim = useMainAnimAll,
                                    lyricAnim = config.lyricAnim,
                                    motionFeel = config.motionFeel,
                                    cinemaMedia = config.cinemaMedia,
                                    artworkUrl = artworkUrl,
                                    title = title,
                                    canvas = canvas,
                                    canSwitchVideo = canSwitchVideo,
                                    isWatchingVideo = isWatchingVideo,
                                    videoOn = videoOn,
                                    videoPlayer = videoPlayer,
                                    videoAttachKey = videoAttachKey,
                                    videoProtected = videoProtected,
                                    onToggleVideo = onToggleVideo,
                                    widthPx = stageW,
                                    heightPx = stageH,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                AestheticLyricsStyle.CODE -> CodeStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, stageW, stageH, visual = config.codeVisual, Modifier.fillMaxSize())
                                AestheticLyricsStyle.CONSTELLATION -> ConstellationStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, config.motionFeel, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.FISHEYE -> FisheyeStage(model, songMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, stageW, stageH, visual = config.fisheyeVisual, Modifier.fillMaxSize())
                                AestheticLyricsStyle.DUAL_FOCUS -> DualFocusStage(model, songMsState, palette, topClockActive, isWide, config.textAlign, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.GLASS_CARD -> GlassCardStage(model, songMsState, durationMs, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, title, artist, artworkUrl, Modifier.fillMaxSize())
                                AestheticLyricsStyle.KINETIC -> KineticStage(model, songMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                                AestheticLyricsStyle.LINES -> LinesStage(model, songMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, useMainAnimAll, config.lyricAnim, config.motionFeel, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.MAGAZINE -> MagazineStage(model, songMsState, durationMs, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, title, artist, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.MESSAGES -> MessagesStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, config.lyricAnim, config.motionFeel, stageW, stageH, visual = config.messagesVisual, controlsVisible = controlsVisible && !settingsOpen, Modifier.fillMaxSize())
                                AestheticLyricsStyle.NOTIFICATIONS -> NotificationsStage(model, songMsState, palette, topClockActive, isWide, config.notifSwipe, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, title, artist, artworkUrl, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.SPLIT_CARD -> SplitCardStage(model, songMsState, durationMs, palette, isWide, config.standbyArt, config.glowIntensity, config.textScale, useMainAnimAll, config.lyricAnim, config.motionFeel, title, artist, artworkUrl, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.PRISM -> PrismStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                                AestheticLyricsStyle.PULSE_RINGS -> PulseRingsStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                                AestheticLyricsStyle.PULSE_WAVE -> PulseWaveStage(model, songMsState, wallMsState, palette, isPlaying, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.MIRROR -> WaterMirrorStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                                AestheticLyricsStyle.SHIP -> ShipStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.SLOT -> SlotStage(model, songMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.STARDUST -> StardustStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                                AestheticLyricsStyle.STOCK -> StockStage(safeLyrics, positionMs, isPlaying, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, config.lyricAnim, config.motionFeel, onSeek, Modifier.fillMaxSize())
                                AestheticLyricsStyle.TRANSCRIPT -> TranscriptStage(model, songMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                                AestheticLyricsStyle.TYPEWRITER -> TypewriterStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, useMainAnimAll, config.lyricAnim, config.motionFeel, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.VINYL -> VinylStage(model, songMsState, wallMsState, palette, isPlaying, topClockActive, isWide, config.standbyArt, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, title, artist, artworkUrl, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.VISUAL -> VisualStage(model, songMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, config.motionFeel, stageW, stageH, Modifier.fillMaxSize())
                                AestheticLyricsStyle.WAVE_RIBBON -> WaveRibbonStage(model, songMsState, wallMsState, palette, topClockActive, isWide, config.glowIntensity, config.textScale, config.animationsEnabled, useMainAnimAll, config.lyricAnim, config.motionFeel, Modifier.fillMaxSize())
                            }
                        }
                    }
                    }
                    // Smooth instrumental break showcase artwork when there is a long vocal gap
                    InstrumentalBreakOverlay(
                        visible = inInstrumentalBreak,
                        artworkUrl = artworkUrl,
                        title = title,
                        artist = artist,
                        palette = palette,
                        wallMsState = wallMsState,
                        animationsEnabled = config.animationsEnabled,
                        showTrackInfo = !(config.showClock && config.showTrackInfo && config.style != AestheticLyricsStyle.SPLIT_CARD),
                    )
                }
            }

            // Clock: StandBy left column in landscape, or top-center / top-left in portrait!
            if (config.showClock && config.style != AestheticLyricsStyle.SPLIT_CARD) {
                val effectiveClockAnim = if (config.animationsEnabled && config.clockAnimEnabled) config.clockAnim else AestheticClockAnim.NONE
                val burnInModifier = Modifier.graphicsLayer {
                    if (config.showWhenLocked && config.animationsEnabled) {
                        val t = wallMsState.value.toFloat() / 1000f
                        val amp = 4f * density.density
                        translationX = amp * sin(t * 0.105f)
                        translationY = amp * 0.7f * sin(t * 0.073f + 1.1f)
                    }
                }
                if (useStandBySidebar) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(stageStartDp)
                            .fillMaxHeight()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                            .then(burnInModifier),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (config.standbyArt && !artworkUrl.isNullOrBlank()) {
                            Artwork(url = artworkUrl, title = title.orEmpty(), corner = 18.dp, modifier = Modifier.size(minOf(this@BoxWithConstraints.maxHeight * 0.34f, 128.dp)))
                            Spacer(Modifier.height(14.dp))
                        }
                        LockScreenClockOverlay(
                            title = title,
                            artist = artist,
                            isWide = true,
                            style = config.clockStyle,
                            clockAnim = effectiveClockAnim,
                            clockColor = config.clockColor,
                            hourFormat = config.hourFormat,
                            showSeconds = config.showSeconds,
                            motionFeel = config.motionFeel,
                            wallMsState = wallMsState,
                            scale = config.clockSize,
                            opacity = config.clockOpacity,
                            showDate = config.showDate,
                            showTrackInfo = config.showTrackInfo,
                            accent = palette.highlight,
                            lyricColor = palette.lyric,
                            glow = config.glowIntensity,
                        )
                    }
                    // Subtle vertical hairline divider separating StandBy sidebar from widescreen lyrics
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = stageStartDp)
                            .width(1.dp)
                            .fillMaxHeight(0.62f)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent))),
                    )
                } else {
                    val align = if (config.clockStyle == AestheticClockStyle.CORNER) Alignment.TopStart else Alignment.TopCenter
                    LockScreenClockOverlay(
                        title = title,
                        artist = artist,
                        isWide = isWide,
                        style = config.clockStyle,
                        clockAnim = effectiveClockAnim,
                        clockColor = config.clockColor,
                        hourFormat = config.hourFormat,
                        showSeconds = config.showSeconds,
                        motionFeel = config.motionFeel,
                        wallMsState = wallMsState,
                        scale = config.clockSize,
                        opacity = config.clockOpacity,
                        showDate = config.showDate,
                        showTrackInfo = config.showTrackInfo,
                        accent = palette.highlight,
                        lyricColor = palette.lyric,
                        glow = config.glowIntensity,
                        modifier = Modifier
                            .align(align)
                            .padding(top = if (isWide) 16.dp else 40.dp, start = if (config.clockStyle == AestheticClockStyle.CORNER) 22.dp else 0.dp)
                            .then(burnInModifier),
                    )
                }
            }

            // Floating Top-Right Quick Actions
            AnimatedVisibility(
                visible = controlsVisible && !settingsOpen,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(240)),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = if (isWide) 14.dp else 36.dp, end = 16.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    QuickIconCircle(PhosphorIcons.Regular.DeviceRotate, if (config.isLandscape) "Portrait" else "Landscape", config.isLandscape, palette.highlight) {
                        updateConfig { it.copy(isLandscape = !it.isLandscape) }; controlsTick++; haptics.play(FluidHapticEvent.Confirm)
                    }
                    QuickIconCircle(PhosphorIcons.Regular.Gear, "Customize", false, palette.highlight) {
                        settingsOpen = true; haptics.play(FluidHapticEvent.Open)
                    }
                }
            }

            // Tap-to-toggle Stock <-> Visual variation pill for Code, Fisheye, and Messages
            val hasVisualVariant = config.style == AestheticLyricsStyle.CODE ||
                config.style == AestheticLyricsStyle.FISHEYE ||
                config.style == AestheticLyricsStyle.MESSAGES
            val visualOn = when (config.style) {
                AestheticLyricsStyle.CODE -> config.codeVisual
                AestheticLyricsStyle.FISHEYE -> config.fisheyeVisual
                AestheticLyricsStyle.MESSAGES -> config.messagesVisual
                else -> false
            }
            val toggleVisualVariant: () -> Unit = {
                when (config.style) {
                    AestheticLyricsStyle.CODE -> {
                        val next = !config.codeVisual
                        updateConfig { it.copy(codeVisual = next) }
                        hintMessage = if (next) "Code · Visual" else "Code · Stock"
                    }
                    AestheticLyricsStyle.FISHEYE -> {
                        val next = !config.fisheyeVisual
                        updateConfig { it.copy(fisheyeVisual = next) }
                        hintMessage = if (next) "Fisheye · Visual" else "Fisheye · Stock"
                    }
                    AestheticLyricsStyle.MESSAGES -> {
                        val next = !config.messagesVisual
                        updateConfig { it.copy(messagesVisual = next) }
                        hintMessage = if (next) "Messages · Visual" else "Messages · Stock"
                    }
                    else -> Unit
                }
                controlsTick++
                haptics.play(FluidHapticEvent.Tick)
            }
            // Floating Bottom Style Strip + Media Controls (+ Cinema switcher / Visual variation pill!)
            val sortedStyles = remember { AestheticLyricsStyle.orderedForPicker }
            val selectedStyleIdx = remember(config.style, sortedStyles) { sortedStyles.indexOf(config.style).coerceAtLeast(0) }
            LaunchedEffect(selectedStyleIdx, controlsVisible) {
                if (controlsVisible && !settingsOpen) {
                    runCatching { styleBarState.animateScrollToItem((selectedStyleIdx - 1).coerceAtLeast(0)) }
                }
            }
            AnimatedVisibility(
                visible = controlsVisible && !settingsOpen,
                enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 3 },
                exit = fadeOut(tween(240)) + slideOutVertically(tween(220)) { it / 3 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = if (useStandBySidebar) stageStartDp + 12.dp else 16.dp, end = 16.dp, bottom = if (isWide) 10.dp else 22.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasVisualVariant) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.64f))
                                .border(1.dp, if (visualOn) palette.highlight.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                .clickable(remember { MutableInteractionSource() }, null, onClick = toggleVisualVariant)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (visualOn) "${config.style.label} · Visual" else config.style.label,
                                color = if (visualOn) palette.highlight else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = "⇄",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (config.style == AestheticLyricsStyle.CINEMA) {
                        val cinemaChoices = remember(canvas, canSwitchVideo) {
                            buildList {
                                add(AestheticCinemaMedia.AUTO)
                                add(AestheticCinemaMedia.ART)
                                if (canvas != null) add(AestheticCinemaMedia.CANVAS)
                                if (canSwitchVideo) add(AestheticCinemaMedia.VIDEO)
                            }
                        }
                        if (cinemaChoices.size > 1) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.64f))
                                    .border(1.dp, palette.highlight.copy(alpha = 0.42f), RoundedCornerShape(50))
                                    .padding(horizontal = 4.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                cinemaChoices.forEach { mode ->
                                    val selected = config.cinemaMedia == mode
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) palette.highlight else Color.Transparent)
                                            .clickable(remember { MutableInteractionSource() }, null) {
                                                updateConfig { it.copy(cinemaMedia = mode) }
                                                if (mode == AestheticCinemaMedia.VIDEO && !isWatchingVideo && canSwitchVideo) {
                                                    onToggleVideo()
                                                } else if (mode != AestheticCinemaMedia.VIDEO && mode != AestheticCinemaMedia.AUTO && isWatchingVideo && canSwitchVideo) {
                                                    onToggleVideo()
                                                }
                                                controlsTick++
                                                haptics.play(FluidHapticEvent.Tap)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            mode.label,
                                            color = if (selected) palette.highlightText else Color.White.copy(alpha = 0.82f),
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (config.showMediaControls) {
                        AestheticMediaBar(songMsState, durationMs, isPlaying, title, artist, palette.highlight, { controlsTick++; haptics.play(FluidHapticEvent.Tap); onTogglePlay() }, { controlsTick++; haptics.play(FluidHapticEvent.Tap); onPrevious() }, { controlsTick++; haptics.play(FluidHapticEvent.Tap); onNext() }, { controlsTick++; onSeek(it) }, isWide)
                    }
                    LazyRow(
                        state = styleBarState,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.58f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50)),
                        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(count = sortedStyles.size, key = { sortedStyles[it].name }) { idx ->
                            val candidate = sortedStyles[idx]
                            val selected = candidate == config.style
                            val variantActive = (candidate == AestheticLyricsStyle.CODE && config.codeVisual) ||
                                (candidate == AestheticLyricsStyle.FISHEYE && config.fisheyeVisual) ||
                                (candidate == AestheticLyricsStyle.MESSAGES && config.messagesVisual)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) palette.highlight else Color.Transparent)
                                    .clickable(remember { MutableInteractionSource() }, null) {
                                        if (selected && candidate.hasVisualVariant) {
                                            toggleVisualVariant()
                                        } else {
                                            updateConfig { it.copy(style = candidate) }
                                            controlsTick++
                                            haptics.play(FluidHapticEvent.Tap)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    candidate.label,
                                    color = if (selected) palette.highlightText else Color.White.copy(alpha = 0.80f),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                if (candidate.hasVisualVariant) {
                                    Box(
                                        Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    selected && variantActive -> palette.highlightText
                                                    selected -> palette.highlightText.copy(alpha = 0.45f)
                                                    variantActive -> palette.highlight
                                                    else -> Color.White.copy(alpha = 0.36f)
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle ambient song progress hairline along bottom edge when controls are hidden
            if (config.showBottomProgress && !controlsVisible && durationMs > 0L) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Color.White.copy(alpha = 0.08f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = (songMsState.value.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                scaleX = p
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .background(palette.activeText.copy(alpha = 0.72f)),
                    )
                }
            }

            // Hint toast
            AnimatedVisibility(
                visible = hintMessage != null && !settingsOpen,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(340)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (controlsVisible) (if (isWide) 118.dp else 156.dp) else 24.dp),
            ) {
                Text(
                    hintMessage.orEmpty(), color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.74f)).border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }

            // OLED-safe dim overlay for Always-On Display (never blocks the system brightness slider!)
            if (config.aodDim && !settingsOpen) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)))
            }

            // Settings Studio Sheet
            AnimatedVisibility(
                visible = settingsOpen,
                enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 5 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 5 },
                modifier = Modifier.fillMaxSize(),
            ) {
                AestheticSettingsSheet(
                    config = config,
                    palette = palette,
                    lyricsSource = lyrics?.source,
                    hasCanvas = canvas != null,
                    canSwitchVideo = canSwitchVideo,
                    onPickCustomBg = { customBgPicker.launch("image/*") },
                    onClearCustomBg = {
                        CustomBgStorage.delete(context)
                        updateConfig {
                            it.copy(
                                bgMode = if (it.bgMode == AestheticBgMode.CUSTOM) AestheticBgMode.AURA else it.bgMode,
                                customBgVersion = 0L,
                            )
                        }
                        hintMessage = "Custom background removed"
                        haptics.play(FluidHapticEvent.Tap)
                    },
                    onUpdate = { updateConfig(it) },
                    onApplyActiveToMain = {
                        when (config.activeColor) {
                            AestheticActiveColor.WHITE -> preferences.setLyricsColorMode(LyricsColorMode.WHITE)
                            AestheticActiveColor.MATCH_TAB -> Unit
                            else -> {
                                preferences.setLyricsCustomColor(palette.activeText.toArgb())
                                preferences.setLyricsColorMode(LyricsColorMode.CUSTOM)
                            }
                        }
                        preferences.setLyricsColorSungOnly(config.colorSungOnly)
                        hintMessage = "Applied glowing lyrics color everywhere"
                        haptics.play(FluidHapticEvent.Confirm)
                    },
                    onReset = {
                        val reset = AestheticConfig(isLandscape = config.isLandscape, customBgVersion = config.customBgVersion)
                        config = reset
                        saveAestheticConfig(context, reset)
                        haptics.play(FluidHapticEvent.Confirm)
                    },
                    onClose = { settingsOpen = false; haptics.play(FluidHapticEvent.Close) },
                    onExitMode = { settingsOpen = false; haptics.play(FluidHapticEvent.Confirm); onDismiss() },
                )
            }
        }
    }
}

/* =========================================================================
 * SHARED UI COMPONENTS (Quick Buttons, Media Bar, Clock, Settings Studio)
 * ========================================================================= */
@Composable
private fun QuickIconCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(if (active) activeColor.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.54f))
            .border(1.dp, if (active) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.18f), CircleShape)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = Color.White, modifier = Modifier.size(18.dp)) }
}

@Composable
private fun AestheticMediaBar(
    songMsState: State<Long>, durationMs: Long, isPlaying: Boolean, title: String?, artist: String?, accent: Color,
    onTogglePlay: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit, onSeek: (Long) -> Unit, compact: Boolean,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val shownMs by remember(durationMs, songMsState) { derivedStateOf { if (dragging && durationMs > 0L) (dragFraction * durationMs).toLong() else songMsState.value } }
    val progress = if (durationMs > 0L) (shownMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        Modifier.widthIn(max = if (compact) 480.dp else 400.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.62f)).border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(
                Modifier.fillMaxWidth().height(16.dp)
                    .pointerInput(durationMs) { detectTapGestures { if (durationMs > 0L) onSeek(((it.x / size.width.toFloat()).coerceIn(0f, 1f) * durationMs).toLong()) } }
                    .pointerInput(durationMs) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragging = true; dragFraction = (it.x / size.width.toFloat()).coerceIn(0f, 1f) },
                            onHorizontalDrag = { ch, _ -> ch.consume(); dragFraction = (ch.position.x / size.width.toFloat()).coerceIn(0f, 1f) },
                            onDragEnd = { if (durationMs > 0L) onSeek((dragFraction * durationMs).toLong()); dragging = false },
                            onDragCancel = { dragging = false },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxWidth().height(3.5.dp)) {
                    drawRoundRect(Color.White.copy(alpha = 0.22f), cornerRadius = CornerRadius(4f, 4f))
                    val w = size.width * progress
                    drawRoundRect(accent, size = Size(w, size.height), cornerRadius = CornerRadius(4f, 4f))
                    drawCircle(Color.White, if (dragging) 6.dp.toPx() else 4.5.dp.toPx(), Offset(w, size.height / 2f))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatClockMs(shownMs), color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                Text(formatClockMs(durationMs), color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title.orEmpty().ifBlank { "Now Playing" }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!artist.isNullOrBlank()) Text(artist, color = Color.White.copy(alpha = 0.62f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onPrevious), contentAlignment = Alignment.Center) { Icon(PhosphorIcons.Fill.SkipBack, "Previous", tint = Color.White, modifier = Modifier.size(16.dp)) }
                Box(Modifier.size(38.dp).clip(CircleShape).background(accent).clickable(onClick = onTogglePlay), contentAlignment = Alignment.Center) { Icon(if (isPlaying) PhosphorIcons.Fill.Pause else PhosphorIcons.Fill.Play, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onNext), contentAlignment = Alignment.Center) { Icon(PhosphorIcons.Fill.SkipForward, "Next", tint = Color.White, modifier = Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
private fun FlipClockCard(text: String, fontSp: Float, color: Color, cardBg: Color, borderAlpha: Float, compact: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(if (compact) 8.dp else 12.dp))
            .background(cardBg)
            .border(1.dp, Color.White.copy(alpha = borderAlpha), RoundedCornerShape(if (compact) 8.dp else 12.dp))
            .drawWithContent {
                drawContent()
                val cy = size.height / 2f
                drawLine(Color.Black.copy(alpha = 0.55f), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1.dp.toPx())
            }
            .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = color,
            fontSize = fontSp.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun LockScreenClockOverlay(
    title: String?,
    artist: String?,
    isWide: Boolean,
    style: AestheticClockStyle,
    clockAnim: AestheticClockAnim,
    clockColor: AestheticClockColor,
    hourFormat: AestheticHourFormat,
    showSeconds: Boolean,
    motionFeel: AestheticMotionFeel,
    wallMsState: State<Long>,
    scale: Float,
    opacity: Float,
    showDate: Boolean,
    showTrackInfo: Boolean,
    accent: Color,
    lyricColor: Color,
    glow: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(showSeconds) {
        while (true) {
            val ms = System.currentTimeMillis()
            now = ms
            val wait = if (showSeconds) 1_000L - (ms % 1_000L) else 1_000L
            delay(wait.coerceIn(120L, 1_000L))
        }
    }
    val system24 = remember(context) { DateFormat.is24HourFormat(context) }
    val is24Hour = when (hourFormat) {
        AestheticHourFormat.AUTO -> system24
        AestheticHourFormat.H12 -> false
        AestheticHourFormat.H24 -> true
    }
    val timePattern = when {
        is24Hour && showSeconds -> "HH:mm:ss"
        is24Hour -> "HH:mm"
        showSeconds -> "h:mm:ss"
        else -> "h:mm"
    }
    val timeFmt = remember(timePattern) { SimpleDateFormat(timePattern, Locale.getDefault()) }
    val hourFmt = remember(is24Hour) { SimpleDateFormat(if (is24Hour) "HH" else "hh", Locale.getDefault()) }
    val minFmt = remember { SimpleDateFormat("mm", Locale.getDefault()) }
    val secFmt = remember { SimpleDateFormat("ss", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
    val d = remember(now / 1_000L) { Date(now) }
    val hourStr = hourFmt.format(d)
    val minStr = minFmt.format(d)
    val secStr = secFmt.format(d)
    val timeStr = timeFmt.format(d)
    val tickKey = if (showSeconds) "$hourStr:$minStr:$secStr" else "$hourStr:$minStr"

    val tickPop = remember { Animatable(0f) }
    LaunchedEffect(tickKey, clockAnim) {
        if (clockAnim == AestheticClockAnim.FLIP_TICK) {
            tickPop.snapTo(1f)
            tickPop.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 360f * motionFeel.speedMul))
        } else {
            tickPop.snapTo(0f)
        }
    }

    val ink = when (clockColor) {
        AestheticClockColor.WHITE -> Color.White
        AestheticClockColor.ACCENT -> accent
        AestheticClockColor.LYRIC -> lyricColor
    }
    val baseSp = (if (isWide) 40f else 52f) * scale
    val align = if (style == AestheticClockStyle.CORNER) Alignment.Start else Alignment.CenterHorizontally
    val speed = motionFeel.speedMul
    val neonShadow = remember(ink, glow) {
        Shadow(
            color = ink.copy(alpha = (0.72f * glow.coerceIn(0.4f, 1.8f)).coerceAtMost(0.95f)),
            offset = Offset.Zero,
            blurRadius = (18f * glow.coerceIn(0.5f, 2f)),
        )
    }

    val animMod = Modifier.graphicsLayer {
        val t = (wallMsState.value.toFloat() / 1000f) * speed
        when (clockAnim) {
            AestheticClockAnim.NONE -> Unit
            AestheticClockAnim.BREATHE -> {
                val wave = sin(t * 1.45f)
                val s = 1f + 0.022f * wave
                scaleX = s
                scaleY = s
                alpha = opacity * (0.90f + 0.10f * wave)
            }
            AestheticClockAnim.GLIDE -> {
                translationY = 4.5f * density * sin(t * 0.9f)
                translationX = 2.5f * density * sin(t * 0.55f + 0.8f)
                alpha = opacity
            }
            AestheticClockAnim.FLIP_TICK -> {
                val p = tickPop.value
                scaleX = 1f + 0.08f * p
                scaleY = 1f - 0.10f * p
                rotationX = -14f * p
                alpha = opacity
            }
            AestheticClockAnim.HEARTBEAT -> {
                val cycle = (t * 0.85f) % 1f
                val u1 = (cycle - 0.10f) / 0.055f
                val u2 = (cycle - 0.24f) / 0.055f
                val beat1 = exp(-(u1 * u1))
                val beat2 = 0.65f * exp(-(u2 * u2))
                val s = 1f + 0.055f * (beat1 + beat2)
                scaleX = s
                scaleY = s
                alpha = opacity * (0.92f + 0.08f * (beat1 + beat2)).coerceAtMost(1f)
            }
        }
    }

    val baseAlpha = if (clockAnim == AestheticClockAnim.NONE) Modifier.alpha(opacity) else Modifier
    Column(
        modifier
            .then(animMod)
            .then(baseAlpha)
            .padding(horizontal = if (isWide) 4.dp else 24.dp),
        horizontalAlignment = align,
    ) {
        when (style) {
            AestheticClockStyle.STACKED -> {
                Text(hourStr, color = ink, fontSize = (baseSp * 0.96f).sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp, lineHeight = (baseSp * 0.86f).sp)
                Text(minStr, color = if (clockColor == AestheticClockColor.ACCENT) Color.White else accent, fontSize = (baseSp * 0.96f).sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp, lineHeight = (baseSp * 0.86f).sp)
                if (showSeconds) {
                    Text(secStr, color = ink.copy(alpha = 0.58f), fontSize = (baseSp * 0.28f).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
                }
            }
            AestheticClockStyle.MINIMAL -> Text(timeStr, color = ink, fontSize = (baseSp * 0.66f).sp, fontWeight = FontWeight.Light, letterSpacing = 2.5.sp)
            AestheticClockStyle.CORNER -> Text(
                timeStr,
                color = ink,
                fontSize = (baseSp * 0.52f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.34f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
            AestheticClockStyle.NEON -> {
                val colonAlpha = if (clockAnim == AestheticClockAnim.NONE) 1f else (0.45f + 0.55f * ((sin((wallMsState.value / 1000f) * PI.toFloat() * 2f) + 1f) / 2f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val neonStyle = TextStyle(color = ink, fontSize = (baseSp * 0.88f).sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, shadow = neonShadow)
                    Text(hourStr, style = neonStyle)
                    Text(":", style = neonStyle.copy(color = ink.copy(alpha = colonAlpha)))
                    Text(minStr, style = neonStyle)
                    if (showSeconds) {
                        Text(":$secStr", style = neonStyle.copy(fontSize = (baseSp * 0.50f).sp, color = ink.copy(alpha = 0.78f)))
                    }
                }
            }
            AestheticClockStyle.SERIF -> {
                Text(
                    timeStr,
                    color = ink,
                    fontSize = (baseSp * 0.94f).sp,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp,
                )
                Box(Modifier.padding(top = 2.dp, bottom = 3.dp).width(38.dp).height(1.dp).background(ink.copy(alpha = 0.42f)))
            }
            AestheticClockStyle.FLIP -> {
                val cardBg = Color(0xD8151519)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlipClockCard(hourStr, baseSp * 0.64f, ink, cardBg, 0.18f)
                    Text(":", color = ink.copy(alpha = 0.6f), fontSize = (baseSp * 0.54f).sp, fontWeight = FontWeight.Bold)
                    FlipClockCard(minStr, baseSp * 0.64f, if (clockColor == AestheticClockColor.WHITE) accent else ink, cardBg, 0.22f)
                    if (showSeconds) {
                        FlipClockCard(secStr, baseSp * 0.34f, ink.copy(alpha = 0.78f), cardBg, 0.14f, compact = true)
                    }
                }
            }
            AestheticClockStyle.MONO -> Text(
                "[$timeStr]",
                color = ink,
                fontSize = (baseSp * 0.62f).sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
            )
            AestheticClockStyle.OUTLINE -> Text(
                timeStr,
                color = ink.copy(alpha = 0.92f),
                style = TextStyle(shadow = Shadow(accent.copy(alpha = (0.72f * glow.coerceIn(0.4f, 1.8f)).coerceAtMost(0.9f)), blurRadius = 14f)),
                fontSize = (baseSp * 1.06f).sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = 3.sp,
            )
            AestheticClockStyle.GLASS_PILL -> Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xA616161C))
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), accent.copy(alpha = 0.22f))), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(8.dp).background(accent, CircleShape))
                Text(timeStr, color = ink, fontSize = (baseSp * 0.64f).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
            }
            AestheticClockStyle.MATRIX -> {
                val sep = if (clockAnim != AestheticClockAnim.NONE && ((wallMsState.value / 500L) % 2L) == 0L) " " else ":"
                Text(
                    text = if (showSeconds) "$hourStr$sep$minStr$sep$secStr" else "$hourStr$sep$minStr",
                    color = if (clockColor == AestheticClockColor.WHITE) accent else ink,
                    style = TextStyle(shadow = Shadow(accent.copy(alpha = 0.65f), blurRadius = 10f)),
                    fontSize = (baseSp * 0.68f).sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                )
            }
            AestheticClockStyle.DUAL_TONE -> Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(hourStr, color = ink, fontSize = (baseSp * 1.04f).sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
                Text(":$minStr", color = if (clockColor == AestheticClockColor.ACCENT) Color.White else accent, fontSize = (baseSp * 0.78f).sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp, modifier = Modifier.padding(bottom = 3.dp))
                if (showSeconds) {
                    Text(secStr, color = ink.copy(alpha = 0.54f), fontSize = (baseSp * 0.34f).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 7.dp))
                }
            }
            AestheticClockStyle.CLASSIC -> Text(timeStr, color = ink, fontSize = baseSp.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.5).sp, lineHeight = (baseSp * 1.02f).sp)
        }
        if (showDate) {
            Spacer(Modifier.height(2.dp))
            Text(dateFmt.format(d), color = Color.White.copy(alpha = 0.74f), fontSize = ((if (isWide) 12f else 15f) * scale).sp, fontWeight = FontWeight.Medium, textAlign = if (style == AestheticClockStyle.CORNER) TextAlign.Start else TextAlign.Center)
        }
        if (showTrackInfo && !title.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(listOfNotNull(title, artist?.takeIf { it.isNotBlank() }).joinToString(" · "), color = Color.White.copy(alpha = 0.52f), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = if (style == AestheticClockStyle.CORNER) TextAlign.Start else TextAlign.Center)
        }
    }
}

@Composable
private fun AestheticChipRow(
    items: List<Pair<String, Boolean>>,
    accent: Color,
    accentText: Color,
    scrollable: Boolean = true,
    onSelect: (Int) -> Unit,
) {
    val rowMod = if (scrollable) {
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
    } else {
        Modifier.fillMaxWidth()
    }
    Row(rowMod, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { idx, (label, selected) ->
            val itemMod = if (scrollable) {
                Modifier
            } else {
                Modifier.weight(1f)
            }
            Box(
                itemMod
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                    .border(1.dp, if (selected) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                    .clickable { onSelect(idx) }
                    .padding(horizontal = if (scrollable) 12.dp else 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (selected) accentText else Color.White.copy(alpha = 0.86f),
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun AestheticSettingsSheet(
    config: AestheticConfig,
    palette: AestheticPalette,
    lyricsSource: String?,
    hasCanvas: Boolean,
    canSwitchVideo: Boolean,
    onPickCustomBg: () -> Unit,
    onClearCustomBg: () -> Unit,
    onUpdate: ((AestheticConfig) -> AestheticConfig) -> Unit,
    onApplyActiveToMain: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    onExitMode: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Style", "Clock", "Color", "BG", "Anim", "Display")
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)).clickable(remember { MutableInteractionSource() }, null, onClick = onClose)) {
        Column(
            Modifier.align(Alignment.BottomCenter).widthIn(max = 580.dp).fillMaxWidth().heightIn(max = 540.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color(0xF2111114))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(PhosphorIcons.Regular.Sparkle, null, tint = palette.highlight, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Aesthetic Lyrics Studio", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(PhosphorIcons.Regular.X, "Close", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                tabs.forEachIndexed { i, label ->
                    val selected = tab == i
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (selected) palette.highlight else Color.Transparent).clickable { tab = i }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = if (selected) palette.highlightText else Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (tab) {
                    0 -> {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.highlight.copy(alpha = 0.14f))
                                .border(1.dp, palette.highlight.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(PhosphorIcons.Regular.MusicNotes, null, tint = palette.highlight, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Synced from main lyrics tab · Source: ${lyricsSource?.takeIf { it.isNotBlank() } ?: "Auto"}",
                                color = Color.White.copy(alpha = 0.86f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val styleGroups = listOf(
                            "Core Showcase (theaestheticslyrics)" to AestheticLyricsStyle.orderedForPicker.subList(0, 8),
                            "Cinematic & Featured" to AestheticLyricsStyle.orderedForPicker.subList(8, 14),
                            "Atmospheric & Editorial" to AestheticLyricsStyle.orderedForPicker.subList(14, AestheticLyricsStyle.orderedForPicker.size),
                        )
                        styleGroups.forEach { (header, group) ->
                            Text(
                                header,
                                color = palette.highlight.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp),
                            )
                            group.forEach { s ->
                                val selected = config.style == s
                                val variantOn = (s == AestheticLyricsStyle.CODE && config.codeVisual) ||
                                    (s == AestheticLyricsStyle.FISHEYE && config.fisheyeVisual) ||
                                    (s == AestheticLyricsStyle.MESSAGES && config.messagesVisual)
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (selected) palette.highlight.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, if (selected) palette.highlight.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                        .clickable { onUpdate { it.copy(style = s) } }.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(s.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(s.subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
                                    }
                                    if (s.hasVisualVariant) {
                                        Text(
                                            if (variantOn) "Visual ON" else "Visual ⇄",
                                            color = if (variantOn) palette.highlight else Color.White.copy(alpha = 0.68f),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (variantOn) palette.highlight.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f))
                                                .border(1.dp, if (variantOn) palette.highlight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    if (selected) Icon(PhosphorIcons.Regular.Check, null, tint = palette.highlight, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    1 -> {
                        SettingToggleRow("Show Clock", config.showClock, palette.highlight) { v -> onUpdate { it.copy(showClock = v) } }
                        if (config.showClock) {
                            Text("Clock Style", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = AestheticClockStyle.entries.map { it.label to (config.clockStyle == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = true,
                            ) { idx ->
                                val picked = AestheticClockStyle.entries[idx]
                                onUpdate { it.copy(clockStyle = picked) }
                            }
                            Text("Clock Color", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = AestheticClockColor.entries.map { it.label to (config.clockColor == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = false,
                            ) { idx ->
                                val picked = AestheticClockColor.entries[idx]
                                onUpdate { it.copy(clockColor = picked) }
                            }
                            Text("Time Format", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = AestheticHourFormat.entries.map { it.label to (config.hourFormat == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = false,
                            ) { idx ->
                                val picked = AestheticHourFormat.entries[idx]
                                onUpdate { it.copy(hourFormat = picked) }
                            }
                            SettingToggleRow("Show Seconds", config.showSeconds, palette.highlight) { v -> onUpdate { it.copy(showSeconds = v) } }
                            SettingSliderRow("Clock Size", String.format(Locale.US, "%.0f%%", config.clockSize * 100f), config.clockSize, 0.6f..1.4f, palette.highlight) { v -> onUpdate { it.copy(clockSize = v) } }
                            SettingSliderRow("Clock Opacity", String.format(Locale.US, "%.0f%%", config.clockOpacity * 100f), config.clockOpacity, 0.3f..1f, palette.highlight) { v -> onUpdate { it.copy(clockOpacity = v) } }
                            SettingToggleRow("Show Date", config.showDate, palette.highlight) { v -> onUpdate { it.copy(showDate = v) } }
                            SettingToggleRow("Show Track Info", config.showTrackInfo, palette.highlight) { v -> onUpdate { it.copy(showTrackInfo = v) } }
                        }
                    }
                    2 -> {
                        SettingToggleRow("Auto Sync with Album Art", config.useAutoColor, palette.highlight) { v -> onUpdate { it.copy(useAutoColor = v) } }
                        Text("Theme & Glow Presets", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AestheticColorPreset.entries.forEach { p ->
                                val selected = !config.useAutoColor && config.colorPreset == p
                                Column(
                                    Modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, if (selected) p.highlight else Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                                        .clickable { onUpdate { it.copy(useAutoColor = false, colorPreset = p) } }.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(p.lyric))
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(p.highlight))
                                    }
                                    Text(p.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text("Current / Glowing Lyrics Color", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AestheticActiveColor.entries.forEach { ac ->
                                val selected = config.activeColor == ac
                                val dotColor = when (ac) {
                                    AestheticActiveColor.MATCH_TAB -> palette.activeText
                                    AestheticActiveColor.LYRIC -> palette.lyric
                                    AestheticActiveColor.ACCENT -> palette.highlight
                                    else -> ac.swatch ?: Color.White
                                }
                                Column(
                                    Modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, if (selected) dotColor else Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                                        .clickable { onUpdate { it.copy(activeColor = ac) } }.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(dotColor).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape))
                                    Text(ac.label, color = Color.White, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        SettingToggleRow("Color Sung & Glowing Words Only", config.colorSungOnly, palette.highlight) { v -> onUpdate { it.copy(colorSungOnly = v) } }
                        Text(
                            "Glowing & already-said syllables keep this color while upcoming words stay white. Pick any non-white color above.",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.activeText.copy(alpha = 0.16f))
                                .border(1.dp, palette.activeText.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onApplyActiveToMain)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Apply This Color to Main Lyrics Tab Too", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    3 -> {
                        val context = LocalContext.current
                        val hasCustom = config.customBgVersion > 0L || CustomBgStorage.exists(context)
                        Text("Background Style", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        AestheticChipRow(
                            items = AestheticBgMode.entries.map { it.label to (config.bgMode == it) },
                            accent = palette.highlight,
                            accentText = palette.highlightText,
                            scrollable = true,
                        ) { idx ->
                            val picked = AestheticBgMode.entries[idx]
                            onUpdate { it.copy(bgMode = picked) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.highlight.copy(alpha = 0.22f))
                                    .border(1.dp, palette.highlight.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .clickable(onClick = onPickCustomBg)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (hasCustom) "Change Custom Image" else "Pick Custom Image",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (hasCustom) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                        .clickable(onClick = onClearCustomBg)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Remove", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        if (config.bgMode != AestheticBgMode.BLACK) {
                            if (config.bgMode == AestheticBgMode.CUSTOM || config.bgMode == AestheticBgMode.ALBUM_BLUR) {
                                SettingSliderRow("Background Blur", String.format(Locale.US, "%.0f dp", config.bgBlur), config.bgBlur, 0f..40f, palette.highlight) { v -> onUpdate { it.copy(bgBlur = v) } }
                                SettingSliderRow("Zoom / Scale", String.format(Locale.US, "%.0f%%", config.bgScale * 100f), config.bgScale, 1.0f..1.8f, palette.highlight) { v -> onUpdate { it.copy(bgScale = v) } }
                                SettingSliderRow("Saturation", String.format(Locale.US, "%.0f%%", config.bgSaturation * 100f), config.bgSaturation, 0f..1.6f, palette.highlight) { v -> onUpdate { it.copy(bgSaturation = v) } }
                                SettingToggleRow("Slow Ken Burns Motion", config.bgKenBurns, palette.highlight) { v -> onUpdate { it.copy(bgKenBurns = v) } }
                            }
                            SettingSliderRow("Background Opacity", String.format(Locale.US, "%.0f%%", config.bgOpacity * 100f), config.bgOpacity, 0.15f..1f, palette.highlight) { v -> onUpdate { it.copy(bgOpacity = v) } }
                            SettingSliderRow("Darkness / Dim", String.format(Locale.US, "%.0f%%", config.bgDim * 100f), config.bgDim, 0f..0.90f, palette.highlight) { v -> onUpdate { it.copy(bgDim = v) } }
                            SettingSliderRow("Theme Color Tint", String.format(Locale.US, "%.0f%%", config.bgTint * 100f), config.bgTint, 0f..0.55f, palette.highlight) { v -> onUpdate { it.copy(bgTint = v) } }
                            SettingSliderRow("Edge Vignette", String.format(Locale.US, "%.0f%%", config.bgVignette * 100f), config.bgVignette, 0f..1f, palette.highlight) { v -> onUpdate { it.copy(bgVignette = v) } }
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
                        Spacer(Modifier.height(4.dp))
                        Text("Edge Glow", color = palette.highlight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        SettingToggleRow("Enable Edge Glow", config.edgeGlowEnabled, palette.highlight) { v -> onUpdate { it.copy(edgeGlowEnabled = v) } }
                        if (config.edgeGlowEnabled) {
                            SettingSliderRow("Edge Glow Intensity", String.format(Locale.US, "%.0f%%", config.edgeGlowIntensity * 100f), config.edgeGlowIntensity, 0.1f..2.5f, palette.highlight) { v -> onUpdate { it.copy(edgeGlowIntensity = v) } }
                            SettingSliderRow("Edge Glow Spread", String.format(Locale.US, "%.0f%%", config.edgeGlowThickness * 100f), config.edgeGlowThickness, 0.35f..2.2f, palette.highlight) { v -> onUpdate { it.copy(edgeGlowThickness = v) } }
                            Text("Edges", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = AestheticEdgeGlowSides.entries.map { it.label to (config.edgeGlowSides == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = false,
                            ) { idx ->
                                val picked = AestheticEdgeGlowSides.entries[idx]
                                onUpdate { it.copy(edgeGlowSides = picked) }
                            }
                            Text("Edge Glow Color", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = AestheticEdgeGlowColor.entries.map { it.label to (config.edgeGlowColor == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = true,
                            ) { idx ->
                                val picked = AestheticEdgeGlowColor.entries[idx]
                                onUpdate { it.copy(edgeGlowColor = picked) }
                            }
                            SettingToggleRow("Pulse With Lyrics", config.edgeGlowPulse, palette.highlight) { v -> onUpdate { it.copy(edgeGlowPulse = v) } }
                            if (config.edgeGlowPulse) {
                                SettingSliderRow("Pulse Strength", String.format(Locale.US, "%.0f%%", config.edgeGlowPulseStrength * 100f), config.edgeGlowPulseStrength, 0f..2.0f, palette.highlight) { v -> onUpdate { it.copy(edgeGlowPulseStrength = v) } }
                            }
                        }
                    }
                    4 -> {
                        SettingToggleRow("Enable Animations", config.animationsEnabled, palette.highlight) { v -> onUpdate { it.copy(animationsEnabled = v) } }
                        if (config.animationsEnabled) {
                            SettingToggleRow("Main Lyrics Anim in Every Template", config.mainLyricsAnimAll, palette.highlight) { v -> onUpdate { it.copy(mainLyricsAnimAll = v) } }
                            Text("Lyrics Animation Style", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = AestheticLyricAnim.entries.map { it.label to (config.lyricAnim == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = false,
                            ) { idx ->
                                val picked = AestheticLyricAnim.entries[idx]
                                onUpdate { it.copy(lyricAnim = picked) }
                            }
                            Text("Motion Feel", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = AestheticMotionFeel.entries.map { it.label to (config.motionFeel == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = false,
                            ) { idx ->
                                val picked = AestheticMotionFeel.entries[idx]
                                onUpdate { it.copy(motionFeel = picked) }
                            }
                            SettingToggleRow("Enable Clock Animation", config.clockAnimEnabled, palette.highlight) { v -> onUpdate { it.copy(clockAnimEnabled = v) } }
                            if (config.clockAnimEnabled) {
                                Text("Clock Animation Style", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                AestheticChipRow(
                                    items = AestheticClockAnim.entries.map { it.label to (config.clockAnim == it) },
                                    accent = palette.highlight,
                                    accentText = palette.highlightText,
                                    scrollable = true,
                                ) { idx ->
                                    val picked = AestheticClockAnim.entries[idx]
                                    onUpdate { it.copy(clockAnim = picked, clockAnimEnabled = picked != AestheticClockAnim.NONE) }
                                }
                            }
                            Text("Notification Swipe Direction", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = NotificationSwipe.entries.map { it.label to (config.notifSwipe == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = false,
                            ) { idx ->
                                val picked = NotificationSwipe.entries[idx]
                                onUpdate { it.copy(notifSwipe = picked) }
                            }
                        } else {
                            Text(
                                "Animations are paused for a calm, battery-friendly display. Re-enable above to customize motion styles.",
                                color = Color.White.copy(alpha = 0.56f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }
                    5 -> {
                        if (config.style == AestheticLyricsStyle.CINEMA) {
                            val cinemaChoices = buildList {
                                add(AestheticCinemaMedia.AUTO)
                                add(AestheticCinemaMedia.ART)
                                if (hasCanvas) add(AestheticCinemaMedia.CANVAS)
                                if (canSwitchVideo) add(AestheticCinemaMedia.VIDEO)
                            }
                            Text("Cinema Media", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            AestheticChipRow(
                                items = cinemaChoices.map { it.label to (config.cinemaMedia == it) },
                                accent = palette.highlight,
                                accentText = palette.highlightText,
                                scrollable = false,
                            ) { idx ->
                                val picked = cinemaChoices[idx]
                                onUpdate { it.copy(cinemaMedia = picked) }
                            }
                        }
                        SettingToggleRow("Landscape Mode", config.isLandscape, palette.highlight) { v -> onUpdate { it.copy(isLandscape = v) } }
                        SettingToggleRow("Album Art in Landscape", config.standbyArt, palette.highlight) { v -> onUpdate { it.copy(standbyArt = v) } }
                        SettingSliderRow("Lyrics Glow", String.format(Locale.US, "%.0f%%", config.glowIntensity * 100f), config.glowIntensity, 0f..2f, palette.highlight) { v -> onUpdate { it.copy(glowIntensity = v) } }
                        SettingSliderRow("Text Size", String.format(Locale.US, "%.0f%%", config.textScale * 100f), config.textScale, 0.75f..1.35f, palette.highlight) { v -> onUpdate { it.copy(textScale = v) } }
                        Text("Lyric Font Style", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        AestheticChipRow(
                            items = AestheticLyricFont.entries.map { it.label to (config.lyricFont == it) },
                            accent = palette.highlight,
                            accentText = palette.highlightText,
                            scrollable = false,
                        ) { idx ->
                            val picked = AestheticLyricFont.entries[idx]
                            onUpdate { it.copy(lyricFont = picked) }
                        }
                        Text("Lyric Font Weight", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        AestheticChipRow(
                            items = listOf("Auto" to (config.lyricWeight == null)) + AestheticLyricWeight.entries.map { it.label to (config.lyricWeight == it) },
                            accent = palette.highlight,
                            accentText = palette.highlightText,
                            scrollable = true,
                        ) { idx ->
                            val picked = if (idx == 0) null else AestheticLyricWeight.entries[idx - 1]
                            onUpdate { it.copy(lyricWeight = picked) }
                        }
                        SettingSliderRow("Letter Spacing", String.format(Locale.US, "%.2f em", config.lyricLetterSpacing), config.lyricLetterSpacing, -0.04f..0.12f, palette.highlight) { v -> onUpdate { it.copy(lyricLetterSpacing = v) } }
                        Text("Lyrics Alignment", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        AestheticChipRow(
                            items = AestheticTextAlign.entries.map { it.label to (config.textAlign == it) },
                            accent = palette.highlight,
                            accentText = palette.highlightText,
                            scrollable = false,
                        ) { idx ->
                            val picked = AestheticTextAlign.entries[idx]
                            onUpdate { it.copy(textAlign = picked) }
                        }
                        SettingToggleRow("Media Controls", config.showMediaControls, palette.highlight) { v -> onUpdate { it.copy(showMediaControls = v) } }
                        SettingToggleRow("Bottom Progress Hairline", config.showBottomProgress, palette.highlight) { v -> onUpdate { it.copy(showBottomProgress = v) } }
                        SettingToggleRow("Show Controls Hint on Open", config.showHint, palette.highlight) { v -> onUpdate { it.copy(showHint = v) } }
                        SettingToggleRow("Instrumental Break Overlay", config.showInstrumentalBreak, palette.highlight) { v -> onUpdate { it.copy(showInstrumentalBreak = v) } }
                        SettingToggleRow("Keep Screen Awake", config.keepScreenOn, palette.highlight) { v -> onUpdate { it.copy(keepScreenOn = v) } }
                        SettingToggleRow("Always-On Display (Lock Screen)", config.showWhenLocked, palette.highlight) { v -> onUpdate { it.copy(showWhenLocked = v) } }
                        SettingToggleRow("Dim Brightness for AOD", config.aodDim, palette.highlight) { v -> onUpdate { it.copy(aodDim = v) } }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.09f)).clickable(onClick = onReset).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text("Reset Defaults", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(palette.highlight.copy(alpha = 0.90f)).clickable(onClick = onExitMode).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text("Exit Showcase", color = palette.highlightText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, accent: Color, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Switch(checked, onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent, uncheckedThumbColor = Color.White.copy(alpha = 0.8f), uncheckedTrackColor = Color.White.copy(alpha = 0.16f)))
    }
}

@Composable
private fun SettingSliderRow(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, accent: Color, onValueChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(valueText, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
        }
        Slider(value, onValueChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f)))
    }
}

/* =========================================================================
 * TEMPLATE: STOCK — Full main lyrics tab view, blur, springs & tap-to-seek
 * ========================================================================= */
@Composable
private fun StockStage(
    lyrics: Lyrics,
    positionMs: State<Long>,
    isPlaying: Boolean,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visualSettings = remember(glow, textScale, animationsEnabled, motionFeel, isWide) {
        LyricVisualSettings(
            inactiveBlur = 6.0f,
            glowIntensity = glow.coerceIn(0f, 2.2f),
            glowRadius = (glow * 0.90f).coerceIn(0.4f, 2.0f),
            jumpStrength = if (animationsEnabled) motionFeel.jumpMul else 0f,
            lyricsSize = (if (isWide) 0.88f else 0.94f) * textScale,
        )
    }
    val syncMode = when {
        !animationsEnabled || lyricAnim == AestheticLyricAnim.NONE || lyricAnim == AestheticLyricAnim.LINE -> LyricsSyncMode.LINE
        lyricAnim == AestheticLyricAnim.WORD -> LyricsSyncMode.WORD
        else -> LyricsSyncMode.SYLLABLE
    }
    Box(
        modifier
            .padding(
                top = if (topClockActive) 118.dp else if (isWide) 12.dp else 44.dp,
                bottom = if (isWide) 18.dp else 24.dp,
                start = if (isWide) 12.dp else 0.dp,
                end = if (isWide) 16.dp else 0.dp,
            ),
    ) {
        CompositionLocalProvider(
            LocalLyricVisualSettings provides visualSettings,
            LocalLyricsColor provides palette.activeText,
            LocalLyricTextStyleOverride provides null,
        ) {
            LyricsView(
                lyrics = lyrics,
                positionMs = positionMs,
                isPlaying = isPlaying,
                syncMode = syncMode,
                multiActiveLines = true,
                onSeek = onSeek,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/* =========================================================================
 * SHARED HELPER: Renders the main lyrics tab SyllableSyncLine animation
 * smoothly inside any template, with safe fallback when disabled/unsynced.
 * ========================================================================= */
@Composable
internal fun MainLyricsText(
    line: AestheticLine,
    songMsState: State<Long>,
    preview: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    glow: Float,
    color: Color,
    fontSp: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    fontFamily: FontFamily = FontFamily.Default,
    fontStyle: FontStyle = FontStyle.Normal,
    letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    lineHeightMul: Float = 1.24f,
    jumpScale: Float = 0.78f,
    oppositeAligned: Boolean = false,
    fillMaxWidth: Boolean = false,
) {
    val typeOverride = LocalAestheticTypeStyle.current
    val resolvedFamily = when (typeOverride.font) {
        AestheticLyricFont.DEFAULT, AestheticLyricFont.ITALIC -> fontFamily
        AestheticLyricFont.SERIF -> FontFamily.Serif
        AestheticLyricFont.MONO -> FontFamily.Monospace
    }
    val resolvedStyle = if (typeOverride.font == AestheticLyricFont.ITALIC) FontStyle.Italic else fontStyle
    val resolvedWeight = typeOverride.weight?.weight ?: fontWeight
    val resolvedSpacing = if (abs(typeOverride.letterSpacingEm) > 0.001f) {
        (fontSp.value * typeOverride.letterSpacingEm).sp
    } else {
        letterSpacing
    }
    val lyricLine = remember(line) {
        val src = line.sourceLine
        if (src != null && src.words.isNotEmpty()) {
            src
        } else {
            LyricLine(
                startTimeMs = line.startMs,
                text = line.text,
                words = line.words.mapIndexed { idx, w ->
                    LyricWord(w.startMs, w.endMs, if (idx < line.words.lastIndex) "${w.text} " else w.text)
                },
                endTimeMs = line.endMs,
                isEstimatedWords = false,
                isSyllablePrecise = false,
                isOppositeAligned = oppositeAligned,
            )
        }
    }
    if (lyricLine.words.isEmpty()) {
        Text("♪", color = color, fontSize = fontSp, fontWeight = resolvedWeight, fontFamily = resolvedFamily, fontStyle = resolvedStyle)
        return
    }
    val visualSettings = remember(glow, fontSp, motionFeel, jumpScale) {
        LyricVisualSettings(
            glowIntensity = (glow * 0.78f).coerceIn(0f, 1.85f),
            glowRadius = (glow * 0.74f).coerceIn(0.35f, 1.65f),
            jumpStrength = (motionFeel.jumpMul * jumpScale).coerceIn(0.25f, 1.05f),
            inactiveBlur = 0f,
            lyricsSize = (fontSp.value / 38.4f).coerceIn(0.38f, 1.55f),
        )
    }
    val textStyle = remember(fontSp, resolvedWeight, resolvedFamily, resolvedStyle, resolvedSpacing, lineHeightMul) {
        TextStyle(
            fontSize = fontSp,
            fontWeight = resolvedWeight,
            fontFamily = resolvedFamily,
            fontStyle = resolvedStyle,
            letterSpacing = resolvedSpacing,
            lineHeight = fontSp * lineHeightMul,
        )
    }
    val syncMode = if (lyricAnim == AestheticLyricAnim.WORD) LyricsSyncMode.WORD else LyricsSyncMode.SYLLABLE
    CompositionLocalProvider(
        LocalLyricVisualSettings provides visualSettings,
        LocalLyricsColor provides color,
        LocalLyricTextStyleOverride provides textStyle,
    ) {
        SyllableSyncLine(
            line = lyricLine,
            syncMode = syncMode,
            progressProvider = { if (preview) Long.MIN_VALUE else songMsState.value },
            isBackground = false,
            isOppositeAligned = oppositeAligned,
            fillMaxWidth = fillMaxWidth,
        )
    }
}

/* =========================================================================
 * TEMPLATE: NOTIFICATIONS — Sleek iOS banners that pop up & smoothly slide
 * away ONLY when the line ends and the next line arrives. Zero ghost cards,
 * zero premature drift, max 1 active SyllableSyncLine for silky 120fps.
 * ========================================================================= */
@Composable
private fun NotificationsStage(
    model: AestheticModel,
    songMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    swipeDir: NotificationSwipe,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    title: String?,
    artist: String?,
    artworkUrl: String?,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val density = LocalDensity.current
    val cardMaxW = if (isWide) min(widthPx * 0.80f, with(density) { 540.dp.toPx() }) else widthPx * 0.90f
    val cardWidthDp = with(density) { cardMaxW.toDp() }
    val fontSp = (if (isWide) 17.5f else 16.5f).sp * textScale
    val anchorTopY = heightPx * (if (topClockActive) 0.34f else if (isWide) 0.25f else 0.33f)

    // Spring-driven transition state: only swaps when `a` advances (line ended & next line started).
    var lastShownIdx by remember(model) { mutableIntStateOf(-1) }
    var exitingLine by remember(model) { mutableStateOf<AestheticLine?>(null) }
    var exitingIdx by remember(model) { mutableIntStateOf(-1) }
    val enterAnim = remember(model) { Animatable(1f) }
    val exitAnim = remember(model) { Animatable(1f) }

    LaunchedEffect(a, animationsEnabled, motionFeel) {
        val prev = lastShownIdx
        lastShownIdx = a
        if (!animationsEnabled) {
            exitingLine = null
            exitingIdx = -1
            enterAnim.snapTo(1f)
            exitAnim.snapTo(1f)
        } else if (prev in lines.indices && prev != a) {
            exitingLine = lines[prev]
            exitingIdx = prev
            exitAnim.snapTo(0f)
            enterAnim.snapTo(0f)
            val speed = motionFeel.speedMul
            val exitJob = launch {
                exitAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = (460f / speed).roundToInt(), easing = FastOutSlowInEasing),
                )
                exitingLine = null
            }
            enterAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 310f * speed),
            )
            exitJob.join()
        } else if (prev == -1) {
            enterAnim.snapTo(0f)
            enterAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 290f * motionFeel.speedMul),
            )
        }
    }

    val curLine = lines[a]
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val cardBgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xEB2A2A31), Color(0xE01A1A20)))
    }
    val cardBorderBrush = remember(palette.highlight, glow) {
        val rim = if (glow > 0.1f) lerp(Color.White, palette.highlight, (0.28f * glow).coerceAtMost(0.42f)) else Color.White
        Brush.verticalGradient(listOf(rim.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f)))
    }

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        // Subtle empty iOS notification-stack depth card tucked neatly underneath (no ghost text, no Artwork!)
        Box(
            modifier = Modifier
                .zIndex(5f)
                .width(cardWidthDp)
                .height(64.dp)
                .graphicsLayer {
                    val p = enterAnim.value
                    translationY = anchorTopY + with(density) { 48.dp.toPx() }
                    scaleX = 0.90f + 0.02f * p
                    scaleY = 0.90f
                    alpha = (0.34f * (if (st.preview) st.previewFade else 1f) * (0.65f + 0.35f * p)).coerceIn(0f, 0.40f)
                }
                .background(Color(0xB01C1C23), cardShape)
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), cardShape),
        )

        // Active iOS notification banner — pops up softly and stays completely still until line ends!
        IosNotificationBanner(
            title = title,
            artist = artist,
            artworkUrl = artworkUrl,
            timestamp = "now",
            line = curLine,
            fontSp = fontSp,
            accent = palette.highlight,
            accentText = palette.highlightText,
            activeText = palette.activeText,
            cardShape = cardShape,
            bgBrush = cardBgBrush,
            borderBrush = cardBorderBrush,
            glow = glow,
            songMsState = songMsState,
            preview = st.preview,
            isActive = true,
            useMainAnim = useMainAnim,
            lyricAnim = lyricAnim,
            motionFeel = motionFeel,
            showProgress = !st.preview,
            modifier = Modifier
                .zIndex(20f)
                .width(cardWidthDp)
                .graphicsLayer {
                    val p = if (animationsEnabled) enterAnim.value else 1f
                    val inv = 1f - p
                    translationY = anchorTopY + inv * with(density) { 26.dp.toPx() }
                    scaleX = lerpFloat(0.90f, 1f, p)
                    scaleY = lerpFloat(0.90f, 1f, p)
                    alpha = (p.coerceIn(0f, 1f)) * (if (st.preview) st.previewFade else 1f)
                    clip = false
                },
        )

        // Outgoing banner — plain crisp text (zero double spring loops!) sliding smoothly off screen
        val outLine = exitingLine
        if (outLine != null && animationsEnabled) {
            val outDir = when (swipeDir) {
                NotificationSwipe.RIGHT -> 1f
                NotificationSwipe.LEFT -> -1f
                NotificationSwipe.ALTERNATE -> if (exitingIdx % 2 == 0) 1f else -1f
            }
            IosNotificationBanner(
                title = title,
                artist = artist,
                artworkUrl = artworkUrl,
                timestamp = "just now",
                line = outLine,
                fontSp = fontSp,
                accent = palette.highlight,
                accentText = palette.highlightText,
                activeText = palette.activeText,
                cardShape = cardShape,
                bgBrush = cardBgBrush,
                borderBrush = cardBorderBrush,
                glow = 0f,
                songMsState = songMsState,
                preview = true,
                isActive = false,
                useMainAnim = false,
                lyricAnim = lyricAnim,
                motionFeel = motionFeel,
                showProgress = false,
                modifier = Modifier
                    .zIndex(30f)
                    .width(cardWidthDp)
                    .graphicsLayer {
                        val e = exitAnim.value
                        translationX = outDir * e * widthPx * 1.18f
                        translationY = anchorTopY - e * with(density) { 10.dp.toPx() }
                        rotationZ = outDir * e * 4.5f
                        scaleX = lerpFloat(1f, 0.96f, e)
                        scaleY = lerpFloat(1f, 0.96f, e)
                        alpha = (1f - e * 1.08f).coerceIn(0f, 1f)
                    },
            )
        }
    }
}

@Composable
private fun IosNotificationBanner(
    title: String?,
    artist: String?,
    artworkUrl: String?,
    timestamp: String,
    line: AestheticLine,
    fontSp: androidx.compose.ui.unit.TextUnit,
    accent: Color,
    accentText: Color,
    activeText: Color,
    cardShape: RoundedCornerShape,
    bgBrush: Brush,
    borderBrush: Brush,
    glow: Float,
    songMsState: State<Long>,
    preview: Boolean,
    isActive: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    showProgress: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .graphicsLayer {
                shadowElevation = if (glow > 0.05f) (12f + 10f * glow).coerceAtMost(28f) * density else 10f * density
                shape = cardShape
                clip = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    spotShadowColor = accent.copy(alpha = (0.42f * glow.coerceIn(0f, 1.4f)).coerceAtMost(0.55f))
                    ambientShadowColor = Color.Black.copy(alpha = 0.65f)
                }
            }
            .background(bgBrush, cardShape)
            .border(0.9.dp, borderBrush, cardShape)
            .padding(start = 14.dp, end = 16.dp, top = 13.dp, bottom = if (showProgress) 10.dp else 13.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                Artwork(
                    url = artworkUrl,
                    title = title.orEmpty(),
                    corner = 11.dp,
                    modifier = Modifier.size(42.dp),
                )
            } else {
                Box(
                    Modifier
                        .size(42.dp)
                        .background(accent, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(PhosphorIcons.Regular.MusicNotes, null, tint = accentText, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(6.dp).background(accent, CircleShape))
                        Text(
                            text = title.orEmpty().ifBlank { "Now Playing" },
                            color = Color.White.copy(alpha = 0.86f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timestamp,
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (isActive && useMainAnim && line.words.isNotEmpty()) {
                    key(line.startMs, line.text) {
                        MainLyricsText(
                            line = line,
                            songMsState = songMsState,
                            preview = preview,
                            lyricAnim = lyricAnim,
                            motionFeel = motionFeel,
                            glow = glow,
                            color = activeText,
                            fontSp = fontSp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeightMul = 1.24f,
                            jumpScale = 0.68f,
                            fillMaxWidth = false,
                        )
                    }
                } else {
                    val curWord by remember(line, songMsState, preview, isActive) {
                        derivedStateOf {
                            if (!isActive) Int.MAX_VALUE else if (preview) -1 else wordInLine(line, songMsState.value)
                        }
                    }
                    val body = remember(line, curWord, isActive, activeText) {
                        buildAnnotatedString {
                            if (line.words.isEmpty()) {
                                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.8f))) { append("♪") }
                            } else {
                                line.words.forEachIndexed { k, w ->
                                    if (k > 0) append(' ')
                                    val c = if (!isActive || k <= curWord) activeText.copy(alpha = if (isActive) 1f else 0.92f) else activeText.copy(alpha = 0.46f)
                                    withStyle(SpanStyle(color = c)) { append(w.text) }
                                }
                            }
                        }
                    }
                    Text(
                        text = body,
                        fontSize = fontSp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = fontSp * 1.24f,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!artist.isNullOrBlank()) {
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (showProgress) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50)),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val dur = max(1L, line.endMs - line.startMs).toFloat()
                            val p = ((songMsState.value - line.startMs).toFloat() / dur).coerceIn(0f, 1f)
                            scaleX = p
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(accent.copy(alpha = 0.85f), RoundedCornerShape(50)),
                )
            }
        }
    }
}

/* =========================================================================
 * NEW TEMPLATE: VINYL — Spinning classic vinyl disc + live glowing lyrics
 * ========================================================================= */
@Composable
private fun VinylStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    isPlaying: Boolean,
    topClockActive: Boolean,
    isWide: Boolean,
    showArtInLandscape: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    title: String?,
    artist: String?,
    artworkUrl: String?,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val line = lines[a]
    val prev = lines.getOrNull(a - 1)
    val next = lines.getOrNull(a + 1)
    val density = LocalDensity.current
    val showDisc = !isWide || showArtInLandscape
    val mainSp = (if (isWide) 27f else 25f).sp * textScale
    val discDp = with(density) { (if (isWide) min(heightPx * 0.52f, widthPx * 0.30f) else min(widthPx * 0.54f, heightPx * 0.25f)).toDp() }
    val spinAngle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, animationsEnabled, motionFeel) {
        if (!isPlaying || !animationsEnabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                spinAngle.floatValue = (spinAngle.floatValue + dt * 26f * motionFeel.speedMul) % 360f
            }
        }
    }

    val discBlock: @Composable () -> Unit = {
        Box(Modifier.size(discDp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                if (glow > 0.05f) {
                    drawCircle(
                        Brush.radialGradient(listOf(palette.highlight.copy(alpha = (0.30f * glow).coerceAtMost(0.55f)), Color.Transparent), c, r * 1.25f),
                        r * 1.25f,
                        c,
                    )
                }
                drawCircle(Color(0xFF101014), r, c)
                for (g in 1..6) {
                    drawCircle(
                        Color.White.copy(alpha = if (g % 2 == 0) 0.07f else 0.03f),
                        r * (0.44f + g * 0.085f),
                        c,
                        style = Stroke(width = 1.2f),
                    )
                }
            }
            Box(
                Modifier
                    .size(discDp * 0.42f)
                    .graphicsLayer { rotationZ = spinAngle.floatValue }
                    .clip(CircleShape)
                    .background(palette.highlight.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    Artwork(artworkUrl, title.orEmpty(), corner = 999.dp, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(PhosphorIcons.Regular.MusicNotes, null, tint = palette.highlightText, modifier = Modifier.size(28.dp))
                }
                Box(Modifier.size(discDp * 0.08f).background(Color(0xFF0E0E12), CircleShape).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape))
            }
        }
    }

    val lyricsBlock: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.Center, horizontalAlignment = if (isWide && showDisc) Alignment.Start else Alignment.CenterHorizontally) {
            if (!prev?.text.isNullOrBlank()) {
                Text(prev!!.text, color = palette.secondary.copy(alpha = 0.34f), fontSize = (mainSp.value * 0.62f).sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
            }
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = mainSp,
                        fontWeight = FontWeight.ExtraBold,
                        fillMaxWidth = false,
                    )
                }
            } else {
                Text(
                    line.text.ifBlank { "♪" },
                    color = palette.activeText,
                    fontSize = mainSp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = mainSp * 1.2f,
                    textAlign = if (isWide && showDisc) TextAlign.Start else TextAlign.Center,
                )
            }
            if (!next?.text.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(next!!.text, color = palette.secondary.copy(alpha = 0.28f), fontSize = (mainSp.value * 0.62f).sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!title.isNullOrBlank() && showDisc) {
                Spacer(Modifier.height(14.dp))
                Text(
                    listOfNotNull(title, artist?.takeIf { it.isNotBlank() }).joinToString(" · "),
                    color = palette.lyric.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    Box(modifier.padding(horizontal = 24.dp, vertical = if (topClockActive) 96.dp else 24.dp), contentAlignment = Alignment.Center) {
        if (isWide && showDisc) {
            Row(Modifier.fillMaxWidth().widthIn(max = 920.dp), horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                discBlock()
                lyricsBlock(Modifier.weight(1f))
            }
        } else if (showDisc) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                discBlock()
                lyricsBlock(Modifier.fillMaxWidth())
            }
        } else {
            lyricsBlock(Modifier.fillMaxWidth(0.90f))
        }
    }
}

/* =========================================================================
 * NEW TEMPLATE: SPOTLIGHT — Concert beam sweeping over the active lyric
 * ========================================================================= */
@Composable
private fun SpotlightStage(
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
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val line = lines[a]
    val prev = lines.getOrNull(a - 1)
    val next = lines.getOrNull(a + 1)
    val fontSp = (if (isWide) 34f else 30f).sp * textScale
    val beamPath = remember { Path() }

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sway = if (animationsEnabled) sin(wallMsState.value.toFloat() * 0.0009f * motionFeel.speedMul) * size.width * 0.09f else 0f
            val topX = size.width * 0.5f + sway
            val beamCy = size.height * (if (topClockActive) 0.58f else 0.50f)
            beamPath.reset()
            beamPath.moveTo(topX - size.width * 0.06f, 0f)
            beamPath.lineTo(topX + size.width * 0.06f, 0f)
            beamPath.lineTo(size.width * 0.88f + sway * 0.4f, size.height)
            beamPath.lineTo(size.width * 0.12f + sway * 0.4f, size.height)
            beamPath.close()
            drawPath(
                beamPath,
                Brush.verticalGradient(
                    listOf(
                        palette.highlight.copy(alpha = (0.24f * glow.coerceIn(0.4f, 1.8f)).coerceAtMost(0.40f)),
                        palette.lyric.copy(alpha = 0.07f),
                        Color.Transparent,
                    ),
                ),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(palette.highlight.copy(alpha = (0.26f * glow).coerceAtMost(0.48f)), Color.Transparent),
                    Offset(size.width * 0.5f, beamCy),
                    min(size.width, size.height) * 0.42f,
                ),
                min(size.width, size.height) * 0.42f,
                Offset(size.width * 0.5f, beamCy),
            )
        }
        Column(
            Modifier.fillMaxWidth(if (isWide) 0.86f else 0.88f).padding(top = if (topClockActive) 76.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!prev?.text.isNullOrBlank()) {
                Text(prev!!.text, color = Color.White.copy(alpha = 0.18f), fontSize = (fontSp.value * 0.56f).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(contentAlignment = Alignment.Center) {
                if (useMainAnim && line.words.isNotEmpty()) {
                    key(a, line.startMs) {
                        MainLyricsText(
                            line = line,
                            songMsState = songMsState,
                            preview = st.preview,
                            lyricAnim = lyricAnim,
                            motionFeel = motionFeel,
                            glow = glow,
                            color = palette.activeText,
                            fontSp = fontSp,
                            fontWeight = FontWeight.Black,
                            fillMaxWidth = false,
                        )
                    }
                } else {
                    Text(
                        line.text.ifBlank { "♪" },
                        color = palette.activeText,
                        style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.78f), blurRadius = 22f * glow)) else TextStyle.Default,
                        fontSize = fontSp,
                        fontWeight = FontWeight.Black,
                        lineHeight = fontSp * 1.18f,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (!next?.text.isNullOrBlank()) {
                Text(next!!.text, color = Color.White.copy(alpha = 0.16f), fontSize = (fontSp.value * 0.56f).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/* =========================================================================
 * NEW TEMPLATE: MAGAZINE — High-fashion editorial serif quote poster
 * ========================================================================= */
@Composable
private fun MagazineStage(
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
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val line = lines[a]
    val fontSp = (if (isWide) 32f else 30f).sp * textScale
    val trackNo = String.format(Locale.US, "%02d / %02d", a + 1, max(1, lines.size))

    Column(
        modifier.padding(horizontal = if (isWide) 42.dp else 28.dp, vertical = if (topClockActive) 104.dp else 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(trackNo, color = palette.highlight, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.18f)))
            Text(formatClockMs(songMsState.value), color = Color.White.copy(alpha = 0.52f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(10.dp))
        Text("“", color = palette.highlight.copy(alpha = 0.65f), fontFamily = FontFamily.Serif, fontSize = (fontSp.value * 2.1f).sp, lineHeight = (fontSp.value * 1.15f).sp, fontWeight = FontWeight.Black)
        Box(
            Modifier.graphicsLayer {
                val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (340f / motionFeel.speedMul))
                alpha = lerpFloat(0.20f, 1f, p)
                translationY = (1f - p) * 18f
            },
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = fontSp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        lineHeightMul = 1.24f,
                        fillMaxWidth = false,
                    )
                }
            } else {
                Text(
                    line.text.ifBlank { "♪" },
                    color = palette.activeText,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = fontSp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = fontSp * 1.24f,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.width(56.dp).height(2.dp).background(palette.highlight))
        Spacer(Modifier.height(10.dp))
        Text(
            listOfNotNull(title?.uppercase(Locale.getDefault()), artist?.takeIf { it.isNotBlank() }).joinToString("  —  "),
            color = Color.White.copy(alpha = 0.56f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/* =========================================================================
 * NEW TEMPLATE: AURORA — Dreamy waving light ribbons & floating glass pill
 * ========================================================================= */
@Composable
private fun AuroraStage(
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
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val line = lines[a]
    val next = lines.getOrNull(a + 1)
    val fontSp = (if (isWide) 27f else 24f).sp * textScale
    val ribbonPath = remember { Path() }

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = if (animationsEnabled) (wallMsState.value.toFloat() / 1000f) * motionFeel.speedMul else 0f
            val bands = listOf(
                Triple(0.36f, palette.highlight, 0.24f),
                Triple(0.50f, palette.lyric, 0.20f),
                Triple(0.64f, palette.secondary, 0.14f),
            )
            bands.forEachIndexed { idx, (yFrac, col, baseA) ->
                ribbonPath.reset()
                val cy = size.height * yFrac
                ribbonPath.moveTo(0f, cy)
                val segs = 12
                for (s in 1..segs) {
                    val u = s.toFloat() / segs
                    val x = size.width * u
                    val wave = sin(u * PI.toFloat() * 2.2f + t * (0.45f + idx * 0.15f) + idx * 1.4f) * size.height * 0.09f
                    ribbonPath.lineTo(x, cy + wave)
                }
                drawPath(
                    ribbonPath,
                    col.copy(alpha = (baseA * glow.coerceIn(0.4f, 1.8f)).coerceAtMost(0.42f)),
                    style = Stroke(width = size.height * 0.16f, cap = StrokeCap.Round),
                )
            }
        }
        Column(
            Modifier
                .padding(horizontal = 24.dp, vertical = if (topClockActive) 92.dp else 20.dp)
                .widthIn(max = if (isWide) 680.dp else 440.dp)
                .background(Color(0xA614141B), RoundedCornerShape(28.dp))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), palette.highlight.copy(alpha = 0.18f))), RoundedCornerShape(28.dp))
                .padding(horizontal = 26.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = fontSp,
                        fontWeight = FontWeight.Bold,
                        fillMaxWidth = false,
                    )
                }
            } else {
                Text(
                    line.text.ifBlank { "♪" },
                    color = palette.activeText,
                    fontSize = fontSp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = fontSp * 1.24f,
                    textAlign = TextAlign.Center,
                )
            }
            if (!next?.text.isNullOrBlank()) {
                Text(
                    next!!.text,
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = (fontSp.value * 0.56f).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/* =========================================================================
 * NEW TEMPLATE: CINEMA — Letterbox movie subtitle bars & glowing film text
 * ========================================================================= */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun CinemaStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    durationMs: Long,
    palette: AestheticPalette,
    isPlaying: Boolean,
    topClockActive: Boolean,
    isWide: Boolean,
    controlsVisible: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    cinemaMedia: AestheticCinemaMedia,
    artworkUrl: String?,
    title: String?,
    canvas: CanvasClip?,
    canSwitchVideo: Boolean,
    isWatchingVideo: Boolean,
    videoOn: Boolean,
    videoPlayer: Player?,
    videoAttachKey: Any?,
    videoProtected: Boolean = false,
    onToggleVideo: () -> Unit,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val fontSp = (if (isWide) 24f else 21f).sp * textScale
    val density = LocalDensity.current

    val effectiveMedia = when (cinemaMedia) {
        AestheticCinemaMedia.VIDEO -> if (videoOn && videoPlayer != null) AestheticCinemaMedia.VIDEO else if (canvas != null) AestheticCinemaMedia.CANVAS else AestheticCinemaMedia.ART
        AestheticCinemaMedia.CANVAS -> if (canvas != null) AestheticCinemaMedia.CANVAS else AestheticCinemaMedia.ART
        AestheticCinemaMedia.ART -> AestheticCinemaMedia.ART
        AestheticCinemaMedia.AUTO -> when {
            isWatchingVideo && videoOn && videoPlayer != null -> AestheticCinemaMedia.VIDEO
            canvas != null -> AestheticCinemaMedia.CANVAS
            else -> AestheticCinemaMedia.ART
        }
    }

    val blurEffect = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val px = with(density) { 26.dp.toPx() }
                RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
            }.getOrNull()
        } else null
    }

    val subtitleBottomPad by animateDpAsState(
        targetValue = when {
            controlsVisible && isWide -> 158.dp
            controlsVisible -> 236.dp
            isWide -> 44.dp
            else -> 76.dp
        },
        animationSpec = tween(260),
        label = "cinemaSubtitlePad",
    )

    Box(modifier.clipToBounds().background(Color.Black)) {
        // Cinema backdrop media: Music Video, Canvas (video/image), or Album Art!
        when (effectiveMedia) {
            AestheticCinemaMedia.VIDEO -> {
                if (videoPlayer != null) {
                    val ratio = rememberVideoRatio(videoPlayer, videoAttachKey).coerceIn(0.4f, 3.0f)
                    if (!isWide && !artworkUrl.isNullOrBlank()) {
                        // Rich theater-style blurred album art backdrop behind portrait video
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .graphicsLayer {
                                    scaleX = 1.18f; scaleY = 1.18f
                                    renderEffect = blurEffect
                                    alpha = 0.42f
                                },
                        )
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.46f)))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (isWide) 0.dp else 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val videoMod = Modifier
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(if (isWide) 0.dp else 18.dp))
                            .then(
                                if (!isWide) Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                                else Modifier,
                            )
                        if (videoProtected) {
                            VideoSurface(
                                player = videoPlayer,
                                attachKey = videoAttachKey,
                                modifier = videoMod,
                            )
                        } else {
                            val videoContext = androidx.compose.ui.platform.LocalContext.current
                            val textureView = remember(videoContext) { android.view.TextureView(videoContext) }
                            DisposableEffect(videoPlayer, textureView, videoAttachKey) {
                                runCatching { videoPlayer.setVideoTextureView(textureView) }
                                onDispose { runCatching { videoPlayer.clearVideoTextureView(textureView) } }
                            }
                            androidx.compose.ui.viewinterop.AndroidView(
                                factory = { textureView },
                                modifier = videoMod,
                            )
                        }
                    }
                }
            }
            AestheticCinemaMedia.CANVAS -> {
                if (canvas != null) {
                    if (canvas.isVideo) {
                        CanvasSurface(
                            url = canvas.url,
                            isPlaying = isPlaying,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        AsyncImage(
                            model = canvas.url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clipToBounds().graphicsLayer {
                                val t = if (animationsEnabled && isPlaying) wallMsState.value.toFloat() / 1000f else 0f
                                val s = 1.04f + 0.05f * (0.5f + 0.5f * sin(t * 0.16f))
                                scaleX = s; scaleY = s
                            },
                        )
                    }
                }
            }
            else -> {
                if (!artworkUrl.isNullOrBlank()) {
                    // Ambient blurred full-bleed fill (clipped so it never bleeds across StandBy sidebar)
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clipToBounds().graphicsLayer {
                            scaleX = 1.18f; scaleY = 1.18f
                            alpha = 0.55f
                            renderEffect = blurEffect
                        },
                    )
                    // Centered crisp album cover with dedicated clearance ABOVE subtitle + timestamp
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(
                                top = if (topClockActive) 138.dp else if (isWide) 18.dp else 60.dp,
                                bottom = if (controlsVisible) (if (isWide) 208.dp else 328.dp) else (if (isWide) 144.dp else 204.dp),
                                start = 28.dp,
                                end = 28.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artSize = minOf(
                            with(density) { widthPx.toDp() } * (if (isWide) 0.36f else 0.70f),
                            with(density) { heightPx.toDp() } * (if (isWide) 0.42f else 0.38f),
                            280.dp,
                        ).coerceAtLeast(96.dp)
                        Artwork(
                            url = artworkUrl,
                            title = title.orEmpty(),
                            corner = 20.dp,
                            modifier = Modifier
                                .size(artSize)
                                .graphicsLayer {
                                    val drift = animationsEnabled && isPlaying
                                    val t = wallMsState.value.toFloat() / 1000f
                                    val s = if (drift) 1f + 0.03f * (0.5f + 0.5f * sin(t * 0.22f)) else 1f
                                    scaleX = s; scaleY = s
                                    shadowElevation = 28f
                                    clip = true
                                    shape = RoundedCornerShape(20.dp)
                                },
                        )
                    }
                } else {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(
                            Brush.radialGradient(
                                listOf(palette.highlight.copy(alpha = (0.18f * glow).coerceAtMost(0.32f)), Color.Black),
                                center = Offset(size.width / 2f, size.height * 0.48f),
                                radius = max(size.width, size.height) * 0.72f,
                            ),
                        )
                    }
                }
            }
        }

        // Cinematic top & bottom atmospheric gradients (keeps clock clean & unclipped!)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(if (isWide) 64.dp else if (topClockActive) 156.dp else 96.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.42f), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(if (controlsVisible) 0.58f else 0.42f)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f), Color.Black.copy(alpha = 0.94f)))),
        )

        // Small Cinema source badge (top-left, subtle when controls visible)
        if (controlsVisible && !topClockActive) {
            Text(
                effectiveMedia.label.uppercase(Locale.US),
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = if (isWide) 18.dp else 44.dp, start = 20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.46f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        // Subtle timestamp & sleek hairline progress just below the subtitle line
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(if (isWide) 0.90f else 0.92f)
                .padding(bottom = subtitleBottomPad)
                .graphicsLayer {
                    val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (260f / motionFeel.speedMul))
                    alpha = lerpFloat(0.18f, 1f, p) * st.previewFade
                    translationY = (1f - p) * 10f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = fontSp,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Normal,
                        lineHeightMul = 1.28f,
                        jumpScale = 0.58f,
                        fillMaxWidth = false,
                    )
                }
            } else {
                Text(
                    line.text.ifBlank { "♪" },
                    color = palette.activeText,
                    style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.92f), Offset(0f, 3f), blurRadius = 10f)),
                    fontSize = fontSp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = fontSp * 1.28f,
                    textAlign = TextAlign.Center,
                )
            }
            if (durationMs > 0L) {
                val frac = (songMsState.value.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "${formatClockMs(songMsState.value)} / ${formatClockMs(durationMs)}",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.4.sp,
                    )
                    Box(
                        Modifier
                            .width(if (isWide) 180.dp else 132.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac)
                                .background(palette.highlight.copy(alpha = 0.85f)),
                        )
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * NEW TEMPLATE: PULSE WAVE — Live animated equalizer bars behind lyrics
 * ========================================================================= */
@Composable
private fun PulseWaveStage(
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
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val next = lines.getOrNull(a + 1)
    val fontSp = (if (isWide) 32f else 28f).sp * textScale
    val barCount = if (isWide) 32 else 22

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = if (isPlaying && animationsEnabled) (wallMsState.value.toFloat() / 1000f) * motionFeel.speedMul else 0f
            val cy = size.height * (if (topClockActive) 0.58f else 0.50f)
            val usableW = size.width * 0.86f
            val startX = (size.width - usableW) / 2f
            val step = usableW / barCount
            val barW = max(3f, step * 0.42f)
            for (b in 0 until barCount) {
                val u = b.toFloat() / max(1, barCount - 1)
                val envelope = sin(u * PI.toFloat()).coerceIn(0.18f, 1f)
                val amp = 0.25f + 0.75f * abs(sin(t * 3.1f + b * 0.55f) * sin(t * 1.4f + b * 0.27f + 0.9f))
                val h = size.height * (0.06f + 0.22f * amp * envelope)
                val x = startX + b * step + (step - barW) / 2f
                val col = lerp(palette.lyric, palette.highlight, u)
                drawRoundRect(
                    color = col.copy(alpha = (0.20f + 0.22f * amp) * glow.coerceIn(0.4f, 1.5f).coerceAtMost(0.45f)),
                    topLeft = Offset(x, cy - h / 2f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }
        }
        Column(
            Modifier.fillMaxWidth(if (isWide) 0.84f else 0.88f).padding(top = if (topClockActive) 76.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = fontSp,
                        fontWeight = FontWeight.Black,
                        fillMaxWidth = false,
                    )
                }
            } else {
                Text(
                    line.text.ifBlank { "♪" },
                    color = palette.activeText,
                    style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.75f), blurRadius = 20f * glow)) else TextStyle.Default,
                    fontSize = fontSp,
                    fontWeight = FontWeight.Black,
                    lineHeight = fontSp * 1.18f,
                    textAlign = TextAlign.Center,
                )
            }
            if (!next?.text.isNullOrBlank()) {
                Text(next!!.text, color = palette.secondary.copy(alpha = 0.36f), fontSize = (fontSp.value * 0.54f).sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
    }
}

/* =========================================================================
 * NEW TEMPLATE: FOCUS SPLIT — Bold hero line + crisp next preview (alignable)
 * ========================================================================= */
@Composable
private fun DualFocusStage(
    model: AestheticModel,
    songMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    textAlign: AestheticTextAlign,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val next = lines.getOrNull(a + 1)
    val mainSp = (if (isWide) 40f else 34f).sp * textScale

    Column(
        modifier.padding(horizontal = if (isWide) 38.dp else 26.dp, vertical = if (topClockActive) 104.dp else 30.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = textAlign.colAlign,
    ) {
        Box(
            Modifier.graphicsLayer {
                val p = if (!animationsEnabled || st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / (300f / motionFeel.speedMul))
                alpha = lerpFloat(0.22f, 1f, p)
                translationY = (1f - p) * 18f
            },
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = mainSp,
                        fontWeight = FontWeight.Black,
                        lineHeightMul = 1.14f,
                        oppositeAligned = textAlign == AestheticTextAlign.RIGHT,
                        fillMaxWidth = textAlign != AestheticTextAlign.CENTER,
                    )
                }
            } else {
                Text(
                    line.text.ifBlank { "♪" },
                    color = palette.activeText,
                    style = if (glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = 0.72f), blurRadius = 22f * glow)) else TextStyle.Default,
                    fontSize = mainSp,
                    fontWeight = FontWeight.Black,
                    lineHeight = mainSp * 1.14f,
                    textAlign = textAlign.textAlign,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.width(46.dp).height(3.dp).background(palette.highlight.copy(alpha = 0.85f), RoundedCornerShape(50)))
        if (!next?.text.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
                next!!.text,
                color = palette.secondary.copy(alpha = 0.40f),
                fontSize = (mainSp.value * 0.46f).sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = (mainSp.value * 0.60f).sp,
                textAlign = textAlign.textAlign,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/* =========================================================================
 * NEW TEMPLATE: STAGE BAR — Concert lower-stage card & rising bokeh orbs
 * ========================================================================= */
@Composable
private fun KaraokeBarStage(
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
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index.coerceIn(0, lines.lastIndex)
    val line = lines[a]
    val next = lines.getOrNull(a + 1)
    val fontSp = (if (isWide) 26f else 22f).sp * textScale
    val orbs = remember { List(14) { i -> Triple((hashSigned(seedOf(i, 4, 31)) + 1f) / 2f, (hashSigned(seedOf(i, 5, 32)) + 1f) / 2f, 22f + (i % 5) * 16f) } }

    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val t = if (animationsEnabled) (wallMsState.value.toFloat() / 1000f) * motionFeel.speedMul else 0f
            orbs.forEachIndexed { idx, (ux, uy, rad) ->
                val y = ((uy - t * (0.015f + (idx % 3) * 0.006f)) % 1f + 1f) % 1f
                val x = ux + sin(t * 0.4f + idx) * 0.03f
                val col = if (idx % 2 == 0) palette.highlight else palette.lyric
                drawCircle(
                    col.copy(alpha = (0.09f * glow.coerceIn(0.4f, 1.5f)).coerceAtMost(0.16f)),
                    rad * (1f + 0.12f * sin(t + idx)),
                    Offset(x * size.width, y * size.height),
                )
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 22.dp, end = 22.dp, bottom = if (isWide) 92.dp else 138.dp)
                .widthIn(max = if (isWide) 680.dp else 460.dp)
                .fillMaxWidth()
                .background(Color(0xD2121217), RoundedCornerShape(24.dp))
                .border(1.dp, Brush.horizontalGradient(listOf(palette.highlight.copy(alpha = 0.55f), palette.lyric.copy(alpha = 0.25f))), RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = fontSp,
                        fontWeight = FontWeight.ExtraBold,
                        fillMaxWidth = false,
                    )
                }
            } else {
                Text(line.text.ifBlank { "♪" }, color = palette.activeText, fontSize = fontSp, fontWeight = FontWeight.ExtraBold, lineHeight = fontSp * 1.22f)
            }
            if (!next?.text.isNullOrBlank()) {
                Text(next!!.text, color = Color.White.copy(alpha = 0.42f), fontSize = (fontSp.value * 0.58f).sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val dur = max(1L, line.endMs - line.startMs).toFloat()
                            scaleX = ((songMsState.value - line.startMs).toFloat() / dur).coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(palette.highlight, RoundedCornerShape(50)),
                )
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: POSTER (SplitCard) — Editorial album art + lyrics showcase
 * ========================================================================= */
@Composable
private fun SplitCardStage(
    model: AestheticModel,
    songMsState: State<Long>,
    durationMs: Long,
    palette: AestheticPalette,
    isWide: Boolean,
    showArtInLandscape: Boolean,
    glow: Float,
    textScale: Float,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    title: String?,
    artist: String?,
    artworkUrl: String?,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val line = lines[a]
    val prevLine = lines.getOrNull(a - 1)
    val nextLine = lines.getOrNull(a + 1)
    val showArt = !isWide || showArtInLandscape
    val progress by remember(durationMs, songMsState) { derivedStateOf { if (durationMs > 0L) (songMsState.value.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f } }
    val density = LocalDensity.current
    val mainSp = (if (isWide) (if (showArt) 28f else 34f) else 30f).sp * textScale

    val contentBlock: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.Center, horizontalAlignment = if (isWide && showArt) Alignment.Start else Alignment.CenterHorizontally) {
            if (!prevLine?.text.isNullOrBlank()) {
                Text(prevLine!!.text, color = palette.secondary.copy(alpha = 0.36f), fontSize = (mainSp.value * 0.62f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (isWide && showArt) TextAlign.Start else TextAlign.Center)
                Spacer(Modifier.height(8.dp))
            }
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = glow,
                        color = palette.activeText,
                        fontSp = mainSp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeightMul = 1.18f,
                        fillMaxWidth = false,
                    )
                }
            } else {
                val curWord by remember(a, line, songMsState) { derivedStateOf { if (st.preview) -1 else wordInLine(line, songMsState.value) } }
                Text(
                    buildAnnotatedString {
                        if (line.words.isEmpty()) withStyle(SpanStyle(color = palette.lyric)) { append("♪") }
                        else line.words.forEachIndexed { k, w ->
                            if (k > 0) append(' ')
                            withStyle(SpanStyle(color = if (k <= curWord) palette.activeText else palette.secondary.copy(alpha = 0.55f), shadow = if (k == curWord && glow > 0.05f) Shadow(palette.highlight.copy(alpha = 0.85f), blurRadius = 18f * glow) else null)) { append(w.text) }
                        }
                    },
                    fontSize = mainSp, fontWeight = FontWeight.ExtraBold, lineHeight = mainSp * 1.18f,
                    textAlign = if (isWide && showArt) TextAlign.Start else TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val p = if (st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / 320f)
                        alpha = lerpFloat(0.25f, 1f, p)
                        translationY = (1f - p) * 20f
                    },
                )
            }
            if (!nextLine?.text.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(nextLine!!.text, color = palette.secondary.copy(alpha = 0.32f), fontSize = (mainSp.value * 0.62f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (isWide && showArt) TextAlign.Start else TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth(if (isWide) 0.9f else 0.72f).height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(palette.highlight))
            }
        }
    }

    Box(modifier.padding(horizontal = 24.dp, vertical = if (isWide) 24.dp else 96.dp), contentAlignment = Alignment.Center) {
        if (isWide && showArt) {
            Row(Modifier.fillMaxWidth().widthIn(max = 920.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Artwork(artworkUrl, title.orEmpty(), corner = 24.dp, modifier = Modifier.size(with(density) { (min(heightPx * 0.56f, widthPx * 0.32f)).toDp() }))
                    Text(title.orEmpty(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!artist.isNullOrBlank()) Text(artist, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                contentBlock(Modifier.weight(1f))
            }
        } else if (showArt) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Artwork(artworkUrl, title.orEmpty(), corner = 26.dp, modifier = Modifier.size(with(density) { (min(widthPx * 0.58f, heightPx * 0.28f)).toDp() }))
                contentBlock(Modifier.fillMaxWidth())
            }
        } else {
            contentBlock(Modifier.fillMaxWidth(0.88f))
        }
    }
}

/* =========================================================================
 * TEMPLATE: NEON — Wide poster display with intense dual glow & pulse
 * ========================================================================= */
@Composable
private fun NeonStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val line = lines[a]
    val fontSp = (if (isWide) 36f else 34f).sp * textScale

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val pulse = 0.85f + 0.15f * sin(wallMsState.value.toFloat() * 0.004f)
            val cy = size.height * (if (topClockActive) 0.58f else 0.50f)
            drawCircle(
                Brush.radialGradient(listOf(palette.highlight.copy(alpha = (0.28f * glow).coerceAtMost(0.55f) * pulse), Color.Transparent), Offset(size.width / 2f, cy), min(size.width, size.height) * 0.48f),
                min(size.width, size.height) * 0.48f, Offset(size.width / 2f, cy),
            )
        }
        Box(
            Modifier.fillMaxWidth(if (isWide) 0.88f else 0.90f).padding(top = if (topClockActive) 80.dp else 0.dp)
                .graphicsLayer {
                    val p = if (st.preview) 1f else easeOutCubic((songMsState.value - line.startMs).toFloat() / 280f)
                    val s = lerpFloat(0.90f, 1.0f, p)
                    scaleX = s; scaleY = s; alpha = lerpFloat(0.1f, 1f, p) * st.previewFade
                },
            contentAlignment = Alignment.Center,
        ) {
            if (useMainAnim && line.words.isNotEmpty()) {
                key(a, line.startMs) {
                    MainLyricsText(
                        line = line,
                        songMsState = songMsState,
                        preview = st.preview,
                        lyricAnim = lyricAnim,
                        motionFeel = motionFeel,
                        glow = (glow * 1.25f).coerceAtMost(2f),
                        color = palette.activeText,
                        fontSp = fontSp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        lineHeightMul = 1.18f,
                        fillMaxWidth = false,
                    )
                }
            } else {
                val curWord by remember(a, line, songMsState) { derivedStateOf { if (st.preview) -1 else wordInLine(line, songMsState.value) } }
                Text(
                    text = buildAnnotatedString {
                        if (line.words.isEmpty()) withStyle(SpanStyle(color = palette.activeText)) { append("♪") }
                        else line.words.forEachIndexed { k, w ->
                            if (k > 0) append(' ')
                            val active = k == curWord
                            val sung = k < curWord
                            withStyle(
                                SpanStyle(
                                    color = when { active -> palette.activeText; sung -> palette.lyric; else -> palette.secondary.copy(alpha = 0.35f) },
                                    shadow = if ((active || sung) && glow > 0.05f) Shadow(if (active) palette.highlight else palette.lyric, blurRadius = (if (active) 32f else 18f) * glow) else null,
                                ),
                            ) { append(w.text.uppercase(Locale.getDefault())) }
                        }
                    },
                    fontSize = fontSp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, lineHeight = fontSp * 1.18f, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE: TYPEWRITER — Minimal cinema centered typewriter
 * ========================================================================= */
@Composable
private fun TypewriterStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    useMainAnim: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val state by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val st = state ?: return
    val a = st.index
    val line = lines[a]
    val prev = lines.getOrNull(a - 1)
    val cursorOn by remember { derivedStateOf { ((wallMsState.value / 480L) % 2L) == 0L } }
    val fontSp = (if (isWide) 26f else 24f).sp * textScale

    Column(
        modifier.padding(horizontal = 32.dp, vertical = if (topClockActive) 100.dp else 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        if (!prev?.text.isNullOrBlank()) {
            Text(prev!!.text, color = palette.secondary.copy(alpha = 0.28f), fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = (fontSp.value * 0.72f).sp, textAlign = TextAlign.Center, maxLines = 2)
            Spacer(Modifier.height(16.dp))
        }
        if (useMainAnim && line.words.isNotEmpty()) {
            key(a, line.startMs) {
                MainLyricsText(
                    line = line,
                    songMsState = songMsState,
                    preview = st.preview,
                    lyricAnim = lyricAnim,
                    motionFeel = motionFeel,
                    glow = glow,
                    color = palette.activeText,
                    fontSp = fontSp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Serif,
                    lineHeightMul = 1.35f,
                    fillMaxWidth = false,
                )
            }
        } else {
            val shownText by remember(a, line, songMsState, st.preview) {
                derivedStateOf {
                    if (st.preview) line.text else {
                        val t = songMsState.value
                        val sb = StringBuilder()
                        for ((wi, w) in line.words.withIndex()) {
                            if (t < w.startMs) break
                            if (wi > 0) sb.append(' ')
                            val span = max(80f, (w.endMs - w.startMs) * 0.65f)
                            val n = ceil(w.text.length * clamp01((t - w.startMs).toFloat() / span)).toInt().coerceIn(0, w.text.length)
                            sb.append(w.text.substring(0, n))
                        }
                        sb.toString()
                    }
                }
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = if (st.preview) palette.secondary.copy(alpha = 0.65f) else palette.activeText, shadow = if (glow > 0.05f) Shadow(palette.highlight.copy(alpha = 0.5f * glow), blurRadius = 14f * glow) else null)) { append(shownText) }
                    if (cursorOn) withStyle(SpanStyle(color = palette.highlight)) { append(" |") }
                },
                fontFamily = FontFamily.Serif, fontSize = fontSp, fontWeight = FontWeight.Medium, lineHeight = fontSp * 1.35f, textAlign = TextAlign.Center,
            )
        }
    }
}

/* =========================================================================
 * Style 1: SHIP — Strong 3D pop-out active word with damped inertia & glow
 * ========================================================================= */
private data class ShipWordMetric(val fontPx: Float, val boxW: Float, val boxH: Float, val style: TextStyle)

@Composable
private fun ShipStage(
    model: AestheticModel, songMsState: State<Long>, wallMsState: State<Long>, palette: AestheticPalette,
    topClockActive: Boolean, isWide: Boolean, glow: Float, textScale: Float, widthPx: Float, heightPx: Float, modifier: Modifier = Modifier,
) {
    val words = model.words; if (words.isEmpty()) return
    val density = LocalDensity.current; val textMeasurer = rememberTextMeasurer()
    val focusY = heightPx * (if (topClockActive) 0.62f else 0.52f)
    val baseSizePx = min(heightPx * (if (isWide) 0.20f else 0.17f), widthPx * 0.20f) * textScale

    val metrics = remember(model, widthPx, heightPx, textScale, density) {
        Array(words.size) { idx ->
            val w = words[idx].text
            var fPx = baseSizePx * shipScale(w)
            val approxW = fPx * max(1.8f, w.length * 0.64f + 0.28f)
            if (approxW > widthPx * 0.84f) fPx *= (widthPx * 0.84f / approxW)
            val fSp = with(density) { fPx.toSp() }
            val style = TextStyle(fontSize = fSp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.03f * fSp.value).sp, lineHeight = fSp)
            val measured = textMeasurer.measure(w, style = style, maxLines = 1, softWrap = false)
            ShipWordMetric(fPx, measured.size.width + fPx * 0.28f, measured.size.height + fPx * 0.18f, style)
        }
    }

    val history = 6; val lookahead = 3
    val activeIdx by remember(model, songMsState) { derivedStateOf { val i = activeWordIndex(model, songMsState.value); if (i >= 0) i else 0 } }
    val c = activeIdx; val from = max(0, c - history); val to = min(words.lastIndex, c + lookahead)
    val stackY = remember(metrics) {
        val arr = FloatArray(words.size)
        for (i in 1 until words.size) {
            val lineGap = if (words[i].lineIndex != words[i - 1].lineIndex) 0.20f * min(metrics[i - 1].fontPx, metrics[i].fontPx) else 0f
            arr[i] = arr[i - 1] + metrics[i - 1].fontPx * 0.47f + metrics[i].fontPx * 0.47f + lineGap - 0.12f * metrics[i].fontPx
        }
        arr
    }
    val cameraY = remember(model) { mutableFloatStateOf(stackY[c]) }
    LaunchedEffect(c, stackY) {
        val target = stackY[c]; var last = withFrameNanos { it }
        while (abs(target - cameraY.floatValue) > 0.3f) {
            withFrameNanos { now -> val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f); last = now; cameraY.floatValue += (target - cameraY.floatValue) * (1f - exp(-11.5f * dt)) }
        }
        cameraY.floatValue = target
    }
    val tau = (PI * 2.0).toFloat()
    Box(
        modifier.graphicsLayer {
            val wMs = wallMsState.value.toFloat()
            translationX = 0.018f * widthPx * sin(tau * wMs / 21_000f)
            rotationX = 6.5f * sin(tau * wMs / 13_000f + 1f)
            rotationY = 12f * sin(tau * wMs / 17_000f) + 4f * sin(tau * wMs / 7_300f)
            cameraDistance = 14f * density.density
            transformOrigin = TransformOrigin(0.5f, focusY / max(1f, heightPx))
        },
    ) {
        for (i in from..to) {
            key(i) {
                val word = words[i]; val m = metrics[i]; val cur = words[c]
                val xShift = hashSigned(i + 1) * widthPx * 0.036f
                val enterMs = min(230f, max(85f, (cur.endMs - cur.startMs) * 0.78f))
                val animScale by animateFloatAsState(when { i == c -> 1.13f; i < c -> max(0.62f, 0.90f - 0.065f * (c - i)); else -> max(0.70f, 0.88f - 0.06f * (i - c)) }, spring(0.62f, 340f), label = "shipPop")
                val textColor by remember(i, c, palette, songMsState) {
                    derivedStateOf {
                        val t = songMsState.value; val preview = t < words.first().startMs
                        when { preview -> palette.secondary; i == c -> lerp(palette.secondary, palette.activeText, easeOutCubic(clamp01((t - cur.startMs).toFloat() / 140f))); i == c - 1 -> lerp(palette.activeText, palette.lyric, easeOutCubic(clamp01((t - cur.startMs).toFloat() / enterMs))); i < c -> palette.lyric; else -> palette.secondary }
                    }
                }
                val isFocused = i == c
                Box(
                    Modifier.zIndex(if (isFocused) 60f else if (i < c) 25f - (c - i) else 10f - (i - c))
                        .size(with(density) { m.boxW.toDp() }, with(density) { m.boxH.toDp() })
                        .graphicsLayer {
                            val t = songMsState.value; val preview = t < words.first().startMs
                            val y = focusY + (stackY[i] - cameraY.floatValue)
                            translationX = (widthPx - m.boxW) / 2f + xShift; translationY = y - m.boxH / 2f
                            scaleX = animScale; scaleY = animScale
                            val baseA = when { preview -> if (i == c) 0.72f else if (i == c + 1) 0.34f else 0.14f; isFocused -> 1f; i < c -> (1f - min(0.62f, 0.14f * (c - i))) * clamp01(history - (c - i - 1f)); else -> if (i == c + 1) 0.56f else if (i == c + 2) 0.28f else 0.14f }
                            alpha = baseA * clockFade(topClockActive, y, heightPx)
                        }
                        .drawWithContent {
                            val t = songMsState.value; val preview = t < words.first().startMs
                            val boxA = when { preview -> 0f; isFocused -> 1f; i == c - 1 -> 1f - clamp01((t - cur.startMs).toFloat() / enterMs * 1.9f); else -> 0f }
                            if (boxA > 0.01f) {
                                val wipe = if (isFocused) easeOutCubic(clamp01((t - cur.startMs).toFloat() / 140f)) else 1f
                                val drawW = size.width * wipe
                                if (isFocused && glow > 0.05f) drawRoundRect(Brush.radialGradient(listOf(palette.highlight.copy(alpha = (0.48f * glow).coerceAtMost(0.85f) * boxA), Color.Transparent), Offset(drawW / 2f, size.height / 2f), max(size.width, size.height) * (0.72f + 0.22f * glow)), Offset(-28f, -24f), Size(size.width + 56f, size.height + 48f))
                                drawRoundRect(palette.highlight.copy(alpha = boxA), size = Size(drawW, size.height), cornerRadius = CornerRadius(m.fontPx * 0.05f))
                            }
                            drawContent()
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(word.text, color = textColor, style = if (isFocused && glow > 0.05f) m.style.copy(shadow = Shadow(palette.highlight.copy(alpha = (0.65f * glow).coerceAtMost(0.95f)), blurRadius = 18f * glow)) else m.style, maxLines = 1, softWrap = false) }
            }
        }
    }
}

/* =========================================================================
 * Style 2: FISHEYE — Real AGSL convex glass dome shader + curved fallback
 * ========================================================================= */
@Composable
private fun FisheyeStage(
    model: AestheticModel, songMsState: State<Long>, palette: AestheticPalette, topClockActive: Boolean, isWide: Boolean,
    glow: Float, textScale: Float, widthPx: Float, heightPx: Float, visual: Boolean = false, modifier: Modifier = Modifier,
) {
    val words = model.words; if (words.isEmpty()) return
    val density = LocalDensity.current
    val activeIdx by remember(model, songMsState) { derivedStateOf { val i = activeWordIndex(model, songMsState.value); if (i >= 0) i.coerceIn(0, words.lastIndex) else 0 } }
    val c = activeIdx.coerceIn(0, words.lastIndex); val from = max(0, c - 6); val to = min(words.lastIndex, c + 6)
    val baseSizePx = min(heightPx * (if (isWide) 0.11f else 0.088f), widthPx * 0.095f) * textScale
    val fSp = with(density) { baseSizePx.toSp() }
    val lensRadius = min(heightPx, widthPx) * (if (isWide) 0.72f else 0.62f)
    val centerY = heightPx * (if (topClockActive) 0.56f else 0.50f)
    val stackY = remember(model, baseSizePx) {
        val arr = FloatArray(words.size)
        for (i in 1 until words.size) arr[i] = arr[i - 1] + baseSizePx * 1.18f + if (words[i].lineIndex != words[i - 1].lineIndex) baseSizePx * 0.28f else 0f
        arr
    }
    val cameraY = remember(model) { mutableFloatStateOf(stackY.getOrElse(c) { 0f }) }
    LaunchedEffect(c, stackY) {
        val target = stackY.getOrElse(c) { 0f }; var last = withFrameNanos { it }
        while (abs(target - cameraY.floatValue) > 0.3f) {
            withFrameNanos { now -> val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f); last = now; cameraY.floatValue += (target - cameraY.floatValue) * (1f - exp(-11.0f * dt)) }
        }
        cameraY.floatValue = target
    }
    val lensEffect = remember(widthPx, heightPx, centerY, lensRadius) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && widthPx > 1f && heightPx > 1f) {
            runCatching {
                val s = RuntimeShader(FISHEYE_AGSL)
                s.setFloatUniform("res", widthPx, heightPx); s.setFloatUniform("center", widthPx * 0.5f, centerY)
                s.setFloatUniform("strength", 0.44f); s.setFloatUniform("radius", lensRadius); s.setFloatUniform("aberration", 0.028f)
                RenderEffect.createRuntimeShaderEffect(s, "content").asComposeRenderEffect()
            }.getOrNull()
        } else null
    }
    val highlightInk = remember(palette.highlight, palette.highlightText) {
        val bgLum = palette.highlight.luminance()
        val fgLum = palette.highlightText.luminance()
        val ratio = (max(bgLum, fgLum) + 0.05f) / (min(bgLum, fgLum) + 0.05f)
        if (ratio >= 3.0f) palette.highlightText
        else if (bgLum > 0.45f) Color(0xFF101014) else Color.White
    }
    val cur = words[c]; val enterMs = min(240f, max(90f, (cur.endMs - cur.startMs) * 0.8f))
    val wordPadH = with(density) { (baseSizePx * 0.16f).toDp() }
    val wordPadV = with(density) { (baseSizePx * 0.06f).toDp() }
    val iconSizeDp = with(density) { (baseSizePx * 0.78f).toDp() }
    val iconGapDp = with(density) { (baseSizePx * 0.18f).toDp() }
    Box(modifier.graphicsLayer { if (lensEffect != null) renderEffect = lensEffect }) {
        for (i in from..to) {
            key(i) {
                val word = words[i]; val isCurrent = i == c
                val iconRef = if (visual) remember(word.text) { AestheticWordIcons.resolve(word.text) } else null
                val textColor by remember(i, c, palette, highlightInk, songMsState) {
                    derivedStateOf {
                        val t = songMsState.value; val preview = t < words.first().startMs
                        when {
                            preview -> palette.secondary
                            isCurrent -> {
                                val wipe = easeOutCubic(clamp01((t - cur.startMs).toFloat() / 150f))
                                lerp(palette.secondary, highlightInk, wipe)
                            }
                            i == c - 1 -> {
                                val boxA = 1f - clamp01((t - cur.startMs).toFloat() / 220f)
                                if (boxA > 0.5f) highlightInk else palette.lyric
                            }
                            i < c -> palette.lyric
                            else -> palette.secondary
                        }
                    }
                }
                val showIcon by remember(i, c, iconRef, songMsState) {
                    derivedStateOf {
                        if (!visual || iconRef == null) false
                        else {
                            val t = songMsState.value
                            val preview = t < words.first().startMs
                            !preview && i <= c
                        }
                    }
                }
                Row(
                    Modifier.align(Alignment.TopCenter)
                        .graphicsLayer {
                            val t = songMsState.value; val preview = t < words.first().startMs
                            val rawRelY = stackY[i] - cameraY.floatValue
                            val normR = (abs(rawRelY) / max(1f, lensRadius)).coerceIn(0f, 1.35f)
                            val dome = if (normR < 1f) sqrt(1f - normR * normR) else 0f
                            val fallback = lensEffect == null
                            val warpedY = if (fallback) centerY + rawRelY * lerpFloat(0.68f, 1.24f, dome) else centerY + rawRelY
                            translationY = warpedY - baseSizePx * 0.65f
                            if (fallback) { val mag = lerpFloat(0.66f, 1.48f, dome.pow(1.35f)); scaleX = mag * lerpFloat(0.84f, 1.08f, dome); scaleY = mag * lerpFloat(0.68f, 1.04f, dome); rotationX = (-rawRelY / max(1f, lensRadius)).coerceIn(-1f, 1f) * 42f; cameraDistance = 10f * density.density }
                            else { val pop = if (isCurrent) lerpFloat(0.92f, 1.05f, easeOutBack(clamp01((t - cur.startMs).toFloat() / enterMs))) else 1f; scaleX = pop; scaleY = pop }
                            val baseA = when { preview -> if (i == c) 0.68f else if (i == c + 1) 0.36f else 0.18f; isCurrent -> 1f; i < c -> (1f - min(0.55f, 0.10f * (c - i))) * clamp01(6 - (c - i - 1f)); else -> if (i == c + 1) 0.62f else if (i == c + 2) 0.36f else 0.18f }
                            alpha = baseA * lerpFloat(1f, 0.42f, clamp01((normR - 0.62f) / 0.48f)) * clockFade(topClockActive, warpedY, heightPx)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(iconGapDp),
                ) {
                    Box(
                        Modifier
                            .drawWithContent {
                                val t = songMsState.value; val preview = t < words.first().startMs
                                val boxA = when { preview -> 0f; isCurrent -> 1f; i == c - 1 -> 1f - clamp01((t - cur.startMs).toFloat() / 220f); else -> 0f }
                                if (boxA > 0.01f) {
                                    val frac = if (isCurrent) easeOutCubic(clamp01((t - cur.startMs).toFloat() / 150f)) else 1f
                                    drawRoundRect(
                                        palette.highlight.copy(alpha = boxA),
                                        size = Size(size.width * frac, size.height),
                                        cornerRadius = CornerRadius(baseSizePx * 0.08f),
                                    )
                                }
                                drawContent()
                            }
                            .padding(horizontal = wordPadH, vertical = wordPadV),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            word.text,
                            color = textColor,
                            fontSize = fSp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.02f * fSp.value).sp,
                            style = if (isCurrent && glow > 0.05f) TextStyle(shadow = Shadow(palette.highlight.copy(alpha = (0.55f * glow).coerceAtMost(0.85f)), blurRadius = 14f * glow)) else TextStyle.Default,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    if (showIcon && iconRef != null) {
                        WordIconGlyph(
                            ref = iconRef,
                            tint = palette.highlight,
                            size = iconSizeDp,
                            emojiSp = fSp * 0.72f,
                            modifier = Modifier.graphicsLayer {
                                if (isCurrent) {
                                    val t = songMsState.value
                                    val p = clamp01((t - cur.startMs - 60L).toFloat() / 320f)
                                    val eased = easeOutBack(p)
                                    scaleX = lerpFloat(0.25f, 1f, eased)
                                    scaleY = lerpFloat(0.25f, 1f, eased)
                                    rotationZ = lerpFloat(-14f, 0f, eased)
                                    alpha = clamp01(p * 2.2f)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * Style 3: LINES — Fixed landscape proportions & instant preview!
 * ========================================================================= */
@Composable
private fun LinesStage(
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
    widthPx: Float,
    heightPx: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current; val lines = model.lines
    val colorSungOnly = LocalLyricsColorSungOnly.current && palette.activeText != Color.White
    val st by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val curState = st ?: return
    val a = curState.index; val activeLine = lines[a]
    val fontPx = min(heightPx * (if (isWide) 0.072f else 0.054f), widthPx * (if (isWide) 0.054f else 0.066f)) * textScale
    val fontSp = with(density) { fontPx.toSp() }
    val focusY = heightPx * (if (topClockActive) 0.56f else 0.46f)
    val lineGapPx = fontPx * 0.62f
    val availWidthPx = (widthPx * 0.84f).coerceAtLeast(fontPx * 6f)
    val approxCharsPerLine = (availWidthPx / (fontPx * 0.56f)).coerceAtLeast(10f)
    val distOpacity = remember { floatArrayOf(1f, 0.52f, 0.30f, 0.18f, 0.10f) }

    val measuredHeights = remember(model, (widthPx / 8f).roundToInt(), (fontPx / 2f).roundToInt(), useMainAnim) {
        mutableStateMapOf<Int, Float>()
    }
    val heightOf: (Int) -> Float = { idx ->
        measuredHeights[idx] ?: run {
            val rawLines = ceil(lines[idx].text.length.coerceAtLeast(1) / approxCharsPerLine).toInt()
            val cap = if (idx == a && useMainAnim) 5 else 2
            fontPx * 1.28f * rawLines.coerceIn(1, cap)
        }
    }
    val centers = FloatArray(lines.size)
    var cursorY = 0f
    for (idx in lines.indices) {
        val h = heightOf(idx)
        centers[idx] = cursorY + h * 0.5f
        cursorY += h + lineGapPx
    }
    val targetScrollY = centers[a]

    val smoothLineIdx = remember(model) { mutableFloatStateOf(a.toFloat()) }
    val smoothScrollY = remember(model) { mutableFloatStateOf(targetScrollY) }
    LaunchedEffect(a) {
        val target = a.toFloat(); var last = withFrameNanos { it }
        while (abs(target - smoothLineIdx.floatValue) > 0.004f) {
            withFrameNanos { now -> val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f); last = now; smoothLineIdx.floatValue += (target - smoothLineIdx.floatValue) * (1f - exp(-8.8f * dt)) }
        }
        smoothLineIdx.floatValue = target
    }
    LaunchedEffect(targetScrollY) {
        if (abs(targetScrollY - smoothScrollY.floatValue) > heightPx * 1.4f) {
            smoothScrollY.floatValue = targetScrollY
            return@LaunchedEffect
        }
        var last = withFrameNanos { it }
        while (abs(targetScrollY - smoothScrollY.floatValue) > 0.5f) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                smoothScrollY.floatValue += (targetScrollY - smoothScrollY.floatValue) * (1f - exp(-10.5f * dt))
            }
        }
        smoothScrollY.floatValue = targetScrollY
    }
    val blurCache = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Array(4) { tier ->
            val px = with(density) { (tier * 1.3f).dp.toPx() }.coerceAtMost(14f)
            if (px > 0.5f) RenderEffect.createBlurEffect(px, px, Shader.TileMode.DECAL).asComposeRenderEffect() else null
        } else null
    }
    Box(modifier) {
        val lo = max(0, a - 2); val hi = min(lines.lastIndex, a + 3)
        for (i in lo..hi) {
            key(i) {
                val d = i - a; val line = lines[i]; val blurTier = max(0, abs(d) - 1).coerceAtMost(3)
                val lineHeightPx = heightOf(i)
                Box(
                    Modifier.fillMaxWidth().padding(horizontal = with(density) { (widthPx * 0.08f).toDp() })
                        .onSizeChanged { sz ->
                            val measured = sz.height.toFloat()
                            if (measured > 0f && abs((measuredHeights[i] ?: 0f) - measured) > 1.5f) {
                                measuredHeights[i] = measured
                            }
                        }
                        .graphicsLayer {
                            val delta = i - smoothLineIdx.floatValue; val focus = clamp01(1f - abs(delta))
                            val y = focusY + (centers[i] - smoothScrollY.floatValue)
                            translationY = y - lineHeightPx * 0.5f
                            val s = lerpFloat(0.90f, 1.03f, focus); scaleX = s; scaleY = s
                            val dim = if (curState.preview) 0f else gapDim(activeLine, lines.getOrNull(a + 1), songMsState.value)
                            alpha = lerpFloat(distOpacity[min(distOpacity.lastIndex, abs(d))], 1f, focus) * (1f - 0.5f * dim * if (d == 0) 1f else 0.5f) * clockFade(topClockActive, y, heightPx) * curState.previewFade
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            renderEffect = blurCache?.get(blurTier)
                        },
                ) {
                    if (d == 0 && useMainAnim && line.words.isNotEmpty()) {
                        MainLyricsText(
                            line = line,
                            songMsState = songMsState,
                            preview = curState.preview,
                            lyricAnim = lyricAnim,
                            motionFeel = motionFeel,
                            glow = glow,
                            color = palette.activeText,
                            fontSp = fontSp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.02f * fontSp.value).sp,
                            lineHeightMul = 1.22f,
                            fillMaxWidth = true,
                        )
                    } else {
                        val wordStep by remember(i, a, line, songMsState) { derivedStateOf { if (d != 0 || curState.preview) -1 else wordInLine(line, songMsState.value) } }
                        val fillBucket by remember(i, a, wordStep, songMsState) {
                            derivedStateOf {
                                if (d != 0 || wordStep !in line.words.indices) 0 else {
                                    val w = line.words[wordStep]
                                    (clamp01((songMsState.value - w.startMs).toFloat() / max(1L, w.endMs - w.startMs).toFloat()) * 10f).roundToInt()
                                }
                            }
                        }
                        val annotated = remember(line, d, wordStep, fillBucket, palette, glow, colorSungOnly) {
                            buildAnnotatedString {
                                if (line.words.isEmpty()) withStyle(SpanStyle(color = palette.secondary.copy(alpha = 0.5f))) { append("• • •") }
                                else line.words.forEachIndexed { k, w ->
                                    if (k > 0) append(' ')
                                    val c = when {
                                        d < 0 || (d == 0 && k < wordStep) -> if (colorSungOnly) palette.activeText else palette.lyric
                                        d == 0 && k == wordStep -> lerp(
                                            if (colorSungOnly) Color.White.copy(alpha = 0.88f) else palette.secondary.copy(alpha = 0.55f),
                                            palette.activeText,
                                            easeOutCubic(fillBucket / 10f),
                                        )
                                        else -> if (colorSungOnly) Color.White.copy(alpha = 0.88f) else palette.secondary.copy(alpha = 0.50f)
                                    }
                                    val shadowTint = if (colorSungOnly) palette.activeText else palette.highlight
                                    withStyle(SpanStyle(color = c, shadow = if (d == 0 && k == wordStep && glow > 0.05f) Shadow(shadowTint.copy(alpha = (0.72f * glow).coerceAtMost(0.95f)), blurRadius = fontPx * 0.45f * glow) else null)) { append(w.text) }
                                }
                            }
                        }
                        Text(annotated, fontSize = fontSp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02f * fontSp.value).sp, lineHeight = fontSp * 1.22f, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * Style 4: CODE — Fixed landscape bounds, wrapping, zero cutoff!
 * ========================================================================= */
@Composable
private fun CodeStage(
    model: AestheticModel, songMsState: State<Long>, wallMsState: State<Long>, palette: AestheticPalette,
    topClockActive: Boolean, isWide: Boolean, glow: Float, textScale: Float, widthPx: Float, heightPx: Float, visual: Boolean = false, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current; val lines = model.lines
    val st by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val curState = st ?: return
    val a = curState.index.coerceIn(0, lines.lastIndex); val activeLine = lines[a]
    val maxRows = if (isWide) 5 else 7
    val fontPx = min(heightPx * (if (isWide) 0.044f else 0.028f), widthPx * (if (isWide) 0.028f else 0.036f)) * textScale
    val fontSp = with(density) { fontPx.toSp() }
    val cursorOn by remember { derivedStateOf { ((wallMsState.value / 530L) % 2L) == 0L } }

    val typedTick by remember(model, a, songMsState) {
        derivedStateOf {
            val t = songMsState.value
            if (curState.preview) 0 else {
                var chars = 0
                for (w in activeLine.words) { if (t < w.startMs) break; chars += ceil(w.text.length * clamp01((t - w.startMs).toFloat() / max(90f, (w.endMs - w.startMs) * 0.7f))).toInt() }
                chars + (if (activeLine.words.isNotEmpty() && t - activeLine.endMs > 1_500L) ((((t - activeLine.endMs - 1_500L) / 450L) % 4L).toInt() + 100) * 1000 else 0)
            }
        }
    }
    val rows = remember(model, a, typedTick, palette, glow, curState.preview, visual, fontSp) {
        val t = songMsState.value; val startIdx = max(0, a - maxRows + 1)
        val out = mutableListOf<Triple<Int, androidx.compose.ui.text.AnnotatedString, Boolean>>()
        val inlineMap = mutableMapOf<String, InlineTextContent>()
        var typing = false
        for (i in startIdx..a) {
            val line = lines[i]
            if (line.words.isEmpty()) { out.add(Triple(i + 1, buildAnnotatedString { withStyle(SpanStyle(color = palette.secondary.copy(alpha = 0.6f), fontStyle = FontStyle.Italic)) { append("// ♪") } }, false)); continue }
            val text = buildAnnotatedString {
                val isCur = i == a
                for ((wi, w) in line.words.withIndex()) {
                    if (isCur && !curState.preview && t < w.startMs) break
                    val shown = if (!isCur || curState.preview) w.text else {
                        val n = ceil(w.text.length * clamp01((t - w.startMs).toFloat() / max(90f, (w.endMs - w.startMs) * 0.7f))).toInt().coerceIn(0, w.text.length)
                        if (n < w.text.length) typing = true
                        w.text.substring(0, n)
                    }
                    if (wi > 0) append(' ')
                    val isKw = shipScale(w.text) <= 0.52f
                    val wordColor = when { w.text.all { it.isDigit() } -> palette.secondary; isKw -> palette.highlight; else -> palette.lyric }
                    withStyle(SpanStyle(color = wordColor, fontWeight = if (isKw) FontWeight.Bold else FontWeight.Medium, shadow = if (isCur && glow > 0.05f) Shadow(palette.highlight.copy(alpha = (0.45f * glow).coerceAtMost(0.8f)), blurRadius = 10f * glow) else null)) { append(shown) }
                    val wordDone = !isCur || curState.preview || shown.length == w.text.length
                    if (visual && wordDone) {
                        val ref = AestheticWordIcons.resolve(w.text)
                        if (ref != null) {
                            val id = "${ref.cacheKey}|${wordColor.value}"
                            if (!inlineMap.containsKey(id)) {
                                inlineMap[id] = inlineWordIconContent(ref, wordColor, fontSp * 0.92f)
                            }
                            append('\u2009')
                            appendInlineContent(id, " ")
                        }
                    }
                }
            }
            out.add(Triple(i + 1, text, i == a))
        }
        Triple(out.takeLast(maxRows), typing, inlineMap)
    }
    val (visible, typingActive, inlineIcons) = rows
    Box(
        modifier.alpha(curState.previewFade).padding(
            start = with(density) { (widthPx * 0.06f).toDp() }, end = with(density) { (widthPx * 0.06f).toDp() },
            top = with(density) { (heightPx * if (topClockActive) 0.24f else 0.12f).toDp() },
            bottom = with(density) { (heightPx * if (isWide) 0.12f else 0.16f).toDp() },
        ),
    ) {
        Column(Modifier.fillMaxWidth().align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 8.dp)) {
            visible.forEachIndexed { idx, (lineNum, text, isNewest) ->
                Row(
                    Modifier.fillMaxWidth().alpha(max(0.26f, 1f - 0.14f * (visible.lastIndex - idx)))
                        .background(if (isNewest) Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(lineNum.toString().padStart(2, ' '), color = palette.secondary.copy(alpha = if (isNewest) 0.92f else 0.42f), fontFamily = FontFamily.Monospace, fontSize = fontSp, modifier = Modifier.widthIn(min = 26.dp), textAlign = TextAlign.End)
                    Text(
                        text = buildAnnotatedString { append(text); if (isNewest && (typingActive || cursorOn)) withStyle(SpanStyle(color = palette.highlight, fontWeight = FontWeight.Bold)) { append("▌") } },
                        inlineContent = inlineIcons,
                        fontFamily = FontFamily.Monospace, fontSize = fontSp, lineHeight = fontSp * 1.34f, softWrap = true, modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * Style 5: MESSAGES — Uses main lyrics tab SyllableSyncLine animation!
 * ========================================================================= */
@Composable
private fun MessagesStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
    palette: AestheticPalette,
    topClockActive: Boolean,
    isWide: Boolean,
    glow: Float,
    textScale: Float,
    animationsEnabled: Boolean,
    lyricAnim: AestheticLyricAnim,
    motionFeel: AestheticMotionFeel,
    widthPx: Float,
    heightPx: Float,
    visual: Boolean = false,
    controlsVisible: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val st by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val curState = st ?: return
    val shownUpTo = curState.index.coerceIn(0, lines.lastIndex)
    val density = LocalDensity.current
    val sides = remember(lines) {
        val r = ArrayList<Boolean>(lines.size)
        lines.forEachIndexed { i, line ->
            val pause = i > 0 && line.startMs - lines[i - 1].endMs > 2_500L
            r.add(if (i == 0) false else if (pause) !r[i - 1] else r[i - 1])
        }
        r
    }
    val nextIdx = shownUpTo + 1
    val hasTyping by remember(nextIdx, lines, songMsState) {
        derivedStateOf {
            if (curState.preview || nextIdx !in lines.indices) false else {
                val next = lines[nextIdx]
                val fromMs = max(next.startMs - 1_400L, if (nextIdx > 0) lines[nextIdx - 1].startMs + 380L else Long.MIN_VALUE)
                songMsState.value in fromMs until next.startMs && (next.startMs - fromMs) >= 500L
            }
        }
    }

    // Track which line index we first opened at so pre-existing history doesn't pop all at once.
    val initialIdx = remember(model) { shownUpTo }
    val listState = rememberLazyListState()
    var prevShownUpTo by remember(model) { mutableIntStateOf(shownUpTo) }
    val liftAnim = remember(model) { Animatable(0f) }
    LaunchedEffect(shownUpTo, animationsEnabled, motionFeel) {
        val jumpedForward = shownUpTo > prevShownUpTo
        prevShownUpTo = shownUpTo
        if (listState.firstVisibleItemIndex <= 1) {
            listState.scrollToItem(0)
        }
        if (!animationsEnabled || !jumpedForward) {
            liftAnim.snapTo(0f)
        } else {
            // Critically damped single glide per new message — zero overshoot, zero double-jump!
            liftAnim.snapTo(with(density) { 28.dp.toPx() })
            liftAnim.animateTo(0f, spring(dampingRatio = 0.98f, stiffness = 250f * motionFeel.speedMul))
        }
    }

    val fontPx = min(heightPx * (if (isWide) 0.044f else 0.030f), widthPx * (if (isWide) 0.032f else 0.044f)) * textScale
    val fontSp = with(density) { fontPx.toSp() }
    val maxHistory = if (isWide) 10 else 16
    val startIdx = max(0, shownUpTo - (maxHistory - 1))
    val visibleCount = shownUpTo - startIdx + 1
    val useMainLyricsAnim = animationsEnabled && (lyricAnim == AestheticLyricAnim.SYLLABLE || lyricAnim == AestheticLyricAnim.WORD)
    val mainSyncMode = if (lyricAnim == AestheticLyricAnim.WORD) LyricsSyncMode.WORD else LyricsSyncMode.SYLLABLE
    val bubbleVisualSettings = remember(glow, fontSp, motionFeel) {
        LyricVisualSettings(
            glowIntensity = (glow * 0.82f).coerceIn(0f, 1.9f),
            glowRadius = (glow * 0.74f).coerceIn(0.35f, 1.65f),
            jumpStrength = (motionFeel.jumpMul * 0.78f).coerceIn(0.25f, 0.98f),
            inactiveBlur = 0f,
            lyricsSize = (fontSp.value / 38.4f).coerceIn(0.4f, 1.5f),
        )
    }
    val bubbleTextStyle = remember(fontSp) {
        TextStyle(
            fontSize = fontSp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = fontSp * 1.24f,
        )
    }
    val fadeMask = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.20f to Color.Black,
            1f to Color.Black,
        )
    }
    val bottomPadDp by animateDpAsState(
        targetValue = when {
            controlsVisible && isWide -> 186.dp
            controlsVisible -> 224.dp
            isWide -> 46.dp
            else -> 64.dp
        },
        animationSpec = tween(220),
        label = "messagesBottomPad",
    )
    val liveBubbleInk = remember(palette.activeText, palette.highlight, palette.highlightText) {
        val bgLum = palette.highlight.luminance()
        val fgLum = palette.activeText.luminance()
        val ratio = (max(bgLum, fgLum) + 0.05f) / (min(bgLum, fgLum) + 0.05f)
        if (ratio >= 3.0f) palette.activeText
        else {
            val htLum = palette.highlightText.luminance()
            val htRatio = (max(bgLum, htLum) + 0.05f) / (min(bgLum, htLum) + 0.05f)
            if (htRatio >= 3.0f) palette.highlightText
            else if (bgLum > 0.45f) Color(0xFF101014) else Color.White
        }
    }

    Box(
        modifier
            .padding(
                start = with(density) { (widthPx * 0.06f).toDp() },
                end = with(density) { (widthPx * 0.06f).toDp() },
                top = with(density) { (heightPx * if (topClockActive) 0.22f else 0.06f).toDp() },
                bottom = bottomPadDp,
            )
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(brush = fadeMask, blendMode = BlendMode.DstIn)
            },
    ) {
        // Show a rich rolling window of recent lyric bubbles (10 wide / 16 portrait)
        // in a reverseLayout chat thread; reserve 46dp at the bottom for typing dots!
        LazyColumn(
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(top = 12.dp, bottom = 46.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = liftAnim.value },
        ) {
            items(
                count = visibleCount,
                key = { pos -> shownUpTo - pos },
            ) { pos ->
                val i = shownUpTo - pos
                run {
                    val line = lines[i]
                    val out = sides[i]
                    val isLive = i == shownUpTo
                    val shape = RoundedCornerShape(20.dp, 20.dp, if (out) 20.dp else 6.dp, if (out) 6.dp else 20.dp)
                    val bubbleBg = when {
                        isLive -> palette.highlight
                        out -> palette.highlight.copy(alpha = 0.28f)
                        else -> palette.secondary.copy(alpha = 0.14f)
                    }
                    // Smooth mount-driven entrance (NEVER touches negative songMs delta -> zero flat squash!)
                    val enterAnim = remember { Animatable(if (i <= initialIdx || !animationsEnabled) 1f else 0f) }
                    LaunchedEffect(i, animationsEnabled) {
                        if (!animationsEnabled) {
                            enterAnim.snapTo(1f)
                        } else if (enterAnim.value < 0.999f) {
                            enterAnim.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 320f * motionFeel.speedMul))
                        }
                    }

                    Box(Modifier.fillMaxWidth(), contentAlignment = if (out) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(
                            Modifier
                                .widthIn(max = with(density) { (widthPx * if (isWide) 0.64f else 0.78f).toDp() })
                                .graphicsLayer {
                                    val p = enterAnim.value.coerceIn(0f, 1.08f)
                                    val s = lerpFloat(0.90f, 1f, p)
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - p.coerceIn(0f, 1f)) * 18f * density.density
                                    alpha = max(0.28f, 1f - 0.065f * (shownUpTo - i)) * p.coerceIn(0f, 1f) * curState.previewFade
                                    transformOrigin = TransformOrigin(if (out) 1f else 0f, 1f)
                                    shadowElevation = if (isLive && glow > 0.05f) (10f + 9f * glow).coerceAtMost(22f) * density.density else 0f
                                    this.shape = shape
                                    clip = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isLive) {
                                        spotShadowColor = palette.highlight.copy(alpha = (0.50f * glow.coerceIn(0f, 1.4f)).coerceAtMost(0.70f))
                                        ambientShadowColor = palette.highlight.copy(alpha = 0.22f)
                                    }
                                }
                                .background(bubbleBg, shape)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            if (visual && line.words.isNotEmpty()) {
                                val startedCount by remember(line, isLive, curState.preview, songMsState) {
                                    derivedStateOf {
                                        when {
                                            !isLive -> line.words.size
                                            curState.preview -> 0
                                            else -> {
                                                val t = songMsState.value
                                                var n = 0
                                                for (w in line.words) {
                                                    if (t >= w.startMs) n++ else break
                                                }
                                                n
                                            }
                                        }
                                    }
                                }
                                val baseColor = when {
                                    isLive -> liveBubbleInk
                                    out -> palette.activeText
                                    else -> palette.secondary
                                }
                                val (annotated, inlineIcons) = remember(line, isLive, startedCount, curState.preview, baseColor, fontSp) {
                                    val inlineMap = mutableMapOf<String, InlineTextContent>()
                                    val text = buildAnnotatedString {
                                        for ((wi, w) in line.words.withIndex()) {
                                            if (wi > 0) append(' ')
                                            val alpha = when {
                                                !isLive -> 0.88f
                                                curState.preview -> 0.78f
                                                wi < startedCount -> 1f
                                                else -> 0.48f
                                            }
                                            val wordColor = baseColor.copy(alpha = alpha)
                                            withStyle(SpanStyle(color = wordColor)) {
                                                append(w.text)
                                            }
                                            val ref = AestheticWordIcons.resolve(w.text)
                                            if (ref != null) {
                                                val id = "${ref.cacheKey}|${wordColor.value}"
                                                if (!inlineMap.containsKey(id)) {
                                                    inlineMap[id] = inlineWordIconContent(ref, wordColor, fontSp * 0.92f)
                                                }
                                                append('\u2009')
                                                appendInlineContent(id, " ")
                                            }
                                        }
                                    }
                                    text to inlineMap
                                }
                                Text(
                                    text = annotated,
                                    inlineContent = inlineIcons,
                                    fontSize = fontSp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = fontSp * 1.24f,
                                )
                            } else if (isLive && useMainLyricsAnim && line.words.isNotEmpty()) {
                                val lyricLine = remember(line) {
                                    val src = line.sourceLine
                                    if (src != null && src.words.isNotEmpty()) src else LyricLine(
                                        startTimeMs = line.startMs,
                                        text = line.text,
                                        words = line.words.mapIndexed { idx, w ->
                                            LyricWord(w.startMs, w.endMs, if (idx < line.words.lastIndex) "${w.text} " else w.text)
                                        },
                                        endTimeMs = line.endMs,
                                        isEstimatedWords = false,
                                        isSyllablePrecise = false,
                                        isOppositeAligned = out,
                                    )
                                }
                                val allowSungOnly = LocalLyricsColorSungOnly.current && liveBubbleInk.luminance() >= 0.35f
                                CompositionLocalProvider(
                                    LocalLyricVisualSettings provides bubbleVisualSettings,
                                    LocalLyricsColor provides liveBubbleInk,
                                    LocalLyricsColorSungOnly provides allowSungOnly,
                                    LocalLyricTextStyleOverride provides bubbleTextStyle,
                                ) {
                                    SyllableSyncLine(
                                        line = lyricLine,
                                        syncMode = mainSyncMode,
                                        progressProvider = { if (curState.preview) Long.MIN_VALUE else songMsState.value },
                                        isBackground = false,
                                        isOppositeAligned = out,
                                        fillMaxWidth = false,
                                    )
                                }
                            } else if (isLive && animationsEnabled && lyricAnim == AestheticLyricAnim.LINE && line.words.isNotEmpty()) {
                                // Smooth character-by-character live typing feel with blinking cursor!
                                val typed by remember(line, songMsState, curState.preview) {
                                    derivedStateOf {
                                        if (curState.preview) line.text else {
                                            val t = songMsState.value
                                            val sb = StringBuilder()
                                            for ((wi, w) in line.words.withIndex()) {
                                                if (t < w.startMs) break
                                                if (wi > 0) sb.append(' ')
                                                val span = max(70f, (w.endMs - w.startMs) * 0.72f)
                                                val n = ceil(w.text.length * clamp01((t - w.startMs).toFloat() / span)).toInt().coerceIn(0, w.text.length)
                                                sb.append(w.text.substring(0, n))
                                            }
                                            if (sb.isEmpty()) line.words.first().text.take(1) else sb.toString()
                                        }
                                    }
                                }
                                val caretOn = ((wallMsState.value / 420L) % 2L) == 0L
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = liveBubbleInk)) { append(typed) }
                                        if (caretOn) withStyle(SpanStyle(color = liveBubbleInk.copy(alpha = 0.72f))) { append("|") }
                                    },
                                    fontSize = fontSp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = fontSp * 1.24f,
                                )
                            } else {
                                val baseColor = when {
                                    isLive -> liveBubbleInk
                                    out -> palette.activeText
                                    else -> palette.secondary
                                }
                                Text(
                                    text = line.text.ifBlank { "♪" },
                                    color = baseColor.copy(alpha = if (isLive) 1f else 0.88f),
                                    fontSize = fontSp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = fontSp * 1.24f,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Typing dots live independently in the reserved bottom lane so messages NEVER jump!
        val nextOut = if (nextIdx in sides.indices) sides[nextIdx] else !sides[shownUpTo]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .align(Alignment.BottomCenter),
            contentAlignment = if (nextOut) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            AnimatedVisibility(
                visible = hasTyping,
                enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(140)),
            ) {
                Row(
                    Modifier
                        .background(
                            if (nextOut) palette.highlight.copy(alpha = 0.34f) else palette.secondary.copy(alpha = 0.18f),
                            RoundedCornerShape(20.dp, 20.dp, if (nextOut) 20.dp else 6.dp, if (nextOut) 6.dp else 20.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(3) { k ->
                        Box(
                            Modifier
                                .size(7.dp)
                                .graphicsLayer {
                                    if (animationsEnabled) {
                                        translationY = -5f * density.density * max(0f, sin((wallMsState.value / 1000f) * motionFeel.speedMul * 2f * PI.toFloat() / 1.05f - k * 0.7f))
                                    }
                                }
                                .clip(CircleShape)
                                .background(palette.secondary.copy(alpha = 0.88f)),
                        )
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * Style 6: CONSTELLATION — Adaptive-speed comet leaving a glowing trail!
 * ========================================================================= */
@Composable
private fun ConstellationStage(
    model: AestheticModel,
    songMsState: State<Long>,
    wallMsState: State<Long>,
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
    val density = LocalDensity.current
    val chunks = remember(model, isWide) { splitConstellationChunks(model.lines, if (isWide) 9 else 7) }
    val st by remember(chunks, songMsState) { derivedStateOf { resolveLineState(chunks, songMsState.value) } }
    val curState = st ?: return
    val a = curState.index.coerceIn(0, chunks.lastIndex)
    val line = chunks[a]
    val words = line.words
    val skyStars = remember {
        List(120) { s ->
            Triple(
                (hashSigned(seedOf(s, 0, 11)) + 1f) / 2f,
                (hashSigned(seedOf(s, 0, 12)) + 1f) / 2f,
                0.14f + 0.44f * ((hashSigned(seedOf(s, 0, 14)) + 1f) / 2f),
            )
        }
    }
    val centerY = heightPx * (if (topClockActive) 0.58f else 0.48f)
    val marginX = widthPx * 0.12f
    val usableW = max(1f, widthPx - marginX * 2f)
    val amp = heightPx * 0.15f
    val pts = remember(model, a, words.size, widthPx, heightPx, topClockActive) {
        val phase = hashSigned(seedOf(a, 0, 1)) * PI.toFloat()
        words.indices.map { k ->
            val u = if (words.size > 1) k.toFloat() / (words.size - 1) else 0.5f
            Offset(marginX + usableW * u, centerY + amp * (0.45f * sin(u * PI.toFloat() * 1.6f + phase) + 0.55f * hashSigned(seedOf(a, k, 3))))
        }
    }
    val cumDist = remember(pts) {
        val arr = FloatArray(pts.size)
        for (k in 1 until pts.size) {
            val dx = pts[k].x - pts[k - 1].x
            val dy = pts[k].y - pts[k - 1].y
            arr[k] = arr[k - 1] + sqrt(dx * dx + dy * dy)
        }
        arr
    }
    val path = remember { Path() }
    val curWord by remember(a, line, songMsState, curState.preview) {
        derivedStateOf { if (curState.preview) -1 else wordInLine(line, songMsState.value) }
    }
    val textMeasurer = rememberTextMeasurer()
    val edgePad = with(density) { 16.dp.toPx() }
    val glowPadDp = 14.dp
    val glowPadPx = with(density) { glowPadDp.toPx() }
    val starGap = with(density) { 14.dp.toPx() }
    val maxWordW = max(1f, widthPx - edgePad * 2f)
    val baseActiveSp = with(density) { (min(heightPx * 0.046f, widthPx * 0.056f)).toSp() * textScale }
    val baseNormalSp = with(density) { (min(heightPx * 0.028f, widthPx * 0.034f)).toSp() * textScale }
    data class WordLayout(val normalW: Float, val normalH: Float, val normalSp: androidx.compose.ui.unit.TextUnit, val activeW: Float, val activeH: Float, val activeSp: androidx.compose.ui.unit.TextUnit)
    val wordBounds = remember(a, line, baseActiveSp, baseNormalSp, maxWordW) {
        words.map { w ->
            val nRaw = textMeasurer.measure(w.text, style = TextStyle(fontSize = baseNormalSp, fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false).size
            val nFit = if (nRaw.width > maxWordW) (maxWordW / nRaw.width.toFloat()).coerceIn(0.45f, 1f) else 1f
            val nSp = baseNormalSp * nFit
            val nSize = if (nFit < 1f) textMeasurer.measure(w.text, style = TextStyle(fontSize = nSp, fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false).size else nRaw

            val aRaw = textMeasurer.measure(w.text, style = TextStyle(fontSize = baseActiveSp, fontWeight = FontWeight.ExtraBold), maxLines = 1, softWrap = false).size
            val aFit = if (aRaw.width > maxWordW) (maxWordW / aRaw.width.toFloat()).coerceIn(0.45f, 1f) else 1f
            val aSp = baseActiveSp * aFit
            val aSize = if (aFit < 1f) textMeasurer.measure(w.text, style = TextStyle(fontSize = aSp, fontWeight = FontWeight.ExtraBold), maxLines = 1, softWrap = false).size else aRaw

            WordLayout(nSize.width.toFloat(), nSize.height.toFloat(), nSp, aSize.width.toFloat(), aSize.height.toFloat(), aSp)
        }
    }

    // Precompute clamped label center + top-left so Canvas glow bursts align 1:1 with Text.
    fun wordRect(k: Int, isCur: Boolean): Triple<Float, Float, Pair<Float, Float>> {
        val pt = pts[k]
        val wb = wordBounds[k]
        val w = if (isCur) wb.activeW else wb.normalW
        val h = if (isCur) wb.activeH else wb.normalH
        val above = if (pts.size == 1) true else pt.y <= ((pts.getOrNull(k - 1)?.y ?: pt.y) + (pts.getOrNull(k + 1)?.y ?: pt.y)) / 2f
        val tx = (pt.x - w / 2f).coerceIn(edgePad, max(edgePad, widthPx - w - edgePad))
        val ty = (if (above) pt.y - h - starGap else pt.y + starGap).coerceIn(edgePad, max(edgePad, heightPx - h - edgePad))
        return Triple(tx, ty, w to h)
    }

    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val t = songMsState.value
            val wallSec = wallMsState.value.toFloat() / 1000f
            val breath = if (animationsEnabled) 0.72f + 0.28f * sin(wallSec * (2f * PI.toFloat()) / 9f) else 0.85f
            val fade = if (curState.preview) curState.previewFade else easeOutCubic((t - line.startMs).toFloat() / 360f)

            // Twinkling background starfield
            skyStars.forEachIndexed { s, (ux, uy, ba) ->
                drawCircle(palette.secondary.copy(alpha = ba * breath), 1.2f + 1.6f * ((hashSigned(seedOf(s, 0, 13)) + 1f) / 2f), Offset(ux * size.width, uy * size.height))
            }

            if (pts.isNotEmpty()) {
                // Ultra-faint constellation guide thread across all stars
                if (pts.size >= 2) {
                    path.reset()
                    path.moveTo(pts[0].x, pts[0].y)
                    for (k in 1..pts.lastIndex) path.lineTo(pts[k].x, pts[k].y)
                    drawPath(path, palette.secondary.copy(alpha = 0.08f * fade), style = Stroke(1.4f, cap = StrokeCap.Round))
                }

                // Compute continuous adaptive comet position between current word star and next word star!
                val safeCur = curWord.coerceIn(-1, pts.lastIndex)
                if (safeCur >= 0) {
                    var segIdx = safeCur
                    var segT = 0f
                    var speedNorm = 0.45f
                    if (animationsEnabled && safeCur < pts.lastIndex && safeCur < words.lastIndex) {
                        val t0 = words[safeCur].startMs
                        val t1 = max(t0 + 80L, words[safeCur + 1].startMs)
                        val segDurMs = (t1 - t0).toFloat()
                        val rawP = ((t - t0).toFloat() / segDurMs).coerceIn(0f, 1f)
                        // Subtle ease-in-out so comet glides gracefully between stars at exact lyric cadence!
                        segT = rawP * rawP * (3f - 2f * rawP)
                        // Faster lyrics -> higher speedNorm -> longer blazing comet tail!
                        speedNorm = clamp01(1f - (segDurMs - 140f) / 900f)
                    } else if (safeCur == pts.lastIndex) {
                        segIdx = pts.lastIndex
                        segT = 0f
                        speedNorm = 0.25f
                    }

                    val headPos = if (segIdx < pts.lastIndex) {
                        Offset(
                            lerpFloat(pts[segIdx].x, pts[segIdx + 1].x, segT),
                            lerpFloat(pts[segIdx].y, pts[segIdx + 1].y, segT),
                        )
                    } else pts.last()

                    val headDist = if (segIdx < pts.lastIndex) {
                        lerpFloat(cumDist[segIdx], cumDist[segIdx + 1], segT)
                    } else cumDist.last()

                    // Persistent soft constellation thread connecting visited stars
                    if (segIdx >= 1 || segT > 0.01f) {
                        path.reset()
                        path.moveTo(pts[0].x, pts[0].y)
                        for (k in 1..segIdx) path.lineTo(pts[k].x, pts[k].y)
                        path.lineTo(headPos.x, headPos.y)
                        drawPath(path, palette.lyric.copy(alpha = 0.34f * fade), style = Stroke(max(1.8f, heightPx * 0.0020f), cap = StrokeCap.Round))
                    }

                    // Helper to sample any arc distance along the constellation polyline
                    fun pointAtDist(targetD: Float): Offset {
                        val d = targetD.coerceIn(0f, cumDist.lastOrNull() ?: 0f)
                        if (pts.size < 2 || d <= 0f) return pts.first()
                        var hi = 1
                        while (hi < cumDist.size && cumDist[hi] < d) hi++
                        if (hi >= cumDist.size) return pts.last()
                        val lo = hi - 1
                        val span = max(0.001f, cumDist[hi] - cumDist[lo])
                        val frac = ((d - cumDist[lo]) / span).coerceIn(0f, 1f)
                        return Offset(lerpFloat(pts[lo].x, pts[hi].x, frac), lerpFloat(pts[lo].y, pts[hi].y, frac))
                    }

                    // Glowing multi-layer tapered comet tail behind headPos
                    if (animationsEnabled && headDist > 2f) {
                        val tailLen = lerpFloat(widthPx * 0.14f, widthPx * 0.34f, speedNorm) * motionFeel.speedMul.coerceIn(0.75f, 1.35f)
                        val effectiveTail = min(headDist, tailLen)
                        val steps = 14
                        for (s in 0 until steps) {
                            val u0 = s.toFloat() / steps.toFloat()
                            val u1 = (s + 1).toFloat() / steps.toFloat()
                            val p0 = pointAtDist(headDist - effectiveTail * (1f - u0))
                            val p1 = pointAtDist(headDist - effectiveTail * (1f - u1))
                            val intensity = u1 * u1
                            // Wide atmospheric halo tail
                            if (glow > 0.05f) {
                                drawLine(
                                    color = palette.highlight.copy(alpha = (intensity * 0.44f * glow).coerceAtMost(0.68f) * fade),
                                    start = p0,
                                    end = p1,
                                    strokeWidth = lerpFloat(2.5f, 14f + 4f * glow, u1),
                                    cap = StrokeCap.Round,
                                )
                            }
                            // Hot white-tinted comet core streak
                            val coreCol = lerp(palette.lyric, palette.activeText, u1 * u1)
                            drawLine(
                                color = coreCol.copy(alpha = (intensity * 0.92f).coerceAtMost(1f) * fade),
                                start = p0,
                                end = p1,
                                strokeWidth = lerpFloat(1.0f, 4.6f, u1),
                                cap = StrokeCap.Round,
                            )
                        }

                        // Sparkling comet stardust motes drifting off the wake
                        val sparkCount = 6
                        for (m in 0 until sparkCount) {
                            val phase = (m.toFloat() / sparkCount) + wallSec * (0.4f + speedNorm * 0.5f)
                            val back = effectiveTail * ((m + 0.6f) / sparkCount.toFloat())
                            val base = pointAtDist(headDist - back)
                            val driftX = sin(phase * 6.28f + m * 1.9f) * 8f
                            val driftY = sin(phase * 4.71f + m * 3.1f) * 11f
                            val sparkAlpha = ((1f - back / max(1f, effectiveTail)) * 0.65f * fade).coerceIn(0f, 0.75f)
                            drawCircle(palette.activeText.copy(alpha = sparkAlpha), 1.4f + (m % 2) * 1.1f, Offset(base.x + driftX, base.y + driftY))
                        }
                    }

                    // Draw individual word stars (sung, active, upcoming) + starlight shockwave ring
                    pts.forEachIndexed { k, pt ->
                        val isCur = k == safeCur
                        val sung = k <= safeCur
                        val ageMs = if (k < words.size) (t - words[k].startMs).coerceAtLeast(0L).toFloat() else 0f
                        val r = lerpFloat(4.8f, if (isCur) 9.5f else 6.4f, if (isCur) easeOutCubic(ageMs / 180f) else if (sung) 1f else 0f)
                        if (isCur && animationsEnabled && ageMs < 520f) {
                            val ringP = easeOutCubic(ageMs / 520f)
                            val ringR = lerpFloat(r * 1.1f, r * (4.8f + 1.4f * glow), ringP)
                            drawCircle(
                                color = palette.activeText.copy(alpha = (1f - ringP) * 0.65f * fade),
                                radius = ringR,
                                center = pt,
                                style = Stroke(width = lerpFloat(3.0f, 0.8f, ringP)),
                            )
                        }
                        if (isCur || (sung && glow > 0.25f)) {
                            val haloR = if (isCur) r * (4.6f + 1.2f * glow) else r * 2.6f
                            drawCircle(Brush.radialGradient(listOf(palette.highlight.copy(alpha = (if (isCur) 0.55f else 0.24f) * fade), Color.Transparent), pt, haloR), haloR, pt)
                        }
                        drawCircle(when { isCur -> palette.activeText.copy(alpha = fade); sung -> palette.lyric.copy(alpha = fade); else -> palette.secondary.copy(alpha = 0.55f * fade) }, r, pt)
                    }

                    // Unclipped multi-lobe Canvas glow bloom behind the currently glowing word!
                    if (glow > 0.05f && safeCur in pts.indices && safeCur < words.size) {
                        val (wx, wy, wh) = wordRect(safeCur, isCur = true)
                        val w = wh.first
                        val h = wh.second
                        val cy = wy + h / 2f
                        val ageMs = (t - words[safeCur].startMs).coerceAtLeast(0L).toFloat()
                        val ignition = if (animationsEnabled) easeOutCubic(ageMs / 420f) else 1f
                        val burst = if (animationsEnabled) 1f + 0.42f * (1f - ignition) else 1f
                        val pulse = if (animationsEnabled) 0.90f + 0.10f * sin(wallSec * 5.2f) else 1f
                        val auraAlpha = ((0.30f + 0.26f * glow) * burst * pulse * fade).coerceAtMost(0.72f)
                        val haloR = max(h * 1.15f, min(w * 0.62f, h * 2.0f)) * (0.90f + 0.25f * glow) * pulse
                        val lobes = if (w > h * 2.2f) listOf(0.28f, 0.5f, 0.72f) else listOf(0.5f)
                        lobes.forEach { frac ->
                            val center = Offset(wx + w * frac, cy)
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(palette.highlight.copy(alpha = auraAlpha), Color.Transparent),
                                    center,
                                    haloR,
                                ),
                                haloR,
                                center,
                            )
                        }
                    }

                    // Radiant moving comet head + 4-point star flare spikes!
                    if (animationsEnabled) {
                        val pulse = 0.88f + 0.12f * sin(wallSec * 6.5f)
                        val headHalo = (26f + 16f * glow + 8f * speedNorm) * pulse
                        drawCircle(
                            Brush.radialGradient(listOf(palette.activeText.copy(alpha = 0.88f * fade), palette.highlight.copy(alpha = 0.45f * fade), Color.Transparent), headPos, headHalo),
                            headHalo,
                            headPos,
                        )
                        val spikeLen = (14f + 8f * speedNorm + 4f * glow) * pulse
                        drawLine(palette.activeText.copy(alpha = 0.90f * fade), Offset(headPos.x - spikeLen, headPos.y), Offset(headPos.x + spikeLen, headPos.y), strokeWidth = 2.0f, cap = StrokeCap.Round)
                        drawLine(palette.activeText.copy(alpha = 0.90f * fade), Offset(headPos.x, headPos.y - spikeLen * 0.85f), Offset(headPos.x, headPos.y + spikeLen * 0.85f), strokeWidth = 2.0f, cap = StrokeCap.Round)
                        drawCircle(Color.White.copy(alpha = fade), 5.6f + 1.8f * speedNorm, headPos)
                    }
                } else {
                    pts.forEach { pt ->
                        drawCircle(palette.secondary.copy(alpha = 0.55f * fade), 4.8f, pt)
                    }
                }
            }
        }
        pts.forEachIndexed { k, pt ->
            val isCur = k == curWord
            val sung = k <= curWord
            val above = if (pts.size == 1) true else pt.y <= ((pts.getOrNull(k - 1)?.y ?: pt.y) + (pts.getOrNull(k + 1)?.y ?: pt.y)) / 2f
            val (tx, ty, wh) = wordRect(k, isCur)
            val wordW = wh.first
            val wb = wordBounds[k]
            val sp = if (isCur) wb.activeSp else wb.normalSp
            val lineFade = if (curState.preview) curState.previewFade else easeOutCubic((songMsState.value - line.startMs).toFloat() / 360f)
            val maxPopScale = ((maxWordW - 4f) / max(1f, wordW)).coerceIn(1f, 1.09f)
            Text(
                words[k].text,
                color = when { isCur -> palette.activeText; sung -> palette.lyric; else -> palette.secondary },
                style = if (isCur && glow > 0.05f) {
                    TextStyle(
                        fontSize = sp,
                        fontWeight = FontWeight.ExtraBold,
                        shadow = Shadow(
                            palette.highlight.copy(alpha = (0.68f * glow).coerceAtMost(0.92f)),
                            blurRadius = (12f + 10f * glow).coerceAtMost(24f),
                        ),
                    )
                } else {
                    TextStyle(fontSize = sp, fontWeight = if (isCur) FontWeight.ExtraBold else FontWeight.Bold)
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .graphicsLayer {
                        val ageMs = if (k < words.size) (songMsState.value - words[k].startMs).coerceAtLeast(0L).toFloat() else 0f
                        val popT = if (isCur && animationsEnabled) easeOutBack(ageMs / 280f) else 1f
                        val settleT = if (isCur && animationsEnabled) easeOutCubic(ageMs / 340f) else 1f
                        val breathe = if (isCur && animationsEnabled) 1f + 0.02f * sin(wallMsState.value.toFloat() / 1000f * 4.6f) else 1f
                        val popScale = if (isCur && animationsEnabled) {
                            (0.86f + 0.14f * popT).coerceAtMost(maxPopScale) * breathe.coerceAtMost(maxPopScale)
                        } else {
                            1f
                        }
                        val liftPx = if (isCur && animationsEnabled) {
                            val dir = if (above) -1f else 1f
                            dir * (1f - settleT) * 14f * motionFeel.jumpMul.coerceIn(0.6f, 1.3f)
                        } else {
                            0f
                        }
                        scaleX = popScale
                        scaleY = popScale
                        translationX = tx - glowPadPx
                        translationY = ty - glowPadPx + liftPx
                        alpha = (when { isCur -> 1f; sung -> 0.88f; else -> 0.45f }) * lineFade
                    }
                    .padding(glowPadDp),
            )
        }
    }
}

/* =========================================================================
 * Style 7: SLOT — Cached per-song word measurement + ultra-fast clipRect!
 * ========================================================================= */
@Composable
private fun SlotStage(
    model: AestheticModel, songMsState: State<Long>, palette: AestheticPalette, topClockActive: Boolean, isWide: Boolean,
    glow: Float, textScale: Float, widthPx: Float, heightPx: Float, modifier: Modifier = Modifier,
) {
    val lines = model.lines
    val st by remember(model, songMsState) { derivedStateOf { resolveLineState(lines, songMsState.value) } }
    val curState = st ?: return
    val a = curState.index; val line = lines[a]
    if (line.words.isEmpty()) return

    val density = LocalDensity.current; val textMeasurer = rememberTextMeasurer()
    val decoysCount = 7; val overshoot = 0.16f
    val centerY = heightPx * (if (topClockActive) 0.56f else 0.48f)
    val fontPx = min(heightPx * (if (isWide) 0.088f else 0.062f), widthPx * (if (isWide) 0.062f else 0.068f)) * textScale
    val fontSp = with(density) { fontPx.toSp() }
    val cellH = fontPx * 1.44f; val padX = fontPx * 0.34f; val gapX = with(density) { 10.dp.toPx() }; val gapY = with(density) { 10.dp.toPx() }
    val maxRowW = widthPx * 0.88f
    val textStyle = remember(fontSp) { TextStyle(fontSize = fontSp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02f * fontSp.value).sp) }

    // Measure every UNIQUE word ONCE per song/size — eliminates ALL per-line freeze & lag!
    val wordLayouts = remember(model, textStyle) {
        HashMap<String, TextLayoutResult>(model.songWords.size).apply {
            model.songWords.forEach { word -> put(word, textMeasurer.measure(word, style = textStyle, maxLines = 1, softWrap = false)) }
        }
    }

    data class SlotCell(val word: AestheticWord, val index: Int, val faces: List<TextLayoutResult>, val cellW: Float, val x: Float, val y: Float)
    val cells = remember(a, line, wordLayouts, widthPx, heightPx, textScale) {
        val widths = line.words.map { w -> (wordLayouts[w.text]?.size?.width?.toFloat() ?: fontPx * w.text.length * 0.6f) + padX * 2f }
        val rows = mutableListOf(mutableListOf<Int>()); var used = 0f
        widths.forEachIndexed { idx, w ->
            val r = rows.last()
            if (r.isNotEmpty() && used + gapX + w > maxRowW) { rows.add(mutableListOf(idx)); used = w } else { used += (if (r.isNotEmpty()) gapX else 0f) + w; r.add(idx) }
        }
        val totalH = rows.size * cellH + (rows.size - 1) * gapY; val topStart = centerY - totalH / 2f
        val built = ArrayList<SlotCell>(line.words.size)
        rows.forEachIndexed { r, idxs ->
            val rowW = idxs.sumOf { widths[it].toDouble() }.toFloat() + (idxs.size - 1) * gapX
            var x = (widthPx - rowW) / 2f; val y = topStart + r * (cellH + gapY)
            idxs.forEach { k ->
                val w = line.words[k]
                val pool = model.songWords.filter { it != w.text && it.length <= w.text.length + 1 }.ifEmpty { model.songWords }
                val faces = (0 until decoysCount).mapNotNull { d ->
                    val pick = pool[floor(((hashSigned(seedOf(a, k, d)) + 1f) / 2f) * pool.size).toInt().coerceIn(0, pool.lastIndex)]
                    wordLayouts[pick]
                } + listOfNotNull(wordLayouts[w.text])
                built.add(SlotCell(w, k, faces, widths[k], x, y)); x += widths[k] + gapX
            }
        }
        built
    }

    Canvas(modifier) {
        val t = songMsState.value
        val change = if (curState.preview) 1f else easeOutCubic((t - line.startMs).toFloat() / 320f)
        val dim = if (curState.preview) 0f else gapDim(line, lines.getOrNull(a + 1), t)
        val groupA = (if (curState.preview) curState.previewFade else change) * (1f - 0.5f * dim)
        val slideY = (1f - change) * heightPx * 0.04f

        cells.forEach { cell ->
            val w = cell.word; val spinMs = min(560f, max(240f, (w.endMs - w.startMs) * 0.9f))
            val started = curState.preview || t >= w.startMs
            val p = if (curState.preview) 1f else clamp01((t - w.startMs).toFloat() / spinMs)
            val realIdx = cell.faces.lastIndex
            val travel = when { p <= 0f -> 0f; p >= 1f -> realIdx.toFloat(); p < 0.78f -> (realIdx + overshoot) * easeOutCubic(p / 0.78f); else -> realIdx + overshoot * (1f - easeOutCubic((p - 0.78f) / 0.22f)) }
            val flash = if (!curState.preview && t >= w.startMs) 1f - clamp01((t - w.startMs - spinMs * 0.6f) / 450f) else 0f
            val isCur = !curState.preview && t >= w.startMs && (cell.index == line.words.lastIndex || t < line.words[cell.index + 1].startMs)
            val left = cell.x; val top = cell.y + slideY; val rad = CornerRadius(fontPx * 0.22f)

            if (isCur && glow > 0.05f) drawRoundRect(palette.highlight.copy(alpha = (0.26f + 0.24f * flash) * glow.coerceAtMost(1.2f) * groupA), Offset(left - 6f, top - 6f), Size(cell.cellW + 12f, cellH + 12f), CornerRadius(fontPx * 0.30f))
            drawRoundRect(if (isCur) palette.highlight.copy(alpha = (0.30f + 0.52f * flash) * groupA) else palette.secondary.copy(alpha = (if (started) 0.08f else 0.12f) * groupA), Offset(left, top), Size(cell.cellW, cellH), rad)
            drawRoundRect((if (isCur) palette.highlight else palette.secondary).copy(alpha = (if (started) 0.48f else 0.30f) * groupA), Offset(left, top), Size(cell.cellW, cellH), rad, style = Stroke(1.6f))

            if (started && cell.faces.isNotEmpty()) {
                clipRect(left, top, left + cell.cellW, top + cellH) {
                    val fiCenter = floor(travel).toInt().coerceIn(0, realIdx)
                    for (fi in max(0, fiCenter - 1)..min(realIdx, fiCenter + 1)) {
                        val m = cell.faces[fi]
                        val oy = (fi - travel) * cellH
                        val distFade = clamp01(1f - abs(fi - travel) * 0.55f)
                        val color = when { fi < realIdx -> palette.secondary.copy(alpha = 0.65f * distFade * groupA); isCur -> palette.activeText.copy(alpha = distFade * groupA); else -> palette.lyric.copy(alpha = distFade * groupA) }
                        drawText(m, color = color, topLeft = Offset(left + (cell.cellW - m.size.width) / 2f, top + (cellH - m.size.height) / 2f + oy))
                    }
                }
            }
        }
    }
}
