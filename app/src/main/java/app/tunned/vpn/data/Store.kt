package app.tunned.vpn.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

object Store {
    lateinit var ctx: Context
        private set
    private lateinit var file: File

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _pings = MutableStateFlow<Map<String, Int>>(emptyMap())
    val pings: StateFlow<Map<String, Int>> = _pings.asStateFlow()

    fun init(c: Context) {
        ctx = c.applicationContext
        file = File(ctx.filesDir, "state.json")
        runCatching { if (file.exists()) _state.value = decode(JSONObject(file.readText())) }
    }

    @Synchronized
    fun update(f: (AppState) -> AppState) {
        _state.value = f(_state.value)
        runCatching {
            val tmp = File(file.path + ".tmp")
            tmp.writeText(encode(_state.value).toString())
            tmp.renameTo(file)
        }
    }

    fun updateSettings(f: (Settings) -> Settings) = update { it.copy(settings = f(it.settings)) }

    fun setPing(id: String, ms: Int) = _pings.update { it + (id to ms) }

    /** Стабильный идентификатор устройства (для x-hwid и ключа XUDP). */
    fun hwid(): String {
        val sp = ctx.getSharedPreferences("tunned", Context.MODE_PRIVATE)
        return sp.getString("hwid", null) ?: UUID.randomUUID().toString().replace("-", "").take(16).also {
            sp.edit().putString("hwid", it).apply()
        }
    }

    // ---------- JSON ----------
    private fun encode(s: AppState): JSONObject = JSONObject().apply {
        put("selected", s.selectedId ?: "")
        put("settings", JSONObject().apply {
            put("theme", s.settings.theme); put("accent", s.settings.accent); put("icon", s.settings.icon)
            put("ua", s.settings.userAgent); put("auto", s.settings.autoUpdate)
        })
        put("providers", JSONArray().also { pa ->
            s.providers.forEach { p ->
                pa.put(JSONObject().apply {
                    put("id", p.id); put("url", p.url); put("title", p.title)
                    put("used", p.used); put("total", p.total); put("expire", p.expire)
                    put("announce", p.announce); put("support", p.supportUrl); put("web", p.webUrl)
                    put("hours", p.updateHours); put("updated", p.updatedAt)
                    put("servers", JSONArray().also { sa ->
                        p.servers.forEach { v ->
                            sa.put(JSONObject().apply {
                                put("id", v.id); put("name", v.name); put("proto", v.protocol)
                                put("net", v.network); put("sec", v.security)
                                put("eps", JSONArray(v.endpoints)); put("config", v.config)
                                put("full", v.isFull); put("src", v.source)
                            })
                        }
                    })
                })
            }
        })
    }

    private fun decode(j: JSONObject): AppState {
        val st = j.optJSONObject("settings") ?: JSONObject()
        val settings = Settings(
            theme = st.optString("theme", "dark"),
            accent = st.optInt("accent", 0),
            icon = st.optString("icon", "IconShield"),
            userAgent = st.optString("ua", DEFAULT_UA),
            autoUpdate = st.optBoolean("auto", true),
        )
        val pa = j.optJSONArray("providers") ?: JSONArray()
        val providers = (0 until pa.length()).map { i ->
            val p = pa.getJSONObject(i)
            val sa = p.optJSONArray("servers") ?: JSONArray()
            Provider(
                id = p.getString("id"), url = p.optString("url"), title = p.optString("title"),
                used = p.optLong("used"), total = p.optLong("total"), expire = p.optLong("expire"),
                announce = p.optString("announce"), supportUrl = p.optString("support"), webUrl = p.optString("web"),
                updateHours = p.optInt("hours", 12), updatedAt = p.optLong("updated"),
                servers = (0 until sa.length()).map { k ->
                    val v = sa.getJSONObject(k)
                    val ea = v.optJSONArray("eps") ?: JSONArray()
                    Server(
                        id = v.getString("id"), name = v.optString("name"), protocol = v.optString("proto"),
                        network = v.optString("net"), security = v.optString("sec"),
                        endpoints = (0 until ea.length()).map { ea.getString(it) },
                        config = v.optString("config"), isFull = v.optBoolean("full"), source = v.optString("src"),
                    )
                },
            )
        }
        return AppState(providers, j.optString("selected").ifBlank { null }, settings)
    }
}
