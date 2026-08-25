package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AlertEntity
import com.example.data.local.entity.CustomDeviceAliasEntity
import com.example.data.local.entity.DiscoveredDeviceEntity
import com.example.data.local.entity.ScanHistoryEntity
import com.example.data.repository.NetworkScannerRepository
import com.example.network.ConnectivityTester
import com.example.network.DnsLookupTool
import com.example.network.NetworkUtils
import com.example.network.PingTool
import com.example.network.ServiceScanner
import com.example.network.WifiQrUtil
import com.example.network.model.ConnectivityCheckResult
import com.example.network.model.DnsLookupResult
import com.example.network.model.NetworkStateInfo
import com.example.network.model.PingResult
import com.example.network.model.ScannedHost
import com.example.network.model.ServicePortInfo
import com.example.network.model.WifiQrDetails
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.InetAddress

sealed interface ScanUiState {
    object Idle : ScanUiState
    data class Scanning(
        val processedCount: Int,
        val totalCount: Int,
        val currentIp: String,
        val foundHosts: List<ScannedHost>
    ) : ScanUiState
    data class Completed(
        val scanId: Long,
        val deviceCount: Int,
        val newDeviceCount: Int,
        val durationMs: Long,
        val networkSubnet: String,
        val devices: List<DiscoveredDeviceEntity>
    ) : ScanUiState
    data class Cancelled(val foundCount: Int) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

data class ServiceScanState(
    val isScanning: Boolean = false,
    val ports: List<ServicePortInfo> = emptyList(),
    val error: String? = null
)

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: NetworkScannerRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = NetworkScannerRepository(db.networkDao())
    }

    // Network State
    private val _networkInfo = MutableStateFlow(NetworkUtils.getNetworkInfo(getApplication()))
    val networkInfo: StateFlow<NetworkStateInfo> = _networkInfo.asStateFlow()

    // Scan Execution State
    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    // Active/Current View Devices
    private val _currentDevices = MutableStateFlow<List<DiscoveredDeviceEntity>>(emptyList())
    val currentDevices: StateFlow<List<DiscoveredDeviceEntity>> = _currentDevices.asStateFlow()

    // Selected device for details
    private val _selectedDevice = MutableStateFlow<DiscoveredDeviceEntity?>(null)
    val selectedDevice: StateFlow<DiscoveredDeviceEntity?> = _selectedDevice.asStateFlow()

    // Alias map for quick lookup
    val allAliases: StateFlow<List<CustomDeviceAliasEntity>> = repository.allAliases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Alerts
    val alerts: StateFlow<List<AlertEntity>> = repository.allAlerts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadAlertsCount: StateFlow<Int> = repository.unreadAlertsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Service Port Scan
    private val _serviceScanState = MutableStateFlow(ServiceScanState())
    val serviceScanState: StateFlow<ServiceScanState> = _serviceScanState.asStateFlow()

    // Single Device Ping Latency
    private val _pingLatency = MutableStateFlow<Long?>(null)
    val pingLatency: StateFlow<Long?> = _pingLatency.asStateFlow()

    private val _isPinging = MutableStateFlow(false)
    val isPinging: StateFlow<Boolean> = _isPinging.asStateFlow()

    // Diagnostics / Tools States
    private val _pingToolResult = MutableStateFlow(PingResult(targetHost = "", isReachable = false))
    val pingToolResult: StateFlow<PingResult> = _pingToolResult.asStateFlow()

    private val _dnsLookupResult = MutableStateFlow(DnsLookupResult(domain = ""))
    val dnsLookupResult: StateFlow<DnsLookupResult> = _dnsLookupResult.asStateFlow()

    private val _connectivityResult = MutableStateFlow(ConnectivityCheckResult())
    val connectivityResult: StateFlow<ConnectivityCheckResult> = _connectivityResult.asStateFlow()

    // Wi-Fi Details / QR State
    private val _wifiPasswordManual = MutableStateFlow("")
    val wifiPasswordManual: StateFlow<String> = _wifiPasswordManual.asStateFlow()

    // Scanned Wi-Fi result from QR Tool
    private val _scannedWifiQr = MutableStateFlow<WifiQrDetails?>(null)
    val scannedWifiQr: StateFlow<WifiQrDetails?> = _scannedWifiQr.asStateFlow()

    // Scan History Flow
    val scanHistory: StateFlow<List<ScanHistoryEntity>> = repository.allScans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestScan: StateFlow<ScanHistoryEntity?> = repository.latestScan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // App Settings
    private val _themeMode = MutableStateFlow("DARK") // "DARK", "LIGHT", "SYSTEM"
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _scanTimeoutMs = MutableStateFlow(500)
    val scanTimeoutMs: StateFlow<Int> = _scanTimeoutMs.asStateFlow()

    private val _concurrency = MutableStateFlow(30)
    val concurrency: StateFlow<Int> = _concurrency.asStateFlow()

    // Network Monitoring
    private val _isMonitoringEnabled = MutableStateFlow(false)
    val isMonitoringEnabled: StateFlow<Boolean> = _isMonitoringEnabled.asStateFlow()

    private val _monitoringIntervalMinutes = MutableStateFlow(5)
    val monitoringIntervalMinutes: StateFlow<Int> = _monitoringIntervalMinutes.asStateFlow()

    // Alert settings toggles
    private val _alertNewDevice = MutableStateFlow(true)
    val alertNewDevice: StateFlow<Boolean> = _alertNewDevice.asStateFlow()

    private val _alertDeviceOffline = MutableStateFlow(false)
    val alertDeviceOffline: StateFlow<Boolean> = _alertDeviceOffline.asStateFlow()

    private val _alertDeviceOnline = MutableStateFlow(false)
    val alertDeviceOnline: StateFlow<Boolean> = _alertDeviceOnline.asStateFlow()

    private val _alertNetworkChange = MutableStateFlow(true)
    val alertNetworkChange: StateFlow<Boolean> = _alertNetworkChange.asStateFlow()

    private var scanJob: Job? = null
    private var serviceScanJob: Job? = null
    private var pingToolJob: Job? = null
    private var dnsJob: Job? = null
    private var connectivityJob: Job? = null
    private var monitoringJob: Job? = null

    init {
        refreshNetworkInfo()
        loadLatestDevices()
    }

    fun refreshNetworkInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            val prevSsid = _networkInfo.value.wifiSsid
            val prevSubnet = _networkInfo.value.subnetCidr

            val info = NetworkUtils.getNetworkInfo(getApplication())
            val (inetOk, inetLat) = NetworkUtils.checkInternetConnectivity()
            val updated = info.copy(isInternetReachable = inetOk, internetLatencyMs = inetLat)
            _networkInfo.value = updated

            // Check if network changed
            if (_alertNetworkChange.value && prevSsid != null && (prevSsid != updated.wifiSsid || prevSubnet != updated.subnetCidr)) {
                repository.insertAlert(
                    AlertEntity(
                        type = "NETWORK_CHANGE",
                        title = "Network Configuration Changed",
                        message = "Connected to ${updated.wifiSsid ?: "new network"} (${updated.subnetCidr})"
                    )
                )
            }
        }
    }

    private fun loadLatestDevices() {
        viewModelScope.launch(Dispatchers.IO) {
            val scans = repository.getRecentTwoScans()
            if (scans.isNotEmpty()) {
                val latest = scans.first()
                val devices = repository.getDevicesForScanSync(latest.id)
                _currentDevices.value = devices
            }
        }
    }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
    }

    fun setScanTimeoutMs(timeout: Int) {
        _scanTimeoutMs.value = timeout
    }

    fun setConcurrency(concurrency: Int) {
        _concurrency.value = concurrency
    }

    fun toggleMonitoring(enabled: Boolean) {
        _isMonitoringEnabled.value = enabled
        if (enabled) {
            startMonitoringLoop()
        } else {
            monitoringJob?.cancel()
        }
    }

    fun setMonitoringInterval(minutes: Int) {
        _monitoringIntervalMinutes.value = minutes
    }

    fun setAlertNewDevice(enabled: Boolean) { _alertNewDevice.value = enabled }
    fun setAlertDeviceOffline(enabled: Boolean) { _alertDeviceOffline.value = enabled }
    fun setAlertDeviceOnline(enabled: Boolean) { _alertDeviceOnline.value = enabled }
    fun setAlertNetworkChange(enabled: Boolean) { _alertNetworkChange.value = enabled }

    private fun startMonitoringLoop() {
        monitoringJob?.cancel()
        monitoringJob = viewModelScope.launch(Dispatchers.IO) {
            while (_isMonitoringEnabled.value) {
                delay(_monitoringIntervalMinutes.value * 60 * 1000L)
                if (!_isMonitoringEnabled.value) break
                refreshNetworkInfo()
            }
        }
    }

    /**
     * Initiates the local subnet discovery scan.
     */
    fun startScan() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch(Dispatchers.IO) {
            val netInfo = NetworkUtils.getNetworkInfo(getApplication())
            val (inetOk, inetLat) = NetworkUtils.checkInternetConnectivity()
            val fullNetInfo = netInfo.copy(isInternetReachable = inetOk, internetLatencyMs = inetLat)
            _networkInfo.value = fullNetInfo

            if (!fullNetInfo.isConnected && fullNetInfo.localIp == "127.0.0.1") {
                _scanState.value = ScanUiState.Error("No active Wi-Fi/network connection.")
                return@launch
            }

            val startTime = System.currentTimeMillis()
            val hostIps = NetworkUtils.getSubnetHosts(
                baseIp = fullNetInfo.baseIp,
                prefixLength = fullNetInfo.prefixLength,
                localIp = fullNetInfo.localIp
            )

            if (hostIps.isEmpty()) {
                _scanState.value = ScanUiState.Error("Invalid subnet range or no local network found.")
                return@launch
            }

            val totalHosts = hostIps.size
            val foundHosts = mutableListOf<ScannedHost>()
            var processed = 0

            _scanState.value = ScanUiState.Scanning(
                processedCount = 0,
                totalCount = totalHosts,
                currentIp = hostIps.first(),
                foundHosts = emptyList()
            )

            val existingAliases = repository.getAllCustomAliasesSync().associateBy { it.deviceKey }
            val arpTable = NetworkUtils.readArpTable()
            val semaphore = Semaphore(_concurrency.value.coerceIn(10, 60))
            val timeout = _scanTimeoutMs.value

            try {
                val jobs = hostIps.map { ip ->
                    launch {
                        semaphore.withPermit {
                            val isSelf = (ip == fullNetInfo.localIp)
                            val host = NetworkUtils.probeHost(
                                targetIp = ip,
                                isSelf = isSelf,
                                gatewayIp = fullNetInfo.gatewayIp,
                                timeoutMs = timeout,
                                arpTable = arpTable
                            )

                            synchronized(foundHosts) {
                                processed++
                                if (host != null) {
                                    val key = if (host.macAddress != "Unavailable") host.macAddress else host.ipAddress
                                    val isNew = !existingAliases.containsKey(key) && !existingAliases.containsKey(host.ipAddress)
                                    val enriched = host.copy(isNew = isNew)
                                    foundHosts.add(enriched)
                                }
                                _scanState.value = ScanUiState.Scanning(
                                    processedCount = processed,
                                    totalCount = totalHosts,
                                    currentIp = ip,
                                    foundHosts = foundHosts.toList()
                                )
                            }
                        }
                    }
                }

                jobs.forEach { it.join() }

                val durationMs = System.currentTimeMillis() - startTime

                // Determine new devices
                var newDeviceCount = 0
                val deviceEntities = foundHosts.map { host ->
                    val aliasKey = if (host.macAddress != "Unavailable") host.macAddress else host.ipAddress
                    val meta = repository.registerDeviceDiscovery(aliasKey, host.ipAddress)
                    val isNew = host.isNew

                    if (isNew) {
                        newDeviceCount++
                        if (_alertNewDevice.value) {
                            repository.insertAlert(
                                AlertEntity(
                                    type = "NEW_DEVICE",
                                    title = "New Device Detected",
                                    message = "${meta.customName ?: host.hostname.takeIf { it != "Unavailable" } ?: host.ipAddress} appeared on your network.",
                                    deviceIp = host.ipAddress,
                                    deviceName = meta.customName ?: host.manufacturer.takeIf { it != "Unavailable" }
                                )
                            )
                        }
                    }

                    DiscoveredDeviceEntity(
                        scanHistoryId = 0L, // Will set below
                        ipAddress = host.ipAddress,
                        macAddress = host.macAddress,
                        hostname = host.hostname,
                        manufacturer = host.manufacturer,
                        customName = meta.customName,
                        status = if (host.isOnline) "Online" else "Offline",
                        responseTimeMs = host.responseTimeMs,
                        deviceType = host.deviceType,
                        firstSeen = meta.firstSeen,
                        lastSeen = System.currentTimeMillis(),
                        isTrusted = meta.isTrusted,
                        isNewDevice = isNew,
                        notes = meta.notes,
                        timesDetected = meta.timesSeen,
                        previousIps = meta.previousIps
                    )
                }

                // Persist Scan History
                val scanHistoryEntity = ScanHistoryEntity(
                    networkSubnet = fullNetInfo.subnetCidr,
                    gateway = fullNetInfo.gatewayIp,
                    localIp = fullNetInfo.localIp,
                    wifiSsid = fullNetInfo.wifiSsid,
                    startedAt = startTime,
                    completedAt = System.currentTimeMillis(),
                    deviceCount = deviceEntities.size,
                    newDeviceCount = newDeviceCount,
                    durationMs = durationMs
                )

                val scanId = repository.insertScanHistory(scanHistoryEntity)

                val finalEntities = deviceEntities.map { it.copy(scanHistoryId = scanId) }
                repository.insertDevices(finalEntities)
                _currentDevices.value = finalEntities

                _scanState.value = ScanUiState.Completed(
                    scanId = scanId,
                    deviceCount = finalEntities.size,
                    newDeviceCount = newDeviceCount,
                    durationMs = durationMs,
                    networkSubnet = fullNetInfo.subnetCidr,
                    devices = finalEntities
                )

            } catch (e: CancellationException) {
                _scanState.value = ScanUiState.Cancelled(foundHosts.size)
            } catch (e: Exception) {
                _scanState.value = ScanUiState.Error(e.message ?: "An unexpected error occurred during scan.")
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
    }

    fun resetScanState() {
        _scanState.value = ScanUiState.Idle
    }

    fun loadDevicesForScan(scanId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val devices = repository.getDevicesForScanSync(scanId)
            _currentDevices.value = devices
        }
    }

    fun selectDevice(device: DiscoveredDeviceEntity) {
        _selectedDevice.value = device
        _pingLatency.value = null
        _serviceScanState.value = ServiceScanState()
    }

    fun selectDeviceById(deviceId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val dev = repository.getDeviceById(deviceId)
            _selectedDevice.value = dev
            _pingLatency.value = null
            _serviceScanState.value = ServiceScanState()
        }
    }

    fun updateDeviceCustomName(device: DiscoveredDeviceEntity, customName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val key = if (device.macAddress != "Unavailable" && device.macAddress.isNotBlank()) {
                device.macAddress
            } else {
                device.ipAddress
            }
            repository.setCustomDeviceName(key, customName, device.id)

            val updated = device.copy(customName = customName.ifBlank { null })
            _selectedDevice.value = updated

            _currentDevices.value = _currentDevices.value.map {
                if (it.id == device.id || (it.macAddress != "Unavailable" && it.macAddress == device.macAddress) || it.ipAddress == device.ipAddress) {
                    it.copy(customName = customName.ifBlank { null })
                } else it
            }
        }
    }

    fun toggleDeviceTrusted(device: DiscoveredDeviceEntity, isTrusted: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val key = if (device.macAddress != "Unavailable" && device.macAddress.isNotBlank()) {
                device.macAddress
            } else {
                device.ipAddress
            }
            repository.toggleTrustedDevice(key, isTrusted, device.id)

            val updated = device.copy(isTrusted = isTrusted)
            _selectedDevice.value = updated

            _currentDevices.value = _currentDevices.value.map {
                if (it.id == device.id || (it.macAddress != "Unavailable" && it.macAddress == device.macAddress) || it.ipAddress == device.ipAddress) {
                    it.copy(isTrusted = isTrusted)
                } else it
            }
        }
    }

    fun updateDeviceNotes(device: DiscoveredDeviceEntity, notes: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val key = if (device.macAddress != "Unavailable" && device.macAddress.isNotBlank()) {
                device.macAddress
            } else {
                device.ipAddress
            }
            repository.updateDeviceNotes(key, notes, device.id)

            val updated = device.copy(notes = notes?.ifBlank { null })
            _selectedDevice.value = updated

            _currentDevices.value = _currentDevices.value.map {
                if (it.id == device.id || (it.macAddress != "Unavailable" && it.macAddress == device.macAddress) || it.ipAddress == device.ipAddress) {
                    it.copy(notes = notes?.ifBlank { null })
                } else it
            }
        }
    }

    fun deleteDevice(deviceId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDevice(deviceId)
            _currentDevices.value = _currentDevices.value.filter { it.id != deviceId }
            if (_selectedDevice.value?.id == deviceId) {
                _selectedDevice.value = null
            }
        }
    }

    fun deleteScan(scanId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteScan(scanId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllHistory()
            _currentDevices.value = emptyList()
        }
    }

    fun clearAllAliases() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllAliases()
        }
    }

    fun markAllAlertsAsRead() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markAllAlertsAsRead()
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllAlerts()
        }
    }

    // Ping single device for live latency test
    fun pingDevice(ipAddress: String) {
        _isPinging.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            var reachable = false
            try {
                val inet = InetAddress.getByName(ipAddress)
                reachable = inet.isReachable(1000)
            } catch (_: Exception) {}

            val elapsed = System.currentTimeMillis() - start
            _pingLatency.value = if (reachable) elapsed.coerceAtLeast(1) else -1
            _isPinging.value = false
        }
    }

    // Start Port Service Scanning for a device
    fun scanDeviceServices(ipAddress: String) {
        serviceScanJob?.cancel()
        _serviceScanState.value = ServiceScanState(isScanning = true, ports = emptyList())

        serviceScanJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val scannedPorts = mutableListOf<ServicePortInfo>()
                ServiceScanner.scanTargetServices(
                    targetIp = ipAddress,
                    timeoutMs = 750,
                    onPortScanned = { portInfo ->
                        synchronized(scannedPorts) {
                            scannedPorts.add(portInfo)
                            _serviceScanState.value = ServiceScanState(
                                isScanning = true,
                                ports = scannedPorts.sortedBy { it.port }
                            )
                        }
                    }
                )
                _serviceScanState.value = ServiceScanState(
                    isScanning = false,
                    ports = scannedPorts.sortedBy { it.port }
                )
            } catch (e: Exception) {
                _serviceScanState.value = ServiceScanState(
                    isScanning = false,
                    error = e.message ?: "Failed to scan services."
                )
            }
        }
    }

    fun cancelServiceScan() {
        serviceScanJob?.cancel()
        _serviceScanState.value = _serviceScanState.value.copy(isScanning = false)
    }

    // Ping Diagnostic Tool
    fun runPingTool(host: String, packetCount: Int = 4) {
        pingToolJob?.cancel()
        _pingToolResult.value = PingResult(targetHost = host, isReachable = false, isExecuting = true)
        pingToolJob = viewModelScope.launch(Dispatchers.IO) {
            val res = PingTool.executePing(
                host = host,
                packetCount = packetCount,
                timeoutMs = 1000,
                onProgress = { progress ->
                    _pingToolResult.value = progress
                }
            )
            _pingToolResult.value = res
        }
    }

    // DNS Lookup Diagnostic Tool
    fun runDnsLookup(domain: String) {
        dnsJob?.cancel()
        _dnsLookupResult.value = DnsLookupResult(domain = domain, isExecuting = true)
        dnsJob = viewModelScope.launch(Dispatchers.IO) {
            val res = DnsLookupTool.lookup(domain)
            _dnsLookupResult.value = res
        }
    }

    // 4-Stage Connectivity Check
    fun runConnectivityCheck() {
        connectivityJob?.cancel()
        _connectivityResult.value = ConnectivityCheckResult(isRunning = true)
        connectivityJob = viewModelScope.launch(Dispatchers.IO) {
            val res = ConnectivityTester.runDiagnostic(getApplication())
            _connectivityResult.value = res
        }
    }

    // Wi-Fi Password manual setting
    fun setWifiPasswordManual(password: String) {
        _wifiPasswordManual.value = password
    }

    // Scanned Wi-Fi QR Code handling
    fun setScannedWifiQr(details: WifiQrDetails?) {
        _scannedWifiQr.value = details
    }

    fun parseScannedQrString(raw: String): WifiQrDetails? {
        val parsed = WifiQrUtil.parseWifiQrString(raw)
        _scannedWifiQr.value = parsed
        return parsed
    }
}
