package com.noesis.app.feature.focus

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class AmbientSoundPreset(
    val id: String,
    val labelRu: String,
    val labelEn: String,
    val url: String? = null
)

/**
 * Ambient focus soundscapes.
 *
 * Real field recordings (Mixkit free license, https://mixkit.co/license/#sfxFree) are downloaded once on first use,
 * cached in app storage and then play fully offline as seamless loops through [MediaPlayer].
 * If a download is impossible (no network), the engine falls back to the built-in procedural synthesizer
 * so the user always hears something. White noise is generated procedurally (no file needed).
 */
object AmbientSoundEngine {

    private const val BASE = "https://assets.mixkit.co/active_storage/sfx"

    val presets = listOf(
        AmbientSoundPreset("off", "Выкл", "Off"),
        AmbientSoundPreset("rain", "Дождь", "Rain", "$BASE/2394/2394-preview.mp3"),
        AmbientSoundPreset("storm", "Гроза", "Thunderstorm", "$BASE/2390/2390-preview.mp3"),
        AmbientSoundPreset("ocean", "Море", "Ocean waves", "$BASE/1196/1196-preview.mp3"),
        AmbientSoundPreset("birds", "Лес и птицы", "Forest birds", "$BASE/1239/1239-preview.mp3"),
        AmbientSoundPreset("river", "Ручей", "Stream", "$BASE/3126/3126-preview.mp3"),
        AmbientSoundPreset("waterfall", "Водопад", "Waterfall", "$BASE/2517/2517-preview.mp3"),
        AmbientSoundPreset("fire", "Костёр", "Campfire", "$BASE/1330/1330-preview.mp3"),
        AmbientSoundPreset("nature", "Ночь", "Summer night", "$BASE/1789/1789-preview.mp3"),
        AmbientSoundPreset("clock", "Часы", "Clock", "$BASE/1060/1060-preview.mp3"),
        AmbientSoundPreset("white_noise", "Белый шум", "White noise")
    )

    private const val SAMPLE_RATE = 22050
    private val running = AtomicBoolean(false)
    @Volatile
    private var currentSoundId: String = "off"
    @Volatile
    private var volume: Float = 0.55f
    private var workerThread: Thread? = null

    @Volatile
    private var appContext: Context? = null
    private var player: MediaPlayer? = null
    @Volatile
    private var generation = 0

    private val _loadingId = MutableStateFlow<String?>(null)
    /** Id of the preset currently being downloaded (null when idle). */
    val loadingId: StateFlow<String?> = _loadingId.asStateFlow()

    private val _failedId = MutableStateFlow<String?>(null)
    /** Id of the preset whose download failed (procedural fallback is playing). */
    val failedId: StateFlow<String?> = _failedId.asStateFlow()

    fun attach(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    fun presetLabel(id: String, isRu: Boolean): String {
        val item = presets.firstOrNull { it.id == id } ?: presets.first()
        return if (isRu) item.labelRu else item.labelEn
    }

    fun presetShortLabel(id: String, isRu: Boolean): String = when (id) {
        "rain" -> if (isRu) "Дождь" else "Rain"
        "storm" -> if (isRu) "Гроза" else "Storm"
        "ocean" -> if (isRu) "Море" else "Ocean"
        "birds" -> if (isRu) "Птицы" else "Birds"
        "river" -> if (isRu) "Ручей" else "Stream"
        "waterfall" -> if (isRu) "Водопад" else "Falls"
        "fire" -> if (isRu) "Костёр" else "Fire"
        "nature" -> if (isRu) "Ночь" else "Night"
        "clock" -> if (isRu) "Часы" else "Clock"
        "white_noise" -> if (isRu) "Шум" else "Noise"
        else -> if (isRu) "Звуки" else "Sound"
    }

    private fun cacheFile(id: String): File? {
        val ctx = appContext ?: return null
        val dir = File(ctx.filesDir, "ambient").apply { mkdirs() }
        return File(dir, "$id.mp3")
    }

    fun isCached(id: String): Boolean {
        val f = cacheFile(id) ?: return false
        return f.exists() && f.length() > 20_000L
    }

    @Synchronized
    fun start(soundId: String, initialVolume: Float) {
        volume = initialVolume.coerceIn(0f, 1f)
        if (soundId == "off" || soundId.isBlank()) {
            stop()
            return
        }
        if (currentSoundId == soundId && (running.get() || player != null || _loadingId.value == soundId)) {
            player?.let { runCatching { it.setVolume(volume, volume) } }
            return
        }
        stop()
        currentSoundId = soundId
        val myGen = ++generation
        val preset = presets.firstOrNull { it.id == soundId }
        val url = preset?.url
        if (url == null) {
            startProcedural(soundId)
            return
        }
        if (isCached(soundId)) {
            if (!startFilePlayer(soundId)) startProcedural(soundId)
            return
        }
        // Not cached yet: download once, then play (procedural fallback if it fails)
        _loadingId.value = soundId
        _failedId.value = null
        Thread({
            val ok = runCatching { download(url, cacheFile(soundId)) }.getOrDefault(false)
            synchronized(this) {
                if (_loadingId.value == soundId) _loadingId.value = null
                if (generation != myGen || currentSoundId != soundId) return@Thread
                if (ok && startFilePlayer(soundId)) {
                    _failedId.value = null
                } else {
                    _failedId.value = soundId
                    startProcedural(soundId)
                }
            }
        }, "NoesisAmbientDownload").apply { isDaemon = true }.start()
    }

    private fun download(url: String, target: File?): Boolean {
        if (target == null) return false
        val part = File(target.parentFile, target.name + ".part")
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "NoesisApp/1.0")
            }
            if (conn.responseCode !in 200..299) return false
            conn.inputStream.use { input ->
                part.outputStream().use { out -> input.copyTo(out) }
            }
            if (part.length() < 20_000L) {
                part.delete()
                return false
            }
            if (target.exists()) target.delete()
            return part.renameTo(target)
        } catch (_: Throwable) {
            runCatching { part.delete() }
            return false
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun startFilePlayer(soundId: String): Boolean {
        val file = cacheFile(soundId) ?: return false
        return runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = true
                setVolume(volume, volume)
                setOnPreparedListener { it.start() }
                setOnErrorListener { _, _, _ ->
                    runCatching { file.delete() }
                    false
                }
                prepareAsync()
            }
            player = mp
            true
        }.getOrDefault(false)
    }

    private fun startProcedural(soundId: String) {
        running.set(true)
        val t = Thread({
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) }
            streamLoop(soundId)
        }, "NoesisAmbientAudio").apply {
            isDaemon = true
        }
        workerThread = t
        t.start()
    }

    fun updateVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
        player?.let { runCatching { it.setVolume(volume, volume) } }
    }

    fun isPlaying(): Boolean = (running.get() || player != null) && currentSoundId != "off"

    @Synchronized
    fun stop() {
        generation++
        running.set(false)
        currentSoundId = "off"
        _loadingId.value = null
        workerThread?.interrupt()
        workerThread = null
        player?.let { mp ->
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        player = null
    }

    private fun streamLoop(soundId: String) {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        val chunkFrames = 1024
        val pcm = ShortArray(chunkFrames)
        val rng = Random(System.nanoTime())

        // Filter & synthesis state
        var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
        var lp1 = 0.0; var lp2 = 0.0
        var sampleIdx = 0L
        var ramp = 0.0

        // Birds state
        var birdCooldown = (SAMPLE_RATE * 0.7).toInt()
        var birdEnv = 0.0
        var birdFreq = 2600.0
        var birdFreqTarget = 3100.0
        var birdPhase = 0.0

        // Rain drops state
        var dropEnv = 0.0
        var dropPhase = 0.0
        var dropFreq = 1200.0

        // Clock tick state
        var clockSecondPhase = 0
        var clockTickEnv = 0.0
        var clockIsTock = false
        var clockTonePhase = 0.0

        try {
            track.play()
            while (running.get() && !Thread.currentThread().isInterrupted) {
                val targetVol = volume.toDouble()
                for (i in 0 until chunkFrames) {
                    if (ramp < 1.0) ramp = (ramp + 0.00018).coerceAtMost(1.0)
                    val white = rng.nextDouble(-1.0, 1.0)
                    // 3-pole approximate pink noise filter
                    b0 = 0.99765 * b0 + white * 0.0990460
                    b1 = 0.96300 * b1 + white * 0.2965164
                    b2 = 0.57000 * b2 + white * 1.0526913
                    val pink = (b0 + b1 + b2 + white * 0.1848) * 0.16

                    val sig: Double = when (soundId) {
                        "white_noise" -> {
                            lp1 = lp1 * 0.42 + white * 0.58
                            lp1 * 0.36
                        }
                        "ocean" -> {
                            val tSec = sampleIdx.toDouble() / SAMPLE_RATE
                            val wave = 0.5 - 0.5 * sin(2.0 * PI * 0.13 * tSec)
                            val crest = wave * wave
                            lp1 = lp1 * 0.94 + pink * 0.06
                            lp2 = lp2 * 0.65 + white * 0.35
                            lp1 * (0.45 + 0.75 * wave) + lp2 * crest * 0.16
                        }
                        "waterfall" -> {
                            lp1 = lp1 * 0.90 + pink * 0.10
                            lp2 = lp2 * 0.55 + white * 0.45
                            (lp1 * 0.75 + lp2 * 0.26)
                        }
                        "rain" -> {
                            if (rng.nextInt(1000) < 3 && dropEnv < 0.05) {
                                dropEnv = 0.35 + rng.nextDouble(0.45)
                                dropFreq = 900.0 + rng.nextDouble(1600.0)
                            }
                            dropEnv *= 0.988
                            dropPhase += 2.0 * PI * dropFreq / SAMPLE_RATE
                            val dropSig = sin(dropPhase) * dropEnv * 0.18
                            lp1 = lp1 * 0.78 + pink * 0.22
                            lp1 * 0.58 + dropSig
                        }
                        "birds" -> {
                            val tSec = sampleIdx.toDouble() / SAMPLE_RATE
                            val windLfo = 0.65 + 0.35 * sin(2.0 * PI * 0.09 * tSec)
                            lp1 = lp1 * 0.96 + pink * 0.04
                            if (birdCooldown > 0) {
                                birdCooldown--
                            } else if (birdEnv <= 0.002) {
                                birdEnv = 0.75 + rng.nextDouble(0.25)
                                birdFreq = 2100.0 + rng.nextDouble(1400.0)
                                birdFreqTarget = birdFreq + rng.nextDouble(-650.0, 950.0)
                                birdCooldown = (SAMPLE_RATE * (0.25 + rng.nextDouble(2.1))).toInt()
                            }
                            birdEnv *= 0.9968
                            val curF = birdFreq + (birdFreqTarget - birdFreq) * (1.0 - birdEnv)
                            val trill = 1.0 + 0.06 * sin(2.0 * PI * 28.0 * tSec)
                            birdPhase += 2.0 * PI * (curF * trill) / SAMPLE_RATE
                            val birdSig = sin(birdPhase) * birdEnv * 0.22
                            lp1 * 0.36 * windLfo + birdSig
                        }
                        "nature" -> {
                            val tSec = sampleIdx.toDouble() / SAMPLE_RATE
                            val breeze = 0.45 + 0.55 * (0.5 + 0.5 * sin(2.0 * PI * 0.07 * tSec))
                            lp1 = lp1 * (0.93 - 0.10 * breeze) + pink * (0.07 + 0.10 * breeze)
                            val cricket = sin(2.0 * PI * 4250.0 * tSec) *
                                ((0.5 + 0.5 * sin(2.0 * PI * 6.5 * tSec)) * 0.018)
                            lp1 * 0.65 + cricket
                        }
                        "clock" -> {
                            if (clockSecondPhase == 0) {
                                clockTickEnv = 1.0
                                clockIsTock = !clockIsTock
                                clockTonePhase = 0.0
                            }
                            clockSecondPhase = (clockSecondPhase + 1) % SAMPLE_RATE
                            val f = if (clockIsTock) 1650.0 else 2150.0
                            clockTonePhase += 2.0 * PI * f / SAMPLE_RATE
                            val tickSig = (sin(clockTonePhase) * 0.7 + white * 0.3) * clockTickEnv * 0.48
                            clockTickEnv *= 0.974
                            lp1 = lp1 * 0.97 + pink * 0.03
                            tickSig + lp1 * 0.08
                        }
                        else -> pink * 0.45
                    }

                    val out = (sig * ramp * targetVol * 29000.0).toInt().coerceIn(-32767, 32767)
                    pcm[i] = out.toShort()
                    sampleIdx++
                }
                track.write(pcm, 0, chunkFrames)
            }
        } catch (_: Throwable) {
            // Gracefully stop if audio device interrupted or unavailable
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }
}
