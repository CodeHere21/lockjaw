package app.lockjaw.vpn

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import app.lockjaw.data.Domains
import app.lockjaw.data.Store
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/**
 * A local, on-phone VPN that only carries DNS lookups. Lookups for blocked sites get a
 * "no such domain" answer; everything else is passed on to the phone's normal DNS server.
 * Other traffic never enters the VPN, so browsing speed is unaffected.
 */
class BlockerVpnService : VpnService() {

    private var tun: ParcelFileDescriptor? = null
    private var reader: Thread? = null
    private var workers: ExecutorService? = null

    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !Store.settings.value.blockingOn) {
            shutdown()
            stopSelf()
            return START_NOT_STICKY
        }
        // Started with no intent (restarted by Android) or as always-on VPN: just make sure it runs.
        if (tun == null) startVpn()
        return START_STICKY
    }

    override fun onRevoke() {
        // The user disconnected us from system settings, or another VPN app took over.
        shutdown()
        stopSelf()
    }

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    private fun startVpn() {
        val iface = try {
            Builder()
                .setSession("Lockjaw")
                .addAddress(VPN_ADDRESS, 32)
                .addDnsServer(VPN_DNS)
                .addRoute(VPN_DNS, 32) // only traffic to our fake DNS server comes through here
                .addDisallowedApplication(packageName) // our own forwarded lookups go straight out
                .setBlocking(true)
                .establish()
        } catch (e: Exception) {
            Log.e(TAG, "Could not start VPN", e)
            null
        }
        if (iface == null) {
            // Permission was revoked; the app screen will ask for it again.
            stopSelf()
            return
        }
        tun = iface
        workers = Executors.newFixedThreadPool(8)
        reader = Thread({ readLoop(iface) }, "lockjaw-dns").also { it.start() }
        _running.value = true
    }

    private fun shutdown() {
        _running.value = false
        reader?.interrupt()
        reader = null
        workers?.shutdownNow()
        workers = null
        try {
            tun?.close()
        } catch (_: IOException) {
        }
        tun = null
    }

    private fun readLoop(iface: ParcelFileDescriptor) {
        val input = FileInputStream(iface.fileDescriptor)
        val output = FileOutputStream(iface.fileDescriptor)
        val buf = ByteArray(32767)
        try {
            while (!Thread.currentThread().isInterrupted) {
                val n = input.read(buf)
                if (n <= 0) continue
                val query = DnsPacket.parse(buf, n) ?: continue
                val settings = Store.settings.value
                if (settings.blockingOn && Domains.isBlocked(query.name, settings.blockedDomains)) {
                    write(output, DnsPacket.reply(query, DnsPacket.blockedResponse(query.dns)))
                } else {
                    try {
                        workers?.execute { forward(query, output) }
                    } catch (_: RejectedExecutionException) {
                        // Shutting down.
                    }
                }
            }
        } catch (e: IOException) {
            // The interface was closed; we're stopping.
        }
    }

    /** Sends the lookup to the phone's real DNS server and relays the answer back. */
    private fun forward(query: DnsPacket.Query, output: FileOutputStream) {
        for (server in upstreamServers()) {
            try {
                DatagramSocket().use { socket ->
                    protect(socket)
                    socket.soTimeout = 4000
                    socket.send(DatagramPacket(query.dns, query.dns.size, InetSocketAddress(server, 53)))
                    val answer = ByteArray(4096)
                    val packet = DatagramPacket(answer, answer.size)
                    socket.receive(packet)
                    write(output, DnsPacket.reply(query, answer.copyOf(packet.length)))
                }
                return
            } catch (e: IOException) {
                // Try the next server.
            }
        }
    }

    private fun upstreamServers(): List<InetAddress> {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val servers = network?.let { cm.getLinkProperties(it)?.dnsServers }.orEmpty()
            .filter { it.hostAddress != VPN_DNS }
            // Prefer IPv4 servers; they work on almost every network.
            .sortedBy { if (it is Inet4Address) 0 else 1 }
        return servers.ifEmpty { FALLBACK_SERVERS }
    }

    private fun write(output: FileOutputStream, packet: ByteArray) {
        synchronized(output) {
            try {
                output.write(packet)
            } catch (_: IOException) {
            }
        }
    }

    companion object {
        private const val TAG = "Lockjaw"
        private const val ACTION_STOP = "app.lockjaw.STOP"
        private const val VPN_ADDRESS = "10.111.222.1"
        private const val VPN_DNS = "10.111.222.2"
        private val FALLBACK_SERVERS = listOf(
            InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1)),
            InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8)),
        )

        private val _running = MutableStateFlow(false)

        /** Whether the VPN is actually up right now (it can be on in settings but disconnected). */
        val running: StateFlow<Boolean> = _running.asStateFlow()

        fun start(context: Context) {
            context.startService(Intent(context, BlockerVpnService::class.java))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BlockerVpnService::class.java).setAction(ACTION_STOP))
        }
    }
}
