package com.example.network

import com.example.network.model.DnsLookupResult
import com.example.network.model.DnsRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

object DnsLookupTool {

    suspend fun lookup(domainInput: String): DnsLookupResult = withContext(Dispatchers.IO) {
        val cleanDomain = domainInput.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")

        if (cleanDomain.isBlank()) {
            return@withContext DnsLookupResult(
                domain = domainInput,
                error = "Domain name cannot be empty."
            )
        }

        val start = System.currentTimeMillis()
        try {
            val addresses = InetAddress.getAllByName(cleanDomain)
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1)

            val records = addresses.map { addr ->
                val type = when (addr) {
                    is Inet4Address -> "IPv4"
                    is Inet6Address -> "IPv6"
                    else -> "IP"
                }
                DnsRecord(
                    ip = addr.hostAddress ?: "Unknown",
                    type = type,
                    hostName = addr.hostName ?: cleanDomain
                )
            }

            val canonicalHost = addresses.firstOrNull()?.canonicalHostName

            DnsLookupResult(
                domain = cleanDomain,
                queryTimeMs = elapsed,
                records = records,
                canonicalHost = canonicalHost,
                isExecuting = false
            )
        } catch (e: Exception) {
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1)
            DnsLookupResult(
                domain = cleanDomain,
                queryTimeMs = elapsed,
                records = emptyList(),
                error = e.message ?: "Failed to resolve domain. Check network connection or domain spelling.",
                isExecuting = false
            )
        }
    }
}
