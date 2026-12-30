package br.com.fiocodex.app.data

import java.time.Instant
import java.util.UUID

object DemoFixtures {
    const val DEMO_HOST = "demo.codex.local.example"

    fun initialState(): AppStateResponse = AppStateResponse(
        scheduleOnline = true,
        tasks = demoAgenda(),
        items = listOf(
            WorkItem(
                id = "item-syncra-14-v1",
                category = "LinkedIn",
                subcategory = "Syncra Web",
                title = "Sincronização em tempo real sem ruído",
                body = "Muitas equipes ainda perdem horas copiando status entre planilhas, mensagens e quadros de tarefas.\n\n" +
                    "Na Syncra Web, cada atualização dispara apenas o resumo certo no canal certo, sem ruído.\n\n" +
                    "Como vocês evitam ruído operacional hoje?\n#SyncraWeb #ProdutoDigital",
                model = "Codex (Servidor)",
                action = "publish",
                target = "Perfil Pessoal · LinkedIn (Público)",
                status = "pending",
                version = 1,
                digest = "9f3a2c84e1b0",
                updatedAt = "2026-12-28T18:10:00Z",
                previousBody = null,
                media = listOf("https://demo.codex.local.example/media/syncra-card-16x9.png")
            ),
            WorkItem(
                id = "item-syncra-14-v2",
                category = "LinkedIn",
                subcategory = "Syncra Web",
                title = "Sincronização sem chats misturados",
                body = "Perder decisões importantes no meio de chats misturados custa caro no fim da semana.\n\n" +
                    "Na Syncra Web, cada atualização dispara apenas o resumo certo no canal certo, sem ruído.\n\n" +
                    "Como você separa tarefas técnicas de ideias de conteúdo na sua rotina?\n#SyncraWeb #ProdutoDigital",
                model = "Codex (Servidor)",
                action = "publish",
                target = "Perfil Pessoal · LinkedIn (Público)",
                status = "pending",
                version = 2,
                digest = "4c8e1b72a905",
                updatedAt = "2026-12-28T18:34:00Z",
                previousBody = "Muitas equipes ainda perdem horas copiando status entre planilhas, mensagens e quadros de tarefas.\n\n" +
                    "Na Syncra Web, cada atualização dispara apenas o resumo certo no canal certo, sem ruído.\n\n" +
                    "Como vocês evitam ruído operacional hoje?\n#SyncraWeb #ProdutoDigital",
                media = listOf("https://demo.codex.local.example/media/syncra-card-v2.png")
            ),
            WorkItem(
                id = "item-syncra-15-run",
                category = "LinkedIn",
                subcategory = "Syncra Web",
                title = "Checklist de migração para times pequenos",
                body = "Codex está aplicando o feedback editorial e gerando a nova versão com comparativo de diff.",
                model = "Codex (Servidor)",
                action = "publish",
                target = "Perfil Pessoal · LinkedIn (Público)",
                status = "running",
                version = 2,
                digest = "1a9d4f02bc11",
                updatedAt = "2026-12-28T18:40:00Z"
            ),
            WorkItem(
                id = "item-syncra-12-ok",
                category = "LinkedIn",
                subcategory = "Syncra Web",
                title = "Como reduzimos 40% do retrabalho",
                body = "Separar a fila de aprovação editorial das tarefas técnicas permitiu revisar versões exatas sem perder o contexto.\n\n#SyncraWeb #Engenharia",
                model = "Codex (Servidor)",
                action = "publish",
                target = "Perfil Pessoal · LinkedIn (Público)",
                status = "approved",
                version = 2,
                digest = "4c8e1b72a905",
                updatedAt = "2026-12-28T18:45:00Z"
            ),
            WorkItem(
                id = "item-syncra-11-rej",
                category = "LinkedIn",
                subcategory = "Syncra Web",
                title = "Comparativo genérico de ferramentas",
                body = "Rascunho recusado por tom comercial excessivo para a audiência técnica.",
                model = "Gemini",
                action = "publish",
                target = "Perfil Pessoal · LinkedIn (Público)",
                status = "rejected",
                version = 2,
                digest = "5e210a99cd40",
                updatedAt = "2026-12-28T16:10:00Z"
            ),
            WorkItem(
                id = "item-dia-19-v2",
                category = "LinkedIn",
                subcategory = "Dia a Dia",
                title = "Por que tirei demandas técnicas do WhatsApp",
                body = "Misturar revisão de texto com tarefas de código no WhatsApp me fazia perder o fio da meada todo dia.\n\n" +
                    "Separei tudo por categoria, versão e aprovação explícita antes de publicar.\n\n" +
                    "Qual hábito mais reduziu ruído na sua semana?\n#RotinaTech #DiaADia",
                model = "Codex (Servidor)",
                action = "publish",
                target = "Perfil Pessoal · LinkedIn (Público)",
                status = "pending",
                version = 2,
                digest = "7b2d9044e2f1",
                updatedAt = "2026-12-28T17:30:00Z",
                previousBody = "Misturar demandas técnicas e editoriais no mesmo mensageiro aumentava o ruído diário.\n\n" +
                    "Agora cada frente tem aprovação isolada por versão.\n#RotinaTech #DiaADia",
                media = listOf("https://demo.codex.local.example/media/dia-card-16x9.png")
            ),
            WorkItem(
                id = "item-dia-17-ok",
                category = "LinkedIn",
                subcategory = "Dia a Dia",
                title = "Rotina de 15 min revisando entregas do servidor",
                body = "Reservar 15 minutos no fim do dia para revisar versões prontas tirou a ansiedade de aprovar no improviso.\n\n#DiaADia",
                model = "Codex (Servidor)",
                action = "publish",
                target = "Perfil Pessoal · LinkedIn (Público)",
                status = "approved",
                version = 2,
                digest = "7b2d90aa1109",
                updatedAt = "2026-12-28T17:40:00Z"
            ),
            WorkItem(
                id = "item-git-12-plan",
                category = "Projetos",
                subcategory = "FioCodex Android",
                title = "Validar content_sha256 antes de publicar",
                body = "Plano técnico aprovado para validar versão e digest em todas as decisões no servidor e no cliente Android.",
                model = "Codex (Servidor)",
                action = "plan",
                target = "repo-exemplo/fiocodex",
                status = "approved",
                version = 1,
                digest = "8c12f900aa01",
                updatedAt = "2026-12-28T18:21:00Z",
                branch = "feat/approval-hash"
            ),
            WorkItem(
                id = "item-git-12-edit",
                category = "Projetos",
                subcategory = "FioCodex Android",
                title = "Aplicar patch nos 2 arquivos locais",
                body = "Aplica validação de digest em hashGuard.kt e schemas/approval.json somente no workspace local, sem commit.",
                model = "Codex (Servidor)",
                action = "edit",
                target = "src/approval/hashGuard.kt · schemas/approval.json",
                status = "pending",
                version = 1,
                digest = "8c12f900bb02",
                updatedAt = "2026-12-28T18:22:00Z",
                branch = "feat/approval-hash",
                diff = "- fun publish(id: String) = api.send(id)\n+ fun publish(id: String, sha256: String) = api.sendVerified(id, sha256)"
            ),
            WorkItem(
                id = "item-git-12-commit",
                category = "Projetos",
                subcategory = "FioCodex Android",
                title = "Commit: feat(approval): validar sha256 exato",
                body = "Cria commit local isolado após revisão do patch. Não realiza push remoto.",
                model = "Codex (Servidor)",
                action = "commit",
                target = "feat/approval-hash",
                status = "pending",
                version = 1,
                digest = "8c12f900cc03",
                updatedAt = "2026-12-28T18:23:00Z",
                branch = "feat/approval-hash"
            ),
            WorkItem(
                id = "item-git-13-push",
                category = "Projetos",
                subcategory = "FioCodex Android",
                title = "git push origin feat/approval-hash",
                body = "1 commit (+70 -4). Nenhum segredo detectado. Exige biometria e confirmação individual.",
                model = "Codex (Servidor)",
                action = "push",
                target = "origin/feat/approval-hash",
                status = "pending",
                version = 1,
                digest = "8c12f900dd04",
                updatedAt = "2026-12-28T18:25:00Z",
                branch = "feat/approval-hash"
            ),
            WorkItem(
                id = "item-git-13-pr",
                category = "Projetos",
                subcategory = "FioCodex Android",
                title = "Abrir PR #48 em repo-exemplo/fiocodex",
                body = "Abre Pull Request para revisão humana sem auto-merge.",
                model = "Codex (Servidor)",
                action = "pr",
                target = "repo-exemplo/fiocodex#48",
                status = "pending",
                version = 1,
                digest = "8c12f900ee05",
                updatedAt = "2026-12-28T18:26:00Z",
                branch = "feat/approval-hash"
            ),
            WorkItem(
                id = "item-git-13-deploy",
                category = "Projetos",
                subcategory = "Motor Editorial Syncra Web",
                title = "Deploy staging (codex.local.example)",
                body = "Libera build de validação apenas em staging. Produção permanece bloqueada.",
                model = "Codex (Servidor)",
                action = "deploy",
                target = "staging · codex.local.example",
                status = "pending",
                version = 1,
                digest = "8c12f900ff06",
                updatedAt = "2026-12-28T18:27:00Z",
                branch = "feat/hash-guard"
            ),
            WorkItem(
                id = "item-git-14-uncertain",
                category = "Projetos",
                subcategory = "FioCodex Android",
                title = "Tratar timeout sem reenvio duplicado",
                body = "A última resposta sofreu timeout de rede. Consulte o estado real do servidor antes de qualquer nova ação.",
                model = "Codex (Servidor)",
                action = "commit",
                target = "feat/resilience",
                status = "uncertain",
                version = 1,
                digest = "aa770011cc99",
                updatedAt = "2026-12-28T18:29:00Z",
                branch = "feat/resilience"
            )
        ),
        categories = listOf(
            CategoryItem(id = "cat-linkedin", name = "LinkedIn", parent = "", muted = false, archived = false),
            CategoryItem(id = "cat-syncra", name = "Syncra Web", parent = "LinkedIn", muted = false, archived = false),
            CategoryItem(id = "cat-dia", name = "Dia a Dia", parent = "LinkedIn", muted = true, archived = false),
            CategoryItem(id = "cat-projetos", name = "Projetos", parent = "", muted = false, archived = false),
            CategoryItem(id = "cat-fiocodex", name = "FioCodex Android", parent = "Projetos", muted = false, archived = false),
            CategoryItem(id = "cat-syncra-engine", name = "Motor Editorial Syncra Web", parent = "Projetos", muted = false, archived = false),
            CategoryItem(id = "cat-infra", name = "Infra Pessoal", parent = "Projetos", muted = false, archived = false),
            CategoryItem(id = "cat-inbox", name = "Caixa Rápida", parent = "", muted = false, archived = false)
        ),
        devices = listOf(
            DeviceItem(
                id = "dev-android-01",
                name = "Pixel 8 Pessoal · Android",
                current = true,
                expiresAt = "2027-03-28T18:00:00Z"
            ),
            DeviceItem(
                id = "dev-tablet-02",
                name = "Tablet Reserva · Android",
                current = false,
                expiresAt = "2027-02-15T22:14:00Z"
            )
        ),
        models = listOf(
            ModelUsage(
                name = "Codex (Servidor)",
                status = "active",
                callsToday = 19,
                tokensToday = 42100,
                callsMonth = 312,
                tokensMonth = 610000,
                quotaPercent = null,
                resetAt = null,
                projects = listOf(
                    ProjectUsage("FioCodex Android", 11, 26800),
                    ProjectUsage("Syncra Web", 8, 15300)
                )
            ),
            ModelUsage(
                name = "Gemini",
                status = "warning",
                callsToday = 14,
                tokensToday = 18400,
                callsMonth = 180,
                tokensMonth = 240000,
                quotaPercent = 78.0,
                resetAt = "2026-12-29T00:00:00Z",
                projects = listOf(
                    ProjectUsage("Syncra Web", 9, 12100),
                    ProjectUsage("Dia a Dia", 5, 6300)
                )
            ),
            ModelUsage(
                name = "Claude / Opus",
                status = "unavailable",
                callsToday = null,
                tokensToday = null,
                callsMonth = null,
                tokensMonth = null,
                quotaPercent = null,
                resetAt = null,
                projects = emptyList()
            ),
            ModelUsage(
                name = "OpenRouter (:free)",
                status = "quota_reached",
                callsToday = 45,
                tokensToday = 51200,
                callsMonth = 420,
                tokensMonth = 498000,
                quotaPercent = 100.0,
                resetAt = "2026-12-28T19:00:00Z",
                projects = listOf(
                    ProjectUsage("Caixa Rápida", 45, 51200)
                )
            )
        ),
        events = listOf(
            AuditEvent("ev-1", "item-syncra-14-v1", "created", 1, "2026-12-28T18:10:00Z"),
            AuditEvent("ev-2", "item-syncra-14-v2", "revised", 2, "2026-12-28T18:34:00Z"),
            AuditEvent("ev-3", "item-syncra-12-ok", "approved", 2, "2026-12-28T18:45:00Z"),
            AuditEvent("ev-4", "item-dia-17-ok", "approved", 2, "2026-12-28T17:40:00Z"),
            AuditEvent("ev-5", "item-syncra-11-rej", "rejected", 2, "2026-12-28T16:10:00Z"),
            AuditEvent("ev-6", "item-git-12-plan", "approved", 1, "2026-12-28T18:21:00Z")
        ),
        messages = listOf(
            ItemMessage(
                id = "msg-1",
                itemId = "item-git-12-edit",
                body = "Codex, garanta que o servidor bloqueie publicação se o hash divergir e mantenha os gates Git separados.",
                author = "Você",
                createdAt = "2026-12-28T18:18:00Z"
            ),
            ItemMessage(
                id = "msg-2",
                itemId = "item-git-12-edit",
                body = "Plano e patch prontos em src/approval/hashGuard.kt (+42 -4) e schemas/approval.json (+28 -0). Nenhuma edição ou commit foi executado ainda — aguardo sua aprovação nos gates Git.",
                author = "Codex",
                createdAt = "2026-12-28T18:20:00Z"
            )
        ),
        server = ServerStatus(
            paused = false,
            cpuPercent = 34.0,
            ramPercent = 39.0,
            diskPercent = 28.0,
            queued = 2,
            services = listOf("codex-daemon", "git-runner", "queue-worker")
        )
    )

    fun nowIso(): String = Instant.now().toString()
    fun randomShortHash(): String = UUID.randomUUID().toString().replace("-", "").take(12)
}

private fun demoAgenda(): List<ScheduledTask> {
    val day = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"))
        .atStartOfDay(java.time.ZoneId.of("America/Sao_Paulo")).toEpochSecond()
    val at = day+9*3600
    return listOf(
        ScheduledTask(at-3600, at-1800, "Revisão semanal", "completed", "none",
            summary="Analisar o funcionamento do app.", result="Três sugestões foram reunidas no relatório semanal.",
            startedAt=at-3590, steps=listOf(TaskStep("Dados conferidos",at-3550),TaskStep("Relatório preparado",at-3500)), finishedAt=at-3490, environment="Linux", recurrence="Semanal"),
        ScheduledTask(at,at+1800,"Como reduzimos 40% do retrabalho","completed","approved",
            itemId="item-syncra-12-ok",publication=true,category="Syncra Web",summary="Publicar o texto aprovado no LinkedIn.",
            result="Publicação confirmada no perfil de demonstração.",startedAt=at+6,finishedAt=at+85),
        ScheduledTask(at+14400,at+16200,"Sincronização em tempo real sem ruído","scheduled","pending",
            itemId="item-syncra-14-v2",publication=true,category="Syncra Web",summary="Publicar após a revisão do conteúdo."),
        ScheduledTask(at+36000,at+37800,"Diário de engenharia","scheduled","approved",
            itemId="item-dia-17-ok",publication=true,category="Dia a Dia",summary="Publicar a versão aprovada."),
        ScheduledTask(day+86400,day+87000,"Conferência do servidor","scheduled","none",
            summary="Verificar a disponibilidade dos serviços.",environment="Servidor")
    )
}
