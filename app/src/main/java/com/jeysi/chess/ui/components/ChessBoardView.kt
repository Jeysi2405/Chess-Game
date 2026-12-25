package com.jeysi.chess.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.GameState
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.Move
import com.jeysi.chess.engine.MoveRating
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.Square
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.MoveInputMode
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.ui.theme.ChessTheme
import com.jeysi.chess.ui.theme.GoogleSansFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ChessBoardView(
    gameState: GameState,
    selectedSquare: Square?,
    legalMoves: List<Move>,
    hintMove: Move?,
    boardTheme: BoardTheme,
    pieceStyle: PieceStyle,
    flipped: Boolean,
    showCoordinates: Boolean,
    showLegalHints: Boolean,
    showLastMove: Boolean = true,
    showCheckHighlight: Boolean = true,
    animatePieces: Boolean = true,
    animationDurationMs: Int = 270,
    moveInputMode: MoveInputMode = MoveInputMode.BOTH,
    pendingConfirmMove: Pair<Square, Square>? = null,
    queuedPremove: Pair<Square, Square>? = null,
    premoveSelectedSquare: Square? = null,
    fogVisibleSquares: Set<Int>? = null,
    activeMoveRating: MoveRating? = null,
    isInteractive: Boolean,
    allowPremoveTap: Boolean = false,
    onSquareTap: (Square) -> Unit,
    onDragMove: (from: Square, to: Square) -> Unit,
    modifier: Modifier = Modifier,
    overrideBoard: List<Piece?>? = null,
    overrideLastMove: Move? = null
) {
    val activeBoard = overrideBoard ?: gameState.board
    val activeLastMove = if (overrideBoard != null) overrideLastMove else (overrideLastMove ?: gameState.lastMove)
    val isReviewingHistory = overrideBoard != null

    val pieceBitmaps = rememberPieceBitmaps(pieceStyle)
    val legalTargets = remember(legalMoves, isReviewingHistory) {
        if (isReviewingHistory) emptySet() else legalMoves.map { it.to }.toSet()
    }
    val checkedKingSquare = remember(gameState, isReviewingHistory) {
        if (isReviewingHistory) null
        else when (val st = gameState.status) {
            is GameStatus.Check -> ChessEngine.findKing(gameState.board, st.checkedColor)
            is GameStatus.Checkmate -> ChessEngine.findKing(gameState.board, st.winner.opposite())
            else -> null
        }
    }

    var draggingFrom by remember { mutableStateOf<Square?>(null) }
    var draggingPiece by remember { mutableStateOf<Piece?>(null) }
    var dragPointer by remember { mutableStateOf(Offset.Zero) }
    var skipNextMoveAnimation by remember { mutableStateOf(false) }

    var lastSeenHistorySize by remember { mutableIntStateOf(gameState.history.size) }
    var animatingMove by remember { mutableStateOf<Move?>(null) }
    var animatingCaptured by remember { mutableStateOf<Pair<Square, Piece>?>(null) }
    var impactSquare by remember { mutableStateOf<Square?>(null) }
    var impactIsAtomic by remember { mutableStateOf(false) }
    var lastFlipped by remember { mutableStateOf(flipped) }
    val moveProgress = remember { Animatable(1f) }
    val impactProgress = remember { Animatable(1f) }
    val badgePopScale = remember { Animatable(1f) }
    val legalDotsScale = remember { Animatable(0f) }
    val kingShakePx = remember { Animatable(0f) }
    val flipDip = remember { Animatable(0f) }
    val hintArrowProgress = remember { Animatable(0f) }

    // #5 King Check micro-shake when checked
    LaunchedEffect(checkedKingSquare, gameState.history.size, animatePieces, isReviewingHistory) {
        if (checkedKingSquare != null && !isReviewingHistory && animatePieces) {
            val steps = listOf(-6.5f, 5.5f, -4f, 2.5f, -1.2f, 0f)
            for (target in steps) {
                kingShakePx.animateTo(target, animationSpec = tween(durationMillis = 34))
            }
        } else {
            kingShakePx.snapTo(0f)
        }
    }

    // #6 Smooth Board Flip 3D dip transition
    LaunchedEffect(flipped, animatePieces) {
        if (flipped != lastFlipped) {
            lastFlipped = flipped
            if (animatePieces) {
                flipDip.snapTo(1f)
                flipDip.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
                )
            } else {
                flipDip.snapTo(0f)
            }
        }
    }

    // #7 Hint Arrow smooth draw-in
    LaunchedEffect(hintMove, animatePieces, isReviewingHistory) {
        if (hintMove != null && !isReviewingHistory) {
            if (animatePieces) {
                hintArrowProgress.snapTo(0f)
                hintArrowProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 260,
                        easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
                    )
                )
            } else {
                hintArrowProgress.snapTo(1f)
            }
        } else {
            hintArrowProgress.snapTo(0f)
        }
    }

    LaunchedEffect(selectedSquare, legalTargets, animatePieces) {
        if (selectedSquare != null && legalTargets.isNotEmpty()) {
            if (animatePieces) {
                legalDotsScale.snapTo(0.25f)
                legalDotsScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
                )
            } else {
                legalDotsScale.snapTo(1f)
            }
        } else {
            legalDotsScale.snapTo(0f)
        }
    }

    LaunchedEffect(gameState.history.size, gameState.lastMove, isReviewingHistory, animatePieces) {
        val currentSize = gameState.history.size
        val latestRecord = gameState.history.lastOrNull()
        val latest = latestRecord?.move
        if (!isReviewingHistory && currentSize > lastSeenHistorySize && latest != null) {
            lastSeenHistorySize = currentSize
            if (skipNextMoveAnimation || !animatePieces) {
                skipNextMoveAnimation = false
                animatingMove = null
                animatingCaptured = null
                moveProgress.snapTo(1f)
            } else {
                animatingMove = latest
                animatingCaptured = latestRecord.captured?.let { cap ->
                    val capSq = if (latest.isEnPassant) {
                        Square(latest.from.rank, latest.to.file)
                    } else {
                        latest.to
                    }
                    capSq to cap
                }
                moveProgress.snapTo(0f)
                moveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = animationDurationMs,
                        easing = CubicBezierEasing(0.18f, 0.92f, 0.25f, 1.0f)
                    )
                )
                animatingMove = null
                animatingCaptured = null
            }
            if (animatePieces && latestRecord.captured != null) {
                impactSquare = latest.to
                impactIsAtomic = gameState.variant == ChessVariant.ATOMIC
                impactProgress.snapTo(0f)
                impactProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = if (impactIsAtomic) 380 else 260,
                        easing = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)
                    )
                )
                impactSquare = null
            }
        } else {
            lastSeenHistorySize = currentSize
            animatingMove = null
            animatingCaptured = null
            impactSquare = null
            moveProgress.snapTo(1f)
            impactProgress.snapTo(1f)
        }
    }

    val badgeReady = activeLastMove != null &&
        activeMoveRating != null &&
        (animatingMove == null || moveProgress.value >= 0.95f)
    LaunchedEffect(activeLastMove, activeMoveRating, badgeReady, animatePieces) {
        if (badgeReady) {
            if (animatePieces) {
                badgePopScale.snapTo(0.35f)
                badgePopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                )
            } else {
                badgePopScale.snapTo(1f)
            }
        }
    }

    val selectedScale by animateFloatAsState(
        targetValue = if (selectedSquare != null && !isReviewingHistory) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "selectedPieceScale"
    )

    val frameBorderColor = ChessTheme.colors.border

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                val dip = flipDip.value
                scaleX = 1f - 0.03f * dip
                scaleY = 1f - 0.08f * dip
                rotationX = 12f * dip
                cameraDistance = 14f * density
            }
            .shadow(elevation = 4.dp, shape = RectangleShape, clip = false)
            .clip(RectangleShape)
            .border(1.dp, frameBorderColor, RectangleShape)
    ) {
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val boardPx = with(density) { maxWidth.toPx() }
        val boardIntPx = boardPx.roundToInt().coerceAtLeast(64)
        val squarePx = boardPx / 8f
        val squareDp = maxWidth / 8f
        val isKoth = gameState.variant == ChessVariant.KING_OF_THE_HILL

        // Pre-render the static 8x8 board squares (+ 3D square bevel & KOTH zone) once per theme/orientation
        val staticBoardBitmap = remember(boardIntPx, boardTheme, flipped, pieceStyle.is3D, isKoth) {
            val bmp = ImageBitmap(boardIntPx, boardIntPx, ImageBitmapConfig.Argb8888)
            val canvas = ComposeCanvas(bmp)
            val drawScope = CanvasDrawScope()
            drawScope.draw(
                density = density,
                layoutDirection = layoutDirection,
                canvas = canvas,
                size = Size(boardIntPx.toFloat(), boardIntPx.toFloat())
            ) {
                val sq = size.width / 8f
                val bevelColors = listOf(Color(0x0BFFFFFF), Color.Transparent, Color(0x14000000))
                for (row in 0..7) {
                    for (col in 0..7) {
                        val file = if (flipped) 7 - col else col
                        val rank = if (flipped) row else 7 - row
                        val isLight = (rank + file) % 2 != 0
                        val topLeft = Offset(col * sq, row * sq)
                        drawRect(
                            color = if (isLight) boardTheme.lightSquare else boardTheme.darkSquare,
                            topLeft = topLeft,
                            size = Size(sq, sq)
                        )
                        if (isKoth && rank in 3..4 && file in 3..4) {
                            val hillStroke = (sq * 0.04f).coerceAtLeast(1.4f)
                            drawRect(
                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                topLeft = topLeft,
                                size = Size(sq, sq)
                            )
                            drawRect(
                                color = Color(0xFFF59E0B).copy(alpha = 0.35f),
                                topLeft = Offset(topLeft.x + hillStroke / 2f, topLeft.y + hillStroke / 2f),
                                size = Size(sq - hillStroke, sq - hillStroke),
                                style = Stroke(width = hillStroke)
                            )
                        }
                        if (pieceStyle.is3D) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = bevelColors,
                                    startY = topLeft.y,
                                    endY = topLeft.y + sq
                                ),
                                topLeft = topLeft,
                                size = Size(sq, sq)
                            )
                        }
                    }
                }
                // Crisp subtle inner bevel sheen along top & bottom edges of the framed board
                val bevelW = 1.5f
                drawLine(
                    color = Color.White.copy(alpha = 0.20f),
                    start = Offset(0f, bevelW / 2f),
                    end = Offset(size.width, bevelW / 2f),
                    strokeWidth = bevelW
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.24f),
                    start = Offset(0f, size.height - bevelW / 2f),
                    end = Offset(size.width, size.height - bevelW / 2f),
                    strokeWidth = bevelW
                )
            }
            bmp
        }

        val currentGameState by rememberUpdatedState(gameState)
        val currentFlipped by rememberUpdatedState(flipped)
        val currentSquarePx by rememberUpdatedState(squarePx)
        val currentIsInteractive by rememberUpdatedState(isInteractive)
        val currentAllowPremoveTap by rememberUpdatedState(allowPremoveTap)
        val currentIsReviewing by rememberUpdatedState(isReviewingHistory)
        val currentMoveInputMode by rememberUpdatedState(moveInputMode)
        val currentOnSquareTap by rememberUpdatedState(onSquareTap)
        val currentOnDragMove by rememberUpdatedState(onDragMove)

        fun offsetToSquare(pos: Offset): Square? {
            val sqPx = currentSquarePx
            if (sqPx <= 0f) return null
            val col = (pos.x / sqPx).toInt()
            val row = (pos.y / sqPx).toInt()
            if (col !in 0..7 || row !in 0..7) return null
            val file = if (currentFlipped) 7 - col else col
            val rank = if (currentFlipped) row else 7 - row
            return Square(rank, file)
        }

        fun squareToColRow(sq: Square): Pair<Int, Int> {
            val col = if (flipped) 7 - sq.file else sq.file
            val row = if (flipped) sq.rank else 7 - sq.rank
            return col to row
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if ((!currentIsInteractive && !currentAllowPremoveTap) || currentIsReviewing) return@detectTapGestures
                        if (currentIsInteractive && currentMoveInputMode == MoveInputMode.DRAG) return@detectTapGestures
                        offsetToSquare(offset)?.let { currentOnSquareTap(it) }
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            if (!currentIsInteractive || currentIsReviewing) return@detectDragGestures
                            if (currentMoveInputMode == MoveInputMode.TAP) return@detectDragGestures
                            val sq = offsetToSquare(startOffset) ?: return@detectDragGestures
                            val gs = currentGameState
                            val p = gs.pieceAt(sq)
                            if (p != null && p.color == gs.turn) {
                                draggingFrom = sq
                                draggingPiece = p
                                dragPointer = startOffset
                                currentOnSquareTap(sq)
                            }
                        },
                        onDrag = { change, _ ->
                            if (draggingFrom != null) {
                                change.consume()
                                dragPointer = change.position
                            }
                        },
                        onDragEnd = {
                            val from = draggingFrom
                            val to = offsetToSquare(dragPointer)
                            draggingFrom = null
                            draggingPiece = null
                            if (from != null && to != null && from != to) {
                                skipNextMoveAnimation = true
                                currentOnDragMove(from, to)
                            }
                        },
                        onDragCancel = {
                            draggingFrom = null
                            draggingPiece = null
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sqSize = size.width / 8f
                val activeAnim = if (isReviewingHistory) null else animatingMove
                val animT = moveProgress.value

                val castleRookFromTo: Pair<Square, Square>? = when {
                    activeAnim?.isCastleKingside == true ->
                        Square(activeAnim.from.rank, 7) to Square(activeAnim.from.rank, 5)
                    activeAnim?.isCastleQueenside == true ->
                        Square(activeAnim.from.rank, 0) to Square(activeAnim.from.rank, 3)
                    else -> null
                }

                // Pass 1: Blit cached static 8x8 board in one GPU call, then draw dynamic overlays only
                drawImage(
                    image = staticBoardBitmap,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Low
                )

                for (row in 0..7) {
                    for (col in 0..7) {
                        val file = if (flipped) 7 - col else col
                        val rank = if (flipped) row else 7 - row
                        val sq = Square(rank, file)
                        val isFogged = !isReviewingHistory && fogVisibleSquares != null && sq.index !in fogVisibleSquares
                        val isLight = (rank + file) % 2 != 0
                        val isLastMoveFrom = !isFogged && showLastMove && activeLastMove != null && sq == activeLastMove.from
                        val isLastMoveTo = !isFogged && showLastMove && activeLastMove != null && sq == activeLastMove.to
                        val hasPiece = activeBoard[sq.index] != null
                        val isSelected = !isReviewingHistory && isInteractive && hasPiece && sq == selectedSquare
                        val isPremoveSelected = !isReviewingHistory && allowPremoveTap && !isInteractive && hasPiece && sq == premoveSelectedSquare
                        val isPremoveSq = !isReviewingHistory && allowPremoveTap && queuedPremove != null &&
                            (sq == queuedPremove.first || sq == queuedPremove.second)

                        var squareColor = if (isLight) boardTheme.lightSquare else boardTheme.darkSquare
                        val topLeft = Offset(col * sqSize, row * sqSize)

                        if (isLastMoveFrom || isLastMoveTo || isSelected || isPremoveSelected || isPremoveSq) {
                            if (isLastMoveFrom || isLastMoveTo) {
                                squareColor = if (isLight) boardTheme.lastMoveLight else boardTheme.lastMoveDark
                            }
                            if (isSelected) {
                                squareColor = boardTheme.selectedSquare
                            }
                            if (isPremoveSelected) {
                                squareColor = Color(0xFF991B1B).copy(alpha = 0.62f)
                            }
                            if (isPremoveSq) {
                                squareColor = Color(0xFF991B1B)
                            }
                            drawRect(color = squareColor, topLeft = topLeft, size = Size(sqSize, sqSize))
                        }

                        // Crisp unmistakable last-move highlight overlay + subtle inset frame
                        if (isLastMoveFrom || isLastMoveTo) {
                            val strokeW = (sqSize * 0.055f).coerceAtLeast(1.8f)
                            val inset = strokeW / 2f
                            drawRect(
                                color = boardTheme.lastMoveAccent.copy(alpha = if (isLastMoveTo) 0.24f else 0.14f),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )
                            drawRect(
                                color = boardTheme.lastMoveAccent.copy(alpha = if (isLastMoveTo) 0.78f else 0.45f),
                                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                                size = Size(sqSize - strokeW, sqSize - strokeW),
                                style = Stroke(width = strokeW)
                            )
                        }

                        if (!isReviewingHistory && hintMove != null && (sq == hintMove.from || sq == hintMove.to)) {
                            drawRect(
                                color = boardTheme.hintHighlight.copy(alpha = 0.28f),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )
                        }

                        if (showCheckHighlight && sq == checkedKingSquare) {
                            val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xE0C93B3B), Color(0x70B91C1C), Color.Transparent),
                                    center = center,
                                    radius = sqSize * 0.62f
                                ),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )
                        }

                        val piece = activeBoard[sq.index]
                        if (showLegalHints && sq in legalTargets) {
                            val dotScale = legalDotsScale.value
                            if (dotScale > 0.02f) {
                                val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                                val dotColor = adaptiveLegalDotColor(boardTheme, squareColor)
                                if (piece != null) {
                                    drawCircle(
                                        color = dotColor.copy(alpha = 0.60f * dotScale),
                                        radius = sqSize * 0.43f * (0.85f + 0.15f * dotScale),
                                        center = center,
                                        style = Stroke(width = sqSize * 0.08f)
                                    )
                                } else {
                                    drawCircle(
                                        color = dotColor.copy(alpha = 0.55f * dotScale),
                                        radius = sqSize * 0.155f * dotScale,
                                        center = center
                                    )
                                }
                            }
                        }
                    }
                }

                // Pass 2: Stationary pieces
                for (row in 0..7) {
                    for (col in 0..7) {
                        val file = if (flipped) 7 - col else col
                        val rank = if (flipped) row else 7 - row
                        val sq = Square(rank, file)
                        if (!isReviewingHistory && fogVisibleSquares != null && sq.index !in fogVisibleSquares) continue
                        val piece = activeBoard[sq.index] ?: continue
                        val isHiddenForAnim = activeAnim != null && animT < 1f &&
                            (sq == activeAnim.to || sq == castleRookFromTo?.second)
                        if (sq == draggingFrom || isHiddenForAnim) continue

                        val scale = if (!isReviewingHistory && sq == selectedSquare) selectedScale else 1f
                        val shakeDx = if (!isReviewingHistory && sq == checkedKingSquare) kingShakePx.value else 0f
                        drawBoardPiece(
                            piece = piece,
                            pieceStyle = pieceStyle,
                            bitmaps = pieceBitmaps,
                            squareLeft = col * sqSize + shakeDx,
                            squareTop = row * sqSize,
                            sqSize = sqSize,
                            scale = scale,
                            alpha = 1f,
                            drawShadow = pieceStyle.is3D
                        )
                    }
                }

                // Smooth fade/shrink out of captured piece
                val capInfo = if (isReviewingHistory) null else animatingCaptured
                if (capInfo != null && animT < 0.85f) {
                    val shrinkT = (1f - (animT / 0.85f)).coerceIn(0f, 1f)
                    val (cc, cr) = squareToColRow(capInfo.first)
                    drawBoardPiece(
                        piece = capInfo.second,
                        pieceStyle = pieceStyle,
                        bitmaps = pieceBitmaps,
                        squareLeft = cc * sqSize,
                        squareTop = cr * sqSize,
                        sqSize = sqSize,
                        scale = 0.68f + 0.32f * shrinkT,
                        alpha = shrinkT,
                        drawShadow = false
                    )
                }

                // Pass 3: Smoothly arcing piece(s) with tactile Chessground-style lift & landing settle
                if (activeAnim != null && animT < 1f) {
                    val arc = sin(animT * PI).toFloat()
                    val settleCompression = if (animT > 0.86f) {
                        val st = (animT - 0.86f) / 0.14f
                        -0.04f * sin(st * PI).toFloat()
                    } else 0f
                    val liftScale = 1f + 0.12f * arc + settleCompression
                    val arcLiftY = sqSize * 0.18f * arc

                    if (castleRookFromTo != null) {
                        val rookPiece = activeBoard[castleRookFromTo.second.index]
                        if (rookPiece != null) {
                            val (rfc, rfr) = squareToColRow(castleRookFromTo.first)
                            val (rtc, rtr) = squareToColRow(castleRookFromTo.second)
                            drawBoardPiece(
                                piece = rookPiece,
                                pieceStyle = pieceStyle,
                                bitmaps = pieceBitmaps,
                                squareLeft = (rfc + (rtc - rfc) * animT) * sqSize,
                                squareTop = (rfr + (rtr - rfr) * animT) * sqSize - arcLiftY * 0.45f,
                                sqSize = sqSize,
                                scale = 1f,
                                alpha = 1f,
                                drawShadow = pieceStyle.is3D
                            )
                        }
                    }

                    val movedPiece = activeBoard[activeAnim.to.index]
                    if (movedPiece != null) {
                        val (fc, fr) = squareToColRow(activeAnim.from)
                        val (tc, tr) = squareToColRow(activeAnim.to)
                        val x = (fc + (tc - fc) * animT) * sqSize
                        val y = (fr + (tr - fr) * animT) * sqSize

                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x46000000), Color.Transparent),
                                center = Offset(x + sqSize * 0.54f, y + sqSize * 0.87f),
                                radius = sqSize * (0.36f + 0.08f * arc)
                            ),
                            topLeft = Offset(x + sqSize * 0.14f, y + sqSize * 0.75f),
                            size = Size(sqSize * 0.78f, sqSize * 0.22f)
                        )

                        drawBoardPiece(
                            piece = movedPiece,
                            pieceStyle = pieceStyle,
                            bitmaps = pieceBitmaps,
                            squareLeft = x,
                            squareTop = y - arcLiftY,
                            sqSize = sqSize,
                            scale = liftScale,
                            alpha = 1f,
                            drawShadow = false
                        )
                    }
                }

                // Pass 3b: Capture Impact burst & Atomic Chess Shockwave
                val impSq = if (isReviewingHistory) null else impactSquare
                val impT = impactProgress.value
                if (impSq != null && impT < 1f) {
                    val (ic, ir) = squareToColRow(impSq)
                    val center = Offset((ic + 0.5f) * sqSize, (ir + 0.5f) * sqSize)
                    val fade = (1f - impT).coerceIn(0f, 1f)
                    if (impactIsAtomic) {
                        // Fiery expanding double shockwave spanning the 3x3 blast radius
                        val outerR = sqSize * (0.35f + 1.45f * impT)
                        val innerR = sqSize * (0.15f + 0.95f * impT)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFACC15).copy(alpha = 0.55f * fade),
                                    Color(0xFFF97316).copy(alpha = 0.35f * fade),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = outerR.coerceAtLeast(1f)
                            ),
                            radius = outerR,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFFEF4444).copy(alpha = 0.78f * fade),
                            radius = outerR,
                            center = center,
                            style = Stroke(width = (sqSize * 0.11f * fade).coerceAtLeast(1.5f))
                        )
                        drawCircle(
                            color = Color(0xFFFDE047).copy(alpha = 0.82f * fade),
                            radius = innerR,
                            center = center,
                            style = Stroke(width = (sqSize * 0.08f * fade).coerceAtLeast(1.2f))
                        )
                        for (k in 0 until 10) {
                            val angle = (k * 36.0 + 18.0) * (PI / 180.0)
                            val dist = sqSize * (0.28f + 1.25f * impT)
                            val px = center.x + cos(angle).toFloat() * dist
                            val py = center.y + sin(angle).toFloat() * dist
                            drawCircle(
                                color = (if (k % 2 == 0) Color(0xFFFACC15) else Color(0xFFF97316)).copy(alpha = 0.9f * fade),
                                radius = (sqSize * 0.065f * fade).coerceAtLeast(1.2f),
                                center = Offset(px, py)
                            )
                        }
                    } else {
                        // Clean subtle expanding capture ring + 6 dust sparks
                        val ringR = sqSize * (0.22f + 0.44f * impT)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.52f * fade),
                            radius = ringR,
                            center = center,
                            style = Stroke(width = (sqSize * 0.065f * fade).coerceAtLeast(1.2f))
                        )
                        for (k in 0 until 6) {
                            val angle = (k * 60.0 + 30.0) * (PI / 180.0)
                            val dist = sqSize * (0.18f + 0.38f * impT)
                            val px = center.x + cos(angle).toFloat() * dist
                            val py = center.y + sin(angle).toFloat() * dist
                            drawCircle(
                                color = Color.White.copy(alpha = 0.65f * fade),
                                radius = (sqSize * 0.042f * fade).coerceAtLeast(1f),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // Pass 4: Fog of War shroud over hidden squares
                if (!isReviewingHistory && fogVisibleSquares != null) {
                    for (row in 0..7) {
                        for (col in 0..7) {
                            val file = if (flipped) 7 - col else col
                            val rank = if (flipped) row else 7 - row
                            val sq = Square(rank, file)
                            if (sq.index !in fogVisibleSquares) {
                                val topLeft = Offset(col * sqSize, row * sqSize)
                                drawRect(
                                    color = Color(0xD809090B),
                                    topLeft = topLeft,
                                    size = Size(sqSize, sqSize)
                                )
                            }
                        }
                    }
                }

                if (!isReviewingHistory && hintMove != null && hintArrowProgress.value > 0.02f) {
                    val (fc, fr) = squareToColRow(hintMove.from)
                    val (tc, tr) = squareToColRow(hintMove.to)
                    val start = Offset((fc + 0.5f) * sqSize, (fr + 0.5f) * sqSize)
                    val end = Offset((tc + 0.5f) * sqSize, (tr + 0.5f) * sqSize)
                    drawHintArrow(
                        start = start,
                        end = end,
                        sqSize = sqSize,
                        color = boardTheme.hintHighlight.copy(alpha = 0.88f),
                        progress = hintArrowProgress.value
                    )
                }

                if (!isReviewingHistory && pendingConfirmMove != null) {
                    val (fc, fr) = squareToColRow(pendingConfirmMove.first)
                    val (tc, tr) = squareToColRow(pendingConfirmMove.second)
                    val start = Offset((fc + 0.5f) * sqSize, (fr + 0.5f) * sqSize)
                    val end = Offset((tc + 0.5f) * sqSize, (tr + 0.5f) * sqSize)
                    drawHintArrow(start, end, sqSize, Color(0xFF22C55E).copy(alpha = 0.90f))
                    drawCircle(
                        color = Color(0xFF22C55E).copy(alpha = 0.75f),
                        radius = sqSize * 0.42f,
                        center = end,
                        style = Stroke(width = sqSize * 0.07f)
                    )
                }

                if (!isReviewingHistory && queuedPremove != null) {
                    val (fc, fr) = squareToColRow(queuedPremove.first)
                    val (tc, tr) = squareToColRow(queuedPremove.second)
                    val start = Offset((fc + 0.5f) * sqSize, (fr + 0.5f) * sqSize)
                    val end = Offset((tc + 0.5f) * sqSize, (tr + 0.5f) * sqSize)
                    drawHintArrow(start, end, sqSize, Color(0xFFEF4444).copy(alpha = 0.88f))
                }
            }

            if (showCoordinates) {
                for (i in 0..7) {
                    val rankNum = if (flipped) i + 1 else 8 - i
                    val rankSqIsLight = ((if (flipped) i else 7 - i) + (if (flipped) 7 else 0)) % 2 != 0
                    val rankSqColor = if (rankSqIsLight) boardTheme.lightSquare else boardTheme.darkSquare
                    val rankTextColor = adaptiveCoordColor(boardTheme, rankSqIsLight, rankSqColor)

                    Text(
                        text = rankNum.toString(),
                        fontFamily = GoogleSansFamily,
                        color = rankTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.offset(x = 3.dp, y = squareDp * i + 2.dp)
                    )

                    val fileChar = ('a' + (if (flipped) 7 - i else i))
                    val fileSqIsLight = ((if (flipped) 7 else 0) + (if (flipped) 7 - i else i)) % 2 != 0
                    val fileSqColor = if (fileSqIsLight) boardTheme.lightSquare else boardTheme.darkSquare
                    val fileTextColor = adaptiveCoordColor(boardTheme, fileSqIsLight, fileSqColor)

                    Box(
                        modifier = Modifier
                            .offset(x = squareDp * i, y = squareDp * 7)
                            .size(squareDp)
                            .padding(end = 3.dp, bottom = 2.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Text(
                            text = fileChar.toString(),
                            fontFamily = GoogleSansFamily,
                            color = fileTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Floating move-rating badge with spring pop-in on the destination square
            val badgeRating = activeMoveRating
            val badgeDestSq = activeLastMove?.to
            if (badgeRating != null && badgeDestSq != null && (animatingMove == null || moveProgress.value >= 0.95f)) {
                val destFogged = !isReviewingHistory && fogVisibleSquares != null && badgeDestSq.index !in fogVisibleSquares
                if (!destFogged) {
                    val (dc, dr) = squareToColRow(badgeDestSq)
                    val badgeColor = Color(badgeRating.colorHex)
                    val badgeSize = (squareDp * 0.36f).coerceIn(15.dp, 20.dp)
                    Box(
                        modifier = Modifier
                            .offset(
                                x = squareDp * dc + squareDp - badgeSize - 1.5.dp,
                                y = squareDp * dr + 1.5.dp
                            )
                            .size(badgeSize)
                            .graphicsLayer {
                                scaleX = badgePopScale.value
                                scaleY = badgePopScale.value
                            }
                            .clip(CircleShape)
                            .background(badgeColor)
                            .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeRating.symbol,
                            fontFamily = GoogleSansFamily,
                            color = Color.White,
                            fontSize = if (badgeRating.symbol.length > 1) 8.sp else 9.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 9.sp
                        )
                    }
                }
            }

            val activePiece = draggingPiece
            if (activePiece != null) {
                val dragSize = squareDp * 1.24f
                val halfPx = (squarePx * 1.24f) / 2f
                ChessPieceGraphic(
                    piece = activePiece,
                    style = pieceStyle,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dragPointer.x - halfPx).roundToInt(),
                                y = (dragPointer.y - halfPx * 1.15f).roundToInt()
                            )
                        }
                        .size(dragSize)
                )
            }
        }
    }
}

private fun DrawScope.drawBoardPiece(
    piece: Piece,
    pieceStyle: PieceStyle,
    bitmaps: Map<Piece, ImageBitmap>,
    squareLeft: Float,
    squareTop: Float,
    sqSize: Float,
    scale: Float,
    alpha: Float,
    drawShadow: Boolean
) {
    val bmp = bitmaps[piece] ?: return
    if (drawShadow) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x32000000), Color.Transparent),
                center = Offset(squareLeft + sqSize * 0.51f, squareTop + sqSize * 0.875f),
                radius = sqSize * 0.33f
            ),
            topLeft = Offset(squareLeft + sqSize * 0.18f, squareTop + sqSize * 0.785f),
            size = Size(sqSize * 0.66f, sqSize * 0.165f)
        )
    }
    val drawSize = sqSize * 0.88f * scale
    val adj = (sqSize - drawSize) / 2f
    drawImage(
        image = bmp,
        dstOffset = IntOffset((squareLeft + adj).roundToInt(), (squareTop + adj).roundToInt()),
        dstSize = IntSize(drawSize.roundToInt().coerceAtLeast(1), drawSize.roundToInt().coerceAtLeast(1)),
        alpha = alpha,
        filterQuality = if (pieceStyle == PieceStyle.PIXEL) FilterQuality.None else FilterQuality.High
    )
}

private fun adaptiveLegalDotColor(theme: BoardTheme, squareColor: Color): Color {
    return if (squareColor.luminance() < 0.22f) {
        Color(
            red = (theme.lightSquare.red * 0.45f + 0.55f).coerceIn(0f, 1f),
            green = (theme.lightSquare.green * 0.45f + 0.55f).coerceIn(0f, 1f),
            blue = (theme.lightSquare.blue * 0.45f + 0.55f).coerceIn(0f, 1f)
        )
    } else {
        Color(
            red = (theme.darkSquare.red * 0.42f).coerceIn(0f, 1f),
            green = (theme.darkSquare.green * 0.42f).coerceIn(0f, 1f),
            blue = (theme.darkSquare.blue * 0.42f).coerceIn(0f, 1f)
        )
    }
}

private fun adaptiveCoordColor(theme: BoardTheme, isLightSquare: Boolean, squareColor: Color): Color {
    val opposite = if (isLightSquare) theme.darkSquare else theme.lightSquare
    return if (squareColor.luminance() < 0.14f && opposite.luminance() < 0.35f) {
        Color(0xFFD4D4D8)
    } else if (squareColor.luminance() < 0.25f && isLightSquare) {
        Color(0xFFE4E4E7)
    } else {
        opposite.copy(alpha = 0.92f)
    }
}

private fun DrawScope.drawHintArrow(
    start: Offset,
    end: Offset,
    sqSize: Float,
    color: Color,
    progress: Float = 1f
) {
    val p = progress.coerceIn(0f, 1f)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist < 1f || p <= 0.01f) return

    val ux = dx / dist
    val uy = dy / dist
    val px = -uy
    val py = ux

    val currentTip = Offset(start.x + dx * p, start.y + dy * p)
    val headScale = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val headLen = sqSize * 0.34f * headScale
    val headHalfW = sqSize * 0.21f * headScale
    val shaftEnd = Offset(currentTip.x - ux * (headLen * 0.72f), currentTip.y - uy * (headLen * 0.72f))

    drawLine(
        color = color,
        start = start,
        end = shaftEnd,
        strokeWidth = sqSize * 0.13f,
        cap = StrokeCap.Round
    )

    if (headScale > 0.05f) {
        val headBase = Offset(currentTip.x - ux * headLen, currentTip.y - uy * headLen)
        val headPath = Path().apply {
            moveTo(currentTip.x, currentTip.y)
            lineTo(headBase.x + px * headHalfW, headBase.y + py * headHalfW)
            lineTo(headBase.x - px * headHalfW, headBase.y - py * headHalfW)
            close()
        }
        drawPath(headPath, color = color, style = Fill)
    }
}
