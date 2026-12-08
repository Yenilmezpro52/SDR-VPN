package com.example.model

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
    ERROR
}

enum class VpnProtocol(
    val id: String,
    val displayName: String,
    val descriptionTr: String,
    val descriptionEn: String,
    val badge: String
) {
    WIREGUARD_DOH(
        id = "wg_doh",
        displayName = "SDR Turbo (DoH + TUN)",
        descriptionTr = "En düşük gecikme ve tam şifreli DNS tüneli",
        descriptionEn = "Lowest latency with full encrypted DNS tunnel",
        badge = "ÖNERİLEN"
    ),
    SECURE_DNS_ULTRA(
        id = "doh_ultra",
        displayName = "DoH Ultra (TLS 1.3)",
        descriptionTr = "HTTPS üzerinden sıfır sızıntılı DNS koruması",
        descriptionEn = "Zero-leak DNS protection over TLS 1.3",
        badge = "HIZLI"
    ),
    OPENVPN_RELAY(
        id = "openvpn_relay",
        displayName = "OpenVPN Relay",
        descriptionTr = "VPNGate genel düğüm profili destekli mod",
        descriptionEn = "VPNGate public relay profile supported mode",
        badge = "GLOBAL"
    );

    companion object {
        fun fromId(id: String?): VpnProtocol =
            entries.firstOrNull { it.id == id } ?: WIREGUARD_DOH
    }
}

enum class DnsProvider(
    val id: String,
    val displayName: String,
    val dohUrl: String,
    val primaryIp: String,
    val subtitleTr: String
) {
    CLOUDFLARE(
        id = "cloudflare",
        displayName = "Cloudflare (1.1.1.1)",
        dohUrl = "https://cloudflare-dns.com/dns-query",
        primaryIp = "1.1.1.1",
        subtitleTr = "Dünyanın en hızlı genel DNS çözümleyicisi"
    ),
    QUAD9(
        id = "quad9",
        displayName = "Quad9 (9.9.9.9)",
        dohUrl = "https://dns.quad9.net/dns-query",
        primaryIp = "9.9.9.9",
        subtitleTr = "Kötü amaçlı yazılım ve kimlik avı koruması"
    ),
    ADGUARD(
        id = "adguard",
        displayName = "AdGuard DNS",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
        primaryIp = "94.140.14.14",
        subtitleTr = "DNS düzeyinde reklam ve izleyici engelleme"
    ),
    GOOGLE(
        id = "google",
        displayName = "Google (8.8.8.8)",
        dohUrl = "https://dns.google/dns-query",
        primaryIp = "8.8.8.8",
        subtitleTr = "Yüksek erişilebilirlikli Anycast DNS"
    );

    companion object {
        fun fromId(id: String?): DnsProvider =
            entries.firstOrNull { it.id == id } ?: CLOUDFLARE
    }
}

enum class RegionFilter(val labelTr: String, val labelEn: String) {
    ALL("Tümü", "All"),
    EUROPE("Avrupa", "Europe"),
    AMERICAS("Amerika", "Americas"),
    ASIA_PACIFIC("Asya-Pasifik", "Asia-Pacific"),
    MIDDLE_EAST_AFRICA("Orta Doğu & Afrika", "Middle East & Africa"),
    FAVORITES("Favoriler", "Favorites")
}

data class VpnServer(
    val id: String,
    val countryCode: String,
    val countryNameTr: String,
    val countryNameEn: String,
    val city: String,
    val region: RegionFilter,
    val hostIp: String,
    val port: Int = 443,
    val pingMs: Int? = null,
    val bandwidthMbps: Double = 1000.0,
    val activeSessions: Int = 0,
    val isLiveRelay: Boolean = false,
    val openVpnConfigBase64: String? = null,
    val isFavorite: Boolean = false
) {
    val flagEmoji: String
        get() = countryCodeToFlagEmoji(countryCode)
}

data class TunnelTelemetry(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val activeServer: VpnServer? = null,
    val activeProtocol: VpnProtocol = VpnProtocol.WIREGUARD_DOH,
    val activeDns: DnsProvider = DnsProvider.CLOUDFLARE,
    val connectedSinceMillis: Long? = null,
    val elapsedSeconds: Long = 0L,
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val totalDownloadBytes: Long = 0L,
    val totalUploadBytes: Long = 0L,
    val encryptedDnsQueriesCount: Long = 0L,
    val publicIp: String? = null,
    val publicCountry: String? = null,
    val ispName: String? = null,
    val errorMessage: String? = null
)

data class SpeedTestState(
    val isRunning: Boolean = false,
    val phaseLabel: String = "",
    val progress: Float = 0f,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val error: String? = null
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val isExcluded: Boolean
)

fun countryCodeToFlagEmoji(countryCode: String): String {
    val clean = countryCode.trim().uppercase()
    if (clean.length != 2 || !clean.all { it in 'A'..'Z' }) return "\uD83C\uDF10"
    val firstChar = Character.codePointAt(clean, 0) - 0x41 + 0x1F1E6
    val secondChar = Character.codePointAt(clean, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(firstChar)) + String(Character.toChars(secondChar))
}
