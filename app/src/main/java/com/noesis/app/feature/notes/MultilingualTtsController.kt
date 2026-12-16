package com.noesis.app.feature.notes

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

enum class TtsGranularity { PARAGRAPH, SENTENCE }

enum class TtsRepeatMode(val id: String, val labelRu: String, val labelEn: String) {
    OFF("off", "Выкл", "Off"),
    SENTENCE("sentence", "Предложение", "Sentence"),
    PARAGRAPH("paragraph", "Абзац", "Paragraph"),
    NOTE("note", "Вся заметка", "Note")
}

data class LangRun(
    val text: String,
    val langCode: String // "ru", "en", "fr", "es", "de", "it", "zh", "ja", "ko"
)

data class ReadableUnit(
    val index: Int,
    val rawText: String,
    val runs: List<LangRun>,
    val startChar: Int = 0,
    val endChar: Int = rawText.length
)

data class SelectableTtsEngine(
    val packageName: String,
    val label: String
)

data class SelectableTtsVoice(
    val name: String,
    val langCode: String,
    val displayLabelRu: String,
    val displayLabelEn: String,
    val isOffline: Boolean,
    val isNeuralRank: Boolean,
    val score: Int
)

data class TtsUiState(
    val ready: Boolean = false,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val activeUnitIndex: Int = -1,
    val activeStartChar: Int = -1,
    val activeEndChar: Int = -1,
    val activeLangCode: String = "",
    val totalUnits: Int = 0,
    val granularity: TtsGranularity = TtsGranularity.SENTENCE,
    val repeatMode: TtsRepeatMode = TtsRepeatMode.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val currentEnginePkg: String = "",
    val availableEngines: List<SelectableTtsEngine> = emptyList(),
    val voicesByLang: Map<String, List<SelectableTtsVoice>> = emptyMap(),
    val activeVoiceByLang: Map<String, String> = emptyMap()
)

/**
 * Pure Kotlin Script & Multilingual Tokenizer (zero APK size bloat, zero cloud calls):
 * Splits mixed bilingual text such as `"supplements - полезные пищевые добавки витамины"`
 * into language-pure micro-runs `[EN("supplements"), RU("полезные пищевые добавки витамины")]`
 * so on-device neural voices switch cleanly mid-sentence with ZERO foreign accent!
 */
object MultilingualSegmenter {

    val supportedLanguages: List<Pair<String, String>> = listOf(
        "ru" to "Русский",
        "en" to "English",
        "fr" to "Français",
        "es" to "Español",
        "de" to "Deutsch",
        "it" to "Italiano",
        "zh" to "中文",
        "ja" to "日本語",
        "ko" to "한국어"
    )

    fun localeForLang(code: String): Locale = when (code.lowercase()) {
        "ru" -> Locale("ru", "RU")
        "en" -> Locale.US
        "fr" -> Locale.FRANCE
        "es" -> Locale("es", "ES")
        "de" -> Locale.GERMANY
        "it" -> Locale.ITALY
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "ja" -> Locale.JAPANESE
        "ko" -> Locale.KOREAN
        else -> Locale.US
    }

    fun splitIntoUnits(
        plainText: String,
        granularity: TtsGranularity,
        primaryLatinLang: String = "en"
    ): List<ReadableUnit> {
        if (plainText.isBlank()) return emptyList()
        val spans = mutableListOf<Triple<Int, Int, String>>()
        val pattern = when (granularity) {
            TtsGranularity.PARAGRAPH -> Regex("[^\\r\\n]+")
            TtsGranularity.SENTENCE -> Regex("[^\\r\\n.!?…]+(?:[.!?…]+|$)")
        }
        for (match in pattern.findAll(plainText)) {
            val raw = match.value
            val leadTrim = raw.indexOfFirst { !it.isWhitespace() }
            if (leadTrim < 0) continue
            val trailTrim = raw.indexOfLast { !it.isWhitespace() }
            val start = match.range.first + leadTrim
            val end = match.range.first + trailTrim + 1
            val piece = plainText.substring(start, end)
            if (piece.isNotBlank()) {
                spans.add(Triple(start, end, piece))
            }
        }

        val out = mutableListOf<ReadableUnit>()
        for ((start, end, piece) in spans) {
            val runs = segmentMixedLine(piece, primaryLatinLang)
            if (runs.isNotEmpty()) {
                out.add(ReadableUnit(out.size, piece, runs, start, end))
            }
        }
        return out
    }

    fun segmentMixedLine(line: String, primaryLatinLang: String = "en"): List<LangRun> {
        val cleaned = line.replace("☐", "").replace("☑", "").replace("•", "").trim()
        if (cleaned.isEmpty()) return emptyList()

        val hasKanaInLine = cleaned.any { ch -> ch in '\u3040'..'\u30FF' }
        val runs = mutableListOf<LangRun>()
        val buf = StringBuilder()
        var currentLang: String? = null

        fun flush() {
            val txt = buf.toString().trim().trim('-', '—', '–', ':', ';', '|', '/')
            if (txt.any { it.isLetterOrDigit() }) {
                val lang = currentLang ?: primaryLatinLang
                val prev = runs.lastOrNull()
                if (prev != null && prev.langCode == lang) {
                    runs[runs.lastIndex] = prev.copy(text = "${prev.text} $txt")
                } else {
                    runs.add(LangRun(txt, lang))
                }
            }
            buf.clear()
        }

        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        for (tok in tokens) {
            val tokenLang = detectTokenLanguage(tok, primaryLatinLang, hasKanaInLine)
            if (tokenLang == null) {
                if (tok == "-" || tok == "—" || tok == "–" || tok == "|") {
                    flush()
                } else {
                    if (buf.isNotEmpty()) buf.append(' ')
                    buf.append(tok)
                }
            } else {
                if (currentLang != null && currentLang != tokenLang && buf.isNotEmpty()) {
                    flush()
                }
                currentLang = tokenLang
                if (buf.isNotEmpty()) buf.append(' ')
                buf.append(tok)
            }
        }
        flush()
        return runs
    }

    private fun detectTokenLanguage(
        token: String,
        primaryLatinLang: String,
        hasKanaInLine: Boolean
    ): String? {
        var cyr = 0
        var lat = 0
        var kana = 0
        var cjk = 0
        var hangul = 0

        for (ch in token) {
            when {
                ch in '\u0400'..'\u04FF' -> cyr++
                ch in '\u3040'..'\u30FF' -> kana++
                ch in '\uAC00'..'\uD7AF' -> hangul++
                ch in '\u4E00'..'\u9FFF' -> cjk++
                ch in 'A'..'Z' || ch in 'a'..'z' || ch in '\u00C0'..'\u024F' -> lat++
            }
        }

        val maxScript = maxOf(cyr, lat, kana, cjk, hangul)
        if (maxScript == 0) return null
        return when {
            cyr == maxScript -> "ru"
            kana == maxScript -> "ja"
            hangul == maxScript -> "ko"
            cjk == maxScript -> if (hasKanaInLine) "ja" else "zh"
            else -> detectLatinSubLanguage(token, primaryLatinLang)
        }
    }

    private fun detectLatinSubLanguage(token: String, defaultLatin: String): String {
        val low = token.lowercase()
        return when {
            low.any { it == 'ß' || it == 'ä' || it == 'ö' || it == 'ü' } -> "de"
            low.any { it == 'ñ' || it == '¿' || it == '¡' } -> "es"
            low.any { it == 'ç' || it == 'œ' || it == 'ê' || it == 'è' || it == 'ù' } -> "fr"
            else -> defaultLatin.lowercase().ifBlank { "en" }
        }
    }
}

/**
 * Selectable Neural Multilingual On-Device TTS Engine:
 * - Zero cloud calls, zero extra APK weight (uses phone's hardware-accelerated voices & engines)
 * - Smart ranking prefers Neural / WaveNet / `-x-` / High-Quality Offline voices over robotic legacy stubs
 * - Supports user-chosen TTS Engine (Google / Samsung / RHVoice / SherpaTTS), user-selected voice per language,
 *   pitch & per-language rate, 1-tap live voice sample preview, repeat loops, and night sleep timer.
 */
class MultilingualTtsController(
    context: Context,
    initialEnginePkg: String = ""
) {

    private val appCtx = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private val autoVoiceCache = mutableMapOf<String, Voice?>()

    private val _state = MutableStateFlow(TtsUiState(currentEnginePkg = initialEnginePkg))
    val state: StateFlow<TtsUiState> = _state

    private var units: List<ReadableUnit> = emptyList()
    private var langRates: Map<String, Float> = emptyMap()
    private var preferredVoices: Map<String, String> = emptyMap()
    private var ttsPitch: Float = 1.0f

    private var curUnitIdx: Int = 0
    private var curRunIdx: Int = 0
    private var curUnitRepeatCount: Int = 0
    private var isPreviewUtterance: Boolean = false
    private var sleepEndEpochMs: Long = 0L

    private val sleepTickRunnable = object : Runnable {
        override fun run() {
            if (sleepEndEpochMs <= 0L) return
            val remSec = ((sleepEndEpochMs - System.currentTimeMillis()) / 1000L).toInt()
            if (remSec <= 0) {
                sleepEndEpochMs = 0L
                stop()
            } else {
                _state.value = _state.value.copy(sleepTimerRemainingSec = remSec)
                mainHandler.postDelayed(this, 1000L)
            }
        }
    }

    init {
        initEngine(initialEnginePkg)
    }

    private fun initEngine(requestedPkg: String) {
        val prev = tts
        tts = null
        runCatching { prev?.stop(); prev?.shutdown() }
        autoVoiceCache.clear()
        _state.value = _state.value.copy(ready = false, isPlaying = false)

        val listener = TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@OnInitListener
                runCatching {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId?.startsWith("noesis_preview_") == true || isPreviewUtterance) {
                                isPreviewUtterance = false
                            } else {
                                onCurrentRunFinished()
                            }
                        }
                    }

                    @Deprecated("Deprecated in API 21")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId?.startsWith("noesis_preview_") == true || isPreviewUtterance) {
                                isPreviewUtterance = false
                            } else {
                                onCurrentRunFinished()
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post {
                            if (utteranceId?.startsWith("noesis_preview_") == true || isPreviewUtterance) {
                                isPreviewUtterance = false
                            } else {
                                onCurrentRunFinished()
                            }
                        }
                    }
                })

                val enginesList = runCatching {
                    engine.engines.map { info ->
                        SelectableTtsEngine(
                            packageName = info.name.orEmpty(),
                            label = info.label?.toString()?.ifBlank { info.name } ?: info.name.orEmpty()
                        )
                    }.filter { it.packageName.isNotBlank() }
                }.getOrDefault(emptyList())

                val activePkg = requestedPkg.ifBlank { runCatching { engine.defaultEngine }.getOrNull().orEmpty() }
                val catalog = buildVoiceCatalog(engine)
                val resolvedActiveVoices = resolveActiveVoicesMap(catalog)

                _state.value = _state.value.copy(
                    ready = true,
                    currentEnginePkg = activePkg,
                    availableEngines = enginesList,
                    voicesByLang = catalog,
                    activeVoiceByLang = resolvedActiveVoices
                )
            }
        }

        tts = if (requestedPkg.isNotBlank()) {
            TextToSpeech(appCtx, listener, requestedPkg)
        } else {
            TextToSpeech(appCtx, listener)
        }
    }

    private fun buildVoiceCatalog(engine: TextToSpeech): Map<String, List<SelectableTtsVoice>> {
        val rawVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        if (rawVoices.isEmpty()) return emptyMap()

        val supportedCodes = MultilingualSegmenter.supportedLanguages.map { it.first }.toSet()
        val grouped = mutableMapOf<String, MutableList<Voice>>()

        for (v in rawVoices) {
            val lang = v.locale?.language?.lowercase().orEmpty()
            if (lang in supportedCodes) {
                grouped.getOrPut(lang) { mutableListOf() }.add(v)
            }
        }

        return grouped.mapValues { (lang, list) ->
            val sorted = list.sortedWith(
                compareByDescending<Voice> {
                    scoreVoiceNameAndFeatures(
                        voiceName = it.name,
                        quality = it.quality,
                        isOffline = !it.isNetworkConnectionRequired,
                        latency = it.latency
                    )
                }.thenBy { it.name }
            )
            sorted.mapIndexed { idx, v ->
                val isOffline = !v.isNetworkConnectionRequired
                val sc = scoreVoiceNameAndFeatures(v.name, v.quality, isOffline, v.latency)
                val isNeural = isLikelyNeuralVoice(v.name, v.quality)
                val suffix = shortVoiceCode(v.name, lang)
                val num = idx + 1
                val ruTag = buildString {
                    append("Голос $num")
                    if (isNeural) append(" · Нейро")
                    append(if (isOffline) " (Офлайн)" else " (Сеть)")
                    if (suffix.isNotEmpty()) append(" [$suffix]")
                }
                val enTag = buildString {
                    append("Voice $num")
                    if (isNeural) append(" · Neural")
                    append(if (isOffline) " (Offline)" else " (Net)")
                    if (suffix.isNotEmpty()) append(" [$suffix]")
                }
                SelectableTtsVoice(
                    name = v.name,
                    langCode = lang,
                    displayLabelRu = ruTag,
                    displayLabelEn = enTag,
                    isOffline = isOffline,
                    isNeuralRank = isNeural,
                    score = sc
                )
            }
        }
    }

    private fun resolveActiveVoicesMap(catalog: Map<String, List<SelectableTtsVoice>>): Map<String, String> {
        return catalog.mapValues { (lang, voices) ->
            val chosen = preferredVoices[lang]
            if (!chosen.isNullOrBlank() && voices.any { it.name == chosen }) {
                chosen
            } else {
                voices.firstOrNull()?.name.orEmpty()
            }
        }
    }

    fun switchEngine(enginePkg: String) {
        if (enginePkg == _state.value.currentEnginePkg && _state.value.ready) return
        stop()
        initEngine(enginePkg)
    }

    fun updateRates(rates: Map<String, Float>) {
        langRates = rates
    }

    fun updatePreferredVoices(voicesMap: Map<String, String>) {
        preferredVoices = voicesMap
        autoVoiceCache.clear()
        val resolved = resolveActiveVoicesMap(_state.value.voicesByLang)
        _state.value = _state.value.copy(activeVoiceByLang = resolved)
    }

    fun updatePitch(pitch: Float) {
        ttsPitch = pitch.coerceIn(0.5f, 1.8f)
    }

    fun setGranularity(g: TtsGranularity) {
        _state.value = _state.value.copy(granularity = g)
    }

    fun setRepeatMode(mode: TtsRepeatMode) {
        val nextGran = when (mode) {
            TtsRepeatMode.SENTENCE -> TtsGranularity.SENTENCE
            TtsRepeatMode.PARAGRAPH -> TtsGranularity.PARAGRAPH
            else -> _state.value.granularity
        }
        _state.value = _state.value.copy(repeatMode = mode, granularity = nextGran)
    }

    fun pause() {
        if (!_state.value.isPlaying) return
        isPreviewUtterance = false
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(isPlaying = false, isPaused = true)
    }

    fun resume() {
        if (!_state.value.isPaused || units.isEmpty()) return
        curRunIdx = 0
        _state.value = _state.value.copy(isPlaying = true, isPaused = false)
        speakCurrentRun()
    }

    fun setSleepTimerMinutes(minutes: Int) {
        mainHandler.removeCallbacks(sleepTickRunnable)
        if (minutes <= 0) {
            sleepEndEpochMs = 0L
            _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
        } else {
            sleepEndEpochMs = System.currentTimeMillis() + minutes * 60_000L
            _state.value = _state.value.copy(sleepTimerRemainingSec = minutes * 60)
            mainHandler.postDelayed(sleepTickRunnable, 1000L)
        }
    }

    fun previewVoice(langCode: String, voiceName: String, @Suppress("UNUSED_PARAMETER") isRussianUi: Boolean = true) {
        val engine = tts ?: return
        if (!_state.value.ready) return
        stop()

        val locale = MultilingualSegmenter.localeForLang(langCode)
        val matched = runCatching { engine.voices?.firstOrNull { it.name == voiceName } }.getOrNull()
        if (matched != null) {
            runCatching { engine.voice = matched }
        } else {
            runCatching { engine.language = locale }
        }

        val speed = (langRates[langCode.lowercase()] ?: 1.0f).coerceIn(0.5f, 2.2f)
        engine.setSpeechRate(speed)
        engine.setPitch(ttsPitch)

        val sample = samplePhraseForLang(langCode)
        isPreviewUtterance = true
        engine.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "noesis_preview_${System.nanoTime()}")
    }

    fun playText(
        plainText: String,
        primaryLatinLang: String = "en",
        startUnitIndex: Int = 0
    ) {
        isPreviewUtterance = false
        val built = MultilingualSegmenter.splitIntoUnits(plainText, _state.value.granularity, primaryLatinLang)
        units = built
        if (built.isEmpty()) {
            stop()
            return
        }
        curUnitIdx = startUnitIndex.coerceIn(0, built.lastIndex)
        curRunIdx = 0
        curUnitRepeatCount = 0
        val firstUnit = built[curUnitIdx]
        _state.value = _state.value.copy(
            isPlaying = true,
            isPaused = false,
            totalUnits = built.size,
            activeUnitIndex = curUnitIdx,
            activeStartChar = firstUnit.startChar,
            activeEndChar = firstUnit.endChar
        )
        speakCurrentRun()
    }

    fun jumpToCharOffset(plainText: String, charOffset: Int, primaryLatinLang: String = "en") {
        val built = MultilingualSegmenter.splitIntoUnits(plainText, _state.value.granularity, primaryLatinLang)
        if (built.isEmpty()) return
        val targetIdx = built.indexOfFirst { charOffset in it.startChar..it.endChar }
            .takeIf { it >= 0 }
            ?: built.indexOfLast { it.startChar <= charOffset }.coerceAtLeast(0)
        units = built
        jumpToUnit(targetIdx)
    }

    fun jumpToUnit(index: Int) {
        if (units.isEmpty()) return
        isPreviewUtterance = false
        curUnitIdx = index.coerceIn(0, units.lastIndex)
        curRunIdx = 0
        curUnitRepeatCount = 0
        val unit = units[curUnitIdx]
        _state.value = _state.value.copy(
            isPlaying = true,
            isPaused = false,
            totalUnits = units.size,
            activeUnitIndex = curUnitIdx,
            activeStartChar = unit.startChar,
            activeEndChar = unit.endChar
        )
        speakCurrentRun()
    }

    fun stepUnit(delta: Int) {
        if (units.isEmpty()) return
        jumpToUnit(curUnitIdx + delta)
    }

    fun stop() {
        isPreviewUtterance = false
        runCatching { tts?.stop() }
        mainHandler.removeCallbacks(sleepTickRunnable)
        sleepEndEpochMs = 0L
        _state.value = _state.value.copy(
            isPlaying = false,
            isPaused = false,
            activeUnitIndex = -1,
            activeStartChar = -1,
            activeEndChar = -1,
            activeLangCode = "",
            sleepTimerRemainingSec = 0
        )
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }

    private fun pickVoiceForLang(engine: TextToSpeech, langCode: String): Voice? {
        val locale = MultilingualSegmenter.localeForLang(langCode)
        val userChosenName = preferredVoices[langCode.lowercase()]
        if (!userChosenName.isNullOrBlank()) {
            val found = runCatching { engine.voices?.firstOrNull { it.name == userChosenName } }.getOrNull()
            if (found != null) return found
        }
        return autoVoiceCache.getOrPut(langCode.lowercase()) {
            runCatching {
                engine.voices
                    ?.filter { v -> v.locale?.language?.equals(locale.language, ignoreCase = true) == true }
                    ?.maxByOrNull { v ->
                        scoreVoiceNameAndFeatures(
                            voiceName = v.name,
                            quality = v.quality,
                            isOffline = !v.isNetworkConnectionRequired,
                            latency = v.latency
                        )
                    }
            }.getOrNull()
        }
    }

    private fun speakCurrentRun() {
        val engine = tts ?: return
        if (!_state.value.isPlaying || curUnitIdx !in units.indices) {
            stop()
            return
        }
        val unit = units[curUnitIdx]
        if (curRunIdx !in unit.runs.indices) {
            onCurrentRunFinished()
            return
        }
        val run = unit.runs[curRunIdx]
        val locale = MultilingualSegmenter.localeForLang(run.langCode)

        val chosenVoice = pickVoiceForLang(engine, run.langCode)
        if (chosenVoice != null) {
            runCatching { engine.voice = chosenVoice }
        } else {
            runCatching { engine.language = locale }
        }

        val speed = (langRates[run.langCode.lowercase()] ?: 1.0f).coerceIn(0.5f, 2.2f)
        engine.setSpeechRate(speed)
        engine.setPitch(ttsPitch)

        _state.value = _state.value.copy(
            activeUnitIndex = curUnitIdx,
            activeStartChar = unit.startChar,
            activeEndChar = unit.endChar,
            activeLangCode = run.langCode.uppercase()
        )

        val uttId = "noesis_${curUnitIdx}_${curRunIdx}_${System.nanoTime()}"
        engine.speak(run.text, TextToSpeech.QUEUE_FLUSH, null, uttId)
    }

    private fun onCurrentRunFinished() {
        if (!_state.value.isPlaying || curUnitIdx !in units.indices) return
        val unit = units[curUnitIdx]

        if (curRunIdx + 1 < unit.runs.size) {
            curRunIdx++
            mainHandler.postDelayed({ speakCurrentRun() }, 70L)
            return
        }

        val mode = _state.value.repeatMode
        when (mode) {
            TtsRepeatMode.SENTENCE, TtsRepeatMode.PARAGRAPH -> {
                curRunIdx = 0
                mainHandler.postDelayed({ speakCurrentRun() }, 240L)
            }
            TtsRepeatMode.NOTE -> advanceToNextUnit(loopAtEnd = true)
            TtsRepeatMode.OFF -> advanceToNextUnit(loopAtEnd = false)
        }
    }

    private fun advanceToNextUnit(loopAtEnd: Boolean) {
        curUnitRepeatCount = 0
        curRunIdx = 0
        if (curUnitIdx + 1 < units.size) {
            curUnitIdx++
            mainHandler.postDelayed({ speakCurrentRun() }, 180L)
        } else if (loopAtEnd && units.isNotEmpty()) {
            curUnitIdx = 0
            mainHandler.postDelayed({ speakCurrentRun() }, 320L)
        } else {
            stop()
        }
    }

    companion object {

        fun isLikelyNeuralVoice(voiceName: String, quality: Int): Boolean {
            val low = voiceName.lowercase()
            return low.contains("-x-") ||
                low.contains("neural") ||
                low.contains("wavenet") ||
                low.contains("studio") ||
                low.contains("natural") ||
                low.contains("sherpa") ||
                low.contains("piper") ||
                quality >= Voice.QUALITY_HIGH
        }

        /**
         * Pure ranking scorer so modern neural / WaveNet / offline high-quality voices
         * strictly outrank old synthetic legacy/eSpeak voices.
         */
        fun scoreVoiceNameAndFeatures(
            voiceName: String,
            quality: Int,
            isOffline: Boolean,
            latency: Int = Voice.LATENCY_NORMAL
        ): Int {
            val low = voiceName.lowercase()
            var score = 0

            // 1. Offline reliability first (zero lag/network drops)
            if (isOffline) score += 120

            // 2. Neural / WaveNet / Studio identifiers
            if (low.contains("-x-") ||
                low.contains("neural") ||
                low.contains("wavenet") ||
                low.contains("studio") ||
                low.contains("natural") ||
                low.contains("sherpa") ||
                low.contains("piper")
            ) {
                score += 500
            }

            // 3. System voice quality rating
            score += when {
                quality >= Voice.QUALITY_VERY_HIGH -> 260
                quality >= Voice.QUALITY_HIGH -> 200
                quality >= Voice.QUALITY_NORMAL -> 80
                else -> -80
            }

            // 4. Latency responsiveness
            if (latency <= Voice.LATENCY_NORMAL) score += 50

            // 5. Penalize old robotic legacy stubs
            if (low.contains("espeak") ||
                low.contains("-l-") ||
                low.contains("legacy") ||
                low.contains("compact") ||
                low.endsWith("-local") && !low.contains("-x-")
            ) {
                score -= 300
            }

            return score
        }

        fun shortVoiceCode(voiceName: String, langCode: String): String {
            val parts = voiceName.lowercase().split('-', '_')
            val meaningful = parts.lastOrNull { p ->
                p.length in 2..6 &&
                    p != langCode.lowercase() &&
                    p != "network" &&
                    p != "local" &&
                    p != "language" &&
                    p != "x"
            }
            return meaningful.orEmpty()
        }

        fun samplePhraseForLang(langCode: String): String = when (langCode.lowercase()) {
            "ru" -> "Проверка голоса: звучит чисто и естественно."
            "en" -> "Voice check: clear, smooth, and natural."
            "fr" -> "Test de voix claire et naturelle."
            "es" -> "Prueba de voz clara y natural."
            "de" -> "Stimmprobe: klar, ruhig und natürlich."
            "it" -> "Prova della voce: chiara e naturale."
            "zh" -> "语音测试：清晰自然。"
            "ja" -> "音声テスト：自然で聞き取りやすい声です。"
            "ko" -> "음성 테스트: 또렷하고 자연스러운 목소리입니다."
            else -> "Voice check: clear and natural."
        }

        fun openInstallOfflineVoices(context: Context) {
            val install = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(install) }.isFailure) {
                val settings = Intent("com.android.settings.TTS_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(settings) }
            }
        }
    }
}
