package app.tunned.vpn.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.APP_VERSION
import app.tunned.vpn.data.AppState
import app.tunned.vpn.data.DEFAULT_UA
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Store
import app.tunned.vpn.util.IconSwitcher

private val THEMES = listOf("dark" to "Тёмная", "light" to "Светлая", "system" to "Как в системе")

@Composable
fun SettingsScreen(st: AppState) {
    val p = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    val ctx = LocalContext.current
    val s = st.settings
    var dialog by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 120.dp),
    ) {
        Text("Настройки", color = p.text, fontSize = 36.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 18.dp))

        SectionLabel("Оформление")
        TCard {
            Row(
                Modifier.fillMaxWidth().clickable { dialog = "theme" }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.Palette, Color(0xFF60A5FA))
                Spacer(Modifier.width(16.dp))
                Text("Тема", color = p.text, fontSize = 21.sp, modifier = Modifier.weight(1f))
                Text(THEMES.first { it.first == s.theme }.second, color = p.sub, fontSize = 18.sp)
                Icon(Icons.Rounded.ChevronRight, null, tint = p.sub)
            }
        }
        Spacer(Modifier.padding(top = 12.dp))
        TCard {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tile(Icons.Rounded.Brush, accent)
                    Spacer(Modifier.width(16.dp))
                    Text("Акцентный цвет", color = p.text, fontSize = 21.sp)
                }
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Accents.forEachIndexed { i, (c, _) ->
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background(c)
                                .then(if (i == s.accent) Modifier.border(3.dp, p.text, CircleShape) else Modifier)
                                .clickable { Store.updateSettings { it.copy(accent = i) } },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.padding(top = 12.dp))
        TCard {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tile(Icons.Rounded.Apps, Color(0xFFFBBF24))
                    Spacer(Modifier.width(16.dp))
                    Text("Иконка приложения", color = p.text, fontSize = 21.sp)
                }
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconSwitcher.options.forEach { (alias, res) ->
                        Box(
                            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF0A0A0C))
                                .border(if (alias == s.icon) 3.dp else 1.dp, if (alias == s.icon) accent else p.border, RoundedCornerShape(20.dp))
                                .clickable {
                                    IconSwitcher.set(ctx, alias)
                                    Store.updateSettings { it.copy(icon = alias) }
                                },
                            contentAlignment = Alignment.Center,
                        ) { Image(painterResource(res), null, Modifier.requiredSize(92.dp)) }
                    }
                }
                Text(
                    "Лаунчер может обновить иконку не сразу.", color = p.sub, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }

        SectionLabel("Подписки")
        TCard {
            Row(
                Modifier.fillMaxWidth().clickable { dialog = "ua" }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.Public, Color(0xFF34D399))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("User-Agent", color = p.text, fontSize = 21.sp)
                    Text(s.userAgent, color = p.sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = p.sub)
            }
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Tile(Icons.Rounded.Sync, Color(0xFFA78BFA))
                Spacer(Modifier.width(16.dp))
                Text("Автообновление при запуске", color = p.text, fontSize = 21.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = s.autoUpdate, onCheckedChange = { v -> Store.updateSettings { it.copy(autoUpdate = v) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = accent),
                )
            }
            Row(
                Modifier.fillMaxWidth().clickable { Repo.updateGeo(ctx) }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.Download, Color(0xFFFB923C))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Гео-файлы", color = p.text, fontSize = 21.sp)
                    Text("geoip / geosite для правил маршрутизации", color = p.sub, fontSize = 15.sp)
                }
                Text("Обновить", color = accent, fontSize = 17.sp)
            }
        }

        SectionLabel("Приложение")
        TCard {
            Row(
                Modifier.fillMaxWidth().clickable { dialog = "about" }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.Info, Color(0xFFA78BFA))
                Spacer(Modifier.width(16.dp))
                Text("О приложении", color = p.text, fontSize = 21.sp, modifier = Modifier.weight(1f))
                Text("v$APP_VERSION", color = p.sub, fontSize = 18.sp)
                Icon(Icons.Rounded.ChevronRight, null, tint = p.sub)
            }
            Row(
                Modifier.fillMaxWidth().clickable { dialog = "schemes" }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.Link, Color(0xFF34D399))
                Spacer(Modifier.width(16.dp))
                Text("Схемы URL-адресов", color = p.text, fontSize = 21.sp, modifier = Modifier.weight(1f))
                Text("happ://", color = p.sub, fontSize = 18.sp)
                Icon(Icons.Rounded.ChevronRight, null, tint = p.sub)
            }
        }
        Spacer(Modifier.padding(top = 12.dp))
        TCard {
            Row(
                Modifier.fillMaxWidth().clickable { dialog = "reset" }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.DeleteForever, Bad)
                Spacer(Modifier.width(16.dp))
                Text("Сбросить настройки", color = Bad, fontSize = 21.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    when (dialog) {
        "theme" -> TDialog("Тема", onDismiss = { dialog = "" }) {
            THEMES.forEach { (k, label) ->
                Text(
                    label, color = if (k == s.theme) accent else p.text, fontSize = 20.sp,
                    fontWeight = if (k == s.theme) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { Store.updateSettings { it.copy(theme = k) }; dialog = "" }.padding(vertical = 12.dp),
                )
            }
        }
        "ua" -> {
            var text by remember { mutableStateOf(s.userAgent) }
            TDialog(
                "User-Agent", onDismiss = { dialog = "" }, confirm = "Сохранить",
                onConfirm = { Store.updateSettings { it.copy(userAgent = text.trim().ifBlank { DEFAULT_UA }) }; dialog = "" },
            ) {
                Text(
                    "Панель решает по этому значению, в каком формате отдать подписку. Если вместо JSON приходят обычные ссылки — попробуйте INCY/4.0.3.",
                    color = p.sub, fontSize = 15.sp, modifier = Modifier.padding(bottom = 12.dp),
                )
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }
        "about" -> TDialog("Tunned $APP_VERSION", onDismiss = { dialog = "" }) {
            Text(
                "Клиент для подписок Happ / INCY.\nПротоколы: VLESS (Reality), VMess, Trojan, Shadowsocks, Hysteria2.\nЯдро: Xray-core.",
                color = p.sub, fontSize = 16.sp, lineHeight = 22.sp,
            )
        }
        "schemes" -> TDialog("Схемы URL-адресов", onDismiss = { dialog = "" }) {
            Text(
                "happ://add/<ссылка>\nincy://…\ntunned://…\nv2raytun://…\nsing-box://import-remote-profile?url=…\nvless:// vmess:// trojan:// ss:// hysteria2://",
                color = p.sub, fontSize = 16.sp, lineHeight = 24.sp,
            )
        }
        "reset" -> TDialog(
            "Сбросить всё?", onDismiss = { dialog = "" }, confirm = "Сбросить",
            onConfirm = { Repo.reset(ctx); dialog = "" },
        ) { Text("Подписки, серверы и настройки будут удалены.", color = p.sub, fontSize = 16.sp) }
    }
}

@Composable
private fun TDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: String? = null,
    onConfirm: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = { Text(title, color = p.text, fontWeight = FontWeight.Bold) },
        text = { Column { content() } },
        confirmButton = { if (confirm != null) TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (confirm != null) "Отмена" else "Закрыть") } },
    )
}
