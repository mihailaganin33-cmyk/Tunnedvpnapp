package app.tunned.vpn.data

import java.security.MessageDigest

const val APP_VERSION = "1.0.0"
const val DEFAULT_UA = "Happ/3.0.0"

fun md5(s: String): String =
    MessageDigest.getInstance("MD5").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

data class Server(
    val id: String,
    val name: String,
    val protocol: String,        // vless / vmess / trojan / ss / hysteria2
    val network: String,         // TCP / WS / GRPC / HYSTERIA ...
    val security: String,        // REALITY / TLS / NONE
    val endpoints: List<String>, // "host:port" — для пинга
    val config: String,          // полный Xray-конфиг (isFull) или один outbound
    val isFull: Boolean,
    val source: String,          // JSON / LINK
) {
    val title: String get() = Flags.strip(name)
    val flag: String get() = Flags.of(name)
    val label: String get() = if (protocol == "hysteria2") "Hysteria2" else protocol.uppercase()
}

data class Provider(
    val id: String,
    val url: String,             // пусто у локальных серверов
    val title: String,
    val used: Long = 0,
    val total: Long = 0,         // 0 = безлимит
    val expire: Long = 0,        // unix-секунды, 0 = без срока
    val announce: String = "",
    val supportUrl: String = "",
    val webUrl: String = "",
    val updateHours: Int = 12,
    val updatedAt: Long = 0,
    val servers: List<Server> = emptyList(),
)

data class Settings(
    val theme: String = "dark",          // dark / light / system
    val accent: Int = 0,
    val icon: String = "IconShield",
    val userAgent: String = DEFAULT_UA,
    val autoUpdate: Boolean = true,
)

data class AppState(
    val providers: List<Provider> = emptyList(),
    val selectedId: String? = null,
    val settings: Settings = Settings(),
) {
    val servers: List<Server> get() = providers.flatMap { it.servers }
    fun selected(): Server? = servers.firstOrNull { it.id == selectedId } ?: servers.firstOrNull()
}

object Flags {
    private fun regional(cp: Int) = cp in 0x1F1E6..0x1F1FF

    private val words = listOf(
        "россия" to "RU", "russia" to "RU", "германия" to "DE", "germany" to "DE",
        "нидерланд" to "NL", "netherlands" to "NL", "голландия" to "NL",
        "финлянд" to "FI", "finland" to "FI", "швеция" to "SE", "sweden" to "SE",
        "сша" to "US", "usa" to "US", "united states" to "US", "америка" to "US",
        "франция" to "FR", "france" to "FR", "польша" to "PL", "poland" to "PL",
        "турция" to "TR", "turkey" to "TR", "казахстан" to "KZ", "kazakhstan" to "KZ",
        "латвия" to "LV", "latvia" to "LV", "эстония" to "EE", "estonia" to "EE",
        "литва" to "LT", "lithuania" to "LT", "великобритания" to "GB", "англия" to "GB",
        "britain" to "GB", "япония" to "JP", "japan" to "JP", "сингапур" to "SG",
        "singapore" to "SG", "швейцария" to "CH", "switzerland" to "CH",
        "австрия" to "AT", "austria" to "AT", "италия" to "IT", "italy" to "IT",
        "испания" to "ES", "spain" to "ES", "канада" to "CA", "canada" to "CA",
        "армения" to "AM", "armenia" to "AM", "грузия" to "GE", "georgia" to "GE",
        "оаэ" to "AE", "emirates" to "AE", "гонконг" to "HK", "hong kong" to "HK",
        "болгария" to "BG", "bulgaria" to "BG", "румыния" to "RO", "romania" to "RO",
        "чехия" to "CZ", "czech" to "CZ", "сербия" to "RS", "serbia" to "RS",
        "молдова" to "MD", "moldova" to "MD", "израиль" to "IL", "israel" to "IL",
        "индия" to "IN", "india" to "IN", "бразилия" to "BR", "brazil" to "BR",
        "корея" to "KR", "korea" to "KR", "норвегия" to "NO", "norway" to "NO",
        "дания" to "DK", "denmark" to "DK", "ирландия" to "IE", "ireland" to "IE",
    )

    private fun flag(cc: String): String =
        String(Character.toChars(0x1F1E6 + (cc[0] - 'A'))) + String(Character.toChars(0x1F1E6 + (cc[1] - 'A')))

    /** Имя без ведущего эмодзи-флага. */
    fun strip(name: String): String {
        var i = 0
        while (i < name.length) {
            val cp = name.codePointAt(i)
            if (regional(cp) || cp == 0x1F310 || Character.isWhitespace(cp)) i += Character.charCount(cp) else break
        }
        return name.substring(i).ifBlank { name }
    }

    fun of(name: String): String {
        if (name.isEmpty()) return "\uD83C\uDF10"
        val first = name.codePointAt(0)
        val n1 = Character.charCount(first)
        if (regional(first) && n1 < name.length) {
            val second = name.codePointAt(n1)
            if (regional(second)) return String(Character.toChars(first)) + String(Character.toChars(second))
        }
        val n = name.lowercase()
        if ("авто" in n || "auto" in n) return flag("EU")
        words.firstOrNull { n.contains(it.first) }?.let { return flag(it.second) }
        return "\uD83C\uDF10"
    }
}
