package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.ScheduledTask
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

private val zone = ZoneId.of("America/Sao_Paulo")
private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")
private val dayFormat = DateTimeFormatter.ofPattern("EEE, dd/MM", Locale.forLanguageTag("pt-BR"))
private fun timeOf(at: Long) = Instant.ofEpochSecond(at).atZone(zone)
private val execution = mapOf(
    "scheduled" to "Agendada", "running" to "Em execução", "due" to "Na fila",
    "failed" to "Falhou", "expired" to "Prazo vencido", "skipped" to "Não executada",
    "completed" to "Concluída", "waiting" to "Aguardando", "delayed" to "Atrasada",
    "uncertain" to "Resultado incerto", "cancelled" to "Cancelada"
)
private val approvals = mapOf(
    "pending" to "Pendente", "approved" to "Aprovada", "rejected" to "Recusada",
    "changes" to "Ajustes solicitados", "expired" to "Vencida", "possible" to "Pode precisar",
    "required" to "Será necessária", "none" to "Dispensada", "cancelled" to "Cancelada"
)
private val issues = setOf("waiting", "expired", "delayed", "failed", "skipped", "uncertain")

@Composable
fun TaskSummary(ui: FioCodexUiState, open: () -> Unit) {
    val p = FioTheme.palette
    val today = LocalDate.now(zone)
    val rows = ui.appState.tasks.filter { timeOf(it.at).toLocalDate() == today }
    val next = rows.firstOrNull { it.state in setOf("scheduled","due","running") }
    val alerts = rows.count { it.state in issues }
    FioCard(onClick = open) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tarefas", color = p.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("Abrir agenda →", color = p.primary, fontWeight = FontWeight.SemiBold)
        }
        Text(if (rows.isEmpty()) "Consultar programação" else "${rows.size} hoje · ${rows.count { it.state == "completed" }} concluídas",
            color = p.textSec)
        if (next != null) Text("${timeOf(next.at).format(clockFormat)} · ${next.title}", color = p.text, maxLines = 2)
        if (alerts > 0) Text("Atenção necessária em $alerts", color = p.warn)
    }
}

@Composable
fun TasksScreen(ui: FioCodexUiState, open: (WorkItem) -> Unit, refresh: () -> Unit) {
    val p = FioTheme.palette
    val today = LocalDate.now(zone)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Todas") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val all = ui.appState.tasks
    val rows = all.filter {
        val day = timeOf(it.at).toLocalDate()
        val period = when (tab) { 0 -> day == today; 1 -> day > today; else -> day < today }
        period && it.matchesTask(query, filter)
    }.groupBy { timeOf(it.at).toLocalDate() }
    selected?.let { key ->
        val task = all.firstOrNull { it.taskKey() == key }
        if (task != null) TaskDetails(task, ui, open) { selected = null }
        else AlertDialog(onDismissRequest={ selected=null }, title={ Text("Agenda atualizada") },
            text={ Text("A ocorrência saiu da agenda disponível.") }, confirmButton={ TextButton(onClick={selected=null}) { Text("Fechar") } })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Hoje", "Próximas", "Anteriores").forEachIndexed { index, label ->
                    FilterChip(tab == index, { tab = index }, { Text(label) })
                }
            }
            when {
                ui.isOffline -> Text("Sem conexão. Os dados podem estar desatualizados.", color = p.warn)
                !ui.appState.scheduleOnline -> Text("Agenda parcial. Sem atualização do monitor.", color = p.warn)
                ui.appState.linuxOffline -> Text("Linux indisponível. Aguardando reconexão.", color = p.warn)
            }
            OutlinedTextField(query, { query=it }, singleLine=true, label={Text("Buscar tarefa ou resultado")}, modifier=Modifier.fillMaxWidth())
            LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                items(listOf("Todas","Atenção","Em execução","Concluídas","Relatórios","LinkedIn","Linux","Servidor")) { f ->
                    FilterChip(filter==f, {filter=f}, {Text(f)})
                }
            }
            val set=rows.values.flatten()
            val done=set.count { it.state=="completed" }
            if (set.isNotEmpty()) {
                Text("$done de ${set.size} concluídas · ${set.count { it.state in issues }} com alerta", color=p.text)
                LinearProgressIndicator(progress={done.toFloat()/set.size}, modifier=Modifier.fillMaxWidth().padding(top=8.dp),color=p.primary)
            }
            if(tab==2) {
                val frequent = set.filter { it.state in setOf("failed","skipped","expired") }
                    .groupingBy { if(it.publication) "Publicação LinkedIn" else it.title }
                    .eachCount().entries.sortedByDescending { it.value }.take(3)
                if (frequent.isNotEmpty()) {
                    Text("Falhas e prazos perdidos no período",color=p.text,fontWeight=FontWeight.SemiBold)
                    frequent.forEach { Text("${it.value} × ${it.key}",color=p.warn) }
                }
            }
            TextButton(onClick = refresh) { Text("Atualizar agenda", color = p.primary) }
        }
        if (rows.isEmpty()) item { Text("Nenhuma tarefa disponível neste período.", color = p.textSec) }
        val days = if (tab == 2) rows.keys.sortedDescending() else rows.keys.sorted()
        days.forEach { day ->
            item { Text(day.format(dayFormat), color = p.text, fontWeight = FontWeight.Bold) }
            items(rows.getValue(day)) { task ->
                val linked = ui.appState.items.firstOrNull { it.id == task.itemId }
                val accent = when (task.state) {
                    "failed", "expired", "skipped" -> p.err
                    "completed" -> p.ok
                    in issues -> p.warn
                    else -> p.primary
                }
                FioCard(onClick={ selected=task.taskKey() }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(timeOf(task.at).format(clockFormat), color = p.primary, fontWeight = FontWeight.Bold)
                        Text(execution[task.state] ?: "A verificar", color = accent, fontWeight = FontWeight.SemiBold)
                    }
                    Text(task.title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    val preview=task.result.ifBlank { task.summary }
                    if (preview.isNotBlank()) Text(preview,color=p.textSec,maxLines=3,fontSize=14.sp)
                    Text("Aprovação · ${approvals[task.approval] ?: "A verificar"}",
                        color = when (task.approval) { "approved" -> p.ok; "pending","changes" -> p.warn; else -> p.textSec })
                    if (task.reason.isNotBlank()) Text(task.reason, color = p.textSec, fontSize = 13.sp)
                    Text("Prazo · ${timeOf(task.deadline).format(clockFormat)}", color = p.textSec, fontSize = 12.sp)
                    Text("Ver execução e histórico →",color=p.primary,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                    if (linked != null) TextButton(onClick = { open(linked) }) {
                        Text(if (linked.canDecide) "Abrir em Aprovações ↗" else "Ver detalhes ↗", color = p.primary)
                    }
                }
            }
        }
    }
}

internal fun ScheduledTask.taskKey() = occurrenceId.ifBlank { "$at|${itemId ?: title}" }

internal fun ScheduledTask.matchesTask(query: String, filter: String): Boolean {
    val match = when (filter) {
        "Atenção" -> state in issues || approval in setOf("pending","changes")
        "Em execução" -> state=="running"
        "Concluídas" -> state=="completed"
        "Relatórios" -> reportId!=null || result.isNotBlank()
        "LinkedIn" -> publication || title.startsWith("LinkedIn")
        "Linux","Servidor" -> environment.contains(filter,true)
        else -> true
    }
    return match && listOf(title,category,summary,result,reason).any { it.contains(query.trim(),true) }
}

internal fun ScheduledTask.guidance() = when {
    state=="uncertain" -> "Confira o destino antes de qualquer nova tentativa. O resultado ainda não foi confirmado."
    state=="completed" -> result.ifBlank { "Conclusão registrada. Sem resumo detalhado nesta ocorrência." }
    state=="cancelled" -> "Execução cancelada. Nenhuma ação pendente."
    state in setOf("expired","failed","skipped") && publication -> "Confira se já foi publicada. Um novo horário exige uma nova aprovação."
    state in issues -> reason.ifBlank { "Acompanhe o monitor e verifique o prazo antes de prosseguir." }
    approval=="pending" -> "Revise o pedido original em Aprovações."
    approval=="changes" -> "Aguardando uma nova versão para revisão."
    state=="running" -> "O início foi registrado. Aguardando o resultado da rotina."
    approval=="required" -> "A prévia ainda precisa ser preparada e aprovada."
    else -> "Aguardando a execução programada."
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskDetails(t: ScheduledTask, ui: FioCodexUiState, open: (WorkItem)->Unit, close: ()->Unit) {
    val p=FioTheme.palette
    val item=ui.appState.items.firstOrNull { it.id==t.itemId }
    val report=ui.appState.items.firstOrNull { it.id==t.reportId }
    val context=LocalContext.current
    val fmt=DateTimeFormatter.ofPattern("dd/MM · HH:mm:ss")
    fun stamp(at:Long)=timeOf(at).format(fmt)
    val facts=buildList {
        add("Prevista para ${stamp(t.at)}")
        add("Prazo até ${stamp(t.deadline)}")
        t.replacementAt?.let { add("Novo horário · ${stamp(it)}") }
        t.startedAt?.let { add("Início registrado · ${stamp(it)}") }
        t.steps.forEach { add("${stamp(it.at)} · ${it.label}") }
        t.finishedAt?.let { add("Fim registrado · ${stamp(it)}") }
        if (t.startedAt!=null && t.finishedAt!=null && t.finishedAt>=t.startedAt) {
            val elapsed=t.finishedAt-t.startedAt
            add("Duração · ${elapsed/60} min ${elapsed%60} s")
        }
    }
    val history=ui.appState.events.filter { it.itemId!=null && it.itemId==t.itemId }.sortedBy { it.createdAt }
    val detail=buildList {
        add(t.title)
        add(execution[t.state] ?: "A verificar")
        add(t.summary.ifBlank { "Objetivo não informado." })
        addAll(facts)
        add("Aprovação · ${approvals[t.approval] ?: "A verificar"}")
        add(t.reason)
        add(t.guidance())
        add(t.publishedUrl)
    }.filter { it.isNotBlank() }.distinct().joinToString("\n")
    androidx.compose.ui.window.Dialog(onDismissRequest=close) {
        Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(22.dp), color=p.surface) {
            Column(Modifier.fillMaxWidth().heightIn(max=660.dp).padding(18.dp)) {
                Text(execution[t.state] ?: "A verificar", color=p.primary,fontWeight=FontWeight.Bold)
                Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()).padding(vertical=10.dp),
                    verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Text(t.title,color=p.text,fontSize=19.sp,fontWeight=FontWeight.Bold)
                    val meta=listOfNotNull(t.environment,t.recurrence,item?.model,t.category).filter { it.isNotBlank() }
                    if(meta.isNotEmpty()) Text(meta.joinToString(" · "),color=p.textSec,fontSize=13.sp)
                    Text("Objetivo",color=p.primary,fontWeight=FontWeight.Bold)
                    Text(t.summary.ifBlank { "Objetivo não registrado nesta rotina." },color=p.text)
                    item?.let { Text("${it.versionLabel} · ${it.media.size} anexo(s)",color=p.textSec)
                        it.target?.let { target -> Text(target,color=p.textSec) } }
                    HorizontalDivider(color=p.borderStrong)
                    facts.forEach { Text(it,color=p.text,fontSize=14.sp) }
                    Text("Aprovação · ${approvals[t.approval] ?: "A verificar"}",color=p.text)
                    Text(if(t.state=="completed") "Resultado" else "Próximo passo",color=p.primary,fontWeight=FontWeight.Bold)
                    if(t.reason.isNotBlank() && t.reason!=t.guidance())Text(t.reason,color=p.textSec)
                    Text(t.guidance(),color=p.text)
                    if(t.state=="completed" && t.publishedUrl.isNotBlank()) PostLink(t.publishedUrl)
                    if(report!=null) Text(report.body.substringBefore("\n\nAviso informativo."),color=p.text)
                    if(history.isNotEmpty()){
                        Text("Histórico da versão",color=p.primary,fontWeight=FontWeight.Bold)
                        history.forEach { e ->
                            val at=runCatching { stamp(Instant.parse(e.createdAt).epochSecond) }.getOrDefault("Sem horário")
                            val name=mapOf("reserved" to "Execução reservada","done" to "Concluída","message" to "Comentário","pending" to "Enviada à revisão","created" to "Criada","revised" to "Revisada")[e.kind] ?: approvals[e.kind] ?: e.kind
                            Text("$at · $name",color=p.textSec,fontSize=13.sp)
                        }
                    }
                    if(item!=null) TextButton(onClick={close();open(item)}) {
                        Text(if(item.canDecide) "Abrir em Aprovações" else "Ver conteúdo original",color=p.primary)
                    }
                }
                androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                    TextButton(onClick={
                        val intent=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,detail)
                        context.startActivity(Intent.createChooser(intent,"Compartilhar resumo"))
                    }) { Text("Compartilhar",color=p.primary) }
                    SaveTaskPdf(detail)
                    TextButton(onClick=close) { Text("Fechar",color=p.primary) }
                }
            }
        }
    }
}

@Composable
internal fun PostLink(url:String) {
    val context=LocalContext.current
    val uri=android.net.Uri.parse(url)
    if(uri.scheme=="https" && uri.authority in setOf("linkedin.com","www.linkedin.com") &&
        (uri.path?.startsWith("/posts/")==true || uri.path?.startsWith("/feed/update/")==true)) {
        TextButton(onClick={ runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,uri)) } }) {
            Text("Ver publicação ↗",color=FioTheme.palette.primary)
        }
    }
}

internal fun ScheduledTask.editorialLabel():String = when {
    !publication -> execution[state] ?: "A verificar"
    state=="completed" && result.isNotBlank() -> if(recovered) "Publicada após reagendamento" else "Publicada"
    state=="completed" -> "Sem confirmação de publicação"
    state=="scheduled" && approval=="approved" -> "Agendada"
    state=="scheduled" && approval=="pending" -> "Aguardando aprovação"
    state=="scheduled" && approval=="changes" -> "Ajustes solicitados"
    state=="scheduled" -> "Prevista"
    else -> execution[state] ?: "A verificar"
}

@Composable
internal fun EditorialTiming(post:WorkItem, ui:FioCodexUiState) {
    val t=ui.appState.tasks.firstOrNull { it.publication && it.itemId==post.id } ?: return
    val p=FioTheme.palette
    val fmt=DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm")
    FioCard {
        Text(t.editorialLabel(),fontWeight=FontWeight.Bold,color=if(t.state in issues) p.warn else p.primary)
        Text("Previsão · ${timeOf(t.at).format(fmt)} · Brasília",color=p.text)
        t.replacementAt?.let { Text("Reagendada · ${timeOf(it).format(fmt)}",color=p.text) }
        t.finishedAt?.let { Text("Encerramento registrado · ${timeOf(it).format(fmt)}",color=p.textSec) }
        if(t.state=="completed" || t.state in issues) Text(t.guidance(),color=p.textSec)
        if(t.state=="completed" && t.publishedUrl.isNotBlank()) PostLink(t.publishedUrl)
    }
}
