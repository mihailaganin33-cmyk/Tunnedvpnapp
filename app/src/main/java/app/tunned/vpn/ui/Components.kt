package app.tunned.vpn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.Provider
import app.tunned.vpn.data.Server
import app.tunned.vpn.util.Fmt

@Composable
fun TCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(p.card).border(1.dp, p.border, shape),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(), color = LocalPalette.current.sub, fontSize = 13.sp, letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp, top = 24.dp, bottom = 10.dp),
    )
}

@Composable
fun RoundBtn(icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Boolean = false) {
    val p = LocalPalette.current
    val c = MaterialTheme.colorScheme.primary
    Box(
        modifier.size(44.dp).clip(CircleShape).background(if (accent) c.copy(alpha = .22f) else p.chip).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (accent) c else p.sub, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val c = MaterialTheme.colorScheme.primary
    Box(
        Modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) c else p.chip)
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(text, color = if (selected) Color.White else p.text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable
fun Tile(icon: ImageVector, tint: Color) {
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = .14f))
            .border(1.dp, tint.copy(alpha = .35f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp)) }
}

@Composable
private fun tags(s: Server): AnnotatedString {
    val p = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        fun dot() = withStyle(SpanStyle(color = p.sub.copy(alpha = .6f))) { append(" · ") }
        withStyle(SpanStyle(color = if (s.protocol == "hysteria2") Color(0xFF2DD4BF) else accent)) { append(s.label) }
        dot()
        withStyle(SpanStyle(color = p.sub)) { append(s.network) }
        dot()
        withStyle(SpanStyle(color = when (s.security) { "REALITY" -> accent; "TLS" -> Good; else -> p.sub })) { append(s.security) }
        dot()
        withStyle(SpanStyle(color = Color(0xFFE5C14A))) { append(s.source) }
    }
}

@Composable
fun PingBadge(ms: Int?) {
    val p = LocalPalette.current
    when {
        ms == null -> {}
        ms < 0 -> Text("—", color = p.sub, fontFamily = FontFamily.Monospace, fontSize = 17.sp)
        else -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (ms < 100) Good else if (ms < 300) Warn else Bad))
            Spacer(Modifier.width(8.dp))
            Text("${ms}ms", color = p.sub, fontFamily = FontFamily.Monospace, fontSize = 17.sp)
        }
    }
}

@Composable
fun ServerRow(s: Server, selected: Boolean, ping: Int?, onClick: () -> Unit) {
    val p = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp).clip(shape)
            .then(if (selected) Modifier.background(accent.copy(alpha = .08f)).border(1.5.dp, accent.copy(alpha = .65f), shape) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)).background(p.chip), contentAlignment = Alignment.Center) {
            Text(s.flag, fontSize = 26.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tags(s), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        PingBadge(ping)
    }
}

@Composable
fun ProviderCard(
    p: Provider,
    servers: List<Server>?,
    selectedId: String?,
    pings: Map<String, Int>,
    onSelect: (Server) -> Unit,
    onRefresh: () -> Unit,
    onPing: () -> Unit,
    onDelete: () -> Unit,
) {
    val pal = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    val uri = LocalUriHandler.current
    val clip = LocalClipboardManager.current
    var menu by remember { mutableStateOf(false) }
    fun open(url: String) { runCatching { uri.openUri(url) } }

    TCard {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = pal.sub)
            Spacer(Modifier.width(10.dp))
            Text(p.title, color = pal.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (p.url.isNotEmpty()) {
                Text("${p.updateHours}ч", color = pal.sub, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
                Spacer(Modifier.width(8.dp))
                RoundBtn(Icons.Rounded.Refresh, onRefresh)
                Spacer(Modifier.width(8.dp))
            }
            RoundBtn(Icons.Rounded.Speed, onPing)
            Spacer(Modifier.width(8.dp))
            Box {
                RoundBtn(Icons.Rounded.MoreHoriz, { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (p.url.isNotEmpty()) DropdownMenuItem(
                        text = { Text("Скопировать ссылку") },
                        onClick = { clip.setText(AnnotatedString(p.url)); menu = false },
                    )
                    DropdownMenuItem(text = { Text("Удалить") }, onClick = { menu = false; onDelete() })
                }
            }
        }

        if (p.url.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                val left = if (p.expire > 0) {
                    val d = ((p.expire * 1000 - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)
                    "Осталось $d дн."
                } else "Без срока"
                Text(left, color = pal.sub, fontSize = 16.sp)
                Spacer(Modifier.width(12.dp))
                val frac = if (p.total > 0) (p.used.toFloat() / p.total).coerceIn(0f, 1f) else 0f
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(pal.chip)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(accent))
                }
                Spacer(Modifier.width(12.dp))
                Text("${Fmt.gb(p.used)} / ${if (p.total > 0) Fmt.gb(p.total) else "∞"}", color = pal.sub,
                    fontFamily = FontFamily.Monospace, fontSize = 15.sp)
            }
            if (p.announce.isNotBlank()) {
                Text(p.announce, color = pal.sub, fontSize = 18.sp, lineHeight = 26.sp, modifier = Modifier.padding(horizontal = 18.dp))
            }
            if (p.supportUrl.isNotBlank() || p.webUrl.isNotBlank()) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (p.supportUrl.isNotBlank()) LinkChip("Поддержка", Icons.Rounded.SupportAgent) { open(p.supportUrl) }
                    if (p.webUrl.isNotBlank()) LinkChip("Сайт", Icons.Rounded.Language) { open(p.webUrl) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
            Text("${Fmt.date(p.updatedAt)} · ${p.servers.size}", color = pal.sub, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
        }
        if (servers != null) {
            servers.forEach { s -> ServerRow(s, s.id == selectedId, pings[s.id]) { onSelect(s) } }
            Spacer(Modifier.height(10.dp))
        } else Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LinkChip(text: String, icon: ImageVector, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(accent.copy(alpha = .12f)).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}
