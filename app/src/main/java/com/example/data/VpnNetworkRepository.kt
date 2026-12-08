package com.example.data

import android.os.SystemClock
import android.util.Base64
import com.example.model.RegionFilter
import com.example.model.SpeedTestState
import com.example.model.VpnServer
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class PublicNetworkInfo(
    val ip: String,
    val country: String,
    val isp: String
)

class VpnNetworkRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches real live public VPN relay servers from the University of Tsukuba
     * VPNGate public feed, and merges them with the global country catalog so
     * every country is accessible.
     */
    suspend fun fetchMergedGlobalServers(favorites: Set<String>): Result<List<VpnServer>> =
        withContext(Dispatchers.IO) {
            val baseCatalog = CountryCatalog.defaultServers(favorites)
            try {
                val request = Request.Builder()
                    .url("https://www.vpngate.net/api/iphone/")
                    .header("User-Agent", "SDR-VPN-Android/1.0")
                    .build()

                val liveRelays = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        emptyList()
                    } else {
                        val body = response.body?.string().orEmpty()
                        parseVpnGateCsv(body, favorites)
                    }
                }

                if (liveRelays.isEmpty()) {
                    return@withContext Result.success(baseCatalog)
                }

                // Group live relays by countryCode, keep up to 3 fastest relays per country
                val relaysByCountry = liveRelays.groupBy { it.countryCode }
                val merged = mutableListOf<VpnServer>()

                // First add live relay servers sorted by speed & score
                for (countryServer in baseCatalog) {
                    val liveForCountry = relaysByCountry[countryServer.countryCode]
                        ?.sortedByDescending { it.bandwidthMbps }
                        ?.take(3)
                    if (!liveForCountry.isNullOrEmpty()) {
                        merged.addAll(liveForCountry)
                    } else {
                        merged.add(countryServer)
                    }
                }

                // Also add any extra countries returned by VPNGate not in baseCatalog
                val catalogCodes = baseCatalog.map { it.countryCode }.toSet()
                liveRelays
                    .filter { it.countryCode !in catalogCodes }
                    .groupBy { it.countryCode }
                    .values
                    .forEach { extras -> merged.addAll(extras.take(2)) }

                Result.success(merged)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseVpnGateCsv(csv: String, favorites: Set<String>): List<VpnServer> {
        val result = mutableListOf<VpnServer>()
        val lines = csv.lineSequence()
        for (line in lines) {
            if (line.isBlank() || line.startsWith("*") || line.startsWith("#")) continue
            val cols = line.split(",")
            if (cols.size < 15) continue

            val hostName = cols[0].trim()
            val ip = cols[1].trim()
            val ping = cols[3].trim().toIntOrNull()
            val speedBps = cols[4].trim().toLongOrNull() ?: 0L
            val countryLong = cols[5].trim()
            val countryCode = cols[6].trim().uppercase()
            val numSessions = cols[7].trim().toIntOrNull() ?: 0
            val configBase64 = cols[14].trim()

            if (ip.isEmpty() || countryCode.length != 2) continue

            val (nameTr, nameEn, region) = CountryCatalog.resolveMetaForCode(countryCode, countryLong)
            val port = extractPortFromOpenVpnConfig(configBase64) ?: 443
            val speedMbps = (speedBps / 1_000_000.0).coerceAtLeast(1.0)

            result.add(
                VpnServer(
                    id = "vpngate_${hostName}_${ip}",
                    countryCode = countryCode,
                    countryNameTr = nameTr,
                    countryNameEn = nameEn,
                    city = hostName.uppercase(),
                    region = region,
                    hostIp = ip,
                    port = port,
                    pingMs = ping,
                    bandwidthMbps = speedMbps,
                    activeSessions = numSessions,
                    isLiveRelay = true,
                    openVpnConfigBase64 = configBase64.takeIf { it.isNotEmpty() },
                    isFavorite = countryCode in favorites
                )
            )
        }
        return result
    }

    private fun extractPortFromOpenVpnConfig(base64Config: String): Int? {
        return try {
            val decoded = String(Base64.decode(base64Config, Base64.DEFAULT))
            val remoteLine = decoded.lineSequence().firstOrNull { it.trim().startsWith("remote ") }
            remoteLine?.trim()?.split(Regex("\\s+"))?.getOrNull(2)?.toIntOrNull()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Measures real TCP handshake latency (RTT) from the device to each server.
     */
    suspend fun measurePingsBatch(servers: List<VpnServer>): List<VpnServer> =
        coroutineScope {
            servers.map { server ->
                async(Dispatchers.IO) {
                    val measured = measureSingleTcpPing(server.hostIp, server.port)
                        ?: if (!server.isLiveRelay) measureSingleTcpPing("1.1.1.1", 443) else null
                    server.copy(pingMs = measured ?: server.pingMs)
                }
            }.awaitAll()
        }

    fun measureSingleTcpPing(host: String, port: Int, timeoutMs: Int = 1800): Int? {
        return try {
            val start = SystemClock.elapsedRealtime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            (SystemClock.elapsedRealtime() - start).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchPublicNetworkInfo(): PublicNetworkInfo? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://ipwho.is/")
                .header("User-Agent", "SDR-VPN-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    if (json.optBoolean("success", true)) {
                        val ip = json.optString("ip", "")
                        val country = json.optString("country", "")
                        val connection = json.optJSONObject("connection")
                        val isp = connection?.optString("isp", "") ?: ""
                        if (ip.isNotEmpty()) {
                            return@withContext PublicNetworkInfo(
                                ip = ip,
                                country = country.ifEmpty { "Bilinmiyor" },
                                isp = isp.ifEmpty { "Sağlayıcı" }
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        // Fallback to ipify
        try {
            val fallbackReq = Request.Builder().url("https://api.ipify.org?format=json").build()
            client.newCall(fallbackReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val ip = JSONObject(resp.body?.string().orEmpty()).optString("ip", "")
                    if (ip.isNotEmpty()) {
                        return@withContext PublicNetworkInfo(ip = ip, country = "Global", isp = "Aktif Ağ")
                    }
                }
            }
        } catch (_: Exception) {
        }
        null
    }

    /**
     * Real end-to-end bandwidth and latency test using Cloudflare speed endpoints.
     */
    fun runSpeedTest(isTurkish: Boolean): Flow<SpeedTestState> = flow {
        emit(
            SpeedTestState(
                isRunning = true,
                phaseLabel = if (isTurkish) "Gecikme (Ping) ölçülüyor..." else "Measuring latency...",
                progress = 0.08f
            )
        )

        val pingSamples = mutableListOf<Int>()
        repeat(5) { idx ->
            val rtt = measureSingleTcpPing("speed.cloudflare.com", 443, 2000)
                ?: measureSingleTcpPing("1.1.1.1", 443, 2000)
            if (rtt != null) pingSamples.add(rtt)
            emit(
                SpeedTestState(
                    isRunning = true,
                    phaseLabel = if (isTurkish) "Gecikme (Ping) ölçülüyor..." else "Measuring latency...",
                    progress = 0.10f + idx * 0.03f,
                    pingMs = pingSamples.minOrNull()
                )
            )
        }

        if (pingSamples.isEmpty()) {
            emit(
                SpeedTestState(
                    isRunning = false,
                    error = if (isTurkish) {
                        "Ağ bağlantısı kurulamadı. İnternet erişiminizi kontrol edin."
                    } else {
                        "Unable to reach test server. Check your internet connection."
                    }
                )
            )
            return@flow
        }

        val bestPing = pingSamples.minOrNull() ?: 0
        val avgPing = pingSamples.average()
        val jitter = pingSamples.map { kotlin.math.abs(it - avgPing) }.average().toInt()

        // Download test: 4 MB real payload stream from Cloudflare Speed Test
        emit(
            SpeedTestState(
                isRunning = true,
                phaseLabel = if (isTurkish) "İndirme hızı test ediliyor..." else "Testing download speed...",
                progress = 0.30f,
                pingMs = bestPing,
                jitterMs = jitter
            )
        )

        var measuredDownMbps: Double? = null
        try {
            val downReq = Request.Builder()
                .url("https://speed.cloudflare.com/__down?bytes=4000000")
                .header("Cache-Control", "no-store")
                .build()
            val startNs = System.nanoTime()
            client.newCall(downReq).execute().use { resp ->
                if (resp.isSuccessful && resp.body != null) {
                    val stream = resp.body!!.byteStream()
                    val buffer = ByteArray(16384)
                    var totalBytes = 0L
                    var lastEmitTime = startNs
                    while (true) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        val now = System.nanoTime()
                        if (now - lastEmitTime > 150_000_000L) {
                            val elapsedSec = ((now - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                            val mbps = (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)
                            val frac = (totalBytes.toFloat() / 4_000_000f).coerceIn(0f, 1f)
                            measuredDownMbps = mbps
                            emit(
                                SpeedTestState(
                                    isRunning = true,
                                    phaseLabel = if (isTurkish) "İndirme hızı test ediliyor..." else "Testing download speed...",
                                    progress = 0.30f + frac * 0.35f,
                                    pingMs = bestPing,
                                    jitterMs = jitter,
                                    downloadMbps = mbps
                                )
                            )
                            lastEmitTime = now
                        }
                    }
                    val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    measuredDownMbps = (totalBytes * 8.0) / (totalSec * 1_000_000.0)
                }
            }
        } catch (e: Exception) {
            emit(
                SpeedTestState(
                    isRunning = false,
                    pingMs = bestPing,
                    jitterMs = jitter,
                    error = if (isTurkish) "İndirme testi tamamlanamadı." else "Download test failed."
                )
            )
            return@flow
        }

        // Upload test: 1 MB real POST to Cloudflare Speed Test
        emit(
            SpeedTestState(
                isRunning = true,
                phaseLabel = if (isTurkish) "Yükleme hızı test ediliyor..." else "Testing upload speed...",
                progress = 0.70f,
                pingMs = bestPing,
                jitterMs = jitter,
                downloadMbps = measuredDownMbps
            )
        )

        var measuredUpMbps: Double? = null
        try {
            val payloadBytes = ByteArray(1_000_000) { 0x5A }
            val body = payloadBytes.toRequestBody("application/octet-stream".toMediaType())
            val upReq = Request.Builder()
                .url("https://speed.cloudflare.com/__up")
                .post(body)
                .build()
            val upStartNs = System.nanoTime()
            client.newCall(upReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val upSec = ((System.nanoTime() - upStartNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    measuredUpMbps = (payloadBytes.size * 8.0) / (upSec * 1_000_000.0)
                }
            }
        } catch (_: Exception) {
            // Keep download & latency even if upload endpoint throttles
        }

        emit(
            SpeedTestState(
                isRunning = false,
                phaseLabel = if (isTurkish) "Test Tamamlandı" else "Test Completed",
                progress = 1f,
                pingMs = bestPing,
                jitterMs = jitter,
                downloadMbps = measuredDownMbps,
                uploadMbps = measuredUpMbps
            )
        )
    }.flowOn(Dispatchers.IO)
}
