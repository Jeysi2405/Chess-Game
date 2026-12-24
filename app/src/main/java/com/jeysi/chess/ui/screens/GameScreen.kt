package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.engine.Square
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.ChessBoardView
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.theme.ChessTheme
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: ChessUiState,
    onSquareTap: (Square) -> Unit,
    onDragMove: (Square, Square) -> Unit,
    onSelectPocketPiece: (PieceType) -> Unit,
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
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val view = LocalView.current
    var showResignConfirm by remember { mutableStateOf(false) }
    var showLeaveGameDialog by remember { mutableStateOf(false) }
    var dismissedGameOverKey by remember { mutableStateOf<Int?>(null) }
    var reviewPlyIndex by remember { mutableStateOf<Int?>(null) }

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
        uiState.isAiThinking -> "Thinking…"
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!uiState.gameState.status.isGameOver) {
                            if (uiState.isAiThinking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 2.dp,
                                    color = c.accentBg
                                )
                            } else {
                                val isWhiteTurn = uiState.gameState.turn == PieceColor.WHITE
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(if (isWhiteTurn) c.whitePieceBadgeBg else c.blackPieceBadgeBg)
                                        .border(
                                            1.dp,
                                            if (isWhiteTurn) c.whitePieceBadgeBorder else c.blackPieceBadgeBorder,
                                            CircleShape
                                        )
                                )
                            }
                        }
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
                                Text(
                                    text = if (uiState.isAiThinking) {
                                        "Computer is thinking…"
                                    } else {
                                        "${if (uiState.gameState.turn == PieceColor.WHITE) "White" else "Black"} to move"
                                    },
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
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_arrows_down_up_regular,
                        contentDescription = "Flip board",
                        onClick = onFlipBoard,
                        tint = c.iconDefault,
                        iconSize = 20.dp,
                        clickRotationDelta = 180f
                    )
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
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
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

            // Interactive Move History Timeline Bar
            if (uiState.showMoveHistory) {
                MoveHistoryBar(
                    history = uiState.gameState.history,
                    activePlyIndex = reviewPlyIndex ?: uiState.gameState.history.lastIndex,
                    isReviewing = reviewedBoard != null,
                    turnColor = uiState.gameState.turn,
                    listState = moveListState,
                    onSelectPly = { idx ->
                        reviewPlyIndex = if (idx == uiState.gameState.history.lastIndex) null else idx
                    },
                    onStepPrev = {
                        val hist = uiState.gameState.history
                        if (hist.isNotEmpty()) {
                            val cur = reviewPlyIndex ?: hist.lastIndex
                            reviewPlyIndex = (cur - 1).coerceAtLeast(0)
                        }
                    },
                    onStepNext = {
                        val hist = uiState.gameState.history
                        val cur = reviewPlyIndex ?: return@MoveHistoryBar
                        reviewPlyIndex = if (cur + 1 >= hist.lastIndex) null else cur + 1
                    },
                    onJumpLive = { reviewPlyIndex = null }
                )
            }

            Spacer(Modifier.weight(1f))

            PlayerStrip(
                name = if (topColor == PieceColor.WHITE) uiState.whitePlayerName else uiState.blackPlayerName,
                color = topColor,
                pieceStyle = uiState.pieceStyle,
                isActiveTurn = !uiState.gameState.status.isGameOver && uiState.gameState.turn == topColor,
                captured = if (topColor == PieceColor.WHITE) capturedByWhite else capturedByBlack,
                advantage = if (topColor == PieceColor.WHITE) materialDiff else -materialDiff,
                showCaptured = uiState.showCapturedPieces && uiState.gameState.variant != ChessVariant.CRAZYHOUSE,
                checksGiven = if (uiState.gameState.variant == ChessVariant.THREE_CHECK) {
                    uiState.gameState.checksGivenBy(topColor)
                } else null,
                timeMs = if (topColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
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
                animatePieces = uiState.animatePieces,
                isInteractive = uiState.canLocalUserMove && reviewedBoard == null,
                onSquareTap = onSquareTap,
                onDragMove = onDragMove,
                overrideBoard = reviewedBoard,
                overrideLastMove = reviewedLastMove,
                modifier = Modifier.fillMaxWidth()
            )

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
                captured = if (bottomColor == PieceColor.WHITE) capturedByWhite else capturedByBlack,
                advantage = if (bottomColor == PieceColor.WHITE) materialDiff else -materialDiff,
                showCaptured = uiState.showCapturedPieces && uiState.gameState.variant != ChessVariant.CRAZYHOUSE,
                checksGiven = if (uiState.gameState.variant == ChessVariant.THREE_CHECK) {
                    uiState.gameState.checksGivenBy(bottomColor)
                } else null,
                timeMs = if (bottomColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                isUnlimited = uiState.config.timeControl.isUnlimited
            )

            Spacer(Modifier.weight(1f))

            if (uiState.gameState.status.isGameOver) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            dismissedGameOverKey = null
                            onRematch()
                        },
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
                        Text(if (uiState.isMultiplayer) "Rematch" else "New Game")
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(CircleShape)
                        .background(c.cardBg)
                        .border(1.dp, c.border, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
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
                        clickTiltDegrees = 14f,
                        onClick = onRequestHint,
                        modifier = Modifier.weight(1f)
                    )
                    FlatToolbarAction(
                        iconRes = R.drawable.ic_ph_handshake_regular,
                        label = "Draw",
                        enabled = true,
                        clickTiltDegrees = -10f,
                        onClick = onOfferDraw,
                        modifier = Modifier.weight(1f)
                    )
                    FlatToolbarAction(
                        iconRes = R.drawable.ic_ph_flag_regular,
                        label = "Resign",
                        enabled = true,
                        clickTiltDegrees = 12f,
                        onClick = { showResignConfirm = true },
                        modifier = Modifier.weight(1f)
                    )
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

    val gameOverHash = uiState.gameState.history.size * 31 + uiState.gameState.status.hashCode()
    if (uiState.gameState.status.isGameOver && dismissedGameOverKey != gameOverHash) {
        AlertDialog(
            onDismissRequest = { dismissedGameOverKey = gameOverHash },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text(uiState.gameState.status.pgnResult()) },
            text = { Text(uiState.gameState.status.headline()) },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = {
                        dismissedGameOverKey = gameOverHash
                        onRematch()
                    }
                ) { Text(if (uiState.isMultiplayer) "Rematch" else "Play Again") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { dismissedGameOverKey = gameOverHash }) {
                    Text("Review", color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun MoveHistoryBar(
    history: List<com.jeysi.chess.engine.MoveRecord>,
    activePlyIndex: Int,
    isReviewing: Boolean,
    turnColor: PieceColor,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSelectPly: (Int) -> Unit,
    onStepPrev: () -> Unit,
    onStepNext: () -> Unit,
    onJumpLive: () -> Unit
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

            val canStepPrev = activePlyIndex > 0
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .alpha(if (canStepPrev) 1f else 0.28f)
                    .clip(CircleShape)
                    .clickable(enabled = canStepPrev, onClick = onStepPrev),
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_caret_right_regular,
                    contentDescription = "Previous move",
                    tint = c.textPrimary,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer { rotationZ = 180f }
                )
            }

            LazyRow(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(history) { idx, rec ->
                    val isWhiteMove = idx % 2 == 0
                    val moveNum = idx / 2 + 1
                    val isSelected = idx == activePlyIndex
                    val isCheck = rec.san.endsWith("+") || rec.san.endsWith("#")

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

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isWhiteMove) {
                            Text(
                                text = "$moveNum.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textMuted,
                                modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(chipBg)
                                .clickable { onSelectPly(idx) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = rec.san,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = chipFg
                            )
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
            } else {
                val canStepNext = activePlyIndex < history.lastIndex
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .alpha(if (canStepNext) 1f else 0.28f)
                        .clip(CircleShape)
                        .clickable(enabled = canStepNext, onClick = onStepNext),
                    contentAlignment = Alignment.Center
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_caret_right_regular,
                        contentDescription = "Next move",
                        tint = c.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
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
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textMuted,
                                modifier = Modifier.width(30.dp)
                            )
                            MoveHistoryCell(
                                san = whiteRec.san,
                                selected = whiteIdx == activePlyIndex,
                                onClick = { onSelectPly(whiteIdx) },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            if (blackRec != null) {
                                MoveHistoryCell(
                                    san = blackRec.san,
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
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val isCheck = san.endsWith("+") || san.endsWith("#")
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) c.accentBg else c.cardElevatedBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = san,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = when {
                selected -> c.accentFg
                isCheck -> c.danger
                else -> c.textPrimary
            }
        )
    }
}

@Composable
private fun FlatToolbarAction(
    @DrawableRes iconRes: Int,
    label: String,
    enabled: Boolean,
    loading: Boolean = false,
    clickTiltDegrees: Float = 0f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "toolbarPress"
    )
    val popScale = remember { Animatable(1f) }
    val iconTilt = remember { Animatable(0f) }

    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.32f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                scope.launch {
                    popScale.snapTo(0.84f)
                    popScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                }
                if (clickTiltDegrees != 0f) {
                    scope.launch {
                        iconTilt.snapTo(clickTiltDegrees)
                        iconTilt.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
                    }
                }
                onClick()
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = c.accentBg
            )
        } else {
            PhosphorIcon(
                resId = iconRes,
                contentDescription = label,
                tint = c.textPrimary,
                modifier = Modifier
                    .size(20.dp)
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
            letterSpacing = 0.sp,
            color = c.textSecondary,
            maxLines = 1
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
    captured: List<PieceType>,
    advantage: Int,
    showCaptured: Boolean,
    checksGiven: Int? = null,
    timeMs: Long,
    isUnlimited: Boolean
) {
    val c = ChessTheme.colors
    val isLowTime = !isUnlimited && timeMs in 1..30_000L
    val pulseTransition = rememberInfiniteTransition(label = "turnPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val stripBg by animateColorAsState(
        targetValue = if (isActiveTurn) c.cardBg else Color.Transparent,
        animationSpec = tween(220),
        label = "stripBg"
    )
    val stripBorder by animateColorAsState(
        targetValue = if (isActiveTurn) c.border else Color.Transparent,
        animationSpec = tween(220),
        label = "stripBorder"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(stripBg)
            .border(1.dp, stripBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isWhitePlayer = color == PieceColor.WHITE
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isWhitePlayer) c.whitePieceBadgeBg else c.blackPieceBadgeBg)
                .border(
                    1.5.dp,
                    when {
                        isActiveTurn -> c.borderSelected
                        isWhitePlayer -> c.whitePieceBadgeBorder
                        else -> c.blackPieceBadgeBorder
                    },
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            PhosphorIcon(
                resId = if (isActiveTurn) R.drawable.ic_ph_user_fill else R.drawable.ic_ph_user_regular,
                contentDescription = null,
                tint = if (isWhitePlayer) Color(0xFF111113) else Color(0xFFFAFAFA),
                modifier = Modifier.size(16.dp)
            )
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
                if (isActiveTurn) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.turnBadgeBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(c.turnDot)
                        )
                        Text(
                            text = "TURN",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp,
                            color = c.turnBadgeText
                        )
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
                            style = MaterialTheme.typography.labelSmall,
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
                        style = MaterialTheme.typography.labelMedium,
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
            Surface(
                color = clockBg,
                shape = CircleShape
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
