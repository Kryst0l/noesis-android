package com.noesis.app.feature.argumentation

import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.ByokLlmClient
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AiSparringTurnResult(
    val initiativeDelta: Int = 0,
    val opponentReply: String = "",
    val tacticalCritique: String = "",
    val strongerAlternative: String = ""
)

@Serializable
data class AiSteelmanVerdict(
    val honestyScore: Int = 50,
    val slippedIntoStrawman: Boolean = false,
    val critique: String = "",
    val masterSteelman: String = "",
    val masterVulnerability: String = ""
)

@Serializable
data class LiveXRayScenario(
    val id: String = "",
    val title: String = "",
    val context: String = "",
    val clauses: List<String> = emptyList()
)

@Serializable
data class LiveXRayVerdict(
    val isManipulation: Boolean = false,
    val tacticName: String = "",
    val whyExplanation: String = "",
    val behavioralGuidance: String = ""
)

@Serializable
data class LiveSparringOpening(
    val id: String = "",
    val title: String = "",
    val context: String = "",
    val opponentFirstLine: String = ""
)

@Serializable
data class LiveSteelmanPrompt(
    val id: String = "",
    val title: String = "",
    val opponentThesis: String = ""
)

object ArgumentationAiClient {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun encodeXRayCase(item: XRayCase): String = json.encodeToString(item)

    fun decodeXRayCase(raw: String): XRayCase? = runCatching {
        json.decodeFromString<XRayCase>(raw)
    }.getOrNull()

    fun encodeSparringScenario(item: SparringScenario): String = json.encodeToString(item)

    fun decodeSparringScenario(raw: String): SparringScenario? = runCatching {
        json.decodeFromString<SparringScenario>(raw)
    }.getOrNull()

    fun encodeSteelmanCase(item: SteelmanCase): String = json.encodeToString(item)

    fun decodeSteelmanCase(raw: String): SteelmanCase? = runCatching {
        json.decodeFromString<SteelmanCase>(raw)
    }.getOrNull()

    fun encodeLiveXRay(item: LiveXRayScenario): String = json.encodeToString(item)

    fun decodeLiveXRay(raw: String): LiveXRayScenario? = runCatching {
        json.decodeFromString<LiveXRayScenario>(raw)
    }.getOrNull()

    fun encodeLiveSparring(item: LiveSparringOpening): String = json.encodeToString(item)

    fun decodeLiveSparring(raw: String): LiveSparringOpening? = runCatching {
        json.decodeFromString<LiveSparringOpening>(raw)
    }.getOrNull()

    fun encodeLiveSteelman(item: LiveSteelmanPrompt): String = json.encodeToString(item)

    fun decodeLiveSteelman(raw: String): LiveSteelmanPrompt? = runCatching {
        json.decodeFromString<LiveSteelmanPrompt>(raw)
    }.getOrNull()

    fun <T> mergeBuiltInsWithCustom(
        builtIns: List<T>,
        customs: List<T>,
        idOf: (T) -> String
    ): List<T> {
        val overrideById = customs.associateBy { idOf(it) }
        val builtInIds = builtIns.map { idOf(it) }.toSet()
        val pureCustomFirst = customs.filter { idOf(it) !in builtInIds }
        val mergedBuiltIns = builtIns.map { overrideById[idOf(it)] ?: it }
        return pureCustomFirst + mergedBuiltIns
    }

    // Legacy bilingual generator retained for compatibility
    suspend fun generateXRayCase(
        settings: UserSettings,
        topic: String,
        isRussian: Boolean
    ): Result<XRayCase> {
        val validTags = ArgumentationDataBank.tags.joinToString(", ") { it.id }
        val lang = if (isRussian) "Russian" else "English"
        val cleanTopic = topic.trim().ifBlank {
            if (isRussian) "переговоры, давление в переписке или спор на работе"
            else "negotiation pressure, messaging manipulation, or workplace debate"
        }

        val systemPrompt = """
            You design realistic, sharp Argumentation X-Ray exercises for NOESIS ($lang language).
            Output ONLY raw JSON matching this exact schema (no markdown fences):
            {
              "id": "ai_xray_<timestamp>",
              "titleRu": "short title",
              "titleEn": "short title",
              "contextRu": "1 concise sentence setting the scene",
              "contextEn": "1 concise sentence setting the scene",
              "segments": [
                {
                  "id": "s1",
                  "textRu": "natural sentence or clause",
                  "textEn": "natural sentence or clause",
                  "trapTagId": null or one of [$validTags],
                  "optionTagIds": [] if trapTagId is null else [4 unique valid tag IDs including trapTagId],
                  "explanationRu": "concise 1-2 sentence explanation",
                  "explanationEn": "concise 1-2 sentence explanation",
                  "counterMoveRu": "short cold counter-reply if trap else empty string",
                  "counterMoveEn": "short cold counter-reply if trap else empty string"
                }
              ],
              "isAiGenerated": true
            }
            Rules:
            - Create 5-6 flowing natural sentences forming one realistic message or speech.
            - Exactly 2 or 3 segments must be real manipulation/fallacy traps (valid trapTagId from list, 4 distinct optionTagIds including trapTagId).
            - The other 2-3 segments MUST be clean, legitimate neutral statements (trapTagId: null, optionTagIds: []).
        """.trimIndent()

        val userPrompt = "Generate 1 realistic high-IQ X-Ray case in $lang about: $cleanTopic"

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = true,
            temperature = 0.65,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        ).mapCatching { rawJson ->
            val parsed = json.decodeFromString<XRayCase>(rawJson)
            val validTagIds = ArgumentationDataBank.tags.map { it.id }.toSet()
            val sanitizedSegments = parsed.segments.mapIndexed { idx, seg ->
                val validTrap = seg.trapTagId?.takeIf { it in validTagIds }
                val opts = if (validTrap != null) {
                    val base = seg.optionTagIds.filter { it in validTagIds }.distinct().toMutableList()
                    if (validTrap !in base) base.add(0, validTrap)
                    for (fallback in ArgumentationDataBank.tags.map { it.id }) {
                        if (base.size >= 4) break
                        if (fallback !in base) base.add(fallback)
                    }
                    base.take(4).shuffled()
                } else emptyList()
                seg.copy(
                    id = seg.id.ifBlank { "s${idx + 1}" },
                    trapTagId = validTrap,
                    optionTagIds = opts
                )
            }
            if (sanitizedSegments.size < 3 || sanitizedSegments.none { it.trapTagId != null }) {
                error(if (isRussian) "ИИ вернул неполный кейс, попробуйте ещё раз." else "Incomplete AI case, please retry.")
            }
            parsed.copy(
                id = "ai_xray_${System.currentTimeMillis()}",
                segments = sanitizedSegments,
                isAiGenerated = true
            )
        }
    }

    // Live X-Ray Generation (anti-repeat + natural speech)
    suspend fun generateLiveXRayScenario(
        settings: UserSettings,
        topic: String,
        coveredTitles: List<String>,
        isRussian: Boolean
    ): Result<LiveXRayScenario> {
        val cleanTopic = topic.trim().ifBlank {
            if (isRussian) "переговоры, давление в коллективе, личные границы или сложный конфликт"
            else "negotiation pressure, workplace politics, personal boundaries, or conflict"
        }
        val avoid = coveredTitles.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(25)

        val systemPrompt = """
            You generate realistic, sharp Argumentation X-Ray messages/speeches for NOESIS.
            Output ONLY raw JSON matching:
            {
              "id": "xray_live_<timestamp>",
              "title": "short 3-5 word title",
              "context": "1 concise sentence setting the scene (who is speaking to whom)",
              "clauses": [
                "Sentence/clause 1",
                "Sentence/clause 2",
                "..."
              ]
            }
            Rules:
            - Produce 5 to 7 natural, flowing sentences forming ONE cohesive message or spoken monologue.
            - Embed 2 or 3 subtle real-life manipulations, guilt-trips, false frames, moving goalposts, or logical leaps mixed naturally among 2-4 clean, legitimate neutral statements.
            - No cartoon villains; make the manipulation plausible and realistic.
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("Topic focus: $cleanTopic")
            if (avoid.isNotEmpty()) {
                appendLine("DO NOT repeat or closely imitate these already-covered scenarios:")
                avoid.forEach { appendLine("- $it") }
            }
            appendLine("Create 1 completely new X-Ray case now.")
        }

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = true,
            temperature = 0.72,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        ).mapCatching { rawJson ->
            val parsed = json.decodeFromString<LiveXRayScenario>(rawJson)
            val cleanClauses = parsed.clauses.map { it.trim() }.filter { it.isNotBlank() }
            if (cleanClauses.size < 3) {
                error(if (isRussian) "ИИ вернул слишком короткий текст, попробуйте ещё раз." else "AI returned too few sentences, please retry.")
            }
            parsed.copy(
                id = "xray_live_${System.currentTimeMillis()}",
                title = parsed.title.trim().ifBlank { if (isRussian) "Сценарий ИИ" else "AI Scenario" },
                context = parsed.context.trim(),
                clauses = cleanClauses
            )
        }
    }

    // Live X-Ray Clause Analysis: explains WHY + HOW to behave & what to point out (no canned scripts!)
    suspend fun analyzeLiveXRayClause(
        settings: UserSettings,
        scenarioContext: String,
        fullText: String,
        selectedClause: String,
        userNote: String,
        isRussian: Boolean
    ): Result<LiveXRayVerdict> {
        val systemPrompt = """
            You are an elite strategic communication analyst for NOESIS X-Ray.
            The user clicked a specific sentence inside a message/monologue to analyze whether it contains manipulation, framing pressure, or a logical flaw.
            Output ONLY valid JSON:
            {
              "isManipulation": true or false,
              "tacticName": "short clear label of the tactic or 'Чистый факт / Neutral fact'",
              "whyExplanation": "2-3 crisp sentences explaining WHY this specific phrase is manipulative (the hidden shift, pressure, or logical gap) OR why it is legitimate and safe to accept.",
              "behavioralGuidance": "2-3 crisp sentences explaining HOW to behave in response and WHAT exact point/fact to bring up. Do NOT give a scripted theatrical quote to recite word-for-word; describe composure, tempo, boundary, and what to point out."
            }
            Also address the user's own hypothesis if they wrote one.
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("CONTEXT: $scenarioContext")
            appendLine("FULL TEXT:\n$fullText")
            appendLine("SELECTED CLAUSE TO ANALYZE:\n\"$selectedClause\"")
            if (userNote.isNotBlank()) {
                appendLine("USER HYPOTHESIS / COMMENT:\n$userNote")
            }
        }

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = true,
            temperature = 0.35,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        ).mapCatching { rawJson ->
            json.decodeFromString<LiveXRayVerdict>(rawJson)
        }
    }

    // Live Sparring Scenario Generator (anti-repeat)
    suspend fun generateLiveSparringOpening(
        settings: UserSettings,
        topic: String,
        coveredTitles: List<String>,
        isRussian: Boolean
    ): Result<LiveSparringOpening> {
        val cleanTopic = topic.trim().ifBlank {
            if (isRussian) "переговоры, защита границ, конфликт или давление"
            else "negotiation, boundary defense, pressure, or interpersonal conflict"
        }
        val avoid = coveredTitles.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(25)

        val systemPrompt = """
            You create realistic high-pressure Sparring (Frame Control) openings for NOESIS.
            Output ONLY raw JSON:
            {
              "id": "spar_live_<timestamp>",
              "title": "short 3-5 word title",
              "context": "1-2 crisp sentences setting the stakes and relationship",
              "opponentFirstLine": "1-3 punchy, realistic opening sentences from a pressuring/provocative opponent"
            }
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("Topic: $cleanTopic")
            if (avoid.isNotEmpty()) {
                appendLine("DO NOT repeat or closely mirror these already-covered sparring scenarios:")
                avoid.forEach { appendLine("- $it") }
            }
            appendLine("Generate 1 fresh, demanding sparring opening.")
        }

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = true,
            temperature = 0.72,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        ).mapCatching { rawJson ->
            val parsed = json.decodeFromString<LiveSparringOpening>(rawJson)
            if (parsed.opponentFirstLine.isBlank()) {
                error(if (isRussian) "ИИ не прислал первую реплику, попробуйте снова." else "Missing opening line, please retry.")
            }
            parsed.copy(
                id = "spar_live_${System.currentTimeMillis()}",
                title = parsed.title.trim().ifBlank { if (isRussian) "Спарринг ИИ" else "AI Sparring" },
                context = parsed.context.trim(),
                opponentFirstLine = parsed.opponentFirstLine.trim()
            )
        }
    }

    // Real-time Sparring Turn: supports BOTH direct words AND behavioral action notes!
    suspend fun runFreeSparringTurn(
        settings: UserSettings,
        scenarioTitle: String,
        scenarioContext: String,
        history: List<Pair<String, String>>, // ("opponent" | "user", text)
        userReply: String,
        currentInitiative: Int,
        turnNumber: Int,
        isRussian: Boolean
    ): Result<AiSparringTurnResult> {
        val systemPrompt = """
            You are a sharp, realistic real-time sparring opponent AND objective frame-control coach in NOESIS.
            IMPORTANT: The user's input may be EITHER direct spoken words OR a behavioral instruction describing how they act and what they point out (e.g., "I stay silent for 2 seconds and calmly point out the scope was never agreed"). Treat BOTH equally as valid real moves!
            Output ONLY valid JSON:
            {
              "initiativeDelta": integer from -25 to +25,
              "opponentReply": "1-3 crisp realistic in-character sentences directly reacting to what the user just said OR how they behaved",
              "tacticalCritique": "1-2 sharp sentences evaluating frame control: did the user keep composure, take the bait, over-justify, or shift the frame cleanly?",
              "strongerAlternative": "1 concise note on a stronger behavioral stance or exact angle to point out (do NOT write cringey robotic scripts)"
            }
            Scoring rules for initiativeDelta:
            - Penalize (-10 to -25) if user justifies defensively, apologizes for boundaries, gets angry/sarcastic, or rambles.
            - Reward (+8 to +25) if user ignores emotional bait, states calm criteria, uses clean silence/tempo, or redirects onto verifiable facts.
            - Stay realistic and tough; react specifically to the user's message rather than giving generic boilerplate.
        """.trimIndent()

        val transcript = buildString {
            appendLine("SCENARIO: $scenarioTitle")
            appendLine("CONTEXT: $scenarioContext")
            appendLine("TURN: $turnNumber / 6 | CURRENT INITIATIVE: $currentInitiative / 100")
            appendLine("HISTORY:")
            history.forEach { (role, text) ->
                appendLine("${role.uppercase()}: $text")
            }
            appendLine("USER MOVE (WORDS OR BEHAVIOR): $userReply")
        }

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = transcript,
            expectJson = true,
            temperature = 0.55,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        ).mapCatching { rawJson ->
            val res = json.decodeFromString<AiSparringTurnResult>(rawJson)
            res.copy(initiativeDelta = res.initiativeDelta.coerceIn(-25, 25))
        }
    }

    // Live Steelman Prompt Generator (anti-repeat)
    suspend fun generateLiveSteelmanPrompt(
        settings: UserSettings,
        topic: String,
        coveredTitles: List<String>,
        isRussian: Boolean
    ): Result<LiveSteelmanPrompt> {
        val cleanTopic = topic.trim().ifBlank {
            if (isRussian) "работа, отношения, деньги, переговоры или сложные решения"
            else "work, relationships, leverage, ethics, or hard decisions"
        }
        val avoid = coveredTitles.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(25)

        val systemPrompt = """
            You generate strong, nuanced, controversial opponent theses for NOESIS Steelman training.
            Output ONLY raw JSON:
            {
              "id": "steel_live_<timestamp>",
              "title": "short 3-5 word title",
              "opponentThesis": "2-3 crisp sentences stating a tough, plausible position the user disagrees with or feels tempted to dismiss."
            }
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("Topic: $cleanTopic")
            if (avoid.isNotEmpty()) {
                appendLine("DO NOT repeat or paraphrase these already-covered Steelman theses:")
                avoid.forEach { appendLine("- $it") }
            }
            appendLine("Generate 1 sharp, non-trivial Steelman prompt.")
        }

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = true,
            temperature = 0.72,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        ).mapCatching { rawJson ->
            val parsed = json.decodeFromString<LiveSteelmanPrompt>(rawJson)
            if (parsed.opponentThesis.isBlank()) {
                error(if (isRussian) "ИИ не прислал тезис, попробуйте ещё раз." else "Missing thesis, please retry.")
            }
            parsed.copy(
                id = "steel_live_${System.currentTimeMillis()}",
                title = parsed.title.trim().ifBlank { if (isRussian) "Тезис ИИ" else "AI Thesis" },
                opponentThesis = parsed.opponentThesis.trim()
            )
        }
    }

    suspend fun evaluateFreeSteelman(
        settings: UserSettings,
        thesis: String,
        userSteelman: String,
        userVulnerability: String,
        isRussian: Boolean
    ): Result<AiSteelmanVerdict> {
        val systemPrompt = """
            You are an elite critical-thinking evaluator for NOESIS Steelman training.
            Note: In the vulnerability / counter-move field, the user may write EITHER an analytical flaw OR describe how to behave and what exact weakness to point out. Evaluate both fairly.
            Output ONLY valid JSON:
            {
              "honestyScore": integer 0..100,
              "slippedIntoStrawman": boolean,
              "critique": "2-3 crisp sentences grading intellectual honesty of the Steelman and sharpness of the identified vulnerability / behavioral move",
              "masterSteelman": "1-2 sentences: the strongest, most charitable version of the opponent's thesis",
              "masterVulnerability": "1-2 sentences: the sharpest real structural assumption where even the Steelman breaks and how to calmly expose it"
            }
            Be intellectually honest and rigorous: flag subtle strawmanning or condescension even if polite.
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("OPPONENT THESIS: $thesis")
            appendLine("USER STEELMAN: $userSteelman")
            appendLine("USER IDENTIFIED VULNERABILITY / COUNTER-MOVE: $userVulnerability")
        }

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = true,
            temperature = 0.35,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        ).mapCatching { rawJson ->
            val v = json.decodeFromString<AiSteelmanVerdict>(rawJson)
            v.copy(honestyScore = v.honestyScore.coerceIn(0, 100))
        }
    }
}
