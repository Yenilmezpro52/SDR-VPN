package com.example.ui

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CountryCatalog
import com.example.data.PreferencesRepository
import com.example.data.ThemeMode
import com.example.data.UserVpnPreferences
import com.example.data.VpnNetworkRepository
import com.example.model.ConnectionStatus
import com.example.model.DnsProvider
import com.example.model.InstalledAppInfo
import com.example.model.RegionFilter
import com.example.model.SpeedTestState
import com.example.model.TunnelTelemetry
import com.example.model.VpnProtocol
import com.example.model.VpnServer
import com.example.vpn.SdrVpnService
import com.example.vpn.VpnTunnelStateHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ServersUiState(
    val servers: List<VpnServer> = emptyList(),
    val searchQuery: String = "",
    val selectedRegion: RegionFilter = RegionFilter.ALL,
    val isRefreshing: Boolean = false,
    val liveRelayCount: Int = 0,
    val lastRefreshError: String? = null
)

class SdrVpnViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val networkRepo = VpnNetworkRepository()

    val telemetry: StateFlow<TunnelTelemetry> = VpnTunnelStateHolder.telemetry

    val preferences: StateFlow<UserVpnPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserVpnPreferences()
    )

    private val _allServers = MutableStateFlow(CountryCatalog.defaultServers())
    private val _searchQuery = MutableStateFlow("")
    private val _selectedRegion = MutableStateFlow(RegionFilter.ALL)
    private val _isRefreshingServers = MutableStateFlow(false)
    private val _serverRefreshError = MutableStateFlow<String?>(null)

    val serversUiState: StateFlow<ServersUiState> = combine(
        _allServers,
        _searchQuery,
        _selectedRegion,
        _isRefreshingServers,
        _serverRefreshError,
        preferences
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val servers = values[0] as List<VpnServer>
        val query = values[1] as String
        val region = values[2] as RegionFilter
        val refreshing = values[3] as Boolean
        val error = values[4] as String?
        val prefs = values[5] as UserVpnPreferences

        val withFavorites = servers.map { s ->
            s.copy(isFavorite = s.countryCode in prefs.favoriteCountryCodes)
        }

        val filtered = withFavorites.filter { server ->
            val matchesRegion = when (region) {
                RegionFilter.ALL -> true
                RegionFilter.FAVORITES -> server.isFavorite
                else -> server.region == region
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                server.countryNameTr.lowercase().contains(q) ||
                server.countryNameEn.lowercase().contains(q) ||
                server.city.lowercase().contains(q) ||
                server.countryCode.lowercase().contains(q)
            matchesRegion && matchesQuery
        }.sortedWith(
            compareByDescending<VpnServer> { it.isFavorite }
                .thenByDescending { it.isLiveRelay }
                .thenBy { it.pingMs ?: Int.MAX_VALUE }
        )

        ServersUiState(
            servers = filtered,
            searchQuery = query,
            selectedRegion = region,
            isRefreshing = refreshing,
            liveRelayCount = withFavorites.count { it.isLiveRelay },
            lastRefreshError = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ServersUiState()
    )

    val selectedServer: StateFlow<VpnServer> = combine(_allServers, preferences) { servers, prefs ->
        val favs = prefs.favoriteCountryCodes
        val matched = servers.firstOrNull { it.countryCode == prefs.selectedCountryCode }
            ?: servers.firstOrNull()
            ?: CountryCatalog.defaultServers(favs).first()
        matched.copy(isFavorite = matched.countryCode in favs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CountryCatalog.defaultServers().first()
    )

    private val _speedTestState = MutableStateFlow(SpeedTestState())
    val speedTestState: StateFlow<SpeedTestState> = _speedTestState.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = combine(
        _installedApps,
        preferences
    ) { apps, prefs ->
        apps.map { it.copy(isExcluded = it.packageName in prefs.excludedPackages) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _pendingServerToConnect = MutableStateFlow<VpnServer?>(null)
    private var speedTestJob: Job? = null

    init {
        refreshServers(measurePings = true)
        refreshPublicIp()
        loadInstalledApps()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectRegionFilter(region: RegionFilter) {
        _selectedRegion.value = region
    }

    fun refreshServers(measurePings: Boolean = true) {
        if (_isRefreshingServers.value) return
        viewModelScope.launch {
            _isRefreshingServers.value = true
            _serverRefreshError.value = null
            val favs = preferences.value.favoriteCountryCodes
            val result = networkRepo.fetchMergedGlobalServers(favs)
            val baseList = result.getOrElse {
                _serverRefreshError.value = if (preferences.value.languageCode == "tr") {
                    "Canlı düğüm listesi alınamadı, küresel DNS uçları gösteriliyor."
                } else {
                    "Could not fetch live relay feed; showing global edge nodes."
                }
                CountryCatalog.defaultServers(favs)
            }
            _allServers.value = baseList

            if (measurePings) {
                // Measure top 20 candidates immediately so users see real ping ms quickly
                val topSlice = baseList.take(20)
                val measuredTop = networkRepo.measurePingsBatch(topSlice)
                val byId = measuredTop.associateBy { it.id }
                _allServers.value = baseList.map { byId[it.id] ?: it }
            }
            _isRefreshingServers.value = false
        }
    }

    fun refreshPublicIp() {
        viewModelScope.launch {
            val info = networkRepo.fetchPublicNetworkInfo()
            if (info != null) {
                VpnTunnelStateHolder.updatePublicNetworkInfo(info.ip, info.country, info.isp)
            }
        }
    }

    fun selectServerAndPrepareConnect(
        server: VpnServer,
        onNeedPermission: (Intent) -> Unit
    ) {
        viewModelScope.launch {
            prefsRepo.setSelectedCountryCode(server.countryCode)
            initiateVpnConnection(server, onNeedPermission)
        }
    }

    fun selectServerOnly(server: VpnServer) {
        viewModelScope.launch {
            prefsRepo.setSelectedCountryCode(server.countryCode)
        }
    }

    fun toggleVpnConnection(onNeedPermission: (Intent) -> Unit) {
        val status = telemetry.value.status
        if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING) {
            disconnectVpn()
        } else {
            initiateVpnConnection(selectedServer.value, onNeedPermission)
        }
    }

    fun connectFastestServer(onNeedPermission: (Intent) -> Unit) {
        val list = _allServers.value
        val fastest = list.filter { it.pingMs != null }.minByOrNull { it.pingMs!! }
            ?: list.firstOrNull { it.isLiveRelay }
            ?: selectedServer.value
        selectServerAndPrepareConnect(fastest, onNeedPermission)
    }

    private fun initiateVpnConnection(
        server: VpnServer,
        onNeedPermission: (Intent) -> Unit
    ) {
        val app = getApplication<Application>()
        val prepareIntent = VpnService.prepare(app)
        if (prepareIntent != null) {
            _pendingServerToConnect.value = server
            onNeedPermission(prepareIntent)
        } else {
            startSdrVpnService(server)
        }
    }

    fun onVpnPermissionResult(granted: Boolean) {
        val targetServer = _pendingServerToConnect.value ?: selectedServer.value
        _pendingServerToConnect.value = null
        if (granted) {
            startSdrVpnService(targetServer)
        } else {
            VpnTunnelStateHolder.setDisconnected(
                if (preferences.value.languageCode == "tr") {
                    "VPN bağlantısı için sistem izni gerekli."
                } else {
                    "System VPN permission is required to connect."
                }
            )
        }
    }

    private fun startSdrVpnService(server: VpnServer) {
        val prefs = preferences.value
        SdrVpnService.startConnect(
            context = getApplication(),
            server = server,
            protocol = prefs.protocol,
            dnsProvider = prefs.dnsProvider,
            excludedPackages = prefs.excludedPackages
        )
        refreshPublicIp()
    }

    fun disconnectVpn() {
        SdrVpnService.stopTunnel(getApplication())
        refreshPublicIp()
    }

    fun toggleFavorite(countryCode: String) {
        viewModelScope.launch {
            prefsRepo.toggleFavorite(countryCode)
        }
    }

    fun setProtocol(protocol: VpnProtocol) {
        viewModelScope.launch {
            prefsRepo.setProtocol(protocol)
        }
    }

    fun setDnsProvider(provider: DnsProvider) {
        viewModelScope.launch {
            prefsRepo.setDnsProvider(provider)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setLanguageCode(lang: String) {
        viewModelScope.launch {
            prefsRepo.setLanguageCode(lang)
        }
    }

    fun toggleExcludedApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.toggleExcludedApp(packageName)
        }
    }

    fun wipeAllPreferences() {
        viewModelScope.launch {
            prefsRepo.resetAllPreferences()
        }
    }

    fun startSpeedTest() {
        if (_speedTestState.value.isRunning) return
        speedTestJob?.cancel()
        speedTestJob = viewModelScope.launch {
            val isTr = preferences.value.languageCode == "tr"
            networkRepo.runSpeedTest(isTr).collectLatest { state ->
                _speedTestState.value = state
            }
        }
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                val pm = getApplication<Application>().packageManager
                val selfPkg = getApplication<Application>().packageName
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                val excluded = preferences.value.excludedPackages
                resolveInfos
                    .mapNotNull { info ->
                        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                        if (pkg == selfPkg) return@mapNotNull null
                        val label = info.loadLabel(pm)?.toString() ?: pkg
                        InstalledAppInfo(
                            packageName = pkg,
                            appName = label,
                            isExcluded = pkg in excluded
                        )
                    }
                    .distinctBy { it.packageName }
                    .sortedBy { it.appName.lowercase() }
            }
            _installedApps.value = apps
        }
    }
}
