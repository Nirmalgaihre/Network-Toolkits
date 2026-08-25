package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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

@Database(
    entities = [
        ScanHistoryEntity::class,
        DiscoveredDeviceEntity::class,
        CustomDeviceAliasEntity::class,
        AlertEntity::class,
        NetworkEventEntity::class,
        MonitoredDeviceEntity::class,
        MonitoredServiceEntity::class,
        NetworkProfileEntity::class,
        SpeedTestResultEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun networkDao(): NetworkDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "network_toolkit_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
