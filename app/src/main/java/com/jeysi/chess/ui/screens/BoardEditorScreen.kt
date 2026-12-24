package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.engine.Square
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.ui.components.AnimatedColorToggle
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.theme.ChessTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardEditorScreen(
    uiState: ChessUiState,
    onStartCustomPosition: (board: List<Piece?>, turn: PieceColor, mode: GameMode) -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    var board by remember { mutableStateOf(ChessEngine.initialState().board) }
    var sideToMove by remember { mutableStateOf(PieceColor.WHITE) }
    // null = Eraser tool
    var activeBrush by remember { mutableStateOf<Piece?>(Piece(PieceType.QUEEN, PieceColor.WHITE)) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    fun validateAndStart(mode: GameMode) {
        val whiteKings = board.count { it == Piece(PieceType.KING, PieceColor.WHITE) }
        val blackKings = board.count { it == Piece(PieceType.KING, PieceColor.BLACK) }
        if (whiteKings != 1 || blackKings != 1) {
            errorMessage = "Place exactly 1 White King and 1 Black King to start."
            return
        }
        errorMessage = null
        onStartCustomPosition(board, sideToMove, mode)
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
                    Text(
                        text = "Board Editor",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary
                    )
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
                    OutlinedButton(
                        onClick = {
                            board = List(64) { null }
                            errorMessage = null
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, c.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textSecondary),
                        modifier = Modifier.padding(end = 6.dp).height(34.dp)
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            board = ChessEngine.initialState().board
                            errorMessage = null
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, c.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                        modifier = Modifier.padding(end = 10.dp).height(34.dp)
                    ) {
                        Text("Reset", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.dangerBg)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dangerFg
                    )
                }
            }

            // White Piece Palette
            EditorPaletteRow(
                pieces = listOf(
                    Piece(PieceType.KING, PieceColor.WHITE),
                    Piece(PieceType.QUEEN, PieceColor.WHITE),
                    Piece(PieceType.ROOK, PieceColor.WHITE),
                    Piece(PieceType.BISHOP, PieceColor.WHITE),
                    Piece(PieceType.KNIGHT, PieceColor.WHITE),
                    Piece(PieceType.PAWN, PieceColor.WHITE)
                ),
                slotBg = uiState.boardTheme.darkSquare,
                pieceStyle = uiState.pieceStyle,
                selectedBrush = activeBrush,
                showEraser = false,
                onSelect = { activeBrush = it }
            )

            // Interactive 8x8 Editor Board with Tap & Drag-to-Paint
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val boardSide = minOf(maxWidth, maxHeight)
                val squarePx = with(LocalDensity.current) { boardSide.toPx() } / 8f

                fun squareAtOffset(pos: Offset): Int? {
                    if (squarePx <= 0f) return null
                    val col = (pos.x / squarePx).toInt()
                    val row = (pos.y / squarePx).toInt()
                    if (col !in 0..7 || row !in 0..7) return null
                    val rank = 7 - row
                    return Square(rank, col).index
                }

                fun paintSquare(sqIndex: Int, toggleIfSame: Boolean) {
                    val current = board[sqIndex]
                    val target = if (activeBrush == null) {
                        null
                    } else if (toggleIfSame && current == activeBrush) {
                        null
                    } else {
                        activeBrush
                    }
                    if (current != target) {
                        val next = board.toMutableList()
                        next[sqIndex] = target
                        board = next
                        errorMessage = null
                    }
                }

                var lastDraggedSquare by remember { mutableStateOf<Int?>(null) }

                Column(
                    modifier = Modifier
                        .size(boardSide)
                        .clip(RectangleShape)
                        .border(1.dp, c.border, RectangleShape)
                        .pointerInput(activeBrush, squarePx) {
                            detectTapGestures { pos ->
                                squareAtOffset(pos)?.let { paintSquare(it, toggleIfSame = true) }
                            }
                        }
                        .pointerInput(activeBrush, squarePx) {
                            detectDragGestures(
                                onDragStart = { pos ->
                                    val sq = squareAtOffset(pos)
                                    lastDraggedSquare = sq
                                    if (sq != null) paintSquare(sq, toggleIfSame = false)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val sq = squareAtOffset(change.position)
                                    if (sq != null && sq != lastDraggedSquare) {
                                        lastDraggedSquare = sq
                                        paintSquare(sq, toggleIfSame = false)
                                    }
                                },
                                onDragEnd = { lastDraggedSquare = null },
                                onDragCancel = { lastDraggedSquare = null }
                            )
                        }
                ) {
                    for (row in 0..7) {
                        val rank = 7 - row
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (file in 0..7) {
                                val isLight = (rank + file) % 2 != 0
                                val sqIndex = Square(rank, file).index
                                val piece = board[sqIndex]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(if (isLight) uiState.boardTheme.lightSquare else uiState.boardTheme.darkSquare),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (piece != null) {
                                        ChessPieceGraphic(
                                            piece = piece,
                                            style = uiState.pieceStyle,
                                            modifier = Modifier.fillMaxSize(0.88f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Tap or drag across squares to place or erase pieces",
                style = MaterialTheme.typography.labelSmall,
                color = c.textMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // Black Piece Palette + Eraser
            EditorPaletteRow(
                pieces = listOf(
                    Piece(PieceType.KING, PieceColor.BLACK),
                    Piece(PieceType.QUEEN, PieceColor.BLACK),
                    Piece(PieceType.ROOK, PieceColor.BLACK),
                    Piece(PieceType.BISHOP, PieceColor.BLACK),
                    Piece(PieceType.KNIGHT, PieceColor.BLACK),
                    Piece(PieceType.PAWN, PieceColor.BLACK)
                ),
                slotBg = uiState.boardTheme.lightSquare,
                pieceStyle = uiState.pieceStyle,
                selectedBrush = activeBrush,
                showEraser = true,
                onSelect = { activeBrush = it }
            )

            // Side to Move selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.cardBg)
                    .border(1.dp, c.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "First to move",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                AnimatedColorToggle(
                    selected = sideToMove,
                    onSelect = { sideToMove = it }
                )
            }

            // Play Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { validateAndStart(GameMode.PASS_AND_PLAY) },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, c.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Pass & Play", fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = { validateAndStart(GameMode.VS_AI) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBg,
                        contentColor = c.accentFg
                    ),
                    modifier = Modifier.weight(1.2f).height(48.dp)
                ) {
                    Text("vs Computer", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EditorPaletteRow(
    pieces: List<Piece>,
    slotBg: androidx.compose.ui.graphics.Color,
    pieceStyle: com.jeysi.chess.model.PieceStyle,
    selectedBrush: Piece?,
    showEraser: Boolean,
    onSelect: (Piece?) -> Unit
) {
    val c = ChessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.cardBg)
            .border(1.dp, c.border, RoundedCornerShape(16.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        pieces.forEach { piece ->
            val isSel = selectedBrush == piece
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(slotBg)
                    .border(
                        width = if (isSel) 2.dp else 0.75.dp,
                        color = if (isSel) c.borderSelected else c.border,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(piece) },
                contentAlignment = Alignment.Center
            ) {
                ChessPieceGraphic(
                    piece = piece,
                    style = pieceStyle,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        if (showEraser) {
            val isSel = selectedBrush == null
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSel) c.accentBg else c.cardElevatedBg)
                    .border(
                        width = if (isSel) 2.dp else 0.75.dp,
                        color = if (isSel) c.borderSelected else c.border,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(null) },
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_eraser_regular,
                    contentDescription = "Eraser",
                    tint = if (isSel) c.accentFg else c.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
