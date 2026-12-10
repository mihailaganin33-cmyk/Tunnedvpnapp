package app.tunned.vpn.vpn

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow

sealed interface VpnState {
    data object Off : VpnState
    data object Connecting : VpnState
    data class On(val since: Long) : VpnState
    data class Failed(val msg: String) : VpnState
}

object VpnController {
    val state = MutableStateFlow<VpnState>(VpnState.Off)

    /** Запуск или переподключение (если уже подключены — сервис пересоберёт туннель на выбранный сервер). */
    fun start(ctx: Context) {
        ctx.startForegroundService(Intent(ctx, TunnedVpnService::class.java).setAction(TunnedVpnService.ACTION_START))
    }

    fun stop(ctx: Context) {
        if (state.value is VpnState.Off) return
        ctx.startService(Intent(ctx, TunnedVpnService::class.java).setAction(TunnedVpnService.ACTION_STOP))
    }
}
