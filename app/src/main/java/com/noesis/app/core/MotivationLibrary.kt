package com.noesis.app.core

import kotlin.random.Random

/**
 * 84 sharp, non-cheesy Russian & English anti-mediocrity discipline directives
 * + celebration victory lines when the user completes real work.
 */
object MotivationLibrary {

    val quotesRu: List<String> = listOf(
        "Посмотри на толпу в метро: 95% людей сливают жизнь в чужую ленту на автопилоте. Пока они тупеют — ты строишь ум, который им недоступен.",
        "Прокрастинация — это налог на слабость. 25 минут реальной работы сейчас стоят дороже тысячи планов «с понедельника».",
        "Настоящее превосходство не кричит. Оно куётся в тишине: каждый день на шаг умнее, хладнокровнее и сильнее себя вчерашнего.",
        "Легко быть серой массой — достаточно просто закрыть это и открыть ленту. Вырваться вверх трудно, но именно за этим ты здесь.",
        "Твой мозг просит дешёвый дофамин, потому что привык к лёгкому. Переломи первые 5 минут — дальше пойдёт поток.",
        "Через год ты либо поблагодаришь себя за сегодняшние полчаса, либо снова будешь искать оправдания.",
        "Большинство людей никогда не узнают, на что способен их интеллект, потому что променяли концентрацию на ролики по 15 секунд.",
        "Дисциплина — это способность дать себе приказ и выполнить его, даже когда настроения ноль.",
        "Каждый пропущенный день делает твою волю тише. Каждый закрытый блок работы делает тебя опаснее и собраннее.",
        "Не жди вдохновения. Вдохновение приходит к тем, кто уже сел и начал разбираться.",
        "Пока кто-то спорит в комментариях, ты можешь за те же 40 минут освоить навык, который изменит твой уровень.",
        "Твоё внимание — самая дорогая валюта. Не отдавай его бесплатно алгоритмам, которые зарабатывают на твоей деградации.",
        "Если задача кажется тяжёлой — значит, именно в ней твой рост. Лёгкие дела оставляют тебя на месте.",
        "Серый человек ищет комфорт прямо сейчас. Сильный выбирает короткий дискомфорт ради долгого преимущества.",
        "Сегодня либо ты управляешь своим днём, либо твой телефон управляет тобой.",
        "Не нужно быть гением с рождения. Достаточно работать системно, пока остальные бросают на третий день.",
        "Каждый раз, когда ты выбираешь книгу, код или логику вместо скроллинга, разрыв между тобой и толпой растёт.",
        "Усталость часто бывает не от работы, а от бессмысленного шума в голове. Выключи шум — включи таймер.",
        "Сильные люди отличаются не отсутствием лени, а тем, что они действуют поперёк неё.",
        "Оцени свой день честно: в конце вечера ты будешь уважать себя или снова скажешь «завтра точно»?",
        "Одна решённая сложная задача сегодня меняет твой мозг сильнее, чем 10 часов видео «про саморазвитие».",
        "Не смотри, как живут другие. Строй свою голову так, чтобы через два года не узнать прежнего себя.",
        "Самоуважение не купишь — оно зарабатывается выполненными обещаниями самому себе.",
        "Пять минут честного старта убивают 90% сопротивления. Просто нажми «Старт».",
        "Если ты делаешь то же, что и все в вагоне метро, ты получишь ровно ту же жизнь, что и у них.",
        "Редкие результаты требуют редкой выдержки. Не разменивай свой потенциал на вечерний мусор.",
        "Ум — это мышца. Без нагрузки он мгновенно слабеет, даже если тебе кажется, что ты «и так умный».",
        "Твоя будущая версия смотрит на тебя прямо сейчас. Не подведи её из-за минутной слабости.",
        "Хаос в мыслях лечится одним: выбери одну конкретную задачу и доведи её до результата.",
        "Никто не придёт и не заставит тебя стать сильнее. Это полностью твоя игра.",
        "Сначала труд — потом удовольствие. Нарушишь порядок — получишь тревогу вместо отдыха.",
        "Самая дорогая иллюзия: «у меня ещё полно времени». Время уходит тихо, а привычки остаются навсегда.",
        "Один час глубокого фокуса без отвлечений равен целому дню рваной суеты.",
        "Не обманывай себя «подготовкой». Подготовка без практики — это красивая форма прокрастинации.",
        "Когда все расслабляются, именно в этот момент легче всего уйти в отрыв.",
        "Холодная голова и системность всегда побеждают хаотичный талант.",
        "Помни, зачем ты это начал: не ради галочки, а чтобы реально думать глубже и видеть на 3 хода вперёд.",
        "Каждое отложенное дело висит на психике гирей. Закрой хотя бы одно сейчас — станет легче дышать.",
        "Сила характера проверяется не на публике, а наедине с собой, когда никто не видит.",
        "Зажги серию сегодня. Не позволяй одной ленивой минуте обнулить твой ритм.",
        "Те, кто добиваются невозможного, просто не торгуются с собой по мелочам.",
        "Мозг ненавидит неопределённость, но обожает ясную цель и тикающий таймер.",
        "Выключи автопилот. Осознанное действие на 30 минут ценнее дня в тумане.",
        "Хочешь уважения мира — сначала добейся безоговорочного уважения от самого себя.",
        "Сомнения исчезают в действии. Сидя на месте, ты только кормишь тревогу.",
        "Стандарт большинства слишком низок. Ставь планку так, чтобы самому было интересно дотянуться.",
        "Твои привычки сегодня — это твоё лицо, речь и уровень решений через три года.",
        "Не жди идеальных условий. Идеальных условий не существует — есть только сегодняшний день.",
        "Заметь, как быстро проходит пустой час в YouTube и как гордо ощущается один честный час учёбы.",
        "Тот, кто умеет владеть своим вниманием, в XXI веке владеет почти всем.",
        "Проще всего найти причину ничего не делать. Труднее — сделать молча, без жалоб.",
        "Ты не обязан быть идеальным сегодня. Ты обязан не сдаться и сделать свой минимум.",
        "Пусть сегодняшние 30 минут станут кирпичом в фундамент, который никто не сможет сломать.",
        "Не копи знания в закладках — применяй их в деле прямо сейчас.",
        "Твоя дисциплина — твоя броня против посредственности.",
        "Сложные задачи сначала раздражают, потом закаляют, а потом становятся твоим главным оружием.",
        "Любая вершина состоит из скучных, упрямых ежедневных шагов.",
        "Спроси себя: это действие приближает меня к сильному человеку или откатывает назад?",
        "Меньше мыслей о том, как трудно — больше конкретных шагов по делу.",
        "Ты способен на в разы большее, чем твой текущий режим комфорта.",
        "Закрытая цель сегодня даёт чистую совесть и спокойный, по-настоящему вкусный отдых вечером.",
        "Не позволяй минутной скуке украсть у тебя годы роста.",
        "Сильный интеллект начинается с честности перед собой: где я реально работаю, а где просто трачу время?",
        "Даже 25 минут настоящей концентрации сегодня лучше идеального плана на завтра.",
        "Когда тяжело начать — просто договорись с собой на 10 минут. Останавливаться уже не захочется.",
        "Победа над собой в мелочах строит уверенность, которую чувствуют все вокруг.",
        "Сначала сделай шаг, который боишься откладывать — остальной день пойдёт легко.",
        "Не будь зрителем чужих успехов в экране. Становись автором своей силы.",
        "Твой огонь серии не горит сам по себе — зажги его делом прямо сейчас.",
        "Глубина ума рождается из тишины, упорства и отказа от дешёвых отвлечений.",
        "Если сегодня ты сделал чуть больше, чем вчера — ты уже обгоняешь почти всех.",
        "Никаких оправданий. Выбери цель, включи таймер и докажи себе, из чего ты сделан.",
        "Упорство без суеты ломает любые стены.",
        "Твоё время принадлежит тебе, а не рекомендательной ленте. Забери его обратно сейчас.",
        "Сделай сегодняшний день таким, чтобы вечером не было стыдно посмотреть на свой журнал."
    )

    val quotesEn: List<String> = listOf(
        "Look around on the subway: 95% drift on autopilot. While they scroll, build a mind they can't match.",
        "Procrastination is a tax on weakness. 25 minutes of real focus now beats a thousand plans for Monday.",
        "Quiet superiority is built daily: sharper logic, colder discipline, stronger than yesterday.",
        "Being average takes zero effort — just open the feed. Rising above takes friction. Choose it.",
        "Break the first 5 minutes of resistance and momentum takes over.",
        "Self-respect is earned strictly through kept promises to yourself.",
        "Discipline is giving yourself an order and executing it without waiting for mood.",
        "Your attention is your highest leverage. Stop donating it to endless feeds.",
        "One solved hard problem rewires your brain more than ten hours of self-help videos.",
        "Work first, rest cleanly second. Never invert the order."
    )

    val victoryLinesRu: List<String> = listOf(
        "Красавец! Ещё один шаг в отрыв от толпы.",
        "Огонь серии горит. Сильный день!",
        "Дело сделано — уважение к себе +1.",
        "Вот так куётся реальная дисциплина.",
        "Чистая работа. Мозг стал острее."
    )

    val victoryLinesEn: List<String> = listOf(
        "Solid work. One step further ahead.",
        "Streak flame lit. Keep the momentum.",
        "Promise kept. Respect earned."
    )

    fun pickDailyQuote(daySeed: Int, offset: Int, isRussian: Boolean): String {
        val list = if (isRussian) quotesRu else quotesEn
        val idx = Math.floorMod(daySeed * 7 + offset, list.size)
        return list[idx]
    }

    /**
     * True uniform random pick (never sequential), avoiding immediate repeat of [exclude].
     */
    fun pickRandomQuote(exclude: String? = null, isRussian: Boolean = true): String {
        val list = if (isRussian) quotesRu else quotesEn
        if (list.isEmpty()) return ""
        if (list.size == 1) return list[0]
        val candidates = if (exclude != null) list.filter { it != exclude } else list
        val pool = if (candidates.isNotEmpty()) candidates else list
        return pool[Random.nextInt(pool.size)]
    }

    fun parseCustomQuotes(raw: String): List<String> = raw
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .toList()

    fun pickQuoteForSettings(
        sourceMode: String,
        customRaw: String,
        exclude: String? = null,
        isRussian: Boolean = true
    ): String {
        val custom = parseCustomQuotes(customRaw)
        val builtIn = if (isRussian) quotesRu else quotesEn
        val pool = when (sourceMode) {
            "custom" -> custom.ifEmpty { builtIn }
            "mixed" -> (custom + builtIn).ifEmpty { builtIn }
            else -> builtIn
        }
        if (pool.isEmpty()) return ""
        if (pool.size == 1) return pool[0]
        val filtered = if (exclude != null) pool.filter { it != exclude } else pool
        val finalPool = filtered.ifEmpty { pool }
        return finalPool[Random.nextInt(finalPool.size)]
    }

    /**
     * Splits a directive into a calmer lead-in and a high-impact bold punchline
     * for editorial two-tone typography on Focus and Blocker screens.
     * Supports explicit user divider ` | ` in addition to automatic sentence detection.
     */
    fun splitQuoteLeadAndPunch(quote: String): Pair<String, String> {
        val trimmed = quote.trim()
        if (trimmed.isEmpty()) return "" to ""

        // Explicit custom divider ` | `
        val pipeIdx = trimmed.indexOf('|')
        if (pipeIdx > 0 && pipeIdx < trimmed.length - 1) {
            val lead = trimmed.substring(0, pipeIdx).trim()
            val punch = trimmed.substring(pipeIdx + 1).trim()
            if (punch.isNotEmpty()) return lead to punch
        }

        // Prefer splitting before the final sentence when there are 2+ sentences
        val sentenceSplits = listOf(". ", "? ", "! ")
            .map { delim -> trimmed.lastIndexOf(delim, startIndex = (trimmed.length - 3).coerceAtLeast(0)) }
            .filter { it > 14 && it < trimmed.length - 12 }
        val splitIdx = sentenceSplits.maxOrNull()
        if (splitIdx != null) {
            val lead = trimmed.substring(0, splitIdx + 1).trim()
            val punch = trimmed.substring(splitIdx + 2).trim()
            if (lead.isNotEmpty() && punch.isNotEmpty()) return lead to punch
        }

        // Otherwise split cleanly on em-dash or colon
        val dashIdx = trimmed.indexOf(" — ")
        if (dashIdx in 10 until (trimmed.length - 12)) {
            return trimmed.substring(0, dashIdx + 2).trim() to trimmed.substring(dashIdx + 3).trim()
        }
        val colonIdx = trimmed.indexOf(": ")
        if (colonIdx in 10 until (trimmed.length - 12)) {
            return trimmed.substring(0, colonIdx + 1).trim() to trimmed.substring(colonIdx + 2).trim()
        }

        return "" to trimmed
    }
}
