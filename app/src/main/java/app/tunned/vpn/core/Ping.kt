package app.tunned.vpn.core

import android.os.SystemClock
import app.tunned.vpn.data.Server
import app.tunned.vpn.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/** TCP-пинг. "Connection refused" тоже считается ответом хоста (так меряются UDP-порты Hysteria2). */
object Ping {
    private suspend fun tcp(host: String, port: Int, timeoutMs: Int = 3000): Int = withContext(Dispatchers.IO) {
        val addr = try { InetAddress.getByName(host) } catch (e: Exception) { return@withContext -2 }
        val s = Socket()
        val t0 = SystemClock.elapsedRealtime()
        fun dt() = (SystemClock.elapsedRealtime() - t0).toInt().coerceAtLeast(1)
        try {
            s.connect(InetSocketAddress(addr, port), timeoutMs)
            dt()
        } catch (e: ConnectException) {
            if (e.message?.contains("refused", ignoreCase = true) == true) dt() else -2
        } catch (e: Exception) {
            -2
        } finally {
            runCatching { s.close() }
        }
    }

    /** Для "Автовыбора" с несколькими outbound берём лучший. -2 = недоступен. */
    suspend fun server(s: Server): Int = coroutineScope {
        val r = s.endpoints.map { ep ->
            async { tcp(ep.substringBeforeLast(':'), ep.substringAfterLast(':').toIntOrNull() ?: 443) }
        }.awaitAll()
        r.filter { it > 0 }.minOrNull() ?: -2
    }

    suspend fun many(list: List<Server>) = coroutineScope {
        list.chunked(8).forEach { chunk ->
            chunk.map { s -> async { Store.setPing(s.id, server(s)) } }.awaitAll()
        }
    }
}
