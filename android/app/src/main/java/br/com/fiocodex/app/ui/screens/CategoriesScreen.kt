package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import br.com.fiocodex.app.data.CategoryItem
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun CategoriesScreen(
    uiState: FioCodexUiState,
    onCreateCategory: (name: String, parent: String) -> Unit,
    onUpdateCategory: (id: String, name: String?, muted: Boolean?, archived: Boolean?) -> Unit,
    onOpenLinkedIn: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenAlerts: () -> Unit
) {
    val p = FioTheme.palette
    var newName by remember { mutableStateOf("") }
    var newParent by remember { mutableStateOf("") }
    var renamingCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var renameText by remember { mutableStateOf("") }

    val activeCategories = uiState.appState.categories.filter { !it.archived }
    val archivedCategories = uiState.appState.categories.filter { it.archived }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Separe frentes sem misturar demandas. Cada categoria e subcategoria mantém fila, histórico e alertas próprios.",
                color = p.textSec,
                fontSize = 12.5.sp
            )
        }

        item {
            FioCard {
                Text(
                    text = "Criar categoria ou subcategoria",
                    color = p.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nome (ex.: Artigos ou Infra)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newParent,
                    onValueChange = { newParent = it },
                    label = { Text("Categoria principal (opcional, ex.: LinkedIn)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FioButton(
                    text = "+ Criar categoria",
                    onClick = {
                        onCreateCategory(newName.trim(), newParent.trim())
                        newName = ""
                        newParent = ""
                    },
                    enabled = newName.isNotBlank() && !uiState.isOffline && !uiState.isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (renamingCategory != null) {
            item {
                val target = renamingCategory!!
                FioCard(borderColor = p.primary) {
                    Text(
                        text = "Renomear \"${target.name}\"",
                        color = p.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FioButton(
                            text = "Salvar nome",
                            onClick = {
                                onUpdateCategory(target.id, renameText.trim(), null, null)
                                renamingCategory = null
                            },
                            enabled = renameText.isNotBlank() && !uiState.isOffline,
                            modifier = Modifier.weight(1f)
                        )
                        FioButton(
                            text = "Cancelar",
                            onClick = { renamingCategory = null },
                            style = FioButtonStyle.SECONDARY,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        items(activeCategories, key = { it.id }) { cat ->
            FioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (cat.parent.isBlank()) "CATEGORIA PRINCIPAL" else "SUBCATEGORIA DE ${cat.parent.uppercase()}",
                            color = p.textSec,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cat.name,
                            color = p.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusBadge(
                        label = if (cat.muted) "Silenciada" else "Alertas ativos",
                        textColor = if (cat.muted) p.textSec else p.ok,
                        backgroundColor = if (cat.muted) p.subtle else p.okBg
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FioButton(
                        text = if (cat.muted) "Ativar som" else "Silenciar",
                        onClick = { onUpdateCategory(cat.id, null, !cat.muted, null) },
                        style = FioButtonStyle.SECONDARY,
                        enabled = !uiState.isOffline && !uiState.isSubmitting,
                        modifier = Modifier.weight(1f)
                    )
                    FioButton(
                        text = "Renomear",
                        onClick = {
                            renamingCategory = cat
                            renameText = cat.name
                        },
                        style = FioButtonStyle.SECONDARY,
                        enabled = !uiState.isOffline && !uiState.isSubmitting,
                        modifier = Modifier.weight(1f)
                    )
                    FioButton(
                        text = "Arquivar",
                        onClick = { onUpdateCategory(cat.id, null, null, true) },
                        style = FioButtonStyle.GHOST_DANGER,
                        enabled = !uiState.isOffline && !uiState.isSubmitting,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (archivedCategories.isNotEmpty()) {
            item {
                Text(
                    text = "Arquivadas (${archivedCategories.size})",
                    color = p.textSec,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            items(archivedCategories, key = { it.id }) { cat ->
                FioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = cat.name, color = p.textSec, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        FioButton(
                            text = "Restaurar",
                            onClick = { onUpdateCategory(cat.id, null, null, false) },
                            style = FioButtonStyle.SECONDARY,
                            enabled = !uiState.isOffline && !uiState.isSubmitting
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FioButton(
                    text = "Abrir LinkedIn",
                    onClick = onOpenLinkedIn,
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f)
                )
                FioButton(
                    text = "Abrir Projetos",
                    onClick = onOpenProjects,
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f)
                )
            }
            FioButton(
                text = "Notificações e tema",
                onClick = onOpenAlerts,
                style = FioButtonStyle.GHOST,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
