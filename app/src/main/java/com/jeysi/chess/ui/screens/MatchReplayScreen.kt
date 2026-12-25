package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.jeysi.chess.engine.ChessAI
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.GameState
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.MatchHistoryEntry
import com.jeysi.chess.engine.MoveRating
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.ChessBoardView
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothDecelEasing
import com.jeysi.chess.ui.theme.ChessTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp

private enum class ReplaySpeed(val label: String, val delayMs: Long) {
    HALF("0.5×", 1500L),
    NORMAL("1×", 850L),
    FAST("2×", 420L);

    fun next(): ReplaySpeed = entries[(ordinal + 1) % entries.size]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchReplayScreen(
    entry: MatchHistoryEntry,
    uiState: ChessUiState,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    var flipped by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(ReplaySpeed.NORMAL) }

    // Precompute every board frame once for instant, zero-lag scrubbing
    val frames: List<GameState> = remember(entry.id) {
        val list = mutableListOf<GameState>()
        var current = runCatching {
            if (entry.startFen.isNotBlank()) {
                ChessEngine.fromFen(entry.startFen, entry.variant)
            } else {
                ChessEngine.initialState(entry.variant)
            }
        }.getOrElse { ChessEngine.initialState(entry.variant) }
        list.add(current)

        if (entry.uciMoves.isNotEmpty()) {
            for (uci in entry.uciMoves) {
                val next = ChessEngine.replayUci(current, uci) ?: break
                current = next
                list.add(current)
            }
        } else {
            for (san in entry.sanMoves) {
                val next = ChessEngine.replaySan(current, san) ?: break
                current = next
                list.add(current)
            }
        }
        list
    }

    val moveRatingsByPly: Map<Int, MoveRating> = remember(entry.id, entry.moveRatings) {
        buildMap {
            entry.moveRatings.forEachIndexed { idx, name ->
                if (name.isNotBlank()) {
                    runCatching { MoveRating.valueOf(name) }.getOrNull()?.let { put(idx, it) }
                }
            }
        }
    }

    var frameIndex by remember(entry.id) { mutableIntStateOf(0) }
    val safeFrameIndex = frameIndex.coerceIn(0, frames.lastIndex)
    val currentState = frames[safeFrameIndex]
    val activeRating = if (safeFrameIndex > 0) moveRatingsByPly[safeFrameIndex - 1] else null

    val currentEvalCp = remember(entry.id, safeFrameIndex) {
        when (val st = currentState.status) {
            is GameStatus.Checkmate -> if (st.winner == PieceColor.WHITE) 10_000 else -10_000
            is GameStatus.VariantWin -> if (st.winner == PieceColor.WHITE) 10_000 else -10_000
            else -> ChessAI.evaluate(currentState)
        }
    }
    val capturedInfo = remember(entry.id, safeFrameIndex) {
        ChessEngine.capturedAndAdvantage(currentState)
    }

    val moveListState = rememberLazyListState()

    LaunchedEffect(isPlaying, safeFrameIndex, playbackSpeed) {
        if (isPlaying) {
            if (safeFrameIndex >= frames.lastIndex) {
                isPlaying = false
            } else {
                delay(playbackSpeed.delayMs)
                frameIndex = (safeFrameIndex + 1).coerceAtMost(frames.lastIndex)
            }
        }
    }

    LaunchedEffect(safeFrameIndex) {
        if (safeFrameIndex > 0) {
            moveListState.animateScrollToItem((safeFrameIndex - 1).coerceAtLeast(0))
        }
    }

    BackHandler(onBack = onBack)

    val topColor = if (flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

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
                            text = "Match Replay",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        val sub = buildList {
                            add(entry.variant.displayName)
                            add(entry.result.replace("-", " – "))
                            entry.accuracyPercent?.let { add("$it% acc") }
                        }.joinToString(" × ")
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    Box(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(CircleShape)
                            .background(c.cardBg)
                            .border(1.dp, c.border, CircleShape)
                            .clickable { playbackSpeed = playbackSpeed.next() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = playbackSpeed.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                    }
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_arrows_down_up_regular,
                        contentDescription = "Flip board",
                        onClick = { flipped = !flipped },
                        tint = c.iconDefault,
                        iconSize = 20.dp,
                        clickRotationDelta = 180f,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(CircleShape)
                        .background(c.cardBg)
                        .border(1.dp, c.border, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReplayControlButton(
                        label = "Start",
                        enabled = safeFrameIndex > 0,
                        onClick = {
                            isPlaying = false
                            frameIndex = 0
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(12.dp)
                                    .clip(CircleShape)
                                    .background(c.textPrimary)
                            )
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_caret_right_regular,
                                contentDescription = "Start",
                                tint = c.textPrimary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer { rotationZ = 180f }
                            )
                        }
                    }
                    ReplayControlButton(
                        label = "Prev",
                        enabled = safeFrameIndex > 0,
                        onClick = {
                            isPlaying = false
                            frameIndex = (safeFrameIndex - 1).coerceAtLeast(0)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_caret_right_regular,
                            contentDescription = "Previous",
                            tint = c.textPrimary,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = 180f }
                        )
                    }
                    val playInteraction = remember { MutableInteractionSource() }
                    val playPressed by playInteraction.collectIsPressedAsState()
                    val playScale by animateFloatAsState(
                        targetValue = if (playPressed) 0.88f else 1f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                        label = "replayPlayScale"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                            .clip(CircleShape)
                            .background(c.accentBg)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null
                            ) {
                                if (!isPlaying && safeFrameIndex >= frames.lastIndex) {
                                    frameIndex = 0
                                }
                                isPlaying = !isPlaying
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            resId = if (isPlaying) R.drawable.ic_ph_pause_fill else R.drawable.ic_ph_play_fill,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = c.accentFg,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    ReplayControlButton(
                        label = "Next",
                        enabled = safeFrameIndex < frames.lastIndex,
                        onClick = {
                            isPlaying = false
                            frameIndex = (safeFrameIndex + 1).coerceAtMost(frames.lastIndex)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_caret_right_regular,
                            contentDescription = "Next",
                            tint = c.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    ReplayControlButton(
                        label = "End",
                        enabled = safeFrameIndex < frames.lastIndex,
                        onClick = {
                            isPlaying = false
                            frameIndex = frames.lastIndex
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_caret_right_regular,
                                contentDescription = "End",
                                tint = c.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(12.dp)
                                    .clip(CircleShape)
                                    .background(c.textPrimary)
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
            if (!entry.openingName.isNullOrBlank()) {
                Text(
                    text = entry.openingName,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }

            // Swipeable 3-move replay timeline bar with move rating symbols
            val sanMoves = frames.drop(1).mapNotNull { it.history.lastOrNull()?.san }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.cardBg)
                    .border(1.dp, c.border, RoundedCornerShape(22.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (sanMoves.isEmpty()) {
                    Text(
                        text = "Starting position",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.weight(1f)) {
                        val slotMin = ((maxWidth - 8.dp) / 3f).coerceAtLeast(80.dp)
                        LazyRow(
                            state = moveListState,
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(sanMoves) { idx, san ->
                                val isWhiteMove = idx % 2 == 0
                                val moveNum = idx / 2 + 1
                                val isSelected = safeFrameIndex == idx + 1
                                val rating = moveRatingsByPly[idx]
                                val chipBg by animateColorAsState(
                                    targetValue = if (isSelected) c.accentBg else Color.Transparent,
                                    animationSpec = tween(150),
                                    label = "replayChipBg"
                                )
                                val chipFg by animateColorAsState(
                                    targetValue = if (isSelected) c.accentFg else c.textPrimary,
                                    animationSpec = tween(150),
                                    label = "replayChipFg"
                                )
                                Row(
                                    modifier = Modifier
                                        .widthIn(min = slotMin)
                                        .clip(CircleShape)
                                        .background(chipBg)
                                        .clickable {
                                            isPlaying = false
                                            frameIndex = idx + 1
                                        }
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
                                        text = san,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = chipFg,
                                        softWrap = false,
                                        maxLines = 1,
                                        overflow = TextOverflow.Visible
                                    )
                                    if (rating != null) {
                                        Text(
                                            text = " ${rating.symbol}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(rating.colorHex),
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val topCaptured = if (topColor == PieceColor.WHITE) capturedInfo.first else capturedInfo.second
            val topAdv = if (topColor == PieceColor.WHITE) capturedInfo.third else -capturedInfo.third
            ReplayPlayerStrip(
                name = if (topColor == PieceColor.WHITE) entry.whitePlayer else entry.blackPlayer,
                isWhite = topColor == PieceColor.WHITE,
                isTurn = currentState.turn == topColor && safeFrameIndex < frames.lastIndex,
                captured = topCaptured,
                materialAdvantage = topAdv,
                pieceStyle = uiState.pieceStyle
            )

            ReplayEvalBar(
                evalCentipawns = currentEvalCp,
                status = currentState.status
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val boardSide = minOf(maxWidth, maxHeight)
                ChessBoardView(
                    gameState = currentState,
                    selectedSquare = null,
                    legalMoves = emptyList(),
                    hintMove = null,
                    boardTheme = uiState.boardTheme,
                    pieceStyle = uiState.pieceStyle,
                    flipped = flipped,
                    showCoordinates = uiState.showCoordinates,
                    showLegalHints = false,
                    showLastMove = uiState.showLastMove,
                    showCheckHighlight = uiState.showCheckHighlight,
                    animatePieces = false,
                    activeMoveRating = activeRating,
                    isInteractive = false,
                    onSquareTap = {},
                    onDragMove = { _, _ -> },
                    overrideBoard = currentState.board,
                    overrideLastMove = currentState.lastMove,
                    modifier = Modifier.size(boardSide)
                )
            }

            val bottomCaptured = if (bottomColor == PieceColor.WHITE) capturedInfo.first else capturedInfo.second
            val bottomAdv = if (bottomColor == PieceColor.WHITE) capturedInfo.third else -capturedInfo.third
            ReplayPlayerStrip(
                name = if (bottomColor == PieceColor.WHITE) entry.whitePlayer else entry.blackPlayer,
                isWhite = bottomColor == PieceColor.WHITE,
                isTurn = currentState.turn == bottomColor && safeFrameIndex < frames.lastIndex,
                captured = bottomCaptured,
                materialAdvantage = bottomAdv,
                pieceStyle = uiState.pieceStyle
            )
        }
    }
}

@Composable
private fun ReplayEvalBar(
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
        animationSpec = tween(durationMillis = 360, easing = SmoothDecelEasing),
        label = "replayEvalFill"
    )
    val animatedEvalCp by animateFloatAsState(
        targetValue = evalCentipawns.coerceIn(-9900, 9900).toFloat(),
        animationSpec = tween(durationMillis = 360, easing = SmoothDecelEasing),
        label = "replayEvalDigits"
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
            .padding(horizontal = 16.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E1E24))
                .border(0.75.dp, c.border, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(whiteFraction)
                    .fillMaxHeight()
                    .background(Color(0xFFF4F4F5))
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = c.textSecondary,
            modifier = Modifier.widthIn(min = 34.dp)
        )
    }
}

@Composable
private fun ReplayPlayerStrip(
    name: String,
    isWhite: Boolean,
    isTurn: Boolean,
    captured: List<PieceType>,
    materialAdvantage: Int,
    pieceStyle: PieceStyle
) {
    val c = ChessTheme.colors
    val capturedColor = if (isWhite) PieceColor.BLACK else PieceColor.WHITE
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isWhite) c.whitePieceBadgeBg else c.blackPieceBadgeBg),
            contentAlignment = Alignment.Center
        ) {
            PhosphorIcon(
                resId = if (isTurn) R.drawable.ic_ph_user_fill else R.drawable.ic_ph_user_regular,
                contentDescription = null,
                tint = if (isWhite) Color(0xFF111113) else Color(0xFFFAFAFA),
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isTurn) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isTurn) c.textPrimary else c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (materialAdvantage > 0) {
                    Text(
                        text = "+$materialAdvantage",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = c.textSecondary
                    )
                }
            }
            if (captured.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(CircleShape)
                        .background(if (capturedColor == PieceColor.WHITE) Color(0xFF27272A) else Color(0xFFE4E4E7))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy((-2).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    captured.take(12).forEach { type ->
                        ChessPieceGraphic(
                            piece = Piece(type, capturedColor),
                            style = pieceStyle,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayControlButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val c = ChessTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "replayCtrlPress"
    )
    val pressPillBg by animateColorAsState(
        targetValue = if (pressed && enabled) c.cardElevatedBg else Color.Transparent,
        animationSpec = tween(140),
        label = "replayPillBg"
    )
    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.30f)
            .clip(CircleShape)
            .background(pressPillBg)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .height(19.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            color = c.textSecondary
        )
    }
}
