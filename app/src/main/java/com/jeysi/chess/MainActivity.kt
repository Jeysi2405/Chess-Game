package com.jeysi.chess

import android.Manifest
import android.app.Activity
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.AnimationSpeed
import com.jeysi.chess.model.AppThemeMode
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.ComputerPace
import com.jeysi.chess.model.MoveInputMode
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.model.SoundPack
import com.jeysi.chess.ui.components.AnimatedSegmentedToggle
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.MinimalOutlinedSwitch
import com.jeysi.chess.ui.components.OutlineCloseButton
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.screens.BoardEditorScreen
import com.jeysi.chess.ui.screens.ChessClockScreen
import com.jeysi.chess.ui.screens.GameScreen
import com.jeysi.chess.ui.screens.HomeScreen
import com.jeysi.chess.ui.screens.MatchHistoryScreen
import com.jeysi.chess.ui.screens.MatchReplayScreen
import com.jeysi.chess.ui.screens.MultiplayerLobbyScreen
import com.jeysi.chess.ui.screens.OtherGamesScreen
import com.jeysi.chess.ui.screens.PuzzleScreen
import com.jeysi.chess.ui.screens.ThemeSwatchCard
import com.jeysi.chess.ui.theme.AndroidChessTheme
import com.jeysi.chess.ui.theme.ChessTheme
import com.jeysi.chess.ui.theme.resolveIsDarkTheme
import com.jeysi.chess.updater.GitHubUpdater
import com.jeysi.chess.updater.UpdateState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    "v1.40.0" to listOf(
        "~ Fixed the gameplay bottom toolbar getting squished on smaller screens by pinning it cleanly to the bottom bar.",
        "~ Made the Opening Name appear briefly for 3.5 seconds when detected, then fade away cleanly.",
        "~ Fixed Tap-to-Move not triggering moves inside Puzzles and safely cancelled pending opponent replies on Retry or Skip."
    ),
    "v1.39.0" to listOf(
        "+ Added Interactive Board Replay from Match History with Start, Prev, Auto-Play, Next, End, and Flip controls.",
        "+ Added Post-Game Accuracy % and Move Rating Breakdown on the Game Over card and inside Match History.",
        "+ Added Drag-to-Paint in Board Editor so you can slide across squares to place or erase pieces quickly.",
        "+ Added a quick Move-Rating Legend sheet right on the move history bar.",
        "+ Added a standalone two-player Chess Clock (OTB Timer) under Other Chess Game → Tools."
    ),
    "v1.38.0" to listOf(
        "+ Added Random side option alongside White and Black on Home and Multiplayer host settings.",
        "+ Added your chosen Profile Avatar to your player strip during gameplay (and a Computer icon for bots).",
        "+ Added wrong-move shake, red flash, error sound, and haptic feedback in Puzzles.",
        "~ Saved and restored full move history and opening names when resuming auto-saved games.",
        "~ Made the Board Editor chessboard crisp and square to match Gameplay and Settings Preview."
    ),
    "v1.37.0" to listOf(
        "~ Reserved a fixed space for the Computer thinking badge so the opponent strip and chessboard never shift when it appears."
    ),
    "v1.36.0" to listOf(
        "~ Moved the Computer thinking badge and 3-dot animation cleanly outside of the opponent's name strip."
    ),
    "v1.35.0" to listOf(
        "~ Updated all Settings switches to a Minimal Pill Switch with a morphing Check/Dash indicator.",
        "~ Slowed down and polished the Bento Grid King Reveal app opening animation for a calmer entrance."
    ),
    "v1.34.0" to listOf(
        "+ Added the Bento Grid King Reveal app opening animation.",
        "~ Redesigned all Settings switches to a crisp Outlined Track + Dot style."
    ),
    "v1.33.0" to listOf(
        "+ Upgraded Sound Effects with 8 authentic open-source Lichess sound packs (Classic Wood, Woodland, Tournament, Studio Soft, Piano, Futuristic, Retro NES, Arcade SFX) plus real Atomic explosions.",
        "+ Added Profile Settings inside Multiplayer to edit your display name and pick a profile avatar.",
        "+ Added an in-app Legal screen inside Settings.",
        "~ Moved the Computer thinking badge and 3-dot animation above the opponent's name.",
        "~ Made the move history bar show 3 swipeable moves at a time with full, uncut text.",
        "~ Made the chessboard crisp and square (no rounded corners) in both gameplay and settings preview.",
        "~ Upgraded chess piece movement with smooth lift and tactile landing settle.",
        "- Removed the outline around the player person icon and all X close buttons."
    ),
    "v1.32.0" to listOf(
        "+ Added 8 selectable Sound Effect packs in Settings (Classic Wood, Marble, Crystal Glass, Tournament, Bamboo, Mechanical, Retro 8-Bit, Minimal Soft) with live audio preview.",
        "+ Added King check micro-shake, smooth 3D board flip dip, animated hint arrow draw-in, and rolling stat & eval numbers.",
        "~ Moved the Computer thinking indicator beside the opponent's name with an animated 3-dot wave.",
        "- Removed the loading spinner from the top bar when the Computer is thinking."
    ),
    "v1.31.0" to listOf(
        "+ Added tactile press-bounce springs across Bento cards, buttons, and Match History cards.",
        "+ Added smooth staggered entrance animations on Home, Other Chess Game, and Match History screens.",
        "+ Added spring pop-in animation for the move-rating badge on the chessboard.",
        "+ Added capture impact burst and fiery Atomic Chess explosion shockwave animations on the board."
    ),
    "v1.30.0" to listOf(
        "+ Added Match History icon right beside the Settings icon on the home screen.",
        "- Removed the left and right step arrows from the gameplay move history bar."
    ),
    "v1.29.0" to listOf(
        "~ Added distinct accent colors for Hint (amber), Draw (blue), and Resign (red) buttons in the gameplay toolbar.",
        "- Removed the move rating pill from the top bar (ratings remain on the board and move history)."
    ),
    "v1.28.0" to listOf(
        "+ Added floating move-rating badge on the chessboard's last-move square.",
        "~ Added a subtle rounded frame, elevation, and inner bevel highlight to the chessboard.",
        "~ Applied tabular digits across clocks, move numbers, scores, and stats so numbers stay aligned.",
        "~ Added subtle surface shading to selected Bento cards and the floating gameplay toolbar.",
        "~ Dimmed the inactive player's clock and added a pulsing outline ring when time is under 30 seconds."
    ),
    "v1.27.0" to listOf(
        "~ Enabled R8 optimization and resource shrinking for a smaller, faster app.",
        "~ Cached the chessboard background layer and added a memory-bounded piece bitmap cache for smoother animations and lower RAM usage.",
        "~ Added a Zobrist transposition table and killer-move ordering to make the Computer think faster.",
        "~ Isolated chess clock ticks so ticking timers no longer redraw the board or move list.",
        "~ Marked core game and UI state models as immutable to reduce unnecessary UI redraws."
    ),
    "v1.26.0" to listOf(
        "+ Added live rating for every move (Brilliant, Great, Best, Good, Inaccuracy, Mistake, Blunder) in gameplay and move history.",
        "+ Added Match History to save finished games with results, openings, and expandable move lists.",
        "~ Separated Reset Puzzle Progress and Reset Default Settings into their own dedicated Reset section in Settings."
    ),
    "v1.25.0" to listOf(
        "~ Made Other Chess Game a full-screen page with Chess Variants, Opponent selector, Board Editor, and a pinned Start button."
    ),
    "v1.24.0" to listOf(
        "+ Added Atomic Chess, Horde Chess, and Fog of War (Dark Chess) under Other Chess Game.",
        "+ Added Computer vs Computer spectator mode with Pause / Resume.",
        "+ Added Opening Name Detector, Auto-Save & Resume Game, Player Stats & Streaks, Board Editor, and Premoves.",
        "+ Added Exit Chess confirmation prompt when pressing Back on the home screen.",
        "+ Added PREVIEW label above the Settings mini-board preview.",
        "~ Updated Other Chess Game to use a Chess Pawn icon and Controls & Gameplay to use a Controller icon."
    ),
    "v1.23.0" to listOf(
        "+ Added Controls & Gameplay settings: Confirm Moves, Move Input Mode (Both / Tap / Drag), Animation Speed (Fast / Normal / Slow), and Computer Pace (Instant / Natural / Deep).",
        "+ Added Check Highlight toggle, Low-Time Alert (< 30s audio & haptic alert), and Reset Puzzle Progress / Reset Default Settings options.",
        "~ Pinned the home screen header (app logo, Chess title, Update icon, Settings icon) right below the status bar at the very top."
    ),
    "v1.22.0" to listOf(
        "+ Added Live Eval Bar above the chessboard with a Display Options toggle.",
        "+ Added 20 Built-in Offline Puzzles (Mate in 1, Mate in 2, and Tactics) with hints, auto-replies, and saved progress.",
        "+ Added Chess960 (Fischer Random) under Other Chess Game with official randomized openings and Chess960 castling."
    ),
    "v1.21.0" to listOf(
        "+ Added custom animated victory celebration & redesigned Game Over prompt screen with Review, New Game, and Quit actions.",
        "~ Filtered Bluetooth scan to display only eligible Chess hosts (plus optional paired phones) instead of unrelated Bluetooth devices.",
        "~ Updated Other Chess Game card to use a Chess Knight icon.",
        "~ Made Computer thinking time longer and more varied randomly for a natural pace.",
        "- Removed decorative status dots and trailing ellipsis dots across the UI."
    ),
    "v1.20.0" to listOf(
        "+ Added 3 new chess variants under Other Chess Game: Losers Chess, King of the Hill, and Three-Check.",
        "+ Added synthesized wooden Sound Effects and crisp Haptic Feedback for moves, captures, castling, check, and game over.",
        "+ Added Mac Chess style Spoken Moves voice announcer using Android Text-to-Speech.",
        "+ Added Sound Effects, Haptic Feedback, and Spoken Moves toggles inside Settings."
    ),
    "v1.19.0" to listOf(
        "+ Added Mac Chess variants: Crazyhouse (with reserve drop tray) and Suicide / Antichess.",
        "+ Added Other Chess Game menu card under vs Computer on the home screen.",
        "~ Simplified Leave Game prompt to ask Quit or Keep Playing.",
        "~ Updated app logo beside Chess to match the exact launcher icon.",
        "~ Replaced middle dot separators with × between paired labels.",
        "~ Updated Changelog and update notes to use +, ~, and - prefixes."
    ),
    "v1.18.0" to listOf(
        "+ Added a Leave Game confirmation prompt when backing out of a match.",
        "+ Made gameplay move history expandable into a full 2-column move list.",
        "+ Added app logo beside Chess and icons for Auto, Light, and Dark appearance.",
        "~ Improved chess piece contrast against backgrounds across Settings, promotions, and captured trays.",
        "~ Made the Computer pause naturally before moving and renamed AI to Computer / vs Computer.",
        "~ Auto-focused expanded Settings menus into view.",
        "- Removed the outline box around the Display settings icon."
    ),
    "v1.17.0" to listOf(
        "+ Added 12 new board themes: Maple, Rosewood, Espresso, Tournament, Sage, Ice, Nordic, Lavender, Sakura, Amber, Graphite, and Newspaper (24 themes total)."
    ),
    "v1.16.0" to listOf(
        "+ Added 14 more open-source 3D chess piece sets: Staunty Wood, Maestro Wood, Patina, Dubrovny Wood, Camelot, Gioco Wood, Gioco Metal, Tatiana Wood, RhosGFX, Riohacha, Papercut, FreeStaunton, Maya, and Kilfiger (28 3D sets, 44 total)."
    ),
    "v1.15.0" to listOf(
        "+ Added 18 more open-source chess piece sets (8 sculpted 3D and 10 crisp 2D sets).",
        "~ Upgraded piece rendering to high-DPI bitmaps with aspect-ratio fitting, clean board margins, crisp pixel scaling, and softer 3D shadows.",
        "~ Made Display settings a clean collapsible menu."
    ),
    "v1.14.0" to listOf(
        "+ Added 7 new Display settings: Last Move Highlight, Piece Animations, Auto-Flip Board, Move History Bar, Captured Pieces & Score, Keep Screen Awake, and Auto-Queen Promotion."
    ),
    "v1.13.0" to listOf(
        "+ Added customizable match time controls directly inside the Multiplayer lobby.",
        "+ Added dedicated Auto, Light, and Dark app theme modes with matching system bars.",
        "~ Unified Wi-Fi/Hotspot and Bluetooth into one Multiplayer card opening the lobby directly.",
        "~ Turned Board Theme, 3D Chess Pieces, and 2D Chess Pieces into collapsible menus."
    ),
    "v1.12.0" to listOf(
        "+ Added 6 front-facing 3D sculpted sets and 6 crisp 2D piece sets.",
        "+ Expanded board themes to 12 curated designs.",
        "+ Added a live pulsing TURN indicator and turn status in gameplay.",
        "~ Fixed the last-move indicator with tinted squares and accent borders."
    ),
    "v1.11.0" to listOf(
        "+ Added studio-rendered 3D chess piece sets.",
        "~ Upgraded move history into an interactive pill timeline with step arrows and board review."
    ),
    "v1.10.0" to listOf(
        "+ Added realistic parabolic piece glide, ground shadows, captured-piece fade, and pop-in legal dots.",
        "+ Added a live mini chessboard preview inside Settings.",
        "- Removed harsh default click ripples in favor of smooth spring animations."
    ),
    "v1.9.0" to listOf(
        "~ Upgraded 3D chess piece shading and subtle board square lighting.",
        "~ Fixed text contrast and refined Settings and Changelog layouts."
    ),
    "v1.8.0" to listOf(
        "+ Added smooth sliding piece animations and full-screen Settings.",
        "~ Fixed Back navigation to return to the exact previous screen.",
        "- Removed PGN export and history sheet."
    ),
    "v1.7.0" to listOf(
        "~ Moved rank numbers and file letters inside board squares.",
        "~ Made legal move dots adapt to each board theme."
    ),
    "v1.6.0" to listOf(
        "+ Added Obsidian, Midnight, and Walnut board themes.",
        "~ Switched all text and numbers to Google Sans.",
        "- Removed unused fonts and code."
    ),
    "v1.5.0" to listOf(
        "+ Added download indicator when updates are available.",
        "~ Made Changelog full-screen with outlined close buttons."
    ),
    "v1.4.0" to listOf(
        "~ Updated app logo to the Bento Grid King monochrome icon."
    ),
    "v1.3.0" to listOf(
        "+ Added Android notifications for available updates and in-app Changelog viewer.",
        "~ Made gameplay bottom bar a floating rounded pill."
    ),
    "v1.2.0" to listOf(
        "~ Switched to deep dark monochrome theme with outlined Bento cards and rounded buttons."
    ),
    "v1.0.0" to listOf(
        "+ Initial release with full chess rules, Computer, Pass & Play, Hotspot/Wi-Fi, Bluetooth, clocks, hints, and in-app updates."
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
    var showLegalScreen by remember { mutableStateOf(false) }
    var showLaunchReveal by remember { mutableStateOf(true) }
    var updateDialogDismissed by remember { mutableStateOf(false) }
    var showExitAppDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.screen == AppScreen.HOME && !showSettingsScreen && !showChangelogScreen && !showLegalScreen) {
        showExitAppDialog = true
    }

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
                    onSelectSide = vm::setSidePreference,
                    onSelectDifficulty = vm::setAiDifficulty,
                    onSelectTimeControl = vm::setTimeControl,
                    onStartLocalGame = vm::startLocalGame,
                    onOpenOtherGames = vm::openOtherGames,
                    onResumeSavedGame = vm::resumeSavedGame,
                    onDismissSavedGame = vm::dismissSavedGame,
                    onOpenPuzzles = vm::openPuzzles,
                    onOpenMultiplayerLobby = vm::openMultiplayerLobby,
                    onOpenMatchHistory = vm::openMatchHistory,
                    onOpenSettings = { showSettingsScreen = true },
                    onOpenUpdate = { updateDialogDismissed = false }
                )

                AppScreen.OTHER_GAMES -> OtherGamesScreen(
                    matchCount = uiState.matchHistory.size,
                    onStartVariantGame = vm::startVariantGame,
                    onOpenBoardEditor = vm::openBoardEditor,
                    onOpenChessClock = vm::openChessClock,
                    onOpenMatchHistory = vm::openMatchHistory,
                    onBack = vm::navigateBack
                )

                AppScreen.MATCH_HISTORY -> MatchHistoryScreen(
                    entries = uiState.matchHistory,
                    onReplayEntry = vm::openMatchReplay,
                    onDeleteEntry = vm::deleteMatchHistoryEntry,
                    onClearAll = vm::clearMatchHistory,
                    onBack = vm::navigateBack
                )

                AppScreen.MATCH_REPLAY -> {
                    val entry = uiState.activeReplayEntry
                    if (entry != null) {
                        MatchReplayScreen(
                            entry = entry,
                            uiState = uiState,
                            onBack = vm::navigateBack
                        )
                    } else {
                        vm.navigateBack()
                    }
                }

                AppScreen.CHESS_CLOCK -> ChessClockScreen(
                    initialTimeControl = uiState.config.timeControl,
                    onTapFeedback = vm::playClockTapFeedback,
                    onLowTimeFeedback = vm::playClockLowTimeFeedback,
                    onBack = vm::navigateBack
                )

                AppScreen.PUZZLES -> PuzzleScreen(
                    uiState = uiState,
                    onPuzzleSolved = vm::markPuzzleSolved,
                    onMoveFeedback = vm::playPuzzleFeedback,
                    onWrongMoveFeedback = vm::playWrongMoveFeedback,
                    onOpenSettings = { showSettingsScreen = true },
                    onBack = vm::navigateBack
                )

                AppScreen.BOARD_EDITOR -> BoardEditorScreen(
                    uiState = uiState,
                    onStartCustomPosition = vm::startCustomBoardGame,
                    onBack = vm::navigateBack
                )

                AppScreen.MULTIPLAYER_LOBBY -> MultiplayerLobbyScreen(
                    uiState = uiState,
                    multiplayer = vm.multiplayer,
                    onSwitchTransport = vm::openMultiplayerLobby,
                    onPlayerNameChange = vm::setLocalPlayerName,
                    onSelectAvatar = vm::setLocalPlayerAvatar,
                    onSelectHostSide = vm::setSidePreference,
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
                    clockStateFlow = vm.clockState,
                    onSquareTap = vm::onSquareTap,
                    onDragMove = vm::onDragMove,
                    onSelectPocketPiece = vm::onSelectPocketPiece,
                    onConfirmPendingMove = vm::confirmPendingMove,
                    onCancelPendingMove = vm::cancelPendingMove,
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
                    onToggleBotPaused = vm::toggleBotMatchPaused,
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
                onToggleEvalBar = vm::setShowEvalBar,
                onToggleCheckHighlight = vm::setShowCheckHighlight,
                onToggleConfirmMoves = vm::setConfirmMoves,
                onSelectMoveInput = vm::setMoveInputMode,
                onSelectAnimationSpeed = vm::setAnimationSpeed,
                onSelectComputerPace = vm::setComputerPace,
                onToggleLowTimeAlert = vm::setLowTimeAlert,
                onToggleSound = vm::setSoundEnabled,
                onSelectSoundPack = vm::setSoundPack,
                onToggleHaptics = vm::setHapticsEnabled,
                onToggleSpokenMoves = vm::setSpokenMovesEnabled,
                onResetPuzzles = vm::resetPuzzleProgress,
                onResetStats = vm::resetPlayerStats,
                onResetSettings = vm::resetSettingsToDefaults,
                onOpenMatchHistory = {
                    showSettingsScreen = false
                    vm.openMatchHistory()
                },
                onOpenChangelog = { showChangelogScreen = true },
                onOpenLegal = { showLegalScreen = true },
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

        AnimatedVisibility(
            visible = showLegalScreen,
            enter = slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(240)) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it / 6 }, animationSpec = tween(200)) + fadeOut(tween(180))
        ) {
            LegalFullScreen(onClose = { showLegalScreen = false })
        }

        if (showLaunchReveal) {
            BentoGridKingRevealOverlay(onFinished = { showLaunchReveal = false })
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

    if (showExitAppDialog) {
        val c = ChessTheme.colors
        AlertDialog(
            onDismissRequest = { showExitAppDialog = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Exit Chess?") },
            text = { Text("Are you sure you want to close the app?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = {
                        showExitAppDialog = false
                        (context as? Activity)?.finish()
                    }
                ) { Text("Exit", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { showExitAppDialog = false }) {
                    Text("Stay", color = c.textSecondary)
                }
            }
        )
    }
}

private enum class SettingsSection {
    BOARD_THEME,
    PIECES_3D,
    PIECES_2D,
    DISPLAY,
    GAMEPLAY,
    AUDIO,
    STATS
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
    onToggleEvalBar: (Boolean) -> Unit,
    onToggleCheckHighlight: (Boolean) -> Unit,
    onToggleConfirmMoves: (Boolean) -> Unit,
    onSelectMoveInput: (MoveInputMode) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeed) -> Unit,
    onSelectComputerPace: (ComputerPace) -> Unit,
    onToggleLowTimeAlert: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSelectSoundPack: (SoundPack) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSpokenMoves: (Boolean) -> Unit,
    onResetPuzzles: () -> Unit,
    onResetStats: () -> Unit,
    onResetSettings: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenLegal: () -> Unit,
    onCheckUpdates: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val c = ChessTheme.colors
    val scrollState = rememberScrollState()
    var expandedSection by remember { mutableStateOf<SettingsSection?>(null) }
    var showResetPuzzlesConfirm by remember { mutableStateOf(false) }
    var showResetSettingsConfirm by remember { mutableStateOf(false) }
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
                Text(
                    text = "PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    letterSpacing = 1.sp
                )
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
                    uiState.autoQueenPromotion,
                    uiState.showEvalBar,
                    uiState.showCheckHighlight
                ).count { it }

                CollapsibleSettingsMenu(
                    title = "Display Options",
                    subtitle = "$enabledDisplayCount of 11 on",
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
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Live Eval Bar",
                            subtitle = "Show position advantage above board",
                            checked = uiState.showEvalBar,
                            onCheckedChange = onToggleEvalBar,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Check Highlight",
                            subtitle = "Red glow on checked King",
                            checked = uiState.showCheckHighlight,
                            onCheckedChange = onToggleCheckHighlight,
                            switchColors = switchColors
                        )
                    }
                }

                // Collapsible Controls & Gameplay
                CollapsibleSettingsMenu(
                    title = "Controls & Gameplay",
                    subtitle = "${uiState.moveInputMode.label} × ${uiState.computerPace.label}",
                    expanded = expandedSection == SettingsSection.GAMEPLAY,
                    onToggle = {
                        expandedSection = if (expandedSection == SettingsSection.GAMEPLAY) null else SettingsSection.GAMEPLAY
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        sectionOffsets[SettingsSection.GAMEPLAY] = coords.positionInParent().y.toInt()
                    },
                    leadingPreview = {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_game_controller_regular,
                            contentDescription = null,
                            tint = c.iconDefault,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSwitchRow(
                            title = "Confirm Moves",
                            subtitle = "Tap Confirm before committing a move",
                            checked = uiState.confirmMoves,
                            onCheckedChange = onToggleConfirmMoves,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Move Input",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary
                            )
                            AnimatedSegmentedToggle(
                                options = MoveInputMode.entries,
                                selected = uiState.moveInputMode,
                                labelOf = { it.label },
                                onSelect = onSelectMoveInput
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Animation Speed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary
                            )
                            AnimatedSegmentedToggle(
                                options = AnimationSpeed.entries,
                                selected = uiState.animationSpeed,
                                labelOf = { it.label },
                                onSelect = onSelectAnimationSpeed
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Computer Pace",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary
                            )
                            AnimatedSegmentedToggle(
                                options = ComputerPace.entries,
                                selected = uiState.computerPace,
                                labelOf = { it.label },
                                onSelect = onSelectComputerPace
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }

                val enabledAudioCount = listOf(
                    uiState.soundEnabled,
                    uiState.hapticsEnabled,
                    uiState.spokenMovesEnabled,
                    uiState.lowTimeAlert
                ).count { it }

                CollapsibleSettingsMenu(
                    title = "Sound & Haptics",
                    subtitle = "${uiState.soundPack.displayName} × $enabledAudioCount/4",
                    expanded = expandedSection == SettingsSection.AUDIO,
                    onToggle = {
                        expandedSection = if (expandedSection == SettingsSection.AUDIO) null else SettingsSection.AUDIO
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        sectionOffsets[SettingsSection.AUDIO] = coords.positionInParent().y.toInt()
                    },
                    leadingPreview = {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_broadcast_regular,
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
                            title = "Sound Effects",
                            subtitle = "Play sound on moves, captures & check",
                            checked = uiState.soundEnabled,
                            onCheckedChange = onToggleSound,
                            switchColors = switchColors
                        )
                        AnimatedVisibility(
                            visible = uiState.soundEnabled,
                            enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SOUND THEME (TAP TO PREVIEW)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = c.textMuted,
                                    letterSpacing = 0.8.sp
                                )
                                SoundPack.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { pack ->
                                            val isSel = uiState.soundPack == pack
                                            val chipBg by animateColorAsState(
                                                targetValue = if (isSel) c.cardSelectedBg else c.screenBg,
                                                animationSpec = tween(160),
                                                label = "soundPackBg"
                                            )
                                            val chipBorder by animateColorAsState(
                                                targetValue = if (isSel) c.borderSelected else c.border,
                                                animationSpec = tween(160),
                                                label = "soundPackBorder"
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(chipBg)
                                                    .border(if (isSel) 1.5.dp else 1.dp, chipBorder, RoundedCornerShape(12.dp))
                                                    .clickable { onSelectSoundPack(pack) }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = pack.displayName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = c.textPrimary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = pack.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    color = c.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Haptic Feedback",
                            subtitle = "Subtle vibration on moves & check",
                            checked = uiState.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Low-Time Alert",
                            subtitle = "Alert when clock drops below 30s",
                            checked = uiState.lowTimeAlert,
                            onCheckedChange = onToggleLowTimeAlert,
                            switchColors = switchColors
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        SettingsSwitchRow(
                            title = "Spoken Moves",
                            subtitle = "Announce moves aloud",
                            checked = uiState.spokenMovesEnabled,
                            onCheckedChange = onToggleSpokenMoves,
                            switchColors = switchColors
                        )
                    }
                }

                // Collapsible Player Stats & Streaks
                CollapsibleSettingsMenu(
                    title = "Stats & Streaks",
                    subtitle = "${uiState.stats.wins}W × ${uiState.stats.draws}D × ${uiState.stats.losses}L",
                    expanded = expandedSection == SettingsSection.STATS,
                    onToggle = {
                        expandedSection = if (expandedSection == SettingsSection.STATS) null else SettingsSection.STATS
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        sectionOffsets[SettingsSection.STATS] = coords.positionInParent().y.toInt()
                    },
                    leadingPreview = {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_chart_bar_regular,
                            contentDescription = null,
                            tint = c.iconDefault,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatPillCell("GAMES", uiState.stats.gamesPlayed, Modifier.weight(1f))
                            StatPillCell("WINS", uiState.stats.wins, Modifier.weight(1f))
                            StatPillCell("DRAWS", uiState.stats.draws, Modifier.weight(1f))
                            StatPillCell("LOSSES", uiState.stats.losses, Modifier.weight(1f))
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Win Streak",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = "Current ${uiState.stats.currentStreak} × Best ${uiState.stats.bestStreak}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            TextButton(onClick = onResetStats, shape = CircleShape) {
                                Text("Reset", color = c.danger)
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenMatchHistory)
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Match History",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${uiState.matchHistory.size} saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                            Spacer(Modifier.width(6.dp))
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_caret_right_regular,
                                contentDescription = null,
                                tint = c.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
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
                                .clickable(onClick = onOpenLegal)
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_info_regular,
                                contentDescription = null,
                                tint = c.iconDefault,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Legal",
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
                                    isChecking -> "Checking for Updates"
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

                Spacer(Modifier.height(6.dp))

                // Separate Reset Section (Puzzle Progress & Default Settings)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RESET",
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
                                .clickable { showResetPuzzlesConfirm = true }
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reset Puzzle Progress",
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${uiState.solvedPuzzleIds.size}/20",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.textSecondary
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showResetSettingsConfirm = true }
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reset Default Settings",
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.danger,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showResetPuzzlesConfirm) {
        AlertDialog(
            onDismissRequest = { showResetPuzzlesConfirm = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Reset Puzzle Progress?") },
            text = { Text("Clear all solved puzzle checkmarks so you can replay them from scratch?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = {
                        showResetPuzzlesConfirm = false
                        onResetPuzzles()
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { showResetPuzzlesConfirm = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    if (showResetSettingsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSettingsConfirm = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Reset Default Settings?") },
            text = { Text("Restore Appearance, Board Theme, Pieces, Display, Controls, and Sound settings to defaults?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = androidx.compose.ui.graphics.Color.White),
                    onClick = {
                        showResetSettingsConfirm = false
                        onResetSettings()
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { showResetSettingsConfirm = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatPillCell(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val animatedVal by animateIntAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 360),
        label = "statRoll"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = animatedVal.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = c.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = c.textMuted,
            letterSpacing = 0.6.sp
        )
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
        MinimalOutlinedSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun BentoGridKingRevealOverlay(
    onFinished: () -> Unit
) {
    val c = ChessTheme.colors
    val tileProgress = remember { Animatable(0f) }
    val kingScale = remember { Animatable(0.58f) }
    val kingAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Phase 1: 4 Bento tiles glide together smoothly into a crisp square
        tileProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 560,
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            )
        )
        delay(90)
        // Phase 2: King silhouette settles gently into the Bento grid while wordmark fades up
        coroutineScope {
            launch { kingAlpha.animateTo(1f, animationSpec = tween(340)) }
            launch {
                kingScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
                )
            }
            launch {
                delay(140)
                titleAlpha.animateTo(1f, animationSpec = tween(320))
            }
        }
        delay(420)
        // Phase 3: Slow, graceful dissolve into the Home screen
        coroutineScope {
            launch {
                overlayScale.animateTo(
                    targetValue = 1.05f,
                    animationSpec = tween(380, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                )
            }
            launch { overlayAlpha.animateTo(0f, animationSpec = tween(380)) }
        }
        onFinished()
    }

    val tileShift = (1f - tileProgress.value) * 26f
    val tileCorner = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha.value
                scaleX = overlayScale.value
                scaleY = overlayScale.value
            }
            .background(c.screenBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(86.dp),
                contentAlignment = Alignment.Center
            ) {
                // 2x2 Bento Grid sliding together
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    translationX = -tileShift * density
                                    translationY = -tileShift * density
                                    alpha = tileProgress.value
                                }
                                .clip(tileCorner)
                                .background(c.cardElevatedBg)
                                .border(1.dp, c.border, tileCorner)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    translationX = tileShift * density
                                    translationY = -tileShift * density
                                    alpha = tileProgress.value
                                }
                                .clip(tileCorner)
                                .background(c.cardBg)
                                .border(1.dp, c.border, tileCorner)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    translationX = -tileShift * density
                                    translationY = tileShift * density
                                    alpha = tileProgress.value
                                }
                                .clip(tileCorner)
                                .background(c.cardBg)
                                .border(1.dp, c.border, tileCorner)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    translationX = tileShift * density
                                    translationY = tileShift * density
                                    alpha = tileProgress.value
                                }
                                .clip(tileCorner)
                                .background(c.cardElevatedBg)
                                .border(1.dp, c.border, tileCorner)
                        )
                    }
                }

                // Exact App Logo King Silhouette revealing at center
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .graphicsLayer {
                            alpha = kingAlpha.value
                            scaleX = kingScale.value
                            scaleY = kingScale.value
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, c.borderSelected.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "Chess",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(120.dp)
                    )
                }
            }

            Text(
                text = "Chess",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = (1f - titleAlpha.value) * 8f * density
                }
            )
        }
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
            .clip(RectangleShape)
            .border(1.dp, c.border, RectangleShape)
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
private fun LegalFullScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val c = ChessTheme.colors

    val legalSections = listOf(
        "Privacy" to listOf(
            "All games, match history, puzzle progress, player stats, and settings are stored only on your device.",
            "This app does not collect personal data, does not track your activity, and includes no ads.",
            "Internet access is used only to check for app updates from GitHub Releases and to play local Wi-Fi or Hotspot matches with nearby players."
        ),
        "Open-Source Artwork & Sounds" to listOf(
            "Chess piece designs and sound effect packs include open-source community sets created by Lichess contributors and independent chess artists under their respective open-source and Creative Commons licenses.",
            "Interface icons are sourced from Phosphor Icons under the MIT License."
        ),
        "Terms & Disclaimer" to listOf(
            "Chess is provided as-is for personal entertainment and practice.",
            "Version ${BuildConfig.VERSION_NAME} — Built for distraction-free chess on Android."
        )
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LEGAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Privacy & Licenses",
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
                legalSections.forEach { (heading, paragraphs) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.cardBg)
                            .border(1.dp, c.border, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        paragraphs.forEach { body ->
                            Text(
                                text = body,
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
                        items.forEach { entry ->
                            ChangelogBulletRow(entry)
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
                            ChangelogBulletRow(line)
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

@Composable
private fun ChangelogBulletRow(entry: String) {
    val c = ChessTheme.colors
    val trimmed = entry.trim()
    val symbol = when {
        trimmed.startsWith("+") -> "+"
        trimmed.startsWith("~") -> "~"
        trimmed.startsWith("-") -> "-"
        else -> "+"
    }
    val body = if (trimmed.startsWith("+") || trimmed.startsWith("~") || trimmed.startsWith("-")) {
        trimmed.drop(1).trim()
    } else {
        trimmed
    }
    val symbolColor = when (symbol) {
        "+" -> c.turnDot
        "-" -> c.danger
        else -> c.textPrimary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = symbolColor,
            modifier = Modifier.width(18.dp)
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatUpdateNotes(raw: String): List<String> {
    val lines = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map { it.trimStart('#').trim() }
        .filterNot { it.startsWith("what's new", ignoreCase = true) }
        .map { line ->
            val cleaned = line.replace("**", "").trim()
            when {
                cleaned.startsWith("+ ") || cleaned.startsWith("~ ") || cleaned.startsWith("- ") -> cleaned
                cleaned.startsWith("* ") -> "+ " + cleaned.removePrefix("* ").trim()
                cleaned.startsWith("• ") -> "+ " + cleaned.removePrefix("• ").trim()
                else -> cleaned
            }
        }
        .filter { it.isNotBlank() }
        .toList()
    return lines.ifEmpty { listOf("~ New improvements and fixes.") }
}
