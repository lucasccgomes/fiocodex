package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun ServerScreen(
    uiState: FioCodexUiState,
    onRefresh: () -> Unit,
    onOpenPause: () -> Unit,
    onOpenResilience: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenAlertsSettings: () -> Unit
) {
    val p = FioTheme.palette
    val srv = uiState.appState.server

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile("CPU", srv.cpuPercent, p.ok, Modifier.weight(1f))
                MetricTile("RAM", srv.ramPercent, p.primary, Modifier.weight(1f))
                MetricTile("DISCO", srv.diskPercent, p.warn, Modifier.weight(1f))
            }
        }

        item {
            FioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SERVIÇOS · ${uiState.serverHost.ifBlank { "não pareado" }}",
                        color = p.textSec,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(
                        label = "${srv.services.size} ativo(s)",
                        textColor = if (srv.services.isNotEmpty()) p.ok else p.textSec,
                        backgroundColor = if (srv.services.isNotEmpty()) p.okBg else p.subtle
                    )
                }
                Text(
                    text = if (srv.services.isEmpty()) "Nenhum serviço reportado" else srv.services.joinToString(" · "),
                    color = p.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Fila atual: ${srv.queued?.toString() ?: "Não informada"} · " +
                        "WebSocket: ${if (uiState.wsConnected) "Conectado" else "Polling em primeiro plano"} · " +
                        "Automações: ${if (srv.paused) "Pausadas" else "Ativas"}",
                    color = p.textSec,
                    fontSize = 12.sp
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FioButton(
                    text = "Pausar automações",
                    onClick = onOpenPause,
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f)
                )
                FioButton(
                    text = "Offline / Incerto",
                    onClick = onOpenResilience,
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FioButton(
                    text = "Pareamento QR",
                    onClick = onOpenPairing,
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f)
                )
                FioButton(
                    text = "Dispositivos",
                    onClick = onOpenDevices,
                    style = FioButtonStyle.GHOST_DANGER,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FioButton(
                    text = "Tema & Alertas",
                    onClick = onOpenAlertsSettings,
                    style = FioButtonStyle.GHOST,
                    modifier = Modifier.weight(1f)
                )
                FioButton(
                    text = if (uiState.isLoading) "Sincronizando..." else "Sincronizar agora",
                    onClick = onRefresh,
                    style = FioButtonStyle.PRIMARY,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: Double?,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier
) {
    val p = FioTheme.palette
    FioCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = p.textSec, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Text(value?.let { "${it.toInt()}%" } ?: "—", color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            br.com.fiocodex.app.ui.components.SignalMeter(value, color)
        }
    }
}

@Composable
fun PauseAutomationsScreen(
    uiState: FioCodexUiState,
    onSetPaused: (Boolean) -> Unit,
    onOpenResilience: () -> Unit
) {
    val p = FioTheme.palette
    val paused = uiState.appState.server.paused
    val queued = uiState.appState.server.queued ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FioCard(
                backgroundColor = if (paused) p.warnBg else p.okBg,
                borderColor = if (paused) p.warnBorder else p.okBorder
            ) {
                Text(
                    text = if (paused) "Automações PAUSADAS no servidor" else "Automações ATIVAS no servidor",
                    color = if (paused) p.warn else p.ok,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "O interruptor mestre congela novos agendamentos públicos e execuções em fila sem perder rascunhos salvos.",
                    color = p.text,
                    fontSize = 12.sp
                )
            }
        }

        item {
            FioCard {
                Text("FILA ATUAL", color = p.textSec, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text("$queued item(ns) na fila do servidor", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "A ordem é preservada enquanto o servidor estiver pausado.",
                    color = p.textSec,
                    fontSize = 12.sp
                )
            }
        }

        item {
            FioButton(
                text = if (paused) "Retomar automações no servidor" else "Pausar todas as automações",
                onClick = { onSetPaused(!paused) },
                style = if (paused) FioButtonStyle.PRIMARY else FioButtonStyle.DANGER,
                enabled = !uiState.isOffline && !uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
            FioButton(
                text = "Ver estados offline e resultado incerto",
                onClick = onOpenResilience,
                style = FioButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ResilienceScreen(
    uiState: FioCodexUiState,
    onConsultServerState: () -> Unit,
    onToggleDemoOffline: (Boolean) -> Unit
) {
    val p = FioTheme.palette
    val uncertainItems = uiState.appState.items.filter {
        uiState.uncertainItemIds.contains(it.id) || it.status.equals("uncertain", ignoreCase = true)
    }

    val hasUncertain = uncertainItems.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FioCard(
                backgroundColor = if (hasUncertain) p.warnBg else p.surface,
                borderColor = if (hasUncertain) p.warnBorder else p.border
            ) {
                Text(
                    text = "RESULTADO INCERTO (${uncertainItems.size})",
                    color = if (hasUncertain) p.warn else p.textSec,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (hasUncertain) {
                        "Quando a conexão cai após o envio de uma decisão, o reenvio automático fica bloqueado para evitar duplicidade. Consulte o estado real antes de decidir novamente."
                    } else {
                        "Nenhuma ação com resultado incerto no momento. Caso a conexão caia após um envio, o reenvio automático é bloqueado até consultar o servidor."
                    },
                    color = p.text,
                    fontSize = 12.sp
                )
                if (hasUncertain) {
                    uncertainItems.forEach { uncertain ->
                        Text(
                            text = "• ${uncertain.title} (${uncertain.versionLabel} · ${uncertain.shortDigest})",
                            color = p.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                FioButton(
                    text = if (uiState.isLoading) "Consultando..." else "Consultar status real no servidor",
                    onClick = onConsultServerState,
                    style = FioButtonStyle.PRIMARY,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasUncertain) {
                    FioButton(
                        text = "Reenvio automático bloqueado",
                        onClick = {},
                        style = FioButtonStyle.SECONDARY,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            FioCard(
                backgroundColor = if (uiState.isOffline) p.errBg else p.okBg,
                borderColor = if (uiState.isOffline) p.errBorder else p.okBorder
            ) {
                Text(
                    text = if (uiState.isOffline) "MODO OFFLINE ATIVO" else "CONEXÃO ESTÁVEL",
                    color = if (uiState.isOffline) p.err else p.ok,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (uiState.isOffline) {
                        "Sem rede, o cache local permanece legível, mas aprovações públicas, recusas, revisões e gates Git ficam estritamente bloqueados."
                    } else {
                        "Comunicação ativa com o servidor. Se a rede cair, o cache local permanece legível e decisões sensíveis são bloqueadas automaticamente."
                    },
                    color = p.text,
                    fontSize = 12.sp
                )
                FioButton(
                    text = if (uiState.isOffline) "Tentar reconectar ao servidor" else "Verificar conexão agora",
                    onClick = onConsultServerState,
                    style = FioButtonStyle.SECONDARY,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (uiState.isDemoMode) {
            item {
                FioCard {
                    Text(
                        text = "Simulação de resiliência (Modo Demonstrativo)",
                        color = p.primary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FioButton(
                        text = if (uiState.isOffline) "Restaurar conexão simulada" else "Simular perda de conexão",
                        onClick = { onToggleDemoOffline(!uiState.isOffline) },
                        style = FioButtonStyle.SECONDARY,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
