package dev.lelonio.square.backend.lyrics

import dev.lelonio.square.data.LyricLine
import dev.lelonio.square.data.LyricWord
import dev.lelonio.square.data.Lyrics
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * KaraLyr (`https://karalyr.com`) — open, no-key karaoke lyrics API that is
 * LRCLIB-compatible (`/api/get`) and attaches a structured `karalyr.payload`
 * containing integer-ms word (and optional sub-word syllable) timing.
 *
 * Inspired by `darshanseenivasakumar/theaestheticslyrics` PR #1 (`karalyr.ts`).
 */
object KaraLyr {

    private const val BASE_URL = "https://karalyr.com/api/get"
    private const val MAX_DURATION_GAP_SEC = 4.0

    private val http = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun lyrics(title: String, artist: String, durationMs: Long): Lyrics? =
        withContext(Dispatchers.IO) {
            val cleaned = title.songTitle().trim()
            val primary = artist.primaryArtist().trim()
            if (cleaned.isEmpty() || isPlaceholderArtist(primary)) return@withContext null

            val queries = buildList {
                add(Triple(cleaned, artist.trim(), durationMs))
                if (primary.isNotEmpty() && !primary.equals(artist.trim(), ignoreCase = true)) {
                    add(Triple(cleaned, primary, durationMs))
                }
                if (cleaned != title.trim() && title.trim().isNotEmpty()) {
                    add(Triple(title.trim(), primary.ifEmpty { artist.trim() }, durationMs))
                }
            }.distinct()

            for ((t, a, d) in queries) {
                val body = fetchGet(t, a, d) ?: continue
                parseResponse(body, d)?.let { return@withContext it }
            }
            null
        }

    private fun isPlaceholderArtist(artist: String): Boolean =
        artist.isEmpty() || Regex("^(?:unknown(?: artist)?|no artist|various artists)$", RegexOption.IGNORE_CASE).matches(artist)

    private fun fetchGet(title: String, artist: String, durationMs: Long): String? {
        val url = buildString {
            append(BASE_URL)
            append("?track_name=").append(enc(title))
            append("&artist_name=").append(enc(artist))
            if (durationMs > 0L) {
                append("&duration=").append(Math.round(durationMs / 1000.0))
            }
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "HexaGun (https://github.com/lullakhau/HexaGun)")
            .header("X-Karalyr-Client", "HexaGun")
            .build()
        return runCatching {
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    internal fun parseResponse(body: String, requestedDurationMs: Long): Lyrics? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (root.optBoolean("instrumental", false)) return null

        val apiDur = root.optDouble("duration", 0.0)
        if (requestedDurationMs > 0L && apiDur > 0.0) {
            if (abs(apiDur - requestedDurationMs / 1000.0) > MAX_DURATION_GAP_SEC) return null
        }

        // Prefer structured integer-ms `karalyr.payload` with true word/syllable sync.
        val karalyrObj = root.optJSONObject("karalyr")
        val payload = karalyrObj?.optJSONObject("payload")
        if (payload != null) {
            parsePayload(payload, requestedDurationMs)?.let { return it }
        }

        // Fallback to Enhanced LRC in `syncedLyrics` if payload was absent.
        if (!root.isNull("syncedLyrics")) {
            val lrc = root.optString("syncedLyrics").takeIf { it.isNotBlank() }
            if (lrc != null) {
                LyricifyParser.parseAutoToLyrics(lrc)?.let { return it }
            }
        }
        return null
    }

    private fun parsePayload(payload: JSONObject, requestedDurationMs: Long): Lyrics? {
        val rawLines = payload.optJSONArray("lines") ?: return null
        if (rawLines.length() == 0) return null
        val maxStartMs = if (requestedDurationMs > 0L) requestedDurationMs + 1_500L else Long.MAX_VALUE
        var hasSyllables = false

        val lines = ArrayList<LyricLine>(rawLines.length())
        for (i in 0 until rawLines.length()) {
            val obj = rawLines.optJSONObject(i) ?: continue
            val startMs = obj.optLong("start_ms", -1L)
            if (startMs < 0L || startMs > maxStartMs) continue
            val endMs = obj.optLong("end_ms", startMs + 3_000L).coerceAtLeast(startMs + 80L)
            val text = obj.optString("text", "").trim()
            if (text.isEmpty()) continue
            val singer = if (obj.isNull("singer")) null else obj.optString("singer", "")
            val opposite = singer.equals("P2", ignoreCase = true)

            val rawWords = obj.optJSONArray("words")
            val words = ArrayList<LyricWord>()
            var lineHasSyllables = false
            if (rawWords != null && rawWords.length() > 0) {
                for (w in 0 until rawWords.length()) {
                    val wObj = rawWords.optJSONObject(w) ?: continue
                    val wText = wObj.optString("text", "")
                    val wStart = wObj.optLong("start_ms", -1L)
                    val wEnd = wObj.optLong("end_ms", wStart + 120L)
                    if (wText.isEmpty() || wStart < 0L) continue

                    val rawSyllables = wObj.optJSONArray("syllables")
                    if (rawSyllables != null && rawSyllables.length() > 1) {
                        var added = 0
                        for (s in 0 until rawSyllables.length()) {
                            val sObj = rawSyllables.optJSONObject(s) ?: continue
                            val sText = sObj.optString("text", "")
                            val sStart = sObj.optLong("start_ms", -1L)
                            val sEnd = sObj.optLong("end_ms", sStart + 80L)
                            if (sText.isEmpty() || sStart < 0L) continue
                            val isLastInWord = s == rawSyllables.length() - 1
                            val sep = if (isLastInWord && w < rawWords.length() - 1 && !sText.endsWith(" ")) " " else ""
                            words.add(LyricWord(sStart, sEnd.coerceAtLeast(sStart + 20L), sText + sep))
                            added++
                        }
                        if (added > 0) {
                            lineHasSyllables = true
                            hasSyllables = true
                            continue
                        }
                    }

                    val sep = if (w < rawWords.length() - 1 && !wText.endsWith(" ")) " " else ""
                    words.add(LyricWord(wStart, wEnd.coerceAtLeast(wStart + 20L), wText + sep))
                }
            }

            // Flatten tiny overlapping word timestamps so animations never jump backward.
            for (k in 0 until words.lastIndex) {
                val cur = words[k]
                val next = words[k + 1]
                if (next.startMs < cur.startMs) {
                    words[k + 1] = next.copy(startMs = cur.startMs, endMs = maxOf(cur.startMs + 20L, next.endMs))
                } else if (cur.endMs > next.startMs && next.startMs > cur.startMs) {
                    words[k] = cur.copy(endMs = next.startMs)
                }
            }

            lines.add(
                LyricLine(
                    startTimeMs = startMs,
                    text = text,
                    words = words,
                    endTimeMs = endMs,
                    isEstimatedWords = false,
                    isSyllablePrecise = lineHasSyllables,
                    isOppositeAligned = opposite,
                ),
            )
        }

        if (lines.isEmpty() || (!hasSyllables && lines.none { it.words.isNotEmpty() })) return null
        return Lyrics(
            lines = lines.sortedBy { it.startTimeMs ?: 0L },
            synced = true,
        )
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
