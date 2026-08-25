package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.model.ServicePortInfo
import com.example.ui.components.DeviceTypeIcon
import com.example.ui.components.InfoRow
import com.example.ui.components.OnlineStatusBadge
import com.example.ui.components.RenameDeviceDialog
import com.example.ui.theme.AccentGold
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.ElegantBlueContainer
import com.example.ui.theme.ElegantBluePrimary
import com.example.ui.theme.OfflineRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.ScannerViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceDetailsScreen(
    viewModel: ScannerViewModel,
    onNavigateBack: () -> Unit
) {
    val device by viewModel.selectedDevice.collectAsState()
    val pingLatency by viewModel.pingLatency.collectAsState()
    val isPinging by viewModel.isPinging.collectAsState()
    val serviceScanState by viewModel.serviceScanState.collectAsState()

    var showRenameDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    if (device == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Device Details") },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Device not found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    val currentDev = device!!

    val displayName = when {
        !currentDev.customName.isNullOrBlank() -> currentDev.customName!!
        currentDev.hostname != "Unavailable" && currentDev.hostname.isNotBlank() -> currentDev.hostname
        currentDev.manufacturer != "Unavailable" && currentDev.manufacturer.isNotBlank() -> "${currentDev.manufacturer} Device"
        else -> "Unknown Device (${currentDev.ipAddress})"
    }

    if (showRenameDialog) {
        RenameDeviceDialog(
            currentName = currentDev.customName,
            ipAddress = currentDev.ipAddress,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.updateDeviceCustomName(currentDev, newName)
                showRenameDialog = false
            }
        )
    }

    if (showNotesDialog) {
        var tempNotes by remember { mutableStateOf(currentDev.notes ?: "") }
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text("Edit Device Notes") },
            text = {
                Column {
                    Text(
                        text = "Add custom notes for ${currentDev.ipAddress} (e.g. location, owner, purpose).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempNotes,
                        onValueChange = { tempNotes = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("device_notes_input_field"),
                        placeholder = { Text("Device notes...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElegantBluePrimary,
                            unfocusedBorderColor = DarkOutline
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateDeviceNotes(currentDev, tempNotes)
                        showNotesDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElegantBluePrimary)
                ) {
                    Text("Save Notes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Remove Device") },
            text = { Text("Are you sure you want to remove ${currentDev.ipAddress} from saved devices?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDevice(currentDev.id)
                        showDeleteConfirmDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_device_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Device Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("device_details_back_button")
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
                        onClick = { viewModel.toggleDeviceTrusted(currentDev, !currentDev.isTrusted) },
                        modifier = Modifier.testTag("toggle_trusted_appbar_button")
                    ) {
                        Icon(
                            imageVector = if (currentDev.isTrusted) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Toggle Trusted",
                            tint = if (currentDev.isTrusted) AccentGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showRenameDialog = true },
                        modifier = Modifier.testTag("rename_device_appbar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.testTag("delete_device_appbar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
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
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Hero Device Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("device_hero_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DeviceTypeIcon(
                        deviceType = currentDev.deviceType,
                        size = 68.dp,
                        iconSize = 36.dp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (currentDev.isTrusted) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Trusted",
                                tint = AccentGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = currentDev.ipAddress,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OnlineStatusBadge(
                        isOnline = currentDev.status == "Online",
                        latencyMs = pingLatency ?: currentDev.responseTimeMs
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Quick Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.toggleDeviceTrusted(currentDev, !currentDev.isTrusted) },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("action_trust_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (currentDev.isTrusted) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = if (currentDev.isTrusted) AccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentDev.isTrusted) "Trusted" else "Mark Trusted",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                OutlinedButton(
                    onClick = { showNotesDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("action_notes_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = ElegantBluePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentDev.notes.isNullOrBlank()) "Add Notes" else "Edit Notes",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = { viewModel.pingDevice(currentDev.ipAddress) },
                    enabled = !isPinging,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("action_ping_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElegantBluePrimary,
                        contentColor = Color.White
                    )
                ) {
                    if (isPinging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(imageVector = Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ping", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (pingLatency != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (pingLatency!! > 0) OnlineGreen.copy(alpha = 0.12f)
                        else OfflineRed.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NetworkCheck,
                            contentDescription = null,
                            tint = if (pingLatency!! > 0) OnlineGreen else OfflineRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (pingLatency!! > 0) "Ping latency: ${pingLatency}ms (Host Active)" else "Host did not respond to ICMP ping probe.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (pingLatency!! > 0) OnlineGreen else OfflineRed
                        )
                    }
                }
            }

            // Notes card if present
            if (!currentDev.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DEVICE NOTES",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.sp
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Notes",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { showNotesDialog = true }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentDev.notes!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Technical Specs Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("technical_specs_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "TECHNICAL SPECIFICATIONS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    InfoRow(label = "Assigned Name", value = currentDev.customName ?: "None assigned")
                    InfoRow(label = "IP Address", value = currentDev.ipAddress, isHighlighted = true, isMonospace = true, valueColor = MaterialTheme.colorScheme.primary)
                    InfoRow(label = "MAC Address", value = currentDev.macAddress, isMonospace = true)
                    InfoRow(label = "Hostname", value = currentDev.hostname)
                    InfoRow(label = "Manufacturer", value = currentDev.manufacturer)
                    InfoRow(label = "Device Category", value = currentDev.deviceType)
                    InfoRow(label = "Status", value = currentDev.status)
                    InfoRow(label = "Response Latency", value = "${currentDev.responseTimeMs} ms")
                    InfoRow(label = "Times Detected", value = "${currentDev.timesDetected} scans")
                    InfoRow(label = "First Seen", value = FormatUtils.formatDateTime(currentDev.firstSeen))
                    InfoRow(label = "Last Seen", value = FormatUtils.formatDateTime(currentDev.lastSeen))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Scan Services Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_services_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "SCAN SERVICES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Probes common well-known ports (HTTP, SSH, HTTPS, RTSP, MySQL, etc.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!serviceScanState.isScanning && serviceScanState.ports.isEmpty()) {
                        Button(
                            onClick = { viewModel.scanDeviceServices(currentDev.ipAddress) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("start_service_scan_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElegantBluePrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scan Open Ports & Services", fontWeight = FontWeight.Bold)
                        }
                    } else if (serviceScanState.isScanning) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = ElegantBluePrimary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Scanning ${serviceScanState.ports.size} / 24 ports...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(onClick = { viewModel.cancelServiceScan() }) {
                                Text("Cancel")
                            }
                        }
                    }

                    if (serviceScanState.ports.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))

                        val openPorts = serviceScanState.ports.filter { it.isOpen }

                        if (openPorts.isEmpty() && !serviceScanState.isScanning) {
                            Text(
                                text = "No open common ports discovered.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Open Services (${openPorts.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnlineGreen
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                openPorts.forEach { port ->
                                    PortBadge(port = port)
                                }
                            }
                        }

                        if (!serviceScanState.isScanning) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = { viewModel.scanDeviceServices(currentDev.ipAddress) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Re-scan Services")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PortBadge(port: ServicePortInfo) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(OnlineGreen.copy(alpha = 0.12f))
            .border(1.dp, OnlineGreen.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(OnlineGreen)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${port.port} • ${port.name}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = OnlineGreen
            )
        }
    }
}
