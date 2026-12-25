package com.jeysi.chess.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.GameState
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.engine.Square
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.ui.components.AnimatedColorToggle
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.pressBounce
import com.jeysi.chess.ui.theme.ChessTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardEditorScreen(
    uiState: ChessUiState,
    onStartCustomPosition: (board: List<Piece?>, turn: PieceColor, mode: GameMode) -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val context = LocalContext.current
    var board by remember { mutableStateOf(ChessEngine.initialState().board) }
    var sideToMove by remember { mutableStateOf(PieceColor.WHITE) }
    // null = Eraser tool
    var activeBrush by remember { mutableStateOf<Piece?>(Piece(PieceType.QUEEN, PieceColor.WHITE)) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showFenSheet by remember { mutableStateOf(false) }
    var fenInput by remember { mutableStateOf("") }
    var fenError by remember { mutableStateOf<String?>(null) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val inferredCastleRights = remember(board) { ChessEngine.inferCastleRights(board) }
    val currentFen = remember(board, sideToMove, inferredCastleRights) {
        ChessEngine.toFen(
            GameState(
                board = board,
                turn = sideToMove,
                castleRights = inferredCastleRights
            )
        )
    }

    BackHandler(onBack = onBack)

    fun validateAndStart(mode: GameMode) {
        val validationError = ChessEngine.validateCustomBoard(board, sideToMove)
        if (validationError != null) {
            errorMessage = validationError
            return
        }
        errorMessage = null
        onStartCustomPosition(board, sideToMove, mode)
    }

    Scaffold(
        containerColor = c.screenBg,
        contentColor = c.textPrimary,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(c.screenBg)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = c.screenBg,
                        titleContentColor = c.textPrimary
                    ),
                    title = {
                        Column {
                            Text(
                                text = "Board Editor",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Tap or drag to place or erase",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary,
                                letterSpacing = 0.2.sp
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
                        OutlinedButton(
                            onClick = {
                                fenInput = currentFen
                                fenError = null
                                copiedFeedback = false
                                showFenSheet = true
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.padding(end = 5.dp).height(32.dp)
                        ) {
                            Text("FEN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                board = List(64) { null }
                                errorMessage = null
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textSecondary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.padding(end = 5.dp).height(32.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                        }
                        OutlinedButton(
                            onClick = {
                                board = ChessEngine.initialState().board
                                errorMessage = null
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.padding(end = 12.dp).height(32.dp)
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.screenBg)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.cardBg)
                            .border(1.dp, c.border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "First to move",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = c.textPrimary
                            )
                            val castleSummary = buildString {
                                if (inferredCastleRights.whiteKingside) append('K')
                                if (inferredCastleRights.whiteQueenside) append('Q')
                                if (inferredCastleRights.blackKingside) append('k')
                                if (inferredCastleRights.blackQueenside) append('q')
                            }.ifEmpty { "None" }
                            Text(
                                text = "Castling: $castleSummary",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        }
                        AnimatedColorToggle(
                            selected = sideToMove,
                            onSelect = { sideToMove = it }
                        )
                    }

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
                        val playInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { validateAndStart(GameMode.VS_AI) },
                            interactionSource = playInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accentBg,
                                contentColor = c.accentFg
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .pressBounce(playInteraction)
                        ) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_play_fill,
                                contentDescription = null,
                                tint = c.accentFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text("vs Computer", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            errorMessage?.let { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.dangerBg)
                        .border(1.dp, c.danger.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_info_regular,
                        contentDescription = null,
                        tint = c.dangerFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dangerFg
                    )
                }
            }

            // White Piece Dock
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

            // Crisp Square 8x8 Editor Board with Tap & Drag-to-Paint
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

            // Black Piece Dock + Eraser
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
        }
    }

    if (showFenSheet) {
        SmoothBottomSheet(
            title = "FEN Position",
            onDismiss = { showFenSheet = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Copy the current board setup or paste a FEN string to load a position.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                OutlinedTextField(
                    value = fenInput,
                    onValueChange = {
                        fenInput = it
                        fenError = null
                    },
                    singleLine = true,
                    placeholder = { Text("Paste FEN string...", color = c.textMuted) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.borderSelected,
                        unfocusedBorderColor = c.border,
                        focusedTextColor = c.textPrimary,
                        unfocusedTextColor = c.textPrimary,
                        cursorColor = c.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                fenError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dangerFg
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Chess FEN", currentFen))
                            copiedFeedback = true
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, c.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text(if (copiedFeedback) "Copied!" else "Copy FEN", fontWeight = FontWeight.Medium)
                    }
                    Button(
                        onClick = {
                            val parsed = ChessEngine.tryParseCustomFen(fenInput)
                            if (parsed == null) {
                                fenError = "Invalid FEN format. Check piece ranks and side to move."
                            } else {
                                board = parsed.first
                                sideToMove = parsed.second
                                errorMessage = null
                                showFenSheet = false
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accentBg,
                            contentColor = c.accentFg
                        ),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Load FEN", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorPaletteRow(
    pieces: List<Piece>,
    slotBg: Color,
    pieceStyle: PieceStyle,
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
            val borderCol by animateColorAsState(
                targetValue = if (isSel) c.borderSelected else c.border.copy(alpha = 0.65f),
                animationSpec = tween(150),
                label = "editorSlotBorder"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(slotBg)
                    .border(
                        width = if (isSel) 2.dp else 0.75.dp,
                        color = borderCol,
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
            val eraserBg by animateColorAsState(
                targetValue = if (isSel) c.accentBg else c.cardElevatedBg,
                animationSpec = tween(150),
                label = "eraserBg"
            )
            val eraserFg by animateColorAsState(
                targetValue = if (isSel) c.accentFg else c.textPrimary,
                animationSpec = tween(150),
                label = "eraserFg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(eraserBg)
                    .border(
                        width = if (isSel) 1.5.dp else 0.75.dp,
                        color = if (isSel) c.accentBg else c.border,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(null) },
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_eraser_regular,
                    contentDescription = "Eraser",
                    tint = eraserFg,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
