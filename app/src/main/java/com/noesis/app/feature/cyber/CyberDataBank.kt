package com.noesis.app.feature.cyber

import com.noesis.app.data.packs.CtfArtifactFile
import com.noesis.app.data.packs.CtfChainMission
import com.noesis.app.data.packs.CtfStage
import com.noesis.app.data.packs.DeepOlympiadProblem
import com.noesis.app.data.packs.OlympiadStep

/**
 * Flagship Deep Mode Cyber & Olympiad Bank:
 * - 3 Multi-Stage Interconnected CTF Chains (4 stages each: noisy logs -> crypto workbench -> multi-file code audit -> flag synthesis)
 * - 4 Deep Multi-Step Olympiad Problems with verified intermediate proof milestones & 3-level Socratic hints
 */
object CyberDataBank {

    val builtInCtfChains: List<CtfChainMission> = listOf(
        // ==================== CTF CHAIN 1: DARK PROXY ====================
        CtfChainMission(
            id = "ctf_chain_dark_proxy",
            codeName = "OP-PROXY-01",
            title = "Операция «Тёмный прокси» (4 этапа)",
            estimatedMinutes = 35,
            difficultyElo = 1520,
            briefing = "Ночью из корпоративного API утекли аудит-таблицы клиентов. В вашем распоряжении шумные логи Nginx, перехваченная зашифрованная нагрузка и два исходных файла бэкенда (`middleware.py` и `auth.py`). Пройдите все 4 связанных этапа: каждый артефакт открывает ключ к следующему шагу.",
            stages = listOf(
                CtfStage(
                    stageNumber = 1,
                    kind = "LOG_FORENSICS",
                    title = "Этап 1 · Форензика шумных логов Nginx",
                    objective = "Отфильтруйте штатные healthcheck-и и шумные 404-сканеры, найдите IP реального атакующего, получившего 200 OK на внутренний эндпоинт, и извлеките Base64-токен из его заголовка X-Trace-Blob.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "nginx_access.log",
                            language = "log",
                            content = """
                                02:11:01 10.0.0.2   GET  /healthz                       200  12B  ua="kube-probe/1.28"
                                02:11:04 45.95.147.8 GET /.env                          404 162B  ua="python-requests"
                                02:11:05 45.95.147.8 GET /wp-login.php                  404 162B  ua="python-requests"
                                02:11:12 10.0.0.2   GET  /healthz                       200  12B  ua="kube-probe/1.28"
                                02:11:18 192.168.4.11 POST /api/v1/login                200 418B  user="m.ivanova"
                                02:11:25 185.220.101.4 GET /admin                       403 190B  ua="curl/8.1"
                                02:11:31 10.0.0.2   GET  /metrics                       200 942B  ua="Prometheus/2.47"
                                02:11:44 91.108.56.14 POST /api/v1/orders               201 312B  user="k.petrov"
                                02:12:02 10.0.0.2   GET  /healthz                       200  12B  ua="kube-probe/1.28"
                                02:12:09 77.88.55.90 GET /robots.txt                    200  68B  ua="Mozilla/5.0"
                                02:12:17 203.0.113.77 GET /internal/export              401 124B  hdr="X-Internal-Proxy: false"
                                02:12:21 203.0.113.77 GET /internal/export              200 4.8MB hdr="X-Internal-Proxy: true; X-Trace-Blob: U0hBRE9XX0tFWV80Mg=="
                                02:12:29 45.95.147.8 GET /phpmyadmin                    404 162B  ua="python-requests"
                                02:12:35 10.0.0.2   GET  /healthz                       200  12B  ua="kube-probe/1.28"
                                02:12:41 203.0.113.77 POST /internal/dump               200 9.1MB payload_hex="0543445e4f58444b46054b5f4e435e"
                                02:12:50 10.0.0.2   GET  /metrics                       200 942B  ua="Prometheus/2.47"
                            """.trimIndent()
                        )
                    ),
                    showCryptoWorkbench = false,
                    question = "Укажите IP-адрес реального атакующего (получившего 200 OK на /internal/export):",
                    acceptedAnswers = listOf("203.0.113.77"),
                    hints = listOf(
                        "Игнорируйте 10.0.0.2 (kube-probe/Prometheus) и сканеры с кодами 404/403.",
                        "Ищите строку с аномально большим объёмом ответа (4.8MB / 9.1MB) и кодом 200.",
                        "Строка в 02:12:21: IP 203.0.113.77 получил 200 OK, передав X-Internal-Proxy: true."
                    ),
                    extractedArtifactNote = "Извлечено из Этапа 1 → IP: 203.0.113.77 · Base64-токен: U0hBRE9XX0tFWV80Mg== · Hex-нагрузка: 0543445e4f58444b46054b5f4e435e"
                ),
                CtfStage(
                    stageNumber = 2,
                    kind = "CRYPTO_DECODE",
                    title = "Этап 2 · Декодирование артефакта (Base64 + XOR)",
                    objective = "Откройте встроенный Крипто-верстак ниже: (1) декодируйте Base64-строку U0hBRE9XX0tFWV80Mg==, чтобы узнать числовой ключ XOR, (2) расшифруйте Hex-нагрузку 0543445e4f58444b46054b5f4e435e этим ключом.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "captured_artifacts.txt",
                            language = "txt",
                            content = """
                                [Extracted from nginx_access.log @ 02:12:21..02:12:41]
                                X-Trace-Blob (Base64) : U0hBRE9XX0tFWV80Mg==
                                payload_hex  (XOR)    : 0543445e4f58444b46054b5f4e435e
                            """.trimIndent()
                        )
                    ),
                    showCryptoWorkbench = true,
                    question = "Какой скрытый путь эндпоинта зашифрован в payload_hex?",
                    acceptedAnswers = listOf("/internal/audit"),
                    hints = listOf(
                        "Вставьте U0hBRE9XX0tFWV80Mg== в Крипто-верстак (режим Base64) — в конце строки будет двузначное число.",
                        "Base64 декодируется в SHADOW_KEY_42 → ваш однобайтовый XOR-ключ равен 42.",
                        "Переключите верстак в режим Hex XOR, вставьте 0543445e4f58444b46054b5f4e435e и ключ 42 → получите /internal/audit."
                    ),
                    extractedArtifactNote = "Извлечено из Этапа 2 → Ключ XOR: 42 · Скрытый маршрут: /internal/audit"
                ),
                CtfStage(
                    stageNumber = 3,
                    kind = "MULTI_FILE_AUDIT",
                    title = "Этап 3 · Многофайловый аудит (middleware.py + auth.py)",
                    objective = "Изучите два связанных файла сервиса и определите точную логическую уязвимость, позволившую внешнему IP 203.0.113.77 обойти проверку JWT.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "middleware.py",
                            language = "python",
                            content = """
                                def route_guard(request, next_handler):
                                    # Trust internal ingress flag to speed up microservice calls
                                    if request.headers.get("X-Internal-Proxy") == "true":
                                        request.context["trusted_internal"] = True
                                    else:
                                        request.context["trusted_internal"] = False
                                    return next_handler(request)
                            """.trimIndent()
                        ),
                        CtfArtifactFile(
                            fileName = "auth.py",
                            language = "python",
                            content = """
                                def require_admin(request):
                                    if request.context.get("trusted_internal"):
                                        # Skip JWT verification for trusted internal mesh
                                        return AdminSession(actor="internal-mesh")

                                    token = request.headers.get("Authorization", "")
                                    if not token.startswith("Bearer "):
                                        raise Http401("Missing token")
                                    return verify_jwt_rs256(token[7:], required_role="ADMIN")
                            """.trimIndent()
                        )
                    ),
                    showCryptoWorkbench = false,
                    question = "Выберите точную первопричину обхода авторизации:",
                    acceptedAnswers = listOf("Доверие подделываемому клиентскому HTTP-заголовку X-Internal-Proxy без проверки источника/подписи"),
                    quickOptions = listOf(
                        "Алгоритм RS256 в verify_jwt_rs256 уязвим к перебору паролей",
                        "Доверие подделываемому клиентскому HTTP-заголовку X-Internal-Proxy без проверки источника/подписи",
                        "В функции require_admin пропущен блок try/except для Http401",
                        "Заголовок Authorization проверяется регистрозависимо"
                    ),
                    hints = listOf(
                        "Сравните, как request.context['trusted_internal'] устанавливается в middleware.py и используется в auth.py.",
                        "Nginx не удалил заголовок X-Internal-Proxy от внешнего клиента 203.0.113.77.",
                        "Любой внешний пользователь мог передать X-Internal-Proxy: true и полностью пропустить verify_jwt_rs256."
                    ),
                    extractedArtifactNote = "Извлечено из Этапа 3 → Уязвимость: Trust Boundary Bypass через незащищённый заголовок X-Internal-Proxy"
                ),
                CtfStage(
                    stageNumber = 4,
                    kind = "EXPLOIT_SYNTHESIS",
                    title = "Этап 4 · Ремедиация и фиксация флага",
                    objective = "Выберите архитектурно правильное исправление (не костыль!), чтобы закрыть цепочку атаки и получить финальный флаг.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "incident_summary.md",
                            language = "md",
                            content = """
                                Attacker IP : 203.0.113.77
                                Hidden API  : /internal/audit
                                Root Cause  : middleware.py trusts raw X-Internal-Proxy header from untrusted edge
                            """.trimIndent()
                        )
                    ),
                    showCryptoWorkbench = false,
                    question = "Какое исправление полностью устраняет класс уязвимости по принципу Zero Trust?",
                    acceptedAnswers = listOf("Удалить обход по HTTP-заголовку: требовать mTLS / подписанный сервисный JWT на каждом внутреннем вызове и вырезать X-Internal-* на периметре"),
                    quickOptions = listOf(
                        "Переименовать заголовок в X-Secret-Internal-Flag-99 (security by obscurity)",
                        "Заблокировать один IP-адрес 203.0.113.77 в фаерволе",
                        "Удалить обход по HTTP-заголовку: требовать mTLS / подписанный сервисный JWT на каждом внутреннем вызове и вырезать X-Internal-* на периметре",
                        "Перенести эндпоинт на другой порт"
                    ),
                    hints = listOf(
                        "Блокировка одного IP или переименование заголовка легко обходятся.",
                        "В Zero Trust внутренние сервисы обязаны аутентифицировать друг друга криптографически (mTLS / JWT)."
                    ),
                    extractedArtifactNote = "Операция завершена! Флаг: NOESIS{PROXY_HEADER_TRUST_BYPASS}"
                )
            ),
            finalFlag = "NOESIS{PROXY_HEADER_TRUST_BYPASS}",
            postMortem = "Вы раскрутили полную цепочку инцидента: (1) выделили аномальный трафик 203.0.113.77 из шума логов, (2) декодировали многослойную нагрузку Base64 → XOR(42) → /internal/audit, (3) нашли пересечение логики в двух файлах (middleware.py + auth.py) и (4) выбрали Zero Trust-исправление."
        ),

        // ==================== CTF CHAIN 2: INSIDER COMMIT ====================
        CtfChainMission(
            id = "ctf_chain_insider_commit",
            codeName = "OP-COMMIT-02",
            title = "Операция «Инсайдерский коммит» (4 этапа)",
            estimatedMinutes = 35,
            difficultyElo = 1560,
            briefing = "После ночного деплоя B2B-портала один из клиентов сообщил, что увидел чужие счета в сортировке отчётов. Расследуйте CI-логи, расшифруйте скрытый секрет через Крипто-верстак и проведите аудит `repo.py` + `rbac.py`.",
            stages = listOf(
                CtfStage(
                    stageNumber = 1,
                    kind = "LOG_FORENSICS",
                    title = "Этап 1 · Аудит CI/CD и Git-логов",
                    objective = "Найдите хэш коммита, прошедшего в production в обход обязательного код-ревью (--no-verify / force-push), и зафиксируйте зашифрованную переменную CI_SALT.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "ci_pipeline.log",
                            language = "log",
                            content = """
                                [01:02:11] commit 4a18bc2 author=a.kuznetsov  review=APPROVED(2)  branch=main  msg="fix pagination offset"
                                [01:14:09] commit 8c91fe0 author=v.orlova     review=APPROVED(2)  branch=main  msg="update pdf template"
                                [01:30:44] build  #9042   status=PASSED       tests=412/412       time=48s
                                [01:47:19] commit 9f7d3a1 author=d.volkov     review=SKIPPED(0)   branch=main  flag=--force-override msg="hotfix sort perf"
                                [01:47:20] env    CI_SALT_ROT7="ZHSA_WYVK_9"  injected_by=d.volkov
                                [01:48:02] deploy prod-eu status=SUCCESS      commit=9f7d3a1
                                [02:00:00] cron   backup  status=OK           size=1.4GB
                            """.trimIndent()
                        )
                    ),
                    question = "Введите 7-символьный хэш подозрительного коммита, влитого без ревью:",
                    acceptedAnswers = listOf("9f7d3a1"),
                    hints = listOf(
                        "Проверьте колонку review= в каждой строке.",
                        "Коммит 9f7d3a1 прошёл с review=SKIPPED(0) и флагом --force-override."
                    ),
                    extractedArtifactNote = "Артефакт Этапа 1 → Коммит: 9f7d3a1 · Шифр Цезаря (+7): ZHSA_WYVK_9"
                ),
                CtfStage(
                    stageNumber = 2,
                    kind = "CRYPTO_DECODE",
                    title = "Этап 2 · Расшифровка CI_SALT (Цезарь ROT+7)",
                    objective = "Используйте Крипто-верстак в режиме Цезаря (сдвиг назад на 7), чтобы расшифровать строку ZHSA_WYVK_9.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "ci_env_dump.txt",
                            language = "txt",
                            content = "CI_SALT_ROT7 = ZHSA_WYVK_9\n# Note: only A-Z shifted by +7; digits & underscores unchanged."
                        )
                    ),
                    showCryptoWorkbench = true,
                    question = "Введите расшифрованное значение переменной CI_SALT:",
                    acceptedAnswers = listOf("SALT_PROD_9"),
                    hints = listOf(
                        "Выберите режим Цезаря в верстаке и выставите сдвиг -7 (или +19).",
                        "Z→S, H→A, S→L, A→T → получается SALT_PROD_9."
                    ),
                    extractedArtifactNote = "Артефакт Этапа 2 → Реальная соль: SALT_PROD_9"
                ),
                CtfStage(
                    stageNumber = 3,
                    kind = "MULTI_FILE_AUDIT",
                    title = "Этап 3 · Аудит repo.py + rbac.py (SQLi + IDOR)",
                    objective = "Сравните два файла и найдите, как параметр `sort_by` позволяет извлечь данные чужого арендатора (tenant).",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "rbac.py",
                            language = "python",
                            content = """
                                def get_invoice_report(user, sort_by):
                                    # RBAC passes current tenant_id correctly
                                    return repo.list_invoices(
                                        tenant_id=user.tenant_id,
                                        sort_by=sort_by
                                    )
                            """.trimIndent()
                        ),
                        CtfArtifactFile(
                            fileName = "repo.py",
                            language = "python",
                            content = """
                                def list_invoices(tenant_id: int, sort_by: str):
                                    # Parameterized tenant_id, BUT raw f-string in ORDER BY!
                                    sql = f"SELECT id, amount FROM invoices WHERE tenant_id = %s ORDER BY {sort_by}"
                                    return db.execute(sql, (tenant_id,))
                            """.trimIndent()
                        )
                    ),
                    question = "В чём точная уязвимость, несмотря на параметризацию `tenant_id`?",
                    acceptedAnswers = listOf("Неэкранированная подстановка f-string в ORDER BY позволяет выполнить SQL-инъекцию (CASE/UNION/boolean blind) и обойти изоляцию"),
                    quickOptions = listOf(
                        "Тип tenant_id: int слишком мал для больших баз данных",
                        "Неэкранированная подстановка f-string в ORDER BY позволяет выполнить SQL-инъекцию (CASE/UNION/boolean blind) и обойти изоляцию",
                        "Ошибка в названии таблицы invoices",
                        "Отсутствует LIMIT в конце запроса"
                    ),
                    hints = listOf(
                        "Параметризация защищает %s, но не защищает динамическую подстановку `{sort_by}`.",
                        "Через `ORDER BY (CASE WHEN ...)` злоумышленник извлекает данные любых таблиц побитово."
                    ),
                    extractedArtifactNote = "Артефакт Этапа 3 → SQLi через нефильтрованный ORDER BY {sort_by}"
                ),
                CtfStage(
                    stageNumber = 4,
                    kind = "EXPLOIT_SYNTHESIS",
                    title = "Этап 4 · Патч и закрытие инцидента",
                    objective = "Выберите надёжную защиту для динамической сортировки в SQL.",
                    files = listOf(
                        CtfArtifactFile("patch_review.txt", "txt", "Нужно безопасно поддерживать сортировку по дате, сумме и статусу.")
                    ),
                    question = "Какой паттерн полностью закрывает SQLi в ORDER BY?",
                    acceptedAnswers = listOf("Строгий белый список (allowlist) допустимых колонок в словаре, маппящий ключ API на константный SQL-идентификатор"),
                    quickOptions = listOf(
                        "Запретить пробелы и слово SELECT через регулярное выражение (blacklist)",
                        "Строгий белый список (allowlist) допустимых колонок в словаре, маппящий ключ API на константный SQL-идентификатор",
                        "Обрезать строку sort_by до 20 символов",
                        "Скрыть текст ошибок SQL от пользователя"
                    ),
                    hints = listOf("Чёрные списки всегда обходятся комментариями /**/ или подзапросами; для имён колонок работает только allowlist."),
                    extractedArtifactNote = "Операция завершена! Флаг: NOESIS{ALLOWLIST_ORDER_BY_GUARD}"
                )
            ),
            finalFlag = "NOESIS{ALLOWLIST_ORDER_BY_GUARD}",
            postMortem = "Частичная параметризация создаёт иллюзию безопасности: достаточно одной невалидированной интерполяции в ORDER BY / GROUP BY, чтобы открыть полноценную слепую SQL-инъекцию. Плюс защита ветки main должна блокировать --force-override технически."
        ),

        // ==================== CTF CHAIN 3: BILLING RACE CONDITION ====================
        CtfChainMission(
            id = "ctf_chain_billing_toctou",
            codeName = "OP-TOCTOU-03",
            title = "Операция «Призрак в биллинге» (4 этапа)",
            estimatedMinutes = 35,
            difficultyElo = 1600,
            briefing = "С баланса пользователя с $100 удалось вывести $300 за одну секунду без взлома пароля и без SQL-инъекций. Разберите логи платёжного шлюза, проанализируйте псевдокод и найдите критическую гонку потоков в двух Kotlin-файлах.",
            stages = listOf(
                CtfStage(
                    stageNumber = 1,
                    kind = "LOG_FORENSICS",
                    title = "Этап 1 · Миллисекундный анализ платёжных логов",
                    objective = "Найдите точный временной паттерн аномальных запросов вывода средств.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "billing_gateway.log",
                            language = "log",
                            content = """
                                14:01:02.110 uid=4091 action=DEPOSIT  amount=+100.00 balance_after=100.00
                                14:01:15.400 uid=2201 action=WITHDRAW amount=-20.00  balance_after=80.00
                                14:02:00.011 uid=4091 action=WITHDRAW req=A amount=-100.00 read_bal=100.00
                                14:02:00.012 uid=4091 action=WITHDRAW req=B amount=-100.00 read_bal=100.00
                                14:02:00.013 uid=4091 action=WITHDRAW req=C amount=-100.00 read_bal=100.00
                                14:02:00.095 uid=4091 commit=A status=OK
                                14:02:00.097 uid=4091 commit=B status=OK
                                14:02:00.099 uid=4091 commit=C status=OK
                            """.trimIndent()
                        )
                    ),
                    question = "Введите ID пользователя (uid), эксплуатировавшего параллельный вывод:",
                    acceptedAnswers = listOf("4091"),
                    hints = listOf("Три запроса req=A/B/C пришли с разницей в 1 миллисекунду и все прочитали read_bal=100.00."),
                    extractedArtifactNote = "Артефакт Этапа 1 → uid=4091 отправил 3 параллельных запроса в окно 2 мс до первого коммита."
                ),
                CtfStage(
                    stageNumber = 2,
                    kind = "CRYPTO_DECODE",
                    title = "Этап 2 · Реверс-инжиниринг идемпотентного токена",
                    objective = "Прочитайте короткую функцию генерации idempotency-ключа и вычислите, почему три одинаковых запроса не были отброшены дедупликатором.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "dedup_check.kt",
                            language = "kotlin",
                            content = """
                                fun makeDedupKey(uid: Long, amount: Int, clientNonce: String): String {
                                    // Hash includes client-controlled nonce!
                                    return "${'$'}uid:${'$'}amount:${'$'}clientNonce"
                                }
                            """.trimIndent()
                        )
                    ),
                    question = "Почему дедупликатор пропустил все 3 параллельных запроса на вывод $100?",
                    acceptedAnswers = listOf("Атакующий подставил разные clientNonce (req A, B, C), получив 3 уникальных ключа дедупликации"),
                    quickOptions = listOf(
                        "Функция makeDedupKey возвращает пустую строку при amount == 100",
                        "Атакующий подставил разные clientNonce (req A, B, C), получив 3 уникальных ключа дедупликации",
                        "Long переполнился на uid=4091"
                    ),
                    hints = listOf("Клиент сам контролирует clientNonce: меняя его на A, B, C, он обходит ключ дедупликации."),
                    extractedArtifactNote = "Артефакт Этапа 2 → clientNonce не защищает баланс от параллельных списаний."
                ),
                CtfStage(
                    stageNumber = 3,
                    kind = "MULTI_FILE_AUDIT",
                    title = "Этап 3 · Аудит WalletService.kt + TransferController.kt",
                    objective = "Найдите классическую уязвимость TOCTOU (Time-of-Check to Time-of-Use) в коде списания.",
                    files = listOf(
                        CtfArtifactFile(
                            fileName = "TransferController.kt",
                            language = "kotlin",
                            content = """
                                suspend fun withdraw(uid: Long, amount: Long): Response {
                                    if (walletService.getBalance(uid) < amount) {
                                        return Response.error("Insufficient funds")
                                    }
                                    payoutGateway.sendExternalMoney(uid, amount) // 80ms network call!
                                    walletService.subtractBalance(uid, amount)
                                    return Response.ok()
                                }
                            """.trimIndent()
                        ),
                        CtfArtifactFile(
                            fileName = "WalletService.kt",
                            language = "kotlin",
                            content = """
                                fun getBalance(uid: Long): Long =
                                    db.queryLong("SELECT balance FROM wallets WHERE uid = ?", uid)

                                fun subtractBalance(uid: Long, amount: Long) =
                                    db.exec("UPDATE wallets SET balance = balance - ? WHERE uid = ?", amount, uid)
                            """.trimIndent()
                        )
                    ),
                    question = "Какая комбинация ошибок позволила списать $300 при балансе $100?",
                    acceptedAnswers = listOf("Проверка getBalance и списание subtractBalance не атомарны, а между ними ещё стоит долгий 80ms сетевой вызов без блокировки/условия WHERE balance >= amount"),
                    quickOptions = listOf(
                        "Метод getBalance возвращает Int вместо Long",
                        "Проверка getBalance и списание subtractBalance не атомарны, а между ними ещё стоит долгий 80ms сетевой вызов без блокировки/условия WHERE balance >= amount",
                        "Отсутствует шифрование TLS у payoutGateway"
                    ),
                    hints = listOf("Пока первый поток ждёт 80 мс ответа payoutGateway, потоки 2 и 3 успевают пройти if (getBalance < amount)."),
                    extractedArtifactNote = "Артефакт Этапа 3 → TOCTOU Race Condition в 80ms окне до UPDATE."
                ),
                CtfStage(
                    stageNumber = 4,
                    kind = "EXPLOIT_SYNTHESIS",
                    title = "Этап 4 · Атомарная архитектура фикса",
                    objective = "Выберите единственно надёжное архитектурное исправление для высоконагруженного биллинга.",
                    files = listOf(
                        CtfArtifactFile("fix_spec.txt", "txt", "Требуется 100% гарантия отсутствия отрицательного баланса под 1000 req/s.")
                    ),
                    question = "Как правильно устранить TOCTOU в транзакции списания?",
                    acceptedAnswers = listOf("Сначала выполнить атомарное резервирование в БД (UPDATE wallets SET balance = balance - ? WHERE uid = ? AND balance >= ? с проверкой updatedRows == 1 или SELECT FOR UPDATE), и только ПОСЛЕ коммита отправлять внешний платёж"),
                    quickOptions = listOf(
                        "Добавить Thread.sleep(100) перед getBalance",
                        "Сначала выполнить атомарное резервирование в БД (UPDATE wallets SET balance = balance - ? WHERE uid = ? AND balance >= ? с проверкой updatedRows == 1 или SELECT FOR UPDATE), и только ПОСЛЕ коммита отправлять внешний платёж",
                        "Проверять баланс на стороне клиента Android перед отправкой запроса"
                    ),
                    hints = listOf("Условный атомарный UPDATE с CHECK constraint в БД физически исключает гонку потоков."),
                    extractedArtifactNote = "Операция завершена! Флаг: NOESIS{TOCTOU_ATOMIC_RESERVE_FIRST}"
                )
            ),
            finalFlag = "NOESIS{TOCTOU_ATOMIC_RESERVE_FIRST}",
            postMortem = "Гонки TOCTOU — одна из самых дорогих логических уязвимостей в финтехе. Золотое правило: никогда не делай внешний вызов между чтением и записью баланса; всегда резервируй средства атомарным условным UPDATE/блокировкой внутри транзакции БД до выхода во внешний мир."
        )
    )

    val builtInOlympiadProblems: List<DeepOlympiadProblem> = listOf(
        DeepOlympiadProblem(
            id = "oly_invariant_chameleon",
            topic = "Инварианты · Теория чисел",
            title = "Остров хамелеонов (пошаговое доказательство)",
            estimatedMinutes = 25,
            difficultyElo = 1520,
            statement = "На острове живут 13 серых, 15 бурых и 17 малиновых хамелеонов. При встрече двух хамелеонов РАЗНОГО цвета они оба мгновенно перекрашиваются в третий цвет. Может ли в какой-то момент случиться так, что ВСЕ хамелеоны на острове станут одного цвета? Докажите строго в 3 шага.",
            steps = listOf(
                OlympiadStep(
                    stepNumber = 1,
                    prompt = "Шаг 1 · Найдите инвариант: как меняются разности количеств (A - B), (B - C), (C - A) за одну встречу двух хамелеонов разных цветов?",
                    answerMode = "choice",
                    options = listOf(
                        "Каждая разность меняется либо на 0, либо на ±3 → остатки разностей по модулю 3 ИНВАРИАНТНЫ",
                        "Сумма всех хамелеонов уменьшается на 1",
                        "Произведение A·B·C остаётся постоянным"
                    ),
                    correctAnswer = "Каждая разность меняется либо на 0, либо на ±3 → остатки разностей по модулю 3 ИНВАРИАНТНЫ",
                    hints = listOf(
                        "Направление: запишите переход (A, B, C) → (A - 1, B - 1, C + 2).",
                        "Инвариант: вычислите (A-1) - (B-1) = A - B, а (C+2) - (A-1) = (C - A) + 3!",
                        "Все разности меняются на 0 или ±3, значит их остатки при делении на 3 никогда не меняются."
                    ),
                    explanation = "При замене (A, B, C) → (A-1, B-1, C+2) разность A-B не меняется, а разности с C сдвигаются ровно на ±3. Следовательно, разности по mod 3 — абсолютный инвариант!"
                ),
                OlympiadStep(
                    stepNumber = 2,
                    prompt = "Шаг 2 · Каково необходимое условие, чтобы все 45 хамелеонов стали одного цвета (например, (45, 0, 0))?",
                    answerMode = "choice",
                    options = listOf(
                        "Сумма 45 должна делиться на 3",
                        "Как минимум две численности в конце равны 0, значит их разность 0 - 0 = 0 ≡ 0 (mod 3) должна была быть кратна 3 и в начале!",
                        "Количество встреч должно быть чётным"
                    ),
                    correctAnswer = "Как минимум две численности в конце равны 0, значит их разность 0 - 0 = 0 ≡ 0 (mod 3) должна была быть кратна 3 и в начале!",
                    hints = listOf(
                        "В конечном состоянии два цвета имеют по 0 хамелеонов.",
                        "Их разность 0 - 0 = 0 делится на 3. Значит по инварианту Шага 1 какая-то пара в начальном наборе (13, 15, 17) обязана иметь разность, кратную 3."
                    ),
                    explanation = "В финале (45, 0, 0) две компоненты равны, их разность равна 0 ≡ 0 (mod 3). Значит и в начале среди чисел (13, 15, 17) должна быть пара с одинаковым остатком по mod 3."
                ),
                OlympiadStep(
                    stepNumber = 3,
                    prompt = "Шаг 3 · Вычислите остатки (13, 15, 17) по модулю 3 и вынесите окончательный вердикт:",
                    answerMode = "choice",
                    options = listOf(
                        "Остатки (1, 0, 2) все различны → ни одна разность не кратна 3 → НЕВОЗМОЖНО",
                        "15 делится на 3 → возможно собрать всех в бурый цвет",
                        "Сумма 13+15+17=45 делится на 3 → возможно"
                    ),
                    correctAnswer = "Остатки (1, 0, 2) все различны → ни одна разность не кратна 3 → НЕВОЗМОЖНО",
                    hints = listOf(
                        "13 = 3×4 + 1; 15 = 3×5 + 0; 17 = 3×5 + 2.",
                        "Остатки {1, 0, 2} попарно различны — ни одна разность (2, 2, 4) не делится на 3!"
                    ),
                    explanation = "13≡1, 15≡0, 17≡2 (mod 3). Все три остатка различны, поэтому ни одна пара цветов никогда не сможет сравняться (а тем более одновременно обнулиться). Ответ: невозможно."
                )
            ),
            fullProof = "Пусть (a, b, c) — число хамелеонов трёх цветов. За ход вектор меняется на (-1, -1, +2) с точностью до перестановки. При этом попарные разности меняются на 0 или ±3, значит множество остатков разностей по mod 3 — инвариант. В начальном состоянии (13, 15, 17) ≡ (1, 0, 2) mod 3 ни одна разность не кратна 3. В целевом состоянии (45, 0, 0) разность 0 - 0 = 0 кратна 3. Противоречие → невозможно."
        ),
        DeepOlympiadProblem(
            id = "oly_game_graph_symmetry",
            topic = "Теория игр · Симметрия",
            title = "Монеты на круглом столе (выигрышная стратегия)",
            estimatedMinutes = 20,
            difficultyElo = 1480,
            statement = "Двое по очереди кладут одинаковые круглые монеты на идеально круглый стол так, чтобы монеты не перекрывались и не свисали с края. Проигрывает тот, кто не может сделать ход. Кто выигрывает при идеальной игре и какова точная конструктивная стратегия?",
            steps = listOf(
                OlympiadStep(
                    stepNumber = 1,
                    prompt = "Шаг 1 · Какая геометрическая симметрия у круглого стола позволяет одному игроку гарантированно «зеркалить» любой ход соперника?",
                    answerMode = "choice",
                    options = listOf(
                        "Центральная симметрия относительно центра стола O (поворот на 180°)",
                        "Осевая симметрия относительно случайного диаметра, проходящего через край первой монеты",
                        "Сдвиг по часовой стрелке на 10 градусов"
                    ),
                    correctAnswer = "Центральная симметрия относительно центра стола O (поворот на 180°)",
                    hints = listOf(
                        "Если стол пуст, у центра O нет симметричного двойника — он отображается сам в себя!",
                        "После того как центр O занят, всё оставшееся пространство стола распадается на непересекающиеся центрально-симметричные пары точек."
                    ),
                    explanation = "Центральная симметрия относительно O идеальна, но только если сама центральная точка O уже «сломана» (занята) первым ходом!"
                ),
                OlympiadStep(
                    stepNumber = 2,
                    prompt = "Шаг 2 · Какой ПЕРВЫЙ ход должен сделать Первый игрок, чтобы навсегда захватить симметрию?",
                    answerMode = "choice",
                    options = listOf(
                        "Положить монету на самый край стола",
                        "Положить первую монету точно в геометрический центр стола O",
                        "Положить монету на расстоянии одного радиуса от центра"
                    ),
                    correctAnswer = "Положить первую монету точно в геометрический центр стола O",
                    hints = listOf(
                        "Если первый положит монету точно в центр O, второй больше не сможет положить монету так, чтобы её отражение пересеклось с ней самой!"
                    ),
                    explanation = "Положив первую монету в центр O, первый игрок занимает единственную неподвижную точку симметрии и гарантирует, что любая монета второго игрока лежит на расстоянии ≥ 2r от центра, а значит не пересекается со своим отражением!"
                ),
                OlympiadStep(
                    stepNumber = 3,
                    prompt = "Шаг 3 · Как доказать, что ответный симметричный ход Первого НИКОГДА не перекроет монету Второго?",
                    answerMode = "choice",
                    options = listOf(
                        "Поскольку центр O уже занят монетой радиуса r, центр любой новой монеты Второго удалён от O минимум на 2r → расстояние до симметричного отражения ≥ 4r > 2r!",
                        "Потому что стол бесконечно большой",
                        "Потому что монеты всегда кладутся вдоль края"
                    ),
                    correctAnswer = "Поскольку центр O уже занят монетой радиуса r, центр любой новой монеты Второго удалён от O минимум на 2r → расстояние до симметричного отражения ≥ 4r > 2r!",
                    hints = listOf(
                        "Если центральная монета имеет радиус r, насколько близко к O может лечь центр второй монеты? Не ближе 2r.",
                        "Тогда расстояние между центром монеты Второго и её центрально-симметричным образом равно 2 × (≥2r) = ≥4r, а для непересечения достаточно 2r!"
                    ),
                    explanation = "Строгое неравенство 4r > 2r гарантирует, что симметричное место всегда свободно и не пересекается ни с центральной монетой, ни с ходом Второго. Значит, у Первого всегда есть ответ → выигрывает Первый!"
                )
            ),
            fullProof = "Выигрывает Первый игрок. Ход 1: кладём монету точно в центр стола O (если стол меньше монеты — игра невозможна). На каждый ход Второго в точку P первый отвечает в центрально-симметричную точку P' относительно O. Так как P не пересекает центральную монету, |OP| ≥ 2r, значит |PP'| = 2|OP| ≥ 4r > 2r — монеты в P и P' не перекрываются, а по симметрии свободности всех предыдущих пар точка P' гарантированно свободна. Поскольку площадь стола конечна, ходы закончатся у Второго."
        ),
        DeepOlympiadProblem(
            id = "oly_pigeonhole_tournament",
            topic = "Комбинаторика · Графы",
            title = "Гамильтонов путь в любом турнире (Индукция)",
            estimatedMinutes = 25,
            difficultyElo = 1580,
            statement = "В круговом турнире участвуют N шахматистов (каждый сыграл с каждым по разу, ничьих нет). Докажите, что ВСЕГДА можно выстроить всех N игроков в одну шеренгу так, чтобы каждый игрок выиграл у того, кто стоит сразу за ним.",
            steps = listOf(
                OlympiadStep(
                    stepNumber = 1,
                    prompt = "Шаг 1 · Выберите базовый инструмент доказательства для произвольного N ≥ 2:",
                    answerMode = "choice",
                    options = listOf(
                        "Математическая индукция по числу игроков N (вставка N-го игрока в уже построенную цепочку длины N-1)",
                        "Поиск игрока, выигравшего все партии",
                        "Разбиение на чётные и нечётные номера"
                    ),
                    correctAnswer = "Математическая индукция по числу игроков N (вставка N-го игрока в уже построенную цепочку длины N-1)",
                    hints = listOf(
                        "Игрок, выигравший все партии, существует не всегда (возможен цикл A→B→C→A).",
                        "Предположим, что для N-1 игроков цепочка A₁ → A₂ → ... → A_{N-1} уже построена, и вставим туда новичка X."
                    ),
                    explanation = "В турнирах возможны циклы, поэтому абсолютного чемпиона может не быть — но индукционная вставка нового игрока X работает всегда!"
                ),
                OlympiadStep(
                    stepNumber = 2,
                    prompt = "Шаг 2 · Пусть цепочка A₁ → A₂ → ... → A_k построена. Как вставить нового игрока X в крайних случаях?",
                    answerMode = "choice",
                    options = listOf(
                        "Если X выиграл у A₁ — ставим X в начало; если X проиграл A_k — ставим X в конец",
                        "Всегда ставим X в середину",
                        "Удаляем A₁ и пересобираем граф"
                    ),
                    correctAnswer = "Если X выиграл у A₁ — ставим X в начало; если X проиграл A_k — ставим X в конец",
                    hints = listOf("Проверьте стрелки на концах цепочки: X→A₁ даёт новое начало, A_k→X даёт новый конец."),
                    explanation = "Оба крайних случая тривиальны: X→A₁ удлиняет цепочку слева, A_k→X удлиняет справа."
                ),
                OlympiadStep(
                    stepNumber = 3,
                    prompt = "Шаг 3 · Что происходит в оставшемся случае, когда A₁ → X (X проиграл первому), НО X → A_k (X выиграл у последнего)?",
                    answerMode = "choice",
                    options = listOf(
                        "По дискретному принципу смены знака обязательно найдётся соседняя пара (A_i, A_{i+1}), где A_i → X и X → A_{i+1}: вставляем X ровно между ними!",
                        "Цепочку построить нельзя, возникает цикл",
                        "Нужно поменять местами A₁ и A_k"
                    ),
                    correctAnswer = "По дискретному принципу смены знака обязательно найдётся соседняя пара (A_i, A_{i+1}), где A_i → X и X → A_{i+1}: вставляем X ровно между ними!",
                    hints = listOf(
                        "Покрасьте каждого игрока A_j в синий, если он победил X, и в красный, если проиграл X.",
                        "A₁ синий, A_k красный → идя от 1 до k, цвет обязан переключиться с синего на красный на какой-то паре (A_i, A_{i+1})!"
                    ),
                    explanation = "Теорема Редеи: если A₁→X и X→A_k, возьмём максимальный индекс i с A_i→X. Тогда i < k и X→A_{i+1}. Цепочка ...→A_i→X→A_{i+1}→... корректна!"
                )
            ),
            fullProof = "Индукция по N. База N=2 очевидна (победитель стоит перед проигравшим). Шаг: пусть A₁→A₂→...→A_{N-1} построена, добавим игрока X. Если X→A₁ — ставим X в начало. Если A_{N-1}→X — в конец. Иначе A₁→X и X→A_{N-1}. Пусть i — наибольший индекс, для которого A_i→X. Тогда i < N-1 и обязательно X→A_{i+1}. Вставляем X между A_i и A_{i+1}: A₁→...→A_i→X→A_{i+1}→...→A_{N-1}. Теорема доказана."
        )
    )
}
