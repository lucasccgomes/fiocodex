package br.com.fiocodex.app.ui.screens

import br.com.fiocodex.app.data.requestCategories
import br.com.fiocodex.app.data.acceptsRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.OutlinedTextField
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
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewRequestScreen(
    uiState: FioCodexUiState,
    initialModel: String?,
    initialCategory: String,
    initialSubcategory: String,
    onSubmit: (category: String, subcategory: String, title: String, body: String, model: String) -> Unit,
    onOpenAiConsumption: () -> Unit
) {
    val p = FioTheme.palette
    val presets = remember(uiState.appState.categories) { requestCategories(uiState.appState.categories) }
    val initial = (initialCategory to initialSubcategory).takeIf { it in presets }
        ?: presets.firstOrNull { it.first == initialCategory }
        ?: presets.firstOrNull()
    var selection by remember(initialCategory, initialSubcategory, presets.isEmpty()) { mutableStateOf(initial) }
    val models = uiState.appState.models
    val availableModels = models.map { it.name }
    val validInitialModel = initialModel?.takeIf { candidate ->
        models.any { it.name == candidate && it.acceptsRequest() }
    }
    var selectedModel by remember(initialModel, models.isEmpty()) {
        mutableStateOf(validInitialModel ?: models.firstOrNull { it.acceptsRequest() }?.name)
    }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    val canSubmit = selection in presets && models.any { it.name == selectedModel && it.acceptsRequest() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "1. Categoria e subcategoria",
                color = p.textSec,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { (cat, sub) ->
                    val label = if (sub.isBlank()) cat else "$cat › $sub"
                    FilterChipPill(
                        label = label,
                        selected = selection == (cat to sub),
                        onClick = {
                            selection = cat to sub
                        }
                    )
                }
            }
        }

        item {
            Text(
                text = "2. Escolha a IA executora",
                color = p.textSec,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                availableModels.forEach { modelName ->
                    val usage = uiState.appState.models.firstOrNull { it.name == modelName }
                    val unavailable = usage?.acceptsRequest() != true
                    val selected = !unavailable && selectedModel == modelName
                    FioCard(
                        borderColor = if (selected) p.primary else p.border,
                        backgroundColor = if (selected) p.primarySoft else p.surface,
                        onClick = { if (!unavailable) selectedModel = modelName }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (selected) "● " else "○ ") + modelName,
                                    color = p.text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (usage?.status?.lowercase()) {
                                        "unavailable", "offline" -> "Conta indisponível (sem sessão autenticada)"
                                        "quota_reached", "exhausted" -> "Limite atingido — verifique janela de reset"
                                        "warning" -> "Ativo com alerta de uso local"
                                        else -> if (!uiState.isDemoMode && modelName != "Codex") {
                                            "Fila manual · sem execução automática"
                                        } else "Pronto para receber a demanda"
                                    },
                                    color = p.textSec,
                                    fontSize = 11.sp
                                )
                            }
                            StatusBadge(
                                label = when {
                                    selected -> "Selecionada"
                                    unavailable -> "Indisponível"
                                    !uiState.isDemoMode && modelName != "Codex" -> "Manual"
                                    else -> "Pronta"
                                },
                                textColor = when {
                                    selected -> p.primary
                                    unavailable -> p.err
                                    else -> p.ok
                                },
                                backgroundColor = when {
                                    selected -> p.surface
                                    unavailable -> p.errBg
                                    else -> p.okBg
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            FioCard {
                Text(
                    text = "3. Briefing da demanda",
                    color = p.textSec,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título curto da demanda") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Instruções completas, contexto e objetivo") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            FioButton(
                text = if (uiState.isSubmitting) "Enviando..." else "Enviar demanda ao servidor",
                onClick = {
                    val target = selection ?: return@FioButton
                    onSubmit(
                        target.first,
                        target.second,
                        title.trim(),
                        body.trim(),
                        selectedModel ?: return@FioButton
                    )
                },
                enabled = canSubmit && title.isNotBlank() && body.isNotBlank() && !uiState.isOffline && !uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
            FioButton(
                text = "Ver consumo e status das IAs",
                onClick = onOpenAiConsumption,
                style = FioButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
