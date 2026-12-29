package br.com.fiocodex.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.theme.FioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovalConfirmSheet(
    item: WorkItem,
    biometricsEnabled: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (publicConsent: Boolean) -> Unit
) {
    val p = FioTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var consentChecked by remember(item.id, item.version) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (item.isPublishAction) {
                    "Confirmar publicação pública (${item.versionLabel})"
                } else {
                    "Confirmar ação ${item.action.uppercase()} (${item.versionLabel})"
                },
                color = p.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Apenas a versão exata abaixo será autorizada no servidor. Qualquer alteração invalida esta decisão.",
                color = p.textSec,
                fontSize = 12.5.sp
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = p.warnBg,
                border = BorderStroke(1.dp, p.warnBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (item.isPublishAction) "CONFIRMAÇÃO PÚBLICA EXPLÍCITA" else "AUTORIZAÇÃO DE AÇÃO ÚNICA",
                        color = p.warn,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Destino: ${item.target?.ifBlank { null } ?: "${item.category} › ${item.subcategory}"}. " +
                            "O servidor valida versão ${item.version} e digest ${item.shortDigest}.",
                        color = p.text,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = p.subtle,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${item.category} › ${item.subcategory.ifBlank { "Geral" }} · Ação: ${item.action}",
                        color = p.primary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Versão exata: ${item.versionLabel} · Digest ${item.shortDigest}",
                        color = p.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.media.isNotEmpty()) {
                        Text(
                            text = "Mídias anexas revisadas: ${item.media.size}",
                            color = p.textSec,
                            fontSize = 11.5.sp
                        )
                    }
                    Text(
                        text = item.body.take(180) + if (item.body.length > 180) "..." else "",
                        color = p.textSec,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = consentChecked,
                        role = Role.Checkbox,
                        onValueChange = { consentChecked = it }
                    ),
                shape = RoundedCornerShape(12.dp),
                color = if (consentChecked) p.okBg else p.surface,
                border = BorderStroke(1.dp, if (consentChecked) p.okBorder else p.borderStrong)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = consentChecked,
                        onCheckedChange = null
                    )
                    Text(
                        text = if (item.isPublishAction) {
                            "Revisei conteúdo integral, perfil, mídia e visibilidade pública da ${item.versionLabel} (${item.shortDigest})" +
                                if (biometricsEnabled) " e confirmarei com biometria." else "."
                        } else {
                            "Confirmo exclusivamente a ação ${item.action.uppercase()} para ${item.versionLabel} (${item.shortDigest})."
                        },
                        color = p.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            FioButton(
                text = if (isSubmitting) "Enviando autorização..." else "Confirmar ${item.versionLabel}",
                onClick = { onConfirm(item.isPublishAction && consentChecked) },
                style = FioButtonStyle.SUCCESS,
                enabled = consentChecked && !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
            FioButton(
                text = "Voltar para ${item.versionLabel}",
                onClick = onDismiss,
                style = FioButtonStyle.GHOST,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviseItemSheet(
    item: WorkItem,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitRevise: (comment: String) -> Unit
) {
    val p = FioTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var comment by remember(item.id, item.version) { mutableStateOf("") }
    val suggestions = if (item.isGitAction) {
        listOf("Cobrir testes unitários", "Sem quebrar API", "Validar timeout", "Log mais claro")
    } else {
        listOf("Abertura mais direta", "Tom pessoal", "Ajustar CTA", "Reduzir tamanho")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Solicitar alteração (${item.versionLabel} → v${item.version + 1})",
                color = p.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Comentário obrigatório. A ${item.versionLabel} ficará encerrada e a nova versão exigirá outra aprovação.",
                color = p.textSec,
                fontSize = 12.5.sp
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEach { chip ->
                    val isSelected = comment.contains(chip, ignoreCase = true)
                    FilterChipPill(
                        label = chip,
                        selected = isSelected,
                        onClick = {
                            comment = toggleChipInText(comment, chip)
                        }
                    )
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Orientação para o Codex (obrigatório)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            FioButton(
                text = if (isSubmitting) "Enviando..." else "Enviar ajuste para gerar v${item.version + 1}",
                onClick = { onSubmitRevise(comment.trim()) },
                style = FioButtonStyle.PRIMARY,
                enabled = comment.isNotBlank() && !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
            FioButton(
                text = "Cancelar",
                onClick = onDismiss,
                style = FioButtonStyle.GHOST,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RejectItemSheet(
    item: WorkItem,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitReject: (comment: String) -> Unit
) {
    val p = FioTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var reason by remember(item.id, item.version) { mutableStateOf("") }
    val reasons = listOf("Tom fora da marca", "Tema repetido", "Dado impreciso", "Adiar pauta")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Recusar ${item.versionLabel} (${item.shortDigest})",
                color = p.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Nenhuma ação será executada e a recusa ficará registrada no histórico auditável.",
                color = p.textSec,
                fontSize = 12.5.sp
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                reasons.forEach { chip ->
                    val isSelected = reason.contains(chip, ignoreCase = true)
                    FilterChipPill(
                        label = chip,
                        selected = isSelected,
                        onClick = {
                            reason = toggleChipInText(reason, chip)
                        }
                    )
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Motivo da recusa (opcional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            FioButton(
                text = if (isSubmitting) "Recusando..." else "Confirmar recusa da ${item.versionLabel}",
                onClick = { onSubmitReject(reason.trim()) },
                style = FioButtonStyle.DANGER,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
            FioButton(
                text = "Cancelar",
                onClick = onDismiss,
                style = FioButtonStyle.GHOST,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun toggleChipInText(current: String, chip: String): String {
    val parts = current.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    val exists = parts.any { it.equals(chip, ignoreCase = true) }
    return if (exists) {
        parts.filterNot { it.equals(chip, ignoreCase = true) }.joinToString("; ")
    } else {
        (parts + chip).joinToString("; ")
    }
}
