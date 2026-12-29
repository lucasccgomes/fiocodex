package br.com.fiocodex.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.ui.theme.FioPalette
import br.com.fiocodex.app.ui.theme.FioTheme

enum class BottomTab(val label: String, val icon: ImageVector) {
    HOME("Início", Icons.Rounded.Home),
    LINKEDIN("LinkedIn", Icons.Rounded.WorkOutline),
    PROJECTS("Projetos", Icons.Rounded.Folder),
    AIS("IAs", Icons.Rounded.AutoAwesome),
    SERVER("Servidor", Icons.Rounded.Dns)
}

enum class FioButtonStyle {
    PRIMARY,
    SUCCESS,
    DANGER,
    SECONDARY,
    GHOST_DANGER,
    GHOST
}

@Composable
fun FioTopBar(
    title: String,
    crumb: String? = null,
    onBack: (() -> Unit)? = null,
    pillLabel: String? = null,
    pillColor: Color? = null,
    pillBg: Color? = null,
    pillBorder: Color? = null,
    onPillClick: (() -> Unit)? = null
) {
    val p = FioTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.canvas)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBack != null) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onBack),
                    shape = RoundedCornerShape(10.dp),
                    color = p.surface,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar",
                            tint = p.text,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                if (!crumb.isNullOrBlank()) {
                    Text(
                        text = crumb,
                        color = p.textSec,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = title,
                    color = p.text,
                    fontSize = if (crumb.isNullOrBlank()) 19.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
        if (!pillLabel.isNullOrBlank() && pillColor != null && pillBg != null) {
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(
                label = pillLabel,
                textColor = pillColor,
                backgroundColor = pillBg,
                borderColor = pillBorder,
                onClick = onPillClick
            )
        }
    }
}

@Composable
fun FioBottomBar(
    currentTab: BottomTab,
    onSelect: (BottomTab) -> Unit
) {
    val p = FioTheme.palette
    Surface(
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTab.entries.forEach { tab ->
                val active = tab == currentTab
                val lift = animateFloatAsState(if (active) 1f else 0f,
                    spring(dampingRatio = .64f, stiffness = 520f), label = "Aba ativa")
                val tint = animateColorAsState(if (active) p.primarySoft else Color.Transparent,
                    tween(210), label = "Fundo da aba")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tint.value)
                        .selectable(
                            selected = active,
                            onClick = { onSelect(tab) },
                            role = Role.Tab
                        )
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (active) p.primary else p.textSec,
                        modifier = Modifier.size(19.dp).graphicsLayer {
                            translationY = -1.5.dp.toPx() * lift.value
                            scaleX = 1f + .13f * lift.value
                            scaleY = scaleX
                        }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = if (active) p.primary else p.textSec,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    textColor: Color,
    backgroundColor: Color,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .semantics(mergeDescendants = true) {}
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .clip(shape)
            .background(backgroundColor)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier
            )
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(textColor)
        )
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = FioTheme.palette
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(if (selected) p.primarySoft else p.surface)
            .border(1.dp, if (selected) p.primary else p.border, shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) p.primary else p.textSec,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: FioButtonStyle = FioButtonStyle.PRIMARY,
    enabled: Boolean = true
) {
    val p = FioTheme.palette
    val (bg, fg, bd) = when {
        !enabled -> Triple(p.subtle, p.textTri, p.border)
        style == FioButtonStyle.PRIMARY -> Triple(p.primaryBtn, p.white, null)
        style == FioButtonStyle.SUCCESS -> Triple(p.okBtn, p.white, null)
        style == FioButtonStyle.DANGER -> Triple(p.errBtn, p.white, null)
        style == FioButtonStyle.SECONDARY -> Triple(p.surface, p.text, p.borderStrong)
        style == FioButtonStyle.GHOST_DANGER -> Triple(p.errBg, p.err, p.errBorder)
        else -> Triple(p.subtle, p.textSec, null)
    }

    val touches = remember { MutableInteractionSource() }
    val pressed = touches.collectIsPressedAsState()
    val compression = animateFloatAsState(if (pressed.value) .965f else 1f,
        spring(dampingRatio = .76f, stiffness = 950f), label = "Toque")
    Button(
        interactionSource = touches,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp).graphicsLayer {
            scaleX = compression.value
            scaleY = scaleX
        },
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = p.subtle,
            disabledContentColor = p.textTri
        ),
        border = bd?.let { BorderStroke(1.dp, it) },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FioCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = FioTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = backgroundColor ?: p.surface,
        border = BorderStroke(1.dp, borderColor ?: p.border),
        shadowElevation = if (p.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

@Composable
fun DemandCard(
    categoryLabel: String,
    categoryColor: Color,
    title: String,
    excerpt: String? = null,
    meta: String? = null,
    cta: String? = null,
    statusLabel: String? = null,
    statusColor: Color? = null,
    statusBg: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val p = FioTheme.palette
    FioCard(borderColor = borderColor, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = categoryLabel,
                color = categoryColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!statusLabel.isNullOrBlank() && statusColor != null && statusBg != null) {
                Spacer(modifier = Modifier.width(6.dp))
                StatusBadge(label = statusLabel, textColor = statusColor, backgroundColor = statusBg)
            }
        }
        Text(
            text = title,
            color = p.text,
            style = MaterialTheme.typography.titleSmall
        )
        if (!excerpt.isNullOrBlank()) {
            Text(
                text = excerpt,
                color = p.textSec,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!meta.isNullOrBlank() || !cta.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = meta.orEmpty(),
                    color = p.textTri,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!cta.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = cta,
                        color = p.primary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun VersionStrip(
    versionLabel: String,
    hashLabel: String,
    note: String
) {
    val p = FioTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = p.subtle,
        border = BorderStroke(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$versionLabel · Hash $hashLabel",
                color = p.text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = note,
                color = p.textSec,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun DiffPreviewBox(
    header: String,
    removedText: String?,
    addedText: String?,
    accentColor: Color
) {
    val p = FioTheme.palette
    FioCard {
        Text(
            text = header,
            color = accentColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
        if (!removedText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.diffRem)
                    .padding(8.dp)
            ) {
                Text(
                    text = removedText,
                    color = p.err,
                    fontSize = 11.5.sp,
                    textDecoration = TextDecoration.LineThrough,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        if (!addedText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.diffAdd)
                    .padding(8.dp)
            ) {
                Text(
                    text = addedText,
                    color = p.ok,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun ModeAndStatusBanner(
    isDemo: Boolean,
    isOffline: Boolean,
    isPaused: Boolean,
    uncertainCount: Int,
    onOpenResilience: () -> Unit,
    onExitDemo: () -> Unit
) {
    val p = FioTheme.palette
    if (isDemo) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.primarySoft,
            border = BorderStroke(1.dp, p.primary)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MODO DEMONSTRATIVO SEPARADO",
                        color = p.primary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Dados 100% fictícios. Nenhuma chamada real ao servidor.",
                        color = p.textSec,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Parear real →",
                    color = p.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onExitDemo)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (isOffline || uncertainCount > 0 || isPaused) {
        val (bg, bd, col, headline) = when {
            isOffline -> Quad(p.errBg, p.errBorder, p.err, "Sem conexão · Decisões desabilitadas (somente leitura em cache)")
            uncertainCount > 0 -> Quad(p.warnBg, p.warnBorder, p.warn, "$uncertainCount ação(ões) com resultado incerto · Conferir servidor")
            else -> Quad(p.warnBg, p.warnBorder, p.warn, "Automações pausadas no servidor")
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onOpenResilience),
            shape = RoundedCornerShape(10.dp),
            color = bg,
            border = BorderStroke(1.dp, bd)
        ) {
            Text(
                text = headline,
                color = col,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

fun statusColors(status: String, p: FioPalette): Triple<String, Color, Color> {
    return when (status.lowercase()) {
        "pending" -> Triple("Pendente", p.warn, p.warnBg)
        "approved" -> Triple("Aprovado", p.ok, p.okBg)
        "done" -> Triple("Concluído", p.ok, p.okBg)
        "rejected" -> Triple("Recusado", p.err, p.errBg)
        "failed" -> Triple("Falhou", p.err, p.errBg)
        "uncertain" -> Triple("Incerto", p.err, p.errBg)
        "running" -> Triple("Executando", p.primary, p.primarySoft)
        "changes" -> Triple("Em revisão", p.warn, p.warnBg)
        else -> Triple("Solicitação", p.textSec, p.subtle)
    }
}

fun subcategoryAccent(subcategory: String, category: String, p: FioPalette): Triple<Color, Color, Color> {
    return when {
        subcategory.equals("Syncra Web", ignoreCase = true) -> Triple(p.syncra, p.syncraSoft, p.syncraBorder)
        subcategory.equals("Dia a Dia", ignoreCase = true) -> Triple(p.dia, p.diaSoft, p.diaBorder)
        category.equals("LinkedIn", ignoreCase = true) -> Triple(p.linkedin, p.primarySoft, p.primary)
        category.equals("Projetos", ignoreCase = true) -> Triple(p.proj, p.projSoft, p.codexBorder)
        else -> Triple(p.primary, p.primarySoft, p.border)
    }
}
