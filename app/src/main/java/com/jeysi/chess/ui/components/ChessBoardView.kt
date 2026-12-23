package com.jeysi.chess.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.GameState
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.Move
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.Square
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.ui.theme.GoogleSansFamily
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ChessBoardView(
    gameState: GameState,
    selectedSquare: Square?,
    legalMoves: List<Move>,
    hintMove: Move?,
    boardTheme: BoardTheme,
    flipped: Boolean,
    showCoordinates: Boolean,
    showLegalHints: Boolean,
    isInteractive: Boolean,
    onSquareTap: (Square) -> Unit,
    onDragMove: (from: Square, to: Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val railSize = 22.dp
    val railBg = MaterialTheme.colorScheme.surface
    val railBorder = MaterialTheme.colorScheme.outline

    // Calculate exact board width so left rank rail matches board height 1:1
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(railBg)
            .border(0.5.dp, railBorder)
    ) {
        val boardWidthDp = if (showCoordinates) maxWidth - railSize else maxWidth

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                if (showCoordinates) {
                    Column(
                        modifier = Modifier
                            .width(railSize)
                            .height(boardWidthDp)
                            .background(railBg)
                    ) {
                        for (i in 0..7) {
                            val rankNum = if (flipped) i + 1 else 8 - i
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = rankNum.toString(),
                                    fontFamily = GoogleSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color(0xFFD4D4D8)
                                )
                            }
                        }
                    }
                }

                // 8x8 Interactive Board Canvas
                BoardGridCanvas(
                    gameState = gameState,
                    selectedSquare = selectedSquare,
                    legalMoves = legalMoves,
                    hintMove = hintMove,
                    boardTheme = boardTheme,
                    flipped = flipped,
                    showLegalHints = showLegalHints,
                    isInteractive = isInteractive,
                    onSquareTap = onSquareTap,
                    onDragMove = onDragMove,
                    modifier = Modifier
                        .size(boardWidthDp)
                        .aspectRatio(1f)
                )
            }

            // Bottom visual File Letters rail (Urbanist Bold)
            if (showCoordinates) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(railSize)
                        .background(railBg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(railSize))
                    for (i in 0..7) {
                        val fileChar = ('A' + (if (flipped) 7 - i else i))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = fileChar.toString(),
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.4.sp,
                                color = Color(0xFFD4D4D8)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardGridCanvas(
    gameState: GameState,
    selectedSquare: Square?,
    legalMoves: List<Move>,
    hintMove: Move?,
    boardTheme: BoardTheme,
    flipped: Boolean,
    showLegalHints: Boolean,
    isInteractive: Boolean,
    onSquareTap: (Square) -> Unit,
    onDragMove: (from: Square, to: Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalTargets = remember(legalMoves) { legalMoves.map { it.to }.toSet() }
    val checkedKingSquare = remember(gameState) {
        when (val st = gameState.status) {
            is GameStatus.Check -> ChessEngine.findKing(gameState.board, st.checkedColor)
            is GameStatus.Checkmate -> ChessEngine.findKing(gameState.board, st.winner.opposite())
            else -> null
        }
    }

    var draggingFrom by remember { mutableStateOf<Square?>(null) }
    var draggingPiece by remember { mutableStateOf<Piece?>(null) }
    var dragPointer by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(modifier = modifier) {
        val boardPx = with(LocalDensity.current) { maxWidth.toPx() }
        val squarePx = boardPx / 8f
        val squareDp = maxWidth / 8f

        fun offsetToSquare(pos: Offset): Square? {
            val col = (pos.x / squarePx).toInt()
            val row = (pos.y / squarePx).toInt()
            if (col !in 0..7 || row !in 0..7) return null
            val file = if (flipped) 7 - col else col
            val rank = if (flipped) row else 7 - row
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
                .pointerInput(gameState, flipped, isInteractive) {
                    detectTapGestures { offset ->
                        if (!isInteractive) return@detectTapGestures
                        offsetToSquare(offset)?.let { onSquareTap(it) }
                    }
                }
                .pointerInput(gameState, flipped, isInteractive) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            if (!isInteractive) return@detectDragGestures
                            val sq = offsetToSquare(startOffset) ?: return@detectDragGestures
                            val p = gameState.pieceAt(sq)
                            if (p != null && p.color == gameState.turn) {
                                draggingFrom = sq
                                draggingPiece = p
                                dragPointer = startOffset
                                onSquareTap(sq)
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
                                onDragMove(from, to)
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
                val lastMove = gameState.lastMove

                for (row in 0..7) {
                    for (col in 0..7) {
                        val file = if (flipped) 7 - col else col
                        val rank = if (flipped) row else 7 - row
                        val sq = Square(rank, file)
                        val isLight = (rank + file) % 2 != 0

                        var color = if (isLight) boardTheme.lightSquare else boardTheme.darkSquare
                        if (lastMove != null && (sq == lastMove.from || sq == lastMove.to)) {
                            color = if (isLight) boardTheme.lastMoveLight else boardTheme.lastMoveDark
                        }
                        if (sq == selectedSquare) {
                            color = boardTheme.selectedSquare
                        }

                        val topLeft = Offset(col * sqSize, row * sqSize)
                        drawRect(color = color, topLeft = topLeft, size = Size(sqSize, sqSize))

                        if (hintMove != null && (sq == hintMove.from || sq == hintMove.to)) {
                            drawRect(
                                color = boardTheme.hintHighlight.copy(alpha = 0.24f),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )
                        }

                        if (sq == checkedKingSquare) {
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

                        val piece = gameState.pieceAt(sq)
                        if (piece != null && sq != draggingFrom) {
                            val pad = sqSize * 0.06f
                            translate(left = topLeft.x + pad, top = topLeft.y + pad) {
                                drawScaledPiece(piece, Size(sqSize - pad * 2f, sqSize - pad * 2f))
                            }
                        }

                        if (showLegalHints && sq in legalTargets) {
                            val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                            if (piece != null) {
                                drawCircle(
                                    color = Color(0x45141414),
                                    radius = sqSize * 0.43f,
                                    center = center,
                                    style = Stroke(width = sqSize * 0.075f)
                                )
                            } else {
                                drawCircle(
                                    color = Color(0x3D141414),
                                    radius = sqSize * 0.145f,
                                    center = center
                                )
                            }
                        }
                    }
                }

                if (hintMove != null) {
                    val (fc, fr) = squareToColRow(hintMove.from)
                    val (tc, tr) = squareToColRow(hintMove.to)
                    val start = Offset((fc + 0.5f) * sqSize, (fr + 0.5f) * sqSize)
                    val end = Offset((tc + 0.5f) * sqSize, (tr + 0.5f) * sqSize)
                    drawHintArrow(start, end, sqSize, boardTheme.hintHighlight.copy(alpha = 0.85f))
                }
            }

            val activePiece = draggingPiece
            if (activePiece != null) {
                val dragSize = squareDp * 1.25f
                val halfPx = (squarePx * 1.25f) / 2f
                ChessPieceGraphic(
                    piece = activePiece,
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

private fun DrawScope.drawHintArrow(
    start: Offset,
    end: Offset,
    sqSize: Float,
    color: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist < 1f) return

    val ux = dx / dist
    val uy = dy / dist
    val px = -uy
    val py = ux

    val headLen = sqSize * 0.34f
    val headHalfW = sqSize * 0.21f
    val shaftEnd = Offset(end.x - ux * (headLen * 0.72f), end.y - uy * (headLen * 0.72f))

    drawLine(
        color = color,
        start = start,
        end = shaftEnd,
        strokeWidth = sqSize * 0.13f,
        cap = StrokeCap.Round
    )

    val headBase = Offset(end.x - ux * headLen, end.y - uy * headLen)
    val headPath = Path().apply {
        moveTo(end.x, end.y)
        lineTo(headBase.x + px * headHalfW, headBase.y + py * headHalfW)
        lineTo(headBase.x - px * headHalfW, headBase.y - py * headHalfW)
        close()
    }
    drawPath(headPath, color = color, style = Fill)
}

private fun DrawScope.drawScaledPiece(
    piece: Piece,
    targetSize: Size
) {
    val sx = targetSize.width / size.width
    val sy = targetSize.height / size.height
    drawContext.canvas.save()
    drawContext.canvas.scale(sx, sy)
    drawChessPiece(piece)
    drawContext.canvas.restore()
}
