package com.jeysi.chess

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.OutlineCloseButton
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.screens.GameScreen
import com.jeysi.chess.ui.screens.HomeScreen
import com.jeysi.chess.ui.screens.MultiplayerLobbyScreen
import com.jeysi.chess.ui.screens.ThemeSwatchCard
import com.jeysi.chess.ui.theme.AndroidChessTheme
import com.jeysi.chess.updater.GitHubUpdater
import com.jeysi.chess.updater.UpdateState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            AndroidChessTheme {
                ChessAppRoot()
            }
        }
    }
}

private val APP_CHANGELOG = listOf(
    "v1.12.0" to listOf(
        "Replaced top-down 3D pieces with 6 front-facing 3D sculpted sets (Staunty, Maestro, Governor, Dubrovny, Fresca, Caliente) and 6 crisp 2D sets (Classic 2D, Merida, Cardinal, Kosal, Celtic, Pixel).",
        "Expanded board themes to 12 curated designs (Wood, Emerald, Slate, Obsidian, Midnight, Walnut, Marble, Crimson, Sandstone, Forest, Ocean, Carbon).",
        "Fixed the last-move indicator with clear tinted squares and crisp accent borders on every board theme.",
        "Added a live pulsing TURN indicator and turn status in gameplay so it is always clear whose move it is."
    ),
    "v1.11.0" to listOf(
        "Added real studio-rendered 3D chess piece sets fetched from Lichess (3D Ceramic, 3D Metallic, and 3D Wood).",
        "Upgraded gameplay move history into an interactive pill timeline with step arrows and move-by-move board review."
    ),
    "v1.10.0" to listOf(
        "Added realistic parabolic piece arc glide, dynamic ground shadows, captured-piece fade, and pop-in legal move dots.",
        "Smoothed 3D chess piece silhouettes with softer studio rim lighting and finer natural edges.",
        "Removed default click ripple flashes in favor of responsive spring icon and button animations.",
        "Added a live mini chessboard preview inside Settings so theme, piece, coordinate, and dot changes show instantly."
    ),
    "v1.9.0" to listOf(
        "Upgraded 3D chess pieces with realistic studio shading, turned collars, specular gloss, and soft cast shadows.",
        "Added subtle 3D tactile lighting across board squares.",
        "Fixed dark text colors on Settings and Changelog screens for crisp contrast.",
        "Refined Settings and Changelog layouts for a cleaner, more natural look."
    ),
    "v1.8.0" to listOf(
        "Added 3 new 3D chess piece sets: 3D Ceramic, 3D Metallic, and 3D Classic.",
        "Added smooth sliding animations when chess pieces move.",
        "Upgraded Settings to a clean full-screen view.",
        "Fixed Back navigation so it always returns to the exact previous screen.",
        "Removed PGN export and history sheet for a simpler game screen.",
        "Added a clearer Changelog label on the Changelog screen."
    ),
    "v1.7.0" to listOf(
        "Pressing Back in gameplay or multiplayer now returns to the previous screen instead of closing the app.",
        "Moved rank numbers and file letters inside the board squares.",
        "Made legal move dots automatically adapt to each board theme.",
        "Grouped all board themes and AI level choices into unified outlined containers.",
        "Added smooth screen and button animations across the app."
    ),
    "v1.6.0" to listOf(
        "Added 3 new board themes: Obsidian, Midnight, and Walnut.",
        "Updated all text and numbers across the app to Google Sans.",
        "Cleaned up unused fonts and code for a tidier build."
    ),
    "v1.5.0" to listOf(
        "Made Changelog full-screen with an outlined close button.",
        "Added outlined close buttons, smooth animations, and a download indicator when updates are found."
    ),
    "v1.4.0" to listOf(
        "Updated app logo to the Bento Grid King monochrome icon."
    ),
    "v1.3.0" to listOf(
        "Added Android notifications whenever a new update is ready.",
        "Added a Changelog viewer inside Settings and a spinning refresh icon when checking for updates.",
        "Made the gameplay bottom bar a floating rounded pill with person icons."
    ),
    "v1.2.0" to listOf(
        "Switched to a deeper dark monochrome theme with outlined Bento mode cards and rounded buttons."
    ),
    "v1.0.0" to listOf(
        "Initial release with full chess rules, AI, Pass & Play, Hotspot/Wi-Fi, Bluetooth, clocks, hints, and in-app updates."
    )
)

@Composable
private fun ChessAppRoot(vm: ChessViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showChangelogScreen by remember { mutableStateOf(false) }
    var updateDialogDismissed by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.checkForUpdates(silentIfUpToDate = true)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.updateState) {
        if (uiState.updateState is UpdateState.UpdateAvailable ||
            uiState.updateState is UpdateState.UpToDate ||
            uiState.updateState is UpdateState.Downloading ||
            uiState.updateState is UpdateState.ReadyToInstall ||
            uiState.updateState is UpdateState.Error
        ) {
            updateDialogDismissed = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = uiState.screen,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                if (forward) {
                    (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(200)) { -it / 8 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(240)) { -it / 5 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(200)) { it / 8 } + fadeOut(tween(180)))
                }
            },
            label = "screenTransition"
        ) { targetScreen ->
            when (targetScreen) {
                AppScreen.HOME -> HomeScreen(
                    uiState = uiState,
                    onSelectMode = vm::setGameMode,
                    onSelectColor = vm::setPlayerColor,
                    onSelectDifficulty = vm::setAiDifficulty,
                    onSelectTimeControl = vm::setTimeControl,
                    onStartLocalGame = vm::startLocalGame,
                    onOpenMultiplayerLobby = vm::openMultiplayerLobby,
                    onOpenSettings = { showSettingsScreen = true },
                    onOpenUpdate = { updateDialogDismissed = false }
                )

                AppScreen.MULTIPLAYER_LOBBY -> MultiplayerLobbyScreen(
                    uiState = uiState,
                    multiplayer = vm.multiplayer,
                    onSwitchTransport = vm::openMultiplayerLobby,
                    onPlayerNameChange = vm::setLocalPlayerName,
                    onSelectHostColor = vm::setPlayerColor,
                    onHostWifi = vm::hostWifiMatch,
                    onJoinWifi = vm::joinWifiMatch,
                    onHostBluetooth = vm::hostBluetoothMatch,
                    onJoinBluetooth = vm::joinBluetoothMatch,
                    onCancelConnection = vm::cancelMultiplayerConnection,
                    onBack = vm::navigateBack
                )

                AppScreen.GAME -> GameScreen(
                    uiState = uiState,
                    onSquareTap = vm::onSquareTap,
                    onDragMove = vm::onDragMove,
                    onConfirmPromotion = vm::confirmPromotion,
                    onCancelPromotion = vm::cancelPromotion,
                    onRequestHint = vm::requestHint,
                    onRequestUndo = vm::requestUndo,
                    onRespondUndo = vm::respondUndoRequest,
                    onOfferDraw = vm::offerOrAgreeDraw,
                    onRespondDraw = vm::respondDrawOffer,
                    onResign = vm::resignGame,
                    onRematch = vm::requestRematch,
                    onRespondRematch = vm::respondRematchRequest,
                    onFlipBoard = vm::flipBoard,
                    onOpenSettings = { showSettingsScreen = true },
                    onBack = vm::navigateBack
                )
            }
        }

        // Full-screen Settings (preserves underlying screen so Back returns right where you came from)
        AnimatedVisibility(
            visible = showSettingsScreen,
            enter = slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(240)) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it / 6 }, animationSpec = tween(200)) + fadeOut(tween(180))
        ) {
            SettingsFullScreen(
                uiState = uiState,
                onSelectTheme = vm::setBoardTheme,
                onSelectPieceStyle = vm::setPieceStyle,
                onToggleCoordinates = vm::setShowCoordinates,
                onToggleLegalHints = vm::setShowLegalHints,
                onOpenChangelog = { showChangelogScreen = true },
                onCheckUpdates = {
                    if (uiState.updateState is UpdateState.UpdateAvailable) {
                        updateDialogDismissed = false
                    } else {
                        vm.checkForUpdates(silentIfUpToDate = false)
                    }
                },
                onClose = { showSettingsScreen = false }
            )
        }

        // Full-screen Changelog layered above Settings so Back returns directly to Settings
        AnimatedVisibility(
            visible = showChangelogScreen,
            enter = slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(240)) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it / 6 }, animationSpec = tween(200)) + fadeOut(tween(180))
        ) {
            ChangelogFullScreen(onClose = { showChangelogScreen = false })
        }
    }

    if (!updateDialogDismissed) {
        UpdateDialogHost(
            updateState = uiState.updateState,
            onDownload = vm::downloadUpdate,
            onDismissLater = {
                if (uiState.updateState is UpdateState.UpdateAvailable) {
                    updateDialogDismissed = true
                } else {
                    vm.dismissUpdateState()
                }
            }
        )
    }
}

@Composable
private fun SettingsFullScreen(
    uiState: ChessUiState,
    onSelectTheme: (BoardTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleCoordinates: (Boolean) -> Unit,
    onToggleLegalHints: (Boolean) -> Unit,
    onOpenChangelog: () -> Unit,
    onCheckUpdates: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val isChecking = uiState.updateState is UpdateState.Checking
    val hasUpdate = uiState.updateState is UpdateState.UpdateAvailable
    val infiniteTransition = rememberInfiniteTransition(label = "updateSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                OutlineCloseButton(onClick = onClose)
            }

            Spacer(Modifier.height(22.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Live interactive preview reflecting current Board Theme, Piece Style, Coordinates & Dots
                SettingsBoardPreview(
                    boardTheme = uiState.boardTheme,
                    pieceStyle = uiState.pieceStyle,
                    showCoordinates = uiState.showCoordinates,
                    showLegalHints = uiState.showLegalHints
                )

                // Board Theme (unified single outline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "BOARD THEME",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BoardTheme.entries.chunked(3).forEach { rowThemes ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                rowThemes.forEach { theme ->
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
                }

                // 3D Sculpted Front-Facing Piece Sets (unified single outline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "3D CHESS PIECES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PieceStyle.entries.filter { it.is3D }.chunked(3).forEach { rowStyles ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                rowStyles.forEach { style ->
                                    PieceStyleSwatch(
                                        style = style,
                                        selected = uiState.pieceStyle == style,
                                        onClick = { onSelectPieceStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2D Classic & Modern Piece Sets (unified single outline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "2D CHESS PIECES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PieceStyle.entries.filter { !it.is3D }.chunked(3).forEach { rowStyles ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                rowStyles.forEach { style ->
                                    PieceStyleSwatch(
                                        style = style,
                                        selected = uiState.pieceStyle == style,
                                        onClick = { onSelectPieceStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Gameplay Display Options (unified single outline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DISPLAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Coordinates",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = uiState.showCoordinates,
                                onCheckedChange = onToggleCoordinates
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Legal Move Dots",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = uiState.showLegalHints,
                                onCheckedChange = onToggleLegalHints
                            )
                        }
                    }
                }

                // App & Updates (unified single outline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "APP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenChangelog)
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_list_bullets_regular,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Changelog",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_caret_right_regular,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isChecking, onClick = onCheckUpdates)
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                                PhosphorIcon(
                                    resId = if (hasUpdate) {
                                        R.drawable.ic_ph_download_simple_regular
                                    } else {
                                        R.drawable.ic_ph_arrows_clockwise_regular
                                    },
                                    contentDescription = null,
                                    tint = if (isChecking || hasUpdate) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier
                                        .size(19.dp)
                                        .rotate(if (isChecking) spinAngle else 0f)
                                )
                                if (hasUpdate) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = when {
                                    isChecking -> "Checking for Updates…"
                                    hasUpdate -> "Update Available"
                                    else -> "Check for Updates"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SettingsBoardPreview(
    boardTheme: BoardTheme,
    pieceStyle: PieceStyle,
    showCoordinates: Boolean,
    showLegalHints: Boolean
) {
    val previewRows = listOf(
        listOf(
            Piece(PieceType.ROOK, PieceColor.BLACK),
            Piece(PieceType.KNIGHT, PieceColor.BLACK),
            Piece(PieceType.QUEEN, PieceColor.BLACK),
            Piece(PieceType.KING, PieceColor.BLACK)
        ),
        listOf(
            Piece(PieceType.PAWN, PieceColor.WHITE),
            null,
            Piece(PieceType.BISHOP, PieceColor.WHITE),
            Piece(PieceType.KING, PieceColor.WHITE)
        )
    )
    val files = listOf("a", "b", "c", "d")
    val ranks = listOf("2", "1")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        previewRows.forEachIndexed { r, rowPieces ->
            Row(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                rowPieces.forEachIndexed { c, piece ->
                    val isLight = (r + c) % 2 == 0
                    val sqColor by animateColorAsState(
                        targetValue = if (r == 1 && c == 2) {
                            boardTheme.lastMoveLight
                        } else if (isLight) {
                            boardTheme.lightSquare
                        } else {
                            boardTheme.darkSquare
                        },
                        animationSpec = tween(220),
                        label = "previewSq"
                    )
                    val coordColor = if (isLight) boardTheme.darkSquare else boardTheme.lightSquare

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(sqColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (piece != null) {
                            ChessPieceGraphic(
                                piece = piece,
                                style = pieceStyle,
                                modifier = Modifier.size(56.dp)
                            )
                        } else if (showLegalHints) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(coordColor.copy(alpha = 0.55f))
                            )
                        }

                        if (showCoordinates && c == 0) {
                            Text(
                                text = ranks[r],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = coordColor,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 4.dp, top = 2.dp)
                            )
                        }
                        if (showCoordinates && r == 1) {
                            Text(
                                text = files[c],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = coordColor,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 4.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PieceStyleSwatch(
    style: PieceStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = tween(180),
        label = "pieceStyleBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "pieceStyleLabel"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
            ChessPieceGraphic(
                piece = Piece(PieceType.KING, PieceColor.WHITE),
                style = style,
                modifier = Modifier.size(30.dp)
            )
            ChessPieceGraphic(
                piece = Piece(PieceType.KNIGHT, PieceColor.BLACK),
                style = style,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = style.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = labelColor,
            letterSpacing = 0.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ChangelogFullScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHANGELOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Version History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                OutlineCloseButton(onClick = onClose)
            }

            Spacer(Modifier.height(22.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                APP_CHANGELOG.forEachIndexed { index, (version, items) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = version,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (index == 0) {
                                Text(
                                    text = "Latest",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        items.forEach { bullet ->
                            Text(
                                text = "•  $bullet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun UpdateDialogHost(
    updateState: UpdateState,
    onDownload: (com.jeysi.chess.updater.ReleaseInfo) -> Unit,
    onDismissLater: () -> Unit
) {
    val context = LocalContext.current

    when (updateState) {
        UpdateState.Idle, UpdateState.Checking -> Unit

        is UpdateState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Up to Date") },
                text = { Text("Chess v${updateState.currentVersion} is the latest version.") },
                confirmButton = {
                    TextButton(onClick = onDismissLater, shape = CircleShape) { Text("OK") }
                }
            )
        }

        is UpdateState.UpdateAvailable -> {
            val rel = updateState.release
            val cleanLines = remember(rel.releaseNotes) { formatUpdateNotes(rel.releaseNotes) }
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Update ${rel.tagName}") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cleanLines.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    if (rel.apkDownloadUrl != null) {
                        Button(shape = CircleShape, onClick = { onDownload(rel) }) { Text("Update") }
                    } else {
                        Button(
                            shape = CircleShape,
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rel.htmlUrl))
                                context.startActivity(intent)
                                onDismissLater()
                            }
                        ) { Text("Open Release") }
                    }
                },
                dismissButton = {
                    TextButton(shape = CircleShape, onClick = onDismissLater) { Text("Later") }
                }
            )
        }

        is UpdateState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Downloading ${updateState.release.tagName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${updateState.progressPercent}%",
                            style = MaterialTheme.typography.titleMedium
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Ready to Install") },
                text = {
                    Text("Version ${updateState.release.versionName} is downloaded.")
                },
                confirmButton = {
                    Button(
                        shape = CircleShape,
                        onClick = {
                            GitHubUpdater.launchApkInstaller(context, updateState.apkFile)
                        }
                    ) { Text("Install") }
                },
                dismissButton = {
                    TextButton(shape = CircleShape, onClick = onDismissLater) { Text("Close") }
                }
            )
        }

        is UpdateState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Update Check") },
                text = { Text(updateState.message) },
                confirmButton = {
                    TextButton(onClick = onDismissLater, shape = CircleShape) { Text("OK") }
                }
            )
        }
    }
}

private fun formatUpdateNotes(raw: String): List<String> {
    val lines = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map { it.trimStart('#').trim() }
        .filterNot { it.startsWith("what's new", ignoreCase = true) }
        .map { line ->
            line.removePrefix("- ")
                .removePrefix("* ")
                .removePrefix("• ")
                .replace("**", "")
                .trim()
        }
        .filter { it.isNotBlank() }
        .toList()
    return lines.ifEmpty { listOf("New improvements and fixes.") }
}
