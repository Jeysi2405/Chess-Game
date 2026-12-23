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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessEngine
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
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: ChessUiState,
    onSquareTap: (Square) -> Unit,
    onDragMove: (Square, Square) -> Unit,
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
    var showResignConfirm by remember { mutableStateOf(false) }
    var dismissedGameOverKey by remember { mutableStateOf<Int?>(null) }
    // Null = live position; non-null = 0-indexed ply currently being reviewed
    var reviewPlyIndex by remember { mutableStateOf<Int?>(null) }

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

    BackHandler(onBack = onBack)

    val topTitle = when {
        uiState.gameState.status is GameStatus.Check -> "Check"
        uiState.gameState.status.isGameOver -> uiState.gameState.status.pgnResult()
        uiState.isAiThinking -> "Thinking…"
        uiState.config.mode == GameMode.VS_AI -> "AI · ${uiState.config.aiDifficulty.displayName}"
        else -> uiState.config.mode.title
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!uiState.gameState.status.isGameOver) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (uiState.gameState.turn == PieceColor.WHITE) Color(0xFFFAFAFA)
                                        else Color(0xFF18181B)
                                    )
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                        Column {
                            Text(
                                text = topTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (uiState.gameState.status is GameStatus.Check) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!uiState.gameState.status.isGameOver) {
                                Text(
                                    text = if (uiState.isAiThinking) {
                                        "AI is thinking…"
                                    } else {
                                        "${if (uiState.gameState.turn == PieceColor.WHITE) "White" else "Black"} to move"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 0.2.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_arrow_left_regular,
                        contentDescription = "Back",
                        onClick = onBack,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconSize = 21.dp,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                },
                actions = {
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_arrows_down_up_regular,
                        contentDescription = "Flip board",
                        onClick = onFlipBoard,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconSize = 20.dp,
                        clickRotationDelta = 180f
                    )
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_gear_six_regular,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Interactive Move History Timeline Bar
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

            Spacer(Modifier.weight(1f))

            PlayerStrip(
                name = if (topColor == PieceColor.WHITE) uiState.whitePlayerName else uiState.blackPlayerName,
                color = topColor,
                pieceStyle = uiState.pieceStyle,
                isActiveTurn = !uiState.gameState.status.isGameOver && uiState.gameState.turn == topColor,
                captured = if (topColor == PieceColor.WHITE) capturedByWhite else capturedByBlack,
                advantage = if (topColor == PieceColor.WHITE) materialDiff else -materialDiff,
                timeMs = if (topColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                isUnlimited = uiState.config.timeControl.isUnlimited
            )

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
                isInteractive = uiState.canLocalUserMove && reviewedBoard == null,
                onSquareTap = onSquareTap,
                onDragMove = onDragMove,
                overrideBoard = reviewedBoard,
                overrideLastMove = reviewedLastMove,
                modifier = Modifier.fillMaxWidth()
            )

            PlayerStrip(
                name = if (bottomColor == PieceColor.WHITE) uiState.whitePlayerName else uiState.blackPlayerName,
                color = bottomColor,
                pieceStyle = uiState.pieceStyle,
                isActiveTurn = !uiState.gameState.status.isGameOver && uiState.gameState.turn == bottomColor,
                captured = if (bottomColor == PieceColor.WHITE) capturedByWhite else capturedByBlack,
                advantage = if (bottomColor == PieceColor.WHITE) materialDiff else -materialDiff,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_arrows_clockwise_regular,
                            contentDescription = null,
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
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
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
        AlertDialog(
            onDismissRequest = onCancelPromotion,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Promote Pawn") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PieceType.promotionChoices.forEach { choice ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(60.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                .clickable { onConfirmPromotion(choice) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ChessPieceGraphic(
                                    piece = Piece(choice, uiState.gameState.turn),
                                    style = uiState.pieceStyle,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCancelPromotion, shape = CircleShape) { Text("Cancel") }
            }
        )
    }

    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Resign?") },
            text = { Text("End the current game and concede to your opponent?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    onClick = {
                        showResignConfirm = false
                        onResign()
                    }
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_flag_fill,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Resign")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }, shape = CircleShape) { Text("Cancel") }
            }
        )
    }

    if (uiState.incomingDrawOffer) {
        AlertDialog(
            onDismissRequest = { onRespondDraw(false) },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Draw Offered") },
            text = { Text("Your opponent offered a draw.") },
            confirmButton = {
                Button(shape = CircleShape, onClick = { onRespondDraw(true) }) { Text("Accept") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { onRespondDraw(false) }) { Text("Decline") }
            }
        )
    }

    if (uiState.incomingUndoRequest) {
        AlertDialog(
            onDismissRequest = { onRespondUndo(false) },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Undo Requested") },
            text = { Text("Allow your opponent to take back the last move?") },
            confirmButton = {
                Button(shape = CircleShape, onClick = { onRespondUndo(true) }) { Text("Allow") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { onRespondUndo(false) }) { Text("Decline") }
            }
        )
    }

    if (uiState.incomingRematchRequest) {
        AlertDialog(
            onDismissRequest = { onRespondRematch(false) },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rematch?") },
            text = { Text("Play again with colors swapped?") },
            confirmButton = {
                Button(shape = CircleShape, onClick = { onRespondRematch(true) }) { Text("Accept") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { onRespondRematch(false) }) { Text("Decline") }
            }
        )
    }

    val gameOverHash = uiState.gameState.history.size * 31 + uiState.gameState.status.hashCode()
    if (uiState.gameState.status.isGameOver && dismissedGameOverKey != gameOverHash) {
        AlertDialog(
            onDismissRequest = { dismissedGameOverKey = gameOverHash },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(uiState.gameState.status.pgnResult()) },
            text = { Text(uiState.gameState.status.headline()) },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    onClick = {
                        dismissedGameOverKey = gameOverHash
                        onRematch()
                    }
                ) { Text(if (uiState.isMultiplayer) "Rematch" else "Play Again") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { dismissedGameOverKey = gameOverHash }) { Text("Review") }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        // Step backward arrow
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
                tint = MaterialTheme.colorScheme.onSurface,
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
                    targetValue = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> Color.Transparent
                    },
                    animationSpec = tween(160),
                    label = "moveChipBg"
                )
                val chipFg by animateColorAsState(
                    targetValue = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isCheck -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = tween(160),
                    label = "moveChipFg"
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isWhiteMove) {
                        Text(
                            text = "$moveNum.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onJumpLive)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Live",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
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
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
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
                strokeWidth = 2.dp
            )
        } else {
            PhosphorIcon(
                resId = iconRes,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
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
    timeMs: Long,
    isUnlimited: Boolean
) {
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
        targetValue = if (isActiveTurn) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = tween(220),
        label = "stripBg"
    )
    val stripBorder by animateColorAsState(
        targetValue = if (isActiveTurn) MaterialTheme.colorScheme.outline else Color.Transparent,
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
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (color == PieceColor.WHITE) Color(0xFFFAFAFA) else Color(0xFF18181B))
                .border(
                    1.5.dp,
                    if (isActiveTurn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            PhosphorIcon(
                resId = if (isActiveTurn) R.drawable.ic_ph_user_fill else R.drawable.ic_ph_user_regular,
                contentDescription = null,
                tint = if (color == PieceColor.WHITE) Color(0xFF09090B) else Color(0xFFFAFAFA),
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
                    color = if (isActiveTurn) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isActiveTurn) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Text(
                            text = "TURN",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (advantage > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "+$advantage",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (captured.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy((-4).dp)
                ) {
                    captured.forEach { pieceType ->
                        ChessPieceGraphic(
                            piece = Piece(pieceType, color.opposite()),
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
                    isLowTime && isActiveTurn -> MaterialTheme.colorScheme.error
                    isActiveTurn -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = tween(220),
                label = "clockBg"
            )
            val clockFg by animateColorAsState(
                targetValue = when {
                    isLowTime && isActiveTurn -> MaterialTheme.colorScheme.onError
                    isActiveTurn -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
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
