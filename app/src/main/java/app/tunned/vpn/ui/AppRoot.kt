package app.tunned.vpn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Store
import app.tunned.vpn.vpn.VpnController

@Composable
fun AppRoot(onToggleVpn: () -> Unit) {
    val st by Store.state.collectAsState()
    val pings by Store.pings.collectAsState()
    val vpn by VpnController.state.collectAsState()
    val busy by Repo.busy.collectAsState()
    val p = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { Repo.messages.collect { snack.showSnackbar(it) } }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        when (tab) {
            0 -> HomeScreen(st, vpn, pings, onToggleVpn, onAdd = { showAdd = true }, onServers = { tab = 1 })
            1 -> ServersScreen(st, pings, onAdd = { showAdd = true })
            else -> SettingsScreen(st)
        }
        if (busy > 0) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth().statusBarsPadding().align(Alignment.TopCenter),
                color = accent, trackColor = Color.Transparent,
            )
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp, start = 12.dp, end = 12.dp))
        BottomBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
        if (showAdd) AddDialog(onDismiss = { showAdd = false })
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(34.dp)
    val items = listOf<Pair<ImageVector, String>>(
        Icons.Rounded.Home to "Главная", Icons.Rounded.Dns to "Серверы", Icons.Rounded.Settings to "Настройки",
    )
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth()
            .clip(shape).background(p.card).border(1.dp, p.border, shape).padding(6.dp),
    ) {
        items.forEachIndexed { i, (icon, label) ->
            val on = i == selected
            val itemShape = RoundedCornerShape(28.dp)
            Column(
                Modifier.weight(1f).clip(itemShape)
                    .then(if (on) Modifier.background(accent.copy(alpha = .16f)).border(1.dp, accent.copy(alpha = .5f), itemShape) else Modifier)
                    .clickable { onSelect(i) }.padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, null, tint = if (on) accent else p.sub, modifier = Modifier.size(28.dp))
                Text(label, color = if (on) accent else p.sub, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AddDialog(onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val clip = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = { Text("Добавить подписку", color = p.text, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Ссылка подписки, happ://, incy:// или vless:// / hysteria2://", color = p.sub, fontSize = 15.sp)
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, minLines = 3, maxLines = 6,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                Row(
                    Modifier.padding(top = 10.dp).clip(RoundedCornerShape(12.dp))
                        .clickable { clip.getText()?.text?.let { text = it } }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ContentPaste, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("  Вставить из буфера", color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) Repo.importText(text); onDismiss() }) { Text("Добавить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
