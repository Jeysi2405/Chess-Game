package com.jeysi.chess.ui.screens

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.multiplayer.BluetoothTransport
import com.jeysi.chess.multiplayer.ConnectionState
import com.jeysi.chess.multiplayer.DiscoveredPeer
import com.jeysi.chess.multiplayer.MultiplayerManager
import com.jeysi.chess.multiplayer.MultiplayerTransportType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerLobbyScreen(
    uiState: ChessUiState,
    multiplayer: MultiplayerManager,
    onSwitchTransport: (MultiplayerTransportType) -> Unit,
    onPlayerNameChange: (String) -> Unit,
    onSelectHostColor: (PieceColor) -> Unit,
    onHostWifi: () -> Unit,
    onJoinWifi: (String) -> Unit,
    onHostBluetooth: () -> Unit,
    onJoinBluetooth: (DiscoveredPeer) -> Unit,
    onCancelConnection: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var directIp by remember { mutableStateOf(multiplayer.guessHotspotHostIp()) }
    var hasBtPerm by remember { mutableStateOf(BluetoothTransport.hasPermissions(context)) }
    val localIps = remember(uiState.connectionState) { multiplayer.getLocalIps() }

    val btPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasBtPerm = results.values.all { it }
        if (hasBtPerm) {
            multiplayer.refreshBluetoothPaired()
        }
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    LaunchedEffect(uiState.lobbyTransport, hasBtPerm) {
        if (uiState.lobbyTransport == MultiplayerTransportType.BLUETOOTH && hasBtPerm) {
            multiplayer.refreshBluetoothPaired()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Local Multiplayer") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Transport switcher
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MultiplayerTransportType.entries.forEachIndexed { idx, type ->
                    SegmentedButton(
                        selected = uiState.lobbyTransport == type,
                        onClick = { onSwitchTransport(type) },
                        shape = SegmentedButtonDefaults.itemShape(idx, MultiplayerTransportType.entries.size),
                        icon = {
                            Icon(
                                imageVector = if (type == MultiplayerTransportType.HOTSPOT_WIFI) {
                                    Icons.Rounded.WifiTethering
                                } else {
                                    Icons.Rounded.Bluetooth
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    ) {
                        Text(type.label)
                    }
                }
            }

            // Player Name & Host Color
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.localPlayerName,
                        onValueChange = onPlayerNameChange,
                        label = { Text("Your Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Host plays:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FilterChip(
                            selected = uiState.config.playerColor == PieceColor.WHITE,
                            onClick = { onSelectHostColor(PieceColor.WHITE) },
                            label = { Text("White") }
                        )
                        FilterChip(
                            selected = uiState.config.playerColor == PieceColor.BLACK,
                            onClick = { onSelectHostColor(PieceColor.BLACK) },
                            label = { Text("Black") }
                        )
                    }

                    Text(
                        text = "Time Control: ${uiState.config.timeControl.category.label} (${uiState.config.timeControl.label})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active connection status banner
            when (val conn = uiState.connectionState) {
                is ConnectionState.Hosting -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Waiting for opponent to join...",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = conn.localInfo,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedButton(onClick = onCancelConnection) {
                                Text("Stop Hosting")
                            }
                        }
                    }
                }
                is ConnectionState.Connecting -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Connecting to ${conn.targetName}...",
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = onCancelConnection) {
                                Text("Cancel")
                            }
                        }
                    }
                }
                is ConnectionState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = conn.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                else -> Unit
            }

            if (uiState.lobbyTransport == MultiplayerTransportType.HOTSPOT_WIFI) {
                HotspotWifiSection(
                    localIps = localIps,
                    directIp = directIp,
                    onDirectIpChange = { directIp = it },
                    discoveredPeers = uiState.wifiPeers,
                    onHostWifi = onHostWifi,
                    onJoinWifi = onJoinWifi
                )
            } else {
                BluetoothSection(
                    hasPermissions = hasBtPerm,
                    isBluetoothAvailable = multiplayer.isBluetoothAvailable(),
                    isBluetoothEnabled = multiplayer.isBluetoothEnabled(),
                    isScanning = uiState.isScanningBluetooth,
                    peers = uiState.bluetoothPeers,
                    onRequestPermissions = {
                        btPermLauncher.launch(BluetoothTransport.requiredPermissions())
                    },
                    onMakeDiscoverable = {
                        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180)
                        }
                        discoverableLauncher.launch(intent)
                    },
                    onHostBluetooth = onHostBluetooth,
                    onScanBluetooth = { multiplayer.startBluetoothDiscovery() },
                    onJoinBluetooth = onJoinBluetooth
                )
            }
        }
    }
}

@Composable
private fun HotspotWifiSection(
    localIps: List<String>,
    directIp: String,
    onDirectIpChange: (String) -> Unit,
    discoveredPeers: List<DiscoveredPeer>,
    onHostWifi: () -> Unit,
    onJoinWifi: (String) -> Unit
) {
    // Host Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Host over Hotspot or Wi-Fi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Turn on Mobile Hotspot on this phone (or connect both phones to the same Wi-Fi), then tap Host Match.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (localIps.isNotEmpty()) {
                Text(
                    text = "This device IP: ${localIps.joinToString(", ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Button(
                onClick = onHostWifi,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.WifiTethering, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Host Match")
            }
        }
    }

    // Join Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Join Nearby Match",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (discoveredPeers.isEmpty()) {
                Text(
                    text = "Listening for nearby hosted games on this Wi-Fi/Hotspot...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                discoveredPeers.forEach { peer ->
                    val tc = TimeControl.byId(peer.timeControlId ?: "rapid_10_0")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peer.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${peer.address} • ${tc.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = { onJoinWifi(peer.address) }) {
                            Text("Join")
                        }
                    }
                    HorizontalDivider()
                }
            }

            Text(
                text = "Or connect directly by Host IP (hotspot gateway pre-filled):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = directIp,
                    onValueChange = onDirectIpChange,
                    label = { Text("Host IP") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onJoinWifi(directIp) },
                    modifier = Modifier.height(54.dp)
                ) {
                    Text("Connect")
                }
            }
        }
    }
}

@Composable
private fun BluetoothSection(
    hasPermissions: Boolean,
    isBluetoothAvailable: Boolean,
    isBluetoothEnabled: Boolean,
    isScanning: Boolean,
    peers: List<DiscoveredPeer>,
    onRequestPermissions: () -> Unit,
    onMakeDiscoverable: () -> Unit,
    onHostBluetooth: () -> Unit,
    onScanBluetooth: () -> Unit,
    onJoinBluetooth: (DiscoveredPeer) -> Unit
) {
    if (!isBluetoothAvailable) {
        Card(shape = RoundedCornerShape(16.dp)) {
            Text(
                text = "Bluetooth hardware is not available on this device.",
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    if (!hasPermissions) {
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Bluetooth Permissions Needed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Grant Bluetooth permission to find nearby phones and play directly without internet or Wi-Fi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onRequestPermissions, modifier = Modifier.fillMaxWidth()) {
                    Text("Allow Bluetooth Access")
                }
            }
        }
        return
    }

    if (!isBluetoothEnabled) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Bluetooth is turned off. Please enable Bluetooth in your phone's quick settings.",
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(16.dp)
            )
        }
    }

    // Host Bluetooth Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Host over Bluetooth",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Tap Host Match, and if the phones aren't paired yet, tap Make Discoverable so your friend can spot you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onHostBluetooth,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Host Match")
                }
                OutlinedButton(onClick = onMakeDiscoverable) {
                    Text("Discoverable")
                }
            }
        }
    }

    // Join Bluetooth Card
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paired & Nearby Devices",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = onScanBluetooth, enabled = !isScanning) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Scanning")
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan")
                    }
                }
            }

            if (peers.isEmpty()) {
                Text(
                    text = "No Bluetooth devices listed yet. Pair the phones in Settings or tap Scan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                peers.forEach { peer ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peer.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (peer.isPaired) "Paired • ${peer.address}" else "Nearby • ${peer.address}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = { onJoinBluetooth(peer) }) {
                            Text("Join")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
