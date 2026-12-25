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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeysi.chess.ui.components.SmoothDecelEasing
import com.jeysi.chess.ui.screens.BoardEditorScreen
import com.jeysi.chess.ui.screens.ChangelogBulletRow
import com.jeysi.chess.ui.screens.ChangelogFullScreen
import com.jeysi.chess.ui.screens.ChessClockScreen
import com.jeysi.chess.ui.screens.GameScreen
import com.jeysi.chess.ui.screens.HomeScreen
import com.jeysi.chess.ui.screens.LegalFullScreen
import com.jeysi.chess.ui.screens.MatchHistoryScreen
import com.jeysi.chess.ui.screens.MatchReplayScreen
import com.jeysi.chess.ui.screens.MultiplayerLobbyScreen
import com.jeysi.chess.ui.screens.OtherGamesScreen
import com.jeysi.chess.ui.screens.PuzzleScreen
import com.jeysi.chess.ui.screens.SettingsFullScreen
import com.jeysi.chess.ui.screens.formatUpdateNotes
import com.jeysi.chess.ui.theme.AndroidChessTheme
import com.jeysi.chess.ui.theme.ChessTheme
import com.jeysi.chess.ui.theme.resolveIsDarkTheme
import com.jeysi.chess.updater.GitHubUpdater
import com.jeysi.chess.updater.ReleaseInfo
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

@Composable
private fun ChessAppRoot(
    vm: ChessViewModel,
    uiState: ChessUiState
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppForeground by remember { mutableStateOf(true) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    var showChangelogScreen by rememberSaveable { mutableStateOf(false) }
    var showLegalScreen by rememberSaveable { mutableStateOf(false) }
    var showLaunchReveal by rememberSaveable { mutableStateOf(true) }
    var updateDialogDismissed by rememberSaveable { mutableStateOf(false) }
    var showExitAppDialog by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppForeground = true
                Lifecycle.Event.ON_PAUSE -> isAppForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isTimerPaused = !isAppForeground || showSettingsScreen || showChangelogScreen || showLegalScreen || showExitAppDialog
    LaunchedEffect(isTimerPaused) {
        vm.setClockPaused(isTimerPaused)
    }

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
                    (slideInHorizontally(tween(300, easing = SmoothDecelEasing)) { it / 6 } +
                        fadeIn(tween(240, easing = SmoothDecelEasing)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(300, easing = SmoothDecelEasing)))
                        .togetherWith(
                            slideOutHorizontally(tween(240, easing = SmoothDecelEasing)) { -it / 10 } +
                                fadeOut(tween(180))
                        )
                } else {
                    (slideInHorizontally(tween(280, easing = SmoothDecelEasing)) { -it / 7 } +
                        fadeIn(tween(220, easing = SmoothDecelEasing)) +
                        scaleIn(initialScale = 0.99f, animationSpec = tween(280, easing = SmoothDecelEasing)))
                        .togetherWith(
                            slideOutHorizontally(tween(240, easing = SmoothDecelEasing)) { it / 8 } +
                                fadeOut(tween(170))
                        )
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
                    onToggleAutoFlip = vm::setAutoFlipPassAndPlay,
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
                        LaunchedEffect(Unit) { vm.navigateBack() }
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
                    isTimerPaused = isTimerPaused,
                    onPuzzleSolved = vm::markPuzzleSolved,
                    onDailyPuzzleSolved = vm::markDailyPuzzleSolved,
                    onRecordRushScore = vm::recordRushScore,
                    onRecordStormScore = vm::recordStormScore,
                    onRecordPuzzleStreak = vm::recordPuzzleStreak,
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
                    onToggleAutoFlip = vm::setAutoFlipPassAndPlay,
                    onToggleBotPaused = vm::toggleBotMatchPaused,
                    onOpenSettings = { showSettingsScreen = true },
                    onBack = vm::navigateBack
                )
            }
        }

        AnimatedVisibility(
            visible = showSettingsScreen,
            enter = slideInVertically(initialOffsetY = { it / 10 }, animationSpec = tween(300, easing = SmoothDecelEasing)) +
                fadeIn(tween(240, easing = SmoothDecelEasing)) +
                scaleIn(initialScale = 0.98f, animationSpec = tween(300, easing = SmoothDecelEasing)),
            exit = slideOutVertically(targetOffsetY = { it / 12 }, animationSpec = tween(220, easing = SmoothDecelEasing)) +
                fadeOut(tween(180)) +
                scaleOut(targetScale = 0.985f, animationSpec = tween(220))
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
            enter = slideInVertically(initialOffsetY = { it / 10 }, animationSpec = tween(300, easing = SmoothDecelEasing)) +
                fadeIn(tween(240, easing = SmoothDecelEasing)),
            exit = slideOutVertically(targetOffsetY = { it / 12 }, animationSpec = tween(220, easing = SmoothDecelEasing)) +
                fadeOut(tween(180))
        ) {
            ChangelogFullScreen(onClose = { showChangelogScreen = false })
        }

        AnimatedVisibility(
            visible = showLegalScreen,
            enter = slideInVertically(initialOffsetY = { it / 10 }, animationSpec = tween(300, easing = SmoothDecelEasing)) +
                fadeIn(tween(240, easing = SmoothDecelEasing)),
            exit = slideOutVertically(targetOffsetY = { it / 12 }, animationSpec = tween(220, easing = SmoothDecelEasing)) +
                fadeOut(tween(180))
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
        tileProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 560,
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            )
        )
        delay(90)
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
private fun UpdateDialogHost(
    updateState: UpdateState,
    onDownload: (ReleaseInfo) -> Unit,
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
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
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
            val lifecycleOwner = LocalLifecycleOwner.current
            var canInstall by remember { mutableStateOf(GitHubUpdater.canInstallPackages(context)) }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        canInstall = GitHubUpdater.canInstallPackages(context)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            AlertDialog(
                onDismissRequest = onDismissLater,
                containerColor = c.cardBg,
                titleContentColor = c.textPrimary,
                textContentColor = c.textSecondary,
                title = { Text("Ready to Install") },
                text = {
                    Text(
                        if (canInstall) {
                            "Version ${updateState.release.versionName} is downloaded and ready to install."
                        } else {
                            "Version ${updateState.release.versionName} is downloaded. Allow \"Install unknown apps\" for Chess in Settings, then return and tap Install."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                        onClick = {
                            if (GitHubUpdater.launchApkInstaller(context, updateState.apkFile)) {
                                canInstall = true
                            }
                        }
                    ) { Text(if (canInstall) "Install" else "Allow in Settings") }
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
