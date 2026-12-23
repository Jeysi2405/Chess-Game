package com.jeysi.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jeysi.chess.BuildConfig
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.model.TimeControlCategory
import com.jeysi.chess.multiplayer.MultiplayerTransportType
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.updater.UpdateState

@Composable
fun HomeScreen(
    uiState: ChessUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectColor: (PieceColor) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectTimeControl: (TimeControl) -> Unit,
    onSelectTheme: (BoardTheme) -> Unit,
    onStartLocalGame: () -> Unit,
    onOpenMultiplayerLobby: (MultiplayerTransportType) -> Unit,
    onOpenSettings: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val hasUpdate = uiState.updateState is UpdateState.UpdateAvailable

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPieceGraphic(
                        piece = Piece(PieceType.KNIGHT, PieceColor.WHITE),
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chess",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • Offline, Hotspot & Bluetooth",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = onCheckUpdates) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "Check for updates"
                        )
                    }
                    if (hasUpdate) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings"
                    )
                }
            }

            // Game Mode Grid
            Text(
                text = "Game Mode",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeCard(
                        mode = GameMode.VS_AI,
                        icon = Icons.Rounded.SmartToy,
                        selected = uiState.config.mode == GameMode.VS_AI,
                        onClick = { onSelectMode(GameMode.VS_AI) },
                        modifier = Modifier.weight(1f)
                    )
                    ModeCard(
                        mode = GameMode.PASS_AND_PLAY,
                        icon = Icons.Rounded.Groups,
                        selected = uiState.config.mode == GameMode.PASS_AND_PLAY,
                        onClick = { onSelectMode(GameMode.PASS_AND_PLAY) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeCard(
                        mode = GameMode.HOTSPOT_MULTIPLAYER,
                        icon = Icons.Rounded.WifiTethering,
                        selected = uiState.config.mode == GameMode.HOTSPOT_MULTIPLAYER,
                        onClick = { onSelectMode(GameMode.HOTSPOT_MULTIPLAYER) },
                        modifier = Modifier.weight(1f)
                    )
                    ModeCard(
                        mode = GameMode.BLUETOOTH_MULTIPLAYER,
                        icon = Icons.Rounded.Bluetooth,
                        selected = uiState.config.mode == GameMode.BLUETOOTH_MULTIPLAYER,
                        onClick = { onSelectMode(GameMode.BLUETOOTH_MULTIPLAYER) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // AI Options (shown in Play vs AI mode)
            if (uiState.config.mode == GameMode.VS_AI) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "AI Difficulty",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = uiState.config.aiDifficulty == diff,
                                    onClick = { onSelectDifficulty(diff) },
                                    label = { Text(diff.displayName) }
                                )
                            }
                        }

                        Text(
                            text = "Play As",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ColorPickChip(
                                label = "White",
                                pieceColor = PieceColor.WHITE,
                                selected = uiState.config.playerColor == PieceColor.WHITE,
                                onClick = { onSelectColor(PieceColor.WHITE) },
                                modifier = Modifier.weight(1f)
                            )
                            ColorPickChip(
                                label = "Black",
                                pieceColor = PieceColor.BLACK,
                                selected = uiState.config.playerColor == PieceColor.BLACK,
                                onClick = { onSelectColor(PieceColor.BLACK) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Time Controls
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Time Control",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${uiState.config.timeControl.category.label} • ${uiState.config.timeControl.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    TimeControlCategory.entries.forEach { category ->
                        val items = TimeControl.presets.filter { it.category == category }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(68.dp)
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items.forEach { tc ->
                                    FilterChip(
                                        selected = uiState.config.timeControl.id == tc.id,
                                        onClick = { onSelectTimeControl(tc) },
                                        label = { Text(tc.label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Board Theme Quick Picker
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Board Theme",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BoardTheme.entries.forEach { theme ->
                            ThemeSwatchCard(
                                theme = theme,
                                selected = uiState.boardTheme == theme,
                                onClick = { onSelectTheme(theme) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Primary Action CTA
            Button(
                onClick = {
                    when (uiState.config.mode) {
                        GameMode.VS_AI, GameMode.PASS_AND_PLAY -> onStartLocalGame()
                        GameMode.HOTSPOT_MULTIPLAYER ->
                            onOpenMultiplayerLobby(MultiplayerTransportType.HOTSPOT_WIFI)
                        GameMode.BLUETOOTH_MULTIPLAYER ->
                            onOpenMultiplayerLobby(MultiplayerTransportType.BLUETOOTH)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                val ctaLabel = when (uiState.config.mode) {
                    GameMode.VS_AI -> "Play vs AI"
                    GameMode.PASS_AND_PLAY -> "Start Pass & Play"
                    GameMode.HOTSPOT_MULTIPLAYER -> "Open Hotspot / Wi-Fi Lobby"
                    GameMode.BLUETOOTH_MULTIPLAYER -> "Open Bluetooth Lobby"
                }
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ModeCard(
    mode: GameMode,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ColorPickChip(
    label: String,
    pieceColor: PieceColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        ChessPieceGraphic(
            piece = Piece(PieceType.KING, pieceColor),
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text = label, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ThemeSwatchCard(
    theme: BoardTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, theme.boardBorder, RoundedCornerShape(6.dp))
        ) {
            Row(Modifier.weight(1f)) {
                Box(Modifier.weight(1f).fillMaxSize().background(theme.lightSquare))
                Box(Modifier.weight(1f).fillMaxSize().background(theme.darkSquare))
            }
            Row(Modifier.weight(1f)) {
                Box(Modifier.weight(1f).fillMaxSize().background(theme.darkSquare))
                Box(Modifier.weight(1f).fillMaxSize().background(theme.lightSquare))
            }
        }
        Text(
            text = theme.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}
