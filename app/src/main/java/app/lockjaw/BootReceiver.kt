package app.lockjaw

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import app.lockjaw.data.Store
import app.lockjaw.vpn.BlockerVpnService

/** Turns blocking back on after the phone restarts or the app is updated. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Store.init(context)
        if (!Store.settings.value.blockingOn) return
        // prepare() returns null when we still have VPN permission.
        if (VpnService.prepare(context) != null) return
        runCatching { BlockerVpnService.start(context) }
    }
}
