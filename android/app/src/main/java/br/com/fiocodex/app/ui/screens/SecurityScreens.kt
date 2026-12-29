package br.com.fiocodex.app.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.PairingQrPayload
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.QrScannerDialog
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun PairingScreen(
    uiState: FioCodexUiState,
    parseQr: (String) -> PairingQrPayload?,
    extractHost: (String) -> String?,
    onPair: (url: String, code: String, deviceName: String) -> Unit,
    onEnterDemoMode: () -> Unit,
    onOpenDevices: () -> Unit
) {
    val p = FioTheme.palette
    var serverUrl by remember(uiState.lastServerUrl) { mutableStateOf(uiState.lastServerUrl) }
    var pairingCode by remember { mutableStateOf("") }
    var deviceName by remember { mutableStateOf(Build.MODEL?.ifBlank { "Android" } ?: "Android") }
    var qrRawInput by remember { mutableStateOf("") }
    var domainConfirmed by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var qrParseError by remember { mutableStateOf<String?>(null) }

    val extractedHost = remember(serverUrl) { extractHost(serverUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FioCard {
                Text(
                    text = "Pareamento seguro via QR ou código único",
                    color = p.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Escaneie o QR gerado no terminal do servidor pessoal (JSON {\"url\":\"https://...\",\"code\":\"...\"}). O token é protegido pelo Android Keystore.",
                    color = p.textSec,
                    fontSize = 12.sp
                )
                FioButton(
                    text = "Escanear QR com a câmera",
                    onClick = { showQrScanner = true },
                    style = FioButtonStyle.PRIMARY,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = qrRawInput,
                    onValueChange = {
                        qrRawInput = it
                        val parsed = parseQr(it)
                        if (parsed != null) {
                            serverUrl = parsed.url
                            pairingCode = parsed.code
                            domainConfirmed = false
                            qrParseError = null
                        } else if (it.trim().startsWith("{") && it.trim().endsWith("}")) {
                            qrParseError = "JSON de QR inválido. Esperado {\"url\":\"https://...\",\"code\":\"...\"}."
                        } else {
                            qrParseError = null
                        }
                    },
                    label = { Text("Ou cole o JSON do QR aqui") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (qrParseError != null) {
                    Text(qrParseError.orEmpty(), color = p.err, fontSize = 11.5.sp)
                }
            }
        }

        item {
            FioCard {
                Text(
                    text = "Dados da conexão HTTPS",
                    color = p.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = {
                        serverUrl = it
                        domainConfirmed = false
                    },
                    label = { Text("URL HTTPS do servidor (sem barra final)") },
                    placeholder = { Text("https://codex.local.example") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pairingCode,
                    onValueChange = { pairingCode = it },
                    label = { Text("Código descartável de pareamento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deviceName,
                    onValueChange = { deviceName = it },
                    label = { Text("Nome deste aparelho") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!extractedHost.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = domainConfirmed,
                                role = Role.Checkbox,
                                onValueChange = { domainConfirmed = it }
                            ),
                        shape = RoundedCornerShape(14.dp),
                        color = if (domainConfirmed) p.okBg else p.warnBg,
                        border = BorderStroke(1.dp, if (domainConfirmed) p.okBorder else p.warnBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = domainConfirmed,
                                onCheckedChange = null
                            )
                            Text(
                                text = "Confirmo que o domínio \"$extractedHost\" é meu servidor pessoal confiável.",
                                color = p.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                FioButton(
                    text = if (uiState.isSubmitting) "Pareando com o servidor..." else "Concluir pareamento com biometria",
                    onClick = { onPair(serverUrl, pairingCode, deviceName) },
                    style = FioButtonStyle.SUCCESS,
                    enabled = !extractedHost.isNullOrBlank() &&
                        domainConfirmed &&
                        pairingCode.isNotBlank() &&
                        !uiState.isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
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
                            text = "Modo Demonstrativo Separado",
                            color = p.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Explore todas as telas e fluxos com dados 100% fictícios, sem conectar a nenhum servidor real.",
                            color = p.textSec,
                            fontSize = 12.sp
                        )
                    }
                    StatusBadge(label = "Offline", textColor = p.primary, backgroundColor = p.primarySoft)
                }
                FioButton(
                    text = "Abrir modo demonstrativo",
                    onClick = onEnterDemoMode,
                    style = FioButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.isPaired) {
                    FioButton(
                        text = "Gerenciar e revogar dispositivos",
                        onClick = onOpenDevices,
                        style = FioButtonStyle.GHOST,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onDismiss = { showQrScanner = false },
            onQrScanned = { raw ->
                showQrScanner = false
                val parsed = parseQr(raw)
                if (parsed != null) {
                    qrRawInput = raw
                    serverUrl = parsed.url
                    pairingCode = parsed.code
                    domainConfirmed = false
                    qrParseError = null
                } else {
                    qrParseError = "QR inválido. Esperado JSON com campos \"url\" e \"code\"."
                }
            }
        )
    }
}

@Composable
fun DevicesScreen(
    uiState: FioCodexUiState,
    onRevokeDeviceWithBiometrics: (deviceId: String, deviceName: String) -> Unit,
    onOpenPairing: () -> Unit
) {
    val p = FioTheme.palette
    val devices = uiState.appState.devices

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Revogar um dispositivo invalida imediatamente o token no servidor e encerra a sessão.",
                color = p.textSec,
                fontSize = 12.5.sp
            )
        }

        if (devices.isEmpty()) {
            item {
                FioCard {
                    Text(
                        text = "Nenhum dispositivo listado no estado atual.",
                        color = p.textSec,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            items(devices, key = { it.id }) { dev ->
                FioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (dev.current) "ESTE DISPOSITIVO" else "DISPOSITIVO PAREADO",
                            color = if (dev.current) p.ok else p.warn,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        StatusBadge(
                            label = if (dev.current) "Atual" else "Ativo",
                            textColor = if (dev.current) p.ok else p.primary,
                            backgroundColor = if (dev.current) p.okBg else p.primarySoft
                        )
                    }
                    Text(dev.name, color = p.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "ID: ${dev.id} · Expira em: ${dev.expiresAt.ifBlank { "Não informado" }}",
                        color = p.textSec,
                        fontSize = 11.5.sp
                    )
                    FioButton(
                        text = if (dev.current) "Revogar este dispositivo" else "Revogar acesso deste dispositivo",
                        onClick = { onRevokeDeviceWithBiometrics(dev.id, dev.name) },
                        style = FioButtonStyle.DANGER,
                        enabled = !uiState.isOffline && !uiState.isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            FioButton(
                text = "Parear novo dispositivo via QR",
                onClick = onOpenPairing,
                style = FioButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
