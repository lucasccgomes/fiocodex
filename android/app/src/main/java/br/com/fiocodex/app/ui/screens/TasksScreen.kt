package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.*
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
    val rows = ui.appState.tasks.filter {
        val day = timeOf(it.at).toLocalDate()
        when (tab) { 0 -> day == today; 1 -> day > today; else -> day < today }
    }.groupBy { timeOf(it.at).toLocalDate() }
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
            Text("A aprovação libera a tarefa. O resultado só aparece após a execução.", color = p.textSec, fontSize = 13.sp)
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
                FioCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(timeOf(task.at).format(clockFormat), color = p.primary, fontWeight = FontWeight.Bold)
                        Text(execution[task.state] ?: "A verificar", color = accent, fontWeight = FontWeight.SemiBold)
                    }
                    Text(task.title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Aprovação · ${approvals[task.approval] ?: "A verificar"}",
                        color = when (task.approval) { "approved" -> p.ok; "pending","changes" -> p.warn; else -> p.textSec })
                    if (task.reason.isNotBlank()) Text(task.reason, color = p.textSec, fontSize = 13.sp)
                    Text("Prazo · ${timeOf(task.deadline).format(clockFormat)}", color = p.textSec, fontSize = 12.sp)
                    if (linked != null) TextButton(onClick = { open(linked) }) {
                        Text(if (linked.canDecide) "Abrir em Aprovações ↗" else "Ver detalhes ↗", color = p.primary)
                    }
                }
            }
        }
    }
}
