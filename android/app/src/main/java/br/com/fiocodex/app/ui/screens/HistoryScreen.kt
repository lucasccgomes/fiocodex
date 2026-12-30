package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.components.DemandCard
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.statusColors
import br.com.fiocodex.app.ui.components.subcategoryAccent
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun HistoryScreen(
    uiState: FioCodexUiState,
    initialFilter: String = "Tudo",
    onOpenItem: (WorkItem) -> Unit
) {
    val p = FioTheme.palette
    var query by remember { mutableStateOf("") }
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val filters = listOf("Tudo", "Autorizações", "Publicações", "Pendentes", "Aprovados", "Recusados", "Avisos", "Git")

    val filtered = remember(uiState.appState.items, query, filter) {
        uiState.appState.items.filter { item ->
            val matchesFilter = when (filter) {
                "Autorizações" -> item.canDecide && !item.isPublishAction
                "Publicações" -> item.canDecide && item.isPublishAction
                "Pendentes" -> item.canDecide
                "Aprovados" -> !item.isNotice && item.status.lowercase() in setOf("approved", "done")
                "Recusados" -> !item.isNotice && item.status.equals("rejected", ignoreCase = true)
                "Avisos" -> item.isNotice
                "Git" -> item.isGitAction
                else -> true
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.body.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.subcategory.lowercase().contains(q) ||
                item.digest.lowercase().contains(q) ||
                (item.branch?.lowercase()?.contains(q) == true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filtrar por título, subcategoria, branch ou hash...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filters) { f ->
                    FilterChipPill(
                        label = f,
                        selected = filter == f,
                        onClick = { filter = f }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                FioCard {
                    Text(
                        text = "Nenhum registro encontrado para este filtro.",
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val (accent, _, _) = subcategoryAccent(item.subcategory, item.category, p)
                val (stLbl, stCol, stBg) = statusColors(item.status, p)
                DemandCard(
                    categoryLabel = "${item.category.uppercase()} › ${item.subcategory.uppercase().ifBlank { "GERAL" }}",
                    categoryColor = accent,
                    statusLabel = if (item.isNotice) (if (item.seen) "Lido" else "Sem ler") else "$stLbl ${item.versionLabel}",
                    statusColor = stCol,
                    statusBg = stBg,
                    title = item.title,
                    meta = "Hash ${item.shortDigest} · ${item.updatedAt.take(16).replace("T", " ")}",
                    cta = if (item.isNotice) "Ver aviso →" else if (item.canDecide) "Revisar →" else "Abrir recibo →",
                    onClick = { onOpenItem(item) }
                )
            }
        }

        if (uiState.appState.events.isNotEmpty()) {
            item {
                Text(
                    text = "Eventos de auditoria recentes",
                    color = p.text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            items(uiState.appState.events.take(12), key = { it.id }) { ev ->
                FioCard {
                    Text(
                        text = "${ev.kind.uppercase()} · item ${ev.itemId ?: "-"} · v${ev.version ?: 1}",
                        color = p.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ev.createdAt,
                        color = p.textTri,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
