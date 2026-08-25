package com.example.data.repository

import com.example.data.local.dao.NetworkDao
import com.example.data.local.entity.AlertEntity
import com.example.data.local.entity.CustomDeviceAliasEntity
import com.example.data.local.entity.DiscoveredDeviceEntity
import com.example.data.local.entity.MonitoredDeviceEntity
import com.example.data.local.entity.MonitoredServiceEntity
import com.example.data.local.entity.NetworkEventEntity
import com.example.data.local.entity.NetworkProfileEntity
import com.example.data.local.entity.ScanHistoryEntity
import com.example.data.local.entity.SpeedTestResultEntity
import kotlinx.coroutines.flow.Flow

class NetworkScannerRepository(private val dao: NetworkDao) {

    val allScans: Flow<List<ScanHistoryEntity>> = dao.getAllScanHistories()
    val latestScan: Flow<ScanHistoryEntity?> = dao.getLatestScanHistory()
    val allAliases: Flow<List<CustomDeviceAliasEntity>> = dao.getAllCustomAliases()
    val allAlerts: Flow<List<AlertEntity>> = dao.getAllAlerts()
    val unreadAlertsCount: Flow<Int> = dao.getUnreadAlertsCount()
    val allEvents: Flow<List<NetworkEventEntity>> = dao.getAllEvents()
    val monitoredDevices: Flow<List<MonitoredDeviceEntity>> = dao.getAllMonitoredDevices()
    val monitoredServices: Flow<List<MonitoredServiceEntity>> = dao.getAllMonitoredServices()
    val networkProfiles: Flow<List<NetworkProfileEntity>> = dao.getAllNetworkProfiles()
    val speedTestHistory: Flow<List<SpeedTestResultEntity>> = dao.getAllSpeedTestResults()
    val latestSpeedTest: Flow<SpeedTestResultEntity?> = dao.getLatestSpeedTestResult()

    fun getDevicesForScan(scanId: Long): Flow<List<DiscoveredDeviceEntity>> {
        return dao.getDevicesForScan(scanId)
    }

    suspend fun getRecentTwoScans(): List<ScanHistoryEntity> {
        return dao.getRecentTwoScans()
    }

    suspend fun getScanById(scanId: Long): ScanHistoryEntity? {
        return dao.getScanHistoryById(scanId)
    }

    suspend fun getDeviceById(deviceId: Long): DiscoveredDeviceEntity? {
        return dao.getDeviceById(deviceId)
    }

    suspend fun getDevicesForScanSync(scanId: Long): List<DiscoveredDeviceEntity> {
        return dao.getDevicesForScanSync(scanId)
    }

    suspend fun insertScanHistory(scan: ScanHistoryEntity): Long {
        return dao.insertScanHistory(scan)
    }

    suspend fun updateScanHistory(scan: ScanHistoryEntity) {
        dao.updateScanHistory(scan)
    }

    suspend fun insertDevices(devices: List<DiscoveredDeviceEntity>) {
        dao.insertDevices(devices)
    }

    suspend fun getCustomAlias(key: String): CustomDeviceAliasEntity? {
        return dao.getCustomAlias(key)
    }

    suspend fun getAllCustomAliasesSync(): List<CustomDeviceAliasEntity> {
        return dao.getAllCustomAliasesSync()
    }

    suspend fun setCustomDeviceName(macOrIp: String, customName: String, deviceId: Long? = null) {
        val trimmed = customName.trim()
        val existing = dao.getCustomAlias(macOrIp)
        val updated = (existing ?: CustomDeviceAliasEntity(deviceKey = macOrIp, customName = null, updatedAt = System.currentTimeMillis()))
            .copy(customName = trimmed.ifBlank { null }, updatedAt = System.currentTimeMillis())

        dao.saveCustomAlias(updated)
        dao.updateAllDeviceNamesByKey(macOrIp, trimmed.ifBlank { null })
        if (deviceId != null) {
            dao.updateDeviceCustomName(deviceId, trimmed.ifBlank { null })
        }
    }

    suspend fun toggleTrustedDevice(macOrIp: String, isTrusted: Boolean, deviceId: Long? = null) {
        val existing = dao.getCustomAlias(macOrIp)
        val updated = (existing ?: CustomDeviceAliasEntity(deviceKey = macOrIp, customName = null, updatedAt = System.currentTimeMillis()))
            .copy(isTrusted = isTrusted, updatedAt = System.currentTimeMillis())

        dao.saveCustomAlias(updated)
        dao.updateAllDeviceTrustedByKey(macOrIp, isTrusted)
        if (deviceId != null) {
            dao.updateDeviceTrusted(deviceId, isTrusted)
        }
    }

    suspend fun toggleDeviceMonitored(macOrIp: String, isMonitored: Boolean, name: String = "", ipAddress: String = "", deviceId: Long? = null) {
        val existing = dao.getCustomAlias(macOrIp)
        val updated = (existing ?: CustomDeviceAliasEntity(deviceKey = macOrIp, customName = null, updatedAt = System.currentTimeMillis()))
            .copy(isMonitored = isMonitored, updatedAt = System.currentTimeMillis())

        dao.saveCustomAlias(updated)
        dao.updateAllDeviceMonitoredByKey(macOrIp, isMonitored)
        if (deviceId != null) {
            dao.updateDeviceMonitored(deviceId, isMonitored)
        }

        if (isMonitored) {
            val monitored = dao.getMonitoredDevice(macOrIp)
            if (monitored == null) {
                dao.saveMonitoredDevice(
                    MonitoredDeviceEntity(
                        deviceKey = macOrIp,
                        name = name.ifBlank { ipAddress },
                        ipAddress = ipAddress,
                        isMonitored = true,
                        firstSeen = System.currentTimeMillis(),
                        lastSeen = System.currentTimeMillis()
                    )
                )
            }
        } else {
            dao.deleteMonitoredDevice(macOrIp)
        }
    }

    suspend fun updateDeviceNotes(macOrIp: String, notes: String?, deviceId: Long? = null) {
        val existing = dao.getCustomAlias(macOrIp)
        val updated = (existing ?: CustomDeviceAliasEntity(deviceKey = macOrIp, customName = null, updatedAt = System.currentTimeMillis()))
            .copy(notes = notes?.trim()?.ifBlank { null }, updatedAt = System.currentTimeMillis())

        dao.saveCustomAlias(updated)
        dao.updateAllDeviceNotesByKey(macOrIp, notes?.trim()?.ifBlank { null })
        if (deviceId != null) {
            dao.updateDeviceNotes(deviceId, notes?.trim()?.ifBlank { null })
        }
    }

    suspend fun registerDeviceDiscovery(macOrIp: String, currentIp: String): CustomDeviceAliasEntity {
        val existing = dao.getCustomAlias(macOrIp)
        val now = System.currentTimeMillis()
        if (existing == null) {
            val created = CustomDeviceAliasEntity(
                deviceKey = macOrIp,
                customName = null,
                isTrusted = false,
                notes = null,
                firstSeen = now,
                timesSeen = 1,
                previousIps = currentIp,
                updatedAt = now
            )
            dao.saveCustomAlias(created)
            return created
        } else {
            val ipList = existing.previousIps.split(",").filter { it.isNotBlank() }.toMutableSet()
            ipList.add(currentIp)
            val updated = existing.copy(
                timesSeen = existing.timesSeen + 1,
                previousIps = ipList.joinToString(","),
                updatedAt = now
            )
            dao.saveCustomAlias(updated)
            return updated
        }
    }

    // --- Alerts ---
    suspend fun insertAlert(alert: AlertEntity): Long {
        return dao.insertAlert(alert)
    }

    suspend fun markAllAlertsAsRead() {
        dao.markAllAlertsAsRead()
    }

    suspend fun clearAllAlerts() {
        dao.clearAllAlerts()
    }

    // --- Events ---
    suspend fun logEvent(type: String, title: String, description: String, severity: String = "INFO", ip: String? = null, name: String? = null): Long {
        return dao.insertEvent(
            NetworkEventEntity(
                eventType = type,
                title = title,
                description = description,
                timestamp = System.currentTimeMillis(),
                severity = severity,
                relatedIp = ip,
                relatedName = name
            )
        )
    }

    suspend fun clearAllEvents() {
        dao.clearAllEvents()
    }

    // --- Monitored Devices & Services ---
    suspend fun getAllMonitoredDevicesSync(): List<MonitoredDeviceEntity> {
        return dao.getAllMonitoredDevicesSync()
    }

    suspend fun saveMonitoredDevice(device: MonitoredDeviceEntity) {
        dao.saveMonitoredDevice(device)
    }

    suspend fun addMonitoredService(service: MonitoredServiceEntity): Long {
        return dao.insertMonitoredService(service)
    }

    suspend fun updateMonitoredService(service: MonitoredServiceEntity) {
        dao.updateMonitoredService(service)
    }

    suspend fun deleteMonitoredService(serviceId: Long) {
        dao.deleteMonitoredService(serviceId)
    }

    suspend fun getAllMonitoredServicesSync(): List<MonitoredServiceEntity> {
        return dao.getAllMonitoredServicesSync()
    }

    // --- Profiles ---
    suspend fun saveNetworkProfile(profile: NetworkProfileEntity): Long {
        return dao.saveNetworkProfile(profile)
    }

    suspend fun deleteNetworkProfile(profileId: Long) {
        dao.deleteNetworkProfile(profileId)
    }

    // --- Speed Tests ---
    suspend fun saveSpeedTest(result: SpeedTestResultEntity): Long {
        return dao.insertSpeedTestResult(result)
    }

    suspend fun clearSpeedTests() {
        dao.clearSpeedTestHistory()
    }

    // --- Deletions ---
    suspend fun deleteScan(scanId: Long) {
        dao.deleteScanAndDevices(scanId)
    }

    suspend fun clearAllHistory() {
        dao.clearAllHistoryAndDevices()
    }

    suspend fun clearAllAliases() {
        dao.clearAllCustomAliases()
    }

    suspend fun deleteDevice(deviceId: Long) {
        dao.deleteDeviceById(deviceId)
    }
}
