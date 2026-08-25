package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.DiscoveredDeviceEntity
import com.example.network.WifiQrUtil
import com.example.network.model.ConnectivityCheckResult
import com.example.network.model.DnsLookupResult
import com.example.network.model.PingResult
import com.example.ui.components.NetworkTopologyView
import com.example.ui.theme.AccentGold
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.ElegantBlueContainer
import com.example.ui.theme.ElegantBluePrimary
import com.example.ui.theme.OfflineRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.viewmodel.ScannerViewModel

@Composable
fun ToolsScreen(
    viewModel: ScannerViewModel,
    onNavigateToDeviceDetails: (DiscoveredDeviceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val networkInfo by viewModel.networkInfo.collectAsState()
    val devices by viewModel.currentDevices.collectAsState()
    val pingResult by viewModel.pingToolResult.collectAsState()
    val dnsResult by viewModel.dnsLookupResult.collectAsState()
    val connectivityResult by viewModel.connectivityResult.collectAsState()

    var selectedToolIndex by remember { mutableIntStateOf(0) }
    val toolTabs = listOf("Ping", "DNS Lookup", "Connectivity", "Topology", "QR Parser", "Statistics")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Diagnostic Tools",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Network analysis, reachability & DNS testing",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Tool Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedToolIndex,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = ElegantBluePrimary,
                edgePadding = 20.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedToolIndex]),
                        color = ElegantBluePrimary
                    )
                },
                divider = {}
            ) {
                toolTabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedToolIndex == index,
                        onClick = { selectedToolIndex = index },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedToolIndex == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedToolIndex == index) ElegantBluePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = DarkOutline, thickness = 1.dp)

            // Tab Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                when (selectedToolIndex) {
                    0 -> PingToolView(
                        defaultTarget = if (networkInfo.gatewayIp != "Unavailable") networkInfo.gatewayIp else "1.1.1.1",
                        pingResult = pingResult,
                        onExecutePing = { host -> viewModel.runPingTool(host) }
                    )
                    1 -> DnsLookupToolView(
                        dnsResult = dnsResult,
                        onExecuteLookup = { domain -> viewModel.runDnsLookup(domain) }
                    )
                    2 -> ConnectivityCheckView(
                        result = connectivityResult,
                        onRunCheck = { viewModel.runConnectivityCheck() }
                    )
                    3 -> NetworkTopologyView(
                        networkInfo = networkInfo,
                        devices = devices,
                        onDeviceClick = onNavigateToDeviceDetails
                    )
                    4 -> WifiQrParserToolView()
                    5 -> NetworkStatsToolView(
                        devices = devices,
                        networkInfo = networkInfo
                    )
                }
            }
        }
    }
}

// ---------------------- 1. PING TOOL VIEW ----------------------
@Composable
private fun PingToolView(
    defaultTarget: String,
    pingResult: PingResult,
    onExecutePing: (String) -> Unit
) {
    var targetHost by remember { mutableStateOf(defaultTarget) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "ICMP / TCP PING TEST",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = targetHost,
                    onValueChange = { targetHost = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ping_target_field"),
                    placeholder = { Text("Enter IP or hostname (e.g., 1.1.1.1)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElegantBluePrimary,
                        unfocusedBorderColor = DarkOutline
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("1.1.1.1", "8.8.8.8", "google.com").forEach { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, DarkOutline, RoundedCornerShape(8.dp))
                                .clickable { targetHost = preset }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { onExecutePing(targetHost) },
                    enabled = !pingResult.isExecuting && targetHost.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_ping_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElegantBluePrimary)
                ) {
                    if (pingResult.isExecuting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pinging...")
                    } else {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Ping Test", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (pingResult.targetHost.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PING RESULTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (pingResult.isReachable) "Reachable" else if (pingResult.isExecuting) "Probing..." else "Unreachable",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (pingResult.isReachable) OnlineGreen else OfflineRed
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(label = "Avg RTT", value = "${pingResult.averageLatencyMs} ms", modifier = Modifier.weight(1f))
                        MetricPill(label = "Min / Max", value = "${pingResult.minLatencyMs}/${pingResult.maxLatencyMs} ms", modifier = Modifier.weight(1f))
                        MetricPill(label = "Loss", value = "${pingResult.packetLossPercent}%", modifier = Modifier.weight(1f))
                    }

                    if (pingResult.roundTripTimes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Packet Latencies: ${pingResult.roundTripTimes.joinToString(", ") { "${it}ms" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (pingResult.error != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = pingResult.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = OfflineRed
                        )
                    }
                }
            }
        }
    }
}

// ---------------------- 2. DNS LOOKUP VIEW ----------------------
@Composable
private fun DnsLookupToolView(
    dnsResult: DnsLookupResult,
    onExecuteLookup: (String) -> Unit
) {
    var domain by remember { mutableStateOf("google.com") }
    val clipboardManager = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "DNS RESOLUTION LOOKUP",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dns_domain_field"),
                    placeholder = { Text("Domain name (e.g., example.com)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElegantBluePrimary,
                        unfocusedBorderColor = DarkOutline
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { onExecuteLookup(domain) },
                    enabled = !dnsResult.isExecuting && domain.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_dns_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElegantBluePrimary)
                ) {
                    if (dnsResult.isExecuting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Resolving...")
                    } else {
                        Icon(imageVector = Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Resolve Domain", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (dnsResult.domain.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RESOLVED RECORDS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${dnsResult.queryTimeMs} ms lookup",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (dnsResult.canonicalHost != null && dnsResult.canonicalHost != dnsResult.domain) {
                        Text(
                            text = "Canonical: ${dnsResult.canonicalHost}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (dnsResult.records.isEmpty() && dnsResult.error != null) {
                        Text(
                            text = dnsResult.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = OfflineRed
                        )
                    } else {
                        dnsResult.records.forEach { record ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (record.type == "IPv4") ElegantBlueContainer else MaterialTheme.colorScheme.background)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = record.type,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (record.type == "IPv4") ElegantBluePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = record.ip,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                IconButton(
                                    onClick = { clipboardManager.setText(AnnotatedString(record.ip)) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy IP",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- 3. CONNECTIVITY CHECK VIEW ----------------------
@Composable
private fun ConnectivityCheckView(
    result: ConnectivityCheckResult,
    onRunCheck: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "4-STAGE CONNECTIVITY AUDIT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Verifies your connection across local Wi-Fi, gateway router, DNS resolution, and global internet endpoints.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onRunCheck,
                    enabled = !result.isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_connectivity_check_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElegantBluePrimary)
                ) {
                    if (result.isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Auditing Stages...")
                    } else {
                        Icon(imageVector = Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Diagnostic Audit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DiagnosticStageRow(
                    stageNumber = 1,
                    title = "Local Wi-Fi Interface",
                    subtitle = if (result.wifiConnected) "Local interface active" else "No local network",
                    isSuccess = result.wifiConnected
                )

                DiagnosticStageRow(
                    stageNumber = 2,
                    title = "Default Gateway Router",
                    subtitle = if (result.gatewayReachable) "Gateway reachable (${result.gatewayLatencyMs ?: 0} ms)" else "Gateway probe failed",
                    isSuccess = result.gatewayReachable
                )

                DiagnosticStageRow(
                    stageNumber = 3,
                    title = "DNS Name Resolution",
                    subtitle = if (result.dnsWorking) "DNS operational (${result.dnsLatencyMs ?: 0} ms)" else "DNS resolution timed out",
                    isSuccess = result.dnsWorking
                )

                DiagnosticStageRow(
                    stageNumber = 4,
                    title = "Internet / WAN Endpoint",
                    subtitle = if (result.internetReachable) "Internet connected (${result.internetLatencyMs ?: 0} ms)" else "External internet unreachable",
                    isSuccess = result.internetReachable
                )

                if (result.message != null) {
                    HorizontalDivider(color = DarkOutline, thickness = 1.dp)
                    Text(
                        text = result.message,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (result.internetReachable) OnlineGreen else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStageRow(
    stageNumber: Int,
    title: String,
    subtitle: String,
    isSuccess: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isSuccess) OnlineGreen.copy(alpha = 0.15f) else OfflineRed.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (isSuccess) OnlineGreen else OfflineRed,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = "$stageNumber. $title",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------- 4. WI-FI QR PARSER VIEW ----------------------
@Composable
private fun WifiQrParserToolView() {
    var rawInput by remember { mutableStateOf("WIFI:T:WPA;S:HomeNetwork;P:SuperSecret123;;") }
    var parsedResult by remember { mutableStateOf(WifiQrUtil.parseWifiQrString(rawInput)) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "WI-FI QR CODE PARSER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Decode any standard Wi-Fi Alliance QR payload into clear SSID and security credentials.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = rawInput,
                    onValueChange = {
                        rawInput = it
                        parsedResult = WifiQrUtil.parseWifiQrString(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_parser_input_field"),
                    placeholder = { Text("Paste raw QR text (WIFI:T:WPA;S:...;)") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElegantBluePrimary,
                        unfocusedBorderColor = DarkOutline
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (parsedResult != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PARSED NETWORK CREDENTIALS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    ParsedItemRow(label = "Network SSID", value = parsedResult!!.ssid)
                    ParsedItemRow(label = "Security Protocol", value = parsedResult!!.securityType)
                    ParsedItemRow(
                        label = "Wi-Fi Password",
                        value = if (parsedResult!!.password.isNotEmpty()) parsedResult!!.password else "Open Network (None)"
                    )
                    ParsedItemRow(
                        label = "Hidden SSID",
                        value = if (parsedResult!!.isHidden) "Yes (Hidden)" else "No (Broadcast)"
                    )
                }
            }
        }
    }
}

@Composable
private fun ParsedItemRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ---------------------- 5. NETWORK STATS VIEW ----------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetworkStatsToolView(
    devices: List<DiscoveredDeviceEntity>,
    networkInfo: com.example.network.model.NetworkStateInfo
) {
    val onlineCount = devices.count { it.status == "Online" }
    val offlineCount = devices.count { it.status != "Online" }
    val avgLatency = if (devices.isNotEmpty()) devices.map { it.responseTimeMs }.average().toLong() else 0L

    val typeGroups = devices.groupBy { it.deviceType }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "NETWORK INVENTORY SUMMARY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricPill(label = "Total Hosts", value = "${devices.size}", modifier = Modifier.weight(1f))
                    MetricPill(label = "Online", value = "$onlineCount", modifier = Modifier.weight(1f))
                    MetricPill(label = "Avg Latency", value = "$avgLatency ms", modifier = Modifier.weight(1f))
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "DEVICE TYPE DISTRIBUTION",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (devices.isEmpty()) {
                    Text(
                        text = "Run a subnet scan to view device distribution.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    typeGroups.forEach { (type, list) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = type,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${list.size} (${(list.size * 100) / devices.size}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = ElegantBluePrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, DarkOutline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
