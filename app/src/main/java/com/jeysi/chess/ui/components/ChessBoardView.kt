package com.jeysi.chess.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .border(3.dp, boardTheme.boardBorder, RoundedCornerShape(12.dp))
            .background(boardTheme.boardBorder)
    ) {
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
            // Board squares, highlights, legal dots, hint arrow, and stationary pieces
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

                        // Hint square tint
                        if (hintMove != null && (sq == hintMove.from || sq == hintMove.to)) {
                            drawRect(
                                color = boardTheme.hintHighlight.copy(alpha = 0.38f),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )
                        }

                        // Check radial danger glow
                        if (sq == checkedKingSquare) {
                            val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xEEEF4444), Color(0x88DC2626), Color.Transparent),
                                    center = center,
                                    radius = sqSize * 0.65f
                                ),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )
                        }

                        // Piece rendering (skip currently dragged piece so it floats cleanly)
                        val piece = gameState.pieceAt(sq)
                        if (piece != null && sq != draggingFrom) {
                            val pad = sqSize * 0.06f
                            translate(left = topLeft.x + pad, top = topLeft.y + pad) {
                                val pieceSize = Size(sqSize - pad * 2f, sqSize - pad * 2f)
                                with(
                                    object {
                                        fun draw() {
                                            drawScaledPiece(piece, pieceSize)
                                        }
                                    }
                                ) { draw() }
                            }
                        }

                        // Legal move indicators
                        if (showLegalHints && sq in legalTargets) {
                            val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                            if (piece != null) {
                                drawCircle(
                                    color = Color(0x55111827),
                                    radius = sqSize * 0.44f,
                                    center = center,
                                    style = Stroke(width = sqSize * 0.09f)
                                )
                            } else {
                                drawCircle(
                                    color = Color(0x4D111827),
                                    radius = sqSize * 0.16f,
                                    center = center
                                )
                            }
                        }
                    }
                }

                // Draw hint arrow from -> to
                if (hintMove != null) {
                    val (fc, fr) = squareToColRow(hintMove.from)
                    val (tc, tr) = squareToColRow(hintMove.to)
                    val start = Offset((fc + 0.5f) * sqSize, (fr + 0.5f) * sqSize)
                    val end = Offset((tc + 0.5f) * sqSize, (tr + 0.5f) * sqSize)
                    drawLine(
                        color = boardTheme.hintHighlight.copy(alpha = 0.85f),
                        start = start,
                        end = end,
                        strokeWidth = sqSize * 0.12f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = boardTheme.hintHighlight,
                        radius = sqSize * 0.16f,
                        center = end
                    )
                }
            }

            // Rank & file coordinate labels
            if (showCoordinates) {
                for (i in 0..7) {
                    val rankNum = if (flipped) i + 1 else 8 - i
                    val isLightRank = ((if (flipped) i else 7 - i) + (if (flipped) 7 else 0)) % 2 != 0
                    val rankColor = if (isLightRank) boardTheme.darkSquare else boardTheme.lightSquare

                    Text(
                        text = rankNum.toString(),
                        color = rankColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .offset(x = 3.dp, y = squareDp * i + 1.dp)
                    )

                    val fileChar = ('a' + (if (flipped) 7 - i else i))
                    val isLightFile = ((if (flipped) 7 else 0) + (if (flipped) 7 - i else i)) % 2 != 0
                    val fileColor = if (isLightFile) boardTheme.darkSquare else boardTheme.lightSquare

                    Box(
                        modifier = Modifier
                            .offset(x = squareDp * i, y = squareDp * 7)
                            .size(squareDp)
                            .padding(end = 3.dp, bottom = 1.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Text(
                            text = fileChar.toString(),
                            color = fileColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Floating dragged piece under finger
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawScaledPiece(
    piece: Piece,
    targetSize: Size
) {
    // Temporarily draw within targetSize using drawContext scale
    val sx = targetSize.width / size.width
    val sy = targetSize.height / size.height
    drawContext.canvas.save()
    drawContext.canvas.scale(sx, sy)
    drawChessPiece(piece)
    drawContext.canvas.restore()
}
