package com.noesis.app.feature.fieldops

import com.noesis.app.data.local.FieldMissionEntity

/**
 * 27 covert, socially natural, bilingual (RU + EN) Field Ops missions:
 * - Level 1 (OBSERVE): silent baseline reading & noticing without altering behavior
 * - Level 2 (MICRO): subtle, natural micro-shifts in pacing, phrasing, and pauses
 * - Level 3 (DYNAMICS): calm frame holding, boundary calibration, and steering group/1-on-1 tension
 * across 3 real-world contexts: LIVE, TEXT, SELF.
 */
object FieldOpsDataBank {

    const val LEVEL_OBSERVE = 1
    const val LEVEL_MICRO = 2
    const val LEVEL_DYNAMICS = 3

    const val CTX_LIVE = "LIVE"
    const val CTX_TEXT = "TEXT"
    const val CTX_SELF = "SELF"

    fun levelLabel(level: Int, isRussian: Boolean): String = when (level) {
        LEVEL_OBSERVE -> if (isRussian) "Наблюдение" else "Observation"
        LEVEL_MICRO -> if (isRussian) "Микро-ход" else "Micro-Influence"
        else -> if (isRussian) "Динамика" else "Dynamics"
    }

    fun levelShortBadge(level: Int, isRussian: Boolean): String = when (level) {
        LEVEL_OBSERVE -> if (isRussian) "I · Наблюдение" else "I · Observe"
        LEVEL_MICRO -> if (isRussian) "II · Микро-ход" else "II · Micro"
        else -> if (isRussian) "III · Динамика" else "III · Dynamics"
    }

    fun contextLabel(ctx: String, isRussian: Boolean): String = when (ctx) {
        CTX_LIVE -> if (isRussian) "Вживую" else "Live"
        CTX_TEXT -> if (isRussian) "Переписка" else "Messaging"
        else -> if (isRussian) "Самоконтроль" else "Self-Control"
    }

    fun defaultMissionEntities(): List<FieldMissionEntity> = listOf(
        // ==================== LEVEL 1: OBSERVE · LIVE ====================
        FieldMissionEntity(
            builtInKey = "fo_obs_live_1",
            level = LEVEL_OBSERVE,
            contextType = CTX_LIVE,
            titleRu = "Точка смены базовой линии",
            titleEn = "Baseline Shift Spotter",
            briefingRu = "В обычном разговоре запомни спокойную базовую манеру собеседника (темп речи, положение плеч, частоту жестов). Отметь точный момент и тему, на которой его темп или напряжение заметно меняются.",
            briefingEn = "In a normal conversation, note the other person's relaxed baseline (speaking pace, shoulders, gesture rhythm). Catch the exact topic where their tempo or tension shifts."
        ),
        FieldMissionEntity(
            builtInKey = "fo_obs_live_2",
            level = LEVEL_OBSERVE,
            contextType = CTX_LIVE,
            titleRu = "Карта статуса в группе",
            titleEn = "Group Gravity Map",
            briefingRu = "В компании от 3 человек молча проследи, на кого люди невольно смотрят первыми после шутки или спорного предложения. Зафиксируй, совпадает ли формальный лидер с реальным центром внимания.",
            briefingEn = "In a group of 3+, quietly notice who people glance at first right after a joke or a bold suggestion. Note whether the formal leader matches the real center of gravity."
        ),
        FieldMissionEntity(
            builtInKey = "fo_obs_live_3",
            level = LEVEL_OBSERVE,
            contextType = CTX_LIVE,
            titleRu = "Индикатор «на словах да»",
            titleEn = "Polite Yes vs True Yes",
            briefingRu = "Поймай момент, когда кто-то формально соглашается, но выдает микро-сопротивление: затянутый выдох, отведение взгляда в сторону, размытое «посмотрим / постараюсь». Не комментируй — просто зафиксируй маркер.",
            briefingEn = "Catch a moment when someone agrees verbally while leaking micro-resistance: a slow exhale, brief gaze drop, or vague 'we'll see'. Don't call it out — just log the cue."
        ),

        // ==================== LEVEL 1: OBSERVE · TEXT ====================
        FieldMissionEntity(
            builtInKey = "fo_obs_text_1",
            level = LEVEL_OBSERVE,
            contextType = CTX_TEXT,
            titleRu = "Рентген паузы и длины",
            titleEn = "Cadence & Length Signal",
            briefingRu = "Проанализируй одну важную переписку за день: как меняется длина сообщений и скорость ответа собеседника, когда речь заходит об обязательствах, деньгах или конкретных сроках.",
            briefingEn = "Audit one important chat thread today: notice how message length and response latency shift the moment the topic turns to commitments, money, or firm deadlines."
        ),
        FieldMissionEntity(
            builtInKey = "fo_obs_text_2",
            level = LEVEL_OBSERVE,
            contextType = CTX_TEXT,
            titleRu = "Охота на скрытый подтекст",
            titleEn = "Hidden Ask Detector",
            briefingRu = "Найди в чатах сообщение, в котором человек не просит напрямую, а жалуется, намекает или давит мягкой оценкой. Сформулируй для себя в одном предложении, чего именно он добивается.",
            briefingEn = "Spot a message where someone avoids a direct request and uses venting, hinting, or subtle framing instead. Translate their real unstated objective into one crisp sentence."
        ),
        FieldMissionEntity(
            builtInKey = "fo_obs_text_3",
            level = LEVEL_OBSERVE,
            contextType = CTX_TEXT,
            titleRu = "Слова-маркеры защиты",
            titleEn = "Defensive Language Audit",
            briefingRu = "Заметь в переписке слова-щиты («просто», «вообще-то», «я же говорил», лишние скобки и оправдания) — у собеседника или у себя. Запиши, какая именно фраза запустила защиту.",
            briefingEn = "Spot verbal armor in chat ('just', 'actually', 'as I said', extra justifications) in either person. Record the exact trigger line that caused the defensive shift."
        ),

        // ==================== LEVEL 1: OBSERVE · SELF ====================
        FieldMissionEntity(
            builtInKey = "fo_obs_self_1",
            level = LEVEL_OBSERVE,
            contextType = CTX_SELF,
            titleRu = "Поймать импульс оправдаться",
            titleEn = "Catch the Justification Reflex",
            briefingRu = "Отследи первый момент за день, когда в ответ на вопрос, критику или косой взгляд внутри поднялось желание срочно объясниться. Почувствуй это телесно, прежде чем ответить.",
            briefingEn = "Catch the first moment today when a question, critique, or glance triggers an urge to over-explain yourself. Notice the physical impulse before speaking."
        ),
        FieldMissionEntity(
            builtInKey = "fo_obs_self_2",
            level = LEVEL_OBSERVE,
            contextType = CTX_SELF,
            titleRu = "Фиксация эмоционального крючка",
            titleEn = "Adrenaline Hook Log",
            briefingRu = "Когда чья-то фраза или новость задела самолюбие или вызвала раздражение, мысленно назови механизм за 3 секунды: «удар по статусу», «страх упустить», «навязанная спешка».",
            briefingEn = "When a remark or event irritates you, silently label the mechanism within 3 seconds: 'status threat', 'scarcity hook', or 'artificial urgency'."
        ),
        FieldMissionEntity(
            builtInKey = "fo_obs_self_3",
            level = LEVEL_OBSERVE,
            contextType = CTX_SELF,
            titleRu = "Аудит автопилота в разговоре",
            titleEn = "Conversational Autopilot Check",
            briefingRu = "После одной живой беседы честно проверь: сколько процентов времени ты действительно слушал, а сколько — мысленно готовил собственную реплику, чтобы выглядеть умнее.",
            briefingEn = "After one live conversation, audit honestly: what share of the time were you genuinely observing versus rehearsing your next line to sound sharp?"
        ),

        // ==================== LEVEL 2: MICRO · LIVE ====================
        FieldMissionEntity(
            builtInKey = "fo_mic_live_1",
            level = LEVEL_MICRO,
            contextType = CTX_LIVE,
            titleRu = "Спокойная пауза 2 секунды",
            titleEn = "The Calm 2-Second Pause",
            briefingRu = "Когда собеседник закончит важную мысль или задаст острый вопрос, выдержи спокойную естественную паузу 2 секунды с ровным взглядом, прежде чем ответить. Посмотри, добавит ли он ещё правды.",
            briefingEn = "When someone finishes an important point or asks a sharp question, hold a relaxed 2-second pause with steady eye contact before replying. Watch if they reveal extra detail."
        ),
        FieldMissionEntity(
            builtInKey = "fo_mic_live_2",
            level = LEVEL_MICRO,
            contextType = CTX_LIVE,
            titleRu = "Зеркало последних трёх слов",
            titleEn = "Three-Word Mirror",
            briefingRu = "В нужный момент естественно повтори последние 2–3 ключевых слова собеседника с лёгкой вопросительной интонацией и замолчи. Дай ему самому раскрыть скрытый мотив или деталь.",
            briefingEn = "At a natural point, calmly repeat the last 2–3 key words the other person used with a gentle upward inflection, then stay silent. Let them unpack the real detail."
        ),
        FieldMissionEntity(
            builtInKey = "fo_mic_live_3",
            level = LEVEL_MICRO,
            contextType = CTX_LIVE,
            titleRu = "Замедление темпа на 15%",
            titleEn = "Downshift Cadence by 15%",
            briefingRu = "В суетливом или слегка напряжённом разговоре мягко замедли темп своей речи примерно на 15% и опусти интонацию в конце фраз. Проследи, перестроится ли ритм собеседника под тебя.",
            briefingEn = "In a rushed or slightly tense exchange, deliberately slow your vocal cadence by ~15% and land sentences downward. Notice if the other person's tempo syncs to yours."
        ),

        // ==================== LEVEL 2: MICRO · TEXT ====================
        FieldMissionEntity(
            builtInKey = "fo_mic_text_1",
            level = LEVEL_MICRO,
            contextType = CTX_TEXT,
            titleRu = "Ответ без лишних извинений",
            titleEn = "Zero-Hedge Reply",
            briefingRu = "Напиши одно деловое или организационное сообщение, полностью вычистив из него слова-умягчители («извини за беспокойство», «если не сложно», «просто хотел»). Оставь уважительную ясность и конкретику.",
            briefingEn = "Send one practical message after stripping every unnecessary hedge ('sorry to bother', 'just wondering', 'if that's okay'). Keep warm respect with clean precision."
        ),
        FieldMissionEntity(
            builtInKey = "fo_mic_text_2",
            level = LEVEL_MICRO,
            contextType = CTX_TEXT,
            titleRu = "Конкретика вместо размытости",
            titleEn = "Two-Slot Proposal",
            briefingRu = "Вместо открытого «когда тебе удобно?» предложи два конкретных варианта времени или решения в одном коротком сообщении. Посмотри, насколько быстрее закроется вопрос.",
            briefingEn = "Instead of an open 'when works for you?', propose two concrete time slots or options in one crisp message. Note how much faster the thread resolves."
        ),
        FieldMissionEntity(
            builtInKey = "fo_mic_text_3",
            level = LEVEL_MICRO,
            contextType = CTX_TEXT,
            titleRu = "Отложенный холодный ответ",
            titleEn = "10-Minute Cool Buffer",
            briefingRu = "На сообщение, которое вызывает эмоцию или спешку, не отвечай сразу: выдержи минимум 10 минут, перечитай без эмоций и сократи свой черновик ответа вдвое.",
            briefingEn = "When a text sparks emotion or urgency, wait at least 10 minutes before replying. Re-read coolly and cut your draft length in half before sending."
        ),

        // ==================== LEVEL 2: MICRO · SELF ====================
        FieldMissionEntity(
            builtInKey = "fo_mic_self_1",
            level = LEVEL_MICRO,
            contextType = CTX_SELF,
            titleRu = "Физиологический сброс за 1 цикл",
            titleEn = "Single-Cycle Physiological Sigh",
            briefingRu = "Перед важным звонком, встречей или сложным разговором незаметно сделай двойной вдох носом и длинный плавный выдох. Зафиксируй изменение ясности в первые 30 секунд беседы.",
            briefingEn = "Right before an important call or tense talk, take one discreet double-inhale through the nose followed by a long slow exhale. Track your composure during the first 30 seconds."
        ),
        FieldMissionEntity(
            builtInKey = "fo_mic_self_2",
            level = LEVEL_MICRO,
            contextType = CTX_SELF,
            titleRu = "Отказ от пустого спора",
            titleEn = "Decline Low-ROI Debate",
            briefingRu = "Когда услышишь мелкую неточность или провокационное мнение, победа над которым ничего тебе не даст, осознанно не поправляй человека. Сохрани энергию и понаблюдай за его ходом мысли.",
            briefingEn = "When you hear a minor inaccuracy where winning brings zero real upside, deliberately resist correcting it. Conserve focus and observe how their reasoning unfolds."
        ),
        FieldMissionEntity(
            builtInKey = "fo_mic_self_3",
            level = LEVEL_MICRO,
            contextType = CTX_SELF,
            titleRu = "Чёткое «нет» без сочинения причин",
            titleEn = "Clean Boundary Without Excuses",
            briefingRu = "На одну неудобную мелкую просьбу откажи вежливо и коротко — без придуманных оправданий и длинных объяснений («Сегодня не смогу, давай вернёмся к этому в четверг»).",
            briefingEn = "Turn down one inconvenient minor request politely and crisply without inventing excuses ('I can't take that on today; let's revisit Thursday')."
        ),

        // ==================== LEVEL 3: DYNAMICS · LIVE ====================
        FieldMissionEntity(
            builtInKey = "fo_dyn_live_1",
            level = LEVEL_DYNAMICS,
            contextType = CTX_LIVE,
            titleRu = "Калиброванный вопрос «Как?»",
            titleEn = "Calibrated 'How' Redirect",
            briefingRu = "Когда на тебя перекладывают неудобное условие или нереалистичный срок, вместо спора и защиты спокойно спроси: «Как именно ты видишь реализацию этого без потери качества?» и держи паузу.",
            briefingEn = "When handed an unreasonable constraint or deadline, skip defending and calmly ask: 'How do you see us hitting that without breaking quality?' Then hold silence."
        ),
        FieldMissionEntity(
            builtInKey = "fo_dyn_live_2",
            level = LEVEL_DYNAMICS,
            contextType = CTX_LIVE,
            titleRu = "Назвать напряжение вслух",
            titleEn = "Tactical Emotion Labeling",
            briefingRu = "Если в разговоре повисла невысказанная настороженность или раздражение, спокойно и без обвинения озвучь это в третьем лице: «Похоже, сейчас есть сомнение насчёт...». Проследи, как спадёт защита.",
            briefingEn = "If unspoken friction hangs in a conversation, name it neutrally without blame: 'It seems like there's some hesitation around...' Watch how quickly defensiveness drops."
        ),
        FieldMissionEntity(
            builtInKey = "fo_dyn_live_3",
            level = LEVEL_DYNAMICS,
            contextType = CTX_LIVE,
            titleRu = "Перевод из эмоций в критерии",
            titleEn = "Pivot from Heat to Criteria",
            briefingRu = "В споре или обсуждении, где собеседник уходит в эмоции или обобщения («всегда / никто»), мягко верни разговор к измеримому факту: «Давай сверим по двум конкретным пунктам...».",
            briefingEn = "When a debate drifts into heat or absolutes ('always / never'), steer smoothly back to objective criteria: 'Let's anchor this on two concrete facts...'"
        ),

        // ==================== LEVEL 3: DYNAMICS · TEXT ====================
        FieldMissionEntity(
            builtInKey = "fo_dyn_text_1",
            level = LEVEL_DYNAMICS,
            contextType = CTX_TEXT,
            titleRu = "Игнор крючка — ответ по сути",
            titleEn = "Strip the Bait, Answer the Core",
            briefingRu = "Если в сообщении смешаны деловой вопрос и пассивно-агрессивная колкость, полностью проигнорируй колкость и дай предельно ясный, ровный ответ исключительно на деловую часть.",
            briefingEn = "When a message mixes a real question with a passive-aggressive jab, completely ignore the jab and respond crisply and calmly only to the substantive core."
        ),
        FieldMissionEntity(
            builtInKey = "fo_dyn_text_2",
            level = LEVEL_DYNAMICS,
            contextType = CTX_TEXT,
            titleRu = "Письменная фиксация договорённости",
            titleEn = "Anchor the Agreement in Writing",
            briefingRu = "После устного или запутанного обсуждения отправь короткое 3-строчное резюме («Итог: 1..., 2..., срок... Если всё верно — работаем»). Так ты мягко закрепляешь рамку и исключаешь сдвиг правил.",
            briefingEn = "After a messy chat or verbal talk, send a crisp 3-line summary ('Recap: 1..., 2..., deadline... Let me know if anything's off'). You anchor the frame and prevent goalposts moving."
        ),
        FieldMissionEntity(
            builtInKey = "fo_dyn_text_3",
            level = LEVEL_DYNAMICS,
            contextType = CTX_TEXT,
            titleRu = "Снятие ложного цейтнота",
            titleEn = "Defuse Artificial Urgency",
            briefingRu = "Когда в переписке давят «нужно прямо сейчас», спокойно верни контроль над временем: «Я изучу детали и дам точный ответ завтра в 12:00. Если решение требуется сию минуту, мой ответ — нет».",
            briefingEn = "When pressured in chat for an instant yes, reclaim the clock calmly: 'I'll review and give you a solid answer tomorrow at noon. If you need an answer right this minute, it's no.'"
        ),

        // ==================== LEVEL 3: DYNAMICS · SELF ====================
        FieldMissionEntity(
            builtInKey = "fo_dyn_self_1",
            level = LEVEL_DYNAMICS,
            contextType = CTX_SELF,
            titleRu = "Пре-мортем перед сложным шагом",
            titleEn = "2-Minute Pre-Mortem",
            briefingRu = "Перед важной встречей, переговорами или решением письменно за 2 минуты назови 2 наиболее вероятных сценария провала и один готовый спокойный ответ на каждый.",
            briefingEn = "Before a high-stakes meeting or choice, spend 2 minutes listing the 2 most likely ways it could go sideways and one pre-planned calm move for each."
        ),
        FieldMissionEntity(
            builtInKey = "fo_dyn_self_2",
            level = LEVEL_DYNAMICS,
            contextType = CTX_SELF,
            titleRu = "Холодный выход из тупика",
            titleEn = "Graceful Exit From Deadlock",
            briefingRu = "Если разговор зашёл по кругу и стороны перестали слышать друг друга, первым спокойно закрой цикл без победы ради эго («Сейчас мы не сдвинем это — вернёмся со свежей головой завтра»).",
            briefingEn = "When a discussion loops with zero progress, be the first to close it cleanly without ego ('We're circling right now — let's pick this up fresh tomorrow')."
        ),
        FieldMissionEntity(
            builtInKey = "fo_dyn_self_3",
            level = LEVEL_DYNAMICS,
            contextType = CTX_SELF,
            titleRu = "Нулевая реактивность на проигрыш",
            titleEn = "Zero-Tilt Error Response",
            briefingRu = "Столкнувшись с собственной ошибкой или отказом, убери любое оправдание и самокритику на публику: зафиксируй факт, назови корректирующее действие и двигайся дальше ровным тоном.",
            briefingEn = "When facing your own mistake or rejection, cut both excuses and dramatic self-criticism: state the fact, state the fix, and keep moving in an even tone."
        )
    )
}
