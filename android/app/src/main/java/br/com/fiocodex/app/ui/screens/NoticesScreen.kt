package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.components.*
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val clock = DateTimeFormatter.ofPattern("dd/MM · HH:mm").withZone(ZoneId.of("America/Sao_Paulo"))
private val WorkItem.whenAt get() = runCatching { Instant.parse(noticeAt ?: updatedAt) }.getOrNull()
private val WorkItem.dateLabel get() = whenAt?.let(clock::format) ?: "Horário indisponível"
private val WorkItem.groupKey get() = if (isFailure) listOf(category, subcategory, title) else listOf(id)
internal fun groupedNotices(all: List<WorkItem>) = all.filter { it.isNotice }
    .sortedByDescending { it.whenAt }.groupBy { it.groupKey }.values.toList()

private val WorkItem.phase get() = when {
    archived -> "Arquivado"
    resolved -> "Resolvido por você"
    reviewPhase == "reported" -> "Análise disponível"
    !noticeActive -> "Histórico"
    reviewPhase == "running" -> "Em investigação"
    reviewPhase == "queued" -> "Aguardando análise"
    isFailure -> "Falha registrada"
    else -> "Informativo"
}

@Composable
fun NoticeSummary(all: List<WorkItem>, open: () -> Unit) {
    val p = FioTheme.palette
    val active = all.filter { it.isNotice && !it.archived && !it.resolved }
    val problems = groupedNotices(active).count { it.first().isFailure }
    FioCard(onClick = open, borderColor = if (problems > 0) p.errBorder else p.border,
        backgroundColor = if (problems > 0) p.errBg else p.surface) {
        Text("Falhas e avisos  →", color = p.text, fontWeight = FontWeight.Bold)
        val unread = active.count { !it.seen }
        val countText = if (problems == 1) "1 problema" else "$problems problemas"
        Text("$countText · $unread sem ler",
            color = if (problems > 0) p.err else p.textSec, fontSize = 13.sp)
    }
}

private data class Choice(val label: String, val effect: String, val op: String = "", val message: String = "")

@Composable
fun NoticesScreen(id: String, ui: FioCodexUiState, open: (String) -> Unit,
    thread: (String) -> Unit, organize: (String, String) -> Unit, send: (String, String) -> Unit) {
    val p = FioTheme.palette
    val all = ui.appState.items.filter { it.isNotice }
    val selected = all.find { it.id == id }
    var section by remember { mutableStateOf(0) }
    var confirm by remember(id) { mutableStateOf<Choice?>(null) }
    val online = !ui.isSubmitting && !ui.isOffline && !ui.isDemoMode && ui.accessChallenge == null
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (id.isEmpty()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Abertos", "Resolvidos", "Arquivo").forEachIndexed { i, name ->
                        FilterChipPill(name, selected = section == i, onClick = { section = i })
                    }
                }
                Text("Ler um aviso não resolve a falha nem autoriza ações.", color = p.textSec, fontSize = 13.sp)
            }
            val groups = groupedNotices(all.filter {
                when (section) {
                    2 -> it.archived
                    1 -> it.resolved && !it.archived
                    else -> !it.archived && !it.resolved
                }
            })
            if (groups.isEmpty()) item { Text("Nenhum aviso nesta lista.", color = p.textSec) }
            items(groups) { group ->
                val last = group.first()
                FioCard(onClick = { open(last.id) }) {
                    Text(last.phase, color = if (last.isFailure && section == 0) p.warn else p.primary)
                    Text(last.title, fontWeight = FontWeight.Bold, color = p.text)
                    Text(if (group.size == 1) "1 ocorrência · ${last.dateLabel}" else "${group.size} ocorrências · ${last.dateLabel}", color = p.textSec, fontSize = 13.sp)
                    Text("Ver detalhes  →", color = p.primary)
                }
            }
        } else if (selected == null) {
            item { Text("Aviso indisponível. Atualize o início.", color = p.text) }
        } else {
            val n = selected
            val history = groupedNotices(all).first { it.first().groupKey == n.groupKey }
            val report = ui.appState.messages.lastOrNull { it.itemId == id && it.author == "Codex" && it.body.startsWith("Análise do Codex · ") }
            item {
                FioCard {
                    Text("${n.phase} · ${n.dateLabel}", color = p.primary, fontWeight = FontWeight.Bold)
                    Text(n.title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(n.summaryText, color = p.textSec)
                    if (n.isFailure) Text(if (n.title.contains("backup@", true))
                        "A cópia desta execução não foi confirmada. Verifique o último backup válido."
                        else "Confira o resultado antes de repetir a tarefa.", color = p.warn)
                    Text(if (n.seen) "Lido" else "Sem ler", color = p.textSec)
                }
            }
            if (report != null) item {
                FioCard {
                    Text("Relatório", color = p.text, fontWeight = FontWeight.Bold)
                    Text(report.body.substringAfter(" · "), color = p.textSec)
                }
            }
            item {
                FioCard {
                    Text("Ações para esta ocorrência", fontWeight = FontWeight.Bold, color = p.text)
                    val choices = buildList {
                        if (!n.seen) add(Choice("Marcar como lido", "Registra a leitura deste aviso. A tarefa continua como está.", "read"))
                        if (n.isFailure && n.noticeActive && !n.archived && !n.resolved && n.reviewPhase !in listOf("queued","running")) {
                            add(Choice("Investigar com Codex", "Solicita um diagnóstico ao Codex. A tarefa não será repetida.", message = "Investigue a causa e o impacto desta ocorrência."))
                            add(Choice("Solicitar correção", "Pede uma proposta ao Codex. Aplicar a correção exige autorização separada.", message = "Prepare uma proposta de correção para esta ocorrência."))
                            add(Choice("Solicitar nova tentativa", "Solicita uma avaliação de prazo e segurança. A tarefa só poderá ser repetida após autorização.", message = "Avalie uma nova tentativa para esta ocorrência."))
                        }
                        if (n.resolved || n.archived) add(Choice("Reabrir", "Devolve este registro à lista de abertos. Nenhuma tarefa será repetida.", "reopen"))
                        if (!n.archived) {
                            if (n.isFailure && !n.resolved) add(Choice("Marcar como resolvido", "Confirme apenas se você verificou a solução. O registro é manual e não cancela análises.", "resolve"))
                            add(Choice("Arquivar", "Marca como lido e move este aviso para o arquivo. O monitoramento e os pedidos enviados continuam.", "archive"))
                        }
                    }
                    if (n.isFailure && n.noticeActive) Text("Pedidos seguem para análise. A execução exige outra autorização.", color = p.textSec, fontSize = 13.sp)
                    FioButton(if (n.noticeActive && n.isFailure) "Conversar com o Codex" else "Ver conversa",
                        { thread(id) }, Modifier.fillMaxWidth())
                    choices.forEach { choice ->
                        FioButton(choice.label, { confirm = choice }, Modifier.fillMaxWidth(),
                            FioButtonStyle.SECONDARY, online && n.notice == true)
                    }
                }
            }
            item { Text("Histórico · ${history.size} ocorrência(s)", color = p.text, fontWeight = FontWeight.Bold) }
            items(history, key = { it.id }) { h ->
                FioCard(onClick = if (h.id == id) null else ({ open(h.id) })) {
                    Text(h.dateLabel + if (h.id == id) " · Selecionada" else "  →", color = p.primary)
                    Text(h.phase + if (h.seen) " · Lido" else " · Sem ler", color = p.textSec)
                }
            }
        }
    }
    confirm?.let { c ->
        if (selected != null) AlertDialog(
            containerColor = p.surface, titleContentColor = p.text, textContentColor = p.textSec,
            onDismissRequest = { confirm = null },
            title = { Text(c.label) },
            text = { Text("${selected.title}\n${selected.dateLabel}\n\n${c.effect}") },
            confirmButton = { TextButton(enabled = online && (c.message.isEmpty() || selected.noticeActive),
                onClick = {
                    confirm = null
                    if (c.message.isEmpty()) organize(id, c.op) else send(id, c.message)
                }) { Text(if (c.message.isEmpty()) c.label else "Enviar pedido", color = p.primary) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Voltar", color = p.textSec) } }
        )
    }
}
