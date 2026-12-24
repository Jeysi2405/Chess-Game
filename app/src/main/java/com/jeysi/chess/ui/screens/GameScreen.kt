package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.ClockState
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.MoveRating
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.engine.Square
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.model.ProfileAvatar
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.ChessBoardView
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.ProfileAvatarBadge
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.SmoothDecelEasing
import com.jeysi.chess.ui.components.pressBounce
import com.jeysi.chess.ui.theme.ChessTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: ChessUiState,
    clockStateFlow: StateFlow<ClockState>,
    onSquareTap: (Square) -> Unit,
    onDragMove: (Square, Square) -> Unit,
    onSelectPocketPiece: (PieceType) -> Unit,
    onConfirmPendingMove: () -> Unit,
    onCancelPendingMove: () -> Unit,
    onConfirmPromotion: (PieceType) -> Unit,
    onCancelPromotion: () -> Unit,
    onRequestHint: () -> Unit,
    onRequestUndo: () -> Unit,
    onRespondUndo: (Boolean) -> Unit,
    onOfferDraw: () -> Unit,
    onRespondDraw: (Boolean) -> Unit,
    onResign: () -> Unit,
    onRematch: () -> Unit,
    onRespondRematch: (Boolean) -> Unit,
    onFlipBoard: () -> Unit,
    onToggleAutoFlip: (Boolean) -> Unit,
    onToggleBotPaused: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val view = LocalView.current
    var showResignConfirm by remember { mutableStateOf(false) }
    var showLeaveGameDialog by remember { mutableStateOf(false) }
    var showRatingLegend by remember { mutableStateOf(false) }
    var dismissedGameOverKey by remember { mutableStateOf<Int?>(null) }
    var reviewPlyIndex by remember { mutableStateOf<Int?>(null) }
    var visibleOpeningToast by remember { mutableStateOf<String?>(null) }

    // Show detected opening briefly for 3.5 seconds, then fade it out cleanly
    LaunchedEffect(uiState.openingName) {
        val name = uiState.openingName
        if (!name.isNullOrBlank()) {
            visibleOpeningToast = name
            delay(3500L)
            visibleOpeningToast = null
        } else {
            visibleOpeningToast = null
        }
    }

    val handleLeaveAttempt: () -> Unit = {
        if (uiState.gameState.status.isGameOver) {
            onBack()
        } else {
            showLeaveGameDialog = true
        }
    }

    DisposableEffect(view, uiState.keepScreenAwake) {
        val previous = view.keepScreenOn
        view.keepScreenOn = uiState.keepScreenAwake
        onDispose {
            view.keepScreenOn = previous
        }
    }

    LaunchedEffect(uiState.showMoveHistory) {
        if (!uiState.showMoveHistory) {
            reviewPlyIndex = null
        }
    }

    val (capturedByWhite, capturedByBlack, materialDiff) = remember(uiState.gameState) {
        ChessEngine.capturedAndAdvantage(uiState.gameState)
    }

    val topColor = if (uiState.flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    val moveListState = rememberLazyListState()
    LaunchedEffect(uiState.gameState.history.size) {
        reviewPlyIndex = null
        if (uiState.gameState.history.isNotEmpty()) {
            moveListState.animateScrollToItem(uiState.gameState.history.lastIndex)
        }
    }
    LaunchedEffect(reviewPlyIndex) {
        val target = reviewPlyIndex
        if (target != null && target in uiState.gameState.history.indices) {
            moveListState.animateScrollToItem(target)
        }
    }

    val reviewedBoard = remember(reviewPlyIndex, uiState.gameState) {
        val idx = reviewPlyIndex ?: return@remember null
        val hist = uiState.gameState.history
        if (idx !in hist.indices || idx == hist.lastIndex) null
        else hist[idx + 1].previousSnapshot.board
    }
    val reviewedLastMove = remember(reviewPlyIndex, uiState.gameState) {
        val idx = reviewPlyIndex ?: return@remember null
        uiState.gameState.history.getOrNull(idx)?.move
    }

    BackHandler(onBack = handleLeaveAttempt)

    val topTitle = when {
        uiState.gameState.status is GameStatus.Check -> "Check"
        uiState.gameState.status.isGameOver -> uiState.gameState.status.pgnResult()
        uiState.gameState.variant != ChessVariant.STANDARD -> {
            val modeLabel = if (uiState.config.mode == GameMode.VS_AI) {
                "Computer"
            } else {
                uiState.config.mode.title
            }
            "${uiState.gameState.variant.displayName} × $modeLabel"
        }
        uiState.config.mode == GameMode.VS_AI -> "Computer × ${uiState.config.aiDifficulty.displayName}"
        else -> uiState.config.mode.title
    }

    val gameOverHash = uiState.gameState.history.size * 31 + uiState.gameState.status.hashCode()
    val showGameOverOverlay = uiState.gameState.status.isGameOver && dismissedGameOverKey != gameOverHash

    Box(modifier = Modifier.fillMaxSize()) {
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
                    Column {
                        Text(
                            text = topTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (uiState.gameState.status is GameStatus.Check) c.danger else c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!uiState.gameState.status.isGameOver) {
                            AnimatedContent(
                                targetState = uiState.gameState.turn,
                                transitionSpec = {
                                    (fadeIn(tween(200, easing = SmoothDecelEasing)) +
                                        slideInVertically(tween(200, easing = SmoothDecelEasing)) { it / 3 })
                                        .togetherWith(fadeOut(tween(130)))
                                },
                                label = "turnSubtitle"
                            ) { turn ->
                                Text(
                                    text = "${if (turn == PieceColor.WHITE) "White" else "Black"} to move",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 0.2.sp,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_arrow_left_regular,
                        contentDescription = "Back",
                        onClick = handleLeaveAttempt,
                        tint = c.iconDefault,
                        iconSize = 21.dp,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                },
                actions = {
                    if (uiState.config.mode == GameMode.PASS_AND_PLAY) {
                        val autoBg by animateColorAsState(
                            targetValue = if (uiState.autoFlipPassAndPlay) c.accentBg else c.cardBg,
                            animationSpec = tween(200, easing = SmoothDecelEasing),
                            label = "autoFlipPillBg"
                        )
                        val autoFg by animateColorAsState(
                            targetValue = if (uiState.autoFlipPassAndPlay) c.accentFg else c.textSecondary,
                            animationSpec = tween(200, easing = SmoothDecelEasing),
                            label = "autoFlipPillFg"
                        )
                        val autoBorder by animateColorAsState(
                            targetValue = if (uiState.autoFlipPassAndPlay) c.accentBg else c.border,
                            animationSpec = tween(200, easing = SmoothDecelEasing),
                            label = "autoFlipPillBorder"
                        )
                        Row(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clip(CircleShape)
                                .background(autoBg)
                                .border(1.dp, autoBorder, CircleShape)
                                .clickable { onToggleAutoFlip(!uiState.autoFlipPassAndPlay) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_arrows_down_up_regular,
                                contentDescription = null,
                                tint = autoFg,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Auto",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.sp,
                                color = autoFg
                            )
                        }
                    } else {
                        AnimatedIconButton(
                            resId = R.drawable.ic_ph_arrows_down_up_regular,
                            contentDescription = "Flip board",
                            onClick = onFlipBoard,
                            tint = c.iconDefault,
                            iconSize = 20.dp,
                            clickRotationDelta = 180f
                        )
                    }
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_gear_six_regular,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        tint = c.iconDefault,
                        iconSize = 20.dp,
                        clickRotationDelta = 60f,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.screenBg)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                val barMode = when {
                    uiState.gameState.status.isGameOver -> 0
                    uiState.pendingConfirmMove != null -> 1
                    uiState.config.mode == GameMode.COMPUTER_VS_COMPUTER -> 2
                    else -> 3
                }
                AnimatedContent(
                    targetState = barMode,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = SmoothDecelEasing)) +
                            slideInVertically(tween(220, easing = SmoothDecelEasing)) { it / 5 })
                            .togetherWith(fadeOut(tween(150)))
                    },
                    label = "gameBottomBar"
                ) { mode ->
                    when (mode) {
                        0 -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                val rematchInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        dismissedGameOverKey = null
                                        onRematch()
                                    },
                                    interactionSource = rematchInteraction,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.accentBg,
                                        contentColor = c.accentFg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .pressBounce(rematchInteraction)
                                ) {
                                    PhosphorIcon(
                                        resId = R.drawable.ic_ph_arrows_clockwise_regular,
                                        contentDescription = null,
                                        tint = c.accentFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (uiState.isMultiplayer) "Rematch" else "New Game",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        1 -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onCancelPendingMove,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, c.border),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                ) {
                                    Text("Cancel", fontWeight = FontWeight.Medium)
                                }
                                val confirmInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onConfirmPendingMove,
                                    interactionSource = confirmInteraction,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.accentBg,
                                        contentColor = c.accentFg
                                    ),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(50.dp)
                                        .pressBounce(confirmInteraction)
                                ) {
                                    PhosphorIcon(
                                        resId = R.drawable.ic_ph_check_regular,
                                        contentDescription = null,
                                        tint = c.accentFg,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Confirm Move", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        2 -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                val pauseInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onToggleBotPaused,
                                    interactionSource = pauseInteraction,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.accentBg,
                                        contentColor = c.accentFg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .pressBounce(pauseInteraction)
                                ) {
                                    PhosphorIcon(
                                        resId = if (uiState.isBotMatchPaused) R.drawable.ic_ph_play_fill else R.drawable.ic_ph_pause_fill,
                                        contentDescription = null,
                                        tint = c.accentFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (uiState.isBotMatchPaused) "Resume Match" else "Pause Match",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .clip(CircleShape)
                                    .background(c.cardBg)
                                    .border(1.dp, c.border, CircleShape)
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val hintColor = Color(0xFFF59E0B)
                                val drawColor = Color(0xFF3B82F6)
                                val resignColor = c.danger
                                FlatToolbarAction(
                                    iconRes = R.drawable.ic_ph_arrow_u_up_left_regular,
                                    label = "Undo",
                                    enabled = uiState.gameState.history.isNotEmpty() && !uiState.isAiThinking,
                                    clickTiltDegrees = -22f,
                                    onClick = onRequestUndo,
                                    modifier = Modifier.weight(1f)
                                )
                                FlatToolbarAction(
                                    iconRes = if (uiState.hintMove != null) R.drawable.ic_ph_lightbulb_fill else R.drawable.ic_ph_lightbulb_regular,
                                    label = "Hint",
                                    enabled = uiState.canLocalUserMove && !uiState.isComputingHint,
                                    loading = uiState.isComputingHint,
                                    iconTint = hintColor,
                                    labelColor = hintColor.copy(alpha = 0.90f),
                                    clickTiltDegrees = 14f,
                                    onClick = onRequestHint,
                                    modifier = Modifier.weight(1f)
                                )
                                FlatToolbarAction(
                                    iconRes = R.drawable.ic_ph_handshake_regular,
                                    label = "Draw",
                                    enabled = true,
                                    iconTint = drawColor,
                                    labelColor = drawColor.copy(alpha = 0.90f),
                                    clickTiltDegrees = -10f,
                                    onClick = onOfferDraw,
                                    modifier = Modifier.weight(1f)
                                )
                                FlatToolbarAction(
                                    iconRes = R.drawable.ic_ph_flag_regular,
                                    label = "Resign",
                                    enabled = true,
                                    iconTint = resignColor,
                                    labelColor = resignColor.copy(alpha = 0.90f),
                                    clickTiltDegrees = 12f,
                                    onClick = { showResignConfirm = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = uiState.infoBanner != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180))
            ) {
                uiState.infoBanner?.let { banner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.cardSelectedBg)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textPrimary
                        )
                    }
                }
            }

            val activePly = reviewPlyIndex ?: uiState.gameState.history.lastIndex
            val activeRating = uiState.moveRatings[activePly]

            // Interactive Move History Timeline Bar
            if (uiState.showMoveHistory) {
                MoveHistoryBar(
                    history = uiState.gameState.history,
                    moveRatings = uiState.moveRatings,
                    activePlyIndex = activePly,
                    isReviewing = reviewedBoard != null,
                    turnColor = uiState.gameState.turn,
                    listState = moveListState,
                    onSelectPly = { idx ->
                        reviewPlyIndex = if (idx == uiState.gameState.history.lastIndex) null else idx
                    },
                    onJumpLive = { reviewPlyIndex = null },
                    onOpenLegend = { showRatingLegend = true }
                )
            }

            val topThinking = !uiState.gameState.status.isGameOver && uiState.isAiThinking && uiState.gameState.turn == topColor
            val bottomThinking = !uiState.gameState.status.isGameOver && uiState.isAiThinking && uiState.gameState.turn == bottomColor
            val topIsLocalUser = uiState.localUserColor == topColor
            val topIsComputer = uiState.config.mode == GameMode.COMPUTER_VS_COMPUTER ||
                (uiState.config.mode == GameMode.VS_AI && !topIsLocalUser)
            val bottomIsLocalUser = uiState.localUserColor == bottomColor
            val bottomIsComputer = uiState.config.mode == GameMode.COMPUTER_VS_COMPUTER ||
                (uiState.config.mode == GameMode.VS_AI && !bottomIsLocalUser)

            // Fixed-height row above top player: holds Thinking dots OR brief 3.5s Opening toast with zero board shift
            if (topIsComputer || visibleOpeningToast != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = topThinking,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f, animationSpec = tween(150))
                    ) {
                        ThinkingDotsBadge()
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !topThinking && visibleOpeningToast != null,
                        enter = fadeIn(tween(240)),
                        exit = fadeOut(tween(380))
                    ) {
                        Text(
                            text = visibleOpeningToast ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            PlayerStrip(
                name = if (topColor == PieceColor.WHITE) uiState.whitePlayerName else uiState.blackPlayerName,
                color = topColor,
                pieceStyle = uiState.pieceStyle,
                isActiveTurn = !uiState.gameState.status.isGameOver && uiState.gameState.turn == topColor,
                isThinking = topThinking,
                isPassAndPlay = uiState.config.mode == GameMode.PASS_AND_PLAY,
                profileAvatar = if (topIsLocalUser) uiState.localPlayerAvatar else null,
                isComputer = topIsComputer,
                captured = if (topColor == PieceColor.WHITE) capturedByWhite else capturedByBlack,
                advantage = if (topColor == PieceColor.WHITE) materialDiff else -materialDiff,
                showCaptured = uiState.showCapturedPieces && uiState.gameState.variant != ChessVariant.CRAZYHOUSE,
                checksGiven = if (uiState.gameState.variant == ChessVariant.THREE_CHECK) {
                    uiState.gameState.checksGivenBy(topColor)
                } else null,
                clockStateFlow = clockStateFlow,
                isUnlimited = uiState.config.timeControl.isUnlimited
            )

            if (uiState.gameState.variant == ChessVariant.CRAZYHOUSE) {
                CrazyhousePocketTray(
                    color = topColor,
                    pocket = uiState.gameState.pocketFor(topColor),
                    pieceStyle = uiState.pieceStyle,
                    boardTheme = uiState.boardTheme,
                    canSelect = uiState.canLocalUserMove && reviewedBoard == null && uiState.gameState.turn == topColor,
                    selectedDropPiece = if (uiState.gameState.turn == topColor) uiState.selectedDropPiece else null,
                    onSelectPiece = onSelectPocketPiece
                )
            }

            if (uiState.showEvalBar) {
                LiveEvalBar(
                    evalCentipawns = uiState.evalCentipawns,
                    status = uiState.gameState.status
                )
            }

            val fogVisible = remember(uiState.gameState, uiState.config.mode, uiState.localUserColor) {
                if (uiState.gameState.variant != ChessVariant.FOG_OF_WAR || uiState.gameState.status.isGameOver) {
                    null
                } else {
                    val viewer = uiState.localUserColor ?: uiState.gameState.turn
                    ChessEngine.visibleSquaresFor(uiState.gameState, viewer)
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val boardSide = minOf(maxWidth, maxHeight)
                ChessBoardView(
                    gameState = uiState.gameState,
                    selectedSquare = uiState.selectedSquare,
                    legalMoves = uiState.legalMovesForSelection,
                    hintMove = uiState.hintMove,
                    boardTheme = uiState.boardTheme,
                    pieceStyle = uiState.pieceStyle,
                    flipped = uiState.flipped,
                    showCoordinates = uiState.showCoordinates,
                    showLegalHints = uiState.showLegalHints,
                    showLastMove = uiState.showLastMove,
                    showCheckHighlight = uiState.showCheckHighlight,
                    animatePieces = uiState.animatePieces,
                    animationDurationMs = uiState.animationSpeed.durationMs,
                    moveInputMode = uiState.moveInputMode,
                    pendingConfirmMove = uiState.pendingConfirmMove,
                    queuedPremove = uiState.queuedPremove,
                    premoveSelectedSquare = uiState.premoveSelectedSquare,
                    fogVisibleSquares = fogVisible,
                    activeMoveRating = activeRating,
                    isInteractive = uiState.canLocalUserMove && reviewedBoard == null,
                    allowPremoveTap = uiState.canQueuePremove && reviewedBoard == null,
                    onSquareTap = onSquareTap,
                    onDragMove = onDragMove,
                    overrideBoard = reviewedBoard,
                    overrideLastMove = reviewedLastMove,
                    modifier = Modifier.size(boardSide)
                )
            }

            if (uiState.gameState.variant == ChessVariant.CRAZYHOUSE) {
                CrazyhousePocketTray(
                    color = bottomColor,
                    pocket = uiState.gameState.pocketFor(bottomColor),
                    pieceStyle = uiState.pieceStyle,
                    boardTheme = uiState.boardTheme,
                    canSelect = uiState.canLocalUserMove && reviewedBoard == null && uiState.gameState.turn == bottomColor,
                    selectedDropPiece = if (uiState.gameState.turn == bottomColor) uiState.selectedDropPiece else null,
                    onSelectPiece = onSelectPocketPiece
                )
            }

            PlayerStrip(
                name = if (bottomColor == PieceColor.WHITE) uiState.whitePlayerName else uiState.blackPlayerName,
                color = bottomColor,
                pieceStyle = uiState.pieceStyle,
                isActiveTurn = !uiState.gameState.status.isGameOver && uiState.gameState.turn == bottomColor,
                isThinking = bottomThinking,
                isPassAndPlay = uiState.config.mode == GameMode.PASS_AND_PLAY,
                profileAvatar = if (bottomIsLocalUser) uiState.localPlayerAvatar else null,
                isComputer = bottomIsComputer,
                captured = if (bottomColor == PieceColor.WHITE) capturedByWhite else capturedByBlack,
                advantage = if (bottomColor == PieceColor.WHITE) materialDiff else -materialDiff,
                showCaptured = uiState.showCapturedPieces && uiState.gameState.variant != ChessVariant.CRAZYHOUSE,
                checksGiven = if (uiState.gameState.variant == ChessVariant.THREE_CHECK) {
                    uiState.gameState.checksGivenBy(bottomColor)
                } else null,
                clockStateFlow = clockStateFlow,
                isUnlimited = uiState.config.timeControl.isUnlimited
            )

            if (bottomIsComputer) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = bottomThinking,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f, animationSpec = tween(150))
                    ) {
                        ThinkingDotsBadge()
                    }
                }
            }
        }
    }

    if (uiState.pendingPromotion != null) {
        val promoChoices = if (uiState.gameState.variant == ChessVariant.SUICIDE) {
            PieceType.suicidePromotionChoices
        } else {
            PieceType.promotionChoices
        }
        AlertDialog(
            onDismissRequest = onCancelPromotion,
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Promote Pawn") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    promoChoices.forEach { choice ->
                        val promoBg = if (uiState.gameState.turn == PieceColor.WHITE) {
                            uiState.boardTheme.darkSquare
                        } else {
                            uiState.boardTheme.lightSquare
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = promoBg,
                            modifier = Modifier
                                .size(if (promoChoices.size > 4) 50.dp else 60.dp)
                                .border(1.dp, c.border, RoundedCornerShape(14.dp))
                                .clickable { onConfirmPromotion(choice) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ChessPieceGraphic(
                                    piece = Piece(choice, uiState.gameState.turn),
                                    style = uiState.pieceStyle,
                                    modifier = Modifier.size(if (promoChoices.size > 4) 38.dp else 46.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCancelPromotion, shape = CircleShape) {
                    Text("Cancel", color = c.textPrimary)
                }
            }
        )
    }

    if (showRatingLegend) {
        SmoothBottomSheet(
            title = "Move Ratings",
            onDismiss = { showRatingLegend = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MoveRating.entries.forEach { rating ->
                    val badgeColor = Color(rating.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.screenBg)
                            .border(1.dp, c.border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(badgeColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = rating.symbol,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rating.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                text = rating.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLeaveGameDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveGameDialog = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Leave Game?") },
            text = { Text("Do you want to quit the current match or keep playing?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = {
                        showLeaveGameDialog = false
                        onBack()
                    }
                ) {
                    Text("Quit", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveGameDialog = false }, shape = CircleShape) {
                    Text("Keep Playing", color = c.textSecondary)
                }
            }
        )
    }

    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Resign?") },
            text = { Text("End the current game and concede to your opponent?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = {
                        showResignConfirm = false
                        onResign()
                    }
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_flag_fill,
                        contentDescription = null,
                        tint = c.accentFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Resign")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }, shape = CircleShape) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    if (uiState.incomingDrawOffer) {
        AlertDialog(
            onDismissRequest = { onRespondDraw(false) },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Draw Offered") },
            text = { Text("Your opponent offered a draw.") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = { onRespondDraw(true) }
                ) { Text("Accept") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { onRespondDraw(false) }) {
                    Text("Decline", color = c.textSecondary)
                }
            }
        )
    }

    if (uiState.incomingUndoRequest) {
        AlertDialog(
            onDismissRequest = { onRespondUndo(false) },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Undo Requested") },
            text = { Text("Allow your opponent to take back the last move?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = { onRespondUndo(true) }
                ) { Text("Allow") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { onRespondUndo(false) }) {
                    Text("Decline", color = c.textSecondary)
                }
            }
        )
    }

    if (uiState.incomingRematchRequest) {
        AlertDialog(
            onDismissRequest = { onRespondRematch(false) },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Rematch?") },
            text = { Text("Play again with colors swapped?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = { onRespondRematch(true) }
                ) { Text("Accept") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { onRespondRematch(false) }) {
                    Text("Decline", color = c.textSecondary)
                }
            }
        )
    }

    if (uiState.gameState.status.isGameOver && dismissedGameOverKey != gameOverHash) {
        // Rendered by GameOverCelebrationOverlay below
    }

    GameOverCelebrationOverlay(
        visible = showGameOverOverlay,
        uiState = uiState,
        onNewGame = {
            dismissedGameOverKey = gameOverHash
            onRematch()
        },
        onReview = { dismissedGameOverKey = gameOverHash },
        onQuit = {
            dismissedGameOverKey = gameOverHash
            onBack()
        }
    )
    }
}

private data class ConfettiParticle(
    val xFraction: Float,
    val startOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val driftAmplitude: Float,
    val driftFreq: Float,
    val spinSpeed: Float,
    val colorIndex: Int,
    val isDiamond: Boolean
)

@Composable
private fun GameOverCelebrationOverlay(
    visible: Boolean,
    uiState: ChessUiState,
    onNewGame: () -> Unit,
    onReview: () -> Unit,
    onQuit: () -> Unit
) {
    val c = ChessTheme.colors
    val status = uiState.gameState.status

    val winnerColor: PieceColor? = when (status) {
        is GameStatus.Checkmate -> status.winner
        is GameStatus.VariantWin -> status.winner
        is GameStatus.Resigned -> status.winner
        is GameStatus.Timeout -> status.winner
        else -> null
    }
    val isDraw = winnerColor == null
    val isLocalLoss = when {
        winnerColor == null -> false
        uiState.isMultiplayer -> uiState.localMultiplayerColor != null && winnerColor != uiState.localMultiplayerColor
        uiState.config.mode == GameMode.VS_AI -> winnerColor != uiState.config.playerColor
        else -> false
    }
    val showCelebration = !isDraw && !isLocalLoss

    val badgeLabel = when {
        isDraw -> "DRAW"
        isLocalLoss -> "DEFEAT"
        status is GameStatus.Checkmate -> "CHECKMATE"
        status is GameStatus.VariantWin -> uiState.gameState.variant.displayName.uppercase()
        else -> "VICTORY"
    }
    val winnerHeadline = when (winnerColor) {
        PieceColor.WHITE -> "White Wins"
        PieceColor.BLACK -> "Black Wins"
        null -> "Draw"
    }
    val reasonSubtitle = when (status) {
        is GameStatus.Checkmate -> "By Checkmate"
        is GameStatus.VariantWin -> status.reason.substringAfter("— ").ifBlank { status.reason }
        is GameStatus.Resigned -> "By Resignation"
        is GameStatus.Timeout -> "On Time"
        GameStatus.Stalemate -> "Stalemate"
        GameStatus.DrawInsufficientMaterial -> "Insufficient Material"
        GameStatus.DrawThreefoldRepetition -> "Threefold Repetition"
        GameStatus.DrawFiftyMoveRule -> "50-Move Rule"
        GameStatus.DrawAgreement -> "By Agreement"
        GameStatus.DrawTimeoutInsufficientMaterial -> "Timeout × Insufficient Material"
        else -> ""
    }
    val scoreText = when (winnerColor) {
        PieceColor.WHITE -> "1 – 0"
        PieceColor.BLACK -> "0 – 1"
        null -> "½ – ½"
    }
    val fullMoves = ((uiState.gameState.history.size + 1) / 2).coerceAtLeast(1)
    val shortVariant = when (uiState.gameState.variant) {
        ChessVariant.STANDARD -> "Standard"
        ChessVariant.CHESS960 -> "Chess960"
        ChessVariant.CRAZYHOUSE -> "Crazyhouse"
        ChessVariant.SUICIDE -> "Suicide"
        ChessVariant.LOSERS -> "Losers"
        ChessVariant.KING_OF_THE_HILL -> "KOTH"
        ChessVariant.THREE_CHECK -> "3-Check"
        ChessVariant.ATOMIC -> "Atomic"
        ChessVariant.HORDE -> "Horde"
        ChessVariant.FOG_OF_WAR -> "Fog"
    }

    val particles = remember {
        val rng = Random(2026)
        List(38) {
            ConfettiParticle(
                xFraction = rng.nextFloat(),
                startOffset = rng.nextFloat(),
                speed = 0.55f + rng.nextFloat() * 0.65f,
                sizeDp = 5f + rng.nextFloat() * 6f,
                driftAmplitude = 18f + rng.nextFloat() * 34f,
                driftFreq = 1.5f + rng.nextFloat() * 2.5f,
                spinSpeed = (if (rng.nextBoolean()) 1f else -1f) * (120f + rng.nextFloat() * 220f),
                colorIndex = rng.nextInt(5),
                isDiamond = rng.nextBoolean()
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "winCelebration")
    val confettiPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiPhase"
    )
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

    val emblemBounce = remember { Animatable(0.4f) }
    LaunchedEffect(visible) {
        if (visible) {
            emblemBounce.snapTo(0.4f)
            emblemBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            // Celebratory floating confetti particles on victory
            if (showCelebration) {
                val confettiPalette = listOf(
                    Color(0xFFFACC15),
                    Color(0xFFF59E0B),
                    Color(0xFF22C55E),
                    Color(0xFFFAFAFA),
                    Color(0xFFA1A1AA)
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    for (p in particles) {
                        val t = (p.startOffset + confettiPhase * p.speed) % 1f
                        val y = -30f + t * (h + 60f)
                        val x = p.xFraction * w + sin(t * PI * 2.0 * p.driftFreq).toFloat() * p.driftAmplitude
                        val alpha = when {
                            t < 0.08f -> t / 0.08f
                            t > 0.80f -> ((1f - t) / 0.20f).coerceIn(0f, 1f)
                            else -> 0.88f
                        }
                        val col = confettiPalette[p.colorIndex].copy(alpha = alpha)
                        val px = p.sizeDp.dp.toPx()
                        val angle = t * p.spinSpeed
                        rotate(degrees = angle, pivot = Offset(x, y)) {
                            if (p.isDiamond) {
                                drawRect(
                                    color = col,
                                    topLeft = Offset(x - px / 2f, y - px / 2f),
                                    size = Size(px, px * 0.65f)
                                )
                            } else {
                                drawCircle(
                                    color = col,
                                    radius = px * 0.36f,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                }
            }

            // Custom Animated Bento Victory / Game Over Card
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(200)),
                exit = scaleOut(targetScale = 0.92f, animationSpec = tween(150)) + fadeOut(tween(150))
            ) {
                val cardShape = RoundedCornerShape(28.dp)
                val emblemAccent = when {
                    showCelebration -> Color(0xFFF59E0B)
                    isDraw -> c.textSecondary
                    else -> c.danger
                }
                val emblemIcon = when {
                    showCelebration && uiState.gameState.variant == ChessVariant.KING_OF_THE_HILL ->
                        R.drawable.ic_ph_crown_fill
                    showCelebration -> R.drawable.ic_ph_trophy_fill
                    isDraw -> R.drawable.ic_ph_handshake_regular
                    else -> R.drawable.ic_ph_flag_fill
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clip(cardShape)
                        .background(c.cardBg)
                        .border(1.dp, c.border, cardShape)
                        .padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Animated Halo + Emblem
                    Box(
                        modifier = Modifier.size(86.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showCelebration) {
                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .graphicsLayer {
                                        scaleX = haloScale
                                        scaleY = haloScale
                                    }
                                    .clip(CircleShape)
                                    .background(emblemAccent.copy(alpha = 0.14f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer {
                                    scaleX = emblemBounce.value
                                    scaleY = emblemBounce.value
                                }
                                .clip(CircleShape)
                                .background(
                                    if (showCelebration) emblemAccent.copy(alpha = 0.20f)
                                    else c.cardElevatedBg
                                )
                                .border(
                                    1.5.dp,
                                    if (showCelebration) emblemAccent.copy(alpha = 0.65f) else c.border,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            PhosphorIcon(
                                resId = emblemIcon,
                                contentDescription = null,
                                tint = emblemAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Uppercase Badge
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (showCelebration) c.turnBadgeBg else c.cardElevatedBg)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = if (showCelebration) c.turnBadgeText else c.textSecondary
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = winnerHeadline,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    if (reasonSubtitle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = reasonSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Match Stats Strip (+ Accuracy %)
                    val localColor = uiState.localUserColor
                    val ratedMoves = uiState.moveRatings.entries
                        .filter { (ply, _) ->
                            if (localColor == null) true
                            else (if (ply % 2 == 0) PieceColor.WHITE else PieceColor.BLACK) == localColor
                        }
                        .map { it.value }
                    val accuracyPct = MoveRating.computeAccuracyPercent(ratedMoves)
                    val ratingCounts = ratedMoves.groupingBy { it }.eachCount()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.screenBg)
                            .border(1.dp, c.border, RoundedCornerShape(16.dp))
                            .padding(vertical = 11.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GameOverStatCell(label = "SCORE", value = scoreText, modifier = Modifier.weight(1f))
                        if (accuracyPct != null) {
                            Box(modifier = Modifier.width(1.dp).height(26.dp).background(c.divider))
                            GameOverStatCell(label = "ACCURACY", value = "$accuracyPct%", modifier = Modifier.weight(1f))
                        }
                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(c.divider))
                        GameOverStatCell(label = "MOVES", value = fullMoves.toString(), modifier = Modifier.weight(1f))
                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(c.divider))
                        GameOverStatCell(label = "MODE", value = shortVariant, modifier = Modifier.weight(1f))
                    }

                    if (ratingCounts.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                MoveRating.BRILLIANT,
                                MoveRating.GREAT,
                                MoveRating.BEST,
                                MoveRating.INACCURACY,
                                MoveRating.MISTAKE,
                                MoveRating.BLUNDER
                            ).forEach { r ->
                                val cnt = ratingCounts[r] ?: 0
                                if (cnt > 0) {
                                    val col = Color(r.colorHex)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(col.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "${r.symbol} $cnt",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = col
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Primary CTA: New Game / Rematch
                    Button(
                        onClick = onNewGame,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accentBg,
                            contentColor = c.accentFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_arrows_clockwise_regular,
                            contentDescription = null,
                            tint = c.accentFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isMultiplayer) "Rematch" else "New Game",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Secondary Actions: Review | Quit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReview,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("Review", fontWeight = FontWeight.Medium)
                        }
                        OutlinedButton(
                            onClick = onQuit,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textSecondary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("Quit", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameOverStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = c.textMuted,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = c.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun MoveHistoryBar(
    history: List<com.jeysi.chess.engine.MoveRecord>,
    moveRatings: Map<Int, com.jeysi.chess.engine.MoveRating>,
    activePlyIndex: Int,
    isReviewing: Boolean,
    turnColor: PieceColor,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSelectPly: (Int) -> Unit,
    onJumpLive: () -> Unit,
    onOpenLegend: () -> Unit
) {
    val c = ChessTheme.colors
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(history.isEmpty()) {
        if (history.isEmpty()) expanded = false
    }
    val expandChevronRotation by animateFloatAsState(
        targetValue = if (expanded) 270f else 90f,
        animationSpec = tween(200),
        label = "historyExpandChevron"
    )
    val containerShape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(containerShape)
            .background(c.cardBg)
            .border(1.dp, c.border, containerShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = if (turnColor == PieceColor.WHITE) "White to move" else "Black to move",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
                return@Column
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                val slotMinWidth = ((maxWidth - 8.dp) / 3f).coerceAtLeast(82.dp)
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(history) { idx, rec ->
                        val isWhiteMove = idx % 2 == 0
                        val moveNum = idx / 2 + 1
                        val isSelected = idx == activePlyIndex
                        val isCheck = rec.san.endsWith("+") || rec.san.endsWith("#")
                        val rating = moveRatings[idx]

                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) c.accentBg else Color.Transparent,
                            animationSpec = tween(160),
                            label = "moveChipBg"
                        )
                        val chipFg by animateColorAsState(
                            targetValue = when {
                                isSelected -> c.accentFg
                                isCheck -> c.danger
                                else -> c.textPrimary
                            },
                            animationSpec = tween(160),
                            label = "moveChipFg"
                        )

                        Row(
                            modifier = Modifier
                                .widthIn(min = slotMinWidth)
                                .clip(CircleShape)
                                .background(chipBg)
                                .clickable { onSelectPly(idx) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isWhiteMove) "$moveNum." else "$moveNum..",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isSelected) c.accentFg.copy(alpha = 0.72f) else c.textMuted,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(end = 3.dp)
                            )
                            Text(
                                text = rec.san,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = chipFg,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Visible
                            )
                            if (rating != null) {
                                Text(
                                    text = rating.symbol,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(rating.colorHex),
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isReviewing) {
                Box(
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .clip(CircleShape)
                        .background(c.accentBg)
                        .clickable(onClick = onJumpLive)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Live",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accentFg
                    )
                }
            }

            // Move-Rating Legend info button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenLegend),
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_info_regular,
                    contentDescription = "Move rating legend",
                    tint = c.textMuted,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Expand / Collapse full move history toggle
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { expanded = !expanded },
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_caret_right_regular,
                    contentDescription = if (expanded) "Collapse history" else "Expand history",
                    tint = c.textSecondary,
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer { rotationZ = expandChevronRotation }
                )
            }
        }

        AnimatedVisibility(
            visible = expanded && history.isNotEmpty(),
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 176.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val pairs = history.chunked(2)
                    pairs.forEachIndexed { pairIdx, pair ->
                        val whiteIdx = pairIdx * 2
                        val blackIdx = whiteIdx + 1
                        val whiteRec = pair[0]
                        val blackRec = pair.getOrNull(1)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${pairIdx + 1}.",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = c.textMuted,
                                modifier = Modifier.width(30.dp)
                            )
                            MoveHistoryCell(
                                san = whiteRec.san,
                                rating = moveRatings[whiteIdx],
                                selected = whiteIdx == activePlyIndex,
                                onClick = { onSelectPly(whiteIdx) },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            if (blackRec != null) {
                                MoveHistoryCell(
                                    san = blackRec.san,
                                    rating = moveRatings[blackIdx],
                                    selected = blackIdx == activePlyIndex,
                                    onClick = { onSelectPly(blackIdx) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveHistoryCell(
    san: String,
    rating: com.jeysi.chess.engine.MoveRating?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val isCheck = san.endsWith("+") || san.endsWith("#")
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) c.accentBg else c.cardElevatedBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = san,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = when {
                selected -> c.accentFg
                isCheck -> c.danger
                else -> c.textPrimary
            },
            softWrap = false,
            maxLines = 1,
            overflow = TextOverflow.Visible,
            modifier = Modifier.weight(1f)
        )
        if (rating != null) {
            Text(
                text = rating.symbol,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(rating.colorHex),
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun FlatToolbarAction(
    @DrawableRes iconRes: Int,
    label: String,
    enabled: Boolean,
    loading: Boolean = false,
    iconTint: Color = ChessTheme.colors.textPrimary,
    labelColor: Color = ChessTheme.colors.textSecondary,
    clickTiltDegrees: Float = 0f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "toolbarPress"
    )
    val pressPillBg by animateColorAsState(
        targetValue = if (pressed && enabled) c.cardElevatedBg else Color.Transparent,
        animationSpec = tween(140),
        label = "toolbarPillBg"
    )
    val popScale = remember { Animatable(1f) }
    val iconTilt = remember { Animatable(0f) }

    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.32f)
            .clip(CircleShape)
            .background(pressPillBg)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                scope.launch {
                    popScale.snapTo(0.86f)
                    popScale.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium))
                }
                if (clickTiltDegrees != 0f) {
                    scope.launch {
                        iconTilt.snapTo(clickTiltDegrees)
                        iconTilt.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
                    }
                }
                onClick()
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(19.dp),
                strokeWidth = 2.dp,
                color = iconTint
            )
        } else {
            PhosphorIcon(
                resId = iconRes,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer {
                        val s = pressScale * popScale.value
                        scaleX = s
                        scaleY = s
                        rotationZ = iconTilt.value
                    }
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            color = labelColor,
            maxLines = 1
        )
    }
}

@Composable
private fun LiveEvalBar(
    evalCentipawns: Int,
    status: GameStatus
) {
    val c = ChessTheme.colors
    val targetFraction = when (status) {
        is GameStatus.Checkmate -> if (status.winner == PieceColor.WHITE) 1f else 0f
        is GameStatus.VariantWin -> if (status.winner == PieceColor.WHITE) 1f else 0f
        else -> (1.0 / (1.0 + exp(-evalCentipawns / 420.0))).toFloat().coerceIn(0.05f, 0.95f)
    }
    val whiteFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 440, easing = SmoothDecelEasing),
        label = "evalBarFill"
    )
    val animatedEvalCp by animateFloatAsState(
        targetValue = evalCentipawns.coerceIn(-9900, 9900).toFloat(),
        animationSpec = tween(durationMillis = 440, easing = SmoothDecelEasing),
        label = "evalDigits"
    )
    val label = when {
        status is GameStatus.Checkmate -> if (status.winner == PieceColor.WHITE) "M" else "-M"
        status is GameStatus.VariantWin -> if (status.winner == PieceColor.WHITE) "W" else "B"
        abs(evalCentipawns) >= 9000 -> if (evalCentipawns > 0) "+M" else "-M"
        else -> {
            val pawns = animatedEvalCp / 100.0
            if (pawns > 0.05) String.format(Locale.US, "+%.1f", pawns)
            else if (pawns < -0.05) String.format(Locale.US, "%.1f", pawns)
            else "0.0"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E1E24))
                .border(0.75.dp, c.border, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(whiteFraction)
                    .height(10.dp)
                    .background(Color(0xFFFAFAFA))
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = c.textSecondary,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun CrazyhousePocketTray(
    color: PieceColor,
    pocket: Map<PieceType, Int>,
    pieceStyle: PieceStyle,
    boardTheme: com.jeysi.chess.model.BoardTheme,
    canSelect: Boolean,
    selectedDropPiece: PieceType?,
    onSelectPiece: (PieceType) -> Unit
) {
    val c = ChessTheme.colors
    val slotBg = if (color == PieceColor.WHITE) boardTheme.darkSquare else boardTheme.lightSquare

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.cardBg)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "RESERVE",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = c.textMuted,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(end = 4.dp)
        )
        PieceType.pocketOrder.forEach { pieceType ->
            val count = pocket[pieceType] ?: 0
            val isSelected = canSelect && selectedDropPiece == pieceType && count > 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .alpha(if (count > 0) 1f else 0.28f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (count > 0) slotBg else c.cardElevatedBg)
                    .border(
                        width = if (isSelected) 2.dp else 0.75.dp,
                        color = if (isSelected) c.borderSelected else c.border,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable(enabled = canSelect && count > 0) { onSelectPiece(pieceType) },
                contentAlignment = Alignment.Center
            ) {
                ChessPieceGraphic(
                    piece = Piece(pieceType, color),
                    style = pieceStyle,
                    modifier = Modifier.size(26.dp)
                )
                if (count > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(c.accentBg)
                            .padding(horizontal = 4.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accentFg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerStrip(
    name: String,
    color: PieceColor,
    pieceStyle: PieceStyle,
    isActiveTurn: Boolean,
    isThinking: Boolean = false,
    isPassAndPlay: Boolean = false,
    profileAvatar: ProfileAvatar? = null,
    isComputer: Boolean = false,
    captured: List<PieceType>,
    advantage: Int,
    showCaptured: Boolean,
    checksGiven: Int? = null,
    clockStateFlow: StateFlow<ClockState>,
    isUnlimited: Boolean
) {
    val c = ChessTheme.colors
    val showTurnBadge = isActiveTurn && !isThinking
    val pulseAlpha = if (showTurnBadge) {
        val pulseTransition = rememberInfiniteTransition(label = "turnPulse")
        val animated by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = SmoothDecelEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        animated
    } else {
        1f
    }
    val stripBg by animateColorAsState(
        targetValue = if (isActiveTurn) c.cardBg else Color.Transparent,
        animationSpec = tween(240, easing = SmoothDecelEasing),
        label = "stripBg"
    )
    val stripBorder by animateColorAsState(
        targetValue = when {
            isActiveTurn && isPassAndPlay -> c.borderSelected.copy(alpha = 0.40f)
            isActiveTurn -> c.border
            else -> Color.Transparent
        },
        animationSpec = tween(240, easing = SmoothDecelEasing),
        label = "stripBorder"
    )
    val avatarScale by animateFloatAsState(
        targetValue = if (isActiveTurn) 1.04f else 0.96f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "playerAvatarScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(stripBg)
            .border(if (isActiveTurn && isPassAndPlay) 1.25.dp else 1.dp, stripBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isWhitePlayer = color == PieceColor.WHITE
        if (profileAvatar != null) {
            ProfileAvatarBadge(
                avatar = profileAvatar,
                sizeDp = 30.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = avatarScale
                    scaleY = avatarScale
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .graphicsLayer {
                        scaleX = avatarScale
                        scaleY = avatarScale
                    }
                    .clip(CircleShape)
                    .background(if (isWhitePlayer) c.whitePieceBadgeBg else c.blackPieceBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = when {
                        isComputer -> if (isActiveTurn) R.drawable.ic_ph_robot_fill else R.drawable.ic_ph_robot_regular
                        else -> if (isActiveTurn) R.drawable.ic_ph_user_fill else R.drawable.ic_ph_user_regular
                    },
                    contentDescription = null,
                    tint = if (isWhitePlayer) Color(0xFF111113) else Color(0xFFFAFAFA),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isActiveTurn) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isActiveTurn) c.textPrimary else c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = showTurnBadge,
                    enter = fadeIn(tween(200, easing = SmoothDecelEasing)) + scaleIn(initialScale = 0.88f, animationSpec = tween(200, easing = SmoothDecelEasing)),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.88f, animationSpec = tween(140))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.turnBadgeBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "TURN",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp,
                                color = c.turnBadgeText,
                                modifier = Modifier.alpha(0.65f + 0.35f * pulseAlpha)
                            )
                        }
                    }
                }
                if (checksGiven != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (checksGiven > 0) c.dangerBg else c.cardElevatedBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+$checksGiven/3",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (checksGiven > 0) c.dangerFg else c.textMuted
                        )
                    }
                }
                if (showCaptured && advantage > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "+$advantage",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = c.textSecondary
                    )
                }
            }
            if (showCaptured && captured.isNotEmpty()) {
                val capturedPieceColor = color.opposite()
                val trayBg = if (capturedPieceColor == PieceColor.WHITE) {
                    Color(0xFF3A3A44)
                } else {
                    Color(0xFFE4E4E8)
                }
                Row(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .clip(CircleShape)
                        .background(trayBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy((-3).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    captured.forEach { pieceType ->
                        ChessPieceGraphic(
                            piece = Piece(pieceType, capturedPieceColor),
                            style = pieceStyle,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (!isUnlimited) {
            PlayerClockPill(
                color = color,
                isActiveTurn = isActiveTurn,
                clockStateFlow = clockStateFlow
            )
        }
    }
}

@Composable
private fun ThinkingDotsBadge() {
    val c = ChessTheme.colors
    val transition = rememberInfiniteTransition(label = "thinkingDots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "thinkingPhase"
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(c.turnBadgeBg)
            .padding(horizontal = 8.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "Thinking",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = c.turnBadgeText
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            modifier = Modifier.padding(start = 1.dp)
        ) {
            for (i in 0..2) {
                val dist = abs(((phase - i + 3f) % 3f) - 0.5f)
                val bounce = (1f - (dist * 1.4f)).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .graphicsLayer {
                            translationY = -2.2f * density * bounce
                            alpha = 0.40f + 0.60f * bounce
                        }
                        .clip(CircleShape)
                        .background(c.turnBadgeText)
                )
            }
        }
    }
}

@Composable
private fun PlayerClockPill(
    color: PieceColor,
    isActiveTurn: Boolean,
    clockStateFlow: StateFlow<ClockState>
) {
    val c = ChessTheme.colors
    val clocks by clockStateFlow.collectAsStateWithLifecycle()
    val timeMs = if (color == PieceColor.WHITE) clocks.whiteTimeMs else clocks.blackTimeMs
    val isLowTime = timeMs in 1..30_000L
    val lowPulseAlpha = if (isLowTime && isActiveTurn) {
        val lowPulseTransition = rememberInfiniteTransition(label = "lowClockPulse")
        val animated by lowPulseTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lowPulseAlpha"
        )
        animated
    } else {
        1f
    }
    val clockAlpha by animateFloatAsState(
        targetValue = if (isActiveTurn) 1f else 0.62f,
        animationSpec = tween(220),
        label = "clockAlpha"
    )
    val clockBg by animateColorAsState(
        targetValue = when {
            isLowTime && isActiveTurn -> c.danger
            isActiveTurn -> c.accentBg
            else -> c.cardElevatedBg
        },
        animationSpec = tween(220),
        label = "clockBg"
    )
    val clockFg by animateColorAsState(
        targetValue = when {
            isLowTime && isActiveTurn -> Color.White
            isActiveTurn -> c.accentFg
            else -> c.textSecondary
        },
        animationSpec = tween(220),
        label = "clockFg"
    )
    val outlineModifier = if (isLowTime && isActiveTurn) {
        Modifier.border(1.75.dp, Color.White.copy(alpha = lowPulseAlpha), CircleShape)
    } else if (!isActiveTurn) {
        Modifier.border(0.75.dp, c.border, CircleShape)
    } else {
        Modifier
    }
    Surface(
        color = clockBg,
        shape = CircleShape,
        modifier = Modifier
            .alpha(clockAlpha)
            .then(outlineModifier)
    ) {
        Text(
            text = formatClock(timeMs),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.SemiBold,
            color = clockFg,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp)
        )
    }
}

private fun formatClock(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSeconds = clamped / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (clamped < 20_000L) {
        val tenths = (clamped % 1000L) / 100L
        String.format(Locale.US, "%d:%02d.%d", minutes, seconds, tenths)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
