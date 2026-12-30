package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.components.DemandCard
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.statusColors
import br.com.fiocodex.app.ui.components.subcategoryAccent
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun HomeScreen(
    uiState: FioCodexUiState,
    onNotices: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLinkedIn: () -> Unit,
    onAuthorizations: () -> Unit,
    onOpenItem: (WorkItem) -> Unit,
    onOpenNewRequest: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenPairing: () -> Unit,
    onRefresh: () -> Unit
) {
    val p = FioTheme.palette
    val pendingPublish = uiState.appState.items.filter { it.canDecide && it.isPublishAction }
    val authorizations = uiState.appState.items.filter { it.canDecide && !it.isPublishAction }
    val pendingAll = uiState.appState.items.filter { it.canDecide }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    br.com.fiocodex.app.ui.components.NeuralMascot(pendingAll.isNotEmpty())
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onOpenSearch),
                    shape = RoundedCornerShape(10.dp),
                    color = p.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, p.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Buscar demandas, hashes, tarefas ou histórico...",
                            color = p.textTri,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = p.textSec
                        )
                    }
                }
            }
        }

        item { TaskSummary(uiState, onOpenTasks) }
        item { NoticeSummary(uiState.appState.items, onNotices) }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FioCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLinkedIn
                ) {
                    Text(
                        text = "${pendingPublish.size}",
                        color = p.warn,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Publicações",
                        color = p.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Aguardando decisão",
                        color = p.textSec,
                        fontSize = 11.sp
                    )
                }
                FioCard(
                    modifier = Modifier.weight(1f),
                    onClick = onAuthorizations
                ) {
                    Text(
                        text = "${authorizations.size}",
                        color = p.proj,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Autorizações",
                        color = p.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Por ação",
                        color = p.textSec,
                        fontSize = 11.sp
                    )
                }
            }
        }


        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aguardando sua decisão",
                    color = p.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (uiState.isLoading) "Atualizando..." else "Atualizar",
                    color = p.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            enabled = !uiState.isLoading,
                            role = Role.Button,
                            onClick = onRefresh
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        if (pendingAll.isEmpty()) {
            item {
                FioCard {
                    Text(
                        text = "Nenhuma pendência aguardando decisão agora.",
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(pendingAll.take(6), key = { it.id }) { item ->
                val (accent, _, _) = subcategoryAccent(item.subcategory, item.category, p)
                val (stLbl, stCol, stBg) = statusColors(item.status, p)
                DemandCard(
                    categoryLabel = "${item.category.uppercase()} › ${item.subcategory.uppercase().ifBlank { "GERAL" }}",
                    categoryColor = accent,
                    statusLabel = "${item.versionLabel} $stLbl",
                    statusColor = stCol,
                    statusBg = stBg,
                    title = item.title,
                    meta = "${item.actionName} · ${item.versionLabel}",
                    cta = "Revisar →",
                    onClick = { onOpenItem(item) }
                )
            }
        }

        item {
            Text(
                text = "Atalhos rápidos",
                color = p.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FioButton(
                        text = "+ Nova demanda",
                        onClick = onOpenNewRequest,
                        style = FioButtonStyle.PRIMARY,
                        modifier = Modifier.weight(1f)
                    )
                    FioButton(
                        text = "Categorias",
                        onClick = onOpenCategories,
                        style = FioButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FioButton(
                        text = "Alertas & Tema",
                        onClick = onOpenAlerts,
                        style = FioButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f)
                    )
                    FioButton(
                        text = "QR & Biometria",
                        onClick = onOpenPairing,
                        style = FioButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
