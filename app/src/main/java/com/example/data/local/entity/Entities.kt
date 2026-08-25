package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val networkSubnet: String,
    val gateway: String,
    val localIp: String,
    val wifiSsid: String?,
    val startedAt: Long,
    val completedAt: Long,
    val deviceCount: Int,
    val newDeviceCount: Int = 0,
    val durationMs: Long
)

@Entity(tableName = "discovered_devices")
data class DiscoveredDeviceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val scanHistoryId: Long,
    val ipAddress: String,
    val macAddress: String,
    val hostname: String,
    val manufacturer: String,
    val customName: String?,
    val status: String,
    val responseTimeMs: Long,
    val deviceType: String,
    val firstSeen: Long,
    val lastSeen: Long,
    val isTrusted: Boolean = false,
    val isNewDevice: Boolean = false,
    val notes: String? = null,
    val timesDetected: Int = 1,
    val previousIps: String = "",
    val confidence: String = "Medium", // "High", "Medium", "Estimated"
    val isMonitored: Boolean = false
)

@Entity(tableName = "custom_device_aliases")
data class CustomDeviceAliasEntity(
    @PrimaryKey
    val deviceKey: String, // MAC address if available, otherwise IP address
    val customName: String?,
    val isTrusted: Boolean = false,
    val isMonitored: Boolean = false,
    val notes: String? = null,
    val firstSeen: Long = System.currentTimeMillis(),
    val timesSeen: Int = 1,
    val previousIps: String = "",
    val updatedAt: Long
)

@Entity(tableName = "network_alerts")
data class AlertEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // "NEW_DEVICE", "DEVICE_OFFLINE", "DEVICE_ONLINE", "NETWORK_CHANGE", "SERVICE_CHANGE"
    val title: String,
    val message: String,
    val deviceId: Long? = null,
    val deviceIp: String? = null,
    val deviceName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "network_events")
data class NetworkEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val eventType: String, // "NEW_DEVICE", "DEVICE_ONLINE", "DEVICE_OFFLINE", "NETWORK_CHANGE", "SCAN_COMPLETED", "MONITORING_START", "MONITORING_STOP", "SERVICE_STATE_CHANGE"
    val title: String,
    val description: String,
    val timestamp: Long = System.currentTimeMillis(),
    val severity: String = "INFO", // "INFO", "SUCCESS", "WARNING", "ERROR"
    val relatedIp: String? = null,
    val relatedName: String? = null
)

@Entity(tableName = "monitored_devices")
data class MonitoredDeviceEntity(
    @PrimaryKey
    val deviceKey: String, // MAC or IP
    val name: String,
    val ipAddress: String,
    val isMonitored: Boolean = true,
    val firstSeen: Long = System.currentTimeMillis(),
    val lastSeen: Long = System.currentTimeMillis(),
    val lastResponseTimeMs: Long = 0,
    val totalChecks: Int = 0,
    val successfulChecks: Int = 0,
    val totalOnlineDurationMs: Long = 0,
    val totalOfflineDurationMs: Long = 0,
    val lastStatus: String = "Online", // "Online", "Offline"
    val lastChecked: Long = System.currentTimeMillis()
)

@Entity(tableName = "monitored_services")
data class MonitoredServiceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val deviceIp: String,
    val deviceName: String,
    val serviceName: String,
    val port: Int,
    val protocol: String = "TCP",
    val isMonitored: Boolean = true,
    val status: String = "Online", // "Online", "Offline"
    val responseTimeMs: Long = 0,
    val lastChecked: Long = System.currentTimeMillis(),
    val lastStateChange: Long = System.currentTimeMillis()
)

@Entity(tableName = "network_profiles")
data class NetworkProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val profileName: String,
    val iconEmoji: String = "🏠",
    val wifiSsid: String,
    val subnetCidr: String,
    val gatewayIp: String,
    val dnsServers: String = "",
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = System.currentTimeMillis(),
    val deviceCount: Int = 0
)

@Entity(tableName = "speed_test_history")
data class SpeedTestResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Long,
    val packetLossPercent: Int = 0,
    val qualityRating: String = "Good", // "Excellent", "Good", "Fair", "Poor"
    val timestamp: Long = System.currentTimeMillis(),
    val serverName: String = "Standard Diagnostic Endpoint"
)
