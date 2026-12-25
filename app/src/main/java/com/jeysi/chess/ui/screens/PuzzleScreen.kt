package com.jeysi.chess.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessEngine
import com.jeysi.chess.engine.ChessPuzzle
import com.jeysi.chess.engine.ChessPuzzles
import com.jeysi.chess.engine.GameStatus
import com.jeysi.chess.engine.Move
import com.jeysi.chess.engine.MoveRecord
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.engine.PuzzleCategory
import com.jeysi.chess.engine.PuzzleDifficultyBand
import com.jeysi.chess.engine.PuzzleGameMode
import com.jeysi.chess.engine.Square
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.ChessBoardView
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.ProfileAvatarBadge
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.SmoothDecelEasing
import com.jeysi.chess.ui.components.pressBounce
import com.jeysi.chess.ui.components.staggeredEntrance
import com.jeysi.chess.ui.components.tactilePressScale
import com.jeysi.chess.ui.theme.ChessTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PuzzleBannerKind { NEUTRAL, CORRECT, WRONG, SOLVED }

private data class RunAttemptLog(
    val rating: Int,
    val solved: Boolean
)

private val HintAmber = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(
    uiState: ChessUiState,
    isTimerPaused: Boolean = false,
    onPuzzleSolved: (String) -> Unit,
    onDailyPuzzleSolved: (dateKey: String, puzzleId: String) -> Unit,
    onRecordRushScore: (Int) -> Unit,
    onRecordStormScore: (Int) -> Unit,
    onRecordPuzzleStreak: (Int) -> Unit,
    onMoveFeedback: (MoveRecord, GameStatus) -> Unit,
    onWrongMoveFeedback: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val allPuzzles = ChessPuzzles.all
    val todayKey = remember { ChessPuzzles.todayDateKey() }
    val todayDisplay = remember { ChessPuzzles.todayDisplayDate() }
    val dailyPuzzle = uiState.dailyPuzzle ?: remember(todayKey, allPuzzles.size) {
        ChessPuzzles.offlineDailyPuzzle(todayKey)
    }
    val isDailySolved = uiState.dailyPuzzleSolvedDate == todayKey

    var activeMode by remember { mutableStateOf<PuzzleGameMode?>(null) }
    var practiceCategory by remember { mutableStateOf<PuzzleCategory?>(null) }
    var practiceDifficulty by remember { mutableStateOf(PuzzleDifficultyBand.ALL) }
    var runSessionId by remember { mutableIntStateOf(0) }

    fun launchMode(
        mode: PuzzleGameMode,
        category: PuzzleCategory? = null,
        difficulty: PuzzleDifficultyBand = PuzzleDifficultyBand.ALL
    ) {
        if (mode == PuzzleGameMode.PRACTICE) {
            practiceCategory = category
            practiceDifficulty = difficulty
        }
        runSessionId++
        activeMode = mode
    }

    AnimatedContent(
        targetState = activeMode,
        transitionSpec = {
            fadeIn(tween(240, easing = SmoothDecelEasing)) togetherWith
                fadeOut(tween(160, easing = SmoothDecelEasing))
        },
        label = "puzzleHubArenaTransition"
    ) { mode ->
        if (mode == null) {
            PuzzleHubScreen(
                uiState = uiState,
                allPuzzles = allPuzzles,
                dailyPuzzle = dailyPuzzle,
                todayDisplay = todayDisplay,
                isDailySolved = isDailySolved,
                onLaunchMode = { m, cat -> launchMode(m, cat) },
                onOpenSettings = onOpenSettings,
                onBack = onBack
            )
        } else {
            PuzzlePlayArena(
                mode = mode,
                sessionId = runSessionId,
                initialCategory = practiceCategory,
                initialDifficulty = practiceDifficulty,
                isTimerPaused = isTimerPaused,
                uiState = uiState,
                allPuzzles = allPuzzles,
                dailyPuzzle = dailyPuzzle,
                todayKey = todayKey,
                todayDisplay = todayDisplay,
                isDailySolved = isDailySolved,
                onPuzzleSolved = onPuzzleSolved,
                onDailyPuzzleSolved = onDailyPuzzleSolved,
                onRecordRushScore = onRecordRushScore,
                onRecordStormScore = onRecordStormScore,
                onRecordPuzzleStreak = onRecordPuzzleStreak,
                onMoveFeedback = onMoveFeedback,
                onWrongMoveFeedback = onWrongMoveFeedback,
                onOpenSettings = onOpenSettings,
                onExitToHub = { activeMode = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuzzleHubScreen(
    uiState: ChessUiState,
    allPuzzles: List<ChessPuzzle>,
    dailyPuzzle: ChessPuzzle,
    todayDisplay: String,
    isDailySolved: Boolean,
    onLaunchMode: (PuzzleGameMode, PuzzleCategory?) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val scrollState = rememberScrollState()
    val showDivider by remember { derivedStateOf { scrollState.value > 8 } }
    val dividerAlpha by animateFloatAsState(
        targetValue = if (showDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "puzzleHubDivider"
    )

    val categoryStats = remember(allPuzzles, uiState.solvedPuzzleIds) {
        PuzzleCategory.entries.map { cat ->
            val items = allPuzzles.filter { it.category == cat }
            val solved = items.count { it.id in uiState.solvedPuzzleIds }
            Triple(cat, solved, items.size)
        }
    }
    val totalSolved = uiState.solvedPuzzleIds.size
    val totalCount = allPuzzles.size.coerceAtLeast(1)

    BackHandler(onBack = onBack)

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
                                text = "Puzzles",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "$totalSolved/$totalCount solved × 5 modes",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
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
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = c.divider,
                    modifier = Modifier.alpha(dividerAlpha)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DailyPuzzleHeroCard(
                dailyPuzzle = dailyPuzzle,
                todayDisplay = todayDisplay,
                isLoading = uiState.isLoadingDailyPuzzle && uiState.dailyPuzzle == null,
                isSolved = isDailySolved,
                dailyStreak = uiState.dailyPuzzleStreak,
                onClick = { onLaunchMode(PuzzleGameMode.DAILY, null) },
                modifier = Modifier.staggeredEntrance(0)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.staggeredEntrance(1)
            ) {
                Text(
                    text = "MODES",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PuzzleModeBentoCard(
                        iconRes = R.drawable.ic_ph_strategy_regular,
                        title = PuzzleGameMode.PRACTICE.title,
                        subtitle = "$totalCount puzzles × Themes",
                        footerText = "$totalSolved/$totalCount solved",
                        progress = (totalSolved.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f),
                        onClick = { onLaunchMode(PuzzleGameMode.PRACTICE, null) },
                        modifier = Modifier.weight(1f)
                    )
                    PuzzleModeBentoCard(
                        iconRes = R.drawable.ic_ph_clock_counter_clockwise_regular,
                        title = PuzzleGameMode.RUSH.title,
                        subtitle = PuzzleGameMode.RUSH.subtitle,
                        footerText = if (uiState.bestRushScore > 0) "Best ${uiState.bestRushScore}" else "No record yet",
                        progress = null,
                        onClick = { onLaunchMode(PuzzleGameMode.RUSH, null) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PuzzleModeBentoCard(
                        iconRes = R.drawable.ic_ph_play_fill,
                        title = PuzzleGameMode.STORM.title,
                        subtitle = "3 min × +3s combo",
                        footerText = if (uiState.bestStormScore > 0) "Best ${uiState.bestStormScore}" else "No record yet",
                        progress = null,
                        onClick = { onLaunchMode(PuzzleGameMode.STORM, null) },
                        modifier = Modifier.weight(1f)
                    )
                    PuzzleModeBentoCard(
                        iconRes = R.drawable.ic_ph_trophy_fill,
                        title = PuzzleGameMode.STREAK.title,
                        subtitle = PuzzleGameMode.STREAK.subtitle,
                        footerText = if (uiState.bestPuzzleStreak > 0) "Best ${uiState.bestPuzzleStreak}" else "No record yet",
                        progress = null,
                        onClick = { onLaunchMode(PuzzleGameMode.STREAK, null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.staggeredEntrance(2)
            ) {
                Text(
                    text = "PRACTICE BY THEME",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )

                categoryStats.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (cat, solved, count) ->
                            ThemeBentoCard(
                                category = cat,
                                solved = solved,
                                total = count,
                                onClick = { onLaunchMode(PuzzleGameMode.PRACTICE, cat) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DailyPuzzleHeroCard(
    dailyPuzzle: ChessPuzzle,
    todayDisplay: String,
    isLoading: Boolean,
    isSolved: Boolean,
    dailyStreak: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val initialTurn = remember(dailyPuzzle.id, dailyPuzzle.fen, dailyPuzzle.setupUci) {
        ChessPuzzles.initialStateFor(dailyPuzzle).turn
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(pressedScale = 0.985f, onClick = onClick)
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, c.border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.accentBg),
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_sun_fill,
                    contentDescription = "Daily Puzzle",
                    tint = c.accentFg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Daily Puzzle",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    if (dailyStreak > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.cardElevatedBg)
                                .border(1.dp, c.border, CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${dailyStreak}d streak",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = c.textSecondary
                            )
                        }
                    }
                }
                Text(
                    text = if (isLoading) {
                        "$todayDisplay × Loading..."
                    } else {
                        val src = if (dailyPuzzle.isLiveDaily) "Live" else "Offline"
                        "$todayDisplay × $src"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
            if (isSolved) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.turnBadgeBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_check_regular,
                        contentDescription = "Solved",
                        tint = c.turnBadgeText,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Solved",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.turnBadgeText
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.accentBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Play",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accentFg
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.cardElevatedBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${dailyPuzzle.category.label} × ${if (initialTurn == PieceColor.WHITE) "White" else "Black"} to move",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            DifficultyBarsBadge(rating = dailyPuzzle.rating, compact = true)
        }
    }
}

@Composable
private fun PuzzleModeBentoCard(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    footerText: String,
    progress: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .height(136.dp)
            .tactilePressScale(pressedScale = 0.975f, onClick = onClick)
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, c.border, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.cardElevatedBg)
                .border(1.dp, c.border, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            PhosphorIcon(
                resId = iconRes,
                contentDescription = title,
                tint = c.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (progress != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(c.divider)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(c.textPrimary)
                    )
                }
            }
            Text(
                text = footerText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ThemeBentoCard(
    category: PuzzleCategory,
    solved: Int,
    total: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val frac = if (total > 0) (solved.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .tactilePressScale(pressedScale = 0.975f, onClick = onClick)
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, c.border, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = category.shortLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$solved/$total",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = c.textSecondary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(c.divider)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (solved == total && total > 0) c.turnDot else c.textPrimary)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuzzlePlayArena(
    mode: PuzzleGameMode,
    sessionId: Int,
    initialCategory: PuzzleCategory?,
    initialDifficulty: PuzzleDifficultyBand,
    isTimerPaused: Boolean,
    uiState: ChessUiState,
    allPuzzles: List<ChessPuzzle>,
    dailyPuzzle: ChessPuzzle,
    todayKey: String,
    todayDisplay: String,
    isDailySolved: Boolean,
    onPuzzleSolved: (String) -> Unit,
    onDailyPuzzleSolved: (dateKey: String, puzzleId: String) -> Unit,
    onRecordRushScore: (Int) -> Unit,
    onRecordStormScore: (Int) -> Unit,
    onRecordPuzzleStreak: (Int) -> Unit,
    onMoveFeedback: (MoveRecord, GameStatus) -> Unit,
    onWrongMoveFeedback: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToHub: () -> Unit
) {
    val c = ChessTheme.colors
    val scope = rememberCoroutineScope()
    val wrongShakePx = remember { Animatable(0f) }
    val wrongFlashAlpha = remember { Animatable(0f) }
    val solveFlashAlpha = remember { Animatable(0f) }
    var replyJob by remember { mutableStateOf<Job?>(null) }
    var advanceJob by remember { mutableStateOf<Job?>(null) }

    var localRunId by remember(mode, sessionId) { mutableIntStateOf(0) }
    val runKey = "${mode.name}_${sessionId}_$localRunId"

    // Practice filters
    var selectedCategory by remember(mode, sessionId) { mutableStateOf(initialCategory) }
    var selectedDifficulty by remember(mode, sessionId) { mutableStateOf(initialDifficulty) }
    var unsolvedOnly by remember(mode, sessionId) { mutableStateOf(false) }
    val practiceList = remember(allPuzzles, selectedCategory, selectedDifficulty) {
        allPuzzles.filter { p ->
            (selectedCategory == null || p.category == selectedCategory) &&
                selectedDifficulty.matches(p.rating)
        }.ifEmpty { allPuzzles }
    }
    var practiceIndex by remember(mode, sessionId, selectedCategory, selectedDifficulty) {
        val firstUnsolved = practiceList.indexOfFirst { it.id !in uiState.solvedPuzzleIds }
        mutableIntStateOf(if (firstUnsolved >= 0) firstUnsolved else 0)
    }

    // Rush / Storm / Streak run state
    val isTimedRun = mode == PuzzleGameMode.RUSH || mode == PuzzleGameMode.STORM
    val isArcadeRun = isTimedRun || mode == PuzzleGameMode.STREAK
    var runQueue by remember(runKey) {
        mutableStateOf(if (isArcadeRun) ChessPuzzles.buildRampedQueue(startEasy = true) else emptyList())
    }
    var runQueueIndex by remember(runKey) { mutableIntStateOf(0) }
    var runScore by remember(runKey) { mutableIntStateOf(0) }
    var runCorrectMoves by remember(runKey) { mutableIntStateOf(0) }
    var runWrongMoves by remember(runKey) { mutableIntStateOf(0) }
    var runHistory by remember(runKey) { mutableStateOf<List<RunAttemptLog>>(emptyList()) }
    var rushStrikes by remember(runKey) { mutableIntStateOf(0) }
    var stormCombo by remember(runKey) { mutableIntStateOf(0) }
    var stormMaxCombo by remember(runKey) { mutableIntStateOf(0) }
    var stormDeltaBadge by remember(runKey) { mutableStateOf<Pair<String, Boolean>?>(null) }
    var streakSkipsLeft by remember(runKey) { mutableIntStateOf(1) }
    var remainingSeconds by remember(runKey) { mutableIntStateOf(180) }
    var isRunFinished by remember(runKey) { mutableStateOf(false) }
    var isNewBest by remember(runKey) { mutableStateOf(false) }

    val safePracticeIndex = practiceIndex.coerceIn(0, (practiceList.size - 1).coerceAtLeast(0))
    val currentPuzzle: ChessPuzzle = when (mode) {
        PuzzleGameMode.DAILY -> dailyPuzzle
        PuzzleGameMode.PRACTICE -> practiceList[safePracticeIndex]
        PuzzleGameMode.RUSH, PuzzleGameMode.STORM, PuzzleGameMode.STREAK -> {
            if (runQueue.isEmpty()) allPuzzles.first()
            else runQueue[runQueueIndex % runQueue.size]
        }
    }

    val puzzleKey = "${runKey}_${currentPuzzle.id}_$runQueueIndex"

    LaunchedEffect(puzzleKey) {
        replyJob?.cancel()
        replyJob = null
        advanceJob?.cancel()
        advanceJob = null
    }

    val initialState = remember(puzzleKey) { ChessPuzzles.initialStateFor(currentPuzzle) }
    val solverColor = initialState.turn
    val totalPlayerMoves = remember(currentPuzzle.id, currentPuzzle.solutionUci.size) {
        ((currentPuzzle.solutionUci.size + 1) / 2).coerceAtLeast(1)
    }

    var gameState by remember(puzzleKey) { mutableStateOf(initialState) }
    var stepIndex by remember(puzzleKey) { mutableIntStateOf(0) }
    var playedSanTrail by remember(puzzleKey) { mutableStateOf<List<String>>(emptyList()) }
    var selectedSquare by remember(puzzleKey) { mutableStateOf<Square?>(null) }
    var legalMoves by remember(puzzleKey) { mutableStateOf<List<Move>>(emptyList()) }
    var hintMove by remember(puzzleKey) { mutableStateOf<Move?>(null) }
    var showHintText by remember(puzzleKey) { mutableStateOf(false) }
    var isOpponentReplying by remember(puzzleKey) { mutableStateOf(false) }
    var pendingPromotion by remember(puzzleKey) { mutableStateOf<Pair<Square, Square>?>(null) }
    var bannerKind by remember(puzzleKey) { mutableStateOf(PuzzleBannerKind.NEUTRAL) }
    var bannerText by remember(puzzleKey) {
        mutableStateOf("${if (solverColor == PieceColor.WHITE) "White" else "Black"} to move")
    }
    var showPuzzleListSheet by remember { mutableStateOf(false) }

    val completedPlayerMoves = remember(stepIndex, bannerKind, totalPlayerMoves) {
        if (bannerKind == PuzzleBannerKind.SOLVED) totalPlayerMoves
        else ((stepIndex + 1) / 2).coerceIn(0, totalPlayerMoves)
    }

    fun finishArcadeRun() {
        if (isRunFinished) return
        replyJob?.cancel()
        advanceJob?.cancel()
        isOpponentReplying = false
        pendingPromotion = null
        isRunFinished = true
        when (mode) {
            PuzzleGameMode.RUSH -> {
                isNewBest = runScore > uiState.bestRushScore && runScore > 0
                onRecordRushScore(runScore)
            }
            PuzzleGameMode.STORM -> {
                isNewBest = runScore > uiState.bestStormScore && runScore > 0
                onRecordStormScore(runScore)
            }
            PuzzleGameMode.STREAK -> {
                isNewBest = runScore > uiState.bestPuzzleStreak && runScore > 0
                onRecordPuzzleStreak(runScore)
            }
            else -> Unit
        }
    }

    fun exitCleanly() {
        replyJob?.cancel()
        advanceJob?.cancel()
        if (isArcadeRun && !isRunFinished && runScore > 0) {
            when (mode) {
                PuzzleGameMode.RUSH -> onRecordRushScore(runScore)
                PuzzleGameMode.STORM -> onRecordStormScore(runScore)
                PuzzleGameMode.STREAK -> onRecordPuzzleStreak(runScore)
                else -> Unit
            }
        }
        onExitToHub()
    }

    val pausedTimerState by rememberUpdatedState(isTimerPaused)
    LaunchedEffect(runKey, isTimedRun, isRunFinished) {
        if (!isTimedRun || isRunFinished) return@LaunchedEffect
        var lastTick = SystemClock.elapsedRealtime()
        var accumMs = 0L
        while (remainingSeconds > 0 && !isRunFinished) {
            delay(200L)
            val now = SystemClock.elapsedRealtime()
            val delta = now - lastTick
            lastTick = now
            if (isRunFinished) break
            if (pausedTimerState) continue
            accumMs += delta
            if (accumMs >= 1000L) {
                val secsElapsed = (accumMs / 1000L).toInt()
                accumMs %= 1000L
                remainingSeconds = (remainingSeconds - secsElapsed).coerceAtLeast(0)
                if (remainingSeconds <= 0) {
                    finishArcadeRun()
                    break
                }
            }
        }
    }

    LaunchedEffect(stormDeltaBadge) {
        if (stormDeltaBadge != null) {
            delay(900L)
            stormDeltaBadge = null
        }
    }

    fun resetCurrentPuzzle() {
        replyJob?.cancel()
        advanceJob?.cancel()
        replyJob = null
        advanceJob = null
        gameState = initialState
        stepIndex = 0
        playedSanTrail = emptyList()
        selectedSquare = null
        legalMoves = emptyList()
        hintMove = null
        showHintText = false
        isOpponentReplying = false
        pendingPromotion = null
        bannerKind = PuzzleBannerKind.NEUTRAL
        bannerText = "${if (solverColor == PieceColor.WHITE) "White" else "Black"} to move"
    }

    fun advanceArcadePuzzle(delayMs: Long) {
        val activeKey = puzzleKey
        advanceJob?.cancel()
        advanceJob = scope.launch {
            delay(delayMs)
            if (puzzleKey != activeKey || isRunFinished) return@launch
            if (runQueue.isNotEmpty() && runQueueIndex + 1 >= runQueue.size) {
                runQueue = ChessPuzzles.buildRampedQueue(startEasy = false)
                runQueueIndex = 0
            } else {
                runQueueIndex++
            }
        }
    }

    fun triggerWrongEffects() {
        onWrongMoveFeedback()
        scope.launch {
            wrongFlashAlpha.snapTo(0.28f)
            wrongFlashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 320))
        }
        scope.launch {
            val steps = listOf(-10f, 9f, -6.5f, 4.5f, -2f, 0f)
            for (dx in steps) {
                wrongShakePx.animateTo(dx, animationSpec = tween(durationMillis = 34))
            }
        }
    }

    fun triggerSolveFlash() {
        scope.launch {
            solveFlashAlpha.snapTo(0.22f)
            solveFlashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 420))
        }
    }

    fun tryPlayerMove(from: Square, to: Square, chosenPromotion: PieceType? = null) {
        if (isOpponentReplying || bannerKind == PuzzleBannerKind.SOLVED || isRunFinished) return
        val expectedUci = currentPuzzle.solutionUci.getOrNull(stepIndex) ?: return
        val expectedMove = ChessPuzzles.parseUciMove(gameState, expectedUci)

        val candidates = ChessEngine.legalMovesFrom(gameState, from).filter { it.to == to }
        if (candidates.isEmpty()) return

        if (chosenPromotion == null && candidates.size > 1 && candidates.any { it.promotion != null }) {
            pendingPromotion = from to to
            return
        }

        val playerMove = if (chosenPromotion != null) {
            candidates.firstOrNull { it.promotion == chosenPromotion } ?: return
        } else {
            candidates.first()
        }

        val matchesExpected = expectedMove != null &&
            playerMove.from == expectedMove.from &&
            playerMove.to == expectedMove.to &&
            playerMove.promotion == expectedMove.promotion

        val next = ChessEngine.applyMove(gameState, playerMove)
        val isImmediateMate = next.status is GameStatus.Checkmate

        if (matchesExpected || isImmediateMate) {
            gameState = next
            selectedSquare = null
            legalMoves = emptyList()
            hintMove = null
            showHintText = false
            pendingPromotion = null
            runCorrectMoves++
            next.history.lastOrNull()?.let { rec ->
                playedSanTrail = playedSanTrail + rec.san
                onMoveFeedback(rec, next.status)
            }

            val nextStep = stepIndex + 1
            if (isImmediateMate || nextStep >= currentPuzzle.solutionUci.size) {
                stepIndex = currentPuzzle.solutionUci.size
                bannerKind = PuzzleBannerKind.SOLVED
                triggerSolveFlash()
                when (mode) {
                    PuzzleGameMode.PRACTICE -> {
                        bannerText = if (isImmediateMate) "Checkmate! Solved" else "Puzzle Solved!"
                        onPuzzleSolved(currentPuzzle.id)
                    }
                    PuzzleGameMode.DAILY -> {
                        bannerText = if (isImmediateMate) "Checkmate! Daily solved" else "Daily Puzzle solved!"
                        onDailyPuzzleSolved(todayKey, currentPuzzle.id)
                    }
                    PuzzleGameMode.RUSH -> {
                        runScore++
                        runHistory = runHistory + RunAttemptLog(currentPuzzle.rating, solved = true)
                        bannerText = "Solved! Score $runScore"
                        onPuzzleSolved(currentPuzzle.id)
                        advanceArcadePuzzle(360L)
                    }
                    PuzzleGameMode.STORM -> {
                        runScore++
                        stormCombo++
                        if (stormCombo > stormMaxCombo) stormMaxCombo = stormCombo
                        runHistory = runHistory + RunAttemptLog(currentPuzzle.rating, solved = true)
                        onPuzzleSolved(currentPuzzle.id)
                        if (stormCombo % 5 == 0) {
                            remainingSeconds += 3
                            stormDeltaBadge = "+3s" to true
                            bannerText = "Combo ×$stormCombo! +3s bonus"
                        } else {
                            bannerText = "Solved! Combo ×$stormCombo"
                        }
                        advanceArcadePuzzle(300L)
                    }
                    PuzzleGameMode.STREAK -> {
                        runScore++
                        runHistory = runHistory + RunAttemptLog(currentPuzzle.rating, solved = true)
                        bannerText = "Streak $runScore!"
                        onPuzzleSolved(currentPuzzle.id)
                        advanceArcadePuzzle(380L)
                    }
                }
            } else {
                stepIndex = nextStep
                bannerKind = PuzzleBannerKind.CORRECT
                bannerText = "Great move — keep going"
                isOpponentReplying = true
                val activeKey = puzzleKey
                val replyDelayMs = if (isTimedRun) 250L else 380L
                replyJob?.cancel()
                replyJob = scope.launch {
                    delay(replyDelayMs)
                    if (puzzleKey != activeKey || isRunFinished) return@launch
                    val replyUci = currentPuzzle.solutionUci.getOrNull(nextStep)
                    val replyMove = replyUci?.let { ChessPuzzles.parseUciMove(gameState, it) }
                    if (replyMove != null) {
                        val afterReply = ChessEngine.applyMove(gameState, replyMove)
                        gameState = afterReply
                        stepIndex = nextStep + 1
                        afterReply.history.lastOrNull()?.let { rec ->
                            playedSanTrail = playedSanTrail + rec.san
                            onMoveFeedback(rec, afterReply.status)
                        }
                    }
                    isOpponentReplying = false
                }
            }
        } else {
            selectedSquare = null
            legalMoves = emptyList()
            pendingPromotion = null
            runWrongMoves++
            bannerKind = PuzzleBannerKind.WRONG
            triggerWrongEffects()

            when (mode) {
                PuzzleGameMode.PRACTICE, PuzzleGameMode.DAILY -> {
                    bannerText = "Not quite — try again"
                }
                PuzzleGameMode.RUSH -> {
                    rushStrikes++
                    runHistory = runHistory + RunAttemptLog(currentPuzzle.rating, solved = false)
                    if (rushStrikes >= 3) {
                        bannerText = "3 strikes — Run over"
                        finishArcadeRun()
                    } else {
                        isOpponentReplying = true
                        bannerText = "Strike $rushStrikes of 3"
                        advanceArcadePuzzle(520L)
                    }
                }
                PuzzleGameMode.STORM -> {
                    stormCombo = 0
                    remainingSeconds = (remainingSeconds - 5).coerceAtLeast(0)
                    stormDeltaBadge = "-5s" to false
                    runHistory = runHistory + RunAttemptLog(currentPuzzle.rating, solved = false)
                    if (remainingSeconds <= 0) {
                        bannerText = "Time's up!"
                        finishArcadeRun()
                    } else {
                        isOpponentReplying = true
                        bannerText = "Wrong move × -5s"
                        advanceArcadePuzzle(400L)
                    }
                }
                PuzzleGameMode.STREAK -> {
                    runHistory = runHistory + RunAttemptLog(currentPuzzle.rating, solved = false)
                    bannerText = "Streak ended at $runScore"
                    finishArcadeRun()
                }
            }
        }
    }

    BackHandler { exitCleanly() }

    val topTitle = when (mode) {
        PuzzleGameMode.DAILY -> "Daily Puzzle"
        PuzzleGameMode.PRACTICE -> "${safePracticeIndex + 1}. ${currentPuzzle.title}"
        PuzzleGameMode.RUSH -> "Puzzle Rush"
        PuzzleGameMode.STORM -> "Puzzle Storm"
        PuzzleGameMode.STREAK -> "Puzzle Streak"
    }
    val topSubtitle = when (mode) {
        PuzzleGameMode.DAILY -> {
            val tag = if (currentPuzzle.isLiveDaily) "Live" else "Offline"
            val doneTag = if (isDailySolved) " × Solved" else ""
            "$todayDisplay × $tag$doneTag"
        }
        PuzzleGameMode.PRACTICE -> {
            val catTag = selectedCategory?.shortLabel ?: currentPuzzle.category.shortLabel
            "$catTag × ${uiState.solvedPuzzleIds.size}/${allPuzzles.size} solved"
        }
        PuzzleGameMode.RUSH, PuzzleGameMode.STORM, PuzzleGameMode.STREAK -> {
            "${currentPuzzle.title} × ${currentPuzzle.category.shortLabel}"
        }
    }

    val bestRecord = when (mode) {
        PuzzleGameMode.RUSH -> maxOf(uiState.bestRushScore, runScore)
        PuzzleGameMode.STORM -> maxOf(uiState.bestStormScore, runScore)
        PuzzleGameMode.STREAK -> maxOf(uiState.bestPuzzleStreak, runScore)
        else -> 0
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                                text = topTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topSubtitle,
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
                            contentDescription = "Back to Modes",
                            onClick = { exitCleanly() },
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
                        targetState = (mode == PuzzleGameMode.PRACTICE || mode == PuzzleGameMode.DAILY) &&
                            bannerKind == PuzzleBannerKind.SOLVED,
                        transitionSpec = {
                            (fadeIn(tween(220, easing = SmoothDecelEasing)) +
                                slideInVertically(tween(220, easing = SmoothDecelEasing)) { it / 5 })
                                .togetherWith(fadeOut(tween(150)))
                        },
                        label = "puzzleArenaBottomBar"
                    ) { showSolvedCta ->
                        if (showSolvedCta) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { resetCurrentPuzzle() },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, c.border),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    PhosphorIcon(
                                        resId = R.drawable.ic_ph_arrows_clockwise_regular,
                                        contentDescription = "Retry",
                                        tint = c.textPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Retry", fontWeight = FontWeight.Medium)
                                }
                                val nextInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        if (mode == PuzzleGameMode.DAILY) {
                                            exitCleanly()
                                        } else {
                                            practiceIndex = (safePracticeIndex + 1) % practiceList.size
                                        }
                                    },
                                    interactionSource = nextInteraction,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.accentBg,
                                        contentColor = c.accentFg
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .pressBounce(nextInteraction)
                                ) {
                                    Text(
                                        text = if (mode == PuzzleGameMode.DAILY) "Back to Modes" else "Next Puzzle",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (mode == PuzzleGameMode.PRACTICE) {
                                        Spacer(Modifier.width(6.dp))
                                        PhosphorIcon(
                                            resId = R.drawable.ic_ph_caret_right_regular,
                                            contentDescription = null,
                                            tint = c.accentFg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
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
                                when (mode) {
                                    PuzzleGameMode.PRACTICE -> {
                                        PuzzleToolbarButton(
                                            iconRes = if (hintMove != null) R.drawable.ic_ph_lightbulb_fill else R.drawable.ic_ph_lightbulb_regular,
                                            label = "Hint",
                                            tint = HintAmber,
                                            onClick = {
                                                val expectedUci = currentPuzzle.solutionUci.getOrNull(stepIndex)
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
                                            label = "Browse",
                                            onClick = { showPuzzleListSheet = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                        PuzzleToolbarButton(
                                            iconRes = R.drawable.ic_ph_caret_right_regular,
                                            label = "Skip",
                                            onClick = {
                                                practiceIndex = (safePracticeIndex + 1) % practiceList.size
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    PuzzleGameMode.DAILY -> {
                                        PuzzleToolbarButton(
                                            iconRes = if (hintMove != null) R.drawable.ic_ph_lightbulb_fill else R.drawable.ic_ph_lightbulb_regular,
                                            label = "Hint",
                                            tint = HintAmber,
                                            onClick = {
                                                val expectedUci = currentPuzzle.solutionUci.getOrNull(stepIndex)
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
                                            label = "Modes",
                                            onClick = { exitCleanly() },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    PuzzleGameMode.RUSH, PuzzleGameMode.STORM -> {
                                        PuzzleToolbarButton(
                                            iconRes = R.drawable.ic_ph_arrows_clockwise_regular,
                                            label = "Restart",
                                            onClick = { localRunId++ },
                                            modifier = Modifier.weight(1f)
                                        )
                                        PuzzleToolbarButton(
                                            iconRes = R.drawable.ic_ph_flag_regular,
                                            label = "End Run",
                                            tint = c.danger,
                                            onClick = { finishArcadeRun() },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    PuzzleGameMode.STREAK -> {
                                        val canSkip = streakSkipsLeft > 0 && !isOpponentReplying && !isRunFinished
                                        PuzzleToolbarButton(
                                            iconRes = R.drawable.ic_ph_caret_right_regular,
                                            label = if (streakSkipsLeft > 0) "Skip (1)" else "No Skips",
                                            enabled = canSkip,
                                            onClick = {
                                                if (canSkip) {
                                                    streakSkipsLeft--
                                                    runQueueIndex++
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        PuzzleToolbarButton(
                                            iconRes = R.drawable.ic_ph_flag_regular,
                                            label = "End Run",
                                            tint = c.danger,
                                            onClick = { finishArcadeRun() },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header Card (mode-tailored)
                if (isArcadeRun) {
                    ArcadeHeaderCard(
                        mode = mode,
                        solverColor = solverColor,
                        uiState = uiState,
                        remainingSeconds = remainingSeconds,
                        score = runScore,
                        strikes = rushStrikes,
                        combo = stormCombo,
                        deltaBadge = stormDeltaBadge,
                        skipsLeft = streakSkipsLeft,
                        puzzle = currentPuzzle
                    )
                } else {
                    StandardPuzzleHeaderCard(
                        puzzle = currentPuzzle,
                        solverColor = solverColor,
                        bannerKind = bannerKind,
                        bannerText = bannerText,
                        alreadySolved = currentPuzzle.id in uiState.solvedPuzzleIds,
                        uiState = uiState
                    )
                }

                // Centered Sharp Edge-to-Edge Chess Board
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 4.dp),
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
                            isInteractive = !isOpponentReplying && bannerKind != PuzzleBannerKind.SOLVED && !isRunFinished,
                            overrideLastMove = ChessPuzzles.lastMoveHighlightFor(currentPuzzle, gameState),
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
                        if (solveFlashAlpha.value > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(c.turnDot.copy(alpha = solveFlashAlpha.value))
                            )
                        }
                    }
                }

                // Bottom Context Strip (fills lower balance cleanly above pill bar)
                if (isArcadeRun) {
                    ArcadeRunTickerCard(
                        bannerKind = bannerKind,
                        bannerText = bannerText,
                        runHistory = runHistory,
                        bestScore = bestRecord
                    )
                } else {
                    SolverProgressCard(
                        uiState = uiState,
                        completedMoves = completedPlayerMoves,
                        totalMoves = totalPlayerMoves,
                        playedSanTrail = playedSanTrail,
                        bannerKind = bannerKind,
                        showHintText = showHintText,
                        hintText = currentPuzzle.hintText
                    )
                }
            }
        }

        // Run Summary Overlay for Rush / Storm / Streak
        AnimatedVisibility(
            visible = isArcadeRun && isRunFinished,
            enter = fadeIn(tween(200)) + scaleIn(tween(240, easing = SmoothDecelEasing), initialScale = 0.94f),
            exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.96f)
        ) {
            val totalMoves = (runCorrectMoves + runWrongMoves).coerceAtLeast(1)
            val accuracyPct = (runCorrectMoves * 100) / totalMoves

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                contentAlignment = Alignment.Center
            ) {
                val cardShape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clip(cardShape)
                        .background(c.cardBg)
                        .border(1.dp, c.border, cardShape)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.accentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_trophy_fill,
                            contentDescription = "Run Complete",
                            tint = c.accentFg,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isNewBest) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.turnBadgeBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "New Best!",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.turnBadgeText
                                )
                            }
                        }
                        Text(
                            text = when (mode) {
                                PuzzleGameMode.RUSH -> "Puzzle Rush Complete"
                                PuzzleGameMode.STORM -> "Puzzle Storm Complete"
                                PuzzleGameMode.STREAK -> "Puzzle Streak Ended"
                                else -> "Run Complete"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatTile(
                            label = if (mode == PuzzleGameMode.STREAK) "Streak" else "Score",
                            value = "$runScore",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Best",
                            value = "$bestRecord",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = if (mode == PuzzleGameMode.STORM) "Max Combo" else "Accuracy",
                            value = if (mode == PuzzleGameMode.STORM) "×$stormMaxCombo" else "$accuracyPct%",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exitCleanly() },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Modes", fontWeight = FontWeight.SemiBold)
                        }
                        val replayInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { localRunId++ },
                            interactionSource = replayInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accentBg,
                                contentColor = c.accentFg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressBounce(replayInteraction)
                        ) {
                            Text("Play Again", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // Promotion picker dialog (supports underpromotion tactics)
    val promoPair = pendingPromotion
    if (promoPair != null) {
        AlertDialog(
            onDismissRequest = { pendingPromotion = null },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Promote Pawn", fontWeight = FontWeight.SemiBold) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val promoBg = if (gameState.turn == PieceColor.WHITE) {
                        uiState.boardTheme.darkSquare
                    } else {
                        uiState.boardTheme.lightSquare
                    }
                    PieceType.promotionChoices.forEach { choice ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = promoBg,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier
                                .size(58.dp)
                                .clickable {
                                    val (pFrom, pTo) = promoPair
                                    pendingPromotion = null
                                    tryPlayerMove(pFrom, pTo, chosenPromotion = choice)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                ChessPieceGraphic(
                                    piece = Piece(choice, gameState.turn),
                                    style = uiState.pieceStyle,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Practice Browse & Filter Bottom Sheet
    if (showPuzzleListSheet && mode == PuzzleGameMode.PRACTICE) {
        val visibleSheetEntries = remember(practiceList, unsolvedOnly, uiState.solvedPuzzleIds) {
            practiceList.mapIndexedNotNull { idx, item ->
                if (!unsolvedOnly || item.id !in uiState.solvedPuzzleIds) idx to item else null
            }
        }
        SmoothBottomSheet(
            title = "Puzzles (${visibleSheetEntries.size})",
            onDismiss = { showPuzzleListSheet = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    item {
                        FilterPillChip(
                            label = "All",
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null }
                        )
                    }
                    items(PuzzleCategory.entries) { cat ->
                        FilterPillChip(
                            label = cat.shortLabel,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    item {
                        FilterPillChip(
                            label = "Unsolved",
                            selected = unsolvedOnly,
                            onClick = { unsolvedOnly = !unsolvedOnly }
                        )
                    }
                    items(PuzzleDifficultyBand.entries) { band ->
                        FilterPillChip(
                            label = band.label,
                            selected = selectedDifficulty == band,
                            onClick = { selectedDifficulty = band }
                        )
                    }
                }

                val containerShape = RoundedCornerShape(18.dp)
                if (visibleSheetEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(containerShape)
                            .background(c.screenBg)
                            .border(1.dp, c.border, containerShape)
                            .padding(vertical = 32.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "All puzzles in this filter are solved!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .clip(containerShape)
                            .background(c.screenBg)
                            .border(1.dp, c.border, containerShape)
                    ) {
                        itemsIndexed(
                            items = visibleSheetEntries,
                            key = { _, pair -> pair.second.id }
                        ) { rowIdx, (origIdx, item) ->
                            val isSolved = item.id in uiState.solvedPuzzleIds
                            val isCurrent = origIdx == safePracticeIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isCurrent) c.cardSelectedBg else c.screenBg)
                                    .clickable {
                                        practiceIndex = origIdx
                                        showPuzzleListSheet = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${origIdx + 1}. ${item.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.category.label} × ${item.rating} (${ChessPuzzles.difficultyLabel(item.rating)})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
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
                            if (rowIdx < visibleSheetEntries.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardPuzzleHeaderCard(
    puzzle: ChessPuzzle,
    solverColor: PieceColor,
    bannerKind: PuzzleBannerKind,
    bannerText: String,
    alreadySolved: Boolean,
    uiState: ChessUiState
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(18.dp)

    val cardBg by animateColorAsState(
        targetValue = when (bannerKind) {
            PuzzleBannerKind.SOLVED -> c.turnBadgeBg
            PuzzleBannerKind.WRONG -> c.dangerBg
            else -> c.cardBg
        },
        animationSpec = tween(220),
        label = "stdHeaderBg"
    )
    val cardBorder by animateColorAsState(
        targetValue = when (bannerKind) {
            PuzzleBannerKind.SOLVED -> c.turnDot.copy(alpha = 0.45f)
            PuzzleBannerKind.WRONG -> c.danger.copy(alpha = 0.45f)
            else -> c.border
        },
        animationSpec = tween(220),
        label = "stdHeaderBorder"
    )
    val headlineColor by animateColorAsState(
        targetValue = when (bannerKind) {
            PuzzleBannerKind.SOLVED, PuzzleBannerKind.CORRECT -> c.turnBadgeText
            PuzzleBannerKind.WRONG -> c.dangerFg
            PuzzleBannerKind.NEUTRAL -> c.textPrimary
        },
        animationSpec = tween(200),
        label = "stdHeadlineFg"
    )
    val badgeSquareBg = if (solverColor == PieceColor.WHITE) {
        uiState.boardTheme.darkSquare
    } else {
        uiState.boardTheme.lightSquare
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, cardBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Side-to-move King emblem (or checkmark when solved)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (bannerKind == PuzzleBannerKind.SOLVED) c.turnDot else badgeSquareBg)
                .border(1.dp, c.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bannerKind == PuzzleBannerKind.SOLVED) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_check_regular,
                    contentDescription = "Solved",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                ChessPieceGraphic(
                    piece = Piece(PieceType.KING, solverColor),
                    style = uiState.pieceStyle,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AnimatedContent(
                targetState = bannerText,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "stdBannerText"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = headlineColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${puzzle.category.label} × ${ChessPuzzles.difficultyLabel(puzzle.rating)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (alreadySolved && bannerKind != PuzzleBannerKind.SOLVED) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_check_regular,
                        contentDescription = "Previously Solved",
                        tint = c.turnDot,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        DifficultyBarsBadge(rating = puzzle.rating, compact = false)
    }
}

@Composable
private fun ArcadeHeaderCard(
    mode: PuzzleGameMode,
    solverColor: PieceColor,
    uiState: ChessUiState,
    remainingSeconds: Int,
    score: Int,
    strikes: Int,
    combo: Int,
    deltaBadge: Pair<String, Boolean>?,
    skipsLeft: Int,
    puzzle: ChessPuzzle
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val isTimed = mode == PuzzleGameMode.RUSH || mode == PuzzleGameMode.STORM
    val lowTime = isTimed && remainingSeconds <= 20
    val timeFraction by animateFloatAsState(
        targetValue = (remainingSeconds / 180f).coerceIn(0f, 1f),
        animationSpec = tween(300),
        label = "arcadeTimeBar"
    )
    val badgeSquareBg = if (solverColor == PieceColor.WHITE) {
        uiState.boardTheme.darkSquare
    } else {
        uiState.boardTheme.lightSquare
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, if (lowTime) c.danger.copy(alpha = 0.55f) else c.border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Side-to-move King mini tile
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeSquareBg)
                    .border(1.dp, c.border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                ChessPieceGraphic(
                    piece = Piece(PieceType.KING, solverColor),
                    style = uiState.pieceStyle,
                    modifier = Modifier.fillMaxSize()
                )
            }

            when (mode) {
                PuzzleGameMode.RUSH -> {
                    // Countdown Pill
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (lowTime) c.dangerBg else c.cardElevatedBg)
                            .border(1.dp, if (lowTime) c.danger else c.border, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_clock_counter_clockwise_regular,
                            contentDescription = "Time",
                            tint = if (lowTime) c.dangerFg else c.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatCountdown(remainingSeconds),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = if (lowTime) c.dangerFg else c.textPrimary
                        )
                    }

                    Text(
                        text = "$score",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(3) { idx ->
                            val struck = idx < strikes
                            val strikeScale by animateFloatAsState(
                                targetValue = if (struck) 1.06f else 1f,
                                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                                label = "strikeScale$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        scaleX = strikeScale
                                        scaleY = strikeScale
                                    }
                                    .clip(CircleShape)
                                    .background(if (struck) c.dangerBg else c.cardElevatedBg)
                                    .border(1.dp, if (struck) c.danger else c.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                PhosphorIcon(
                                    resId = R.drawable.ic_ph_x_regular,
                                    contentDescription = if (struck) "Strike" else "Remaining",
                                    tint = if (struck) c.dangerFg else c.textMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }

                PuzzleGameMode.STORM -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (lowTime) c.dangerBg else c.cardElevatedBg)
                                .border(1.dp, if (lowTime) c.danger else c.border, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = formatCountdown(remainingSeconds),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (lowTime) c.dangerFg else c.textPrimary
                            )
                        }
                        if (deltaBadge != null) {
                            val (deltaText, isPositive) = deltaBadge
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isPositive) c.turnBadgeBg else c.dangerBg)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = deltaText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPositive) c.turnBadgeText else c.dangerFg
                                )
                            }
                        }
                    }

                    Text(
                        text = "$score",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )

                    // Combo Pill + 5-segment progress toward next +3s bonus
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Combo ×$combo",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = if (combo >= 5) c.turnDot else c.textSecondary
                        )
                        val filledSegs = if (combo > 0 && combo % 5 == 0) 5 else combo % 5
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(5) { idx ->
                                Box(
                                    modifier = Modifier
                                        .width(10.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(if (idx < filledSegs) c.turnDot else c.divider)
                                )
                            }
                        }
                    }
                }

                PuzzleGameMode.STREAK -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Streak $score",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary
                        )
                        Text(
                            text = "${if (solverColor == PieceColor.WHITE) "White" else "Black"} to move × Skip: $skipsLeft",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = c.textSecondary
                        )
                    }
                    DifficultyBarsBadge(rating = puzzle.rating, compact = false)
                }

                else -> Unit
            }
        }

        // Smooth shrinking time bar for Rush & Storm
        if (isTimed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(c.divider)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(timeFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (lowTime) c.danger else c.textPrimary)
                )
            }
        }
    }
}

@Composable
private fun SolverProgressCard(
    uiState: ChessUiState,
    completedMoves: Int,
    totalMoves: Int,
    playedSanTrail: List<String>,
    bannerKind: PuzzleBannerKind,
    showHintText: Boolean,
    hintText: String
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val borderColor by animateColorAsState(
        targetValue = if (bannerKind == PuzzleBannerKind.SOLVED) c.turnDot.copy(alpha = 0.5f) else c.border,
        animationSpec = tween(220),
        label = "solverCardBorder"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileAvatarBadge(
                avatar = uiState.localPlayerAvatar,
                sizeDp = 32.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = uiState.localPlayerName.ifBlank { "You" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "× Move $completedMoves/$totalMoves",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = c.textSecondary
                    )
                }
                Text(
                    text = if (playedSanTrail.isNotEmpty()) {
                        playedSanTrail.joinToString("  ")
                    } else {
                        "Find the strongest move"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (playedSanTrail.isNotEmpty()) c.textPrimary else c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Segmented move step indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val visibleSteps = totalMoves.coerceAtMost(5)
                repeat(visibleSteps) { idx ->
                    val done = idx < completedMoves
                    val segColor by animateColorAsState(
                        targetValue = if (done) c.turnDot else c.divider,
                        animationSpec = tween(200),
                        label = "stepSeg$idx"
                    )
                    Box(
                        modifier = Modifier
                            .width(if (visibleSteps <= 2) 18.dp else 12.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(segColor)
                    )
                }
            }
        }

        // Smooth expandable hint callout
        AnimatedVisibility(
            visible = showHintText,
            enter = expandVertically(tween(220, easing = SmoothDecelEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(HintAmber.copy(alpha = if (c.isDark) 0.14f else 0.12f))
                    .border(1.dp, HintAmber.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_lightbulb_fill,
                    contentDescription = "Hint",
                    tint = HintAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ArcadeRunTickerCard(
    bannerKind: PuzzleBannerKind,
    bannerText: String,
    runHistory: List<RunAttemptLog>,
    bestScore: Int
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val listState = rememberLazyListState()

    LaunchedEffect(runHistory.size) {
        if (runHistory.isNotEmpty()) {
            listState.animateScrollToItem(runHistory.lastIndex)
        }
    }

    val statusColor by animateColorAsState(
        targetValue = when (bannerKind) {
            PuzzleBannerKind.SOLVED, PuzzleBannerKind.CORRECT -> c.turnBadgeText
            PuzzleBannerKind.WRONG -> c.dangerFg
            PuzzleBannerKind.NEUTRAL -> c.textPrimary
        },
        animationSpec = tween(180),
        label = "arcadeStatusFg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, c.border, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = bannerText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Best $bestScore",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = c.textSecondary
            )
        }

        if (runHistory.isEmpty()) {
            Text(
                text = "Solve puzzles fast — difficulty climbs as you score",
                style = MaterialTheme.typography.labelSmall,
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(runHistory) { _, entry ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (entry.solved) c.turnBadgeBg else c.dangerBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PhosphorIcon(
                            resId = if (entry.solved) R.drawable.ic_ph_check_regular else R.drawable.ic_ph_x_regular,
                            contentDescription = if (entry.solved) "Solved" else "Missed",
                            tint = if (entry.solved) c.turnBadgeText else c.dangerFg,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${entry.rating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = if (entry.solved) c.turnBadgeText else c.dangerFg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DifficultyBarsBadge(
    rating: Int,
    compact: Boolean
) {
    val c = ChessTheme.colors
    val level = when {
        rating < 1000 -> 1
        rating < 1400 -> 2
        rating < 1800 -> 3
        else -> 4
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (compact) Color.Transparent else c.cardElevatedBg)
            .then(if (compact) Modifier else Modifier.border(1.dp, c.border, RoundedCornerShape(10.dp)))
            .padding(horizontal = if (compact) 0.dp else 9.dp, vertical = if (compact) 0.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val heights = listOf(5.dp, 8.dp, 11.dp, 14.dp)
            heights.forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(h)
                        .clip(CircleShape)
                        .background(if (idx < level) c.textPrimary else c.divider)
                )
            }
        }
        Text(
            text = "$rating",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = c.textPrimary
        )
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(c.cardElevatedBg)
            .border(1.dp, c.border, shape)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = c.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = ChessTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.cardBg,
        animationSpec = tween(160),
        label = "filterChipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.accentFg else c.textSecondary,
        animationSpec = tween(160),
        label = "filterChipFg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.border,
        animationSpec = tween(160),
        label = "filterChipBorder"
    )
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg
        )
    }
}

@Composable
private fun PuzzleToolbarButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null
) {
    val c = ChessTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "puzzleToolPress"
    )
    val pressPillBg by animateColorAsState(
        targetValue = if (pressed && enabled) c.cardElevatedBg else Color.Transparent,
        animationSpec = tween(140),
        label = "puzzlePillBg"
    )
    val iconColor = when {
        !enabled -> c.textMuted.copy(alpha = 0.45f)
        tint != null -> tint
        else -> c.textPrimary
    }
    val textColor = when {
        !enabled -> c.textMuted.copy(alpha = 0.45f)
        tint != null -> tint
        else -> c.textSecondary
    }
    Column(
        modifier = modifier
            .clip(CircleShape)
            .background(pressPillBg)
            .clickable(
                enabled = enabled,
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
            tint = iconColor,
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
            color = textColor,
            maxLines = 1
        )
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
