package com.noesis.app.feature.fieldops

import com.noesis.app.data.local.FieldMissionEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.ByokLlmClient
import org.json.JSONArray
import org.json.JSONObject

object FieldOpsAiHelper {

    fun buildCheatSheetPrompt(existingTitles: List<String>, isRussian: Boolean): String {
        val cleanTitles = existingTitles
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(35)

        val avoidBlock = if (cleanTitles.isEmpty()) {
            ""
        } else if (isRussian) {
            "\nУже есть в моей базе (НЕ повторяй эти темы и механики):\n- ${cleanTitles.joinToString("\n- ")}\n"
        } else {
            "\nAlready in my library (DO NOT repeat these topics or mechanics):\n- ${cleanTitles.joinToString("\n- ")}\n"
        }

        return if (isRussian) {
            """
Сгенерируй 5 новых полевых миссий для реальной жизни в строгом формате для вставки в приложение NOESIS.

Что должно быть в каждой миссии:
- Реалистичное, полностью незаметное для окружающих действие (без неловкости, клоунады и "психологических трюков" из поп-книг).
- Уровни: 1 (Наблюдение), 2 (Микро-воздействие), 3 (Управление динамикой разговора).
- Контекст: LIVE (вживую), TEXT (переписка), SELF (самоконтроль).
$avoidBlock
СТРОГИЙ ФОРМАТ ОТВЕТА — 1 миссия на 1 строку через символ | (без лишнего текста до и после):
LEVEL | CONTEXT | Название (до 5 слов) | Практическая инструкция на 2–3 предложения: что именно сделать, на что смотреть и как отследить реакцию.

Пример строки:
2 | LIVE | Пауза после вопроса о цене | Назови условие или цифру и замолчи на 3 секунды с нейтральным лицом. Не оправдывайся и не смягчай тон. Отметь, кто первым заполнит тишину и какую уступку предложит.
            """.trimIndent()
        } else {
            """
Generate 5 fresh real-world field missions in strict format ready to paste into the NOESIS app.

Requirements per mission:
- Subtle, natural real-world action completely invisible to others (no cringe tricks or awkwardness).
- Levels: 1 (Observation), 2 (Micro-Influence), 3 (Managing Dynamics).
- Context: LIVE (in-person), TEXT (messaging), SELF (self-control).
$avoidBlock
STRICT OUTPUT FORMAT — 1 mission per line using | separator (no intro/outro text):
LEVEL | CONTEXT | Title (up to 5 words) | Practical 2-3 sentence briefing: exact action, what signal to watch, and what reaction confirms it.

Example line:
2 | LIVE | Three-second price silence | State your number or condition and stay silent with relaxed posture for 3 full seconds. Do not soften or justify. Notice who fills the silence first and what concession surfaces.
            """.trimIndent()
        }
    }

    fun parseImportedMissions(rawText: String, isRussian: Boolean): List<FieldMissionEntity> {
        val cleaned = rawText
            .replace("\r\n", "\n")
            .replace(Regex("```(?:json|text|txt)?", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()
        if (cleaned.isBlank()) return emptyList()

        // 1. Try JSON array / object parsing first if text looks like JSON
        if (cleaned.startsWith("[") || cleaned.startsWith("{")) {
            val fromJson = parseJsonMissions(cleaned, isRussian)
            if (fromJson.isNotEmpty()) return fromJson
        }

        // 2. Parse pipe-delimited lines (canonical cheat-sheet & BYOK format)
        val result = mutableListOf<FieldMissionEntity>()
        val seen = mutableSetOf<String>()

        cleaned.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
                .replace(Regex("^\\d+[.)]\\s+"), "")
                .replace(Regex("^[-•*]\\s+"), "")
                .trim()
            if (line.isBlank() || !line.contains("|")) return@forEach

            val parts = line.split("|").map { stripMarkdown(it) }.filter { it.isNotBlank() }
            val entity = when {
                parts.size >= 4 -> {
                    val lv = parseLevel(parts[0])
                    val ctx = parseContext(parts[1])
                    buildEntity(lv, ctx, parts[2], parts.drop(3).joinToString(" | "))
                }
                parts.size == 3 -> {
                    val maybeLv = parts[0].trim()
                    if (maybeLv in listOf("1", "2", "3", "I", "II", "III")) {
                        buildEntity(parseLevel(maybeLv), FieldOpsDataBank.CTX_LIVE, parts[1], parts[2])
                    } else {
                        buildEntity(FieldOpsDataBank.LEVEL_OBSERVE, parseContext(parts[0]), parts[1], parts[2])
                    }
                }
                parts.size == 2 -> {
                    buildEntity(FieldOpsDataBank.LEVEL_OBSERVE, FieldOpsDataBank.CTX_LIVE, parts[0], parts[1])
                }
                else -> null
            }

            if (entity != null && entity.titleRu.length >= 3 && entity.briefingRu.length >= 10) {
                val key = entity.titleRu.lowercase()
                if (seen.add(key)) {
                    result += entity
                }
            }
        }

        if (result.isNotEmpty()) return result

        // 3. Fallback: numbered/bulleted lines with "Title — Briefing" or "Title: Briefing"
        cleaned.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
                .replace(Regex("^\\d+[.)]\\s+"), "")
                .replace(Regex("^[-•*]\\s+"), "")
                .trim()
            if (line.length < 18) return@forEach
            val sepIdx = listOf(" — ", " - ", ": ").firstNotNullOfOrNull { sep ->
                line.indexOf(sep).takeIf { it in 4..65 }?.let { it to sep.length }
            }
            if (sepIdx != null) {
                val t = stripMarkdown(line.substring(0, sepIdx.first))
                val b = stripMarkdown(line.substring(sepIdx.first + sepIdx.second))
                if (t.length >= 3 && b.length >= 12) {
                    val key = t.lowercase()
                    if (seen.add(key)) {
                        result += buildEntity(FieldOpsDataBank.LEVEL_OBSERVE, FieldOpsDataBank.CTX_LIVE, t, b)
                    }
                }
            }
        }

        return result
    }

    suspend fun generateMissionsWithByok(
        settings: UserSettings,
        existingMissions: List<FieldMissionEntity>,
        userWish: String,
        levelFilter: Int?,
        contextFilter: String?,
        isRussian: Boolean
    ): Result<List<FieldMissionEntity>> {
        val existingTitles = existingMissions.map {
            if (isRussian) it.titleRu.ifBlank { it.titleEn } else it.titleEn.ifBlank { it.titleRu }
        }.distinct().take(40)

        val constraints = buildString {
            if (levelFilter != null) append("Focus on Level $levelFilter (${FieldOpsDataBank.levelLabel(levelFilter, isRussian)}). ")
            if (contextFilter != null) append("Context must be $contextFilter (${FieldOpsDataBank.contextLabel(contextFilter, isRussian)}). ")
            if (userWish.isNotBlank()) append("User focus request: ${userWish.trim()}. ")
        }

        val systemPrompt = """
            You design realistic, grounded, socially subtle Field Ops missions for NOESIS.
            Avoid cringe, aggressive or obvious theatrics. Every mission must be silent/invisible to bystanders and sharpen observation, composure, or conversational steering.
            Output STRICTLY 5 lines (nothing before or after) in this exact pipe-delimited format:
            LEVEL | CONTEXT | Title (max 5 words) | Practical briefing (2-3 crisp sentences)
            Where LEVEL is 1, 2, or 3, and CONTEXT is LIVE, TEXT, or SELF.
        """.trimIndent()

        val userPrompt = buildString {
            if (constraints.isNotBlank()) appendLine(constraints)
            if (existingTitles.isNotEmpty()) {
                appendLine("DO NOT repeat or closely paraphrase any of these already-covered mission topics:")
                existingTitles.forEach { appendLine("- $it") }
            }
            appendLine("Generate 5 completely new, distinct missions now.")
        }

        val res = ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = false,
            temperature = 0.72,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        )

        return res.mapCatching { text ->
            val parsed = parseImportedMissions(text, isRussian)
            if (parsed.isEmpty()) {
                throw IllegalStateException(
                    if (isRussian) "ИИ не вернул миссии в нужном формате. Попробуй ещё раз."
                    else "AI did not return parseable mission lines. Please retry."
                )
            }
            parsed
        }
    }

    private fun parseJsonMissions(rawJson: String, isRussian: Boolean): List<FieldMissionEntity> {
        val result = mutableListOf<FieldMissionEntity>()
        val seen = mutableSetOf<String>()
        runCatching {
            val arr = if (rawJson.startsWith("[")) {
                JSONArray(rawJson)
            } else {
                val obj = JSONObject(rawJson)
                obj.optJSONArray("missions") ?: obj.optJSONArray("items") ?: JSONArray().put(obj)
            }
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val lv = item.optInt("level", FieldOpsDataBank.LEVEL_OBSERVE).coerceIn(1, 3)
                val ctx = parseContext(item.optString("contextType", item.optString("context", "LIVE")))
                val title = if (isRussian) {
                    item.optString("titleRu").ifBlank { item.optString("title") }
                } else {
                    item.optString("titleEn").ifBlank { item.optString("title") }
                }.trim()
                val brief = if (isRussian) {
                    item.optString("briefingRu").ifBlank { item.optString("briefing") }
                } else {
                    item.optString("briefingEn").ifBlank { item.optString("briefing") }
                }.trim()
                if (title.length >= 3 && brief.length >= 10 && seen.add(title.lowercase())) {
                    result += buildEntity(lv, ctx, title, brief)
                }
            }
        }
        return result
    }

    private fun buildEntity(
        level: Int,
        ctx: String,
        title: String,
        briefing: String
    ): FieldMissionEntity {
        val cleanT = title.trim()
        val cleanB = briefing.trim()
        return FieldMissionEntity(
            level = level.coerceIn(1, 3),
            contextType = ctx,
            titleRu = cleanT,
            titleEn = cleanT,
            briefingRu = cleanB,
            briefingEn = cleanB,
            isCustom = true,
            isEdited = false
        )
    }

    private fun stripMarkdown(s: String): String =
        s.trim().removePrefix("**").removeSuffix("**").trim('"', ' ', '\t', '`')

    private fun parseLevel(token: String): Int {
        val t = token.lowercase()
        return when {
            "3" in t || "iii" == t || "управ" in t || "dynam" in t -> FieldOpsDataBank.LEVEL_DYNAMICS
            "2" in t || "ii" == t || "микро" in t || "micro" in t -> FieldOpsDataBank.LEVEL_MICRO
            else -> FieldOpsDataBank.LEVEL_OBSERVE
        }
    }

    private fun parseContext(token: String): String {
        val t = token.uppercase()
        return when {
            "TEXT" in t || "ЧАТ" in t || "ПЕРЕПИС" in t || "MESSAG" in t -> FieldOpsDataBank.CTX_TEXT
            "SELF" in t || "САМО" in t -> FieldOpsDataBank.CTX_SELF
            else -> FieldOpsDataBank.CTX_LIVE
        }
    }
}
