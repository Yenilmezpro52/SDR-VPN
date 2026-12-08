package com.example.vpn

import com.example.model.ConnectionStatus
import com.example.model.DnsProvider
import com.example.model.TunnelTelemetry
import com.example.model.VpnProtocol
import com.example.model.VpnServer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Ephemeral, RAM-only telemetry holder.
 * Strictly zero-logs: nothing is ever written to disk, database, or analytics.
 */
object VpnTunnelStateHolder {
    private val _telemetry = MutableStateFlow(TunnelTelemetry())
    val telemetry: StateFlow<TunnelTelemetry> = _telemetry.asStateFlow()

    fun setConnecting(server: VpnServer, protocol: VpnProtocol, dns: DnsProvider) {
        _telemetry.value = TunnelTelemetry(
            status = ConnectionStatus.CONNECTING,
            activeServer = server,
            activeProtocol = protocol,
            activeDns = dns,
            errorMessage = null
        )
    }

    fun setConnected(server: VpnServer, protocol: VpnProtocol, dns: DnsProvider) {
        _telemetry.update { current ->
            current.copy(
                status = ConnectionStatus.CONNECTED,
                activeServer = server,
                activeProtocol = protocol,
                activeDns = dns,
                connectedSinceMillis = System.currentTimeMillis(),
                elapsedSeconds = 0L,
                downloadBytesPerSec = 0L,
                uploadBytesPerSec = 0L,
                totalDownloadBytes = 0L,
                totalUploadBytes = 0L,
                encryptedDnsQueriesCount = 0L,
                errorMessage = null
            )
        }
    }

    fun updateRates(
        elapsedSeconds: Long,
        rxSpeed: Long,
        txSpeed: Long,
        totalRx: Long,
        totalTx: Long
    ) {
        _telemetry.update { current ->
            if (current.status != ConnectionStatus.CONNECTED) current
            else current.copy(
                elapsedSeconds = elapsedSeconds,
                downloadBytesPerSec = rxSpeed,
                uploadBytesPerSec = txSpeed,
                totalDownloadBytes = totalRx,
                totalUploadBytes = totalTx
            )
        }
    }

    fun incrementDnsQueries() {
        _telemetry.update { current ->
            current.copy(encryptedDnsQueriesCount = current.encryptedDnsQueriesCount + 1L)
        }
    }

    fun updatePublicNetworkInfo(ip: String?, country: String?, isp: String?) {
        _telemetry.update { current ->
            current.copy(
                publicIp = ip,
                publicCountry = country,
                ispName = isp
            )
        }
    }

    fun setDisconnected(errorMessage: String? = null) {
        val lastIp = _telemetry.value.publicIp
        val lastCountry = _telemetry.value.publicCountry
        val lastIsp = _telemetry.value.ispName
        // Wipe all session data immediately (Zero-Logs)
        _telemetry.value = TunnelTelemetry(
            status = if (errorMessage != null) ConnectionStatus.ERROR else ConnectionStatus.DISCONNECTED,
            publicIp = lastIp,
            publicCountry = lastCountry,
            ispName = lastIsp,
            errorMessage = errorMessage
        )
    }
}
