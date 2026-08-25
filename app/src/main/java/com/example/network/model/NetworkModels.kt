package com.example.network.model

/**
 * Snapshot of current active network interface, Wi-Fi, and subnet configuration.
 */
data class NetworkStateInfo(
    val isConnected: Boolean,
    val connectionType: String, // "Wi-Fi", "Ethernet", "Cellular", "None"
    val wifiSsid: String?,
    val signalStrengthDbm: Int? = null,
    val signalLevel: String = "Unavailable", // "Strong", "Good", "Moderate", "Weak", "Unavailable"
    val frequencyMhz: Int? = null,
    val frequencyBand: String = "Unavailable", // "2.4 GHz", "5 GHz", "6 GHz", "Unavailable"
    val localIp: String,
    val gatewayIp: String,
    val subnetMask: String = "255.255.255.0",
    val subnetCidr: String,
    val baseIp: String,
    val prefixLength: Int,
    val hostCount: Int,
    val dnsServers: List<String> = emptyList(),
    val interfaceName: String,
    val ipv4Addresses: List<String> = emptyList(),
    val ipv6Addresses: List<String> = emptyList(),
    val isInternetReachable: Boolean = false,
    val internetLatencyMs: Long? = null
)

/**
 * Result of probing an individual host on the network.
 */
data class ScannedHost(
    val ipAddress: String,
    val macAddress: String, // E.g. "AA:BB:CC:DD:EE:FF" or "Unavailable"
    val hostname: String, // E.g. "iPhone.lan" or "Unavailable"
    val manufacturer: String, // E.g. "Apple Inc." or "Unavailable"
    val isOnline: Boolean,
    val responseTimeMs: Long,
    val deviceType: String, // "ROUTER", "PHONE", "COMPUTER", "IOT", "PRINTER", "TV", "UNKNOWN"
    val openPorts: List<Int> = emptyList(),
    val isNew: Boolean = false
)

/**
 * Open port / network service details.
 */
data class ServicePortInfo(
    val port: Int,
    val name: String,
    val description: String,
    val isOpen: Boolean,
    val banner: String? = null
)

/**
 * Diagnostic model for Ping tool.
 */
data class PingResult(
    val targetHost: String,
    val isReachable: Boolean,
    val roundTripTimes: List<Long> = emptyList(),
    val averageLatencyMs: Long = 0,
    val minLatencyMs: Long = 0,
    val maxLatencyMs: Long = 0,
    val packetLossPercent: Int = 0,
    val isExecuting: Boolean = false,
    val error: String? = null
)

/**
 * Diagnostic model for DNS Lookup tool.
 */
data class DnsRecord(
    val ip: String,
    val type: String, // "IPv4" or "IPv6"
    val hostName: String
)

data class DnsLookupResult(
    val domain: String,
    val queryTimeMs: Long = 0,
    val records: List<DnsRecord> = emptyList(),
    val canonicalHost: String? = null,
    val isExecuting: Boolean = false,
    val error: String? = null
)

/**
 * Diagnostic model for 4-Stage Connectivity Check.
 */
data class ConnectivityCheckResult(
    val wifiConnected: Boolean = false,
    val gatewayReachable: Boolean = false,
    val dnsWorking: Boolean = false,
    val internetReachable: Boolean = false,
    val gatewayLatencyMs: Long? = null,
    val dnsLatencyMs: Long? = null,
    val internetLatencyMs: Long? = null,
    val isRunning: Boolean = false,
    val message: String? = null
)

/**
 * Model for Wi-Fi QR Code generator/scanner.
 */
data class WifiQrDetails(
    val ssid: String,
    val password: String = "",
    val securityType: String = "WPA", // "WPA", "WEP", "nopass", "WPA3"
    val isHidden: Boolean = false
)
