package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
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

@Dao
interface NetworkDao {

    // --- Scan History ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScanHistory(scan: ScanHistoryEntity): Long

    @Update
    suspend fun updateScanHistory(scan: ScanHistoryEntity)

    @Query("SELECT * FROM scan_history ORDER BY startedAt DESC")
    fun getAllScanHistories(): Flow<List<ScanHistoryEntity>>

    @Query("SELECT * FROM scan_history ORDER BY startedAt DESC LIMIT 1")
    fun getLatestScanHistory(): Flow<ScanHistoryEntity?>

    @Query("SELECT * FROM scan_history ORDER BY startedAt DESC LIMIT 2")
    suspend fun getRecentTwoScans(): List<ScanHistoryEntity>

    @Query("SELECT * FROM scan_history WHERE id = :scanId")
    suspend fun getScanHistoryById(scanId: Long): ScanHistoryEntity?

    @Query("DELETE FROM scan_history WHERE id = :scanId")
    suspend fun deleteScanHistory(scanId: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clearAllScanHistories()

    // --- Discovered Devices ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevices(devices: List<DiscoveredDeviceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: DiscoveredDeviceEntity): Long

    @Query("SELECT * FROM discovered_devices WHERE scanHistoryId = :scanId ORDER BY id ASC")
    fun getDevicesForScan(scanId: Long): Flow<List<DiscoveredDeviceEntity>>

    @Query("SELECT * FROM discovered_devices WHERE scanHistoryId = :scanId")
    suspend fun getDevicesForScanSync(scanId: Long): List<DiscoveredDeviceEntity>

    @Query("SELECT * FROM discovered_devices WHERE id = :deviceId")
    suspend fun getDeviceById(deviceId: Long): DiscoveredDeviceEntity?

    @Query("UPDATE discovered_devices SET customName = :customName WHERE id = :deviceId")
    suspend fun updateDeviceCustomName(deviceId: Long, customName: String?)

    @Query("UPDATE discovered_devices SET isTrusted = :isTrusted WHERE id = :deviceId")
    suspend fun updateDeviceTrusted(deviceId: Long, isTrusted: Boolean)

    @Query("UPDATE discovered_devices SET isMonitored = :isMonitored WHERE id = :deviceId")
    suspend fun updateDeviceMonitored(deviceId: Long, isMonitored: Boolean)

    @Query("UPDATE discovered_devices SET notes = :notes WHERE id = :deviceId")
    suspend fun updateDeviceNotes(deviceId: Long, notes: String?)

    @Query("UPDATE discovered_devices SET customName = :customName WHERE macAddress = :key OR ipAddress = :key")
    suspend fun updateAllDeviceNamesByKey(key: String, customName: String?)

    @Query("UPDATE discovered_devices SET isTrusted = :isTrusted WHERE macAddress = :key OR ipAddress = :key")
    suspend fun updateAllDeviceTrustedByKey(key: String, isTrusted: Boolean)

    @Query("UPDATE discovered_devices SET isMonitored = :isMonitored WHERE macAddress = :key OR ipAddress = :key")
    suspend fun updateAllDeviceMonitoredByKey(key: String, isMonitored: Boolean)

    @Query("UPDATE discovered_devices SET notes = :notes WHERE macAddress = :key OR ipAddress = :key")
    suspend fun updateAllDeviceNotesByKey(key: String, notes: String?)

    @Query("DELETE FROM discovered_devices WHERE scanHistoryId = :scanId")
    suspend fun deleteDevicesForScan(scanId: Long)

    @Query("DELETE FROM discovered_devices WHERE id = :deviceId")
    suspend fun deleteDeviceById(deviceId: Long)

    @Query("DELETE FROM discovered_devices")
    suspend fun clearAllDevices()

    // --- Custom Device Metadata & Aliases ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCustomAlias(alias: CustomDeviceAliasEntity)

    @Query("SELECT * FROM custom_device_aliases WHERE deviceKey = :deviceKey")
    suspend fun getCustomAlias(deviceKey: String): CustomDeviceAliasEntity?

    @Query("SELECT * FROM custom_device_aliases")
    fun getAllCustomAliases(): Flow<List<CustomDeviceAliasEntity>>

    @Query("SELECT * FROM custom_device_aliases")
    suspend fun getAllCustomAliasesSync(): List<CustomDeviceAliasEntity>

    @Query("DELETE FROM custom_device_aliases WHERE deviceKey = :deviceKey")
    suspend fun deleteCustomAlias(deviceKey: String)

    @Query("DELETE FROM custom_device_aliases")
    suspend fun clearAllCustomAliases()

    // --- Network Alerts ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: AlertEntity): Long

    @Query("SELECT * FROM network_alerts ORDER BY createdAt DESC")
    fun getAllAlerts(): Flow<List<AlertEntity>>

    @Query("SELECT COUNT(*) FROM network_alerts WHERE isRead = 0")
    fun getUnreadAlertsCount(): Flow<Int>

    @Query("UPDATE network_alerts SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllAlertsAsRead()

    @Query("DELETE FROM network_alerts WHERE id = :alertId")
    suspend fun deleteAlert(alertId: Long)

    @Query("DELETE FROM network_alerts")
    suspend fun clearAllAlerts()

    // --- Network Event Timeline ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: NetworkEventEntity): Long

    @Query("SELECT * FROM network_events ORDER BY timestamp DESC LIMIT 200")
    fun getAllEvents(): Flow<List<NetworkEventEntity>>

    @Query("SELECT * FROM network_events WHERE eventType = :type ORDER BY timestamp DESC")
    fun getEventsByType(type: String): Flow<List<NetworkEventEntity>>

    @Query("DELETE FROM network_events WHERE id = :eventId")
    suspend fun deleteEvent(eventId: Long)

    @Query("DELETE FROM network_events")
    suspend fun clearAllEvents()

    // --- Monitored Devices & Availability ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMonitoredDevice(device: MonitoredDeviceEntity)

    @Query("SELECT * FROM monitored_devices WHERE isMonitored = 1 ORDER BY lastChecked DESC")
    fun getAllMonitoredDevices(): Flow<List<MonitoredDeviceEntity>>

    @Query("SELECT * FROM monitored_devices WHERE isMonitored = 1")
    suspend fun getAllMonitoredDevicesSync(): List<MonitoredDeviceEntity>

    @Query("SELECT * FROM monitored_devices WHERE deviceKey = :key")
    suspend fun getMonitoredDevice(key: String): MonitoredDeviceEntity?

    @Query("DELETE FROM monitored_devices WHERE deviceKey = :key")
    suspend fun deleteMonitoredDevice(key: String)

    @Query("DELETE FROM monitored_devices")
    suspend fun clearAllMonitoredDevices()

    // --- Monitored Services ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonitoredService(service: MonitoredServiceEntity): Long

    @Update
    suspend fun updateMonitoredService(service: MonitoredServiceEntity)

    @Query("SELECT * FROM monitored_services WHERE isMonitored = 1 ORDER BY id ASC")
    fun getAllMonitoredServices(): Flow<List<MonitoredServiceEntity>>

    @Query("SELECT * FROM monitored_services WHERE isMonitored = 1")
    suspend fun getAllMonitoredServicesSync(): List<MonitoredServiceEntity>

    @Query("SELECT * FROM monitored_services WHERE deviceIp = :deviceIp")
    fun getMonitoredServicesForDevice(deviceIp: String): Flow<List<MonitoredServiceEntity>>

    @Query("DELETE FROM monitored_services WHERE id = :serviceId")
    suspend fun deleteMonitoredService(serviceId: Long)

    @Query("DELETE FROM monitored_services")
    suspend fun clearAllMonitoredServices()

    // --- Network Profiles ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveNetworkProfile(profile: NetworkProfileEntity): Long

    @Query("SELECT * FROM network_profiles ORDER BY lastUsedAt DESC")
    fun getAllNetworkProfiles(): Flow<List<NetworkProfileEntity>>

    @Query("SELECT * FROM network_profiles WHERE id = :profileId")
    suspend fun getNetworkProfileById(profileId: Long): NetworkProfileEntity?

    @Query("DELETE FROM network_profiles WHERE id = :profileId")
    suspend fun deleteNetworkProfile(profileId: Long)

    // --- Speed Test Results ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpeedTestResult(result: SpeedTestResultEntity): Long

    @Query("SELECT * FROM speed_test_history ORDER BY timestamp DESC LIMIT 50")
    fun getAllSpeedTestResults(): Flow<List<SpeedTestResultEntity>>

    @Query("SELECT * FROM speed_test_history ORDER BY timestamp DESC LIMIT 1")
    fun getLatestSpeedTestResult(): Flow<SpeedTestResultEntity?>

    @Query("DELETE FROM speed_test_history")
    suspend fun clearSpeedTestHistory()

    // --- Cascading delete helpers ---
    @Transaction
    suspend fun deleteScanAndDevices(scanId: Long) {
        deleteDevicesForScan(scanId)
        deleteScanHistory(scanId)
    }

    @Transaction
    suspend fun clearAllHistoryAndDevices() {
        clearAllDevices()
        clearAllScanHistories()
        clearAllAlerts()
        clearAllEvents()
    }
}
