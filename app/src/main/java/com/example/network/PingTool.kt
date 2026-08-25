package com.example.network

import com.example.network.model.PingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

object PingTool {

    suspend fun executePing(
        host: String,
        packetCount: Int = 4,
        timeoutMs: Int = 1000,
        onProgress: (currentResult: PingResult) -> Unit = {}
    ): PingResult = withContext(Dispatchers.IO) {
        val target = host.trim()
        if (target.isBlank()) {
            return@withContext PingResult(
                targetHost = host,
                isReachable = false,
                error = "Target host or IP cannot be blank."
            )
        }

        val rttList = mutableListOf<Long>()
        var successCount = 0

        for (i in 1..packetCount) {
            val start = System.currentTimeMillis()
            var reachable = false

            // Try ICMP isReachable
            try {
                val inet = InetAddress.getByName(target)
                if (inet.isReachable(timeoutMs)) {
                    reachable = true
                }
            } catch (_: Exception) {}

            // Fallback port connection test (80, 443, 53)
            if (!reachable) {
                for (port in intArrayOf(80, 443, 53, 22)) {
                    try {
                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(target, port), timeoutMs / 2)
                            reachable = true
                        }
                        if (reachable) break
                    } catch (_: Exception) {}
                }
            }

            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1)
            if (reachable) {
                rttList.add(elapsed)
                successCount++
            }

            val currentAvg = if (rttList.isNotEmpty()) rttList.average().toLong() else 0L
            val lossPercent = ((i - successCount) * 100) / i

            onProgress(
                PingResult(
                    targetHost = target,
                    isReachable = successCount > 0,
                    roundTripTimes = rttList.toList(),
                    averageLatencyMs = currentAvg,
                    minLatencyMs = rttList.minOrNull() ?: 0L,
                    maxLatencyMs = rttList.maxOrNull() ?: 0L,
                    packetLossPercent = lossPercent,
                    isExecuting = i < packetCount
                )
            )

            if (i < packetCount) {
                delay(200)
            }
        }

        val lossPercent = ((packetCount - successCount) * 100) / packetCount
        val avg = if (rttList.isNotEmpty()) rttList.average().toLong() else 0L

        PingResult(
            targetHost = target,
            isReachable = successCount > 0,
            roundTripTimes = rttList,
            averageLatencyMs = avg,
            minLatencyMs = rttList.minOrNull() ?: 0L,
            maxLatencyMs = rttList.maxOrNull() ?: 0L,
            packetLossPercent = lossPercent,
            isExecuting = false,
            error = if (successCount == 0) "Host unreachable or packet request timed out." else null
        )
    }
}
