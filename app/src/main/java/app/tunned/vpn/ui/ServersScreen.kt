package app.tunned.vpn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.AppState
import app.tunned.vpn.data.Repo
import app.tunned.vpn.util.Fmt

@Composable
fun ServersScreen(st: AppState, pings: Map<String, Int>, onAdd: () -> Unit) {
    val p = LocalPalette.current
    val accent = MaterialTheme.colorScheme.primary
    val ctx = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("") }   // "" = все
    val labels = st.servers.map { it.label }.distinct()
    val activeFilter = filter.takeIf { it in labels }.orEmpty()
    val sel = st.selected()

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 120.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Серверы", color = p.text, fontSize = 36.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            RoundBtn(Icons.Rounded.Refresh, { Repo.refreshAll() })
            Spacer(Modifier.width(10.dp))
            RoundBtn(Icons.Rounded.Speed, { Repo.ping(st.servers) })
            Spacer(Modifier.width(10.dp))
            RoundBtn(Icons.Rounded.Add, onAdd, accent = true)
        }
        val n = st.servers.size
        val m = st.providers.size
        Text(
            "$n ${Fmt.plural(n, "сервер", "сервера", "серверов")} · $m ${Fmt.plural(m, "провайдер", "провайдера", "провайдеров")}",
            color = p.sub, fontSize = 18.sp, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
        )

        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
            placeholder = { Text("Поиск серверов…", color = p.sub, fontSize = 20.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = p.sub) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent, unfocusedBorderColor = p.border,
                focusedContainerColor = p.card, unfocusedContainerColor = p.card,
                focusedTextColor = p.text, unfocusedTextColor = p.text, cursorColor = accent,
            ),
        )

        if (labels.size > 1) {
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Все", activeFilter.isEmpty()) { filter = "" }
                labels.forEach { l -> Pill(l, activeFilter == l) { filter = l } }
            }
        }
        Spacer(Modifier.height(16.dp))

        if (st.providers.isEmpty()) {
            TCard {
                Column(Modifier.padding(20.dp)) {
                    Text("Нет серверов", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text("Нажмите «+» и вставьте ссылку подписки.", color = p.sub, fontSize = 17.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        st.providers.forEach { pr ->
            val list = pr.servers.filter { s ->
                (activeFilter.isEmpty() || s.label == activeFilter) &&
                    (query.isBlank() || s.title.contains(query, ignoreCase = true))
            }
            if (list.isNotEmpty() || (query.isBlank() && activeFilter.isEmpty())) {
                ProviderCard(
                    p = pr, servers = list, selectedId = sel?.id, pings = pings,
                    onSelect = { Repo.select(ctx, it) },
                    onRefresh = { Repo.refresh(pr.id) },
                    onPing = { Repo.ping(pr.servers) },
                    onDelete = { Repo.delete(pr.id) },
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
