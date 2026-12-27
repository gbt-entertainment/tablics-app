package com.example.data.classroom

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Compact marker payloads stored inside FirestoreClassMessage.text so voice notes
 * and photos stay 100% compatible with the existing class message sync schema.
 */
sealed class ChatMessagePayload {
    data class Text(val text: String) : ChatMessagePayload()
    data class Voice(
        val objectId: String,
        val durationSec: Int,
        val bars: List<Int>
    ) : ChatMessagePayload()
    data class Image(
        val objectId: String,
        val caption: String
    ) : ChatMessagePayload()
}

object ChatMediaParser {
    private val VOICE_REGEX = Regex("""^\[\[VOICE:([^:\]]+):(\d+):([0-9,]+)\]\]$""")
    private val IMG_REGEX = Regex("""^\[\[IMG:([^\]\n]+)\]\](?:\n(.*))?$""", setOf(RegexOption.DOT_MATCHES_ALL))
    private const val DEFAULT_BAR_COUNT = 28

    fun encodeVoice(objectId: String, durationSec: Int, bars: List<Int>): String {
        val safeBars = normalizeBars(bars, DEFAULT_BAR_COUNT)
        return "[[VOICE:$objectId:${durationSec.coerceIn(1, 300)}:${safeBars.joinToString(",")}]]"
    }

    fun encodeImage(objectId: String, caption: String): String {
        val cleanCap = caption.trim().take(1500)
        return if (cleanCap.isNotEmpty()) "[[IMG:$objectId]]\n$cleanCap" else "[[IMG:$objectId]]"
    }

    fun parse(rawText: String): ChatMessagePayload {
        val trimmed = rawText.trim()
        VOICE_REGEX.matchEntire(trimmed)?.let { m ->
            val objId = m.groupValues[1]
            val dur = m.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
            val bars = m.groupValues[3].split(",").mapNotNull { it.toIntOrNull()?.coerceIn(10, 100) }
            return ChatMessagePayload.Voice(
                objectId = objId,
                durationSec = dur,
                bars = normalizeBars(bars, DEFAULT_BAR_COUNT)
            )
        }
        IMG_REGEX.matchEntire(trimmed)?.let { m ->
            return ChatMessagePayload.Image(
                objectId = m.groupValues[1].trim(),
                caption = m.groupValues[2].trim()
            )
        }
        return ChatMessagePayload.Text(rawText)
    }

    fun previewText(rawText: String): String = when (val p = parse(rawText)) {
        is ChatMessagePayload.Voice -> "🎤 ${formatDuration(p.durationSec)}"
        is ChatMessagePayload.Image -> if (p.caption.isNotBlank()) "🖼 ${p.caption}" else "🖼 Photo"
        is ChatMessagePayload.Text -> p.text
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        return "${safe / 60}:${"%02d".format(safe % 60)}"
    }

    fun normalizeBars(samples: List<Int>, targetCount: Int = DEFAULT_BAR_COUNT): List<Int> {
        if (samples.isEmpty()) {
            return List(targetCount) { i -> 22 + ((i * 37) % 58) }
        }
        if (samples.size == targetCount) return samples.map { it.coerceIn(12, 100) }
        return List(targetCount) { i ->
            val start = (i * samples.size) / targetCount
            val end = (((i + 1) * samples.size) / targetCount).coerceAtLeast(start + 1).coerceAtMost(samples.size)
            val slice = samples.subList(start.coerceAtMost(samples.lastIndex), end)
            (slice.maxOrNull() ?: 25).coerceIn(12, 100)
        }
    }
}

class ClassVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L
    private val amplitudeSamples = mutableListOf<Int>()

    var isRecording: Boolean = false
        private set

    fun start(): Boolean {
        stopAndDiscard()
        return try {
            val dir = File(context.cacheDir, "voice_cache").apply { mkdirs() }
            val file = File(dir, "rec_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioChannels(1)
                setAudioEncodingBitRate(18000)
                setMaxDuration(60_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = r
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            amplitudeSamples.clear()
            isRecording = true
            true
        } catch (_: Exception) {
            stopAndDiscard()
            false
        }
    }

    fun sampleAmplitude() {
        val r = recorder ?: return
        if (!isRecording) return
        try {
            val amp = r.maxAmplitude
            val normalized = ((amp / 16000f) * 100f).roundToInt().coerceIn(12, 100)
            amplitudeSamples.add(normalized)
        } catch (_: Exception) {
        }
    }

    data class RecordingResult(
        val file: File,
        val base64: String,
        val durationSec: Int,
        val bars: List<Int>
    )

    fun stopAndBuildResult(): RecordingResult? {
        val file = outputFile ?: return null
        val r = recorder ?: return null
        val durationSec = (((System.currentTimeMillis() - startTimeMs) / 1000.0).roundToInt()).coerceAtLeast(1)
        val bars = ChatMediaParser.normalizeBars(amplitudeSamples.toList())
        recorder = null
        outputFile = null
        isRecording = false
        return try {
            r.stop()
            r.release()
            if (!file.exists() || file.length() < 128L) {
                file.delete()
                null
            } else {
                val b64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                if (b64.length > 350_000) {
                    file.delete()
                    null
                } else {
                    RecordingResult(file, b64, durationSec, bars)
                }
            }
        } catch (_: Exception) {
            try { r.release() } catch (_: Exception) {}
            file.delete()
            null
        }
    }

    fun stopAndDiscard() {
        val r = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        isRecording = false
        amplitudeSamples.clear()
        if (r != null) {
            try { r.stop() } catch (_: Exception) {}
            try { r.release() } catch (_: Exception) {}
        }
        file?.delete()
    }
}

object ClassVoiceStorage {
    private const val REST_BASE_URL = "https://api.restful-api.dev/objects"
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun cacheAudioLocally(context: Context, objectId: String, bytes: ByteArray): File? {
        return try {
            val cleanKey = objectId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            val dir = File(context.cacheDir, "voice_cache").apply { mkdirs() }
            val target = File(dir, "$cleanKey.m4a")
            target.writeBytes(bytes)
            target
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadAudioFile(context: Context, objectId: String): File? = withContext(Dispatchers.IO) {
        val cleanKey = objectId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        if (cleanKey.isBlank()) return@withContext null
        val diskFile = File(File(context.cacheDir, "voice_cache"), "$cleanKey.m4a")
        if (diskFile.exists() && diskFile.length() > 128L) return@withContext diskFile

        try {
            val req = Request.Builder().url("$REST_BASE_URL/$objectId").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONObject("data") ?: return@withContext null
                val b64 = data.optString("audioBase64", "")
                if (b64.isBlank()) return@withContext null
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                diskFile.parentFile?.mkdirs()
                diskFile.writeBytes(bytes)
                diskFile
            }
        } catch (_: Exception) {
            null
        }
    }
}

class ClassVoicePlayer {
    private var mediaPlayer: MediaPlayer? = null
    var activeObjectId: String? = null
        private set
    var isPlaying: Boolean = false
        private set

    fun play(
        objectId: String,
        file: File,
        speed: Float,
        seekFraction: Float = 0f,
        onCompletion: () -> Unit
    ): Boolean {
        return try {
            if (activeObjectId == objectId && mediaPlayer != null) {
                val mp = mediaPlayer!!
                if (seekFraction > 0f && mp.duration > 0) {
                    mp.seekTo((mp.duration * seekFraction.coerceIn(0f, 0.99f)).toInt())
                }
                applySpeed(mp, speed)
                mp.start()
                isPlaying = true
                return true
            }
            stop()
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                if (seekFraction > 0f && duration > 0) {
                    seekTo((duration * seekFraction.coerceIn(0f, 0.99f)).toInt())
                }
                applySpeed(this, speed)
                setOnCompletionListener { completed ->
                    this@ClassVoicePlayer.isPlaying = false
                    this@ClassVoicePlayer.activeObjectId = null
                    onCompletion()
                    try { completed.release() } catch (_: Exception) {}
                    if (this@ClassVoicePlayer.mediaPlayer === completed) {
                        this@ClassVoicePlayer.mediaPlayer = null
                    }
                }
                start()
            }
            mediaPlayer = mp
            activeObjectId = objectId
            isPlaying = true
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    fun pause() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.pause()
            }
        } catch (_: Exception) {
        }
        isPlaying = false
    }

    fun setSpeed(speed: Float) {
        mediaPlayer?.let { applySpeed(it, speed) }
    }

    fun seekToFraction(fraction: Float) {
        try {
            val mp = mediaPlayer ?: return
            if (mp.duration > 0) {
                mp.seekTo((mp.duration * fraction.coerceIn(0f, 0.99f)).toInt())
            }
        } catch (_: Exception) {
        }
    }

    fun progressFraction(): Float {
        return try {
            val mp = mediaPlayer ?: return 0f
            if (mp.duration <= 0) 0f else (mp.currentPosition.toFloat() / mp.duration.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    fun positionSec(): Int {
        return try {
            val mp = mediaPlayer ?: return 0
            (mp.currentPosition / 1000).coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        try {
            val params = mp.playbackParams
            params.speed = speed.coerceIn(0.5f, 2.5f)
            mp.playbackParams = params
        } catch (_: Exception) {
        }
    }

    fun stop() {
        val mp = mediaPlayer
        mediaPlayer = null
        activeObjectId = null
        isPlaying = false
        if (mp != null) {
            try { mp.stop() } catch (_: Exception) {}
            try { mp.release() } catch (_: Exception) {}
        }
    }
}
