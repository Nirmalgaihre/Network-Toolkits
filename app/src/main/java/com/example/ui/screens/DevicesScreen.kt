package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.DiscoveredDeviceEntity
import com.example.ui.components.DeviceCard
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.ElegantBluePrimary
import com.example.ui.viewmodel.ScannerViewModel

enum class DeviceFilterCategory {
    ALL,
    CONNECTED,
    TRUSTED,
    NEW,
    OFFLINE
}

enum class DeviceSortOption(val label: String) {
    IP_ADDRESS("IP Address"),
    NAME("Device Name"),
    LATENCY("Response Time"),
    LAST_SEEN("Last Seen"),
    MANUFACTURER("Manufacturer")
}

@Composable
fun DevicesScreen(
    viewModel: ScannerViewModel,
    onNavigateBack: () -> Unit,
    onDeviceSelected: (DiscoveredDeviceEntity) -> Unit,
    onScanAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val devices by viewModel.currentDevices.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DeviceFilterCategory.ALL) }
    var selectedSort by remember { mutableStateOf(DeviceSortOption.IP_ADDRESS) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Filtering logic
    val filteredDevices = remember(devices, searchQuery, selectedCategory, selectedSort) {
        val query = searchQuery.trim().lowercase()

        devices.filter { device ->
            // Category match
            val categoryMatch = when (selectedCategory) {
                DeviceFilterCategory.ALL -> true
                DeviceFilterCategory.CONNECTED -> device.status == "Online"
                DeviceFilterCategory.TRUSTED -> device.isTrusted
                DeviceFilterCategory.NEW -> device.isNewDevice
                DeviceFilterCategory.OFFLINE -> device.status != "Online"
            }

            // Search query match
            val searchMatch = query.isBlank() ||
                    device.ipAddress.lowercase().contains(query) ||
                    device.macAddress.lowercase().contains(query) ||
                    device.hostname.lowercase().contains(query) ||
                    device.manufacturer.lowercase().contains(query) ||
                    (device.customName?.lowercase()?.contains(query) == true) ||
                    (device.notes?.lowercase()?.contains(query) == true)

            categoryMatch && searchMatch
        }.let { list ->
            // Sorting logic
            when (selectedSort) {
                DeviceSortOption.IP_ADDRESS -> list.sortedWith(compareBy { ipToLong(it.ipAddress) })
                DeviceSortOption.NAME -> list.sortedBy { it.customName ?: it.hostname }
                DeviceSortOption.LATENCY -> list.sortedBy { it.responseTimeMs }
                DeviceSortOption.LAST_SEEN -> list.sortedByDescending { it.lastSeen }
                DeviceSortOption.MANUFACTURER -> list.sortedBy { it.manufacturer }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onScanAgain,
                containerColor = ElegantBluePrimary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("scan_again_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Radar,
                    contentDescription = "Scan Subnet",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Discovered Devices",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filteredDevices.size} of ${devices.size} total detected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("sort_devices_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = "Sort Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        DeviceSortOption.values().forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (option == selectedSort) FontWeight.Bold else FontWeight.Normal,
                                        color = if (option == selectedSort) ElegantBluePrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    selectedSort = option
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("device_search_field"),
                placeholder = {
                    Text(
                        text = "Search by IP, MAC, hostname, or vendor...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElegantBluePrimary,
                    unfocusedBorderColor = DarkOutline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Category Filter Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChipItem(
                        label = "All (${devices.size})",
                        isSelected = selectedCategory == DeviceFilterCategory.ALL,
                        onClick = { selectedCategory = DeviceFilterCategory.ALL }
                    )
                }
                item {
                    val count = devices.count { it.status == "Online" }
                    FilterChipItem(
                        label = "Connected ($count)",
                        isSelected = selectedCategory == DeviceFilterCategory.CONNECTED,
                        onClick = { selectedCategory = DeviceFilterCategory.CONNECTED }
                    )
                }
                item {
                    val count = devices.count { it.isTrusted }
                    FilterChipItem(
                        label = "Trusted ($count)",
                        isSelected = selectedCategory == DeviceFilterCategory.TRUSTED,
                        onClick = { selectedCategory = DeviceFilterCategory.TRUSTED }
                    )
                }
                item {
                    val count = devices.count { it.isNewDevice }
                    FilterChipItem(
                        label = "New ($count)",
                        isSelected = selectedCategory == DeviceFilterCategory.NEW,
                        onClick = { selectedCategory = DeviceFilterCategory.NEW }
                    )
                }
                item {
                    val count = devices.count { it.status != "Online" }
                    FilterChipItem(
                        label = "Offline ($count)",
                        isSelected = selectedCategory == DeviceFilterCategory.OFFLINE,
                        onClick = { selectedCategory = DeviceFilterCategory.OFFLINE }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Device List
            if (filteredDevices.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.DevicesOther,
                    title = if (devices.isEmpty()) "No Devices Scanned Yet" else "No Matching Devices",
                    description = if (devices.isEmpty()) "Tap the scan button below to discover all active devices on your local Wi-Fi subnet." else "No devices matched your search or active filter.",
                    actionButtonText = if (devices.isEmpty()) "Start Subnet Scan" else null,
                    onActionClick = if (devices.isEmpty()) onScanAgain else null,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredDevices, key = { it.id }) { device ->
                        DeviceCard(
                            device = device,
                            onClick = {
                                viewModel.selectDevice(device)
                                onDeviceSelected(device)
                            }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) ElegantBluePrimary else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (isSelected) ElegantBluePrimary else DarkOutline,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun ipToLong(ip: String): Long {
    return try {
        val parts = ip.split(".").map { it.toLong() }
        if (parts.size == 4) {
            (parts[0] shl 24) or (parts[1] shl 16) or (parts[2] shl 8) or parts[3]
        } else 0L
    } catch (_: Exception) {
        0L
    }
}
