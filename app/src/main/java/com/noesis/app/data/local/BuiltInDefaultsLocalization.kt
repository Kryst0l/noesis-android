package com.noesis.app.data.local

data class BuiltInShortcutSpec(
    val key: String,
    val colorKey: String,
    val accentKey: String,
    val titleRu: String,
    val titleEn: String,
    val promptRu: String,
    val promptEn: String
)

data class BuiltInGoalSpec(
    val key: String,
    val titleRu: String,
    val titleEn: String,
    val detailsRu: String,
    val detailsEn: String,
    val kind: String,
    val isRoutine: Boolean,
    val targetMinutes: Int,
    val isPinned: Boolean,
    val colorKey: String
)

object BuiltInDefaultsLocalization {

    val neutralShortcuts = listOf(
        BuiltInShortcutSpec(
            key = "neutral_strategy",
            colorKey = "blue",
            accentKey = "strategy",
            titleRu = "Разбор ситуации и стратегия",
            titleEn = "Strategic Situation Analysis",
            promptRu = "Разбери мою ситуацию системно: выдели реальные интересы сторон, скрытые ограничения, риски второго порядка и предложи 3 конкретных шага с оценкой последствий. Если не хватает вводных, сначала задай 3 точных вопроса.",
            promptEn = "Analyze my situation systematically: identify core incentives, hidden constraints, second-order risks, and propose 3 concrete moves with tradeoffs. Ask 3 clarifying questions first if key context is missing."
        ),
        BuiltInShortcutSpec(
            key = "neutral_logic",
            colorKey = "violet",
            accentKey = "cyber",
            titleRu = "Задача на логику и мышление",
            titleEn = "Logic & Reasoning Challenge",
            promptRu = "Дай мне одну глубокую задачу на логику, инварианты или принятие решений при неполной информации. Не пиши ответ сразу — жди моего хода мысли и при необходимости давай только короткую наводящую подсказку.",
            promptEn = "Give me one non-trivial problem in logic, invariants, or decision-making under uncertainty. Do not reveal the solution yet — wait for my reasoning and give only a brief Socratic hint if needed."
        ),
        BuiltInShortcutSpec(
            key = "neutral_practice",
            colorKey = "emerald",
            accentKey = "chess",
            titleRu = "Практикум и строгий разбор",
            titleEn = "Hands-On Drill & Critique",
            promptRu = "Проведи со мной практическую тренировку по теме, которую я назову: дай задание на 20–30 минут без готового шаблона, а затем строго разбери моё решение и укажи на слабые места.",
            promptEn = "Run an active 20–30 minute practical exercise on the topic I name without giving away boilerplate, then rigorously critique my solution and highlight blind spots."
        )
    )

    val defaultGoalSpecs = listOf(
        BuiltInGoalSpec(
            key = "goal_prog",
            titleRu = "Программирование",
            titleEn = "Programming",
            detailsRu = "Код и архитектура без копипасты",
            detailsEn = "Code and architecture without copy-paste",
            kind = "ASPIRATION",
            isRoutine = false,
            targetMinutes = 45,
            isPinned = true,
            colorKey = "blue"
        ),
        BuiltInGoalSpec(
            key = "goal_eng",
            titleRu = "Английский язык",
            titleEn = "English Practice",
            detailsRu = "Чтение, аудирование и фразы",
            detailsEn = "Reading, listening and active phrases",
            kind = "ASPIRATION",
            isRoutine = false,
            targetMinutes = 37,
            isPinned = true,
            colorKey = "emerald"
        ),
        BuiltInGoalSpec(
            key = "goal_algo",
            titleRu = "Алгоритмы и логика",
            titleEn = "Algorithms & Logic",
            detailsRu = "Задачи, инварианты и дедукция",
            detailsEn = "Problems, invariants and structured logic",
            kind = "ASPIRATION",
            isRoutine = false,
            targetMinutes = 37,
            isPinned = false,
            colorKey = "violet"
        ),
        BuiltInGoalSpec(
            key = "goal_shower",
            titleRu = "Холодный душ",
            titleEn = "Cold Shower",
            detailsRu = "",
            detailsEn = "",
            kind = "ASPIRATION",
            isRoutine = true,
            targetMinutes = 5,
            isPinned = false,
            colorKey = "cyan"
        ),
        BuiltInGoalSpec(
            key = "goal_daily",
            titleRu = "Разобрать важные дела",
            titleEn = "Sort Out Priority Tasks",
            detailsRu = "",
            detailsEn = "",
            kind = "DAILY",
            isRoutine = false,
            targetMinutes = 15,
            isPinned = false,
            colorKey = "amber"
        )
    )

    private val shortcutsByKey = neutralShortcuts.associateBy { it.key }
    private val goalsByKey = defaultGoalSpecs.associateBy { it.key }

    private val legacySeedTitles = setOf(
        "Дедукция и просчёт (стиль L / Лайта)",
        "Олимпиадная задача на логику",
        "Просчёт людей и переговоров",
        "Ментор по программированию"
    )

    fun isLegacyAnimeOrUneditedSeed(entity: GeminiShortcutEntity): Boolean {
        val t = entity.title.trim()
        val p = entity.promptText
        return t in legacySeedTitles ||
            p.contains("Ягами Лайта", ignoreCase = true) ||
            p.contains("Yagami Light", ignoreCase = true) ||
            p.contains("стиль L", ignoreCase = true)
    }

    fun defaultShortcutEntities(): List<GeminiShortcutEntity> = neutralShortcuts.mapIndexed { idx, spec ->
        GeminiShortcutEntity(
            title = spec.titleEn,
            subtitle = "",
            promptText = spec.promptEn,
            chatUrl = "",
            accentKey = spec.accentKey,
            sortOrder = idx,
            builtInKey = spec.key,
            colorKey = spec.colorKey
        )
    }

    fun defaultGoalEntities(): List<PlannerGoalEntity> = defaultGoalSpecs.mapIndexed { idx, spec ->
        PlannerGoalEntity(
            title = spec.titleEn,
            details = spec.detailsEn,
            category = if (spec.isRoutine) "Habit" else if (spec.kind == "DAILY") "Today" else "Growth",
            targetMinutes = spec.targetMinutes,
            isPinned = spec.isPinned,
            kind = spec.kind,
            isRoutine = spec.isRoutine,
            colorKey = spec.colorKey,
            sortOrder = idx,
            builtInKey = spec.key
        )
    }

    fun resolvedShortcutSpec(entity: GeminiShortcutEntity): BuiltInShortcutSpec? {
        if (entity.builtInKey.isNotBlank()) return shortcutsByKey[entity.builtInKey]
        return neutralShortcuts.firstOrNull {
            entity.title.trim() == it.titleRu || entity.title.trim() == it.titleEn
        }
    }

    fun resolvedGoalSpec(entity: PlannerGoalEntity): BuiltInGoalSpec? {
        if (entity.builtInKey.isNotBlank()) return goalsByKey[entity.builtInKey]
        return defaultGoalSpecs.firstOrNull {
            (entity.title.trim() == it.titleRu || entity.title.trim() == it.titleEn) &&
                (entity.details.trim().isEmpty() || entity.details.trim() == it.detailsRu || entity.details.trim() == it.detailsEn)
        }
    }
}

fun GeminiShortcutEntity.localizedTitle(isRu: Boolean): String {
    val spec = BuiltInDefaultsLocalization.resolvedShortcutSpec(this) ?: return title
    return if (isRu) spec.titleRu else spec.titleEn
}

fun GeminiShortcutEntity.localizedPrompt(isRu: Boolean): String {
    val spec = BuiltInDefaultsLocalization.resolvedShortcutSpec(this) ?: return promptText
    return if (isRu) spec.promptRu else spec.promptEn
}

fun GeminiShortcutEntity.resolvedColorKey(): String {
    if (colorKey.isNotBlank()) return colorKey
    return when (accentKey.lowercase()) {
        "strategy" -> "blue"
        "cyber" -> "cyan"
        "eq" -> "teal"
        "chess" -> "emerald"
        "memory" -> "indigo"
        "focus" -> "amber"
        else -> "blue"
    }
}

fun PlannerGoalEntity.localizedTitle(isRu: Boolean): String {
    val spec = BuiltInDefaultsLocalization.resolvedGoalSpec(this) ?: return title
    return if (isRu) spec.titleRu else spec.titleEn
}

fun PlannerGoalEntity.localizedDetails(isRu: Boolean): String {
    val spec = BuiltInDefaultsLocalization.resolvedGoalSpec(this) ?: return details
    return if (isRu) spec.detailsRu else spec.detailsEn
}
