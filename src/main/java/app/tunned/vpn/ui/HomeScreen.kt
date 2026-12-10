package app.tunned.vpn.ui

import android.net.TrafficStats
import android.os.Process
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.R
import app.tunned.vpn.data.APP_VERSION
import app.tunned.vpn.data.AppState
import app.tunned.vpn.data.Repo
import app.tunned.vpn.util.Fmt
import app.tunned.vpn.vpn.VpnState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    st: AppState,
    vpn: VpnState,
    pings: Map<String, Int>,
    onToggle: () -> Unit,
    onAdd: () -> Unit,
    onServers: () -> Unit,
) {
    val p = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    val clip = LocalClipboardManager.current
    val sel = st.selected()
    val provider = st.providers.firstOrNull { pr -> pr.servers.any { it.id == sel?.id } } ?: st.providers.firstOrNull()

    var up by remember { mutableLongStateOf(0L) }
    var down by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(vpn) {
        val v = vpn
        if (v is VpnState.On) {
            val uid = Process.myUid()
            var lastTx = TrafficStats.getUidTxBytes(uid)
            var lastRx = TrafficStats.getUidRxBytes(uid)
            while (true) {
                elapsed = System.currentTimeMillis() - v.since
                delay(1000)
                val tx = TrafficStats.getUidTxBytes(uid)
                val rx = TrafficStats.getUidRxBytes(uid)
                up = (tx - lastTx).coerceAtLeast(0)
                down = (rx - lastRx).coerceAtLeast(0)
                lastTx = tx
                lastRx = rx
            }
        } else {
            up = 0; down = 0; elapsed = 0
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 120.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("TUNNED", color = accent, fontSize = 34.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(12.dp))
            Text("v$APP_VERSION", color = p.sub, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            RoundBtn(Icons.Rounded.Add, onAdd)
        }

        Row(Modifier.fillMaxWidth().padding(top = 26.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Stat(Icons.Rounded.ArrowUpward, Fmt.speed(up), accent)
            Stat(Icons.Rounded.Schedule, Fmt.time(elapsed), p.sub)
            Stat(Icons.Rounded.ArrowDownward, Fmt.speed(down), Color(0xFFA78BFA))
        }

        Box(Modifier.fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
            ConnectButton(vpn, onClick = { if (sel != null) onToggle() else onAdd() })
        }

        val statusText = when (vpn) {
            is VpnState.On -> "Подключено"
            is VpnState.Connecting -> "Подключение…"
            is VpnState.Failed -> vpn.msg
            is VpnState.Off -> if (sel == null) "Добавьте подписку, чтобы начать" else "Нажмите, чтобы подключиться"
        }
        Text(
            statusText, color = when (vpn) { is VpnState.On -> Good; is VpnState.Failed -> Bad; else -> p.sub },
            fontSize = 16.sp, textAlign = TextAlign.Center, maxLines = 4,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, start = 12.dp, end = 12.dp),
        )
        if (sel != null) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(sel.flag, fontSize = 30.sp)
                Spacer(Modifier.width(10.dp))
                Text(sel.title, color = accent, fontSize = 30.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                "Проверить", color = accent, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 26.dp).clickable { Repo.check(sel) }.padding(vertical = 8.dp, horizontal = 6.dp),
            )
        }

        if (provider == null) {
            SectionLabel("Подписки")
            TCard {
                Column(Modifier.padding(20.dp)) {
                    Text("Пока пусто", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Вставьте ссылку подписки из панели — Happ, INCY и обычные ссылки vless:// / hysteria2:// подходят.",
                        color = p.sub, fontSize = 17.sp, lineHeight = 24.sp, modifier = Modifier.padding(top = 8.dp),
                    )
                    Row(
                        Modifier.padding(top = 18.dp).clip(RoundedCornerShape(16.dp)).background(accent)
                            .clickable { clip.getText()?.text?.let { Repo.importText(it) } ?: onAdd() }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Вставить из буфера", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "Ввести вручную", color = accent, fontSize = 17.sp,
                        modifier = Modifier.padding(top = 10.dp).clickable(onClick = onAdd).padding(vertical = 8.dp),
                    )
                }
            }
        } else {
            SectionLabel("Текущий провайдер")
            ProviderCard(
                p = provider, servers = null, selectedId = sel?.id, pings = pings, onSelect = {},
                onRefresh = { Repo.refresh(provider.id) },
                onPing = { Repo.ping(provider.servers) },
                onDelete = { Repo.delete(provider.id) },
            )
            Spacer(Modifier.height(14.dp))
            TCard(Modifier.clickable(onClick = onServers)) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tile(Icons.Rounded.Dns, accent)
                    Spacer(Modifier.width(14.dp))
                    Text("Выбрать сервер", color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, null, tint = p.sub)
                }
            }
        }
    }
}

@Composable
private fun Stat(icon: ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = LocalPalette.current.text, fontFamily = FontFamily.Monospace, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ConnectButton(state: VpnState, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val disk = LocalPalette.current.card
    val inf = rememberInfiniteTransition(label = "connect")
    val pulse by inf.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "spin")
    val on = state is VpnState.On
    val busy = state is VpnState.Connecting

    Box(Modifier.size(260.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            if (on) {
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .38f * pulse), Color.Transparent), center = center, radius = r), radius = r)
            }
            val ring = r * 0.88f
            drawCircle(accent.copy(alpha = if (on) .95f else .38f), radius = ring, style = Stroke(width = 3.dp.toPx()))
            drawCircle(disk, radius = r * 0.76f)
            if (busy) {
                drawArc(
                    accent, startAngle = spin, sweepAngle = 110f, useCenter = false,
                    topLeft = Offset(center.x - ring, center.y - ring), size = Size(ring * 2, ring * 2),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Icon(
            painterResource(if (on) R.drawable.ic_shield_on else R.drawable.ic_shield_off), null,
            tint = accent, modifier = Modifier.size(92.dp),
        )
    }
}
