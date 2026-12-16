package com.noesis.app.feature.faces

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * 9 real dataset-backed facial expressions with clear, natural human visual cues
 * (eyes, eyelids, brows, cheeks, lips, jaw, neck — zero robotic AU codes).
 */
enum class RealEmotion(
    val key: String,
    val labelRu: String,
    val labelEn: String,
    val humanCueRu: String,
    val humanCueEn: String
) {
    HAPPINESS(
        "happiness", "Счастье", "Happiness",
        "Уголки губ мягко подняты, щёки приподнимаются, а вокруг глаз появляются живые морщинки-лучики. Если глаза при этом «холодные» — улыбка вежливая.",
        "Lip corners lift, cheeks rise, and genuine crinkles form around the outer eyes."
    ),
    ANGER(
        "anger", "Злость", "Anger",
        "Брови сведены к переносице и опущены вниз, глаза сужены и взгляд жёстко сфокусирован, губы плотно сжаты, челюсть и шея напряжены.",
        "Brows pulled down and together, narrowed hard stare, tightly pressed lips, jaw and neck tension."
    ),
    SURPRISE(
        "surprise", "Удивление", "Surprise",
        "Брови высоко взлетают дугой, глаза широко раскрыты, рот расслабленно приоткрыт — без зажима в губах и шее, в отличие от страха.",
        "Brows arched high, eyes opened wide, jaw relaxed and dropped without horizontal lip tension."
    ),
    FEAR(
        "fear", "Страх", "Fear",
        "Брови подняты и сдвинуты вместе, верхние веки широко раскрыты, губы напряжённо растянуты в стороны, шея может быть поджата.",
        "Brows raised and drawn together, upper eyelids pulled wide, lips stretched tightly sideways."
    ),
    SADNESS(
        "sadness", "Грусть", "Sadness",
        "Внутренние уголки бровей слегка приподняты «домиком», взгляд тускнеет или уходит вниз, уголки губ опущены.",
        "Inner brows lifted slightly upward, heavy or downward gaze, drooping mouth corners."
    ),
    DISGUST(
        "disgust", "Отвращение", "Disgust",
        "Спинка носа сморщена, верхняя губа приподнята к носу, глаза слегка прищурены — рефлекс физического отторжения.",
        "Nose bridge wrinkled, upper lip pulled upward, eyes slightly squinted in rejection."
    ),
    CONTEMPT(
        "contempt", "Презрение", "Contempt",
        "Один уголок рта асимметрично поджат и чуть приподнят в сторону, холодный прищур и приподнятый подбородок.",
        "One mouth corner tightened and raised asymmetrically, cool half-squint, slight chin lift."
    ),
    TIRED(
        "tired", "Усталость", "Fatigue",
        "Веки тяжёлые и полуприкрыты, внешние уголки глаз и бровей слегка опущены, мышцы щёк и челюсти вялые, взгляд расфокусирован.",
        "Heavy half-lowered eyelids, drooping outer eyes, slack facial muscles, unfocused gaze."
    ),
    NEUTRAL(
        "neutral", "Спокойствие", "Calm",
        "Брови ровные, веки без прищура, губы сомкнуты мягко, челюсть и шея полностью расслаблены — базовая точка покоя.",
        "Even brows, relaxed eyelids, soft mouth, zero jaw or neck tension — the baseline reference face."
    );

    companion object {
        fun fromAffectNetHqLabel(label: Int): RealEmotion? = when (label) {
            0 -> ANGER
            1 -> DISGUST
            2 -> FEAR
            3 -> HAPPINESS
            4 -> NEUTRAL
            5 -> SADNESS
            6 -> SURPRISE
            else -> null
        }

        fun fromCsv(raw: String): RealEmotion? = when (raw.trim().lowercase()) {
            "anger" -> ANGER
            "disgust" -> DISGUST
            "fear" -> FEAR
            "surprise" -> SURPRISE
            "sadness" -> SADNESS
            "happiness" -> HAPPINESS
            "contempt" -> CONTEMPT
            "tired", "fatigue" -> TIRED
            "neutral" -> NEUTRAL
            else -> null
        }
    }
}

data class RealFaceItem(
    val id: String,
    val imageUrl: String,
    val emotion: RealEmotion
)

/**
 * High-resolution Real Human Faces provider across 9 real labeled emotions:
 * 1) Toraneko125/affectnethq (27,823 Ultra-HD 900x900+ color portraits across 7 emotions)
 * 2) LaurenGurgiolo/9_Facial_Expressions (color Contempt & Tired portraits)
 * 3) muxspace/facial_expressions fallback
 */
class RealFacesRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val legendCacheFile: File get() = File(context.filesDir, "noesis_faces_legend_v1.csv")
    private val imgCacheDir: File get() = File(context.cacheDir, "noesis_faces_hd").apply { mkdirs() }

    private val hdQueues = ConcurrentHashMap<RealEmotion, ArrayDeque<RealFaceItem>>()
    private val seenIds = HashSet<String>()

    @Volatile
    private var fallbackBuckets: Map<RealEmotion, List<RealFaceItem>> = emptyMap()

    // Verified sequential label offset ranges in Toraneko125/affectnethq (27,823 rows)
    private val affectNetRanges: Map<RealEmotion, IntRange> = mapOf(
        RealEmotion.ANGER to 0..3300,
        RealEmotion.DISGUST to 4200..5700,
        RealEmotion.FEAR to 6800..9100,
        RealEmotion.HAPPINESS to 9800..14400,
        RealEmotion.NEUTRAL to 15500..20100,
        RealEmotion.SADNESS to 20800..23400,
        RealEmotion.SURPRISE to 24500..27600
    )

    suspend fun fetchNextFace(
        excludeEmotion: RealEmotion? = null
    ): Result<Pair<RealFaceItem, Bitmap>> = withContext(Dispatchers.IO) {
        runCatching {
            val all = RealEmotion.entries.toList()
            val candidates = all.filter { it != excludeEmotion }.ifEmpty { all }
            var lastError: Throwable? = null

            repeat(4) { attempt ->
                val targetEmotion = candidates.random()
                val item = pickItemForEmotion(targetEmotion).getOrElse {
                    lastError = it
                    null
                }
                if (item != null) {
                    val bmpResult = loadBitmapScaled(item)
                    val bmp = bmpResult.getOrNull()
                    if (bmp != null && (bmp.width >= 160 && bmp.height >= 160 || attempt >= 2)) {
                        return@runCatching item to bmp
                    } else if (bmpResult.isFailure) {
                        lastError = bmpResult.exceptionOrNull()
                    }
                }
            }
            throw (lastError ?: IllegalStateException("Нет сети для загрузки портрета"))
        }
    }

    private fun pickItemForEmotion(emotion: RealEmotion): Result<RealFaceItem> = runCatching {
        when (emotion) {
            RealEmotion.CONTEMPT -> runCatching {
                pickNineExpressionsItem(RealEmotion.CONTEMPT, expectedLabel = 1, range = 2010..2220)
            }.getOrElse {
                pickFallbackItem(RealEmotion.CONTEMPT) ?: throw it
            }
            RealEmotion.TIRED -> runCatching {
                pickNineExpressionsItem(RealEmotion.TIRED, expectedLabel = 7, range = 10920..11280)
            }.getOrElse {
                pickAffectNetItem(RealEmotion.SADNESS)
            }
            else -> runCatching { pickAffectNetItem(emotion) }.getOrElse {
                pickFallbackItem(emotion) ?: throw it
            }
        }
    }

    private fun pickNineExpressionsItem(
        emotion: RealEmotion,
        expectedLabel: Int,
        range: IntRange
    ): RealFaceItem {
        val queue = hdQueues.getOrPut(emotion) { ArrayDeque() }
        synchronized(queue) {
            while (queue.isNotEmpty()) {
                val next = queue.removeFirst()
                if (seenIds.add(next.id)) {
                    if (seenIds.size > 4000) seenIds.clear()
                    return next
                }
            }
        }

        val offset = Random.nextInt(range.first, (range.last - 10).coerceAtLeast(range.first + 1))
        val url = "https://datasets-server.huggingface.co/rows?dataset=LaurenGurgiolo/9_Facial_Expressions&config=default&split=train&offset=$offset&length=10"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "NOESIS-Android/2.0")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("9Expr HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val rows = root["rows"]?.jsonArray ?: error("Нет строк")
            val parsed = mutableListOf<RealFaceItem>()
            for (el in rows) {
                val rowObj = el.jsonObject["row"]?.jsonObject ?: continue
                val rowIdx = el.jsonObject["row_idx"]?.jsonPrimitive?.intOrNull ?: continue
                val lbl = rowObj["label"]?.jsonPrimitive?.intOrNull ?: continue
                if (lbl != expectedLabel) continue
                val src = rowObj["image"]?.jsonObject?.get("src")?.jsonPrimitive?.content ?: continue
                parsed.add(RealFaceItem(id = "fe9_$rowIdx", imageUrl = src, emotion = emotion))
            }
            if (parsed.isEmpty()) error("Пустой батч ${emotion.key}")
            parsed.shuffle()
            val chosen = parsed.first()
            seenIds.add(chosen.id)
            synchronized(queue) {
                parsed.drop(1).forEach { queue.addLast(it) }
            }
            return chosen
        }
    }

    private fun pickAffectNetItem(emotion: RealEmotion): RealFaceItem {
        val queue = hdQueues.getOrPut(emotion) { ArrayDeque() }
        synchronized(queue) {
            while (queue.isNotEmpty()) {
                val next = queue.removeFirst()
                if (seenIds.add(next.id)) {
                    if (seenIds.size > 4000) seenIds.clear()
                    return next
                }
            }
        }

        val range = affectNetRanges[emotion] ?: (0..27000)
        val offset = Random.nextInt(range.first, (range.last - 14).coerceAtLeast(range.first + 1))
        val url = "https://datasets-server.huggingface.co/rows?dataset=Toraneko125/affectnethq&config=default&split=train&offset=$offset&length=12"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "NOESIS-Android/2.0")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("AffectNet HQ HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val rows = root["rows"]?.jsonArray ?: error("Нет строк в датасете")
            val parsed = mutableListOf<RealFaceItem>()
            for (el in rows) {
                val rowObj = el.jsonObject["row"]?.jsonObject ?: continue
                val rowIdx = el.jsonObject["row_idx"]?.jsonPrimitive?.intOrNull ?: continue
                val lbl = rowObj["label"]?.jsonPrimitive?.intOrNull ?: continue
                val src = rowObj["image"]?.jsonObject?.get("src")?.jsonPrimitive?.content ?: continue
                val mappedEmotion = RealEmotion.fromAffectNetHqLabel(lbl) ?: continue
                val item = RealFaceItem(id = "ahq_$rowIdx", imageUrl = src, emotion = mappedEmotion)
                if (mappedEmotion == emotion) {
                    parsed.add(item)
                } else {
                    val otherQueue = hdQueues.getOrPut(mappedEmotion) { ArrayDeque() }
                    synchronized(otherQueue) {
                        if (otherQueue.size < 36) otherQueue.addLast(item)
                    }
                }
            }
            if (parsed.isEmpty()) error("Пустой батч для ${emotion.key}")
            parsed.shuffle()
            val chosen = parsed.first()
            seenIds.add(chosen.id)
            synchronized(queue) {
                parsed.drop(1).forEach { queue.addLast(it) }
            }
            return chosen
        }
    }

    private fun ensureFallbackIndex(): Map<RealEmotion, List<RealFaceItem>> {
        if (fallbackBuckets.isNotEmpty()) return fallbackBuckets
        val csvText = if (legendCacheFile.exists() && legendCacheFile.length() > 10_000L) {
            legendCacheFile.readText()
        } else {
            val req = Request.Builder()
                .url("https://raw.githubusercontent.com/muxspace/facial_expressions/master/data/legend.csv")
                .header("User-Agent", "Mozilla/5.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Fallback HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                if (body.length > 5_000) runCatching { legendCacheFile.writeText(body) }
                body
            }
        }

        val grouped = mutableMapOf<RealEmotion, MutableList<RealFaceItem>>()
        csvText.lineSequence().drop(1).forEach { line ->
            val parts = line.split(',')
            if (parts.size >= 3) {
                val file = parts[1].trim()
                val emo = RealEmotion.fromCsv(parts[2])
                if (file.isNotEmpty() && emo != null) {
                    grouped.getOrPut(emo) { mutableListOf() }.add(
                        RealFaceItem(
                            id = "mux_$file",
                            imageUrl = "https://raw.githubusercontent.com/muxspace/facial_expressions/master/images/$file",
                            emotion = emo
                        )
                    )
                }
            }
        }
        fallbackBuckets = grouped
        return grouped
    }

    private fun pickFallbackItem(emotion: RealEmotion): RealFaceItem? {
        val map = runCatching { ensureFallbackIndex() }.getOrNull() ?: return null
        val list = map[emotion].orEmpty()
        if (list.isEmpty()) return null
        val unseen = list.filter { it.id !in seenIds }
        val chosen = if (unseen.isNotEmpty()) unseen.random() else list.random()
        seenIds.add(chosen.id)
        return chosen
    }

    private fun loadBitmapScaled(item: RealFaceItem, targetMaxPx: Int = 820): Result<Bitmap> = runCatching {
        val keyHash = sha1(item.id)
        val cached = File(imgCacheDir, "$keyHash.jpg")
        val bytes = if (cached.exists() && cached.length() > 1_000L) {
            cached.readBytes()
        } else {
            val req = Request.Builder()
                .url(item.imageUrl)
                .header("User-Agent", "NOESIS-Android/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Фото HTTP ${resp.code}")
                val b = resp.body?.bytes() ?: error("Пустое фото")
                trimCacheIfNeeded()
                runCatching { cached.writeBytes(b) }
                b
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / (sample * 2) >= targetMaxPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            ?: error("Не удалось декодировать фото")
    }

    private fun trimCacheIfNeeded() {
        runCatching {
            val files = imgCacheDir.listFiles() ?: return
            if (files.size > 90) {
                files.sortedBy { it.lastModified() }.take(30).forEach { it.delete() }
            }
        }
    }

    private fun sha1(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(18)
    }
}
