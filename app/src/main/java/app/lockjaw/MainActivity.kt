package app.lockjaw

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.lockjaw.data.Store
import app.lockjaw.ui.LockjawTheme
import app.lockjaw.ui.MainScreen
import app.lockjaw.ui.ScreenActions
import app.lockjaw.ui.SetupScreen
import app.lockjaw.vpn.BlockerVpnService
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val adminActive = MutableStateFlow(false)

    private val vpnConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            Store.setBlockingOn(true)
            BlockerVpnService.start(this)
        }
    }

    private val adminConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        adminActive.value = AdminReceiver.isActive(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val actions = ScreenActions(
            turnOn = ::turnBlockingOn,
            turnOff = {
                Store.setBlockingOn(false)
                BlockerVpnService.stop(this)
            },
            enableUninstallProtection = { adminConsent.launch(AdminReceiver.activationIntent(this)) },
            disableUninstallProtection = {
                AdminReceiver.deactivate(this)
                adminActive.value = false
            },
            openVpnSettings = { startActivity(Intent(AndroidSettings.ACTION_VPN_SETTINGS)) },
        )
        setContent {
            LockjawTheme {
                val settings by Store.settings.collectAsState()
                val running by BlockerVpnService.running.collectAsState()
                val admin by adminActive.collectAsState()
                if (!settings.hasPassword) {
                    SetupScreen(onPasswordChosen = Store::setPassword)
                } else {
                    MainScreen(settings = settings, running = running, adminActive = admin, actions = actions)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        adminActive.value = AdminReceiver.isActive(this)
    }

    private fun turnBlockingOn() {
        val consent = VpnService.prepare(this)
        if (consent != null) {
            vpnConsent.launch(consent)
        } else {
            Store.setBlockingOn(true)
            BlockerVpnService.start(this)
        }
    }
}
