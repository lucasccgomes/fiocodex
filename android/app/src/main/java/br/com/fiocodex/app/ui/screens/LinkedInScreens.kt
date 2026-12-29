package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.components.DemandCard
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.statusColors
import br.com.fiocodex.app.ui.components.subcategoryAccent
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun LinkedInHubScreen(
    uiState: FioCodexUiState,
    onOpenSubcategory: (String) -> Unit,
    onOpenItem: (WorkItem) -> Unit,
    onNewRequest: (subcategory: String) -> Unit
) {
    val p = FioTheme.palette
    val linkedInItems = uiState.appState.items.filter { it.category.equals("LinkedIn", ignoreCase = true) }
    val subcategories = remember(uiState.appState.categories, linkedInItems) {
        val fromCats = uiState.appState.categories
            .filter { it.parent.equals("LinkedIn", ignoreCase = true) && !it.archived }
            .map { it.name }
        val fromItems = linkedInItems.map { it.subcategory }.filter { it.isNotBlank() }
        (fromCats + fromItems).distinct().ifEmpty { listOf("Syncra Web", "Dia a Dia") }
    }
    var selectedChip by remember { mutableStateOf("Todas") }

    val visibleItems = remember(linkedInItems, selectedChip) {
        if (selectedChip == "Todas") linkedInItems
        else linkedInItems.filter { it.subcategory.equals(selectedChip, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChipPill(
                        label = "Todas (${linkedInItems.size})",
                        selected = selectedChip == "Todas",
                        onClick = { selectedChip = "Todas" }
                    )
                }
                items(subcategories) { sub ->
                    val count = linkedInItems.count { it.subcategory.equals(sub, ignoreCase = true) }
                    FilterChipPill(
                        label = "$sub ($count)",
                        selected = selectedChip == sub,
                        onClick = { selectedChip = sub }
                    )
                }
            }
        }

        items(subcategories, key = { "sub-$it" }) { sub ->
            val subItems = linkedInItems.filter { it.subcategory.equals(sub, ignoreCase = true) }
            val pendingCount = subItems.count { it.canDecide }
            val (accent, _, _) = subcategoryAccent(sub, "LinkedIn", p)
            DemandCard(
                categoryLabel = "SUBCATEGORIA · ${sub.uppercase()}",
                categoryColor = accent,
                borderColor = accent,
                statusLabel = if (pendingCount > 0) "$pendingCount p/ aprovar" else "Em dia",
                statusColor = if (pendingCount > 0) p.warn else p.ok,
                statusBg = if (pendingCount > 0) p.warnBg else p.okBg,
                title = sub,
                excerpt = if (sub.equals("Syncra Web", ignoreCase = true)) {
                    "Posts de produto, lançamentos e casos práticos. Fluxo editorial isolado."
                } else {
                    "Bastidores de engenharia e rotina com Codex. Fluxo independente."
                },
                meta = "${subItems.size} item(ns) na fila",
                cta = "Abrir $sub →",
                onClick = { onOpenSubcategory(sub) }
            )
        }

        val pendingPreviews = visibleItems.filter { it.canDecide }.take(6)

        item {
            Text(
                text = "Acesso direto às prévias",
                color = p.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        }

        if (pendingPreviews.isEmpty()) {
            item {
                FioCard {
                    Text(
                        text = if (selectedChip == "Todas") {
                            "Nenhuma prévia aguardando aprovação no LinkedIn."
                        } else {
                            "Nenhuma prévia pendente em $selectedChip."
                        },
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(pendingPreviews, key = { it.id }) { item ->
                val (accent, _, _) = subcategoryAccent(item.subcategory, item.category, p)
                val (stLbl, stCol, stBg) = statusColors(item.status, p)
                DemandCard(
                    categoryLabel = "${item.subcategory.uppercase()} · ${item.versionLabel}",
                    categoryColor = accent,
                    statusLabel = stLbl,
                    statusColor = stCol,
                    statusBg = stBg,
                    title = item.title,
                    meta = "Hash ${item.shortDigest} · ${item.media.size} mídia(s)",
                    cta = "Prévia →",
                    onClick = { onOpenItem(item) }
                )
            }
        }

        item {
            val targetSubcategory = if (selectedChip != "Todas") selectedChip else subcategories.first()
            FioButton(
                text = "+ Nova pauta LinkedIn",
                onClick = { onNewRequest(targetSubcategory) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun LinkedInSubcategoryScreen(
    subcategory: String,
    uiState: FioCodexUiState,
    onOpenItem: (WorkItem) -> Unit,
    onNewRequest: () -> Unit
) {
    val p = FioTheme.palette
    val (accent, accentSoft, accentBorder) = subcategoryAccent(subcategory, "LinkedIn", p)
    val subItems = remember(uiState.appState.items, subcategory) {
        uiState.appState.items.filter {
            it.category.equals("LinkedIn", ignoreCase = true) &&
                it.subcategory.equals(subcategory, ignoreCase = true)
        }
    }
    var filter by remember { mutableStateOf("Todos") }
    val filtered = remember(subItems, filter) {
        when (filter) {
            "Pendentes" -> subItems.filter { it.canDecide }
            "Aprovados" -> subItems.filter { it.status.lowercase() in setOf("approved", "done") }
            "Recusados" -> subItems.filter { it.status.equals("rejected", ignoreCase = true) }
            else -> subItems
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FioCard(backgroundColor = accentSoft, borderColor = accentBorder) {
                Text(
                    text = "Fluxo exclusivo $subcategory",
                    color = accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Prévias, ajustes por versão e recibos isolados nesta subcategoria.",
                    color = p.text,
                    fontSize = 12.sp
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("Todos", "Pendentes", "Aprovados", "Recusados")) { f ->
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
                        text = "Nenhum item em $subcategory para este filtro.",
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val (stLbl, stCol, stBg) = statusColors(item.status, p)
                DemandCard(
                    categoryLabel = "${subcategory.uppercase()} · ${item.versionLabel}",
                    categoryColor = accent,
                    statusLabel = stLbl,
                    statusColor = stCol,
                    statusBg = stBg,
                    title = item.title,
                    excerpt = item.body.take(120),
                    meta = "Hash ${item.shortDigest} · ${if (item.previousBody != null) "Com diff" else "Versão inicial"}",
                    cta = if (item.canDecide) "Abrir ${item.versionLabel} →" else "Ver recibo →",
                    onClick = { onOpenItem(item) }
                )
            }
        }

        item {
            FioButton(
                text = "+ Nova pauta em $subcategory",
                onClick = onNewRequest,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
