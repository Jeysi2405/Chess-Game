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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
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
import com.jeysi.chess.model.AppThemeMode
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.ui.components.AnimatedSegmentedToggle
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.OutlineCloseButton
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.screens.GameScreen
import com.jeysi.chess.ui.screens.HomeScreen
import com.jeysi.chess.ui.screens.MultiplayerLobbyScreen
import com.jeysi.chess.ui.screens.ThemeSwatchCard
import com.jeysi.chess.ui.theme.AndroidChessTheme
import com.jeysi.chess.ui.theme.ChessTheme
import com.jeysi.chess.ui.theme.resolveIsDarkTheme
import com.jeysi.chess.updater.GitHubUpdater
import com.jeysi.chess.updater.UpdateState
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val vm: ChessViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val isDark = resolveIsDarkTheme(uiState.themeMode)

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            AndroidChessTheme(themeMode = uiState.themeMode) {
                ChessAppRoot(vm = vm, uiState = uiState)
            }
        }
    }
}

private val APP_CHANGELOG = listOf(
    "v1.18.0" to listOf(
        "Added a Leave Game prompt asking to Resign, Draw, or Quit whenever backing out of an active match.",
        "Added contrasting square backdrops for chess piece previews, promotion choices, and captured pieces across Light and Dark themes.",
        "Made the Computer pause and think naturally with a live spinner before moving, and renamed AI labels to Computer / vs Computer.",
        "Made the gameplay move history bar expandable into a full 2-column move list.",
        "Added the app logo beside Chess on the home screen, added icons to Auto / Light / Dark appearance buttons, removed the outline on the Display icon, replaced • with ×, and auto-focused collapsible Settings menus when expanded."
    ),
    "v1.17.0" to listOf(
        "Added 12 new board themes: Maple, Rosewood, Espresso, Tournament, Sage, Ice, Nordic, Lavender, Sakura, Amber, Graphite, and Newspaper (24 themes total)."
    ),
    "v1.16.0" to listOf(
        "Added 14 more open-source 3D chess piece sets: Staunty Wood, Maestro Wood, Patina, Dubrovny Wood, Camelot, Gioco Wood, Gioco Metal, Tatiana Wood, RhosGFX, Riohacha, Papercut, FreeStaunton, Maya, and Kilfiger (28 3D sets, 44 total)."
    ),
    "v1.15.0" to listOf(
        "Added 18 more open-source chess piece sets (8 sculpted 3D sets: Gioco, Spatial, Tatiana, Companion, Monarchy, Fantasy, Anarcandy, Shahi Ivory; 10 crisp 2D sets: Alpha, California, Chessnut, Cooke, Leipzig, Pirouetti, Warmth, Kiwen Suwi, Reilly, Horsey) for 30 total piece sets.",
        "Upgraded piece rendering to 320px high-DPI bitmaps with aspect-ratio fitting, clean board margins, crisp pixel art scaling, and subtle 3D shadows.",
        "Made Display settings a clean collapsible menu inside Settings."
    ),
    "v1.14.0" to listOf(
        "Added 7 new Display settings: Last Move Highlight, Piece Animations, Auto-Flip Board (Pass & Play), Move History Bar, Captured Pieces & Score, Keep Screen Awake, and Auto-Queen Promotion."
    ),
    "v1.13.0" to listOf(
        "Unified Wi-Fi/Hotspot and Bluetooth into one Multiplayer card that opens the lobby directly.",
        "Added customizable match time controls directly inside the Multiplayer lobby (presets plus custom minutes and increment).",
        "Turned Board Theme, 3D Chess Pieces, and 2D Chess Pieces in Settings into clean collapsible menus.",
        "Added dedicated Light, Dark, and Auto app theme modes with tailored colors and matching system bars."
    ),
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
private fun ChessAppRoot(
    vm: ChessViewModel,
    uiState: ChessUiState
) {
    val context = LocalContext.current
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChessTheme.colors.screenBg)
    ) {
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
                    onSelectTimeControl = vm::setTimeControl,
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

        AnimatedVisibility(
            visible = showSettingsScreen,
            enter = slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(240)) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it / 6 }, animationSpec = tween(200)) + fadeOut(tween(180))
        ) {
            SettingsFullScreen(
                uiState = uiState,
                onSelectThemeMode = vm::setThemeMode,
                onSelectTheme = vm::setBoardTheme,
                onSelectPieceStyle = vm::setPieceStyle,
                onToggleCoordinates = vm::setShowCoordinates,
                onToggleLegalHints = vm::setShowLegalHints,
                onToggleLastMove = vm::setShowLastMove,
                onToggleAnimatePieces = vm::setAnimatePieces,
                onToggleAutoFlip = vm::setAutoFlipPassAndPlay,
                onToggleMoveHistory = vm::setShowMoveHistory,
                onToggleCapturedPieces = vm::setShowCapturedPieces,
                onToggleKeepAwake = vm::setKeepScreenAwake,
                onToggleAutoQueen = vm::setAutoQueenPromotion,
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

private enum class SettingsSection {
    BOARD_THEME,
    PIECES_3D,
    PIECES_2D,
    DISPLAY
}

@Composable
private fun SettingsFullScreen(
    uiState: ChessUiState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectTheme: (BoardTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleCoordinates: (Boolean) -> Unit,
    onToggleLegalHints: (Boolean) -> Unit,
    onToggleLastMove: (Boolean) -> Unit,
    onToggleAnimatePieces: (Boolean) -> Unit,
    onToggleAutoFlip: (Boolean) -> Unit,
    onToggleMoveHistory: (Boolean) -> Unit,
    onToggleCapturedPieces: (Boolean) -> Unit,
    onToggleKeepAwake: (Boolean) -> Unit,
    onToggleAutoQueen: (Boolean) -> Unit,
    onOpenChangelog: () -> Unit,
    onCheckUpdates: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val c = ChessTheme.colors
    val scrollState = rememberScrollState()
    var expandedSection by remember { mutableStateOf<SettingsSection?>(null) }
    val sectionOffsets = remember { mutableStateMapOf<SettingsSection, Int>() }
    val styles3d = remember { PieceStyle.entries.filter { it.is3D } }
    val styles2d = remember { PieceStyle.entries.filter { !it.is3D } }

    LaunchedEffect(expandedSection) {
        val target = expandedSection ?: return@LaunchedEffect
        delay(140)
        val y = sectionOffsets[target]
        if (y != null) {
            scrollState.animateScrollTo((y - 12).coerceAtLeast(0))
        }
    }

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

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = c.switchCheckedThumb,
        checkedTrackColor = c.switchCheckedTrack,
        checkedBorderColor = c.switchCheckedTrack,
        uncheckedThumbColor = c.switchUncheckedThumb,
        uncheckedTrackColor = c.switchUncheckedTrack,
        uncheckedBorderColor = c.border
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = c.screenBg,
        contentColor = c.textPrimary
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
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                OutlineCloseButton(onClick = onClose)
            }

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live interactive preview reflecting current Board Theme, Piece Style, Coordinates, Dots & Last Move
                SettingsBoardPreview(
                    boardTheme = uiState.boardTheme,
                    pieceStyle = uiState.pieceStyle,
                    showCoordinates = uiState.showCoordinates,
                    showLegalHints = uiState.showLegalHints,
                    showLastMove = uiState.showLastMove
                )

                Spacer(Modifier.height(6.dp))

                // App Appearance (Auto / Light / Dark) with Phosphor icons
                Text(
                    text = "APPEARANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    letterSpacing = 1.sp
                )
                AnimatedSegmentedToggle(
                    options = AppThemeMode.entries,
                    selected = uiState.themeMode,
                    labelOf = { it.label },
                    iconOf = { mode, isSel ->
                        when (mode) {
                            AppThemeMode.AUTO -> if (isSel) R.drawable.ic_ph_circle_half_fill else R.drawable.ic_ph_circle_half_regular
                            AppThemeMode.LIGHT -> if (isSel) R.drawable.ic_ph_sun_fill else R.drawable.ic_ph_sun_regular
                            AppThemeMode.DARK -> if (isSel) R.drawable.ic_ph_moon_fill else R.drawable.ic_ph_moon_regular
                        }
                    },
                    onSelect = onSelectThemeMode
                )

                Spacer(Modifier.height(6.dp))

                // Collapsible Board & Piece Customization Menus
                Text(
                    text = "BOARD & PIECES",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    letterSpacing = 1.sp
                )

                // Collapsible Board Theme
                CollapsibleSettingsMenu(
                    title = "Board Theme",
                    subtitle = uiState.boardTheme.displayName,
                    expanded = expandedSection == SettingsSection.BOARD_THEME,
                    onToggle = {
                        expandedSection = if (expandedSection == SettingsSection.BOARD_THEME) null else SettingsSection.BOARD_THEME
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        sectionOffsets[SettingsSection.BOARD_THEME] = coords.positionInParent().y.toInt()
                    },
                    leadingPreview = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .border(0.75.dp, c.border, RoundedCornerShape(7.dp))
                        ) {
                            Column(Modifier.fillMaxSize()) {
                                Row(Modifier.weight(1f)) {
                                    Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.lightSquare))
                                    Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.darkSquare))
                                }
                                Row(Modifier.weight(1f)) {
                                    Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.darkSquare))
                                    Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.lightSquare))
                                }
                            }
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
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

                // Collapsible 3D Chess Pieces
                val active3dStyle = if (uiState.pieceStyle.is3D) uiState.pieceStyle else PieceStyle.STAUNTY
                CollapsibleSettingsMenu(
                    title = "3D Chess Pieces",
                    subtitle = if (uiState.pieceStyle.is3D) uiState.pieceStyle.displayName else "${styles3d.size} sets",
                    expanded = expandedSection == SettingsSection.PIECES_3D,
                    onToggle = {
                        expandedSection = if (expandedSection == SettingsSection.PIECES_3D) null else SettingsSection.PIECES_3D
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        sectionOffsets[SettingsSection.PIECES_3D] = coords.positionInParent().y.toInt()
                    },
                    leadingPreview = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(uiState.boardTheme.darkSquare),
                            contentAlignment = Alignment.Center
                        ) {
                            ChessPieceGraphic(
                                piece = Piece(PieceType.KNIGHT, PieceColor.WHITE),
                                style = active3dStyle,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        styles3d.chunked(3).forEach { rowStyles ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                rowStyles.forEach { style ->
                                    PieceStyleSwatch(
                                        style = style,
                                        boardTheme = uiState.boardTheme,
                                        selected = uiState.pieceStyle == style,
                                        onClick = { onSelectPieceStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowStyles.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Collapsible 2D Chess Pieces
                val active2dStyle = if (!uiState.pieceStyle.is3D) uiState.pieceStyle else PieceStyle.CBURNETT
                CollapsibleSettingsMenu(
                    title = "2D Chess Pieces",
                    subtitle = if (!uiState.pieceStyle.is3D) uiState.pieceStyle.displayName else "${styles2d.size} sets",
                    expanded = expandedSection == SettingsSection.PIECES_2D,
                    onToggle = {
                        expandedSection = if (expandedSection == SettingsSection.PIECES_2D) null else SettingsSection.PIECES_2D
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        sectionOffsets[SettingsSection.PIECES_2D] = coords.positionInParent().y.toInt()
                    },
                    leadingPreview = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(uiState.boardTheme.lightSquare),
                            contentAlignment = Alignment.Center
                        ) {
                            ChessPieceGraphic(
                                piece = Piece(PieceType.QUEEN, PieceColor.BLACK),
                                style = active2dStyle,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        styles2d.chunked(3).forEach { rowStyles ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                rowStyles.forEach { style ->
                                    PieceStyleSwatch(
                                        style = style,
                                        boardTheme = uiState.boardTheme,
                                        selected = uiState.pieceStyle == style,
                                        onClick = { onSelectPieceStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowStyles.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Collapsible Gameplay Display Options
                Text(
                    text = "DISPLAY",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    letterSpacing = 1.sp
                )
                val enabledDisplayCount = listOf(
                    uiState.showCoordinates,
                    uiState.showLegalHints,
                    uiState.showLastMove,
                    uiState.animatePieces,
                    uiState.autoFlipPassAndPlay,
                    uiState.showMoveHistory,
                    uiState.showCapturedPieces,
                    uiState.keepScreenAwake,
                    uiState.autoQueenPromotion
                ).count { it }

                CollapsibleSettingsMenu(
                    title = "Display Options",
                    subtitle = "$enabledDisplayCount of 9 on",
                    expanded = expandedSection == SettingsSection.DISPLAY,
                    onToggle = {
                        expandedSection = if (expandedSection == SettingsSection.DISPLAY) null else SettingsSection.DISPLAY
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        sectionOffsets[SettingsSection.DISPLAY] = coords.positionInParent().y.toInt()
                    },
                    leadingPreview = {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_gear_six_regular,
                            contentDescription = null,
                            tint = c.iconDefault,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        SettingsSwitchRow(
                            title = "Coordinates",
                            checked = uiState.showCoordinates,
                            onCheckedChange = onToggleCoordinates,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Legal Move Dots",
                            checked = uiState.showLegalHints,
                            onCheckedChange = onToggleLegalHints,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Last Move Highlight",
                            checked = uiState.showLastMove,
                            onCheckedChange = onToggleLastMove,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Piece Animations",
                            subtitle = "Smooth move glide",
                            checked = uiState.animatePieces,
                            onCheckedChange = onToggleAnimatePieces,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Auto-Flip Board",
                            subtitle = "Rotate each turn in Pass & Play",
                            checked = uiState.autoFlipPassAndPlay,
                            onCheckedChange = onToggleAutoFlip,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Move History Bar",
                            checked = uiState.showMoveHistory,
                            onCheckedChange = onToggleMoveHistory,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Captured Pieces & Score",
                            checked = uiState.showCapturedPieces,
                            onCheckedChange = onToggleCapturedPieces,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Keep Screen Awake",
                            subtitle = "Prevent sleep while playing",
                            checked = uiState.keepScreenAwake,
                            onCheckedChange = onToggleKeepAwake,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Auto-Queen Promotion",
                            subtitle = "Promote pawns straight to Queen",
                            checked = uiState.autoQueenPromotion,
                            onCheckedChange = onToggleAutoQueen,
                            switchColors = switchColors
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // App & Updates (unified single outline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "APP",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                        letterSpacing = 1.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.cardBg)
                            .border(1.dp, c.border, RoundedCornerShape(18.dp))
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
                                tint = c.iconDefault,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Changelog",
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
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
                                    tint = if (isChecking || hasUpdate) c.iconActive else c.iconDefault,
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
                                            .background(c.danger)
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
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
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
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchColors: androidx.compose.material3.SwitchColors,
    subtitle: String? = null
) {
    val c = ChessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = c.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = switchColors
        )
    }
}

@Composable
private fun CollapsibleSettingsMenu(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    leadingPreview: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = ChessTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(220),
        label = "collapsibleChevron"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) c.borderSelected.copy(alpha = 0.45f) else c.border,
        animationSpec = tween(200),
        label = "collapsibleBorder"
    )
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.cardBg)
            .border(if (expanded) 1.25.dp else 1.dp, borderColor, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingPreview()
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Spacer(Modifier.width(8.dp))
            PhosphorIcon(
                resId = R.drawable.ic_ph_caret_right_regular,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = c.textMuted,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                content()
            }
        }
    }
}

@Composable
private fun SettingsBoardPreview(
    boardTheme: BoardTheme,
    pieceStyle: PieceStyle,
    showCoordinates: Boolean,
    showLegalHints: Boolean,
    showLastMove: Boolean
) {
    val c = ChessTheme.colors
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
            .border(1.dp, c.border, RoundedCornerShape(20.dp))
    ) {
        previewRows.forEachIndexed { r, rowPieces ->
            Row(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                rowPieces.forEachIndexed { col, piece ->
                    val isLight = (r + col) % 2 == 0
                    val sqColor by animateColorAsState(
                        targetValue = if (showLastMove && r == 1 && col == 2) {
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

                        if (showCoordinates && col == 0) {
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
                                text = files[col],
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
    boardTheme: BoardTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.cardSelectedBg else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = tween(180),
        label = "pieceStyleBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) c.textPrimary else c.textSecondary,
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
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = if (selected) 1.5.dp else 0.75.dp,
                    color = if (selected) c.borderSelected else c.border,
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(boardTheme.darkSquare),
                contentAlignment = Alignment.Center
            ) {
                ChessPieceGraphic(
                    piece = Piece(PieceType.KING, PieceColor.WHITE),
                    style = style,
                    modifier = Modifier.size(27.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(boardTheme.lightSquare),
                contentAlignment = Alignment.Center
            ) {
                ChessPieceGraphic(
                    piece = Piece(PieceType.KNIGHT, PieceColor.BLACK),
                    style = style,
                    modifier = Modifier.size(27.dp)
                )
            }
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
    val c = ChessTheme.colors

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = c.screenBg,
        contentColor = c.textPrimary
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
                        color = c.textMuted,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Version History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary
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
                            .background(c.cardBg)
                            .border(1.dp, c.border, RoundedCornerShape(18.dp))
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
                                color = c.textPrimary
                            )
                            if (index == 0) {
                                Text(
                                    text = "Latest",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.accentFg,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(c.accentBg)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        items.forEach { bullet ->
                            Text(
                                text = "×  $bullet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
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
    val c = ChessTheme.colors
    val context = LocalContext.current

    when (updateState) {
        UpdateState.Idle, UpdateState.Checking -> Unit

        is UpdateState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = c.cardBg,
                titleContentColor = c.textPrimary,
                textContentColor = c.textSecondary,
                title = { Text("Up to Date") },
                text = { Text("Chess v${updateState.currentVersion} is the latest version.") },
                confirmButton = {
                    TextButton(onClick = onDismissLater, shape = CircleShape) {
                        Text("OK", color = c.textPrimary)
                    }
                }
            )
        }

        is UpdateState.UpdateAvailable -> {
            val rel = updateState.release
            val cleanLines = remember(rel.releaseNotes) { formatUpdateNotes(rel.releaseNotes) }
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = c.cardBg,
                titleContentColor = c.textPrimary,
                textContentColor = c.textSecondary,
                title = { Text("Update ${rel.tagName}") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cleanLines.forEach { line ->
                            Text(
                                text = "× $line",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                    }
                },
                confirmButton = {
                    if (rel.apkDownloadUrl != null) {
                        Button(
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                            onClick = { onDownload(rel) }
                        ) { Text("Update") }
                    } else {
                        Button(
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rel.htmlUrl))
                                context.startActivity(intent)
                                onDismissLater()
                            }
                        ) { Text("Open Release") }
                    }
                },
                dismissButton = {
                    TextButton(shape = CircleShape, onClick = onDismissLater) {
                        Text("Later", color = c.textSecondary)
                    }
                }
            )
        }

        is UpdateState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = c.cardBg,
                titleContentColor = c.textPrimary,
                textContentColor = c.textSecondary,
                title = { Text("Downloading ${updateState.release.tagName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${updateState.progressPercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            color = c.accentBg,
                            trackColor = c.border,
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
                containerColor = c.cardBg,
                titleContentColor = c.textPrimary,
                textContentColor = c.textSecondary,
                title = { Text("Ready to Install") },
                text = {
                    Text("Version ${updateState.release.versionName} is downloaded.")
                },
                confirmButton = {
                    Button(
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                        onClick = {
                            GitHubUpdater.launchApkInstaller(context, updateState.apkFile)
                        }
                    ) { Text("Install") }
                },
                dismissButton = {
                    TextButton(shape = CircleShape, onClick = onDismissLater) {
                        Text("Close", color = c.textSecondary)
                    }
                }
            )
        }

        is UpdateState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = c.cardBg,
                titleContentColor = c.textPrimary,
                textContentColor = c.textSecondary,
                title = { Text("Update Check") },
                text = { Text(updateState.message) },
                confirmButton = {
                    TextButton(onClick = onDismissLater, shape = CircleShape) {
                        Text("OK", color = c.textPrimary)
                    }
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
