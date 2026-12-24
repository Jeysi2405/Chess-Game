package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.ChessPuzzles
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.Move
import com.jeysi.chess.engine.MoveRecord
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PuzzleCategory
import com.jeysi.chess.engine.Square
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.ChessBoardView
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.SmoothDecelEasing
import com.jeysi.chess.ui.components.pressBounce
import com.jeysi.chess.ui.theme.ChessTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PuzzleBannerKind { NEUTRAL, CORRECT, WRONG, SOLVED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(
    uiState: ChessUiState,
    onPuzzleSolved: (String) -> Unit,
    onMoveFeedback: (MoveRecord, GameStatus) -> Unit,
    onWrongMoveFeedback: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val scope = rememberCoroutineScope()
    val puzzles = ChessPuzzles.all
    val wrongShakePx = remember { Animatable(0f) }
    val wrongFlashAlpha = remember { Animatable(0f) }
    var replyJob by remember { mutableStateOf<Job?>(null) }

    var puzzleIndex by remember {
        val firstUnsolved = puzzles.indexOfFirst { it.id !in uiState.solvedPuzzleIds }
        mutableIntStateOf(if (firstUnsolved >= 0) firstUnsolved else 0)
    }
    val puzzle = puzzles[puzzleIndex]

    LaunchedEffect(puzzle.id) {
        replyJob?.cancel()
        replyJob = null
    }

    var gameState by remember(puzzle.id) { mutableStateOf(ChessEngine.fromFen(puzzle.fen)) }
    val solverColor = remember(puzzle.id) { ChessEngine.fromFen(puzzle.fen).turn }
    var stepIndex by remember(puzzle.id) { mutableIntStateOf(0) }
    var selectedSquare by remember(puzzle.id) { mutableStateOf<Square?>(null) }
    var legalMoves by remember(puzzle.id) { mutableStateOf<List<Move>>(emptyList()) }
    var hintMove by remember(puzzle.id) { mutableStateOf<Move?>(null) }
    var showHintText by remember(puzzle.id) { mutableStateOf(false) }
    var isOpponentReplying by remember(puzzle.id) { mutableStateOf(false) }
    var bannerKind by remember(puzzle.id) { mutableStateOf(PuzzleBannerKind.NEUTRAL) }
    var bannerText by remember(puzzle.id) {
        mutableStateOf("${if (solverColor == PieceColor.WHITE) "White" else "Black"} to move — Find the best move")
    }
    var showPuzzleListSheet by remember { mutableStateOf(false) }

    fun resetCurrentPuzzle() {
        replyJob?.cancel()
        replyJob = null
        gameState = ChessEngine.fromFen(puzzle.fen)
        stepIndex = 0
        selectedSquare = null
        legalMoves = emptyList()
        hintMove = null
        showHintText = false
        isOpponentReplying = false
        bannerKind = PuzzleBannerKind.NEUTRAL
        bannerText = "${if (solverColor == PieceColor.WHITE) "White" else "Black"} to move — Find the best move"
    }

    fun tryPlayerMove(from: Square, to: Square) {
        if (isOpponentReplying || bannerKind == PuzzleBannerKind.SOLVED) return
        val expectedUci = puzzle.solutionUci.getOrNull(stepIndex) ?: return
        val expectedMove = ChessPuzzles.parseUciMove(gameState, expectedUci)

        val candidates = ChessEngine.legalMovesFrom(gameState, from).filter { it.to == to }
        if (candidates.isEmpty()) return

        val matchedExpected = expectedMove?.takeIf { it.from == from && it.to == to }
        val matchesExpected = matchedExpected != null

        // Also accept any alternative immediate checkmate move (including underpromotions)
        val altMateMove = if (!matchesExpected && (puzzle.category == PuzzleCategory.MATE_IN_1 || puzzle.category == PuzzleCategory.MATE_IN_2)) {
            candidates.firstOrNull { ChessEngine.applyMove(gameState, it).status is GameStatus.Checkmate }
        } else null

        val chosenMove = matchedExpected
            ?: altMateMove
            ?: candidates.firstOrNull { it.promotion == null }
            ?: candidates.first()
        val next = ChessEngine.applyMove(gameState, chosenMove)
        val isMateAccept = (puzzle.category == PuzzleCategory.MATE_IN_1 || puzzle.category == PuzzleCategory.MATE_IN_2) &&
            next.status is GameStatus.Checkmate

        if (matchesExpected || isMateAccept) {
            gameState = next
            selectedSquare = null
            legalMoves = emptyList()
            hintMove = null
            showHintText = false
            next.history.lastOrNull()?.let { onMoveFeedback(it, next.status) }

            val nextStep = stepIndex + 1
            if (isMateAccept || nextStep >= puzzle.solutionUci.size) {
                stepIndex = puzzle.solutionUci.size
                bannerKind = PuzzleBannerKind.SOLVED
                bannerText = "Solved! Great move"
                onPuzzleSolved(puzzle.id)
            } else {
                stepIndex = nextStep
                bannerKind = PuzzleBannerKind.CORRECT
                bannerText = "Good move — keep going"
                isOpponentReplying = true
                val expectedPuzzleId = puzzle.id
                replyJob?.cancel()
                replyJob = scope.launch {
                    delay(440L)
                    if (puzzles[puzzleIndex].id != expectedPuzzleId) return@launch
                    val replyUci = puzzle.solutionUci.getOrNull(nextStep)
                    val replyMove = replyUci?.let { ChessPuzzles.parseUciMove(gameState, it) }
                    if (replyMove != null) {
                        val afterReply = ChessEngine.applyMove(gameState, replyMove)
                        gameState = afterReply
                        stepIndex = nextStep + 1
                        afterReply.history.lastOrNull()?.let { onMoveFeedback(it, afterReply.status) }
                    }
                    isOpponentReplying = false
                }
            }
        } else {
            selectedSquare = null
            legalMoves = emptyList()
            bannerKind = PuzzleBannerKind.WRONG
            bannerText = "Not quite — try another move"
            onWrongMoveFeedback()
            scope.launch {
                wrongFlashAlpha.snapTo(0.28f)
                wrongFlashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 340))
            }
            scope.launch {
                val steps = listOf(-10f, 9f, -6.5f, 4.5f, -2f, 0f)
                for (dx in steps) {
                    wrongShakePx.animateTo(dx, animationSpec = tween(durationMillis = 36))
                }
            }
        }
    }

    BackHandler(onBack = onBack)

    val bannerBg by animateColorAsState(
        targetValue = when (bannerKind) {
            PuzzleBannerKind.SOLVED, PuzzleBannerKind.CORRECT -> c.turnBadgeBg
            PuzzleBannerKind.WRONG -> c.dangerBg
            PuzzleBannerKind.NEUTRAL -> c.cardBg
        },
        animationSpec = tween(200),
        label = "puzzleBannerBg"
    )
    val bannerFg by animateColorAsState(
        targetValue = when (bannerKind) {
            PuzzleBannerKind.SOLVED, PuzzleBannerKind.CORRECT -> c.turnBadgeText
            PuzzleBannerKind.WRONG -> c.dangerFg
            PuzzleBannerKind.NEUTRAL -> c.textPrimary
        },
        animationSpec = tween(200),
        label = "puzzleBannerFg"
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
                    Column {
                        Text(
                            text = "${puzzleIndex + 1}. ${puzzle.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${puzzle.category.label} × ${uiState.solvedPuzzleIds.size}/${puzzles.size} solved",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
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
                },
                actions = {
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
                AnimatedContent(
                    targetState = bannerKind == PuzzleBannerKind.SOLVED,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = SmoothDecelEasing)) +
                            slideInVertically(tween(220, easing = SmoothDecelEasing)) { it / 5 })
                            .togetherWith(fadeOut(tween(150)))
                    },
                    label = "puzzleBottomBar"
                ) { solved ->
                    if (solved) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            val nextInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    puzzleIndex = (puzzleIndex + 1) % puzzles.size
                                },
                                interactionSource = nextInteraction,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.accentBg,
                                    contentColor = c.accentFg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .pressBounce(nextInteraction)
                            ) {
                                Text("Next Puzzle", fontWeight = FontWeight.SemiBold)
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
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PuzzleToolbarButton(
                                iconRes = if (hintMove != null) R.drawable.ic_ph_lightbulb_fill else R.drawable.ic_ph_lightbulb_regular,
                                label = "Hint",
                                onClick = {
                                    val expectedUci = puzzle.solutionUci.getOrNull(stepIndex)
                                    hintMove = expectedUci?.let { ChessPuzzles.parseUciMove(gameState, it) }
                                    showHintText = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                            PuzzleToolbarButton(
                                iconRes = R.drawable.ic_ph_arrows_clockwise_regular,
                                label = "Retry",
                                onClick = { resetCurrentPuzzle() },
                                modifier = Modifier.weight(1f)
                            )
                            PuzzleToolbarButton(
                                iconRes = R.drawable.ic_ph_list_bullets_regular,
                                label = "All",
                                onClick = { showPuzzleListSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            PuzzleToolbarButton(
                                iconRes = R.drawable.ic_ph_caret_right_regular,
                                label = "Skip",
                                onClick = { puzzleIndex = (puzzleIndex + 1) % puzzles.size },
                                modifier = Modifier.weight(1f)
                            )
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
            // Status Banner Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bannerBg)
                    .border(1.dp, c.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = bannerFg
                )
                if (showHintText) {
                    Text(
                        text = puzzle.hintText,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val boardSide = minOf(maxWidth, maxHeight)
                Box(
                    modifier = Modifier
                        .size(boardSide)
                        .graphicsLayer { translationX = wrongShakePx.value }
                ) {
                    ChessBoardView(
                        gameState = gameState,
                        selectedSquare = selectedSquare,
                        legalMoves = legalMoves,
                        hintMove = hintMove,
                        boardTheme = uiState.boardTheme,
                        pieceStyle = uiState.pieceStyle,
                        flipped = solverColor == PieceColor.BLACK,
                        showCoordinates = uiState.showCoordinates,
                        showLegalHints = uiState.showLegalHints,
                        showLastMove = uiState.showLastMove,
                        showCheckHighlight = uiState.showCheckHighlight,
                        animatePieces = uiState.animatePieces,
                        animationDurationMs = uiState.animationSpeed.durationMs,
                        moveInputMode = uiState.moveInputMode,
                        isInteractive = !isOpponentReplying && bannerKind != PuzzleBannerKind.SOLVED,
                        onSquareTap = { sq ->
                            val currentSel = selectedSquare
                            if (currentSel != null) {
                                if (currentSel == sq) {
                                    selectedSquare = null
                                    legalMoves = emptyList()
                                    return@ChessBoardView
                                }
                                if (legalMoves.any { it.to == sq }) {
                                    tryPlayerMove(currentSel, sq)
                                    return@ChessBoardView
                                }
                            }
                            val p = gameState.pieceAt(sq)
                            if (p != null && p.color == gameState.turn) {
                                selectedSquare = sq
                                legalMoves = ChessEngine.legalMovesFrom(gameState, sq)
                            } else {
                                selectedSquare = null
                                legalMoves = emptyList()
                            }
                        },
                        onDragMove = { from, to -> tryPlayerMove(from, to) },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (wrongFlashAlpha.value > 0.01f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(c.danger.copy(alpha = wrongFlashAlpha.value))
                        )
                    }
                }
            }
        }
    }

    if (showPuzzleListSheet) {
        SmoothBottomSheet(
            title = "Puzzles (${uiState.solvedPuzzleIds.size}/${puzzles.size})",
            onDismiss = { showPuzzleListSheet = false }
        ) {
            val containerShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .clip(containerShape)
                    .background(c.screenBg)
                    .border(1.dp, c.border, containerShape)
            ) {
                puzzles.forEachIndexed { idx, item ->
                    val isSolved = item.id in uiState.solvedPuzzleIds
                    val isCurrent = idx == puzzleIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrent) c.cardSelectedBg else c.screenBg)
                            .clickable {
                                puzzleIndex = idx
                                showPuzzleListSheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${idx + 1}. ${item.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                color = c.textPrimary
                            )
                            Text(
                                text = item.category.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        if (isSolved) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_check_regular,
                                contentDescription = "Solved",
                                tint = c.turnDot,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < puzzles.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun PuzzleToolbarButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "puzzleToolPress"
    )
    val pressPillBg by animateColorAsState(
        targetValue = if (pressed) c.cardElevatedBg else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = tween(140),
        label = "puzzlePillBg"
    )
    Column(
        modifier = modifier
            .clip(CircleShape)
            .background(pressPillBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        PhosphorIcon(
            resId = iconRes,
            contentDescription = label,
            tint = c.textPrimary,
            modifier = Modifier
                .size(19.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            color = c.textSecondary,
            maxLines = 1
        )
    }
}
