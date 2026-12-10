package app.tunned.vpn.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import app.tunned.vpn.R

/** Смена иконки приложения через включение/выключение activity-alias из манифеста. */
object IconSwitcher {
    val options = listOf(
        "IconShield" to R.drawable.ic_fg_shield,
        "IconT" to R.drawable.ic_fg_t,
        "IconBolt" to R.drawable.ic_fg_bolt,
        "IconRing" to R.drawable.ic_fg_ring,
    )

    fun set(ctx: Context, alias: String) {
        val pm = ctx.packageManager
        fun state(on: Boolean) =
            if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        // сначала включаем новый, потом выключаем остальные — иконка не пропадёт с экрана
        pm.setComponentEnabledSetting(ComponentName(ctx.packageName, "app.tunned.vpn.$alias"), state(true), PackageManager.DONT_KILL_APP)
        options.map { it.first }.filter { it != alias }.forEach {
            pm.setComponentEnabledSetting(ComponentName(ctx.packageName, "app.tunned.vpn.$it"), state(false), PackageManager.DONT_KILL_APP)
        }
    }
}
