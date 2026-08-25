package com.example.network

import com.example.network.model.ServicePortInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Safe local service port scanner for network diagnostics.
 * Scans standard well-known TCP ports without authentication or payloads.
 */
object ServiceScanner {

    data class WellKnownPort(val port: Int, val name: String, val description: String)

    val COMMON_PORTS = listOf(
        WellKnownPort(21, "FTP", "File Transfer Protocol"),
        WellKnownPort(22, "SSH", "Secure Shell Remote Access"),
        WellKnownPort(23, "Telnet", "Unencrypted text communications"),
        WellKnownPort(25, "SMTP", "Simple Mail Transfer Protocol"),
        WellKnownPort(53, "DNS", "Domain Name System"),
        WellKnownPort(80, "HTTP", "World Wide Web HTTP"),
        WellKnownPort(110, "POP3", "Post Office Protocol"),
        WellKnownPort(139, "NetBIOS", "NetBIOS Session Service"),
        WellKnownPort(143, "IMAP", "Internet Message Access Protocol"),
        WellKnownPort(443, "HTTPS", "HTTP over TLS/SSL"),
        WellKnownPort(445, "SMB", "Microsoft Server Message Block"),
        WellKnownPort(554, "RTSP", "Real Time Streaming Protocol"),
        WellKnownPort(631, "IPP", "Internet Printing Protocol"),
        WellKnownPort(1883, "MQTT", "IoT Messaging Protocol"),
        WellKnownPort(1900, "SSDP", "UPnP Device Discovery"),
        WellKnownPort(3306, "MySQL", "MySQL Database Server"),
        WellKnownPort(3389, "RDP", "Remote Desktop Protocol"),
        WellKnownPort(5000, "UPnP / Web", "UPnP / Synology DSM / Flask Server"),
        WellKnownPort(5353, "mDNS", "Multicast DNS / Bonjour"),
        WellKnownPort(5432, "PostgreSQL", "PostgreSQL Database Server"),
        WellKnownPort(8008, "Google Cast", "Chromecast / Google Home"),
        WellKnownPort(8080, "HTTP-Proxy", "HTTP Alternate / Web Admin"),
        WellKnownPort(8443, "HTTPS-Alt", "HTTPS Alternate / Secure Admin"),
        WellKnownPort(9100, "JetDirect", "Raw Network Printer Port")
    )

    /**
     * Probes all standard well-known ports on a target IP concurrently with controlled timeout.
     */
    suspend fun scanTargetServices(
        targetIp: String,
        timeoutMs: Int = 800,
        onPortScanned: (ServicePortInfo) -> Unit = {}
    ): List<ServicePortInfo> = withContext(Dispatchers.IO) {
        coroutineScope {
            COMMON_PORTS.map { service ->
                async {
                    val isOpen = probePort(targetIp, service.port, timeoutMs)
                    val info = ServicePortInfo(
                        port = service.port,
                        name = service.name,
                        description = service.description,
                        isOpen = isOpen
                    )
                    onPortScanned(info)
                    info
                }
            }.awaitAll()
        }
    }

    private fun probePort(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
