package com.example.network

import android.content.Context
import com.example.network.model.ConnectivityCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

object ConnectivityTester {

    suspend fun runDiagnostic(context: Context): ConnectivityCheckResult = withContext(Dispatchers.IO) {
        val netInfo = NetworkUtils.getNetworkInfo(context)

        var wifiConnected = netInfo.isConnected && netInfo.localIp != "127.0.0.1"
        var gatewayReachable = false
        var gatewayLatency: Long? = null
        var dnsWorking = false
        var dnsLatency: Long? = null
        var internetReachable = false
        var internetLatency: Long? = null

        // 1. Check Gateway
        if (wifiConnected && netInfo.gatewayIp != "Unavailable") {
            val startGw = System.currentTimeMillis()
            try {
                val gwInet = InetAddress.getByName(netInfo.gatewayIp)
                if (gwInet.isReachable(1000)) {
                    gatewayReachable = true
                } else {
                    Socket().use { s ->
                        s.connect(InetSocketAddress(netInfo.gatewayIp, 80), 800)
                        gatewayReachable = true
                    }
                }
            } catch (_: Exception) {}
            if (gatewayReachable) {
                gatewayLatency = (System.currentTimeMillis() - startGw).coerceAtLeast(1)
            }
        }

        // 2. Check DNS
        val startDns = System.currentTimeMillis()
        try {
            val resolved = InetAddress.getByName("one.one.one.one")
            if (resolved.hostAddress != null) {
                dnsWorking = true
                dnsLatency = (System.currentTimeMillis() - startDns).coerceAtLeast(1)
            }
        } catch (_: Exception) {
            try {
                val fallbackResolved = InetAddress.getByName("google.com")
                if (fallbackResolved.hostAddress != null) {
                    dnsWorking = true
                    dnsLatency = (System.currentTimeMillis() - startDns).coerceAtLeast(1)
                }
            } catch (_: Exception) {}
        }

        // 3. Check Internet
        val (inetOk, inetLat) = NetworkUtils.checkInternetConnectivity()
        internetReachable = inetOk
        internetLatency = inetLat

        val summaryMessage = when {
            wifiConnected && gatewayReachable && dnsWorking && internetReachable ->
                "All connectivity diagnostics passed successfully."
            !wifiConnected ->
                "No active Wi-Fi or local network interface detected."
            !gatewayReachable ->
                "Connected to local interface, but local gateway is unreachable."
            !dnsWorking ->
                "Local gateway reached, but DNS name resolution is failing."
            !internetReachable ->
                "Local network & DNS active, but external internet endpoint is unreachable (Captive portal or WAN outage)."
            else ->
                "Diagnostic finished."
        }

        ConnectivityCheckResult(
            wifiConnected = wifiConnected,
            gatewayReachable = gatewayReachable,
            dnsWorking = dnsWorking,
            internetReachable = internetReachable,
            gatewayLatencyMs = gatewayLatency,
            dnsLatencyMs = dnsLatency,
            internetLatencyMs = internetLatency,
            isRunning = false,
            message = summaryMessage
        )
    }
}
