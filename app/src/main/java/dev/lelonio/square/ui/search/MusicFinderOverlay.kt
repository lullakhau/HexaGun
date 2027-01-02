package dev.lelonio.square.ui.search

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.bold.Waveform
import com.adamglin.phosphoricons.regular.X
import dev.lelonio.square.R
import dev.lelonio.square.ui.glass.pressable
import dev.lelonio.square.ui.haptics.FluidHapticEvent
import dev.lelonio.square.ui.haptics.rememberFluidHaptics
import kotlin.math.sin

internal enum class MusicFinderTab { VOICE, SONG }

/** Crisp microphone glyph built inline so no external icon variant is required. */
internal val MusicFinderMicIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "MusicFinderMic",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = SolidColor(Color.White),
            pathFillType = PathFillType.NonZero,
        ) {
            moveTo(12f, 14f)
            curveTo(13.66f, 14f, 15f, 12.66f, 15f, 11f)
            verticalLineTo(5f)
            curveTo(15f, 3.34f, 13.66f, 2f, 12f, 2f)
            curveTo(10.34f, 2f, 9f, 3.34f, 9f, 5f)
            verticalLineTo(11f)
            curveTo(9f, 12.66f, 10.34f, 14f, 12f, 14f)
            close()
            moveTo(17f, 11f)
            curveTo(17f, 13.76f, 14.76f, 16f, 12f, 16f)
            curveTo(9.24f, 16f, 7f, 13.76f, 7f, 11f)
            horizontalLineTo(5f)
            curveTo(5f, 14.53f, 7.61f, 17.43f, 11f, 17.92f)
            verticalLineTo(21f)
            horizontalLineTo(13f)
            verticalLineTo(17.92f)
            curveTo(16.39f, 17.43f, 19f, 14.53f, 19f, 11f)
            horizontalLineTo(17f)
            close()
        }
    }.build()
}

private const val GOOGLE_MUSIC_SEARCH_ACTION = "com.google.android.googlequicksearchbox.MUSIC_SEARCH"

private fun resolveGoogleHumIntent(context: Context): Intent? {
    val intent = Intent(GOOGLE_MUSIC_SEARCH_ACTION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return intent.takeIf { it.resolveActivity(context.packageManager) != null }
}

@Composable
fun MusicFinderOverlay(
    accent: Color,
    initialTab: MusicFinderTab = MusicFinderTab.VOICE,
    onResult: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberFluidHaptics()

    var activeTab by remember { mutableStateOf(initialTab) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var listening by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var listenTrigger by remember { mutableStateOf(0) }

    val speechAvailable = remember(context) { SpeechRecognizer.isRecognitionAvailable(context) }
    val googleHumIntent = remember(context) { resolveGoogleHumIntent(context) }
    val recognizer = remember(context, speechAvailable) {
        if (speechAvailable) runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull() else null
    }

    val msgListening = stringResource(R.string.music_finder_listening)
    val msgNoMatch = stringResource(R.string.music_finder_no_match)
    val msgMicDenied = stringResource(R.string.music_finder_mic_denied)
    val msgUnavailable = stringResource(R.string.music_finder_unavailable)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            listenTrigger++
        } else {
            listening = false
            statusText = msgMicDenied
        }
    }

    fun stopListening() {
        listening = false
        rmsLevel = 0f
        runCatching { recognizer?.cancel() }
    }

    fun startListening() {
        if (!hasMicPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        val rec = recognizer
        if (rec == null) {
            listening = false
            statusText = msgUnavailable
            return
        }
        transcript = ""
        statusText = msgListening
        listening = true
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (activeTab == MusicFinderTab.SONG) "Play, sing or hum a song" else "Speak to search",
            )
        }
        runCatching {
            rec.cancel()
            rec.startListening(intent)
        }.onFailure {
            listening = false
            statusText = msgUnavailable
        }
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listening = true
                statusText = msgListening
            }

            override fun onBeginningOfSpeech() {
                listening = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                rmsLevel = 0f
            }

            override fun onError(error: Int) {
                listening = false
                rmsLevel = 0f
                statusText = when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> msgMicDenied
                    SpeechRecognizer.ERROR_AUDIO,
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                    SpeechRecognizer.ERROR_CLIENT,
                    -> msgUnavailable
                    else -> msgNoMatch
                }
            }

            override fun onResults(results: Bundle?) {
                listening = false
                rmsLevel = 0f
                val best = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (best.isNotEmpty()) {
                    haptics.play(FluidHapticEvent.Confirm)
                    onResult(best)
                } else {
                    statusText = msgNoMatch
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    transcript = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose {
            runCatching {
                recognizer?.cancel()
                recognizer?.destroy()
            }
        }
    }

    LaunchedEffect(listenTrigger) {
        startListening()
    }

    BackHandler(onBack = {
        stopListening()
        onDismiss()
    })

    val smoothRms by animateFloatAsState(
        targetValue = if (listening) rmsLevel else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "finderRms",
    )

    val infinite = rememberInfiniteTransition(label = "finderPulse")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "finderPhase",
    )
    val outerScale = if (listening) 1.0f + 0.14f * ((sin(pulsePhase) + 1f) * 0.5f) + smoothRms * 0.28f else 0.96f
    val middleScale = if (listening) 1.0f + 0.08f * ((sin(pulsePhase + 1.1f) + 1f) * 0.5f) + smoothRms * 0.18f else 0.98f

    val bgBrush = remember(accent) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF0A0A0D),
                Color(0xFF0D0D12),
                accent.copy(alpha = 0.16f),
                Color(0xFF08080A),
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top bar: Close button (left) + Voice / Song segmented pill (center)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    .pressable(onClick = {
                        haptics.play(FluidHapticEvent.Tap)
                        stopListening()
                        onDismiss()
                    }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    PhosphorIcons.Regular.X,
                    contentDescription = stringResource(R.string.close),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.11f), CircleShape)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FinderModePill(
                    label = stringResource(R.string.music_finder_voice),
                    selected = activeTab == MusicFinderTab.VOICE,
                    accent = accent,
                    onClick = {
                        if (activeTab != MusicFinderTab.VOICE) {
                            haptics.play(FluidHapticEvent.Tap)
                            activeTab = MusicFinderTab.VOICE
                            listenTrigger++
                        }
                    },
                )
                Spacer(Modifier.width(4.dp))
                FinderModePill(
                    label = stringResource(R.string.music_finder_song),
                    selected = activeTab == MusicFinderTab.SONG,
                    accent = accent,
                    onClick = {
                        if (activeTab != MusicFinderTab.SONG) {
                            haptics.play(FluidHapticEvent.Tap)
                            activeTab = MusicFinderTab.SONG
                            listenTrigger++
                        }
                    },
                )
            }
        }

        // Main prompt + live transcript
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(108.dp))

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "finderPrompt",
            ) { tab ->
                Text(
                    text = stringResource(
                        if (tab == MusicFinderTab.SONG) R.string.music_finder_song_prompt
                        else R.string.music_finder_speak_prompt,
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = when {
                    transcript.isNotEmpty() -> transcript
                    statusText != null -> statusText!!
                    activeTab == MusicFinderTab.SONG -> stringResource(R.string.music_finder_song_hint)
                    else -> ""
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = if (transcript.isNotEmpty()) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(52.dp),
            )

            Spacer(Modifier.weight(1f))

            // Centerpiece pulsing halo + circular waveform/mic button
            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .scale(outerScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    accent.copy(alpha = if (listening) 0.28f else 0.12f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(middleScale)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (listening) 0.22f else 0.10f))
                        .border(1.dp, accent.copy(alpha = if (listening) 0.42f else 0.20f), CircleShape),
                )
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accent,
                                    accent.copy(alpha = 0.78f),
                                ),
                            ),
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .pressable(onClick = {
                            haptics.play(FluidHapticEvent.Tap)
                            if (listening) stopListening() else startListening()
                        }),
                    contentAlignment = Alignment.Center,
                ) {
                    if (listening) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val heights = remember { listOf(0.55f, 0.95f, 1.0f, 0.85f, 0.50f) }
                            heights.forEachIndexed { index, baseWeight ->
                                val wave = (sin(pulsePhase + index * 0.9f) + 1f) * 0.5f
                                val targetDp = (10f + (16f * wave + 18f * smoothRms) * baseWeight).dp
                                val barHeight by animateDpAsState(
                                    targetValue = targetDp,
                                    animationSpec = tween(90),
                                    label = "bar$index",
                                )
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(barHeight)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                )
                            }
                        }
                    } else {
                        Icon(
                            imageVector = if (activeTab == MusicFinderTab.SONG) {
                                PhosphorIcons.Bold.Waveform
                            } else {
                                MusicFinderMicIcon
                            },
                            contentDescription = stringResource(R.string.music_finder_open),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(34.dp))

            if (activeTab == MusicFinderTab.SONG && googleHumIntent != null) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                        .pressable(onClick = {
                            haptics.play(FluidHapticEvent.Confirm)
                            stopListening()
                            runCatching { context.startActivity(googleHumIntent) }
                        })
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        PhosphorIcons.Bold.Waveform,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.music_finder_google_hum),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                    )
                }
            } else if (activeTab == MusicFinderTab.SONG) {
                Text(
                    text = stringResource(R.string.music_finder_song_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(52.dp))
        }
    }
}

@Composable
private fun FinderModePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.90f) else Color.Transparent)
            .pressable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
        )
    }
}
