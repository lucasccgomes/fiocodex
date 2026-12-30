package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.components.ApprovalConfirmSheet
import br.com.fiocodex.app.ui.components.DemandCard
import br.com.fiocodex.app.ui.components.DiffPreviewBox
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.RejectItemSheet
import br.com.fiocodex.app.ui.components.ReviseItemSheet
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.components.statusColors
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun ProjectsHubScreen(
    uiState: FioCodexUiState,
    onOpenProject: (String) -> Unit,
    onOpenGitGates: () -> Unit,
    onOpenNewRequest: () -> Unit
) {
    val p = FioTheme.palette
    val projectItems = uiState.appState.items.filter { !it.isNotice && !it.category.equals("LinkedIn", ignoreCase = true) }
    val projectNames = remember(uiState.appState.categories, projectItems) {
        val fromCats = uiState.appState.categories
            .filter { it.parent.equals("Projetos", ignoreCase = true) && !it.archived }
            .map { it.name }
        val fromItems = projectItems.map { it.subcategory }.filter { it.isNotBlank() }
        (fromCats + fromItems).distinct().ifEmpty { listOf("FioCodex Android") }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(projectNames, key = { it }) { projectName ->
            val itemsInProject = projectItems.filter { !it.isNotice && it.subcategory.equals(projectName, ignoreCase = true) }
            val doneCount = itemsInProject.count { it.status.lowercase() in setOf("approved", "done") }
            val pendingGates = itemsInProject.count { it.canDecide && it.isGitAction }
            val branch = itemsInProject.firstOrNull { !it.branch.isNullOrBlank() }?.branch ?: "main"
            val progress = if (itemsInProject.isEmpty()) 0f else doneCount.toFloat() / itemsInProject.size.toFloat()

            FioCard(onClick = { onOpenProject(projectName) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = projectName,
                        color = p.text,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(
                        label = if (pendingGates > 0) "$pendingGates autorização(ões)" else "Estável",
                        textColor = if (pendingGates > 0) p.warn else p.proj,
                        backgroundColor = if (pendingGates > 0) p.warnBg else p.projSoft
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.subtle)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.proj)
                        )
                    }
                }
                Text(
                    text = "$doneCount/${itemsInProject.size} concluídas · $pendingGates autorizações pendentes",
                    color = p.textSec,
                    fontSize = 12.sp
                )
                Text(
                    text = "branch: $branch",
                    color = p.textTri,
                    fontSize = 11.sp
                )
            }
        }

        item {
            FioButton(
                text = "Abrir fila de aprovações Git",
                onClick = onOpenGitGates,
                style = FioButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )
            FioButton(
                text = "+ Nova solicitação técnica",
                onClick = onOpenNewRequest,
                style = FioButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ProjectDetailScreen(
    projectName: String,
    uiState: FioCodexUiState,
    onOpenTaskThread: (String) -> Unit,
    onOpenGitLocal: () -> Unit,
    onOpenGitRemote: () -> Unit,
    onOpenResilience: () -> Unit
) {
    val p = FioTheme.palette
    val items = remember(uiState.appState.items, projectName) {
        uiState.appState.items.filter { !it.isNotice && it.subcategory.equals(projectName, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChipPill("Tarefas (${items.size})", selected = true, onClick = {}) }
                item { FilterChipPill("Alterações locais", selected = false, onClick = onOpenGitLocal) }
                item { FilterChipPill("Envio e implantação", selected = false, onClick = onOpenGitRemote) }
            }
        }

        if (items.isEmpty()) {
            item {
                FioCard {
                    Text(
                        text = "Nenhuma tarefa registrada em $projectName no momento.",
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
                val (stLbl, stCol, stBg) = statusColors(item.status, p)
                DemandCard(
                    categoryLabel = "AÇÃO: ${item.actionName} · ${item.branch ?: "local"}",
                    categoryColor = p.proj,
                    statusLabel = stLbl,
                    statusColor = stCol,
                    statusBg = stBg,
                    title = item.title,
                    excerpt = item.body.take(140),
                    meta = "${item.versionLabel} · ${item.shortDigest}",
                    cta = if (item.status.equals("uncertain", ignoreCase = true)) "Ver estado →" else "Abrir conversa →",
                    onClick = {
                        if (item.status.equals("uncertain", ignoreCase = true)) onOpenResilience()
                        else onOpenTaskThread(item.id)
                    }
                )
            }
        }
    }
}

@Composable
fun TaskThreadScreen(
    item: WorkItem?,
    uiState: FioCodexUiState,
    onSendMessage: (itemId: String, body: String) -> Unit,
    onOpenGitGates: (projectName: String, remoteStage: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val p = FioTheme.palette
    if (item == null) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            FioCard {
                Text("Conversa não encontrada.", color = p.textSec)
                FioButton("Voltar", onClick = onBack, style = FioButtonStyle.SECONDARY)
            }
        }
        return
    }

    val messages = remember(uiState.appState.messages, item.id) {
        uiState.appState.messages.filter { it.itemId == item.id }
    }
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FioCard(backgroundColor = p.subtle) {
                    Text(item.title, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (item.isNotice) "Aviso informativo" else "Branch: ${item.branch ?: "local"} · Ação: ${item.actionName} · ${item.versionLabel} (${item.shortDigest})",
                        color = p.textSec,
                        fontSize = 11.5.sp
                    )
                    Text(item.summaryText, color = p.text, fontSize = 12.5.sp)
                    if (item.isFailure && item.noticeActive) Text("Enviar pede análise. Uma nova tentativa exige autorização separada.", color = p.textSec)
                }
            }

            if (!item.diff.isNullOrBlank()) {
                item {
                    val lines = item.diff.lines()
                    val removed = lines.filter { it.startsWith("-") }.joinToString("\n").ifBlank { null }
                    val added = lines.filter { it.startsWith("+") }.joinToString("\n").ifBlank { null }
                    DiffPreviewBox(
                        header = "DIFF PROPOSTO · ${item.target ?: item.branch ?: "workspace"}",
                        removedText = removed,
                        addedText = added,
                        accentColor = p.proj
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isCodex = msg.author.contains("codex", ignoreCase = true) || msg.author.contains("assistant", ignoreCase = true)
                FioCard(
                    backgroundColor = if (isCodex) p.codexBg else p.surface,
                    borderColor = if (isCodex) p.codexBorder else p.border
                ) {
                    Text(
                        text = "${msg.author.ifBlank { "Sistema" }} · ${msg.createdAt.take(16).replace("T", " ")}",
                        color = if (isCodex) p.proj else p.textSec,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = msg.body,
                        color = p.text,
                        fontSize = 12.5.sp
                    )
                }
            }

            if (item.isGitAction) {
                item {
                    val isRemote = item.action.lowercase() in setOf("push", "pr", "deploy")
                    FioButton(
                        text = "Revisar autorizações desta tarefa",
                        onClick = { onOpenGitGates(item.subcategory, isRemote) },
                        style = FioButtonStyle.SUCCESS,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!item.isNotice || (item.isFailure && item.noticeActive)) Surface(
            color = p.surface,
            border = BorderStroke(1.dp, p.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Responder ao Codex nesta tarefa...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FioButton(
                    text = "Enviar",
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotBlank()) {
                            onSendMessage(item.id, text)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank() && !uiState.isOffline && !uiState.isSubmitting
                )
            }
        }
    }
}

@Composable
fun GitGatesScreen(
    projectName: String?,
    initialRemoteStage: Boolean,
    uiState: FioCodexUiState,
    onApproveWithBiometrics: (WorkItem, Boolean) -> Unit,
    onRevise: (WorkItem, String) -> Unit,
    onReject: (WorkItem, String) -> Unit,
    onOpenThread: (String) -> Unit
) {
    val p = FioTheme.palette
    var remoteStage by remember(initialRemoteStage) { mutableStateOf(initialRemoteStage) }
    var approveTarget by remember { mutableStateOf<WorkItem?>(null) }
    var reviseTarget by remember { mutableStateOf<WorkItem?>(null) }
    var rejectTarget by remember { mutableStateOf<WorkItem?>(null) }

    val localActions = setOf("plan", "edit", "commit")
    val remoteActions = setOf("push", "pr", "deploy")

    val allGitItems = remember(uiState.appState.items, projectName) {
        uiState.appState.items.filter { item ->
            item.isGitAction && (projectName.isNullOrBlank() || item.subcategory.equals(projectName, ignoreCase = true))
        }
    }
    val stageItems = remember(allGitItems, remoteStage) {
        val allowed = if (remoteStage) remoteActions else localActions
        allGitItems.filter { it.action.lowercase() in allowed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChipPill(
                        label = "Alterações locais",
                        selected = !remoteStage,
                        onClick = { remoteStage = false }
                    )
                }
                item {
                    FilterChipPill(
                        label = "Envio e implantação",
                        selected = remoteStage,
                        onClick = { remoteStage = true }
                    )
                }
            }
        }

        item {
            FioCard(backgroundColor = p.subtle) {
                Text(
                    text = if (remoteStage) {
                        "Ações remotas exigem confirmação individual e biometria"
                    } else {
                        "Cada autorização vale apenas para a etapa descrita. Confira o destino e a versão antes de confirmar."
                    },
                    color = p.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (stageItems.isEmpty()) {
            item {
                FioCard {
                    Text(
                        text = "Nenhuma autorização nesta etapa.",
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(stageItems, key = { it.id }) { item ->
                val (stLbl, stCol, stBg) = statusColors(item.status, p)
                val canDecide = uiState.canDecideItem(item)
                FioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.actionName} · ${item.subcategory}",
                            color = p.proj,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(label = stLbl, textColor = stCol, backgroundColor = stBg)
                    }
                    Text(item.title, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(item.body, color = p.textSec, fontSize = 12.sp)
                    Text(item.effect, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    item.target?.takeIf { it.isNotBlank() }?.let { Text("Destino · $it", color = p.textSec) }
                    Text(
                        text = "Branch: ${item.branch ?: "-"} · ${item.versionLabel} · ${item.shortDigest}",
                        color = p.textTri,
                        fontSize = 11.sp
                    )
                    if (!item.diff.isNullOrBlank()) {
                        val lines = item.diff.lines()
                        DiffPreviewBox(
                            header = "DIFF",
                            removedText = lines.filter { it.startsWith("-") }.joinToString("\n").ifBlank { null },
                            addedText = lines.filter { it.startsWith("+") }.joinToString("\n").ifBlank { null },
                            accentColor = p.proj
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FioButton(
                            text = "Autorizar ${item.actionName.lowercase()}",
                            onClick = { approveTarget = item },
                            style = FioButtonStyle.SUCCESS,
                            enabled = canDecide && !uiState.isSubmitting,
                            modifier = Modifier.weight(1f)
                        )
                        FioButton(
                            text = "Ajustar",
                            onClick = { reviseTarget = item },
                            style = FioButtonStyle.SECONDARY,
                            enabled = canDecide && !uiState.isSubmitting,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FioButton(
                            text = "Conversa",
                            onClick = { onOpenThread(item.id) },
                            style = FioButtonStyle.GHOST,
                            modifier = Modifier.weight(1f)
                        )
                        FioButton(
                            text = "Recusar",
                            onClick = { rejectTarget = item },
                            style = FioButtonStyle.GHOST_DANGER,
                            enabled = canDecide && !uiState.isSubmitting,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    approveTarget?.let { target ->
        ApprovalConfirmSheet(
            item = target,
            biometricsEnabled = uiState.biometricsRequired,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { approveTarget = null },
            onConfirm = { publicConsent ->
                approveTarget = null
                onApproveWithBiometrics(target, publicConsent)
            }
        )
    }

    reviseTarget?.let { target ->
        ReviseItemSheet(
            item = target,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { reviseTarget = null },
            onSubmitRevise = { comment ->
                reviseTarget = null
                onRevise(target, comment)
            }
        )
    }

    rejectTarget?.let { target ->
        RejectItemSheet(
            item = target,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { rejectTarget = null },
            onSubmitReject = { reason ->
                rejectTarget = null
                onReject(target, reason)
            }
        )
    }
}
