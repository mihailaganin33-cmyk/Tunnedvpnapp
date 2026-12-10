package app.tunned.vpn.core

import app.tunned.vpn.data.Server
import org.json.JSONArray
import org.json.JSONObject

/** Собирает конфиг для Xray: TUN-inbound + outbound сервера. Конфиги панели (JSON) берутся как есть, меняются только inbounds и log. */
object ConfigBuilder {
    fun build(s: Server): String {
        val tun = JSONObject().put("tag", "tun-in").put("protocol", "tun")
            .put("settings", JSONObject().put("name", "xray0").put("MTU", 1500).put("userLevel", 0))
            .put("sniffing", JSONObject().put("enabled", true)
                .put("destOverride", JSONArray(listOf("http", "tls", "quic"))).put("routeOnly", true))

        val root = if (s.isFull) {
            JSONObject(s.config)
        } else {
            val lan = listOf("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "127.0.0.0/8", "169.254.0.0/16")
            JSONObject()
                .put("dns", JSONObject().put("servers", JSONArray(listOf("1.1.1.1", "8.8.8.8"))).put("queryStrategy", "UseIP"))
                .put("outbounds", JSONArray()
                    .put(JSONObject(s.config).put("tag", "proxy"))
                    .put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
                    .put(JSONObject().put("tag", "block").put("protocol", "blackhole")))
                .put("routing", JSONObject().put("domainStrategy", "AsIs").put("rules", JSONArray()
                    .put(JSONObject().put("type", "field").put("ip", JSONArray(lan)).put("outboundTag", "direct"))))
        }
        root.put("log", JSONObject().put("loglevel", "warning"))
        root.put("inbounds", JSONArray().put(tun))
        return root.toString()
    }
}
