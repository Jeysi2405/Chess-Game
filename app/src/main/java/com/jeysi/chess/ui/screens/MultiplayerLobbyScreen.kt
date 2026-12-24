package com.jeysi.chess.ui.screens

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.model.ProfileAvatar
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.multiplayer.BluetoothTransport
import com.jeysi.chess.multiplayer.ConnectionState
import com.jeysi.chess.multiplayer.DiscoveredPeer
import com.jeysi.chess.multiplayer.MultiplayerManager
import com.jeysi.chess.multiplayer.MultiplayerTransportType
import com.jeysi.chess.ui.components.AnimatedColorToggle
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.TimeControlSheet
import com.jeysi.chess.ui.components.tactilePressScale
import com.jeysi.chess.ui.theme.ChessTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerLobbyScreen(
    uiState: ChessUiState,
    multiplayer: MultiplayerManager,
    onSwitchTransport: (MultiplayerTransportType) -> Unit,
    onPlayerNameChange: (String) -> Unit,
    onSelectAvatar: (ProfileAvatar) -> Unit,
    onSelectHostColor: (PieceColor) -> Unit,
    onSelectTimeControl: (TimeControl) -> Unit,
    onHostWifi: () -> Unit,
    onJoinWifi: (String) -> Unit,
    onHostBluetooth: () -> Unit,
    onJoinBluetooth: (DiscoveredPeer) -> Unit,
    onCancelConnection: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val context = LocalContext.current
    var directIp by remember { mutableStateOf(multiplayer.guessHotspotHostIp()) }
    var hasBtPerm by remember { mutableStateOf(BluetoothTransport.hasPermissions(context)) }
    var showTimeSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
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

    BackHandler(onBack = onBack)

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary,
        focusedBorderColor = c.borderSelected,
        unfocusedBorderColor = c.border,
        focusedLabelColor = c.textPrimary,
        unfocusedLabelColor = c.textSecondary,
        cursorColor = c.textPrimary,
        focusedContainerColor = c.screenBg,
        unfocusedContainerColor = c.screenBg
    )

    Scaffold(
        containerColor = c.screenBg,
        contentColor = c.textPrimary,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = c.screenBg,
                    titleContentColor = c.textPrimary
                ),
                title = {
                    Text(
                        text = "Multiplayer",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary
                    )
                },
                navigationIcon = {
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_arrow_left_regular,
                        contentDescription = "Back",
                        onClick = onBack,
                        tint = c.iconDefault,
                        iconSize = 21.dp,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Pill transport switcher (Hotspot / Wi-Fi | Bluetooth)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(c.cardBg)
                    .border(1.dp, c.border, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MultiplayerTransportType.entries.forEach { type ->
                    val selected = uiState.lobbyTransport == type
                    val iconRes = when (type) {
                        MultiplayerTransportType.HOTSPOT_WIFI ->
                            if (selected) R.drawable.ic_ph_broadcast_fill else R.drawable.ic_ph_broadcast_regular
                        MultiplayerTransportType.BLUETOOTH ->
                            if (selected) R.drawable.ic_ph_bluetooth_fill else R.drawable.ic_ph_bluetooth_regular
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) c.accentBg else c.cardBg)
                            .clickable { onSwitchTransport(type) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhosphorIcon(
                            resId = iconRes,
                            contentDescription = null,
                            tint = if (selected) c.accentFg else c.iconDefault,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) c.accentFg else c.textSecondary
                        )
                    }
                }
            }

            // Connection status strip
            when (val conn = uiState.connectionState) {
                is ConnectionState.Hosting -> {
                    Surface(
                        color = c.cardSelectedBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.border(1.dp, c.border, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = c.accentBg
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Waiting for opponent",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = conn.localInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            TextButton(onClick = onCancelConnection, shape = CircleShape) {
                                Text("Stop", color = c.textPrimary)
                            }
                        }
                    }
                }
                is ConnectionState.Connecting -> {
                    Surface(
                        color = c.cardSelectedBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.border(1.dp, c.border, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = c.accentBg
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Connecting to ${conn.targetName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onCancelConnection, shape = CircleShape) {
                                Text("Cancel", color = c.textPrimary)
                            }
                        }
                    }
                }
                is ConnectionState.Error -> {
                    Surface(
                        color = c.dangerBg,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = conn.message,
                            color = c.dangerFg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
                else -> Unit
            }

            // Profile Settings Card (Avatar + Display Name)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.cardBg)
                    .border(1.dp, c.border, RoundedCornerShape(20.dp))
                    .tactilePressScale(pressedScale = 0.985f) { showProfileSheet = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatarBadge(
                    avatar = uiState.localPlayerAvatar,
                    sizeDp = 42.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PROFILE",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = c.textMuted,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = uiState.localPlayerName.ifBlank { "Player" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.cardElevatedBg)
                        .border(1.dp, c.border, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_pencil_regular,
                        contentDescription = null,
                        tint = c.textPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary
                    )
                }
            }

            // Customizable Match Time & Host Side
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.cardBg)
                    .border(1.dp, c.border, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Customizable Match Time row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTimeSheet = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Time Control",
                            style = MaterialTheme.typography.bodyLarge,
                            color = c.textPrimary
                        )
                        Text(
                            text = "Tap to customize match clock",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.cardElevatedBg)
                            .border(1.dp, c.border, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = uiState.config.timeControl.shortSummary(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_caret_right_regular,
                        contentDescription = null,
                        tint = c.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = c.divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Host plays",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedColorToggle(
                        selected = uiState.config.playerColor,
                        onSelect = onSelectHostColor
                    )
                }
            }

            if (uiState.lobbyTransport == MultiplayerTransportType.HOTSPOT_WIFI) {
                HotspotWifiBentoSection(
                    localIps = localIps,
                    directIp = directIp,
                    onDirectIpChange = { directIp = it },
                    discoveredPeers = uiState.wifiPeers,
                    textFieldColors = textFieldColors,
                    onHostWifi = onHostWifi,
                    onJoinWifi = onJoinWifi
                )
            } else {
                BluetoothBentoSection(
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

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showTimeSheet) {
        TimeControlSheet(
            selected = uiState.config.timeControl,
            onSelect = onSelectTimeControl,
            onDismiss = { showTimeSheet = false }
        )
    }

    if (showProfileSheet) {
        SmoothBottomSheet(
            title = "Profile Settings",
            onDismiss = { showProfileSheet = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileAvatarBadge(
                        avatar = uiState.localPlayerAvatar,
                        sizeDp = 52.dp
                    )
                    OutlinedTextField(
                        value = uiState.localPlayerName,
                        onValueChange = onPlayerNameChange,
                        label = { Text("Display Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PROFILE AVATAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                        letterSpacing = 1.sp
                    )
                    ProfileAvatar.entries.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { avatar ->
                                val isSel = uiState.localPlayerAvatar == avatar
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSel) c.cardSelectedBg else c.screenBg)
                                        .border(
                                            width = if (isSel) 1.5.dp else 1.dp,
                                            color = if (isSel) c.borderSelected else c.border,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .tactilePressScale(pressedScale = 0.94f) { onSelectAvatar(avatar) }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ProfileAvatarBadge(avatar = avatar, sizeDp = 36.dp)
                                    Text(
                                        text = avatar.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (isSel) c.textPrimary else c.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { showProfileSheet = false },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBg,
                        contentColor = c.accentFg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatarBadge(
    avatar: ProfileAvatar,
    sizeDp: androidx.compose.ui.unit.Dp
) {
    val iconRes = when (avatar) {
        ProfileAvatar.CLASSIC -> R.drawable.ic_ph_user_fill
        ProfileAvatar.EMERALD -> R.drawable.ic_ph_chess_pawn_regular
        ProfileAvatar.ROYAL -> R.drawable.ic_ph_crown_fill
        ProfileAvatar.GOLD -> R.drawable.ic_ph_trophy_fill
        ProfileAvatar.CRIMSON -> R.drawable.ic_ph_strategy_regular
        ProfileAvatar.VIOLET -> R.drawable.ic_ph_chess_knight_regular
        ProfileAvatar.TEAL -> R.drawable.ic_ph_game_controller_regular
        ProfileAvatar.ROSE -> R.drawable.ic_ph_robot_fill
    }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color(avatar.bgHex)),
        contentAlignment = Alignment.Center
    ) {
        PhosphorIcon(
            resId = iconRes,
            contentDescription = avatar.label,
            tint = Color(avatar.fgHex),
            modifier = Modifier.size(sizeDp * 0.52f)
        )
    }
}

@Composable
private fun LobbySectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ChessTheme.colors.textMuted,
        letterSpacing = 1.sp
    )
}

@Composable
private fun HotspotWifiBentoSection(
    localIps: List<String>,
    directIp: String,
    onDirectIpChange: (String) -> Unit,
    discoveredPeers: List<DiscoveredPeer>,
    textFieldColors: androidx.compose.material3.TextFieldColors,
    onHostWifi: () -> Unit,
    onJoinWifi: (String) -> Unit
) {
    val c = ChessTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.cardBg)
            .border(1.dp, c.border, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LobbySectionLabel("HOST")
        if (localIps.isNotEmpty()) {
            Text(
                text = "Your IP × ${localIps.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        }
        Button(
            onClick = onHostWifi,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.accentBg,
                contentColor = c.accentFg
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Host Match", fontWeight = FontWeight.SemiBold)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.cardBg)
            .border(1.dp, c.border, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LobbySectionLabel("JOIN")

        if (discoveredPeers.isEmpty()) {
            Text(
                text = "Listening on local Wi-Fi / hotspot",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        } else {
            discoveredPeers.forEachIndexed { idx, peer ->
                val tc = TimeControl.byId(peer.timeControlId ?: "rapid_10_0")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = peer.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = c.textPrimary
                        )
                        Text(
                            text = "${peer.address} × ${tc.shortSummary()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                    OutlinedButton(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, c.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                        onClick = { onJoinWifi(peer.address) }
                    ) {
                        Text("Join")
                    }
                }
                if (idx < discoveredPeers.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = directIp,
                onValueChange = onDirectIpChange,
                label = { Text("Host IP") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { onJoinWifi(directIp) },
                shape = CircleShape,
                border = BorderStroke(1.dp, c.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                modifier = Modifier.height(50.dp)
            ) {
                Text("Connect")
            }
        }
    }
}

@Composable
private fun BluetoothBentoSection(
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
    val c = ChessTheme.colors

    if (!isBluetoothAvailable) {
        Text(
            text = "Bluetooth is unavailable on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary
        )
        return
    }

    if (!hasPermissions) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(c.cardBg)
                .border(1.dp, c.border, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Allow Bluetooth access to host or find nearby phones.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
            Button(
                onClick = onRequestPermissions,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accentBg,
                    contentColor = c.accentFg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Allow Bluetooth", fontWeight = FontWeight.SemiBold)
            }
        }
        return
    }

    if (!isBluetoothEnabled) {
        Text(
            text = "Turn on Bluetooth in system settings to continue.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.danger
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.cardBg)
            .border(1.dp, c.border, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LobbySectionLabel("HOST")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onHostBluetooth,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accentBg,
                    contentColor = c.accentFg
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Host Match", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onMakeDiscoverable,
                shape = CircleShape,
                border = BorderStroke(1.dp, c.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Discoverable")
            }
        }
    }

    val chessHosts = remember(peers) { peers.filter { it.isChessHost } }
    val pairedPhones = remember(peers) { peers.filter { !it.isChessHost && it.isPaired } }
    var showPairedPhones by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.cardBg)
            .border(1.dp, c.border, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LobbySectionLabel("ELIGIBLE CHESS HOSTS")
                Text(
                    text = "Only devices hosting Chess appear here",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
            OutlinedButton(
                onClick = onScanBluetooth,
                enabled = !isScanning,
                shape = CircleShape,
                border = BorderStroke(1.dp, c.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = c.accentBg
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Scanning")
                } else {
                    Text("Scan")
                }
            }
        }

        if (chessHosts.isEmpty()) {
            Text(
                text = if (isScanning) {
                    "Searching for nearby Chess hosts"
                } else {
                    "No active Chess hosts found yet. Tap Host Match on the other phone, then Scan."
                },
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        } else {
            chessHosts.forEachIndexed { idx, peer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = peer.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            text = "Hosting Chess × ${peer.address}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.turnBadgeText
                        )
                    }
                    Button(
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accentBg,
                            contentColor = c.accentFg
                        ),
                        onClick = { onJoinBluetooth(peer) }
                    ) {
                        Text("Join", fontWeight = FontWeight.SemiBold)
                    }
                }
                if (idx < chessHosts.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                }
            }
        }

        if (pairedPhones.isNotEmpty()) {
            HorizontalDivider(thickness = 0.5.dp, color = c.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPairedPhones = !showPairedPhones }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paired phones (${pairedPhones.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (showPairedPhones) "Hide" else "Show",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textPrimary
                )
            }
            if (showPairedPhones) {
                pairedPhones.forEachIndexed { idx, peer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = peer.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Paired × ${peer.address}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        OutlinedButton(
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                            onClick = { onJoinBluetooth(peer) }
                        ) {
                            Text("Join")
                        }
                    }
                    if (idx < pairedPhones.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                    }
                }
            }
        }
    }
}
