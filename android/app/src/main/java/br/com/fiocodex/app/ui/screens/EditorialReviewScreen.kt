package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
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
import br.com.fiocodex.app.ui.components.ApprovalConfirmSheet
import br.com.fiocodex.app.ui.components.DiffPreviewBox
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.PostPreviewCard
import br.com.fiocodex.app.ui.components.RejectItemSheet
import br.com.fiocodex.app.ui.components.ReviseItemSheet
import br.com.fiocodex.app.ui.components.VersionStrip
import br.com.fiocodex.app.ui.components.subcategoryAccent
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun EditorialReviewScreen(
    item: WorkItem?,
    uiState: FioCodexUiState,
    onApproveWithBiometrics: (item: WorkItem, publicConsent: Boolean) -> Unit,
    onRevise: (item: WorkItem, comment: String) -> Unit,
    onReject: (item: WorkItem, comment: String) -> Unit,
    onOpenThread: (itemId: String) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val p = FioTheme.palette
    if (item == null) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            FioCard {
                Text("Item não encontrado no estado atual.", color = p.textSec, fontSize = 13.sp)
                FioButton("Voltar", onClick = onBack, style = FioButtonStyle.SECONDARY)
            }
        }
        return
    }

    var showApproveSheet by remember { mutableStateOf(false) }
    var showReviseSheet by remember { mutableStateOf(false) }
    var showRejectSheet by remember { mutableStateOf(false) }

    var loaded by remember(item.digest) { mutableStateOf(emptySet<String>()) }
    val mediaReady = (uiState.isDemoMode || item.media.all { it in loaded }) && item.target != "TESTE · Sem publicação"
    val canDecide = uiState.canDecideItem(item)
    val isUncertain = uiState.uncertainItemIds.contains(item.id) || item.status.equals("uncertain", ignoreCase = true)
    val (accent, _, _) = subcategoryAccent(item.subcategory, item.category, p)

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                VersionStrip(
                    versionLabel = "Versão ${item.versionLabel}",
                    hashLabel = item.shortDigest,
                    note = if (item.canDecide) "Congelada · Aguardando decisão" else "Status: ${item.status}"
                )
            }

            item { EditorialTiming(item,uiState) }
            if (isUncertain) {
                item {
                    FioCard(backgroundColor = p.warnBg, borderColor = p.warnBorder) {
                        Text(
                            text = "RESULTADO INCERTO — REENVIO BLOQUEADO",
                            color = p.warn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "A conexão caiu após o envio da decisão. Consulte o estado real no servidor antes de qualquer nova ação.",
                            color = p.text,
                            fontSize = 12.sp
                        )
                        FioButton(
                            text = "Consultar estado real no servidor",
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (item.status.equals("running", ignoreCase = true) || item.status.equals("changes", ignoreCase = true)) {
                item {
                    FioCard(backgroundColor = p.warnBg, borderColor = p.warnBorder) {
                        Text(
                            text = "Codex está processando revisão",
                            color = p.warn,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "A versão anterior foi suspensa automaticamente. Nenhuma publicação ocorre sem nova aprovação.",
                            color = p.text,
                            fontSize = 12.sp
                        )
                        FioButton(
                            text = "Atualizar status",
                            onClick = onRefresh,
                            style = FioButtonStyle.SECONDARY,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (!item.previousBody.isNullOrBlank()) {
                item {
                    DiffPreviewBox(
                        header = "DIFF v${(item.version - 1).coerceAtLeast(1)} → ${item.versionLabel} (${item.subcategory.uppercase()})",
                        removedText = "- ${item.previousBody.lines().firstOrNull().orEmpty()}",
                        addedText = "+ ${item.body.lines().firstOrNull().orEmpty()}",
                        accentColor = accent
                    )
                }
            }

            item {
                PostPreviewCard(
                    item = item,
                    onLoaded = { loaded = loaded + it },
                    locked = item.status.equals("approved", ignoreCase = true) || item.status.equals("done", ignoreCase = true)
                )
            }

            item {
                FioButton(
                    text = "Abrir conversa e comentários do item",
                    onClick = { onOpenThread(item.id) },
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (!item.isNotice || (item.isFailure && item.noticeActive)) Surface(
            color = p.surface,
            border = BorderStroke(1.dp, p.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FioButton(
                    text = if (item.isPublishAction || item.action == "review") {
                        "Aprovar versão exata ${item.versionLabel}"
                    } else {
                        "Aprovar ${item.actionName} (${item.versionLabel})"
                    },
                    onClick = { showApproveSheet = true },
                    style = FioButtonStyle.PRIMARY,
                    enabled = mediaReady && canDecide && !uiState.isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FioButton(
                        text = "Solicitar alteração",
                        onClick = { showReviseSheet = true },
                        style = FioButtonStyle.SECONDARY,
                        enabled = canDecide && !uiState.isSubmitting,
                        modifier = Modifier.weight(1f)
                    )
                    FioButton(
                        text = "Recusar",
                        onClick = { showRejectSheet = true },
                        style = FioButtonStyle.GHOST_DANGER,
                        enabled = canDecide && !uiState.isSubmitting,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showApproveSheet) {
        ApprovalConfirmSheet(
            item = item,
            biometricsEnabled = uiState.biometricsRequired,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { showApproveSheet = false },
            onConfirm = { publicConsent ->
                showApproveSheet = false
                onApproveWithBiometrics(item, publicConsent)
            }
        )
    }

    if (showReviseSheet) {
        ReviseItemSheet(
            item = item,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { showReviseSheet = false },
            onSubmitRevise = { comment ->
                showReviseSheet = false
                onRevise(item, comment)
            }
        )
    }

    if (showRejectSheet) {
        RejectItemSheet(
            item = item,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { showRejectSheet = false },
            onSubmitReject = { reason ->
                showRejectSheet = false
                onReject(item, reason)
            }
        )
    }
}

@Composable
fun DecisionReceiptScreen(
    item: WorkItem?,
    uiState: FioCodexUiState,
    onBackToQueue: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewRequest: () -> Unit
) {
    val p = FioTheme.palette
    if (item == null) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            FioCard {
                Text("Recibo não encontrado.", color = p.textSec, fontSize = 13.sp)
                FioButton("Voltar", onClick = onBackToQueue, style = FioButtonStyle.SECONDARY)
            }
        }
        return
    }

    val isRejected = item.status.equals("rejected", ignoreCase = true)
    val itemEvents = uiState.appState.events.filter { it.itemId == item.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FioCard(
                backgroundColor = if (isRejected) p.errBg else p.okBg,
                borderColor = if (isRejected) p.errBorder else p.okBorder
            ) {
                Text(
                    text = if (isRejected) {
                        "✕ Versão ${item.versionLabel} recusada e encerrada"
                    } else {
                        "✓ Versão ${item.versionLabel} aprovada com sucesso"
                    },
                    color = if (isRejected) p.err else p.ok,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Hash ${item.shortDigest} · Ação: ${item.actionName} · Status: ${item.status}",
                    color = p.text,
                    fontSize = 12.sp
                )
            }
        }

        item { EditorialTiming(item,uiState) }
        if (item.isPublishAction || item.action == "review") {
            item {
                PostPreviewCard(item = item, locked = !isRejected)
            }
        } else {
            item {
                FioCard {
                    Text(item.title, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(item.body, color = p.textSec, fontSize = 12.5.sp)
                }
            }
        }

        item {
            FioCard {
                Text(
                    text = "AUDITORIA DA VERSÃO ${item.versionLabel}",
                    color = p.textSec,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                if (itemEvents.isEmpty()) {
                    Text(
                        text = "Atualizado em ${item.updatedAt}",
                        color = p.text,
                        fontSize = 12.sp
                    )
                } else {
                    itemEvents.forEach { ev ->
                        Text(
                            text = "${ev.createdAt.take(19).replace("T", " ")} · ${ev.kind} (v${ev.version ?: item.version})",
                            color = p.text,
                            fontSize = 12.sp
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
                    text = "Voltar à fila",
                    onClick = onBackToQueue,
                    style = FioButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f)
                )
                FioButton(
                    text = "Ver histórico",
                    onClick = onOpenHistory,
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f)
                )
            }
            if (isRejected) {
                FioButton(
                    text = "Criar nova pauta do zero",
                    onClick = onNewRequest,
                    style = FioButtonStyle.GHOST,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
