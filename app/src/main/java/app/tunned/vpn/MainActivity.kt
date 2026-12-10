package app.tunned.vpn

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Store
import app.tunned.vpn.ui.AppRoot
import app.tunned.vpn.ui.TunnedTheme
import app.tunned.vpn.ui.isDark
import app.tunned.vpn.vpn.VpnController
import app.tunned.vpn.vpn.VpnState

class MainActivity : ComponentActivity() {
    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) VpnController.start(this)
    }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        handleIntent(intent)
        Repo.autoRefresh()

        setContent {
            val st by Store.state.collectAsState()
            val dark = isDark(st.settings)
            LaunchedEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            TunnedTheme(st.settings, dark) { AppRoot(onToggleVpn = ::toggleVpn) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** happ://add/<url>, incy://…, tunned://…, vless://… — всё уходит в импорт. */
    private fun handleIntent(i: Intent?) {
        val data = i?.dataString ?: return
        Repo.importText(data)
        i.data = null
    }

    private fun toggleVpn() {
        when (VpnController.state.value) {
            is VpnState.On, is VpnState.Connecting -> VpnController.stop(this)
            else -> {
                val ask = VpnService.prepare(this)
                if (ask != null) vpnPermission.launch(ask) else VpnController.start(this)
            }
        }
    }
}
