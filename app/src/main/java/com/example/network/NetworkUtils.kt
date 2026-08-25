package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.network.model.NetworkStateInfo
import com.example.network.model.ScannedHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URL
import java.util.Locale
import kotlin.math.pow

object NetworkUtils {

    // Common probe ports to check if an IP host is active and listening
    private val PROBE_PORTS = intArrayOf(80, 443, 8080, 53, 22, 135, 139, 445, 5000, 62078, 8008, 9100)

    /**
     * Resolves the current network state, Wi-Fi details, local IPv4/IPv6 address, gateway, subnet mask, and DNS.
     */
    fun getNetworkInfo(context: Context): NetworkStateInfo {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

        var isConnected = false
        var connectionType = "None"
        var wifiSsid: String? = null
        var signalStrengthDbm: Int? = null
        var signalLevel = "Unavailable"
        var frequencyMhz: Int? = null
        var frequencyBand = "Unavailable"
        var localIp = "127.0.0.1"
        var gatewayIp = "Unavailable"
        var prefixLength = 24
        var baseIp = "192.168.1.0"
        var interfaceName = "wlan0"
        val dnsServers = mutableListOf<String>()
        val ipv4List = mutableListOf<String>()
        val ipv6List = mutableListOf<String>()

        if (connectivityManager != null) {
            val activeNetwork = connectivityManager.activeNetwork
            val caps = connectivityManager.getNetworkCapabilities(activeNetwork)

            if (caps != null) {
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    isConnected = true
                    connectionType = "Wi-Fi"
                } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                    isConnected = true
                    connectionType = "Ethernet"
                } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                    isConnected = true
                    connectionType = "Cellular"
                }
            }

            // Extract Wi-Fi details if on Wi-Fi
            if (wifiManager != null && connectionType == "Wi-Fi") {
                try {
                    val info = wifiManager.connectionInfo
                    if (info != null) {
                        if (info.ssid != null && info.ssid != "<unknown ssid>" && info.ssid != "\"\"") {
                            wifiSsid = info.ssid.replace("\"", "")
                        }
                        val rssi = info.rssi
                        if (rssi != -127 && rssi != 0) {
                            signalStrengthDbm = rssi
                            signalLevel = when {
                                rssi >= -55 -> "Strong"
                                rssi >= -70 -> "Good"
                                rssi >= -85 -> "Moderate"
                                else -> "Weak"
                            }
                        }
                        val freq = info.frequency
                        if (freq > 0) {
                            frequencyMhz = freq
                            frequencyBand = when {
                                freq >= 5925 -> "6 GHz"
                                freq >= 4900 -> "5 GHz"
                                freq in 2400..2500 -> "2.4 GHz"
                                else -> "$freq MHz"
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            // Detect gateway & DNS from LinkProperties
            if (activeNetwork != null) {
                try {
                    val linkProps = connectivityManager.getLinkProperties(activeNetwork)
                    if (linkProps != null) {
                        linkProps.dnsServers.forEach { dns ->
                            val dnsIp = dns.hostAddress
                            if (dnsIp != null && !dnsServers.contains(dnsIp)) {
                                dnsServers.add(dnsIp)
                            }
                        }

                        val routes = linkProps.routes
                        for (route in routes) {
                            if (route.isDefaultRoute && route.gateway is Inet4Address) {
                                gatewayIp = route.gateway?.hostAddress ?: "Unavailable"
                                break
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            // Fallback gateway detection via DhcpInfo
            if (gatewayIp == "Unavailable" && wifiManager != null) {
                try {
                    val dhcp = wifiManager.dhcpInfo
                    if (dhcp != null && dhcp.gateway != 0) {
                        gatewayIp = intToIp(dhcp.gateway)
                    }
                    if (dnsServers.isEmpty() && dhcp != null) {
                        if (dhcp.dns1 != 0) dnsServers.add(intToIp(dhcp.dns1))
                        if (dhcp.dns2 != 0) dnsServers.add(intToIp(dhcp.dns2))
                    }
                } catch (_: Exception) {}
            }

            if (gatewayIp == "Unavailable") {
                gatewayIp = readDefaultGatewayFromProcRoute()
            }
        }

        // Detect local IPv4, IPv6, and interface prefix length
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue

                val ifaceName = iface.name.lowercase(Locale.US)
                val isRelevantIface = ifaceName.startsWith("wlan") ||
                        ifaceName.startsWith("eth") ||
                        ifaceName.startsWith("en") ||
                        ifaceName.startsWith("ap") ||
                        ifaceName.startsWith("rndis")

                for (addr in iface.interfaceAddresses) {
                    val inetAddr = addr.address
                    if (inetAddr is Inet4Address && !inetAddr.isLoopbackAddress) {
                        val ip = inetAddr.hostAddress ?: "127.0.0.1"
                        if (!ipv4List.contains(ip)) ipv4List.add(ip)

                        if (localIp == "127.0.0.1" || isRelevantIface) {
                            localIp = ip
                            prefixLength = addr.networkPrefixLength.toInt().coerceIn(16, 30)
                            interfaceName = iface.name
                            isConnected = true
                            if (connectionType == "None") {
                                connectionType = if (ifaceName.startsWith("wlan")) "Wi-Fi" else "Ethernet"
                            }
                        }
                    } else if (inetAddr is Inet6Address && !inetAddr.isLoopbackAddress && !inetAddr.isLinkLocalAddress) {
                        val ip6 = inetAddr.hostAddress?.substringBefore("%")
                        if (ip6 != null && !ipv6List.contains(ip6)) {
                            ipv6List.add(ip6)
                        }
                    }
                }
                if (isRelevantIface && localIp != "127.0.0.1") break
            }
        } catch (_: Exception) {}

        // Calculate Subnet Base IP & Mask & CIDR
        val (calculatedBaseIp, calculatedHostCount) = calculateSubnet(localIp, prefixLength)
        baseIp = calculatedBaseIp
        val subnetMask = prefixLengthToSubnetMask(prefixLength)

        // If gateway is still unavailable, guess standard .1 on the subnet
        if (gatewayIp == "Unavailable" && baseIp.isNotBlank() && baseIp != "127.0.0.1") {
            val parts = baseIp.split(".")
            if (parts.size == 4) {
                gatewayIp = "${parts[0]}.${parts[1]}.${parts[2]}.1"
            }
        }

        if (dnsServers.isEmpty() && gatewayIp != "Unavailable") {
            dnsServers.add(gatewayIp)
        }

        val subnetCidr = "$baseIp/$prefixLength"

        return NetworkStateInfo(
            isConnected = isConnected,
            connectionType = connectionType,
            wifiSsid = wifiSsid,
            signalStrengthDbm = signalStrengthDbm,
            signalLevel = signalLevel,
            frequencyMhz = frequencyMhz,
            frequencyBand = frequencyBand,
            localIp = localIp,
            gatewayIp = gatewayIp,
            subnetMask = subnetMask,
            subnetCidr = subnetCidr,
            baseIp = baseIp,
            prefixLength = prefixLength,
            hostCount = calculatedHostCount,
            dnsServers = dnsServers,
            interfaceName = interfaceName,
            ipv4Addresses = if (ipv4List.isNotEmpty()) ipv4List else listOf(localIp),
            ipv6Addresses = ipv6List
        )
    }

    fun prefixLengthToSubnetMask(prefix: Int): String {
        return try {
            val mask = if (prefix == 0) 0 else (-1 shl (32 - prefix))
            String.format(
                Locale.US,
                "%d.%d.%d.%d",
                (mask ushr 24) and 0xFF,
                (mask ushr 16) and 0xFF,
                (mask ushr 8) and 0xFF,
                mask and 0xFF
            )
        } catch (_: Exception) {
            "255.255.255.0"
        }
    }

    /**
     * Calculates the base subnet address and number of usable host addresses.
     */
    fun calculateSubnet(ipStr: String, prefix: Int): Pair<String, Int> {
        return try {
            val ipParts = ipStr.split(".").map { it.toInt() }
            if (ipParts.size != 4) return Pair("192.168.1.0", 254)

            var ipInt = 0
            for (p in ipParts) {
                ipInt = (ipInt shl 8) or (p and 0xFF)
            }

            val mask = if (prefix == 0) 0 else (-1 shl (32 - prefix))
            val baseInt = ipInt and mask

            val baseIp = String.format(
                Locale.US,
                "%d.%d.%d.%d",
                (baseInt ushr 24) and 0xFF,
                (baseInt ushr 16) and 0xFF,
                (baseInt ushr 8) and 0xFF,
                baseInt and 0xFF
            )

            val hostCount = (2.0.pow((32 - prefix).toDouble()) - 2).toInt().coerceAtLeast(1)
            Pair(baseIp, hostCount.coerceAtMost(512))
        } catch (_: Exception) {
            Pair("192.168.1.0", 254)
        }
    }

    /**
     * Generates the list of IPv4 host addresses to scan on the subnet.
     */
    fun getSubnetHosts(baseIp: String, prefixLength: Int, localIp: String): List<String> {
        val hosts = mutableListOf<String>()
        try {
            val parts = baseIp.split(".").map { it.toInt() }
            if (parts.size != 4) return emptyList()

            val effectivePrefix = prefixLength.coerceAtLeast(24) // Cap at /24 for responsiveness & safety
            val totalHosts = (2.0.pow((32 - effectivePrefix).toDouble()) - 2).toInt().coerceIn(1, 254)

            for (i in 1..totalHosts) {
                val hostIp = "${parts[0]}.${parts[1]}.${parts[2]}.$i"
                hosts.add(hostIp)
            }
        } catch (_: Exception) {
            val parts = localIp.split(".")
            if (parts.size == 4) {
                val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
                for (i in 1..254) {
                    hosts.add("$prefix.$i")
                }
            }
        }
        return hosts
    }

    /**
     * Probes an IP address to determine if it is reachable, measuring latency.
     */
    suspend fun probeHost(
        targetIp: String,
        isSelf: Boolean,
        gatewayIp: String,
        timeoutMs: Int = 400,
        arpTable: Map<String, String> = emptyMap()
    ): ScannedHost? = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var reachable = false
        var openPortFound: Int? = null

        if (isSelf) {
            reachable = true
        } else {
            // 1. Try ICMP Echo / isReachable
            try {
                val inet = InetAddress.getByName(targetIp)
                if (inet.isReachable(timeoutMs / 2)) {
                    reachable = true
                }
            } catch (_: Exception) {}

            // 2. Fast TCP probe on common ports
            if (!reachable) {
                for (port in PROBE_PORTS) {
                    try {
                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(targetIp, port), timeoutMs / 3)
                            reachable = true
                            openPortFound = port
                        }
                        if (reachable) break
                    } catch (_: Exception) {}
                }
            }
        }

        if (!reachable) return@withContext null

        val responseTimeMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1)

        // Determine MAC address
        val macAddress = if (isSelf) {
            getLocalMacAddress() ?: "Unavailable"
        } else {
            arpTable[targetIp] ?: getMacFromArp(targetIp) ?: "Unavailable"
        }

        // Determine Hostname
        val hostname = resolveHostname(targetIp)

        // Determine Manufacturer via OUI lookup
        val manufacturer = if (macAddress != "Unavailable") {
            OuiVendorLookup.getVendor(macAddress)
        } else {
            "Unavailable"
        }

        // Determine Device Type
        val deviceType = inferDeviceType(
            ip = targetIp,
            gatewayIp = gatewayIp,
            hostname = hostname,
            manufacturer = manufacturer,
            openPort = openPortFound
        )

        return@withContext ScannedHost(
            ipAddress = targetIp,
            macAddress = macAddress,
            hostname = hostname,
            manufacturer = manufacturer,
            isOnline = true,
            responseTimeMs = responseTimeMs,
            deviceType = deviceType,
            openPorts = if (openPortFound != null) listOf(openPortFound) else emptyList()
        )
    }

    private fun resolveHostname(ip: String): String {
        return try {
            val addr = InetAddress.getByName(ip)
            val host = addr.canonicalHostName
            if (host.isNotBlank() && host != ip && !host.matches(Regex("""\d+\.\d+\.\d+\.\d+"""))) {
                host
            } else {
                "Unavailable"
            }
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    fun readArpTable(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        try {
            val file = File("/proc/net/arp")
            if (file.exists() && file.canRead()) {
                BufferedReader(FileReader(file)).use { reader ->
                    var line: String? = reader.readLine() // Skip header
                    while (reader.readLine().also { line = it } != null) {
                        val tokens = line?.split(Regex("\\s+")) ?: continue
                        if (tokens.size >= 4) {
                            val ip = tokens[0]
                            val mac = tokens[3]
                            if (mac != "00:00:00:00:00:00" && mac.matches(Regex("([0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}"))) {
                                map[ip] = mac.uppercase(Locale.US)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return map
    }

    private fun getMacFromArp(ip: String): String? {
        val table = readArpTable()
        return table[ip]
    }

    private fun getLocalMacAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue
                val mac = iface.hardwareAddress ?: continue
                if (mac.isNotEmpty()) {
                    val sb = StringBuilder()
                    for (b in mac) {
                        sb.append(String.format("%02X:", b))
                    }
                    if (sb.isNotEmpty()) sb.deleteCharAt(sb.length - 1)
                    val formatted = sb.toString()
                    if (formatted != "02:00:00:00:00:00" && formatted != "00:00:00:00:00:00") {
                        return formatted
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    fun inferDeviceType(
        ip: String,
        gatewayIp: String,
        hostname: String,
        manufacturer: String,
        openPort: Int?
    ): String {
        val lowerHost = hostname.lowercase(Locale.US)
        val lowerVendor = manufacturer.lowercase(Locale.US)

        if (ip == gatewayIp || lowerHost.contains("router") || lowerHost.contains("gateway") || lowerHost.contains("fritz.box") || lowerHost.contains("openwrt")) {
            return "ROUTER"
        }
        if (openPort == 9100 || openPort == 631 || openPort == 515 || lowerHost.contains("printer") || lowerHost.contains("epson") || lowerHost.contains("canon") || lowerHost.contains("brother")) {
            return "PRINTER"
        }
        if (openPort == 8008 || lowerHost.contains("chromecast") || lowerHost.contains("appletv") || lowerHost.contains("bravia") || lowerHost.contains("webos") || lowerHost.contains("firetv") || lowerVendor.contains("roku")) {
            return "TV"
        }
        if (lowerVendor.contains("espressif") || lowerVendor.contains("raspberry") || lowerVendor.contains("philips lighting") || lowerHost.contains("esp_") || lowerHost.contains("tasmota") || lowerHost.contains("sonoff") || lowerHost.contains("hue")) {
            return "IOT"
        }
        if (lowerVendor.contains("xiaomi") || lowerVendor.contains("samsung") || lowerVendor.contains("apple") || lowerVendor.contains("motorola") || lowerVendor.contains("oneplus") || lowerVendor.contains("huawei") || lowerHost.contains("iphone") || lowerHost.contains("android") || lowerHost.contains("galaxy") || lowerHost.contains("pixel")) {
            return "PHONE"
        }
        if (lowerVendor.contains("intel") || lowerVendor.contains("dell") || lowerVendor.contains("lenovo") || lowerVendor.contains("microsoft") || lowerVendor.contains("hp") || lowerVendor.contains("asustek") || openPort == 22 || openPort == 3389 || lowerHost.contains("macbook") || lowerHost.contains("desktop") || lowerHost.contains("laptop") || lowerHost.contains("pc")) {
            return "COMPUTER"
        }
        return "UNKNOWN"
    }

    private fun readDefaultGatewayFromProcRoute(): String {
        try {
            val file = File("/proc/net/route")
            if (file.exists() && file.canRead()) {
                BufferedReader(FileReader(file)).use { reader ->
                    var line: String? = reader.readLine()
                    while (reader.readLine().also { line = it } != null) {
                        val parts = line?.split(Regex("\\s+")) ?: continue
                        if (parts.size >= 3) {
                            val dest = parts[1]
                            val gatewayHex = parts[2]
                            if (dest == "00000000" && gatewayHex != "00000000") {
                                val gwInt = gatewayHex.toLong(16)
                                return String.format(
                                    Locale.US,
                                    "%d.%d.%d.%d",
                                    (gwInt and 0xFF),
                                    ((gwInt shr 8) and 0xFF),
                                    ((gwInt shr 16) and 0xFF),
                                    ((gwInt shr 24) and 0xFF)
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return "Unavailable"
    }

    private fun intToIp(ipInt: Int): String {
        return String.format(
            Locale.US,
            "%d.%d.%d.%d",
            (ipInt and 0xFF),
            ((ipInt shr 8) and 0xFF),
            ((ipInt shr 16) and 0xFF),
            ((ipInt shr 24) and 0xFF)
        )
    }

    /**
     * Checks internet reachability and measures latency via lightweight HTTP probe.
     */
    suspend fun checkInternetConnectivity(): Pair<Boolean, Long?> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val url = URL("https://connectivitycheck.gstatic.com/generate_204")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 2000
            conn.readTimeout = 2000
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            conn.connect()
            val code = conn.responseCode
            conn.disconnect()
            val elapsed = System.currentTimeMillis() - start
            val success = code in 200..399 || code == 204
            Pair(success, if (success) elapsed else null)
        } catch (_: Exception) {
            // Fallback socket check to 1.1.1.1:53
            try {
                val startSocket = System.currentTimeMillis()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("1.1.1.1", 53), 1500)
                }
                val elapsed = System.currentTimeMillis() - startSocket
                Pair(true, elapsed)
            } catch (_: Exception) {
                Pair(false, null)
            }
        }
    }
}
