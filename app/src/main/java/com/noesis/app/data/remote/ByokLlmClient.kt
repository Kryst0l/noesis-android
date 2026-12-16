package com.noesis.app.data.remote

import com.noesis.app.data.packs.ContentPackParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Strictly user-initiated BYOK client supporting:
 * 1. Native Google Gemini REST API (generativelanguage.googleapis.com + JSON structured output)
 * 2. Any OpenAI-compatible API (OpenAI, OpenRouter, Groq, DeepSeek, local Ollama)
 */
object ByokLlmClient {

    const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    const val GEMINI_DEFAULT_MODEL = "gemini-2.5-flash"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun isNativeGemini(baseUrl: String): Boolean {
        val clean = baseUrl.trim().lowercase()
        return clean.contains("generativelanguage.googleapis.com") && !clean.contains("/openai")
    }

    fun isReasoningModel(model: String): Boolean {
        val m = model.trim().lowercase()
        val bare = m.substringAfterLast('/')
        return bare.startsWith("o1") ||
            bare.startsWith("o3") ||
            bare.startsWith("o4") ||
            bare.startsWith("gpt-5") ||
            bare.startsWith("deepseek-r1") ||
            bare.startsWith("qwq")
    }

    fun hasApiConfigured(baseUrl: String, apiKey: String): Boolean {
        return apiKey.isNotBlank() || baseUrl.contains("11434")
    }

    /**
     * Universal user-initiated BYOK completion for JSON or prose prompts across:
     * - Native Google Gemini REST API
     * - Custom OpenAI-compatible aggregators / proxies / OpenRouter / Ollama
     * - Reasoning models (omits temperature, strips `<think>...</think>`, extracts balanced JSON)
     */
    suspend fun completeText(
        baseUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        expectJson: Boolean = true,
        temperature: Double = 0.4,
        isRussian: Boolean = true,
        languageDirective: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasApiConfigured(baseUrl, apiKey)) {
                error(
                    if (isRussian) "API-ключ не задан. Откройте «Настройки» и укажите URL, модель и ключ."
                    else "API key is not configured. Open Settings and add your API URL, model and key."
                )
            }
            val cleanModel = model.trim().ifBlank { GEMINI_DEFAULT_MODEL }
            val directive = languageDirective.trim()
            val finalSystemPrompt = if (directive.isNotBlank()) "${systemPrompt.trim()}\n\n$directive" else systemPrompt
            val finalUserPrompt = if (directive.isNotBlank()) "${userPrompt.trim()}\n\n$directive" else userPrompt
            val rawText = if (isNativeGemini(baseUrl)) {
                val url = "${baseUrl.trim().trimEnd('/')}/models/$cleanModel:generateContent"
                val payload = buildJsonObject {
                    put(
                        "systemInstruction",
                        buildJsonObject {
                            put("parts", buildJsonArray { add(buildJsonObject { put("text", JsonPrimitive(finalSystemPrompt)) }) })
                        }
                    )
                    put(
                        "contents",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("role", JsonPrimitive("user"))
                                    put("parts", buildJsonArray { add(buildJsonObject { put("text", JsonPrimitive(finalUserPrompt)) }) })
                                }
                            )
                        }
                    )
                    put(
                        "generationConfig",
                        buildJsonObject {
                            put("temperature", JsonPrimitive(temperature))
                            if (expectJson) put("responseMimeType", JsonPrimitive("application/json"))
                        }
                    )
                }.toString()

                val req = Request.Builder()
                    .url(url)
                    .post(payload.toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey.trim())
                    .build()

                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Gemini HTTP ${resp.code}: ${raw.take(220)}")
                    extractGeminiText(raw) ?: error(if (isRussian) "Пустой ответ от Gemini" else "Empty response from Gemini")
                }
            } else {
                val endpoint = normalizeOpenAiUrl(baseUrl)
                val payload = buildJsonObject {
                    put("model", JsonPrimitive(cleanModel))
                    if (!isReasoningModel(cleanModel)) {
                        put("temperature", JsonPrimitive(temperature))
                    }
                    put(
                        "messages",
                        buildJsonArray {
                            add(buildJsonObject { put("role", JsonPrimitive("system")); put("content", JsonPrimitive(finalSystemPrompt)) })
                            add(buildJsonObject { put("role", JsonPrimitive("user")); put("content", JsonPrimitive(finalUserPrompt)) })
                        }
                    )
                }.toString()

                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .post(payload.toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                if (apiKey.isNotBlank()) reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")

                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("API HTTP ${resp.code}: ${raw.take(220)}")
                    extractOpenAiText(raw) ?: error(if (isRussian) "Пустой ответ от API" else "Empty response from API")
                }
            }

            if (expectJson) {
                ContentPackParser.extractJsonObject(rawText)
            } else {
                rawText.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .ifBlank { error(if (isRussian) "Пустой ответ от ИИ" else "Empty AI response") }
            }
        }
    }

    suspend fun testConnection(
        baseUrl: String,
        apiKey: String,
        model: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanModel = model.trim().ifBlank { GEMINI_DEFAULT_MODEL }
            if (isNativeGemini(baseUrl)) {
                if (apiKey.isBlank()) error("Укажите API-ключ Google AI Studio")
                val url = "${baseUrl.trim().trimEnd('/')}/models/$cleanModel:generateContent"
                val bodyJson = buildJsonObject {
                    put(
                        "contents",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("role", JsonPrimitive("user"))
                                    put(
                                        "parts",
                                        buildJsonArray {
                                            add(buildJsonObject { put("text", JsonPrimitive("Reply with OK")) })
                                        }
                                    )
                                }
                            )
                        }
                    )
                }.toString()

                val req = Request.Builder()
                    .url(url)
                    .post(bodyJson.toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey.trim())
                    .build()

                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Gemini HTTP ${resp.code}: ${raw.take(200)}")
                    val text = extractGeminiText(raw) ?: "OK"
                    "Gemini подключён ($cleanModel): ${text.trim().take(40)}"
                }
            } else {
                val endpoint = normalizeOpenAiUrl(baseUrl)
                val payload = buildJsonObject {
                    put("model", JsonPrimitive(cleanModel))
                    put(
                        "messages",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("role", JsonPrimitive("user"))
                                    put("content", JsonPrimitive("Reply with OK"))
                                }
                            )
                        }
                    )
                }.toString()

                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .post(payload.toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                if (apiKey.isNotBlank()) reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")

                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${raw.take(200)}")
                    val text = extractOpenAiText(raw)
                        ?.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
                        ?.trim()
                        ?.ifBlank { "OK" }
                        ?: "OK"
                    "Подключено ($cleanModel): ${text.take(40)}"
                }
            }
        }
    }

    suspend fun generateDeepPackJson(
        baseUrl: String,
        apiKey: String,
        model: String,
        packType: String,
        customTopic: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanModel = model.trim().ifBlank { GEMINI_DEFAULT_MODEL }
            val topicHint = customTopic.trim().ifBlank { "интеллектуальный дедуктивный кейс высокого уровня сложности" }

            val systemPrompt = """
                You are an elite cognitive case architect for NOESIS (Russian language, analytical Death Note / L deduction style).
                Return ONLY valid raw JSON (no markdown fences, no commentary) matching NoesisContentPack:
                {
                  "packId": "byok_<unique>",
                  "name": "...",
                  "description": "...",
                  "version": "1.0",
                  "dossiers": [], "gameTheorySims": [], "eqDialogues": [], "ctfChains": [], "olympiadProblems": [], "memoryTexts": []
                }
                Generate 1 deep, multi-layered Russian case with realistic noise, subtle contradictions, and zero cliches.
            """.trimIndent()

            val userPrompt = when (packType) {
                "dossier" -> """
                    Populate "dossiers" with 1 deep CaseDossier on topic: "$topicHint".
                    Required fields: id, code, title, estimatedMinutes(30), difficultyElo(1520), briefing,
                    timeline (6 items TL-01..TL-06 with >=2 isNoise=true),
                    suspects (4 SuspectProfile: id, name, role, motiveProfile, statement, alibiClaim, behavioralNote),
                    commsAndLogs (6 items LOG-01..LOG-06 with noise),
                    documents (5 items DOC-01..DOC-05 with exact contradiction),
                    culpritOptions (4 strings), correctCulprit, methodOptions (3 strings), correctMethod,
                    motiveOptions (3 strings), correctMotive, keyContradictionIds (exact 2 IDs from timeline/logs/docs),
                    keyContradictionHint, masterReconstruction.
                """.trimIndent()
                "gametheory" -> """
                    Populate "gameTheorySims" with 1 deep 6-turn GameTheorySimulation on topic: "$topicHint".
                    Required fields: id, title, setting, estimatedMinutes(25), difficultyElo(1500), opponentArchetype,
                    hiddenOpponentObjective, initialLeverage(50), initialTrust(50), initialResources(50),
                    turns (6 GameTheoryTurn: turnNumber 1..6, phaseLabel, situation, opponentTell, choices[2-3]{id, label, tacticTag, leverageDelta, trustDelta, resourcesDelta, opponentReaction, strategicAnalysis, isOptimal}),
                    strategicDebrief.
                """.trimIndent()
                "eq_dialogue" -> """
                    Populate "eqDialogues" with 1 deep 6-turn EqDialogueCase on topic: "$topicHint".
                    Required fields: id, title, context, estimatedMinutes(20), difficultyElo(1460), participants,
                    turns (6 EqDialogueTurn: index 0..5, speaker, utterance, visibleCue, emotionalStateLabel, and 3 turns with checkpoint{prompt, tacticOptions[3], correctTactic, motiveOptions[3], correctMotive, responseOptions[2]{id, text, rapportDelta, boundaryDelta, feedback, isStrongest}}),
                    psychologicalDebrief.
                """.trimIndent()
                "ctf_chain" -> """
                    Populate "ctfChains" with 1 safe educational 3-stage CtfChainMission on topic: "$topicHint".
                    Required fields: id, codeName, title, estimatedMinutes(30), difficultyElo(1520), briefing,
                    stages (3 CtfStage: stageNumber 1..3, kind, title, objective, files[{fileName, language, content}], showCryptoWorkbench, question, acceptedAnswers, quickOptions, hints[2], extractedArtifactNote),
                    finalFlag ("NOESIS{...}"), postMortem.
                """.trimIndent()
                else -> """
                    Populate "olympiadProblems" with 1 deep 3-step DeepOlympiadProblem on topic: "$topicHint".
                    Required fields: id, topic, title, estimatedMinutes(25), difficultyElo(1550), statement,
                    steps (3 OlympiadStep: stepNumber 1..3, prompt, answerMode="choice", options[3], correctAnswer, hints[2], explanation),
                    fullProof.
                """.trimIndent()
            }

            if (isNativeGemini(baseUrl)) {
                if (apiKey.isBlank()) error("Укажите API-ключ Google AI Studio")
                val url = "${baseUrl.trim().trimEnd('/')}/models/$cleanModel:generateContent"
                val payload = buildJsonObject {
                    put(
                        "systemInstruction",
                        buildJsonObject {
                            put("parts", buildJsonArray { add(buildJsonObject { put("text", JsonPrimitive(systemPrompt)) }) })
                        }
                    )
                    put(
                        "contents",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("role", JsonPrimitive("user"))
                                    put("parts", buildJsonArray { add(buildJsonObject { put("text", JsonPrimitive(userPrompt)) }) })
                                }
                            )
                        }
                    )
                    put(
                        "generationConfig",
                        buildJsonObject {
                            put("temperature", JsonPrimitive(0.7))
                            put("responseMimeType", JsonPrimitive("application/json"))
                        }
                    )
                }.toString()

                val req = Request.Builder()
                    .url(url)
                    .post(payload.toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey.trim())
                    .build()

                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Gemini HTTP ${resp.code}: ${raw.take(220)}")
                    val content = extractGeminiText(raw) ?: error("Пустой ответ от Gemini")
                    ContentPackParser.stripMarkdownFences(content)
                }
            } else {
                val endpoint = normalizeOpenAiUrl(baseUrl)
                val payload = buildJsonObject {
                    put("model", JsonPrimitive(cleanModel))
                    put("temperature", JsonPrimitive(0.7))
                    put(
                        "messages",
                        buildJsonArray {
                            add(buildJsonObject { put("role", JsonPrimitive("system")); put("content", JsonPrimitive(systemPrompt)) })
                            add(buildJsonObject { put("role", JsonPrimitive("user")); put("content", JsonPrimitive(userPrompt)) })
                        }
                    )
                }.toString()

                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .post(payload.toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                if (apiKey.isNotBlank()) reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")

                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${raw.take(220)}")
                    val content = extractOpenAiText(raw) ?: error("Пустой ответ от модели")
                    ContentPackParser.stripMarkdownFences(content)
                }
            }
        }
    }

    private fun extractGeminiText(raw: String): String? {
        val root = json.parseToJsonElement(raw).jsonObject
        return root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")?.jsonPrimitive?.content
    }

    fun extractOpenAiText(raw: String): String? {
        val root = json.parseToJsonElement(raw).jsonObject
        val msg = root["choices"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("message")?.jsonObject ?: return null
        val contentEl = msg["content"] ?: return null
        return when (contentEl) {
            is JsonPrimitive -> contentEl.contentOrNull
            is JsonArray -> contentEl.mapNotNull { part ->
                part.jsonObject["text"]?.jsonPrimitive?.contentOrNull
            }.joinToString("\n").takeIf { it.isNotBlank() }
            else -> contentEl.toString()
        }
    }

    fun normalizeOpenAiUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        return when {
            clean.endsWith("/chat/completions") -> clean
            clean.endsWith("/v1") ||
                clean.endsWith("/openai") ||
                Regex("/v\\d+(beta)?$").containsMatchIn(clean) -> "$clean/chat/completions"
            else -> "$clean/v1/chat/completions"
        }
    }
}
