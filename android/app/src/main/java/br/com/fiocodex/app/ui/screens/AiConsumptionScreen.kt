package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.ModelUsage
import br.com.fiocodex.app.data.acceptsRequest
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

internal fun consumptionGroups(models: List<ModelUsage>): Map<ModelUsage, List<ModelUsage>> {
    val router = models.firstOrNull { it.name == "OpenRouter" }
    val children = models.filter { router != null && it != router && it.provider == "OpenRouter" }
    return models.filterNot { it in children }.associateWith { if (it == router) children else emptyList() }
}

@Composable
fun AiConsumptionScreen(
    uiState: FioCodexUiState,
    onSelectModelForRequest: (String) -> Unit
) {
    val p = FioTheme.palette
    var mode by remember { mutableStateOf("Hoje") }
    val groups = consumptionGroups(uiState.appState.models)
    val models = groups.keys.toList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("Hoje", "Mês", "Por projeto")) { tab ->
                    FilterChipPill(
                        label = tab,
                        selected = mode == tab,
                        onClick = { mode = tab }
                    )
                }
            }
        }

        item {
            FioCard(backgroundColor = p.warnBg, borderColor = p.warnBorder) {
                Text(
                    text = "Transparência de cota: sem números inventados",
                    color = p.warn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Quando o provedor não informa cota ou tokens via API, o app exibe \"Não informado\" em vez de zero.",
                    color = p.text,
                    fontSize = 11.5.sp
                )
            }
        }

        if (models.isEmpty()) {
            item {
                FioCard {
                    Text(
                        text = "Nenhum provedor reportado pelo servidor.",
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(models, key = { it.name }) { model ->
                ModelUsageCard(
                    model = model,
                    children = groups.getValue(model),
                    mode = mode,
                    onClick = if (model.acceptsRequest()) ({ onSelectModelForRequest(model.name) }) else null
                )
            }
        }
    }
}

@Composable
private fun ModelUsageCard(
    model: ModelUsage,
    children: List<ModelUsage>,
    mode: String,
    onClick: (() -> Unit)?
) {
    val p = FioTheme.palette
    val (stLabel, stCol, stBg) = when (model.status.lowercase()) {
        "active", "ok", "available" -> Triple("Ativo", p.ok, p.okBg)
        "warning" -> Triple(
            model.quotaPercent?.let { "Alerta ${it.toInt()}%" } ?: "Alerta",
            p.warn,
            p.warnBg
        )
        "quota_reached", "exhausted" -> Triple("Cota atingida", p.warn, p.warnBg)
        "unavailable", "offline" -> Triple("Conta indisponível", p.err, p.errBg)
        "unknown" -> Triple("Desconhecido", p.textSec, p.subtle)
        else -> Triple(model.status.ifBlank { "Desconhecido" }, p.textSec, p.subtle)
    }

    FioCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = model.name,
                color = p.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            StatusBadge(label = stLabel, textColor = stCol, backgroundColor = stBg)
        }

        if (children.isNotEmpty()) {
            Text(
                text = "Cota diária compartilhada por ${children.size} modelos",
                color = p.text, fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            if (model.freeUsed != null && model.freeLimit != null) {
                Text(text = "Conta hoje · ${model.freeUsed} de ${model.freeLimit} chamadas gratuitas",
                    color = p.text, fontSize = 12.sp)
            }
            Text(text = children.joinToString(" · ") { it.name }, color = p.textSec, fontSize = 12.sp)
        }
        if (mode == "Hoje" || mode == "Mês") {
            br.com.fiocodex.app.ui.components.SignalMeter(model.quotaPercent, stCol)
        }
        when (mode) {
            "Hoje" -> {
                Text(
                    text = (if (children.isNotEmpty()) "No PC · " else "") + "Chamadas hoje: ${formatNullableCount(model.callsToday)} · Tokens hoje: ${formatNullableTokens(model.tokensToday)}",
                    color = p.textSec,
                    fontSize = 12.sp
                )
                Text(
                    text = "Cota oficial: ${formatNullablePercent(model.quotaPercent)}" +
                        (model.resetAt?.let { " · Reset: $it" } ?: ""),
                    color = p.textTri,
                    fontSize = 11.5.sp
                )
            }
            "Mês" -> {
                Text(
                    text = (if (children.isNotEmpty()) "No PC · " else "") + "Chamadas no mês: ${formatNullableCount(model.callsMonth)} · Tokens no mês: ${formatNullableTokens(model.tokensMonth)}",
                    color = p.textSec,
                    fontSize = 12.sp
                )
                Text(
                    text = "Cota oficial: ${formatNullablePercent(model.quotaPercent)}",
                    color = p.textTri,
                    fontSize = 11.5.sp
                )
            }
            else -> {
                if (model.projects.isEmpty()) {
                    Text(
                        text = "Sem detalhamento por projeto informado pela API.",
                        color = p.textSec,
                        fontSize = 12.sp
                    )
                } else {
                    model.projects.forEach { proj ->
                        Text(
                            text = "• ${proj.project}: ${formatNullableCount(proj.calls)} chamadas · ${formatNullableTokens(proj.tokens)} tokens",
                            color = p.textSec,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

fun formatNullableCount(value: Long?): String = value?.toString() ?: "Não informado"

fun formatNullableTokens(value: Long?): String {
    if (value == null) return "Não informado"
    return when {
        value >= 1_000_000 -> String.format(java.util.Locale.ROOT, "%.1fM", value / 1_000_000.0)
        value >= 1_000 -> String.format(java.util.Locale.ROOT, "%.1fk", value / 1_000.0)
        else -> value.toString()
    }
}

fun formatNullablePercent(value: Double?): String =
    value?.let { if (it > 0 && it < 1) "<1%" else "${it.toInt()}%" } ?: "Não informada pela API"
