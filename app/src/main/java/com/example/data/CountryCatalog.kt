package com.example.data

import com.example.model.RegionFilter
import com.example.model.VpnServer

/**
 * Comprehensive global country catalog covering every continent so users can
 * browse, search, and connect across global regions, enriched with live VPNGate
 * relay telemetry whenever volunteer relay nodes are online.
 */
object CountryCatalog {

    private data class CountryMeta(
        val code: String,
        val nameTr: String,
        val nameEn: String,
        val city: String,
        val region: RegionFilter,
        val edgeIp: String
    )

    private val countries = listOf(
        // Europe
        CountryMeta("TR", "Türkiye", "Turkey", "İstanbul", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("DE", "Almanya", "Germany", "Frankfurt", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("NL", "Hollanda", "Netherlands", "Amsterdam", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("GB", "Birleşik Krallık", "United Kingdom", "Londra", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("FR", "Fransa", "France", "Paris", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("CH", "İsviçre", "Switzerland", "Zürih", RegionFilter.EUROPE, "9.9.9.9"),
        CountryMeta("SE", "İsveç", "Sweden", "Stockholm", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("NO", "Norveç", "Norway", "Oslo", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("FI", "Finlandiya", "Finland", "Helsinki", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("DK", "Danimarka", "Denmark", "Kopenhag", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("IT", "İtalya", "Italy", "Milano", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("ES", "İspanya", "Spain", "Madrid", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("PT", "Portekiz", "Portugal", "Lizbon", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("AT", "Avusturya", "Austria", "Viyana", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("BE", "Belçika", "Belgium", "Brüksel", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("PL", "Polonya", "Poland", "Varşova", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("CZ", "Çekya", "Czechia", "Prag", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("IE", "İrlanda", "Ireland", "Dublin", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("RO", "Romanya", "Romania", "Bükreş", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("BG", "Bulgaristan", "Bulgaria", "Sofya", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("GR", "Yunanistan", "Greece", "Atina", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("HU", "Macaristan", "Hungary", "Budapeşte", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("UA", "Ukrayna", "Ukraine", "Kiev", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("IS", "İzlanda", "Iceland", "Reykjavik", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("LU", "Lüksemburg", "Luxembourg", "Lüksemburg", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("RS", "Sırbistan", "Serbia", "Belgrad", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("HR", "Hırvatistan", "Croatia", "Zagreb", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("SK", "Slovakya", "Slovakia", "Bratislava", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("EE", "Estonya", "Estonia", "Tallinn", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("LV", "Letonya", "Latvia", "Riga", RegionFilter.EUROPE, "1.1.1.1"),
        CountryMeta("LT", "Litvanya", "Lithuania", "Vilnius", RegionFilter.EUROPE, "1.1.1.1"),

        // Americas
        CountryMeta("US", "Amerika Birleşik Devletleri", "United States", "New York", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("CA", "Kanada", "Canada", "Toronto", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("BR", "Brezilya", "Brazil", "São Paulo", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("MX", "Meksika", "Mexico", "Meksiko", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("AR", "Arjantin", "Argentina", "Buenos Aires", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("CL", "Şili", "Chile", "Santiago", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("CO", "Kolombiya", "Colombia", "Bogotá", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("PE", "Peru", "Peru", "Lima", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("CR", "Kosta Rika", "Costa Rica", "San José", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("PA", "Panama", "Panama", "Panama City", RegionFilter.AMERICAS, "1.1.1.1"),
        CountryMeta("UY", "Uruguay", "Uruguay", "Montevideo", RegionFilter.AMERICAS, "1.1.1.1"),

        // Asia-Pacific
        CountryMeta("JP", "Japonya", "Japan", "Tokyo", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("KR", "Güney Kore", "South Korea", "Seul", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("SG", "Singapur", "Singapore", "Singapur", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("IN", "Hindistan", "India", "Mumbai", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("AU", "Avustralya", "Australia", "Sidney", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("HK", "Hong Kong", "Hong Kong", "Hong Kong", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("TW", "Tayvan", "Taiwan", "Taipei", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("ID", "Endonezya", "Indonesia", "Cakarta", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("TH", "Tayland", "Thailand", "Bangkok", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("VN", "Vietnam", "Vietnam", "Ho Chi Minh", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("MY", "Malezya", "Malaysia", "Kuala Lumpur", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("PH", "Filipinler", "Philippines", "Manila", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("NZ", "Yeni Zelanda", "New Zealand", "Auckland", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("PK", "Pakistan", "Pakistan", "Karaçi", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),
        CountryMeta("KZ", "Kazakistan", "Kazakhstan", "Almatı", RegionFilter.ASIA_PACIFIC, "1.1.1.1"),

        // Middle East & Africa
        CountryMeta("AZ", "Azerbaycan", "Azerbaijan", "Bakü", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("AE", "Birleşik Arap Emirlikleri", "United Arab Emirates", "Dubai", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("SA", "Suudi Arabistan", "Saudi Arabia", "Riyad", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("QA", "Katar", "Qatar", "Doha", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("IL", "İsrail", "Israel", "Tel Aviv", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("JO", "Ürdün", "Jordan", "Amman", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("GE", "Gürcistan", "Georgia", "Tiflis", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("ZA", "Güney Afrika", "South Africa", "Johannesburg", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("EG", "Mısır", "Egypt", "Kahire", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("MA", "Fas", "Morocco", "Kazablanka", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("KE", "Kenya", "Kenya", "Nairobi", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("NG", "Nijerya", "Nigeria", "Lagos", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1"),
        CountryMeta("TN", "Tunus", "Tunisia", "Tunus", RegionFilter.MIDDLE_EAST_AFRICA, "1.1.1.1")
    )

    private val metaByCode = countries.associateBy { it.code }

    fun defaultServers(favorites: Set<String> = emptySet()): List<VpnServer> {
        return countries.map { meta ->
            VpnServer(
                id = "edge_${meta.code.lowercase()}",
                countryCode = meta.code,
                countryNameTr = meta.nameTr,
                countryNameEn = meta.nameEn,
                city = meta.city,
                region = meta.region,
                hostIp = meta.edgeIp,
                port = 443,
                pingMs = null,
                bandwidthMbps = 1000.0,
                activeSessions = 0,
                isLiveRelay = false,
                openVpnConfigBase64 = null,
                isFavorite = meta.code in favorites
            )
        }
    }

    fun resolveMetaForCode(code: String, fallbackName: String): Triple<String, String, RegionFilter> {
        val meta = metaByCode[code.uppercase()]
        return if (meta != null) {
            Triple(meta.nameTr, meta.nameEn, meta.region)
        } else {
            Triple(fallbackName, fallbackName, RegionFilter.ALL)
        }
    }
}
