package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.DiscoveredDeviceEntity
import com.example.ui.components.DeviceCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InfoRow
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.ScannerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailsScreen(
    scanId: Long,
    viewModel: ScannerViewModel,
    onNavigateBack: () -> Unit,
    onDeviceSelected: (DiscoveredDeviceEntity) -> Unit
) {
    val devices by viewModel.currentDevices.collectAsState()
    val allScans by viewModel.scanHistory.collectAsState()
    val scanRecord = allScans.find { it.id == scanId }

    LaunchedEffect(scanId) {
        viewModel.loadDevicesForScan(scanId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Scan Snapshot",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (scanRecord != null) {
                            Text(
                                text = FormatUtils.formatDateTime(scanRecord.startedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("history_details_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.deleteScan(scanId)
                            onNavigateBack()
                        },
                        modifier = Modifier.testTag("delete_this_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Scan",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (scanRecord != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        InfoRow(label = "Subnet", value = scanRecord.networkSubnet, isHighlighted = true, isMonospace = true, valueColor = MaterialTheme.colorScheme.primary)
                        InfoRow(label = "Gateway", value = scanRecord.gateway, isMonospace = true)
                        InfoRow(label = "Devices Discovered", value = "${scanRecord.deviceCount} hosts")
                        InfoRow(label = "Duration", value = FormatUtils.formatDuration(scanRecord.durationMs))
                        if (scanRecord.wifiSsid != null) {
                            InfoRow(label = "Wi-Fi SSID", value = scanRecord.wifiSsid)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (devices.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.DevicesOther,
                    title = "No devices in this snapshot",
                    description = "No reachable devices were recorded during this scan cycle."
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(devices, key = { it.id.toString() + "_" + it.ipAddress }) { device ->
                        DeviceCard(
                            device = device,
                            onClick = {
                                viewModel.selectDevice(device)
                                onDeviceSelected(device)
                            }
                        )
                    }
                }
            }
        }
    }
}
