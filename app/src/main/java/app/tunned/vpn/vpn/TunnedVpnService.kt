package app.tunned.vpn.vpn

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import app.tunned.vpn.MainActivity
import app.tunned.vpn.R
import app.tunned.vpn.core.ConfigBuilder
import app.tunned.vpn.core.GeoFiles
import app.tunned.vpn.core.XrayCore
import app.tunned.vpn.data.Store
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class TunnedVpnService : VpnService() {
    companion object {
        const val ACTION_START = "app.tunned.vpn.START"
        const val ACTION_STOP = "app.tunned.vpn.STOP"
        private const val CHANNEL = "vpn"
        private const val NOTIFICATION_ID = 1
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var tun: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAll()
            return START_NOT_STICKY
        }
        val server = Store.state.value.selected()
        showForeground(server?.title ?: "Tunned")
        job?.cancel()
        job = scope.launch { connect(server?.config, server) }
        return START_NOT_STICKY
    }

    private fun connect(cfg: String?, server: app.tunned.vpn.data.Server?) {
        try {
            VpnController.state.value = VpnState.Connecting
            teardown()
            if (server == null || cfg == null) throw IllegalStateException("Сначала добавьте подписку и выберите сервер")
            if (GeoFiles.needed(cfg) && GeoFiles.missing(this)) {
                if (!GeoFiles.download(this)) {
                    throw IllegalStateException("Не удалось скачать geoip/geosite. Проверьте интернет и обновите гео-файлы в настройках")
                }
            }
            val config = ConfigBuilder.build(server)
            val builder = Builder()
                .setSession("Tunned")
                .setMtu(1500)
                .addAddress("26.26.26.1", 30)
                .addRoute("0.0.0.0", 0)
                .addAddress("da26:2626::1", 126)
                .addRoute("::", 0)
                .addDnsServer("1.1.1.1")
                .addDnsServer("8.8.8.8")
                .setConfigureIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            // собственный трафик приложения (сокеты Xray) идёт мимо туннеля — иначе петля
            runCatching { builder.addDisallowedApplication(packageName) }
            if (Build.VERSION.SDK_INT >= 29) builder.setMetered(false)

            val fd = builder.establish() ?: throw IllegalStateException("Система не создала VPN-интерфейс (нет разрешения?)")
            tun = fd
            XrayCore.start(this, config, fd.fd)
            VpnController.state.value = VpnState.On(System.currentTimeMillis())
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            teardown()
            VpnController.state.value = VpnState.Failed(t.message ?: t.toString())
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun teardown() {
        runCatching { XrayCore.stop() }
        runCatching { tun?.close() }
        tun = null
    }

    private fun stopAll() {
        job?.cancel()
        teardown()
        VpnController.state.value = VpnState.Off
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopAll()
        super.onRevoke()
    }

    override fun onDestroy() {
        teardown()
        scope.cancel()
        if (VpnController.state.value !is VpnState.Failed) VpnController.state.value = VpnState.Off
        super.onDestroy()
    }

    private fun showForeground(serverName: String) {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "VPN", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, TunnedVpnService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_vpn)
            .setContentTitle("Tunned VPN")
            .setContentText(serverName)
            .setContentIntent(open)
            .addAction(0, "Отключить", stop)
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, n, type)
    }
}
