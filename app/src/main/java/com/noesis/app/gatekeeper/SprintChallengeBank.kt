package com.noesis.app.gatekeeper

import com.noesis.app.core.designsystem.CognitiveSkill

/**
 * Compact, high-signal Sprint challenges (2-5 min) used exclusively for Gatekeeper Proof-of-Work unlocks
 * and Strict Focus override verification. Primary learning happens in Deep Mode (20-60+ min).
 */
data class SprintChallenge(
    val id: String,
    val skill: CognitiveSkill,
    val tag: String,
    val prompt: String,
    val codeOrData: String? = null,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

object SprintChallengeBank {

    val all: List<SprintChallenge> = listOf(
        SprintChallenge(
            id = "sp_cyber_1",
            skill = CognitiveSkill.CYBER,
            tag = "CTF · Base64",
            prompt = "Декодируйте Base64-токен из заголовка авторизации:",
            codeOrData = "Authorization: Basic Rk9DVVNfT04=",
            options = listOf("FOCUS_ON", "OPEN_APP", "TOKEN_OK", "ADMIN_99"),
            correctIndex = 0,
            explanation = "RK9DVVNfT04= → Rk9DVVNfT04= декодируется по 6 бит в ASCII-строку FOCUS_ON."
        ),
        SprintChallenge(
            id = "sp_cyber_2",
            skill = CognitiveSkill.CYBER,
            tag = "Код · Поиск бага",
            prompt = "Что выведет Python-фрагмент и в чём скрытая ловушка?",
            codeOrData = """
                def add_item(x, buf=[]):
                    buf.append(x)
                    return len(buf)
                print(add_item(1), add_item(2), add_item(3))
            """.trimIndent(),
            options = listOf("1 1 1", "1 2 3", "0 1 2", "TypeError"),
            correctIndex = 1,
            explanation = "Мутабельный аргумент по умолчанию buf=[] создаётся один раз при определении функции и накапливает элементы: 1, 2, 3."
        ),
        SprintChallenge(
            id = "sp_cyber_3",
            skill = CognitiveSkill.CYBER,
            tag = "CTF · Цезарь ROT+3",
            prompt = "Строка зашифрована сдвигом Цезаря +3 (A→D). Восстановите исходное слово:",
            codeOrData = "ORJLF",
            options = listOf("LOGIC", "LINUX", "LOCAL", "LOCKR"),
            correctIndex = 0,
            explanation = "Сдвигаем каждую букву назад на 3: O→L, R→O, J→G, L→I, C→C → LOGIC."
        ),
        SprintChallenge(
            id = "sp_cyber_4",
            skill = CognitiveSkill.CYBER,
            tag = "Олимпиада · Инвариант",
            prompt = "На доске написаны числа 1, 2, 3, ..., 15. За ход стирают два числа a и b и пишут |a - b|. Может ли в конце остаться число 1?",
            options = listOf(
                "Нет, сумма всегда чётная",
                "Да, сумма 1..15 равна 120 (чётна), значит 1 невозможно",
                "Да, чётность суммы меняется случайно",
                "Нет, останется минимум 2"
            ),
            correctIndex = 0,
            explanation = "Замена (a, b) на |a - b| сохраняет чётность суммы. Сумма 1..15 = 15×16/2 = 120 (чётна), поэтому нечётное число 1 остаться не может."
        ),
        SprintChallenge(
            id = "sp_strat_1",
            skill = CognitiveSkill.STRATEGY,
            tag = "Дедукция · Противоречие",
            prompt = "Курьер утверждает, что вышел из лифта на 12-м этаже в 14:05, передал конверт и уехал вниз. Камера холла зафиксировала его вход в лифт в 14:04, а журнал СКУД показывает, что лифт стоял на техобслуживании с 14:00 до 14:15. Что достоверно следует?",
            options = listOf(
                "Часы камеры спешат на 15 минут",
                "Курьер использовал лестницу, но солгал про лифт, либо видео холла подменено",
                "Получатель конверта был соучастником",
                "Журнал СКУД ошибочен"
            ),
            correctIndex = 1,
            explanation = "Если СКУД верен, физически войти в лифт в 14:04 и выйти в 14:05 невозможно: противоречие между показанием/камерой и журналом обслуживания."
        ),
        SprintChallenge(
            id = "sp_strat_2",
            skill = CognitiveSkill.STRATEGY,
            tag = "Когнитивное искажение",
            prompt = "«Наш новый скрипт фильтрации работает идеально: 100% клиентов, оставшихся в системе за квартал, не пожаловались на сбой». Какая ошибка в рассуждении?",
            options = listOf(
                "Ошибка выжившего (Survivorship Bias)",
                "Эффект якоря (Anchoring)",
                "Ошибка невозвратных затрат",
                "Соломенное чучело"
            ),
            correctIndex = 0,
            explanation = "Не учтены клиенты, которые ушли именно из-за сбоя — анализ проводится только по «выжившей» выборке."
        ),
        SprintChallenge(
            id = "sp_strat_3",
            skill = CognitiveSkill.STRATEGY,
            tag = "Теория игр · Стимулы",
            prompt = "Поставщик предлагает жёсткий штраф себе в контракте за задержку на 1 день, но просит право в одностороннем порядке менять спецификацию сырья. Где скрытый риск?",
            options = listOf(
                "Он компенсирует срок снижением себестоимости и качества сырья",
                "Он уверен в идеальной логистике",
                "Это стандартная страховка от инфляции",
                "Риска нет, штраф защищает заказчика"
            ),
            correctIndex = 0,
            explanation = "Асимметрия стимулов: штраф жёстко фиксирует измеримый KPI (срок), а открытая лазейка в качестве позволяет оптимизировать маржу в ущерб заказчику."
        ),
        SprintChallenge(
            id = "sp_chess_1",
            skill = CognitiveSkill.CHESS,
            tag = "Шахматы · Тактика",
            prompt = "Белые: Крg1, Лe1, Фd3, п. f2, g2, h2. Чёрные: Крg8, Лd8, Фc7, п. f7, g7, h7. Чёрный ферзь только что взял пешку на c2. Почему ход 1. Лe8+! выигрывает сразу?",
            codeOrData = "Мотив: Слабость 8-й горизонтали + отвлечение",
            options = listOf(
                "После 1...Лxe8 остаётся мат? Нет, это двойной удар на ферзя и ладью",
                "Мат на 8-й горизонтали форсирован после Лe8+ Лxe8",
                "1. Лe8+ Лxe8 — белые теряют ладью, тактика не работает без второй ладьи",
                "Белые выигрывают ферзя ходом Фd8+"
            ),
            correctIndex = 2,
            explanation = "Классическая проверка расчёта: при единственной ладье на e1 и без контроля поля e8 ферзём ход 1. Лe8+ просто отдаёт ладью после Лxe8! Всегда проверяйте защиту опорного поля."
        ),
        SprintChallenge(
            id = "sp_chess_2",
            skill = CognitiveSkill.CHESS,
            tag = "Шахматы · План",
            prompt = "В Итальянской партии (1.e4 e5 2.Nf3 Nc6 3.Bc4 Bc5 4.c3 Nf6) зачем белые играют 4.c3 вместо немедленного развития коня на c3?",
            options = listOf(
                "Чтобы подготовить захват центра ходом d2-d4 и открыть диагональ ферзю",
                "Чтобы предотвратить ход чёрных ...Bg4",
                "Чтобы подготовить рокировку в длинную сторону",
                "Чтобы перевести коня на a3"
            ),
            correctIndex = 0,
            explanation = "Ход 4.c3 строит мощный пешечный центр d2-d4 с темпом против слона c5 и освобождает поле c2 для отступления собственного слона."
        ),
        SprintChallenge(
            id = "sp_eq_1",
            skill = CognitiveSkill.EQ,
            tag = "EQ · FACS",
            prompt = "Собеседник слегка приподнимает только ОДИН уголок рта (асимметрично, AU14), глаза при этом спокойны и не щурятся. Какую микроэмоцию по Полу Экману вы видите?",
            options = listOf(
                "Презрение (ощущение превосходства)",
                "Искренняя радость (улыбка Дюшена)",
                "Подавленный страх",
                "Внезапное удивление"
            ),
            correctIndex = 0,
            explanation = "AU14 (одностороннее натяжение/подъём уголка рта) — единственный строго асимметричный маркер в FACS, сигнализирующий о презрении."
        ),
        SprintChallenge(
            id = "sp_eq_2",
            skill = CognitiveSkill.EQ,
            tag = "EQ · Манипуляция",
            prompt = "Коллега говорит: «Конечно, ты можешь отказаться переделывать мой отчёт в субботу — просто я думал, что тебе важен общий результат команды». Как ответить хладнокровно?",
            options = listOf(
                "«Мне важен результат, поэтому в понедельник в 10:00 помогу разобрать узкие места. Суббота у меня закрыта»",
                "«Не перекладывай на меня вину, ты сам сорвал дедлайн!»",
                "«Ладно, скидывай, посмотрю вечером»",
                "Промолчать и не отвечать до понедельника"
            ),
            correctIndex = 0,
            explanation = "Обезвреживаем ложную дилемму (вина/лояльность), отделяя ценность команды от нарушения личных границ, и фиксируем конструктивные рамки."
        ),
        SprintChallenge(
            id = "sp_mem_1",
            skill = CognitiveSkill.MEMORY,
            tag = "Память · Логика ЧБК",
            prompt = "Какой принцип делает Дворец памяти (Метод локусов) в 3–5 раз эффективнее механического повторения?",
            options = listOf(
                "Привязка абстрактных данных к пространственной памяти гиппокампа и ярким визуальным действиям",
                "Многократное проговаривание вслух перед сном",
                "Запись информации синей ручкой",
                "Снижение когнитивной нагрузки за счёт отказа от образов"
            ),
            correctIndex = 0,
            explanation = "Гиппокамп эволюционно оптимизирован для пространственной навигации; связывая факты с маршрутом, мозг создаёт устойчивые индексы извлечения."
        )
    )

    fun pickForMode(mode: String, count: Int): List<SprintChallenge> {
        val filtered = when (mode) {
            "chess" -> all.filter { it.skill == CognitiveSkill.CHESS }
            "strategy" -> all.filter { it.skill == CognitiveSkill.STRATEGY }
            "cyber" -> all.filter { it.skill == CognitiveSkill.CYBER }
            "eq" -> all.filter { it.skill == CognitiveSkill.EQ }
            "memory" -> all.filter { it.skill == CognitiveSkill.MEMORY }
            else -> all
        }.ifEmpty { all }
        return (filtered.shuffled() + all.shuffled()).distinctBy { it.id }.take(count.coerceAtLeast(1))
    }
}
