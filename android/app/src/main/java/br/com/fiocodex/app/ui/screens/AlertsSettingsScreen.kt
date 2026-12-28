package br.com.fiocodex.app.ui.screens

import br.com.fiocodex.app.alerts.ApprovalService
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.ThemePreference
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsSettingsScreen(
    uiState: FioCodexUiState,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleBiometrics: (Boolean) -> Unit,
    onToggleCategoryMuted: (categoryId: String, muted: Boolean) -> Unit,
    onOpenPauseAutomations: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val enabled = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(!ApprovalService.isPausedByUser(context))
    }
    val p = FioTheme.palette
    val activeCategories = uiState.appState.categories.filter { !it.archived }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { br.com.fiocodex.app.ui.components.PersonalIconSettings(uiState.appState.items.any { it.canDecide }) }
        if (uiState.isPaired && !uiState.isDemoMode) item {
            FioCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Aprovações em segundo plano", Modifier.weight(1f), color = p.text)
                    Switch(checked = enabled.value, onCheckedChange = { active ->
                        enabled.value = active
                        if (active) ApprovalService.startIfEligible(context, true)
                        else ApprovalService.stop(context, true)
                    })
                }
                Text("Na tela bloqueada, o aviso omite o conteúdo do pedido.", color = p.textSec, fontSize = 12.sp)
            }
        }
        item {
            FioCard {
                Text(
                    text = "Aparência (Tema)",
                    color = p.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Alterne entre tema automático do sistema, Claro (Warm Paper) ou Escuro (Graphite Slate).",
                    color = p.textSec,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePreference.entries.forEach { pref ->
                        FilterChipPill(
                            label = pref.label,
                            selected = uiState.themePreference == pref,
                            onClick = { onSelectTheme(pref) }
                        )
                    }
                }
            }
        }

        item {
            FioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Biometria local para ações sensíveis",
                            color = p.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Exige digital, rosto ou bloqueio do aparelho antes de publicar, fazer push/PR/deploy ou revogar dispositivos.",
                            color = p.textSec,
                            fontSize = 11.5.sp
                        )
                    }
                    Switch(
                        checked = uiState.biometricsRequired,
                        onCheckedChange = onToggleBiometrics
                    )
                }
            }
        }

        item {
            Text(
                text = "Notificações por categoria (tela bloqueada sem conteúdo privado)",
                color = p.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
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
                            text = if (cat.parent.isBlank()) cat.name else "${cat.parent} › ${cat.name}",
                            color = p.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (cat.muted) "Silenciada para avisos locais" else "Aviso discreto ao receber pendência",
                            color = p.textSec,
                            fontSize = 11.5.sp
                        )
                    }
                    StatusBadge(
                        label = if (cat.muted) "Silencioso" else "Ativo",
                        textColor = if (cat.muted) p.textSec else p.ok,
                        backgroundColor = if (cat.muted) p.subtle else p.okBg,
                        onClick = {
                            if (!uiState.isOffline) {
                                onToggleCategoryMuted(cat.id, !cat.muted)
                            }
                        }
                    )
                }
            }
        }

        item {
            FioButton(
                text = "Pausar automações temporariamente",
                onClick = onOpenPauseAutomations,
                style = FioButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
