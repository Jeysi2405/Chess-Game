package com.jeysi.chess.ui.screens

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.model.ProfileAvatar
import com.jeysi.chess.model.SidePreference
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.multiplayer.BluetoothTransport
import com.jeysi.chess.multiplayer.ConnectionState
import com.jeysi.chess.multiplayer.DiscoveredPeer
import com.jeysi.chess.multiplayer.MultiplayerManager
import com.jeysi.chess.multiplayer.MultiplayerTransportType
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.AnimatedSegmentedToggle
import com.jeysi.chess.ui.components.AnimatedSideToggle
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.ProfileAvatarBadge
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.TimeControlSheet
import com.jeysi.chess.ui.components.pressBounce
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
    onSelectHostSide: (SidePreference) -> Unit,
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
    val scrollState = rememberScrollState()
    val showHeaderDivider by remember { derivedStateOf { scrollState.value > 8 } }
    val headerDividerAlpha by animateFloatAsState(
        targetValue = if (showHeaderDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "lobbyHeaderDivider"
    )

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
            Column(modifier = Modifier.fillMaxWidth().background(c.screenBg)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = c.screenBg,
                        titleContentColor = c.textPrimary
                    ),
                    title = {
                        Column {
                            Text(
                                text = "Multiplayer",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Local nearby play",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary,
                                letterSpacing = 0.2.sp
                            )
                        }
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
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = c.divider,
                    modifier = Modifier.alpha(headerDividerAlpha)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Smooth Sliding Transport Switcher (Hotspot / Wi-Fi | Bluetooth)
            AnimatedSegmentedToggle(
                options = MultiplayerTransportType.entries,
                selected = uiState.lobbyTransport,
                labelOf = { it.label },
                iconOf = { type, isSel ->
                    when (type) {
                        MultiplayerTransportType.HOTSPOT_WIFI ->
                            if (isSel) R.drawable.ic_ph_broadcast_fill else R.drawable.ic_ph_broadcast_regular
                        MultiplayerTransportType.BLUETOOTH ->
                            if (isSel) R.drawable.ic_ph_bluetooth_fill else R.drawable.ic_ph_bluetooth_regular
                    }
                },
                onSelect = onSwitchTransport
            )

            // Live Connection Status Strip
            ConnectionStatusStrip(
                connectionState = uiState.connectionState,
                onCancelConnection = onCancelConnection
            )

            // Profile Card
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LobbySectionLabel("PROFILE")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePressScale(pressedScale = 0.985f) { showProfileSheet = true }
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.cardBg)
                        .border(1.dp, c.border, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatarBadge(
                        avatar = uiState.localPlayerAvatar,
                        sizeDp = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = uiState.localPlayerName.ifBlank { "Player" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.localPlayerAvatar.label} avatar × Tap to edit",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(c.cardElevatedBg),
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_pencil_regular,
                            contentDescription = "Edit profile",
                            tint = c.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Match Setup (Unified Bento card matching Home & Settings)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LobbySectionLabel("MATCH SETUP")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.cardBg)
                        .border(1.dp, c.border, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTimeSheet = true }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Time",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = uiState.config.timeControl.shortSummary(),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = c.textSecondary
                        )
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Host plays",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedSideToggle(
                            selected = uiState.config.sidePreference,
                            onSelect = onSelectHostSide
                        )
                    }
                }
            }

            // Active Transport Section with smooth crossfade
            AnimatedContent(
                targetState = uiState.lobbyTransport,
                transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                label = "lobbyTransportContent"
            ) { transport ->
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    if (transport == MultiplayerTransportType.HOTSPOT_WIFI) {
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
                }
            }

            Spacer(Modifier.height(10.dp))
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
                        sizeDp = 50.dp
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
                    LobbySectionLabel("AVATAR")
                    ProfileAvatar.entries.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { avatar ->
                                val isSel = uiState.localPlayerAvatar == avatar
                                val tileBg by animateColorAsState(
                                    targetValue = if (isSel) c.cardSelectedBg else c.screenBg,
                                    animationSpec = tween(160),
                                    label = "avatarTileBg"
                                )
                                val tileBorder by animateColorAsState(
                                    targetValue = if (isSel) c.borderSelected else c.border,
                                    animationSpec = tween(160),
                                    label = "avatarTileBorder"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactilePressScale(pressedScale = 0.94f) { onSelectAvatar(avatar) }
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tileBg)
                                        .border(if (isSel) 1.5.dp else 1.dp, tileBorder, RoundedCornerShape(16.dp))
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ProfileAvatarBadge(avatar = avatar, sizeDp = 36.dp)
                                    Text(
                                        text = avatar.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSel) c.textPrimary else c.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                val doneInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { showProfileSheet = false },
                    interactionSource = doneInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBg,
                        contentColor = c.accentFg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .pressBounce(doneInteraction)
                ) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusStrip(
    connectionState: ConnectionState,
    onCancelConnection: () -> Unit
) {
    val c = ChessTheme.colors
    when (connectionState) {
        is ConnectionState.Hosting -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.cardSelectedBg)
                    .border(1.25.dp, c.borderSelected.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(c.cardBg),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = c.accentBg
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Waiting for opponent",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = connectionState.localInfo,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onCancelConnection, shape = CircleShape) {
                    Text("Stop", color = c.danger, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        is ConnectionState.Connecting -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.cardSelectedBg)
                    .border(1.25.dp, c.borderSelected.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
                    text = "Connecting to ${connectionState.targetName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onCancelConnection, shape = CircleShape) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        }

        is ConnectionState.Error -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.dangerBg)
                    .border(1.dp, c.danger.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_info_regular,
                    contentDescription = null,
                    tint = c.dangerFg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = connectionState.message,
                    color = c.dangerFg,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        else -> Unit
    }
}

@Composable
private fun LobbySectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ChessTheme.colors.textMuted,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
private fun LobbyIconBadge(@DrawableRes resId: Int, highlighted: Boolean = false) {
    val c = ChessTheme.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) c.accentBg else c.cardElevatedBg),
        contentAlignment = Alignment.Center
    ) {
        PhosphorIcon(
            resId = resId,
            contentDescription = null,
            tint = if (highlighted) c.accentFg else c.iconDefault,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun HotspotWifiBentoSection(
    localIps: List<String>,
    directIp: String,
    onDirectIpChange: (String) -> Unit,
    discoveredPeers: List<DiscoveredPeer>,
    textFieldColors: TextFieldColors,
    onHostWifi: () -> Unit,
    onJoinWifi: (String) -> Unit
) {
    val c = ChessTheme.colors

    // Host Card
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LobbySectionLabel("HOST")
            if (localIps.isNotEmpty()) {
                Text(
                    text = localIps.first(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = c.textSecondary,
                    letterSpacing = 0.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.cardBg)
                        .border(0.75.dp, c.border, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                )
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LobbyIconBadge(resId = R.drawable.ic_ph_broadcast_regular)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Create Local Table",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Both phones must share the same Wi-Fi or Hotspot",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            }
            val hostInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onHostWifi,
                interactionSource = hostInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accentBg,
                    contentColor = c.accentFg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pressBounce(hostInteraction)
            ) {
                Text("Host Match", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    // Join Card
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LobbySectionLabel("JOIN NEARBY")
            Text(
                text = if (discoveredPeers.isEmpty()) "Listening" else "${discoveredPeers.size} found",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (discoveredPeers.isEmpty()) c.textMuted else c.turnBadgeText,
                letterSpacing = 0.sp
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
            if (discoveredPeers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.screenBg)
                        .border(0.75.dp, c.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = "Listening for hosts on your Wi-Fi or hotspot",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.screenBg)
                        .border(0.75.dp, c.border, RoundedCornerShape(14.dp))
                ) {
                    discoveredPeers.forEachIndexed { idx, peer ->
                        val tc = TimeControl.byId(peer.timeControlId ?: "rapid_10_0")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LobbyIconBadge(resId = R.drawable.ic_ph_broadcast_fill, highlighted = true)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = peer.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${peer.address} × ${tc.shortSummary()}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.accentBg,
                                    contentColor = c.accentFg
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp),
                                onClick = { onJoinWifi(peer.address) }
                            ) {
                                Text("Join", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (idx < discoveredPeers.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = c.divider)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = directIp,
                    onValueChange = onDirectIpChange,
                    label = { Text("Direct Host IP") },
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
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("Connect", fontWeight = FontWeight.Medium)
                }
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(c.cardBg)
                .border(1.dp, c.border, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LobbyIconBadge(resId = R.drawable.ic_ph_bluetooth_regular)
            Text(
                text = "Bluetooth is unavailable on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary
            )
        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LobbyIconBadge(resId = R.drawable.ic_ph_bluetooth_regular)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Bluetooth Access Needed",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Allow Bluetooth to host or find nearby Chess players.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            }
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.dangerBg)
                .border(1.dp, c.danger.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PhosphorIcon(
                resId = R.drawable.ic_ph_bluetooth_regular,
                contentDescription = null,
                tint = c.dangerFg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Turn on Bluetooth in system settings to continue.",
                style = MaterialTheme.typography.bodySmall,
                color = c.dangerFg
            )
        }
    }

    // Host Card
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LobbySectionLabel("HOST")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(c.cardBg)
                .border(1.dp, c.border, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LobbyIconBadge(resId = R.drawable.ic_ph_bluetooth_regular)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Host over Bluetooth",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "No Wi-Fi needed × Direct phone-to-phone link",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val hostInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onHostBluetooth,
                    interactionSource = hostInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBg,
                        contentColor = c.accentFg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .pressBounce(hostInteraction)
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
                    Text("Discoverable", fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    val chessHosts = remember(peers) { peers.filter { it.isChessHost } }
    val pairedPhones = remember(peers) { peers.filter { !it.isChessHost && it.isPaired } }
    var showPairedPhones by remember { mutableStateOf(false) }
    val pairedChevron by animateFloatAsState(
        targetValue = if (showPairedPhones) 90f else 0f,
        animationSpec = tween(200),
        label = "pairedChevron"
    )

    // Eligible Chess Hosts Card
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LobbySectionLabel("ELIGIBLE CHESS HOSTS")
            OutlinedButton(
                onClick = onScanBluetooth,
                enabled = !isScanning,
                shape = CircleShape,
                border = BorderStroke(1.dp, c.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 2.dp,
                        color = c.accentBg
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Scanning", style = MaterialTheme.typography.labelSmall)
                } else {
                    Text("Scan", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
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
            if (chessHosts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.screenBg)
                        .border(0.75.dp, c.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = if (isScanning) {
                            "Searching for nearby Chess hosts"
                        } else {
                            "No active Chess hosts found yet. Tap Host Match on the other phone, then Scan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.screenBg)
                        .border(0.75.dp, c.border, RoundedCornerShape(14.dp))
                ) {
                    chessHosts.forEachIndexed { idx, peer ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LobbyIconBadge(resId = R.drawable.ic_ph_bluetooth_fill, highlighted = true)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = peer.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Hosting Chess × ${peer.address}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = c.turnBadgeText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.accentBg,
                                    contentColor = c.accentFg
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp),
                                onClick = { onJoinBluetooth(peer) }
                            ) {
                                Text("Join", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (idx < chessHosts.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        }
                    }
                }
            }

            if (pairedPhones.isNotEmpty()) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPairedPhones = !showPairedPhones }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Paired phones (${pairedPhones.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = c.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_caret_right_regular,
                        contentDescription = null,
                        tint = c.textMuted,
                        modifier = Modifier
                            .size(15.dp)
                            .rotate(pairedChevron)
                    )
                }
                AnimatedVisibility(
                    visible = showPairedPhones,
                    enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.screenBg)
                            .border(0.75.dp, c.border, RoundedCornerShape(14.dp))
                    ) {
                        pairedPhones.forEachIndexed { idx, peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = peer.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Paired × ${peer.address}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = c.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, c.border),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp),
                                    onClick = { onJoinBluetooth(peer) }
                                ) {
                                    Text("Join", style = MaterialTheme.typography.labelMedium)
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
    }
}
