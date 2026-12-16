package com.noesis.app.feature.argumentation

import kotlinx.serialization.Serializable

data class ManipulationTag(
    val id: String,
    val labelRu: String,
    val labelEn: String
)

@Serializable
data class XRaySegment(
    val id: String,
    val textRu: String,
    val textEn: String,
    val trapTagId: String? = null, // null => clean legitimate statement
    val optionTagIds: List<String> = emptyList(),
    val explanationRu: String = "",
    val explanationEn: String = "",
    val counterMoveRu: String = "",
    val counterMoveEn: String = ""
)

@Serializable
data class XRayCase(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val contextRu: String,
    val contextEn: String,
    val segments: List<XRaySegment>,
    val isAiGenerated: Boolean = false
)

@Serializable
data class SparringOption(
    val id: String,
    val strategyLabelRu: String,
    val strategyLabelEn: String,
    val textRu: String,
    val textEn: String,
    val initiativeDelta: Int,
    val opponentReactionRu: String,
    val opponentReactionEn: String,
    val coachNoteRu: String,
    val coachNoteEn: String
)

@Serializable
data class SparringTurn(
    val turnNumber: Int,
    val opponentLineRu: String,
    val opponentLineEn: String,
    val cueRu: String,
    val cueEn: String,
    val options: List<SparringOption>
)

@Serializable
data class SparringScenario(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val contextRu: String,
    val contextEn: String,
    val opponentRoleRu: String,
    val opponentRoleEn: String,
    val initialInitiative: Int = 45,
    val turns: List<SparringTurn>
)

@Serializable
data class SteelmanCase(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val speakerContextRu: String,
    val speakerContextEn: String,
    val thesisRu: String,
    val thesisEn: String,
    val steelmanOptionsRu: List<String>,
    val steelmanOptionsEn: List<String>,
    val correctSteelmanIdx: Int,
    val step1FeedbackRu: String,
    val step1FeedbackEn: String,
    val flawOptionsRu: List<String>,
    val flawOptionsEn: List<String>,
    val correctFlawIdx: Int,
    val masterSynthesisRu: String,
    val masterSynthesisEn: String
)

object ArgumentationDataBank {

    val tags: List<ManipulationTag> = listOf(
        ManipulationTag("STRAWMAN", "Подмена тезиса", "Strawman"),
        ManipulationTag("FALSE_DILEMMA", "Ложная дилемма", "False Dilemma"),
        ManipulationTag("GUILT_HOOK", "Удар по вине", "Guilt Hook"),
        ManipulationTag("LOADED_FRAME", "Скрытый пресуппозит", "Loaded Frame"),
        ManipulationTag("AD_HOMINEM", "Удар по личности", "Ad Hominem"),
        ManipulationTag("URGENCY_TRAP", "Искусственный цейтнот", "Artificial Urgency"),
        ManipulationTag("SHIFTING_BURDEN", "Перенос бремени", "Shifting Burden"),
        ManipulationTag("MOTTE_BAILEY", "Откат на мягкий тезис", "Motte-and-Bailey"),
        ManipulationTag("MOVING_GOALPOSTS", "Сдвиг критериев", "Moving Goalposts"),
        ManipulationTag("APPEAL_TO_MAJORITY", "Давление «как все»", "Bandwagon Pressure")
    )

    private val tagsById = tags.associateBy { it.id }

    fun tagLabel(tagId: String, isRussian: Boolean): String {
        val t = tagsById[tagId] ?: return tagId
        return if (isRussian) t.labelRu else t.labelEn
    }

    // ==================== 8 BUILT-IN X-RAY CASES (RU & EN) ====================
    val builtInXRayCases: List<XRayCase> = listOf(
        XRayCase(
            id = "xray_1",
            titleRu = "Расширение задачи в чате",
            titleEn = "Scope Creep in Chat",
            contextRu = "Заказчик просит бесплатно добавить новый модуль перед сдачей.",
            contextEn = "Client asks to add an unbilled feature right before delivery.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "Мы посмотрели демо, основная часть выглядит аккуратно.",
                    textEn = "We reviewed the demo and the core flow looks solid.",
                    explanationRu = "Чистая фактическая оценка — здесь нет манипуляции.",
                    explanationEn = "Clean factual feedback — no manipulation here."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "Но раз ты реально болеешь за результат, логично заодно докинуть и аналитику до пятницы.",
                    textEn = "Since you actually care about results, it only makes sense to throw in analytics by Friday.",
                    trapTagId = "GUILT_HOOK",
                    optionTagIds = listOf("GUILT_HOOK", "AD_HOMINEM", "SHIFTING_BURDEN", "MOTTE_BAILEY"),
                    explanationRu = "Привязка бесплатного труда к твоей добросовестности: отказ автоматически выставляется как равнодушие.",
                    explanationEn = "Ties unpaid extra work to your integrity so refusing feels like admitting you don't care.",
                    counterMoveRu = "Я отвечаю за качество текущего этапа. Аналитика — отдельная задача; могу оценить срок и бюджет сегодня.",
                    counterMoveEn = "I'm committed to delivering this milestone cleanly. Analytics is separate scope — I can quote timeline and cost today."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "В первоначальном ТЗ этого блока не было, но сейчас он нужен отделу продаж.",
                    textEn = "It wasn't in the initial spec, though sales needs it now.",
                    explanationRu = "Честное признание изменения потребностей бизнеса — нормальная переговорная информация.",
                    explanationEn = "Straightforward statement of a new business need — legitimate context."
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Либо мы закрываем это в текущем бюджете, либо нам проще пересмотреть работу с тобой.",
                    textEn = "Either we include it inside the current budget, or it's easier for us to reconsider working together.",
                    trapTagId = "FALSE_DILEMMA",
                    optionTagIds = listOf("FALSE_DILEMMA", "STRAWMAN", "APPEAL_TO_MAJORITY", "LOADED_FRAME"),
                    explanationRu = "Сводит выбор к двум крайностям (работай бесплатно или разрыв), пряча нормальный третий путь — допсоглашение или перенос.",
                    explanationEn = "Collapses choices into two extremes (work free or walk away), hiding normal options like phased scope or a change order.",
                    counterMoveRu = "Есть третий рабочий вариант: сдаём текущий объём в срок, а аналитику запускаем вторым этапом с понедельника.",
                    counterMoveEn = "There's a third clean option: ship the agreed milestone on time, and kick off analytics as phase two on Monday."
                ),
                XRaySegment(
                    id = "s5",
                    textRu = "Ответь, пожалуйста, до конца дня, чтобы мы спланировали релиз.",
                    textEn = "Let us know by end of day so we can plan the release.",
                    explanationRu = "Разумный рабочий срок для планирования релиза без искусственной паники.",
                    explanationEn = "Reasonable operational planning horizon without artificial panic."
                )
            )
        ),
        XRayCase(
            id = "xray_2",
            titleRu = "Перевод стрелок на планёрке",
            titleEn = "Blame-Shift at Standup",
            contextRu = "Коллега защищается после срыва интеграции, о которой ты предупреждал письменно.",
            contextEn = "Colleague deflects blame after an integration slip you warned about in writing.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "Релиз сдвинулся на два дня из-за несовместимости формата данных.",
                    textEn = "The release slipped two days due to a payload format mismatch.",
                    explanationRu = "Объективный факт о причине задержки.",
                    explanationEn = "Objective factual statement of the delay."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "Когда ты снова решил устроить бюрократию с проверками, почему не предупредил громче?",
                    textEn = "When you decided to play bureaucracy again with checks, why didn't you warn louder?",
                    trapTagId = "LOADED_FRAME",
                    optionTagIds = listOf("LOADED_FRAME", "URGENCY_TRAP", "FALSE_DILEMMA", "MOVING_GOALPOSTS"),
                    explanationRu = "В вопрос вшита скрытая предпосылка, что твоя проверка — «бюрократия», а вина за чужое игнорирование — на тебе.",
                    explanationEn = "Embeds a hidden premise that your review was 'bureaucracy' and shifts responsibility onto your volume.",
                    counterMoveRu = "Не называю предупреждение о риске бюрократией. Я зафиксировал несовместимость во вторник в 14:10 в общем треде.",
                    counterMoveEn = "Flagging a breaking change isn't bureaucracy. I logged the mismatch Tuesday at 2:10 PM in the shared thread."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "Ты вообще постоянно тормозишь команду своим перфекционизмом.",
                    textEn = "You're always slowing the team down with your perfectionism anyway.",
                    trapTagId = "AD_HOMINEM",
                    optionTagIds = listOf("AD_HOMINEM", "MOTTE_BAILEY", "SHIFTING_BURDEN", "URGENCY_TRAP"),
                    explanationRu = "Атака на твой характер вместо обсуждения конкретной технической ошибки.",
                    explanationEn = "Attacks your personal traits instead of addressing the concrete technical breakdown.",
                    counterMoveRu = "Личные оценки не починят релиз. Какие два изменения нужны сейчас, чтобы закрыть интеграцию сегодня?",
                    counterMoveEn = "Personal labels won't fix the build. What two changes are needed to close the integration today?"
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Сейчас API уже обновлён, осталось прогнать автотесты.",
                    textEn = "The API is patched now; only automated tests remain.",
                    explanationRu = "Конкретный статус работ без скрытого давления.",
                    explanationEn = "Concrete operational status without pressure."
                ),
                XRaySegment(
                    id = "s5",
                    textRu = "Значит, ты против того, чтобы мы вообще выпускали обновления быстро?",
                    textEn = "So you're against us shipping updates quickly at all?",
                    trapTagId = "STRAWMAN",
                    optionTagIds = listOf("STRAWMAN", "GUILT_HOOK", "APPEAL_TO_MAJORITY", "SHIFTING_BURDEN"),
                    explanationRu = "Искажение твоей позиции («проверить контракт до релиза») в абсурдную карикатуру («быть против скорости»).",
                    explanationEn = "Distorts 'check schema before shipping' into the absurd caricature 'against shipping fast'.",
                    counterMoveRu = "Я за быстрые релизы — именно поэтому 10-минутная сверка схемы экономит нам два дня откатов.",
                    counterMoveEn = "I want fast releases — which is exactly why a 10-minute schema check saves us two days of rollbacks."
                )
            )
        ),
        XRayCase(
            id = "xray_3",
            titleRu = "Искусственный цейтнот при покупке",
            titleEn = "Artificial Urgency Pitch",
            contextRu = "Менеджер продаёт дорогой годовой пакет на созвоне.",
            contextEn = "Sales rep pushes an expensive annual contract on a call.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "Базовый тариф стоит 120 тысяч в год и включает поддержку по будням.",
                    textEn = "The standard plan is $1,200/year and includes weekday support.",
                    explanationRu = "Прямые условия тарифа без уловок.",
                    explanationEn = "Straightforward pricing and service terms."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "Все серьёзные команды в вашей нише уже перешли на расширенный пакет — вы единственные сомневаетесь.",
                    textEn = "Every serious team in your niche already moved to the Pro tier — you're the only ones hesitating.",
                    trapTagId = "APPEAL_TO_MAJORITY",
                    optionTagIds = listOf("APPEAL_TO_MAJORITY", "STRAWMAN", "MOVING_GOALPOSTS", "AD_HOMINEM"),
                    explanationRu = "Давление стадным инстинктом и страхом показаться «несерьёзными», без цифр окупаемости именно для тебя.",
                    explanationEn = "Uses social proof and status anxiety instead of proving ROI for your actual use case.",
                    counterMoveRu = "Чужой бюджет не критерий для нас. Покажите цифры экономии на нашем объёме задач.",
                    counterMoveEn = "Other budgets aren't our metric. Show the concrete savings on our actual workload."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "Если не оплатите прямо на этом звонке, скидка 30% сгорит через 15 минут навсегда.",
                    textEn = "If you don't pay on this call, the 30% discount expires forever in 15 minutes.",
                    trapTagId = "URGENCY_TRAP",
                    optionTagIds = listOf("URGENCY_TRAP", "GUILT_HOOK", "SHIFTING_BURDEN", "MOTTE_BAILEY"),
                    explanationRu = "Сжатие времени отключает критический анализ и подталкивает к импульсивному «да».",
                    explanationEn = "Compresses decision time to disable analytical review and force an impulsive yes.",
                    counterMoveRu = "Я не подписываю годовые контракты за 15 минут. Если предложение действует только в спешке — мне оно не подходит.",
                    counterMoveEn = "I don't sign annual contracts in 15 minutes. If the offer requires rushing, I'll pass."
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Договор я могу отправить вам на почту сразу после разговора.",
                    textEn = "I can email the contract over right after we hang up.",
                    explanationRu = "Обычный рабочий шаг.",
                    explanationEn = "Normal logistical step."
                )
            )
        ),
        XRayCase(
            id = "xray_4",
            titleRu = "Спор о новой методике",
            titleEn = "Debating a Bold Claim",
            contextRu = "Знакомый убеждает вложиться в сомнительную схему заработка.",
            contextEn = "Acquaintance pitches an unproven investment system.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "Эта модель стабильно даёт 18% в месяц без риска просадки.",
                    textEn = "This model consistently yields 18% a month with zero drawdown risk.",
                    explanationRu = "Смелый тезис, требующий доказательств — сам по себе это предмет спора, а не приём защиты.",
                    explanationEn = "An extraordinary claim that needs evidence, setting up the discussion."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "А ты сам докажи, что алгоритм не работает — пока не опроверг, значит всё чисто.",
                    textEn = "Prove the algorithm doesn't work yourself — until you disprove it, it's legit.",
                    trapTagId = "SHIFTING_BURDEN",
                    optionTagIds = listOf("SHIFTING_BURDEN", "FALSE_DILEMMA", "GUILT_HOOK", "AD_HOMINEM"),
                    explanationRu = "Бремя доказательства всегда на том, кто заявляет о доходности, а не на скептике.",
                    explanationEn = "The burden of proof sits on the person making the claim, never on the skeptic to disprove it.",
                    counterMoveRu = "Не мне опровергать закрытую модель. Без проверяемого аудита за 2 года я просто не участвую.",
                    counterMoveEn = "It's not my job to disprove a black box. Without a 2-year verifiable audit, I'm out."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "Когда ты просишь отчёт, я вообще-то просто говорю, что диверсификация полезна.",
                    textEn = "When you ask for statements, all I'm really saying is that diversification is smart.",
                    trapTagId = "MOTTE_BAILEY",
                    optionTagIds = listOf("MOTTE_BAILEY", "URGENCY_TRAP", "LOADED_FRAME", "APPEAL_TO_MAJORITY"),
                    explanationRu = "Откат от рискованного тезиса («18% без риска») к банальной бесспорной истине («диверсификация полезна»), чтобы избежать проверки.",
                    explanationEn = "Retreats from an extraordinary claim ('18% risk-free') to a safe truism ('diversification is smart') once challenged.",
                    counterMoveRu = "С диверсификацией я согласен. Но минуту назад речь шла именно о 18% без просадок — вернёмся к этой цифре.",
                    counterMoveEn = "Nobody disputes diversification. A minute ago the claim was 18% risk-free — let's stick to that number."
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Понятно, что каждый сам решает, куда направлять свободные деньги.",
                    textEn = "Obviously everyone decides where to put their own capital.",
                    explanationRu = "Нейтральная корректная констатация.",
                    explanationEn = "Neutral, reasonable observation."
                )
            )
        ),
        XRayCase(
            id = "xray_5",
            titleRu = "Сдвиг условий повышения",
            titleEn = "Moving Promotion Criteria",
            contextRu = "Руководитель реагирует на то, что ты выполнил все оговорённые KPI.",
            contextEn = "Manager responds after you hit every agreed KPI for a raise.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "Да, по цифрам за квартал ты закрыл все три показателя, которые мы ставили.",
                    textEn = "Yes, on quarterly numbers you hit all three targets we set.",
                    explanationRu = "Прямое признание факта выполнения KPI.",
                    explanationEn = "Direct acknowledgement that you met the targets."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "Но теперь нам важно, чтобы ты ещё полгода провёл наставничество — без этого пересмотр невозможен.",
                    textEn = "Now we also need six months of mentoring from you — without that a review isn't possible.",
                    trapTagId = "MOVING_GOALPOSTS",
                    optionTagIds = listOf("MOVING_GOALPOSTS", "STRAWMAN", "AD_HOMINEM", "URGENCY_TRAP"),
                    explanationRu = "Добавление новых барьеров уже после того, как ранее согласованные условия выполнены.",
                    explanationEn = "Introduces new hurdles after the previously agreed criteria have already been satisfied.",
                    counterMoveRu = "Наставничество — полезная задача для следующего грейда. Сейчас давайте закроем пересмотр по уже выполненным критериям.",
                    counterMoveEn = "Mentoring fits the next level well. First let's honor the review tied to the criteria already completed."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "Если тебя волнуют только деньги, а не рост компании, нам трудно будет договариваться.",
                    textEn = "If you only care about money and not company growth, it'll be hard for us to align.",
                    trapTagId = "STRAWMAN",
                    optionTagIds = listOf("STRAWMAN", "SHIFTING_BURDEN", "APPEAL_TO_MAJORITY", "URGENCY_TRAP"),
                    explanationRu = "Подменяет требование соблюдать договорённости ярлыком «тебя волнуют только деньги».",
                    explanationEn = "Distorts holding someone to an agreement into 'only caring about money'.",
                    counterMoveRu = "Речь не про «только деньги», а про предсказуемость договорённостей. Когда правила держатся, рост компании идёт быстрее.",
                    counterMoveEn = "This isn't about 'only money' — it's about keeping agreements predictable. Clear commitments fuel growth."
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Давай зафиксируем встречу в четверг и посмотрим бюджет отдела.",
                    textEn = "Let's schedule Thursday to review the department budget.",
                    explanationRu = "Конкретное конструктивное действие.",
                    explanationEn = "Concrete next step."
                )
            )
        ),
        XRayCase(
            id = "xray_6",
            titleRu = "Пассивное давление в личном чате",
            titleEn = "Passive Pressure in Personal Chat",
            contextRu = "Знакомый обижается, что ты отказался поехать на встречу в свой выходной.",
            contextEn = "Friend reacts after you decline a last-minute weekend hangout.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "Жаль, конечно, мы собираемся в субботу вечером в центре.",
                    textEn = "Too bad, we're meeting downtown Saturday evening.",
                    explanationRu = "Нормальное выражение сожаления и факт о планах.",
                    explanationEn = "Natural expression of disappointment plus factual plans."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "Ну конечно, после всего, что я для тебя делал, два часа на меня найти невозможно.",
                    textEn = "Sure, after everything I've done for you, finding two hours for me is impossible.",
                    trapTagId = "GUILT_HOOK",
                    optionTagIds = listOf("GUILT_HOOK", "SHIFTING_BURDEN", "MOVING_GOALPOSTS", "MOTTE_BAILEY"),
                    explanationRu = "Выставление прошлого добра как долгового счёта, чтобы прогнуть твои границы.",
                    explanationEn = "Turns past favors into an emotional invoice to override your boundary.",
                    counterMoveRu = "Я ценю нашу дружбу, но эта суббота у меня закрыта. Давай увидимся во вторник вечером.",
                    counterMoveEn = "I value our friendship, and Saturday is genuinely booked. Let's grab coffee Tuesday evening."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "Видимо, ты просто решил полностью отдалиться от старых друзей.",
                    textEn = "Guess you've just decided to cut off your old friends completely.",
                    trapTagId = "LOADED_FRAME",
                    optionTagIds = listOf("LOADED_FRAME", "URGENCY_TRAP", "APPEAL_TO_MAJORITY", "AD_HOMINEM"),
                    explanationRu = "Навязывает драматичную интерпретацию простого отказа, вынуждая тебя срочно оправдываться.",
                    explanationEn = "Projects a dramatic motive onto a simple 'no', baiting you into over-explaining.",
                    counterMoveRu = "Нет, я просто распределяю неделю. Во вторник в 19:00 я свободен — напиши, если подойдёт.",
                    counterMoveEn = "Not at all — just managing my week. Tuesday at 7 PM works for me if you're free."
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Ладно, если планы поменяются — маякни.",
                    textEn = "Alright, text me if your schedule frees up.",
                    explanationRu = "Спокойное нейтральное завершение.",
                    explanationEn = "Calm, neutral closing."
                )
            )
        ),
        XRayCase(
            id = "xray_7",
            titleRu = "Дебаты о найме и скорости",
            titleEn = "Debate on Hiring & Quality",
            contextRu = "Партнёр настаивает нанять первого доступного кандидата без тестового.",
            contextEn = "Partner pushes to hire the first available candidate without a test task.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "У нас горит запуск в следующем месяце, и рук действительно не хватает.",
                    textEn = "Launch is next month and we're genuinely short-handed.",
                    explanationRu = "Реальный контекст дефицита ресурсов.",
                    explanationEn = "Real resource constraint."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "Либо мы берём его сегодня без проверки, либо проект гарантированно провалится.",
                    textEn = "Either we hire him today with no screening, or the project is guaranteed to fail.",
                    trapTagId = "FALSE_DILEMMA",
                    optionTagIds = listOf("FALSE_DILEMMA", "GUILT_HOOK", "MOTTE_BAILEY", "AD_HOMINEM"),
                    explanationRu = "Убирает промежуточные варианты (короткий практический созвон на 40 минут, испытательная задача на 1 день, перераспределение задач).",
                    explanationEn = "Hides middle paths like a 40-minute live review or a paid 1-day trial.",
                    counterMoveRu = "Слабый найм замедлит нас сильнее. Давай проведём 45-минутный практический разбор сегодня вечером и решим по фактам.",
                    counterMoveEn = "A bad hire slows us down more. Let's run a 45-minute live practical review tonight and decide on facts."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "Ты никогда раньше не запускал продукт в такой спешке, поэтому тебе легко теоретизировать.",
                    textEn = "You've never launched under this crunch before, so it's easy for you to theorize.",
                    trapTagId = "AD_HOMINEM",
                    optionTagIds = listOf("AD_HOMINEM", "URGENCY_TRAP", "SHIFTING_BURDEN", "MOVING_GOALPOSTS"),
                    explanationRu = "Дискредитирует твоё предложение через ярлык «теоретик» вместо оценки реального риска ошибки найма.",
                    explanationEn = "Dismisses the argument by labeling you an 'armchair theorist' instead of evaluating hiring risk.",
                    counterMoveRu = "Речь не о теории, а о цене переделки кода за 2 недели до релиза. 45 минут проверки снимают этот риск.",
                    counterMoveEn = "This isn't theory — it's the cost of rewriting code 2 weeks before launch. 45 minutes eliminates that risk."
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Кандидат свободен на звонок после 18:00.",
                    textEn = "The candidate is free for a call after 6 PM.",
                    explanationRu = "Полезный логистический факт.",
                    explanationEn = "Helpful logistical detail."
                )
            )
        ),
        XRayCase(
            id = "xray_8",
            titleRu = "Спор о политике и статистике",
            titleEn = "Debate on Policy & Metrics",
            contextRu = "Собеседник защищает жёсткий запрет удалёнки на общей дискуссии.",
            contextEn = "Colleague defends a blanket remote-work ban during a team discussion.",
            segments = listOf(
                XRaySegment(
                    id = "s1",
                    textRu = "Очные встречи иногда ускоряют синхронизацию на старте нового проекта.",
                    textEn = "In-person sessions can speed up alignment when kicking off a new project.",
                    explanationRu = "Сбалансированное наблюдение без крайностей.",
                    explanationEn = "Balanced observation without overreach."
                ),
                XRaySegment(
                    id = "s2",
                    textRu = "Все крупные корпорации уже вернули людей в офис — значит, это единственно верный путь.",
                    textEn = "All the major corporations brought everyone back to the office, so it's clearly the only right model.",
                    trapTagId = "APPEAL_TO_MAJORITY",
                    optionTagIds = listOf("APPEAL_TO_MAJORITY", "GUILT_HOOK", "SHIFTING_BURDEN", "LOADED_FRAME"),
                    explanationRu = "Подмена анализа под вашу команду ссылкой на моду гигантов (у которых иные цели, вплоть до аренды и скрытых сокращений).",
                    explanationEn = "Substitutes mimicking big-corp trends (which often have completely different incentives) for analyzing your team's real data.",
                    counterMoveRu = "У корпораций свои цели и долгосрочная аренда. Нам важнее наши реальные метрики выпуска задач.",
                    counterMoveEn = "Big corporations have different incentives and office leases. Let's look at our own delivery metrics."
                ),
                XRaySegment(
                    id = "s3",
                    textRu = "А когда ты просишь цифры падения продуктивности, я вообще-то имел в виду только то, что живое общение приятно.",
                    textEn = "And when you ask for productivity drop numbers, all I meant was that face-to-face chat is nice.",
                    trapTagId = "MOTTE_BAILEY",
                    optionTagIds = listOf("MOTTE_BAILEY", "FALSE_DILEMMA", "URGENCY_TRAP", "AD_HOMINEM"),
                    explanationRu = "Уход от радикального требования (тотальный запрет удалёнки) к безобидному тезису («живое общение приятно»).",
                    explanationEn = "Retreats from a sweeping policy mandate to a harmless platitude ('in-person chat is nice') once data is requested.",
                    counterMoveRu = "Согласен, живое общение полезно — поэтому достаточно 1 общего дня в неделю, а не полного запрета.",
                    counterMoveEn = "Agreed that face time is nice — which supports one anchor day a week, not a full ban."
                ),
                XRaySegment(
                    id = "s4",
                    textRu = "Можно замерить скорость закрытия задач за прошлый и текущий квартал.",
                    textEn = "We can compare task velocity between last quarter and this one.",
                    explanationRu = "Здоровый опора на измеримые данные.",
                    explanationEn = "Healthy focus on measurable data."
                )
            )
        )
    )

    // ==================== 5 BUILT-IN SPARRING SCENARIOS (5 TURNS EACH) ====================
    val builtInSparringScenarios: List<SparringScenario> = listOf(
        SparringScenario(
            id = "spar_1",
            titleRu = "Давление на скидку без оснований",
            titleEn = "Unjustified Discount Pressure",
            contextRu = "Клиент требует срезать цену на 35% перед подписанием, ссылаясь на «дешевле на рынке».",
            contextEn = "Client demands a 35% price cut right before signing, claiming cheaper alternatives exist.",
            opponentRoleRu = "Жёсткий закупщик",
            opponentRoleEn = "Tough Buyer",
            initialInitiative = 45,
            turns = listOf(
                SparringTurn(
                    turnNumber = 1,
                    opponentLineRu = "Цена явно завышена. Два других подрядчика готовы сделать то же самое на 35% дешевле. Спускайся, или идём к ним.",
                    opponentLineEn = "Your price is way too high. Two other vendors quoted 35% less for the exact same thing. Drop it, or we sign with them.",
                    cueRu = "Проверка на страх потери сделки с первого хода.",
                    cueEn = "Opening anchor test to trigger fear of losing the deal.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Оправдание цены",
                            strategyLabelEn = "Justify costs",
                            textRu = "Но у нас очень опытная команда и высокие налоги, я могу уступить максимум 15%...",
                            textEn = "Our team is senior and overhead is high, I can give you 15% off at most...",
                            initiativeDelta = -18,
                            opponentReactionRu = "Отлично, уже -15% за десять секунд. Значит, запас ещё есть.",
                            opponentReactionEn = "Great, -15% in ten seconds. That tells me there's plenty more margin left.",
                            coachNoteRu = "Мгновенная уступка без встречного условия подтверждает оппоненту, что на тебя можно давить дальше.",
                            coachNoteEn = "Conceding immediately with nothing in return signals that pressure works on you."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Холодный тест сравнения",
                            strategyLabelEn = "Calm comparison test",
                            textRu = "Интересно. Если у них идентичный объём и гарантии на 35% дешевле — почему мы сейчас разговариваем?",
                            textEn = "Interesting. If their scope and guarantees are truly identical at 35% less, why are we still talking?",
                            initiativeDelta = +18,
                            opponentReactionRu = "Хм... Ну, у них портфолио слабее и нет гарантии сроков. Но бюджет у нас всё равно поджат.",
                            opponentReactionEn = "Well... their track record is thinner and there's no SLA. Still, our budget is tight.",
                            coachNoteRu = "Ты спокойно вскрыл блеф без агрессии — оппонент сам озвучил твою реальную ценность.",
                            coachNoteEn = "You calmly exposed the bluff without hostility — making the buyer state your actual value."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Резкий отказ",
                            strategyLabelEn = "Blunt dismissal",
                            textRu = "Тогда идите к ним, я за копейки не работаю.",
                            textEn = "Then go hire them, I don't work for pennies.",
                            initiativeDelta = -8,
                            opponentReactionRu = "Не кипятись, я просто веду бизнес. Раз такой тон — закроем разговор.",
                            opponentReactionEn = "No need to get emotional, it's just business. If that's the tone, we're done.",
                            coachNoteRu = "Эмоциональный хлопок дверью выглядит как уязвлённое эго и обрывает рычаг.",
                            coachNoteEn = "Snapping looks emotionally triggered and throws away negotiating leverage."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 2,
                    opponentLineRu = "Ладно, качество у вас выше. Но директор утвердил жёсткий потолок бюджета — впишись в него, а потом дадим ещё три проекта.",
                    opponentLineEn = "Fine, your quality is higher. Still, my director capped the budget — match it now and we'll bring you three more projects later.",
                    cueRu = "Классическая приманка «будущего объёма» за скидку сегодня.",
                    cueEn = "Classic 'future volume promise' bait in exchange for a discount today.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Торг объёмом, не ценой",
                            strategyLabelEn = "Trade scope, not rate",
                            textRu = "Будущие проекты оценим, когда дойдём до них. Чтобы попасть в текущий потолок, какие два модуля убираем из первого этапа?",
                            textEn = "We'll price future projects when they're signed. To fit today's cap, which two modules should we trim from phase one?",
                            initiativeDelta = +16,
                            opponentReactionRu = "Убирать ничего нельзя, всё нужно к запуску. Но 100% предоплаты сразу сможем согласовать.",
                            opponentReactionEn = "We can't cut anything before launch. Though we could approve 100% upfront payment.",
                            coachNoteRu = "Ты сохранил ставку и перевёл разговор в конструктивный выбор оппонента.",
                            coachNoteEn = "You protected your rate and put the trade-off choice cleanly back on the buyer."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Поверить обещанию",
                            strategyLabelEn = "Accept future promise",
                            textRu = "Хорошо, ради будущих трёх проектов сделаю скидку 25% сейчас.",
                            textEn = "Okay, for those three future projects I'll take 25% off this one.",
                            initiativeDelta = -20,
                            opponentReactionRu = "Договорились, скидывай счёт. (Устные обещания в договор, конечно, не войдут.)",
                            opponentReactionEn = "Deal, send the invoice. (Naturally, verbal promises won't be in the contract.)",
                            coachNoteRu = "Неподкреплённое обещание будущих сделок почти никогда не конвертируется — ты просто отдал маржу.",
                            coachNoteEn = "Uncontracted future volume rarely materializes — you gave away real margin for air."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Упрекнуть в нечестности",
                            strategyLabelEn = "Accuse of insincerity",
                            textRu = "Все так обещают будущие проекты, а потом исчезают.",
                            textEn = "Everyone promises future projects and then disappears.",
                            initiativeDelta = -10,
                            opponentReactionRu = "Не сравнивай нас с кем попало. Я серьёзно предлагаю партнёрство.",
                            opponentReactionEn = "Don't lump us in with random people. I'm offering a serious partnership.",
                            coachNoteRu = "Обобщение «все так делают» переводит диалог в оборону и портит раппорт.",
                            coachNoteEn = "Cynical generalizations put the other side on defense and burn rapport."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 3,
                    opponentLineRu = "Хорошо, мы готовы дать 100% предоплату завтра, но в обмен хотим минус 15% и неограниченные правки.",
                    opponentLineEn = "Alright, we can pay 100% upfront tomorrow, in exchange for 15% off and unlimited revisions.",
                    cueRu = "Скрытая ловушка «неограниченные правки» внутри вроде бы выгодной предоплаты.",
                    cueEn = "Hidden trap ('unlimited revisions') wrapped inside a tempting upfront payment.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Согласиться ради кэша",
                            strategyLabelEn = "Take cash & unlimited edits",
                            textRu = "Предоплата — это здорово, давайте договоримся на ваши условия.",
                            textEn = "Upfront cash sounds great, let's shake on your terms.",
                            initiativeDelta = -18,
                            opponentReactionRu = "Отлично! (Теперь мы сможем бесконечно переделывать продукт за те же деньги.)",
                            opponentReactionEn = "Awesome! (Now we can iterate endlessly at zero extra cost.)",
                            coachNoteRu = "«Неограниченные правки» обнуляют любую выгоду предоплаты и лишают тебя контроля сроков.",
                            coachNoteEn = "'Unlimited revisions' destroys your margin and hands away timeline control."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Разделить условия",
                            strategyLabelEn = "Unbundle & cap risk",
                            textRu = "За 100% предоплату дам 7% скидки. Вместо «неограниченных правок» фиксируем 2 раунда правок по списку — это бережёт и ваш срок запуска.",
                            textEn = "For 100% upfront I can offer 7% off. Instead of open-ended edits, we include 2 structured revision rounds — which also protects your launch date.",
                            initiativeDelta = +18,
                            opponentReactionRu = "Разумно, бесконечные правки нам самим срывают дедлайн. 7% и два раунда — ок.",
                            opponentReactionEn = "Fair point, endless edits delay our own launch too. 7% and two rounds works.",
                            coachNoteRu = "Блестящий перехват: ты привязал защиту своих границ к выгоде клиента (срок запуска).",
                            coachNoteEn = "Masterful frame flip: you aligned your boundary directly with the client's launch deadline."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Отвергнуть предоплату",
                            strategyLabelEn = "Reject upfront entirely",
                            textRu = "Нет, никаких скидок вообще, работаем только по стандартному прайсу 50/50.",
                            textEn = "No discounts at all, standard 50/50 terms only.",
                            initiativeDelta = +4,
                            opponentReactionRu = "Жёстко, но ладно, подумаем до понедельника.",
                            opponentReactionEn = "Rigid, okay — we'll think until Monday.",
                            coachNoteRu = "Позиция твёрдая, но ты упустил взаимовыгодный обмен реальной ценности (100% кэш сегодня).",
                            coachNoteEn = "Firm stance, though you left a mutually beneficial cash-flow trade on the table."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 4,
                    opponentLineRu = "Последний штрих: давай подпишем сейчас, а детальное ТЗ пришлю на следующей неделе, чтобы не терять время.",
                    opponentLineEn = "One last thing: let's sign now and I'll send the detailed spec next week so we don't lose time.",
                    cueRu = "Ловушка открытого контракта без зафиксированных границ.",
                    cueEn = "Open-ended contract trap without locked scope.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Закрепить рамку в договоре",
                            strategyLabelEn = "Lock baseline scope first",
                            textRu = "Стартуем сразу после оплаты, а сегодня за 15 минут прикрепим к договору 1-страничный список функций — чтобы у обеих сторон не было сюрпризов.",
                            textEn = "We start right after payment, and today we'll attach a 1-page feature checklist in 15 minutes so neither side gets surprised.",
                            initiativeDelta = +16,
                            opponentReactionRu = "Логично, давай набросаем этот лист прямо сейчас и закрываем сделку.",
                            opponentReactionEn = "Makes sense, let's draft that one-pager right now and close.",
                            coachNoteRu = "Ты не тормозишь сделку, но намертво страхуешь себя от будущего расползания объёма.",
                            coachNoteEn = "You keep deal momentum while locking down future scope creep completely."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Согласиться на «потом»",
                            strategyLabelEn = "Defer the spec",
                            textRu = "Хорошо, доверяю, присылайте на следующей неделе.",
                            textEn = "Sure, I trust you, send it next week.",
                            initiativeDelta = -16,
                            opponentReactionRu = "Супер, у нас уже идей на три раза больше, всё туда допишем.",
                            opponentReactionEn = "Great, we already thought of triple the features to include.",
                            coachNoteRu = "Неопределённость в договоре всегда играет против исполнителя.",
                            coachNoteEn = "Ambiguity in a contract almost always cuts against the person doing the work."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Отложить подписание",
                            strategyLabelEn = "Delay everything",
                            textRu = "Без полного ТЗ на 40 страниц я вообще ничего подписывать не буду.",
                            textEn = "Without a full 40-page spec I'm not signing anything.",
                            initiativeDelta = -4,
                            opponentReactionRu = "Нам некогда писать 40 страниц. Ладно, перенесём разговор.",
                            opponentReactionEn = "We don't have time for 40 pages. Let's pause this.",
                            coachNoteRu = "Избыточная жёсткость убивает скорость, когда достаточно чёткого 1-страничного чеклиста.",
                            coachNoteEn = "Over-bureaucratizing kills deal velocity when a tight 1-page scope sheet suffices."
                        )
                    )
                )
            )
        ),
        SparringScenario(
            id = "spar_2",
            titleRu = "Провокация на оправдания в споре",
            titleEn = "Baiting You Into Defending",
            contextRu = "В группе коллега публично ставит под сомнение твоё решение, пытаясь вывести тебя из равновесия.",
            contextEn = "In a group meeting, a peer publicly questions your decision to knock you off balance.",
            opponentRoleRu = "Скептичный оппонент",
            opponentRoleEn = "Provocative Peer",
            initialInitiative = 42,
            turns = listOf(
                SparringTurn(
                    turnNumber = 1,
                    opponentLineRu = "Странно, что ты выбрал такой сырой подход. Ты вообще просчитывал последствия или решил сэкономить время?",
                    opponentLineEn = "Odd that you picked such a half-baked approach. Did you even think through consequences or just take a shortcut?",
                    cueRu = "Ложная дилемма + скрытый укол по компетентности на глазах у всех.",
                    cueEn = "False dichotomy + public competence jab.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Запросить конкретику спокойно",
                            strategyLabelEn = "Calm specificity check",
                            textRu = "Риски я просчитал. Какой именно сценарий отказа тебя сейчас смущает?",
                            textEn = "I mapped the risks. Which specific failure scenario concerns you right now?",
                            initiativeDelta = +20,
                            opponentReactionRu = "Ну... при росте нагрузки в 5 раз база может просесть.",
                            opponentReactionEn = "Well... at 5x traffic the database could bottleneck.",
                            coachNoteRu = "Ты не проглотил оскорбление и перевёл прожектор обратно на оппонента — ему пришлось говорить по существу.",
                            coachNoteEn = "You ignored the bait and swung the spotlight back onto them — forcing concrete substance."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Длинное оправдание",
                            strategyLabelEn = "Long justification",
                            textRu = "Нет, я сидел над этим два дня, перечитал кучу статей и вообще не пытался халтурить!",
                            textEn = "No, I spent two full days reading articles and wasn't taking shortcuts at all!",
                            initiativeDelta = -18,
                            opponentReactionRu = "Вижу, тема больная. Два дня — ещё не гарантия, что решение рабочее.",
                            opponentReactionEn = "Clearly touched a nerve. Spending two days doesn't prove it works.",
                            coachNoteRu = "Оправдания на публике сразу снижают статус и подтверждают рамку обвинителя.",
                            coachNoteEn = "Defending yourself publicly drops status and validates the accuser's frame."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Встречный переход на личности",
                            strategyLabelEn = "Counter-attack",
                            textRu = "Уж точно продумал лучше, чем твой прошлый модуль, который падал каждую неделю.",
                            textEn = "Definitely thought it through better than your last module that crashed weekly.",
                            initiativeDelta = -12,
                            opponentReactionRu = "Вот и аргументы кончились — перешёл на старые обиды.",
                            opponentReactionEn = "Looks like you ran out of arguments and went straight to personal digs.",
                            coachNoteRu = "Встречная агрессия выглядит как потеря контроля, даже если ты прав по прошлому случаю.",
                            coachNoteEn = "Counter-sniping makes you look rattled, even if your historical jab is true."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 2,
                    opponentLineRu = "При 5-кратном росте база просядет. Значит, через полгода придётся всё переписывать с нуля.",
                    opponentLineEn = "At 5x load the database bottlenecks. That means rewriting from scratch in six months.",
                    cueRu = "Катастрофизация гипотетического будущего.",
                    cueEn = "Catastrophizing a hypothetical future scenario.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Опора на цифры и порог",
                            strategyLabelEn = "Anchor on numbers & threshold",
                            textRu = "Текущий запас держит рост в 4 раза. Если выйдем на 3x — миграция индекса займёт один день без переписывания с нуля.",
                            textEn = "Current headroom handles 4x. If we cross 3x, an index migration takes one day — no rewrite required.",
                            initiativeDelta = +18,
                            opponentReactionRu = "Ок, если миграция реально за день — это снимает половину вопроса. Но кто отвечает за мониторинг?",
                            opponentReactionEn = "Okay, if migration is really one day that solves half of it. Still, who owns monitoring?",
                            coachNoteRu = "Короткие проверяемые цифры мгновенно гасят драматизацию.",
                            coachNoteEn = "Crisp verifiable thresholds dissolve catastrophizing instantly."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Отмахнуться",
                            strategyLabelEn = "Dismiss the future",
                            textRu = "До 5-кратного роста нам ещё далеко, не выдумывай проблемы.",
                            textEn = "We're nowhere near 5x growth, stop inventing problems.",
                            initiativeDelta = -10,
                            opponentReactionRu = "То есть плана масштабирования у тебя всё-таки нет.",
                            opponentReactionEn = "So you really don't have a scaling plan.",
                            coachNoteRu = "Отмахивание даёт оппоненту идеальный повод объявить тебя недальновидным.",
                            coachNoteEn = "Brushing it off hands the critic an easy opening to frame you as short-sighted."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Согласиться переделать сейчас",
                            strategyLabelEn = "Over-engineer now",
                            textRu = "Пожалуй, ты прав, давай отложим запуск на месяц и сделаем кластер сразу.",
                            textEn = "Maybe you're right, let's delay launch a month and build a cluster now.",
                            initiativeDelta = -16,
                            opponentReactionRu = "Ну вот, сразу надо было так думать.",
                            opponentReactionEn = "See, that's what should have been done from the start.",
                            coachNoteRu = "Ты отдал приоритет и срок ради гипотетического риска, не проверив его цену.",
                            coachNoteEn = "You surrendered the schedule to a hypothetical edge case."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 3,
                    opponentLineRu = "Хорошо, допустим. Но выглядит так, будто ты вообще не любишь, когда твои решения проверяют.",
                    opponentLineEn = "Fair enough. Still, it feels like you don't like having your decisions questioned.",
                    cueRu = "Попытка забрать моральное превосходство в конце обмена.",
                    cueEn = "Late pivot to claim moral high ground.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Спокойный перехват критерия",
                            strategyLabelEn = "Calmly reset standard",
                            textRu = "Конкретные вопросы вроде порога нагрузки — всегда приветствую. Разберём ещё слабые места или переходим к следующему пункту?",
                            textEn = "Concrete questions like load thresholds are always welcome. Any other technical risks, or ready for the next item?",
                            initiativeDelta = +18,
                            opponentReactionRu = "Нет, по технике всё понятно. Двигаемся дальше.",
                            opponentReactionEn = "No, technically it's clear. Let's move on.",
                            coachNoteRu = "Безупречное хладнокровие: ты выглядишь лидером, который приветствует конструктив и управляет повесткой.",
                            coachNoteEn = "Textbook composure: you look like the leader who welcomes rigor and steers the agenda."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Начать спорить о тоне",
                            strategyLabelEn = "Debate tone",
                            textRu = "Я люблю проверку, просто мне не нравится твой тон!",
                            textEn = "I like feedback, I just don't like your tone!",
                            initiativeDelta = -12,
                            opponentReactionRu = "У меня обычный рабочий тон, не принимай всё на свой счёт.",
                            opponentReactionEn = "It's just a normal work tone, don't take it personally.",
                            coachNoteRu = "Жалоба на тон делает тебя уязвимым и снова переводит разговор в эмоции.",
                            coachNoteEn = "Complaining about tone makes you appear thin-skinned and restarts emotional friction."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Промолчать угрюмо",
                            strategyLabelEn = "Go silent awkwardly",
                            textRu = "…Ладно, делайте как хотите.",
                            textEn = "...Whatever, do what you want.",
                            initiativeDelta = -14,
                            opponentReactionRu = "Вот и договорились.",
                            opponentReactionEn = "Alright then.",
                            coachNoteRu = "Пассивный уход отдаёт контроль и оставляет последнее слово за провокатором.",
                            coachNoteEn = "Passive withdrawal hands over control and leaves the critic's frame standing."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 4,
                    opponentLineRu = "Тогда зафиксируй, пожалуйста, порог алерта 3x в задаче, чтобы команда видела.",
                    opponentLineEn = "Then please document that 3x alert threshold in the ticket so the team has visibility.",
                    cueRu = "Оппонент перешёл в конструктив — важно закрепить союзнический финал без триумфаторства.",
                    cueEn = "Opponent has pivoted constructive — close cleanly without gloating.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Чёткая фиксация",
                            strategyLabelEn = "Clean confirmation",
                            textRu = "Сделаю после встречи и тегну тебя для проверки порога.",
                            textEn = "Will add it right after the call and tag you to verify the threshold.",
                            initiativeDelta = +12,
                            opponentReactionRu = "Отлично, спасибо.",
                            opponentReactionEn = "Great, thanks.",
                            coachNoteRu = "Сильный финал: ты закрепил авторитет и превратил критика в союзника.",
                            coachNoteEn = "Strong finish: you locked in authority and converted a critic into a stakeholder."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Колкий укол вдогонку",
                            strategyLabelEn = "Parting jab",
                            textRu = "Запишу, раз без напоминания никто не читает.",
                            textEn = "I'll write it down since nobody reads unless reminded.",
                            initiativeDelta = -12,
                            opponentReactionRu = "Можно было и без сарказма.",
                            opponentReactionEn = "Could've skipped the sarcasm.",
                            coachNoteRu = "Победу нельзя портить мелким сарказмом — это мгновенно роняет класс.",
                            coachNoteEn = "Never spoil a clean win with petty sarcasm — it instantly lowers your stature."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Переложить обратно",
                            strategyLabelEn = "Push it back",
                            textRu = "Тебе надо — сам и допиши.",
                            textEn = "If you want it, write it yourself.",
                            initiativeDelta = -8,
                            opponentReactionRu = "Понял, командный дух на уровне.",
                            opponentReactionEn = "Got it, great team spirit.",
                            coachNoteRu = "Мелочный отказ от 2-минутного действия разрушает образ сильного владельца решения.",
                            coachNoteEn = "Petty refusal of a 2-minute follow-up weakens ownership."
                        )
                    )
                )
            )
        ),
        SparringScenario(
            id = "spar_3",
            titleRu = "Газлайтинг вокруг устной договорённости",
            titleEn = "Gaslighting a Past Agreement",
            contextRu = "Партнёр утверждает, что ты «неправильно понял» условия разделения обязанностей.",
            contextEn = "Partner claims you 'misremembered' how responsibilities were split.",
            opponentRoleRu = "Скользкий партнёр",
            opponentRoleEn = "Shifty Partner",
            initialInitiative = 45,
            turns = listOf(
                SparringTurn(
                    turnNumber = 1,
                    opponentLineRu = "Я такого не обещал. Ты вечно додумываешь лишнее, а потом предъявляешь мне.",
                    opponentLineEn = "I never promised that. You always read too much into things and then blame me.",
                    cueRu = "Удар по твоей памяти и адекватности.",
                    cueEn = "Direct attack on your memory and reliability.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Якорь на факте без спора о памяти",
                            strategyLabelEn = "Anchor on concrete facts",
                            textRu = "Не будем спорить о памяти. Вот переписка от 4-го числа: твой блок — логистика, мой — продукт. Сейчас логистика не закрыта.",
                            textEn = "No need to debate memory. Here's our chat from the 4th: your scope was logistics, mine was product. Logistics is currently open.",
                            initiativeDelta = +20,
                            opponentReactionRu = "Ну, там ситуация поменялась с тех пор, я думал, ты сам видишь.",
                            opponentReactionEn = "Well, things shifted since then — I figured you could see that.",
                            coachNoteRu = "Факт с датой мгновенно ломает газлайтинг без ненужного спора «кто адекватнее».",
                            coachNoteEn = "A dated artifact shatters gaslighting immediately without arguing over who is sane."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Усомниться в себе",
                            strategyLabelEn = "Doubt yourself",
                            textRu = "Правда? Может, я и правда неправильно расслышал...",
                            textEn = "Really? Maybe I did mishear you...",
                            initiativeDelta = -22,
                            opponentReactionRu = "Вот именно. Поэтому давай ты просто закроешь этот кусок сам.",
                            opponentReactionEn = "Exactly. So just go ahead and cover that piece yourself.",
                            coachNoteRu = "Уступка в восприятии реальности мгновенно передаёт контроль манипулятору.",
                            coachNoteEn = "Conceding reality hands total control to the manipulator."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Эмоциональное обвинение",
                            strategyLabelEn = "Emotional accusation",
                            textRu = "Ты нагло врёшь мне в глаза!",
                            textEn = "You're flat-out lying to my face!",
                            initiativeDelta = -10,
                            opponentReactionRu = "Если ты обзываешь меня лжецом, нам вообще не о чем говорить.",
                            opponentReactionEn = "If you're calling me a liar, this conversation is over.",
                            coachNoteRu = "Слово «врёшь» даёт оппоненту удобный повод разыграть обиду и сбежать от ответственности.",
                            coachNoteEn = "Calling them a liar gives them an easy indignation exit from accountability."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 2,
                    opponentLineRu = "Ситуация изменилась, и мне сейчас некогда. Раз мы партнёры, подхвати логистику на пару недель.",
                    opponentLineEn = "Things changed and I'm swamped. Since we're partners, just pick up logistics for a couple weeks.",
                    cueRu = "Слово «партнёры» используется для одностороннего переброса работы.",
                    cueEn = "'Partnership' invoked to offload work one-sidedly.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Взаимный баланс ролей",
                            strategyLabelEn = "Require symmetrical swap",
                            textRu = "Партнёрство работает в обе стороны. Я могу взять логистику на 2 недели, если ты на этот срок забираешь клиентские созвоны или мы пересматриваем доли.",
                            textEn = "Partnership runs both ways. I can cover logistics for 2 weeks if you take client calls during that window or we adjust shares.",
                            initiativeDelta = +18,
                            opponentReactionRu = "Доли трогать точно не надо. Клиентские созвоны на две недели заберу.",
                            opponentReactionEn = "Let's not touch shares. I can take the client calls for two weeks.",
                            coachNoteRu = "Чёткое условие симметрии сразу отсекает паразитизм и возвращает реальное партнёрство.",
                            coachNoteEn = "Symmetrical reciprocity immediately stops freeloading and restores fairness."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Молча согласиться",
                            strategyLabelEn = "Absorb it silently",
                            textRu = "Ладно, на две недели подхвачу, но не дольше.",
                            textEn = "Fine, I'll cover two weeks, no longer.",
                            initiativeDelta = -16,
                            opponentReactionRu = "Спасибо, выручил! (Через две недели станет «ещё чуть-чуть».)",
                            opponentReactionEn = "Thanks, lifesaver! (In two weeks it'll become 'just a bit longer'.)",
                            coachNoteRu = "Безусловное «подхвачу» закрепляет новую норму без компенсации.",
                            coachNoteEn = "Unconditional rescues quietly become the new permanent default."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Ультиматум о выходе",
                            strategyLabelEn = "Threaten nuclear exit",
                            textRu = "Тогда закрываем проект сегодня же.",
                            textEn = "Then let's shut the whole project down today.",
                            initiativeDelta = -8,
                            opponentReactionRu = "Не перегибай, я же просто спросил.",
                            opponentReactionEn = "Don't blow up, I was just asking.",
                            coachNoteRu = "Ядерный ультиматум на втором ходу выглядит блефом и разрушает доверие.",
                            coachNoteEn = "Going nuclear too early looks like bluffing and burns leverage."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 3,
                    opponentLineRu = "Хорошо, созвоны на мне. Но ты какой-то слишком расчётливый стал в последнее время.",
                    opponentLineEn = "Fine, calls are on me. You've gotten awfully calculating lately though.",
                    cueRu = "Лёгкий укол в надежде, что ты смягчишь условия.",
                    cueEn = "Subtle guilt jab hoping you soften the deal.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Принять как комплимент ясности",
                            strategyLabelEn = "Reframe as clarity",
                            textRu = "Ясность бережёт партнёрство от скрытых обид. Напишу короткий итог в наш общий чат, чтобы оба были спокойны.",
                            textEn = "Clarity keeps partnerships free of hidden resentment. I'll drop a short recap in our chat so we're both aligned.",
                            initiativeDelta = +18,
                            opponentReactionRu = "Ладно, логично. Пиши.",
                            opponentReactionEn = "Fair enough. Send it.",
                            coachNoteRu = "Ты не защищался от ярлыка «расчётливый», а спокойно переосмыслил его как зрелую заботу о деле.",
                            coachNoteEn = "Instead of defending against 'calculating', you reframed it as mature protection of the partnership."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Оправдаться за жёсткость",
                            strategyLabelEn = "Apologize for firmness",
                            textRu = "Извини, я не хотел казаться жёстким, просто устал немного...",
                            textEn = "Sorry, I didn't mean to sound cold, just tired lately...",
                            initiativeDelta = -14,
                            opponentReactionRu = "Понимаю. Может, тогда и созвоны пока оставишь на себе?",
                            opponentReactionEn = "I get it. Maybe just keep the calls too then?",
                            coachNoteRu = "Извинения за здоровые границы почти всегда приглашают повторное давление.",
                            coachNoteEn = "Apologizing for healthy boundaries almost always invites another push."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Упрекнуть в ответ",
                            strategyLabelEn = "Retaliate",
                            textRu = "С тобой иначе нельзя, ты всё время пытаешься схитрить.",
                            textEn = "Have to be with you, you always try to cut corners.",
                            initiativeDelta = -10,
                            opponentReactionRu = "Приятно знать, что ты обо мне такого мнения.",
                            opponentReactionEn = "Nice to know what you really think of me.",
                            coachNoteRu = "Личный выпад не добавляет тебе защиты, но отравляет рабочие отношения.",
                            coachNoteEn = "Personal digs add zero protection while poisoning the collaboration."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 4,
                    opponentLineRu = "Ок, в чате подтвердил. Через две недели вернёмся к исходному разделению.",
                    opponentLineEn = "Okay, confirmed in chat. In two weeks we revert to the original split.",
                    cueRu = "Рамка закреплена письменно — остаётся ровное закрытие.",
                    cueEn = "Frame is anchored in writing — close cleanly.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Короткое закрытие",
                            strategyLabelEn = "Clean close",
                            textRu = "Договорились. Ставлю сверку в календарь на 28-е.",
                            textEn = "Agreed. Putting the check-in on the calendar for the 28th.",
                            initiativeDelta = +12,
                            opponentReactionRu = "Принято, работаем.",
                            opponentReactionEn = "Got it, let's roll.",
                            coachNoteRu = "Письменная фиксация + конкретная дата возврата исключают будущий «туман памяти».",
                            coachNoteEn = "Written recap + exact revert date completely prevents future memory fog."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Читать нотацию",
                            strategyLabelEn = "Lecture them",
                            textRu = "И на будущее — никогда больше так не делай.",
                            textEn = "And in the future, never pull that again.",
                            initiativeDelta = -10,
                            opponentReactionRu = "Не учи меня жить.",
                            opponentReactionEn = "Don't lecture me.",
                            coachNoteRu = "Нравоучения после победы создают лишнего врага.",
                            coachNoteEn = "Lecturing after winning creates unnecessary hostility."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Расслабить контроль",
                            strategyLabelEn = "Drop the date",
                            textRu = "Ну, там посмотрим по настроению.",
                            textEn = "Well, we'll play it by ear.",
                            initiativeDelta = -8,
                            opponentReactionRu = "Супер, посмотрим.",
                            opponentReactionEn = "Cool, we'll see.",
                            coachNoteRu = "Размытая дата возврата снова открывает дверь к старой проблеме.",
                            coachNoteEn = "A vague end date quietly reopens the exact problem you just solved."
                        )
                    )
                )
            )
        ),
        SparringScenario(
            id = "spar_4",
            titleRu = "Навязанный срочный созвон",
            titleEn = "Forced Urgent Call",
            contextRu = "Знакомый или коллега требует «срочно созвониться прямо сейчас» ради своего вопроса, ломая твой глубокий фокус.",
            contextEn = "Someone demands an 'urgent call right now' for their issue, breaking your deep focus block.",
            opponentRoleRu = "Импульсивный инициатор",
            opponentRoleEn = "Urgent Interrupter",
            initialInitiative = 45,
            turns = listOf(
                SparringTurn(
                    turnNumber = 1,
                    opponentLineRu = "Срочно набери прямо сейчас на 5 минут, тут пожар, писать долго!",
                    opponentLineEn = "Call me right now for 5 minutes, it's a fire, too much to type!",
                    cueRu = "Чужая спешка пытается стать твоим приоритетом без объяснения сути.",
                    cueEn = "Someone else's urgency tries to hijack your time with zero context.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Фильтр сути + слот",
                            strategyLabelEn = "Filter core + offer slot",
                            textRu = "Сейчас в задаче до 16:00. Напиши в двух строках, что именно горит — если критично, подключусь в 16:00.",
                            textEn = "In deep work until 4 PM. Drop two lines on what's burning — if critical, I'll jump on at 4:00.",
                            initiativeDelta = +18,
                            opponentReactionRu = "Да просто не могу найти финальную версию презентации для завтра.",
                            opponentReactionEn = "I just can't find the final deck version for tomorrow.",
                            coachNoteRu = "90% «пожаров» сдуваются, как только ты просишь сформулировать их в двух строках.",
                            coachNoteEn = "90% of 'fires' shrink to tiny tasks once forced into two written lines."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Бросить всё и позвонить",
                            strategyLabelEn = "Drop everything & call",
                            textRu = "Ок, звоню прямо сейчас!",
                            textEn = "Okay, calling you right now!",
                            initiativeDelta = -20,
                            opponentReactionRu = "О, спасибо! А заодно ещё три мелочи обсудим на полчаса...",
                            opponentReactionEn = "Oh awesome! And while I have you, let's chat three more things for 30 minutes...",
                            coachNoteRu = "Мгновенная доступность учит окружение, что твой фокус ничего не стоит.",
                            coachNoteEn = "Instant availability trains everyone that your focus blocks aren't real."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Резко отшить",
                            strategyLabelEn = "Snappy brush-off",
                            textRu = "Меня не волнуют чужие пожары, пиши нормально.",
                            textEn = "Not my fire, learn to write properly.",
                            initiativeDelta = -8,
                            opponentReactionRu = "Понятно, больше не обращусь.",
                            opponentReactionEn = "Got it, won't bother you again.",
                            coachNoteRu = "Грубость портит отношения там, где достаточно спокойной границы.",
                            coachNoteEn = "Abrasive wording burns bridges when a calm boundary works cleanly."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 2,
                    opponentLineRu = "Не могу найти финальный файл для завтра, а мне надо прямо сейчас его посмотреть. Скинь быстро или созвонимся?",
                    opponentLineEn = "Can't find tomorrow's deck and I want to look at it right now. Send it quick or jump on a call?",
                    cueRu = "Пожар оказался обычным поиском ссылки — но тебя всё ещё тянут в созвон.",
                    cueEn = "The 'fire' is just a missing link, yet they still nudge for a call.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Асинхронное закрытие",
                            strategyLabelEn = "Close asynchronously",
                            textRu = "Файл лежит в закреплённых проекта, вот прямая ссылка. Созвон не нужен — если останутся вопросы, соберёшь списком к 16:00.",
                            textEn = "It's in project pins — here's the direct link. No call needed; if questions come up, send a list before 4 PM.",
                            initiativeDelta = +18,
                            opponentReactionRu = "А, нашёл, спасибо. Но всё-таки давай в 16:00 пробежимся голосом на всякий случай.",
                            opponentReactionEn = "Oh found it, thanks. Still let's hop on a call at 4 PM just in case.",
                            coachNoteRu = "Ты решил вопрос за 15 секунд без звонка и мягко приучил к асинхронному формату.",
                            coachNoteEn = "Resolved in 15 seconds without a call while coaching asynchronous discipline."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Уступить на созвон",
                            strategyLabelEn = "Agree to call anyway",
                            textRu = "Ладно, давай наберу, вместе посмотрим.",
                            textEn = "Okay let me call you and we'll look together.",
                            initiativeDelta = -14,
                            opponentReactionRu = "Супер, погнали!",
                            opponentReactionEn = "Awesome, let's go!",
                            coachNoteRu = "Ты сам отдал время, хотя проблема уже решена одной ссылкой.",
                            coachNoteEn = "You surrendered your time block even though one link already solved the issue."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Упрекнуть за лень",
                            strategyLabelEn = "Scold for not searching",
                            textRu = "Ты вообще закреплённые сообщения читать умеешь?",
                            textEn = "Do you ever read pinned messages?",
                            initiativeDelta = -8,
                            opponentReactionRu = "Можно было просто ссылку кинуть без умничанья.",
                            opponentReactionEn = "Could've just sent the link without the snark.",
                            coachNoteRu = "Сарказм тратит твою репутацию на мелочи.",
                            coachNoteEn = "Snark spends social capital on trivial friction."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 3,
                    opponentLineRu = "Давай всё-таки в 16:00 созвонимся «на всякий случай», чтобы я спокойно уснул.",
                    opponentLineEn = "Let's still call at 4 PM 'just in case' so I feel comfortable.",
                    cueRu = "Созвон ради чужой тревожности, без повестки.",
                    cueEn = "A meeting with zero agenda to soothe someone else's anxiety.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Условие повестки",
                            strategyLabelEn = "Agenda gate",
                            textRu = "Если до 15:45 появятся конкретные правки — напиши пункты, и в 16:00 разберём их за 10 минут. Если правок нет — слот освобождаем.",
                            textEn = "If specific edits come up by 3:45, drop bullets and we'll solve them in 10 min at 4:00. If not, we free the slot.",
                            initiativeDelta = +18,
                            opponentReactionRu = "Логично. Посмотрю, если будут вопросы — напишу пунктами.",
                            opponentReactionEn = "Makes sense. I'll review and send bullets if anything comes up.",
                            coachNoteRu = "Правило «нет повестки — нет созвона» вежливо защищает часы глубокой работы.",
                            coachNoteEn = "The 'no agenda, no call' rule protects hours of deep work gracefully."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Согласиться «на всякий случай»",
                            strategyLabelEn = "Accept 'just in case'",
                            textRu = "Хорошо, созвонимся в 16:00.",
                            textEn = "Alright, let's talk at 4 PM.",
                            initiativeDelta = -12,
                            opponentReactionRu = "Отлично, до 16:00!",
                            opponentReactionEn = "Great, talk at 4!",
                            coachNoteRu = "Беспредметный созвон почти всегда съедает 30–40 минут.",
                            coachNoteEn = "Agenda-free calls reliably expand to eat 30–40 minutes."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Отказ без альтернативы",
                            strategyLabelEn = "Flat refusal",
                            textRu = "Никаких созвонов, разбирайся сам.",
                            textEn = "No calls, figure it out yourself.",
                            initiativeDelta = -6,
                            opponentReactionRu = "Ну и ладно.",
                            opponentReactionEn = "Fine then.",
                            coachNoteRu = "Закрыв дверь наглухо, ты теряешь конструктивный контроль, если там реально появится важный нюанс.",
                            coachNoteEn = "Slamming the door shuts out legitimate feedback too."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 4,
                    opponentLineRu = "Посмотрел файл — всё понятно, вопросов нет. Спасибо, созвон отменяем!",
                    opponentLineEn = "Checked the deck — all clear, no questions. Thanks, canceling the call!",
                    cueRu = "Твой фрейм полностью принят.",
                    cueEn = "Your frame was fully adopted.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Закрепить позитивный паттерн",
                            strategyLabelEn = "Reinforce cleanly",
                            textRu = "Супер, удачи завтра на показе.",
                            textEn = "Awesome, good luck with tomorrow's pitch.",
                            initiativeDelta = +12,
                            opponentReactionRu = "Спасибо!",
                            opponentReactionEn = "Thanks!",
                            coachNoteRu = "Тёплая краткость закрепляет уважение и экономит обоим время.",
                            coachNoteEn = "Warm brevity reinforces respect and saves both sides time."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Подколоть",
                            strategyLabelEn = "Rub it in",
                            textRu = "Вот видишь, и не было никакого пожара.",
                            textEn = "See, wasn't a fire after all.",
                            initiativeDelta = -10,
                            opponentReactionRu = "Ладно-ладно...",
                            opponentReactionEn = "Yeah, yeah...",
                            coachNoteRu = "Никогда не добивай человека, который уже согласился с твоими правилами.",
                            coachNoteEn = "Never rub it in after someone already adopted your rule."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Уйти в извинения",
                            strategyLabelEn = "Over-apologize",
                            textRu = "Извини ещё раз, что не мог сразу поговорить!",
                            textEn = "Sorry again I couldn't jump on earlier!",
                            initiativeDelta = -8,
                            opponentReactionRu = "Да ничего, в следующий раз успеешь.",
                            opponentReactionEn = "No worries, next time you'll pick up.",
                            coachNoteRu = "Не извиняйся за защиту своего фокуса — иначе сотрёшь эффект.",
                            coachNoteEn = "Don't apologize for guarding focus — it undoes the boundary."
                        )
                    )
                )
            )
        ),
        SparringScenario(
            id = "spar_5",
            titleRu = "Эмоциональный фрейм «Ты изменился»",
            titleEn = "The 'You've Changed' Frame",
            contextRu = "Знакомый пытается вернуть тебя в старую роль удобного человека после того, как ты стал жёстче беречь время.",
            contextEn = "Acquaintance tries to pull you back into being perpetually available now that you guard your time.",
            opponentRoleRu = "Близкий знакомый",
            opponentRoleEn = "Old Acquaintance",
            initialInitiative = 44,
            turns = listOf(
                SparringTurn(
                    turnNumber = 1,
                    opponentLineRu = "Ты какой-то слишком серьёзный и закрытый стал. Раньше с тобой было проще, а сейчас прямо недоступный весь.",
                    opponentLineEn = "You've gotten so serious and closed off lately. Used to be easier to hang out, now you're always unavailable.",
                    cueRu = "Ностальгическое давление через чувство вины.",
                    cueEn = "Nostalgic guilt pressure to make you abandon discipline.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Спокойное согласие с ростом",
                            strategyLabelEn = "Own your direction calmly",
                            textRu = "Да, сейчас плотно сфокусирован на своих целях — меньше спонтанности. Но на кофе в пятницу вечером с удовольствием выберусь.",
                            textEn = "Yeah, I'm locked into a few big goals right now, so less spontaneous. Still happy to grab coffee Friday evening.",
                            initiativeDelta = +20,
                            opponentReactionRu = "Ну, пятница звучит нормально. Просто показалось, что ты вообще пропал.",
                            opponentReactionEn = "Friday works actually. Just felt like you vanished.",
                            coachNoteRu = "Спокойное владение реальностью + конкретное тёплое предложение полностью обезоруживают упрёк.",
                            coachNoteEn = "Owning your focus calmly plus offering a concrete warm invite disarms the guilt hook completely."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Оправдываться расписанием",
                            strategyLabelEn = "Over-explain schedule",
                            textRu = "Нет, я не закрылся, просто у меня столько дел, я реально зашиваюсь и еле успеваю!",
                            textEn = "No I'm not closed off, I just have so much going on and barely survive!",
                            initiativeDelta = -16,
                            opponentReactionRu = "Все заняты, но для своих время находят.",
                            opponentReactionEn = "Everyone's busy, people still make time for friends.",
                            coachNoteRu = "Суетливые оправдания оставляют инициативу у обвиняющего.",
                            coachNoteEn = "Frantic excuses leave the accuser holding the moral whip."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Принизить его образ жизни",
                            strategyLabelEn = "Judge their lifestyle",
                            textRu = "В отличие от некоторых, я не хочу тратить вечера впустую.",
                            textEn = "Unlike some people, I don't want to waste my evenings.",
                            initiativeDelta = -14,
                            opponentReactionRu = "Ого, простите, ваше величество. Больше не отвлекаю.",
                            opponentReactionEn = "Whoa, excuse me your majesty. Won't bother you again.",
                            coachNoteRu = "Высокомерие — слабая защита, а не сила. Настоящее хладнокровие не унижает других.",
                            coachNoteEn = "Arrogance is fragile ego, not strength. True composure never talks down."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 2,
                    opponentLineRu = "Да ладно, давай сегодня вечером посидим пару часов, завтра же ничего не рухнет, если пропустишь один день.",
                    opponentLineEn = "Come on, hang out tonight for a couple hours — nothing collapses if you skip one night.",
                    cueRu = "Минимизация цены срыва («всего один раз»).",
                    cueEn = "Minimizing the cost of breaking discipline ('just once').",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Твёрдая простота без лекции",
                            strategyLabelEn = "Simple firm boundary",
                            textRu = "Сегодня нет — вечер уже занят. Пятница в 19:00 в силе.",
                            textEn = "Not tonight — evening's already committed. Friday at 7 PM stands.",
                            initiativeDelta = +18,
                            opponentReactionRu = "Упрямый стал. Ладно, пятница в 19:00.",
                            opponentReactionEn = "Stubborn now. Alright, Friday at 7 PM.",
                            coachNoteRu = "Повторение спокойной границы без лишних объяснений (broken record) невозможно продавить.",
                            coachNoteEn = "A calm broken-record boundary with zero excuses leaves nothing to argue against."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Поддаться «на часок»",
                            strategyLabelEn = "Cave for 'one hour'",
                            textRu = "Ладно, забегу на часик, но правда ненадолго.",
                            textEn = "Fine, I'll drop by for an hour, not long.",
                            initiativeDelta = -20,
                            opponentReactionRu = "Вот это наш человек! (Часик превратится в три.)",
                            opponentReactionEn = "Now we're talking! (One hour becomes three.)",
                            coachNoteRu = "Уступка под лёгким уговором ломает внутреннюю опору и учит давить дважды.",
                            coachNoteEn = "Caving on the second nudge teaches others that your first 'no' isn't real."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Читать лекцию о дисциплине",
                            strategyLabelEn = "Preach discipline",
                            textRu = "Если ты пропускаешь один день, ломается дофаминовый контур и привычка!",
                            textEn = "If you skip one day, you break your dopamine loop and habit chain!",
                            initiativeDelta = -8,
                            opponentReactionRu = "Ой, начались подкасты про успешный успех...",
                            opponentReactionEn = "Oh boy, here comes the self-help podcast...",
                            coachNoteRu = "Никогда не объясняй свою систему дисциплины тому, кто её не спрашивал.",
                            coachNoteEn = "Never lecture someone on your discipline system when a simple 'not tonight' works."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 3,
                    opponentLineRu = "Упрямый стал. Надеюсь, когда добьёшься своего, не забудешь, с кем начинал.",
                    opponentLineEn = "Pretty stubborn now. Hope you don't forget people once you make it.",
                    cueRu = "Последняя мягкая проверка на самоиронию и спокойствие.",
                    cueEn = "Final light test of warmth and groundedness.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Спокойная самоирония",
                            strategyLabelEn = "Warm grounded humor",
                            textRu = "Не забуду — кофе в пятницу за мной. До встречи.",
                            textEn = "Won't forget — coffee's on me Friday. See you then.",
                            initiativeDelta = +16,
                            opponentReactionRu = "Ха, ловлю на слове. До пятницы!",
                            opponentReactionEn = "Ha, holding you to that. See you Friday!",
                            coachNoteRu = "Идеальное сочетание: твёрдые границы + лёгкость и достоинство без напряжения.",
                            coachNoteEn = "Ideal balance: unshakeable boundaries paired with effortless warmth."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Холодное молчание",
                            strategyLabelEn = "Cold shrug",
                            textRu = "Время покажет.",
                            textEn = "Time will tell.",
                            initiativeDelta = -4,
                            opponentReactionRu = "Ясно, ну бывай.",
                            opponentReactionEn = "Alright, bye then.",
                            coachNoteRu = "Излишний холод без причины создаёт дистанцию там, где её не нужно.",
                            coachNoteEn = "Unnecessary coldness creates friction where warmth costs nothing."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Доказывать преданность",
                            strategyLabelEn = "Over-reassure",
                            textRu = "Конечно нет, ты же знаешь, как ты мне важен, прости, что сегодня не могу!",
                            textEn = "Of course not, you know how much you matter, sorry about tonight!",
                            initiativeDelta = -10,
                            opponentReactionRu = "Ну посмотрим, как в пятницу не сольёшься.",
                            opponentReactionEn = "We'll see if you don't flake Friday too.",
                            coachNoteRu = "Лишние извинения снова возвращают вину в центр диалога.",
                            coachNoteEn = "Extra apologies quietly re-center guilt."
                        )
                    )
                ),
                SparringTurn(
                    turnNumber = 4,
                    opponentLineRu = "Кстати, можешь в пятницу заодно глянуть мой проект свежим взглядом?",
                    opponentLineEn = "By the way, mind taking a quick look at my project on Friday?",
                    cueRu = "Уважение выросло — теперь к тебе обращаются за экспертизой.",
                    cueEn = "Respect rose — now they seek your sharp perspective.",
                    options = listOf(
                        SparringOption(
                            id = "a",
                            strategyLabelRu = "Принять с ясной рамкой",
                            strategyLabelEn = "Accept with clean frame",
                            textRu = "Конечно, скинь тезисы заранее, чтобы разбор был по делу.",
                            textEn = "Sure, send the key points beforehand so we make it sharp.",
                            initiativeDelta = +14,
                            opponentReactionRu = "Круто, пришлю в четверг!",
                            opponentReactionEn = "Awesome, I'll send them Thursday!",
                            coachNoteRu = "Ты не только отстоял фокус, но и поднял свой статус в общении.",
                            coachNoteEn = "You protected your focus and naturally elevated your standing."
                        ),
                        SparringOption(
                            id = "b",
                            strategyLabelRu = "Отказать резко",
                            strategyLabelEn = "Refuse coldly",
                            textRu = "Нет, я в пятницу отдыхаю.",
                            textEn = "No, I'm off duty Friday.",
                            initiativeDelta = -4,
                            opponentReactionRu = "Понял, не вопрос.",
                            opponentReactionEn = "Fair, never mind.",
                            coachNoteRu = "Право отказать есть, но лёгкий обмен ценностью укрепляет сильные связи.",
                            coachNoteEn = "Valid boundary, though selective generosity strengthens high-trust ties."
                        ),
                        SparringOption(
                            id = "c",
                            strategyLabelRu = "Пообещать больше разумного",
                            strategyLabelEn = "Over-promise",
                            textRu = "Давай я вообще все выходные помогу тебе его переделать!",
                            textEn = "Let me spend the whole weekend rebuilding it with you!",
                            initiativeDelta = -14,
                            opponentReactionRu = "Вау, спасибо огромное!",
                            opponentReactionEn = "Whoa, thanks a ton!",
                            coachNoteRu = "Компенсация вины чрезмерным обещанием разрушает только что выстроенный режим.",
                            coachNoteEn = "Over-promising out of residual guilt undoes the discipline you just protected."
                        )
                    )
                )
            )
        )
    )

    // ==================== 6 BUILT-IN STEELMAN CASES (RU & EN) ====================
    val builtInSteelmanCases: List<SteelmanCase> = listOf(
        SteelmanCase(
            id = "steel_1",
            titleRu = "Жёсткие дедлайны против качества",
            titleEn = "Aggressive Deadlines vs Quality",
            speakerContextRu = "Продакт-менеджер на споре о запуске.",
            speakerContextEn = "Product lead during a launch debate.",
            thesisRu = "«Лучше выпустить сырой продукт сегодня, чем идеальный через полгода — перфекционизм убивает стартапы».",
            thesisEn = "\"Better to ship a rough product today than a perfect one in six months — perfectionism kills startups.\"",
            steelmanOptionsRu = listOf(
                "Оппонент просто ленится проверять баги и хочет быстрее отчитаться перед инвесторами.",
                "Ранний контакт с реальными пользователями быстро проверяет гипотезы спроса и экономит месяцы работы над функциями, которые рынку вообще не нужны.",
                "Иногда полезно не затягивать релизы, если команда успевает."
            ),
            steelmanOptionsEn = listOf(
                "They're just too lazy to QA properly and want to impress investors quickly.",
                "Early exposure to real users validates demand hypotheses fast and prevents burning months building features nobody actually wants.",
                "It can be nice not to delay launches too long when possible."
            ),
            correctSteelmanIdx = 1,
            step1FeedbackRu = "Точный Steelman: ты сформулировал реальную экономическую логику скорости — снижение риска строить ненужное.",
            step1FeedbackEn = "Sharp Steelman: you captured the true economic engine of speed — reducing the risk of building the wrong thing.",
            flawOptionsRu = listOf(
                "Слишком грубая формулировка слова «убивает» демотивирует инженеров.",
                "Тезис смешивает «урезанный функционал» (MVP) с «нерабочей основой»: в нишах с высоким порогом доверия (финансы, данные, безопасность) один критичный сбой сжигает репутацию быстрее, чем задержка на две недели.",
                "Стартапы иногда всё равно закрываются, даже если запускаются быстро."
            ),
            flawOptionsEn = listOf(
                "The harsh word 'kills' can demotivate engineers.",
                "It conflates 'narrow scope' (MVP) with 'broken reliability': in high-trust domains (data, finance, security), one critical failure destroys trust faster than a two-week delay.",
                "Startups sometimes fail anyway even when they launch quickly."
            ),
            correctFlawIdx = 1,
            masterSynthesisRu = "Сильный вывод: урезай объём функций для скорости проверки, но никогда не урезай надёжность ключевого обещания продукта.",
            masterSynthesisEn = "Synthesis: ruthlessly cut feature scope to learn fast, never cut reliability on the core trust promise."
        ),
        SteelmanCase(
            id = "steel_2",
            titleRu = "Тотальная прозрачность в команде",
            titleEn = "Radical Transparency in Teams",
            speakerContextRu = "Основатель предлагает открыть все зарплаты и оценки внутри компании.",
            speakerContextEn = "Founder proposes making all salaries and peer reviews fully public internally.",
            thesisRu = "«Если скрывать нечего, полная открытость цифр и критики делает команду сильнее и честнее».",
            thesisEn = "\"If there's nothing to hide, full transparency on pay and critique makes the team stronger and more honest.\"",
            steelmanOptionsRu = listOf(
                "Открытые правила и критерии оплаты устраняют кулуарную политику, домыслы о «любимчиках» и вынуждают руководство принимать объективно защитимые решения.",
                "Основатель хочет устроить публичный контроль и сталкивать сотрудников лбами.",
                "Прозрачность — приятная ценность, которую все любят на словах."
            ),
            steelmanOptionsEn = listOf(
                "Open pay formulas and evaluation criteria kill backroom politics, eliminate suspicion of favoritism, and force leadership to make objectively defensible decisions.",
                "The founder just wants public surveillance to pit employees against each other.",
                "Transparency is a nice cultural buzzword everyone likes to hear."
            ),
            correctSteelmanIdx = 0,
            step1FeedbackRu = "Верно: сильнейший аргумент — уничтожение подковёрных интриг и дисциплинирование самого руководства.",
            step1FeedbackEn = "Right: the strongest case is eliminating backroom politics and forcing objective standards on leadership.",
            flawOptionsRu = listOf(
                "Людям просто некомфортно говорить о деньгах вслух.",
                "Публичность не отменяет субъективность оценки, а переносит её в «театр на публику»: вместо честной острой критики люди переходят к безопасным политкорректным формулировкам, а неизмеримый вклад (помощь коллегам) обесценивается.",
                "В маленьких офисах все и так примерно знают зарплаты."
            ),
            flawOptionsEn = listOf(
                "People simply feel shy talking about money openly.",
                "Public visibility doesn't remove subjectivity — it creates performative theater: candid critique turns into safe corporate politeness, and hard-to-measure glue work gets undervalued.",
                "In small offices everyone roughly guesses salaries anyway."
            ),
            correctFlawIdx = 1,
            masterSynthesisRu = "Оптимальная граница: делай прозрачными формулы, вилки и правила — но сохраняй приватность индивидуальных разборов и контекста.",
            masterSynthesisEn = "Optimal boundary: make bands, formulas, and criteria transparent while keeping individual feedback private and candid."
        ),
        SteelmanCase(
            id = "steel_3",
            titleRu = "ИИ заменит глубокое обучение навыкам",
            titleEn = "AI Makes Deep Skill Mastery Obsolete",
            speakerContextRu = "Дискуссия об изучении языков, кода и математики в эпоху LLM.",
            speakerContextEn = "Debate on studying coding, languages, and math in the LLM era.",
            thesisRu = "«Нет смысла годами учить алгоритмы и синтаксис — достаточно хорошо писать промпты и проверять результат ИИ».",
            thesisEn = "\"There's no point spending years mastering algorithms and syntax — just prompt well and review AI outputs.\"",
            steelmanOptionsRu = listOf(
                "Так говорят только те, кому лень решать сложные задачи самому.",
                "Когда рутинная генерация кода или перевода дешевеет до нуля, узким горлышком становится постановка задачи, архитектура и скорость итераций — тратить годы на механическую зубрёжку нерационально.",
                "Нейросети действительно умеют писать неплохой код в простых примерах."
            ),
            steelmanOptionsEn = listOf(
                "Only people too lazy to solve hard problems say that.",
                "When routine syntax generation approaches zero cost, the real bottleneck shifts to problem framing, architecture, and iteration speed — spending years on rote memorization yields poor ROI.",
                "LLMs can write decent code for basic examples."
            ),
            correctSteelmanIdx = 1,
            step1FeedbackRu = "Сильный Steelman: фокус на смещении узкого горлышка от рутины к постановке задачи.",
            step1FeedbackEn = "Strong Steelman: nails the bottleneck shift from mechanical output to problem framing.",
            flawOptionsRu = listOf(
                "Интернет может однажды отключиться, и тогда нейросеть не поможет.",
                "Парадокс верификации: чтобы отличить правдоподобную, но скрыто сломанную архитектуру ИИ от верной, нужна собственная глубокая ментальная модель предметной области — без неё «проверка» превращается в слепую веру.",
                "Промпты иногда приходится переписывать несколько раз."
            ),
            flawOptionsEn = listOf(
                "The internet might go down someday and then you'll be stuck.",
                "The verification paradox: spotting plausible-looking yet structurally flawed AI output requires deep internal mental models — without real mastery, 'reviewing' quietly degrades into blind trust.",
                "Prompts sometimes take a few retries to get right."
            ),
            correctFlawIdx = 1,
            masterSynthesisRu = "Синтез: делегируй ИИ рутину, но сознательно тренируй базовые модели и верификацию, чтобы оставаться архитектором, а не оператором кнопки.",
            masterSynthesisEn = "Synthesis: offload boilerplate to AI while deliberately training core mental models so you remain the architect, not a rubber-stamp operator."
        ),
        SteelmanCase(
            id = "steel_4",
            titleRu = "Жёсткий эгоизм в переговорах",
            titleEn = "Zero-Sum Bargaining",
            speakerContextRu = "Спор о стиле ведения деловых сделок.",
            speakerContextEn = "Debate on aggressive negotiation tactics.",
            thesisRu = "«В переговорах нужно выжимать максимум на каждом шаге — уступчивость всегда воспринимают как слабость».",
            thesisEn = "\"Always squeeze maximum value at every step in negotiation — concessions are always read as weakness.\"",
            steelmanOptionsRu = listOf(
                "В разовых рыночных сделках с жёсткими контрагентами чёткие якоря и отказ от бесплатных уступок защищают от эксплуатации и дают объективно лучшие условия.",
                "Агрессивные переговорщики просто компенсируют комплексы.",
                "Иногда в торге полезно называть высокую цену."
            ),
            steelmanOptionsEn = listOf(
                "In one-shot deals with hardened counterparties, firm anchoring and refusing unreciprocated concessions prevent exploitation and capture measurably better terms.",
                "Aggressive negotiators are just overcompensating for insecurities.",
                "Sometimes it helps to name a high price first."
            ),
            correctSteelmanIdx = 0,
            step1FeedbackRu = "Точно: в одноразовых играх с нулевой суммой твёрдое якорение действительно защищает маржу.",
            step1FeedbackEn = "Spot on: in one-shot zero-sum games, firm anchoring genuinely protects margin.",
            flawOptionsRu = listOf(
                "С такими людьми неприятно сидеть за одним столом.",
                "Повторяемость игр и репутационный шлейф: в реальной жизни ключевые сделки многоразовые — партнёр, которого «дожали в ноль», саботирует исполнение на скрытых мелочах и больше никогда не принесёт лучшие возможности.",
                "Иногда можно не угадать с начальной ценой."
            ),
            flawOptionsEn = listOf(
                "It's unpleasant to sit across the table from someone like that.",
                "Iterated games & execution risk: most high-value relationships repeat — a counterparty squeezed to zero quietly sabotages uncontracted edge cases and routes future upside elsewhere.",
                "You might misjudge the initial asking price."
            ),
            correctFlawIdx = 1,
            masterSynthesisRu = "Сильный переговорщик жёсток к условиям и границам, но следит, чтобы сильный партнёр тоже выходил со стимулом качественно выполнить сделку.",
            masterSynthesisEn = "Elite negotiators hold firm boundaries while ensuring strong counterparties leave with genuine incentive to execute well."
        ),
        SteelmanCase(
            id = "steel_5",
            titleRu = "Интуиция против системного анализа",
            titleEn = "Gut Instinct vs Analytical Frameworks",
            speakerContextRu = "Опытный предприниматель критикует таблицы оценки решений.",
            speakerContextEn = "Veteran operator critiques structured decision spreadsheets.",
            thesisRu = "«Сложные таблицы и расчёты только маскируют страх — лучшие решения принимаются быстро по чутью».",
            thesisEn = "\"Complex spreadsheets just disguise fear — the best decisions are made fast on gut instinct.\"",
            steelmanOptionsRu = listOf(
                "Он просто не умеет работать с данными и боится, что цифры докажут его неправоту.",
                "Экспертная интуиция — это сжатый годами опыт распознавания паттернов; в условиях высокой неопределённости псевдо-точные модели создают иллюзию контроля и ведут к параличу анализа.",
                "Иногда интуиция действительно помогает сэкономить время."
            ),
            steelmanOptionsEn = listOf(
                "They just can't read spreadsheets and fear data will prove them wrong.",
                "Domain-trained intuition is compressed pattern recognition; under high uncertainty, pseudo-precise models often create false confidence and analysis paralysis.",
                "Gut feelings can sometimes save time."
            ),
            correctSteelmanIdx = 1,
            step1FeedbackRu = "Отлично: ты признал реальную силу сжатого экспертного опыта и ловушку псевдо-точности.",
            step1FeedbackEn = "Strong: you captured the real value of trained pattern recognition and the trap of false precision.",
            flawOptionsRu = listOf(
                "Не у всех людей одинаково развита интуиция.",
                "Интуиция надёжна только в стабильных средах с быстрой и честной обратной связью (как шахматы); в новых средах, под стрессом или при сделках с редким исходом «чутьё» неотличимо от когнитивных искажений и переуверенности.",
                "Таблицы бывают полезны для презентации команде."
            ),
            flawOptionsEn = listOf(
                "Not everyone is born with the same intuition.",
                "Intuition only calibrates in stable environments with fast, clean feedback (like chess); in novel domains, under stress, or on rare bets, 'gut feel' is indistinguishable from overconfident bias.",
                "Spreadsheets are helpful when presenting to teams."
            ),
            correctFlawIdx = 1,
            masterSynthesisRu = "Используй чутьё для скорости на знакомом поле и генерации гипотез, но проверяй необратимые и редкие ставки числами и калибровкой.",
            masterSynthesisEn = "Use intuition for speed in familiar loops and idea generation, then audit irreversible or novel bets with explicit probabilities."
        ),
        SteelmanCase(
            id = "steel_6",
            titleRu = "Жёсткая рутина убивает креативность",
            titleEn = "Strict Routine Kills Creativity",
            speakerContextRu = "Творческий коллега спорит с системой ежедневного режима.",
            speakerContextEn = "Creative peer argues against structured daily discipline.",
            thesisRu = "«Жёсткое расписание и трекеры превращают человека в робота — настоящие прорывы приходят только из свободы и спонтанности».",
            thesisEn = "\"Rigid schedules and trackers turn you into a robot — real breakthroughs only come from freedom and spontaneity.\"",
            steelmanOptionsRu = listOf(
                "Если каждый час забит механическими галочками без права на отклонение, мозг остаётся в режиме исполнителя и теряет пространство для случайных ассоциаций и глубокого поиска.",
                "Он просто ищет красивое оправдание своей прокрастинации.",
                "Отдых и свобода иногда нужны каждому человеку."
            ),
            steelmanOptionsEn = listOf(
                "When every hour is packed with mechanical checkboxes and zero slack, the mind stays locked in execution mode and loses the open space needed for non-obvious connections.",
                "They're just dressing up procrastination in poetic words.",
                "Rest and freedom are nice to have now and then."
            ),
            correctSteelmanIdx = 0,
            step1FeedbackRu = "Сильная реконструкция: перегруженный контроль действительно душит режим свободных ассоциаций.",
            step1FeedbackEn = "Solid reconstruction: micromanaging every minute genuinely starves associative thinking.",
            flawOptionsRu = listOf(
                "Роботы тоже иногда решают полезные задачи.",
                "Тезис путает «структуру защиты внимания» с «забитым расписанием»: без защищённого регулярного окна фокуса спонтанность почти всегда захватывается дешёвым дофамином, а не глубоким творчеством.",
                "Многие известные писатели вставали рано утром."
            ),
            flawOptionsEn = listOf(
                "Robots solve useful tasks too.",
                "It confuses 'attention-protecting structure' with 'over-scheduled busywork': without protected recurring focus blocks, unstructured freedom is usually hijacked by cheap dopamine rather than deep creation.",
                "Many famous writers woke up early."
            ),
            correctFlawIdx = 1,
            masterSynthesisRu = "Дисциплина нужна не для контроля каждой минуты, а чтобы ежедневно расчищать защищённое окно, внутри которого уже возможна настоящая творческая свобода.",
            masterSynthesisEn = "Discipline isn't about micromanaging minutes — it's the wall that protects daily uncluttered space where real creative breakthroughs happen."
        )
    )
}
