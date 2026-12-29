package br.com.fiocodex.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.theme.FioTheme
import coil.compose.SubcomposeAsyncImage
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import br.com.fiocodex.app.data.loadPrivateImage

@Composable
fun PostPreviewCard(
    item: WorkItem,
    onLoaded: (String) -> Unit = {},
    locked: Boolean = false
) {
    val p = FioTheme.palette
    val (accent, accentSoft, accentBorder) = subcategoryAccent(item.subcategory, item.category, p)

    FioCard(borderColor = if (locked) p.okBorder else p.border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(p.linkedinAv),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.subcategory.take(2).uppercase().ifBlank { "FC" },
                    color = p.white,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.target?.ifBlank { null } ?: "Perfil Pessoal · LinkedIn",
                    color = p.text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${item.category} › ${item.subcategory.ifBlank { "Geral" }}" +
                        if (item.isPublishAction) " · Visibilidade: Público" else " · Revisão privada",
                    color = p.textSec,
                    fontSize = 11.sp
                )
            }
            if (locked) {
                StatusBadge(label = "Congelado", textColor = p.ok, backgroundColor = p.okBg)
            }
        }

        if (item.title.isNotBlank()) {
            Text(
                text = item.title,
                color = p.text,
                style = MaterialTheme.typography.titleSmall
            )
        }

        Text(
            text = item.body,
            color = p.text,
            style = MaterialTheme.typography.bodyMedium
        )

        if (item.media.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item.media.forEachIndexed { idx, mediaUrl ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = accentSoft,
                        border = BorderStroke(1.dp, accentBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${item.subcategory.uppercase().ifBlank { "MÍDIA" }} · ANEXO ${idx + 1}/${item.media.size}",
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val context = LocalContext.current.applicationContext
                            val model: Any? = when {
                                mediaUrl.startsWith("fio:sha256:") -> key(mediaUrl) {
                                    produceState<Any?>(null) {
                                        value = try {
                                            loadPrivateImage(context, mediaUrl)
                                        } catch (_: Exception) {
                                            null
                                        }
                                    }.value
                                }
                                mediaUrl.startsWith("https://demo.codex.local.example/media/") ->
                                    br.com.fiocodex.app.R.drawable.ic_launcher
                                else -> mediaUrl
                            }
                            SubcomposeAsyncImage(
                                model = model,
                                onSuccess = { if (model is ByteArray) onLoaded(mediaUrl) },
                                contentDescription = "Mídia anexa ${idx + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 90.dp, max = 210.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                error = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(p.surface)
                                            .padding(12.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Prévia indisponível · ${item.versionLabel}",
                                                color = p.text,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (mediaUrl.startsWith("fio:")) "Confira a conexão e reabra a prévia." else mediaUrl,
                                                color = p.textSec,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (item.isPublishAction) "Gostei · Comentar · Compartilhar" else "Aprovação única",
                color = p.textTri,
                fontSize = 11.sp
            )
            Text(
                text = "${item.versionLabel} · ${item.shortDigest}",
                color = p.textSec,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
