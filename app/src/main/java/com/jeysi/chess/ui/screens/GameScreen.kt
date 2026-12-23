package com.jeysi.chess.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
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
import com.jeysi.chess.ui.components.ChessBoardView
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.PhosphorIcon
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
    onGetPgn: () -> String,
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    var showHistorySheet by remember { mutableStateOf(false) }
    var showResignConfirm by remember { mutableStateOf(false) }
    var dismissedGameOverKey by remember { mutableStateOf<Int?>(null) }

    val (capturedByWhite, capturedByBlack, materialDiff) = remember(uiState.gameState) {
        ChessEngine.capturedAndAdvantage(uiState.gameState)
    }

    val topColor = if (uiState.flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    val moveListState = rememberLazyListState()
    LaunchedEffect(uiState.gameState.history.size) {
        if (uiState.gameState.history.isNotEmpty()) {
            moveListState.animateScrollToItem(uiState.gameState.history.lastIndex)
        }
    }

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
                    Text(
                        text = topTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (uiState.gameState.status is GameStatus.Check) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackHome) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_arrow_left_regular,
                            contentDescription = "Home",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onFlipBoard) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_arrows_down_up_regular,
                            contentDescription = "Flip board",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = { showHistorySheet = true }) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_clock_counter_clockwise_regular,
                            contentDescription = "Move history",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_gear_six_regular,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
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
        ) {
            if (uiState.infoBanner != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = uiState.infoBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Quiet algebraic move strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clickable(enabled = uiState.gameState.history.isNotEmpty()) {
                        showHistorySheet = true
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                if (uiState.gameState.history.isNotEmpty()) {
                    LazyRow(
                        state = moveListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(uiState.gameState.history) { idx, rec ->
                            val prefix = if (idx % 2 == 0) "${idx / 2 + 1}." else ""
                            val isLatest = idx == uiState.gameState.history.lastIndex
                            Text(
                                text = "$prefix${rec.san}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isLatest) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isLatest) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            PlayerStrip(
                name = if (topColor == PieceColor.WHITE) uiState.whitePlayerName else uiState.blackPlayerName,
                color = topColor,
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
                flipped = uiState.flipped,
                showCoordinates = uiState.showCoordinates,
                showLegalHints = uiState.showLegalHints,
                isInteractive = uiState.canLocalUserMove,
                onSquareTap = onSquareTap,
                onDragMove = onDragMove,
                modifier = Modifier.fillMaxWidth()
            )

            PlayerStrip(
                name = if (bottomColor == PieceColor.WHITE) uiState.whitePlayerName else uiState.blackPlayerName,
                color = bottomColor,
                isActiveTurn = !uiState.gameState.status.isGameOver && uiState.gameState.turn == bottomColor,
                captured = if (bottomColor == PieceColor.WHITE) capturedByWhite else capturedByBlack,
                advantage = if (bottomColor == PieceColor.WHITE) materialDiff else -materialDiff,
                timeMs = if (bottomColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                isUnlimited = uiState.config.timeControl.isUnlimited
            )

            Spacer(Modifier.weight(1f))

            if (uiState.gameState.status.isGameOver) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showHistorySheet = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("PGN")
                    }
                    Button(
                        onClick = {
                            dismissedGameOverKey = null
                            onRematch()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_arrows_clockwise_regular,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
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
                        onClick = onRequestUndo,
                        modifier = Modifier.weight(1f)
                    )
                    FlatToolbarAction(
                        iconRes = if (uiState.hintMove != null) R.drawable.ic_ph_lightbulb_fill else R.drawable.ic_ph_lightbulb_regular,
                        label = "Hint",
                        enabled = uiState.canLocalUserMove && !uiState.isComputingHint,
                        loading = uiState.isComputingHint,
                        onClick = onRequestHint,
                        modifier = Modifier.weight(1f)
                    )
                    FlatToolbarAction(
                        iconRes = R.drawable.ic_ph_handshake_regular,
                        label = "Draw",
                        enabled = true,
                        onClick = onOfferDraw,
                        modifier = Modifier.weight(1f)
                    )
                    FlatToolbarAction(
                        iconRes = R.drawable.ic_ph_flag_regular,
                        label = "Resign",
                        enabled = true,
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

    if (showHistorySheet) {
        val pgn = remember(uiState.gameState) { onGetPgn() }
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Moves",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        shape = CircleShape,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Chess PGN", pgn))
                            Toast.makeText(context, "PGN copied", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_copy_regular,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Copy PGN")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.gameState.history.isEmpty()) {
                        Text(
                            text = "No moves yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val rows = uiState.gameState.history.chunked(2)
                        rows.forEachIndexed { idx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp)
                                )
                                Text(
                                    text = pair[0].san,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = pair.getOrNull(1)?.san.orEmpty(),
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.32f)
            .clickable(enabled = enabled, onClick = onClick)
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
                modifier = Modifier.size(20.dp)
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
    isActiveTurn: Boolean,
    captured: List<PieceType>,
    advantage: Int,
    timeMs: Long,
    isUnlimited: Boolean
) {
    val isLowTime = !isUnlimited && timeMs in 1..30_000L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (color == PieceColor.WHITE) Color(0xFFFAFAFA) else Color(0xFF18181B))
                .border(
                    1.dp,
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
                if (advantage > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "+$advantage",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.sp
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
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (!isUnlimited) {
            val clockBg = when {
                isLowTime && isActiveTurn -> MaterialTheme.colorScheme.error
                isActiveTurn -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val clockFg = when {
                isLowTime && isActiveTurn -> MaterialTheme.colorScheme.onError
                isActiveTurn -> MaterialTheme.colorScheme.onPrimary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                color = clockBg,
                shape = CircleShape
            ) {
                Text(
                    text = formatClock(timeMs),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = clockFg,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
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
