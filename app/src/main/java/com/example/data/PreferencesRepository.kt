package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DnsProvider
import com.example.model.VpnProtocol
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sdrVpnDataStore: DataStore<Preferences> by preferencesDataStore(name = "sdr_vpn_prefs")

enum class ThemeMode(val id: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

data class UserVpnPreferences(
    val selectedCountryCode: String = "DE",
    val protocol: VpnProtocol = VpnProtocol.WIREGUARD_DOH,
    val dnsProvider: DnsProvider = DnsProvider.CLOUDFLARE,
    val favoriteCountryCodes: Set<String> = setOf("TR", "DE", "US", "JP", "NL"),
    val excludedPackages: Set<String> = emptySet(),
    val autoSelectFastest: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val languageCode: String = "tr"
)

/**
 * Stores ONLY user UI/tunnel configuration preferences.
 * Zero connection logs, zero IP history, zero DNS queries are ever persisted.
 */
class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_COUNTRY = stringPreferencesKey("selected_country")
        val PROTOCOL = stringPreferencesKey("vpn_protocol")
        val DNS_PROVIDER = stringPreferencesKey("dns_provider")
        val FAVORITES = stringSetPreferencesKey("favorite_countries")
        val EXCLUDED_APPS = stringSetPreferencesKey("excluded_apps")
        val AUTO_FASTEST = booleanPreferencesKey("auto_fastest")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val preferencesFlow: Flow<UserVpnPreferences> = context.sdrVpnDataStore.data.map { prefs ->
        UserVpnPreferences(
            selectedCountryCode = prefs[Keys.SELECTED_COUNTRY] ?: "DE",
            protocol = VpnProtocol.fromId(prefs[Keys.PROTOCOL]),
            dnsProvider = DnsProvider.fromId(prefs[Keys.DNS_PROVIDER]),
            favoriteCountryCodes = prefs[Keys.FAVORITES] ?: setOf("TR", "DE", "US", "JP", "NL"),
            excludedPackages = prefs[Keys.EXCLUDED_APPS] ?: emptySet(),
            autoSelectFastest = prefs[Keys.AUTO_FASTEST] ?: true,
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "tr"
        )
    }

    suspend fun setSelectedCountryCode(code: String) {
        context.sdrVpnDataStore.edit { it[Keys.SELECTED_COUNTRY] = code.uppercase() }
    }

    suspend fun setProtocol(protocol: VpnProtocol) {
        context.sdrVpnDataStore.edit { it[Keys.PROTOCOL] = protocol.id }
    }

    suspend fun setDnsProvider(provider: DnsProvider) {
        context.sdrVpnDataStore.edit { it[Keys.DNS_PROVIDER] = provider.id }
    }

    suspend fun toggleFavorite(countryCode: String) {
        val upper = countryCode.uppercase()
        context.sdrVpnDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: setOf("TR", "DE", "US", "JP", "NL")
            prefs[Keys.FAVORITES] = if (upper in current) current - upper else current + upper
        }
    }

    suspend fun toggleExcludedApp(packageName: String) {
        context.sdrVpnDataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_APPS] ?: emptySet()
            prefs[Keys.EXCLUDED_APPS] = if (packageName in current) current - packageName else current + packageName
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sdrVpnDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setLanguageCode(lang: String) {
        context.sdrVpnDataStore.edit { it[Keys.LANGUAGE_CODE] = lang }
    }

    suspend fun resetAllPreferences() {
        context.sdrVpnDataStore.edit { it.clear() }
    }
}
