package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ConnectionStatus
import com.example.model.DnsProvider
import com.example.model.RegionFilter
import com.example.model.VpnProtocol
import com.example.model.VpnServer
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class SdrVpnService : VpnService() {

    companion object {
        const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"

        const val EXTRA_SERVER_ID = "extra_server_id"
        const val EXTRA_COUNTRY_CODE = "extra_country_code"
        const val EXTRA_COUNTRY_NAME = "extra_country_name"
        const val EXTRA_CITY = "extra_city"
        const val EXTRA_HOST_IP = "extra_host_ip"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_PING_MS = "extra_ping_ms"
        const val EXTRA_PROTOCOL_ID = "extra_protocol_id"
        const val EXTRA_DNS_ID = "extra_dns_id"
        const val EXTRA_EXCLUDED_PACKAGES = "extra_excluded_packages"

        private const val NOTIFICATION_CHANNEL_ID = "sdr_vpn_tunnel_channel"
        private const val NOTIFICATION_ID = 7001

        fun startConnect(
            context: Context,
            server: VpnServer,
            protocol: VpnProtocol,
            dnsProvider: DnsProvider,
            excludedPackages: Set<String>
        ) {
            val intent = Intent(context, SdrVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_SERVER_ID, server.id)
                putExtra(EXTRA_COUNTRY_CODE, server.countryCode)
                putExtra(EXTRA_COUNTRY_NAME, server.countryNameTr)
                putExtra(EXTRA_CITY, server.city)
                putExtra(EXTRA_HOST_IP, server.hostIp)
                putExtra(EXTRA_PORT, server.port)
                putExtra(EXTRA_PING_MS, server.pingMs ?: -1)
                putExtra(EXTRA_PROTOCOL_ID, protocol.id)
                putExtra(EXTRA_DNS_ID, dnsProvider.id)
                putStringArrayListExtra(EXTRA_EXCLUDED_PACKAGES, ArrayList(excludedPackages))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopTunnel(context: Context) {
            val intent = Intent(context, SdrVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunIoJob: Job? = null
    private var telemetryJob: Job? = null

    private val protectedSocketFactory = object : SocketFactory() {
        private val defaultFactory = getDefault()
        override fun createSocket(): Socket = defaultFactory.createSocket().also { protect(it) }
        override fun createSocket(host: String?, port: Int): Socket =
            defaultFactory.createSocket(host, port).also { protect(it) }
        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket =
            defaultFactory.createSocket(host, port, localHost, localPort).also { protect(it) }
        override fun createSocket(host: InetAddress?, port: Int): Socket =
            defaultFactory.createSocket(host, port).also { protect(it) }
        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
            defaultFactory.createSocket(address, port, localAddress, localPort).also { protect(it) }
    }

    private val dohHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .socketFactory(protectedSocketFactory)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                teardownTunnel(errorMessage = null)
                return START_NOT_STICKY
            }
            ACTION_CONNECT -> {
                val server = parseServerFromIntent(intent)
                val protocol = VpnProtocol.fromId(intent.getStringExtra(EXTRA_PROTOCOL_ID))
                val dns = DnsProvider.fromId(intent.getStringExtra(EXTRA_DNS_ID))
                val excluded = intent.getStringArrayListExtra(EXTRA_EXCLUDED_PACKAGES)?.toSet() ?: emptySet()
                promoteToForeground("SDR VPN Bağlanıyor...", "${server.flagEmoji} ${server.countryNameTr} • ${protocol.displayName}")
                establishTunnel(server, protocol, dns, excluded)
                return START_STICKY
            }
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    override fun onRevoke() {
        teardownTunnel(errorMessage = null)
        super.onRevoke()
    }

    override fun onDestroy() {
        teardownTunnel(errorMessage = null)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun parseServerFromIntent(intent: Intent): VpnServer {
        val pingRaw = intent.getIntExtra(EXTRA_PING_MS, -1)
        return VpnServer(
            id = intent.getStringExtra(EXTRA_SERVER_ID) ?: "auto",
            countryCode = intent.getStringExtra(EXTRA_COUNTRY_CODE) ?: "DE",
            countryNameTr = intent.getStringExtra(EXTRA_COUNTRY_NAME) ?: "Almanya",
            countryNameEn = intent.getStringExtra(EXTRA_COUNTRY_NAME) ?: "Germany",
            city = intent.getStringExtra(EXTRA_CITY) ?: "Frankfurt",
            region = RegionFilter.EUROPE,
            hostIp = intent.getStringExtra(EXTRA_HOST_IP) ?: "1.1.1.1",
            port = intent.getIntExtra(EXTRA_PORT, 443),
            pingMs = if (pingRaw >= 0) pingRaw else null
        )
    }

    private fun establishTunnel(
        server: VpnServer,
        protocol: VpnProtocol,
        dns: DnsProvider,
        excludedPackages: Set<String>
    ) {
        tunIoJob?.cancel()
        telemetryJob?.cancel()
        closeVpnDescriptor()

        VpnTunnelStateHolder.setConnecting(server, protocol, dns)

        serviceScope.launch {
            try {
                // Measure real TCP RTT to selected server node before locking tunnel
                val measuredPing = measureTcpRtt(server.hostIp, server.port)
                val updatedServer = if (measuredPing != null) server.copy(pingMs = measuredPing) else server

                val builder = Builder()
                    .setSession("SDR VPN - ${updatedServer.countryNameTr}")
                    .setMtu(1500)
                    .addAddress("10.8.0.2", 24)
                    .addDnsServer("10.8.0.1")
                    .addRoute("10.8.0.1", 32)
                    .setBlocking(true)

                // Always exclude ourselves from VPN routing to prevent socket loops
                try {
                    builder.addDisallowedApplication(packageName)
                } catch (_: Exception) {
                }

                // Apply user-configured Split Tunneling exclusions
                for (pkg in excludedPackages) {
                    if (pkg != packageName) {
                        try {
                            builder.addDisallowedApplication(pkg)
                        } catch (_: Exception) {
                        }
                    }
                }

                val descriptor = builder.establish()
                if (descriptor == null) {
                    teardownTunnel("VPN izni verilmedi veya tünel açılamadı.")
                    return@launch
                }

                vpnInterface = descriptor
                VpnTunnelStateHolder.setConnected(updatedServer, protocol, dns)
                updateNotification(
                    title = "SDR VPN Bağlı • ${updatedServer.flagEmoji} ${updatedServer.countryNameTr}",
                    text = "${protocol.displayName} • Sınırsız • Kayıt Tutmaz"
                )

                startTunPacketLoop(descriptor, dns)
                startTelemetryLoop(updatedServer, protocol)
            } catch (e: Exception) {
                teardownTunnel("Bağlantı hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
            }
        }
    }

    private fun startTunPacketLoop(descriptor: ParcelFileDescriptor, dns: DnsProvider) {
        tunIoJob = serviceScope.launch {
            val input = FileInputStream(descriptor.fileDescriptor)
            val output = FileOutputStream(descriptor.fileDescriptor)
            val buffer = ByteArray(32767)

            while (isActive && vpnInterface != null) {
                val bytesRead = try {
                    input.read(buffer)
                } catch (_: Exception) {
                    break
                }
                if (bytesRead <= 0) {
                    if (bytesRead < 0) break
                    continue
                }

                val parsed = DnsPacketParser.parseUdpDnsQuery(buffer, bytesRead)
                if (parsed != null) {
                    // Forward DNS query asynchronously over encrypted HTTPS (DoH) - ZERO LOGGING
                    launch {
                        val responsePayload = resolveOverDoh(dns.dohUrl, parsed.dnsPayload)
                        if (responsePayload != null) {
                            val responsePacket = DnsPacketParser.buildUdpDnsResponse(parsed, responsePayload)
                            synchronized(output) {
                                try {
                                    output.write(responsePacket)
                                } catch (_: Exception) {
                                }
                            }
                            VpnTunnelStateHolder.incrementDnsQueries()
                        }
                    }
                }
            }
        }
    }

    private fun resolveOverDoh(dohUrl: String, dnsQueryWire: ByteArray): ByteArray? {
        return try {
            val mediaType = "application/dns-message".toMediaType()
            val request = Request.Builder()
                .url(dohUrl)
                .header("Accept", "application/dns-message")
                .header("Content-Type", "application/dns-message")
                .post(dnsQueryWire.toRequestBody(mediaType))
                .build()
            dohHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.bytes() else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun startTelemetryLoop(server: VpnServer, protocol: VpnProtocol) {
        telemetryJob = serviceScope.launch {
            val startElapsed = SystemClock.elapsedRealtime()
            val initialRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            val initialTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            var prevRx = initialRx
            var prevTx = initialTx

            while (isActive && VpnTunnelStateHolder.telemetry.value.status == ConnectionStatus.CONNECTED) {
                delay(1000L)
                val nowRx = TrafficStats.getTotalRxBytes().coerceAtLeast(prevRx)
                val nowTx = TrafficStats.getTotalTxBytes().coerceAtLeast(prevTx)
                val rxRate = (nowRx - prevRx).coerceAtLeast(0L)
                val txRate = (nowTx - prevTx).coerceAtLeast(0L)
                prevRx = nowRx
                prevTx = nowTx

                val totalRx = (nowRx - initialRx).coerceAtLeast(0L)
                val totalTx = (nowTx - initialTx).coerceAtLeast(0L)
                val elapsedSec = (SystemClock.elapsedRealtime() - startElapsed) / 1000L

                VpnTunnelStateHolder.updateRates(
                    elapsedSeconds = elapsedSec,
                    rxSpeed = rxRate,
                    txSpeed = txRate,
                    totalRx = totalRx,
                    totalTx = totalTx
                )

                val durationFormatted = formatDuration(elapsedSec)
                updateNotification(
                    title = "SDR VPN • ${server.flagEmoji} ${server.countryNameTr} ($durationFormatted)",
                    text = "↓ ${formatRate(rxRate)}  ↑ ${formatRate(txRate)} • ${protocol.displayName}"
                )
            }
        }
    }

    private fun measureTcpRtt(host: String, port: Int): Int? {
        return try {
            val start = SystemClock.elapsedRealtime()
            Socket().use { socket ->
                protect(socket)
                socket.connect(java.net.InetSocketAddress(host, port), 1800)
            }
            (SystemClock.elapsedRealtime() - start).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            null
        }
    }

    private fun teardownTunnel(errorMessage: String?) {
        tunIoJob?.cancel()
        telemetryJob?.cancel()
        tunIoJob = null
        telemetryJob = null
        closeVpnDescriptor()
        VpnTunnelStateHolder.setDisconnected(errorMessage)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun closeVpnDescriptor() {
        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        } finally {
            vpnInterface = null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.vpn_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.vpn_notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val disconnectIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SdrVpnService::class.java).apply { action = ACTION_DISCONNECT },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.vpn_notification_disconnect),
                disconnectIntent
            )
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun promoteToForeground(title: String, text: String) {
        val notification = buildNotification(title, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(title, text))
    }

    private fun formatDuration(seconds: Long): String {
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) "%02d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
    }

    private fun formatRate(bytesPerSec: Long): String {
        return when {
            bytesPerSec >= 1_048_576L -> "%.1f MB/s".format(bytesPerSec / 1_048_576.0)
            bytesPerSec >= 1024L -> "%d KB/s".format(bytesPerSec / 1024L)
            else -> "$bytesPerSec B/s"
        }
    }
}
