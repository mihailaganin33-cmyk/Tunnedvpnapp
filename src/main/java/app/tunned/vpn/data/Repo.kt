package app.tunned.vpn.data

import android.content.Context
import android.net.Uri
import app.tunned.vpn.core.GeoFiles
import app.tunned.vpn.core.Ping
import app.tunned.vpn.util.Fmt
import app.tunned.vpn.util.IconSwitcher
import app.tunned.vpn.vpn.VpnController
import app.tunned.vpn.vpn.VpnState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object Repo {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val busy = MutableStateFlow(0)

    private fun job(block: suspend () -> Unit) = scope.launch {
        busy.update { it + 1 }
        try {
            block()
        } catch (t: Throwable) {
            messages.tryEmit("Ошибка: ${t.message ?: t.javaClass.simpleName}")
        } finally {
            busy.update { it - 1 }
        }
    }

    // ---------- разбор того, что вставил пользователь / пришло по deep link ----------
    private sealed interface Parsed {
        class Sub(val url: String) : Parsed
        class Links(val servers: List<Server>) : Parsed
        class Fail(val msg: String) : Parsed
    }

    private val WRAPPER = Regex("^(install-config|import-remote-profile|subscription|subscribe|install|import|add|sub)(?=[/?])/?")
    private val APP_SCHEMES = setOf("happ", "incy", "tunned", "v2raytun", "sing-box", "clash", "hiddify", "karing", "streisand")

    private fun classify(rawIn: String): Parsed {
        val raw = rawIn.trim()
        if (raw.isEmpty()) return Parsed.Fail("Ссылка пустая")
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size > 1 && lines.all { LinkParser.isShareLink(it) }) {
            val list = lines.mapNotNull { LinkParser.parse(it) }
            return if (list.isEmpty()) Parsed.Fail("Не удалось разобрать ссылки") else Parsed.Links(list)
        }
        val scheme = raw.substringBefore("://", "").lowercase()
        return when {
            scheme == "http" || scheme == "https" -> Parsed.Sub(raw)
            LinkParser.isShareLink(raw) ->
                LinkParser.parse(raw)?.let { Parsed.Links(listOf(it)) } ?: Parsed.Fail("Не удалось разобрать ссылку")
            scheme in APP_SCHEMES -> {
                var p = raw.substringAfter("://")
                if (p.startsWith("crypt")) {
                    return Parsed.Fail("Зашифрованные ссылки (happ://crypt…) расшифровать нельзя — возьмите обычную ссылку подписки")
                }
                WRAPPER.find(p)?.let { p = p.substring(it.range.last + 1) }
                if (p.startsWith("?")) {
                    Uri.parse("http://x/$p").getQueryParameter("url")?.let { p = it }
                }
                if (p.startsWith("http%3A", true) || p.startsWith("https%3A", true)) p = Uri.decode(p)
                if (!p.contains("://")) {
                    runCatching { String(LinkParser.b64(p)) }.getOrNull()?.takeIf { it.contains("://") }?.let { p = it }
                }
                if (p == raw) Parsed.Fail("Не похоже на ссылку подписки") else classify(p)
            }
            else -> Parsed.Fail("Не похоже на ссылку подписки")
        }
    }

    // ---------- действия ----------
    fun importText(raw: String) = job {
        when (val c = classify(raw)) {
            is Parsed.Fail -> messages.tryEmit(c.msg)
            is Parsed.Links -> {
                addLocal(c.servers)
                messages.tryEmit("Добавлено: ${c.servers.size} ${Fmt.plural(c.servers.size, "сервер", "сервера", "серверов")}")
            }
            is Parsed.Sub -> {
                val p = load(c.url, Store.state.value.providers.firstOrNull { it.url == c.url })
                upsert(p)
                messages.tryEmit("«${p.title}»: ${p.servers.size} ${Fmt.plural(p.servers.size, "сервер", "сервера", "серверов")}")
            }
        }
    }

    private fun load(url: String, old: Provider?): Provider {
        val f = Subscription.fetch(url, Store.state.value.settings.userAgent)
        val id = old?.id ?: md5(url).take(12)
        val servers = Subscription.withIds(id, f.servers)
        if (servers.isEmpty()) throw IllegalStateException("в подписке нет поддерживаемых серверов")
        return Provider(
            id = id, url = url, title = f.title.ifBlank { old?.title.orEmpty() },
            used = f.used, total = f.total, expire = f.expire, announce = f.announce,
            supportUrl = f.support, webUrl = f.web, updateHours = f.updateHours,
            updatedAt = System.currentTimeMillis(), servers = servers,
        )
    }

    private fun upsert(p: Provider) = Store.update { st ->
        val ps = if (st.providers.any { it.id == p.id }) st.providers.map { if (it.id == p.id) p else it } else st.providers + p
        st.copy(providers = ps, selectedId = keepSelection(st.selectedId, ps))
    }

    private fun keepSelection(sel: String?, ps: List<Provider>): String? =
        sel?.takeIf { id -> ps.any { p -> p.servers.any { it.id == id } } }
            ?: ps.firstOrNull { it.servers.isNotEmpty() }?.servers?.first()?.id

    private fun addLocal(servers: List<Server>) = Store.update { st ->
        val old = st.providers.firstOrNull { it.id == "local" }
        val merged = Subscription.withIds("local", (old?.servers.orEmpty() + servers).distinctBy { it.config })
        val p = Provider(id = "local", url = "", title = "Мои серверы", updatedAt = System.currentTimeMillis(), servers = merged)
        val ps = if (old != null) st.providers.map { if (it.id == "local") p else it } else st.providers + p
        st.copy(providers = ps, selectedId = keepSelection(st.selectedId, ps))
    }

    fun refresh(id: String) = job {
        val p = Store.state.value.providers.firstOrNull { it.id == id && it.url.isNotEmpty() } ?: return@job
        val n = load(p.url, p)
        upsert(n)
        messages.tryEmit("«${n.title}» обновлена")
    }

    fun refreshAll() = job {
        Store.state.value.providers.filter { it.url.isNotEmpty() }.forEach { p ->
            runCatching { upsert(load(p.url, p)) }.onFailure { messages.tryEmit("«${p.title}»: ${it.message}") }
        }
        messages.tryEmit("Подписки обновлены")
    }

    /** При запуске: тихо обновляем подписки, у которых вышел интервал. */
    fun autoRefresh() {
        if (!Store.state.value.settings.autoUpdate) return
        job {
            val now = System.currentTimeMillis()
            Store.state.value.providers.filter { it.url.isNotEmpty() && now - it.updatedAt > it.updateHours * 3_600_000L }
                .forEach { p -> runCatching { upsert(load(p.url, p)) } }
        }
    }

    fun delete(id: String) = Store.update { st ->
        val ps = st.providers.filterNot { it.id == id }
        st.copy(providers = ps, selectedId = keepSelection(st.selectedId, ps))
    }

    fun select(ctx: Context, s: Server) {
        Store.update { it.copy(selectedId = s.id) }
        val v = VpnController.state.value
        if (v is VpnState.On || v is VpnState.Connecting) VpnController.start(ctx) // переподключение на новый сервер
    }

    fun ping(servers: List<Server>) {
        scope.launch { Ping.many(servers) }
    }

    fun check(s: Server) {
        scope.launch {
            val ms = Ping.server(s)
            Store.setPing(s.id, ms)
            messages.tryEmit(if (ms > 0) "${s.title}: $ms мс" else "${s.title}: недоступен")
        }
    }

    fun updateGeo(ctx: Context) = job {
        messages.tryEmit(if (GeoFiles.download(ctx)) "Гео-файлы обновлены" else "Не удалось скачать гео-файлы")
    }

    fun reset(ctx: Context) {
        VpnController.stop(ctx)
        IconSwitcher.set(ctx, "IconShield")
        Store.update { AppState() }
    }
}
