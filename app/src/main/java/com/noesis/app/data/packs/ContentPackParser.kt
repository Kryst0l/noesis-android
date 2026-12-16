package com.noesis.app.data.packs

import com.noesis.app.data.local.ContentPackEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Parses, validates, and builds JSON templates for locally imported & BYOK-generated deep content packs.
 */
object ContentPackParser {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
        encodeDefaults = true
    }

    sealed class ParseResult {
        data class Success(val pack: NoesisContentPack, val entity: ContentPackEntity) : ParseResult()
        data class Failure(val errorMessage: String) : ParseResult()
    }

    fun parsePack(rawJson: String, source: String = "FILE_IMPORT"): ParseResult {
        return try {
            val cleaned = stripMarkdownFences(rawJson)
            val pack = json.decodeFromString<NoesisContentPack>(cleaned)
            val totalItems = pack.dossiers.size +
                pack.gameTheorySims.size +
                pack.eqDialogues.size +
                pack.ctfChains.size +
                pack.olympiadProblems.size +
                pack.memoryTexts.size

            if (totalItems == 0) {
                return ParseResult.Failure("JSON валиден, но не содержит кейсов (dossiers, gameTheorySims, eqDialogues, ctfChains, olympiadProblems или memoryTexts).")
            }

            val detectedModule = when {
                pack.dossiers.isNotEmpty() && totalItems == pack.dossiers.size -> "dossier"
                pack.gameTheorySims.isNotEmpty() && totalItems == pack.gameTheorySims.size -> "gametheory"
                pack.eqDialogues.isNotEmpty() && totalItems == pack.eqDialogues.size -> "eq_dialogue"
                pack.ctfChains.isNotEmpty() && totalItems == pack.ctfChains.size -> "ctf_chain"
                pack.olympiadProblems.isNotEmpty() && totalItems == pack.olympiadProblems.size -> "olympiad"
                pack.memoryTexts.isNotEmpty() && totalItems == pack.memoryTexts.size -> "memory"
                else -> "mixed"
            }

            val safeId = pack.packId.ifBlank { "pack_${UUID.randomUUID().toString().take(8)}" }
            val entity = ContentPackEntity(
                packId = safeId,
                name = pack.name.ifBlank { "Импортированный пак ($totalItems)" },
                description = pack.description.ifBlank { "Пользовательский локальный JSON-пак" },
                moduleType = detectedModule,
                version = pack.version,
                source = source,
                itemsCount = totalItems,
                rawJson = cleaned
            )
            ParseResult.Success(pack.copy(packId = safeId), entity)
        } catch (e: Exception) {
            ParseResult.Failure("Ошибка парсинга JSON: ${e.message?.take(160) ?: "некорректная структура"}")
        }
    }

    fun decodeStoredPack(rawJson: String): NoesisContentPack? = try {
        json.decodeFromString<NoesisContentPack>(rawJson)
    } catch (_: Exception) {
        null
    }

    fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("```")) {
            val firstNewline = trimmed.indexOf('\n')
            val lastFence = trimmed.lastIndexOf("```")
            if (firstNewline > 0 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim()
            }
        }
        return trimmed
    }

    /**
     * Extracts a clean JSON object from any LLM / reasoning model output:
     * strips <think>...</think> blocks, removes markdown fences, and slices the outer {...}.
     */
    fun extractJsonObject(raw: String): String {
        val noThink = raw.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
        val unfenced = stripMarkdownFences(noThink)
        val firstBrace = unfenced.indexOf('{')
        val lastBrace = unfenced.lastIndexOf('}')
        return if (firstBrace >= 0 && lastBrace > firstBrace) {
            unfenced.substring(firstBrace, lastBrace + 1).trim()
        } else {
            unfenced
        }
    }

    /**
     * Generates a clean reference JSON template users can copy into any LLM to author huge custom packs.
     */
    fun buildReferenceTemplateJson(): String {
        val sample = NoesisContentPack(
            packId = "custom_pack_01",
            name = "Мой глубокий пак расследований",
            description = "Шаблон для импорта в NOESIS: поддерживаются dossiers, gameTheorySims, eqDialogues, ctfChains, olympiadProblems, memoryTexts.",
            version = "1.0",
            dossiers = listOf(
                CaseDossier(
                    id = "custom_dossier_1",
                    code = "CASE-X01",
                    title = "Пример: Подмена отчёта",
                    estimatedMinutes = 25,
                    difficultyElo = 1450,
                    briefing = "Опишите контекст дела на 4-6 предложений...",
                    timeline = listOf(
                        EvidenceItem("TL-01", "18:10", "Камера холла", "Выход директора", "Подробное наблюдение...", isNoise = false),
                        EvidenceItem("TL-02", "18:22", "Охрана", "Доставка пиццы", "Информационный шум...", isNoise = true)
                    ),
                    suspects = listOf(
                        SuspectProfile("S-1", "Имя Фамилия", "Должность", "Мотив...", "Показания...", "Алиби...", "Наблюдение...")
                    ),
                    commsAndLogs = listOf(
                        EvidenceItem("LOG-01", "18:15", "VPN-сервер", "Вход из внутренней сети", "Строка лога...", isNoise = false)
                    ),
                    documents = listOf(
                        EvidenceItem("DOC-01", "18:00", "Бухгалтерия", "Акт сверки", "Содержимое документа...", isNoise = false)
                    ),
                    culpritOptions = listOf("Имя Фамилия", "Подозреваемый Б"),
                    correctCulprit = "Имя Фамилия",
                    methodOptions = listOf("Метод А", "Метод Б"),
                    correctMethod = "Метод А",
                    motiveOptions = listOf("Мотив А", "Мотив Б"),
                    correctMotive = "Мотив А",
                    keyContradictionIds = listOf("TL-01", "LOG-01"),
                    keyContradictionHint = "Сравните время выхода и VPN-сессию.",
                    masterReconstruction = "Полный разбор причинно-следственной цепочки..."
                )
            )
        )
        return json.encodeToString(sample)
    }
}
