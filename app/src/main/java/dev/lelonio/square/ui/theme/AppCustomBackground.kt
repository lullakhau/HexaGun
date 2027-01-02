package dev.lelonio.square.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

@Immutable
data class AppCustomBgConfig(
    val version: Long = 0L,
    val enabled: Boolean = false,
    val applyToApp: Boolean = true,
    val applyToPlayer: Boolean = true,
    val blurDp: Float = 16f,
    val dim: Float = 0.48f,
    val opacity: Float = 0.90f,
    val scale: Float = 1.06f,
    val saturation: Float = 1.0f,
)

enum class AppBgTarget { APP, PLAYER }

object AppCustomBgStore {
    private const val PREFS = "hexagun_app_custom_bg"
    private const val FILE_NAME = "app_custom_bg.jpg"

    private val _state = MutableStateFlow(AppCustomBgConfig())
    val state: StateFlow<AppCustomBgConfig> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun fileFor(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val app = context.applicationContext
        val sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val hasFile = fileFor(app).let { it.exists() && it.length() > 0L }
        val savedVersion = sp.getLong("version", if (hasFile) 1L else 0L)
        _state.value = AppCustomBgConfig(
            version = if (hasFile) savedVersion.coerceAtLeast(1L) else 0L,
            enabled = hasFile && sp.getBoolean("enabled", false),
            applyToApp = sp.getBoolean("apply_app", true),
            applyToPlayer = sp.getBoolean("apply_player", true),
            blurDp = sp.getFloat("blur_dp", 16f).coerceIn(0f, 40f),
            dim = sp.getFloat("dim", 0.48f).coerceIn(0f, 0.90f),
            opacity = sp.getFloat("opacity", 0.90f).coerceIn(0.15f, 1f),
            scale = sp.getFloat("scale", 1.06f).coerceIn(1f, 1.8f),
            saturation = sp.getFloat("saturation", 1.0f).coerceIn(0f, 1.6f),
        )
    }

    fun update(context: Context, transform: (AppCustomBgConfig) -> AppCustomBgConfig) {
        load(context)
        val next = transform(_state.value)
        _state.value = next
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("version", next.version)
            .putBoolean("enabled", next.enabled)
            .putBoolean("apply_app", next.applyToApp)
            .putBoolean("apply_player", next.applyToPlayer)
            .putFloat("blur_dp", next.blurDp)
            .putFloat("dim", next.dim)
            .putFloat("opacity", next.opacity)
            .putFloat("scale", next.scale)
            .putFloat("saturation", next.saturation)
            .apply()
    }

    suspend fun saveFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            app.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            if (maxDim <= 0) return@runCatching false
            var sample = 1
            while (maxDim / sample > 1600) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = app.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@runCatching false
            val target = fileFor(app)
            val tmp = File(app.filesDir, "$FILE_NAME.tmp")
            FileOutputStream(tmp).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (!decoded.isRecycled) decoded.recycle()
            if (target.exists()) target.delete()
            val ok = tmp.renameTo(target)
            if (ok) {
                val ver = System.currentTimeMillis()
                withContext(Dispatchers.Main) {
                    update(app) { it.copy(version = ver, enabled = true) }
                }
            }
            ok
        }.getOrDefault(false)
    }

    suspend fun loadBitmap(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        val f = fileFor(context.applicationContext)
        if (!f.exists() || f.length() <= 0L) return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            if (maxDim <= 0) return@runCatching null
            var sample = 1
            while (maxDim / sample > 1440) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(f.absolutePath, opts)
        }.getOrNull()
    }

    fun clear(context: Context) {
        val app = context.applicationContext
        runCatching { fileFor(app).delete() }
        update(app) { it.copy(version = 0L, enabled = false) }
    }
}

@Composable
fun AppCustomBackgroundLayer(
    target: AppBgTarget,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    LaunchedEffect(context) { AppCustomBgStore.load(context) }
    val cfg by AppCustomBgStore.state.collectAsStateWithLifecycle()

    val active = cfg.enabled && cfg.version > 0L && when (target) {
        AppBgTarget.APP -> cfg.applyToApp
        AppBgTarget.PLAYER -> cfg.applyToPlayer
    }
    if (!active) return

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(cfg.version, active) {
        bitmap = if (active) AppCustomBgStore.loadBitmap(context) else null
    }
    val img = remember(bitmap) { bitmap?.asImageBitmap() } ?: return

    val blurEffect = remember(cfg.blurDp, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && cfg.blurDp > 0.5f) {
            runCatching {
                val px = with(density) { cfg.blurDp.dp.toPx() }.coerceIn(1f, 120f)
                RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
            }.getOrNull()
        } else null
    }

    val satFilter = remember(cfg.saturation) {
        if (abs(cfg.saturation - 1f) < 0.02f) null
        else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(cfg.saturation.coerceIn(0f, 1.8f)) })
    }

    Box(modifier.fillMaxSize()) {
        Image(
            bitmap = img,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = satFilter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = cfg.scale.coerceIn(1f, 1.8f)
                    scaleY = cfg.scale.coerceIn(1f, 1.8f)
                    alpha = cfg.opacity.coerceIn(0.15f, 1f)
                    renderEffect = blurEffect
                },
        )
        if (cfg.dim > 0.01f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = cfg.dim.coerceIn(0f, 0.90f))),
            )
        }
    }
}
