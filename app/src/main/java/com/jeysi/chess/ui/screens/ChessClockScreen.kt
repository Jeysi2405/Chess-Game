package com.jeysi.chess.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.R
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.TimeControlSheet
import com.jeysi.chess.ui.theme.ChessTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

private enum class ClockTurn { NONE, TOP, BOTTOM }

@Composable
fun ChessClockScreen(
    initialTimeControl: TimeControl,
    onTapFeedback: () -> Unit,
    onLowTimeFeedback: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val view = LocalView.current

    var timeControl by remember {
        mutableStateOf(
            if (initialTimeControl.isUnlimited) TimeControl.presets.first { it.id == "blitz_5_0" }
            else initialTimeControl
        )
    }
    var topMs by remember { mutableLongStateOf(timeControl.initialMillis) }
    var bottomMs by remember { mutableLongStateOf(timeControl.initialMillis) }
    var topMoves by remember { mutableIntStateOf(0) }
    var bottomMoves by remember { mutableIntStateOf(0) }
    var activeTurn by remember { mutableStateOf(ClockTurn.NONE) }
    var isPaused by remember { mutableStateOf(false) }
    var flaggedSide by remember { mutableStateOf<ClockTurn?>(null) }
    var showTimeSheet by remember { mutableStateOf(false) }

    fun resetClocks(tc: TimeControl = timeControl) {
        val effective = if (tc.isUnlimited) TimeControl.presets.first { it.id == "blitz_5_0" } else tc
        timeControl = effective
        topMs = effective.initialMillis
        bottomMs = effective.initialMillis
        topMoves = 0
        bottomMoves = 0
        activeTurn = ClockTurn.NONE
        isPaused = false
        flaggedSide = null
    }

    DisposableEffect(view, activeTurn, isPaused) {
        val prev = view.keepScreenOn
        view.keepScreenOn = activeTurn != ClockTurn.NONE && !isPaused
        onDispose { view.keepScreenOn = prev }
    }

    LaunchedEffect(activeTurn, isPaused, flaggedSide) {
        if (activeTurn == ClockTurn.NONE || isPaused || flaggedSide != null) return@LaunchedEffect
        var lastTick = SystemClock.elapsedRealtime()
        var topLowAlerted = topMs <= 30_000L
        var bottomLowAlerted = bottomMs <= 30_000L
        while (isActive) {
            delay(50L)
            val now = SystemClock.elapsedRealtime()
            val delta = now - lastTick
            lastTick = now
            if (activeTurn == ClockTurn.TOP) {
                val next = (topMs - delta).coerceAtLeast(0L)
                if (!topLowAlerted && next in 1L..30_000L) {
                    topLowAlerted = true
                    onLowTimeFeedback()
                }
                topMs = next
                if (next == 0L) {
                    flaggedSide = ClockTurn.TOP
                    onLowTimeFeedback()
                    break
                }
            } else if (activeTurn == ClockTurn.BOTTOM) {
                val next = (bottomMs - delta).coerceAtLeast(0L)
                if (!bottomLowAlerted && next in 1L..30_000L) {
                    bottomLowAlerted = true
                    onLowTimeFeedback()
                }
                bottomMs = next
                if (next == 0L) {
                    flaggedSide = ClockTurn.BOTTOM
                    onLowTimeFeedback()
                    break
                }
            }
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.screenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Player Pad (rotated 180° for opponent across the table)
        ClockPlayerPad(
            label = "PLAYER 2",
            timeMs = topMs,
            moves = topMoves,
            incrementSeconds = timeControl.incrementSeconds,
            isActive = activeTurn == ClockTurn.TOP && !isPaused && flaggedSide == null,
            isPaused = activeTurn == ClockTurn.TOP && isPaused && flaggedSide == null,
            isReady = activeTurn == ClockTurn.NONE && flaggedSide == null,
            isFlagged = flaggedSide == ClockTurn.TOP,
            rotated = true,
            enabled = flaggedSide == null && !isPaused && (activeTurn == ClockTurn.NONE || activeTurn == ClockTurn.TOP),
            onTap = {
                if (activeTurn == ClockTurn.TOP) {
                    topMs += timeControl.incrementMillis
                    topMoves++
                }
                activeTurn = ClockTurn.BOTTOM
                onTapFeedback()
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Minimalist Center Control Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(CircleShape)
                .background(c.cardBg)
                .border(1.dp, c.border, CircleShape)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedIconButton(
                resId = R.drawable.ic_ph_arrow_left_regular,
                contentDescription = "Back",
                onClick = onBack,
                tint = c.iconDefault,
                iconSize = 20.dp,
                touchSize = 40.dp
            )

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.screenBg)
                    .border(1.dp, c.border, CircleShape)
                    .clickable {
                        if (activeTurn != ClockTurn.NONE) isPaused = true
                        showTimeSheet = true
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = timeControl.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                PhosphorIcon(
                    resId = R.drawable.ic_ph_caret_right_regular,
                    contentDescription = null,
                    tint = c.textMuted,
                    modifier = Modifier.size(12.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (activeTurn != ClockTurn.NONE && flaggedSide == null) c.accentBg else c.cardElevatedBg)
                    .clickable(enabled = activeTurn != ClockTurn.NONE && flaggedSide == null) {
                        isPaused = !isPaused
                    },
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = if (isPaused || activeTurn == ClockTurn.NONE) R.drawable.ic_ph_play_fill else R.drawable.ic_ph_pause_fill,
                    contentDescription = if (isPaused) "Resume" else "Pause",
                    tint = if (activeTurn != ClockTurn.NONE && flaggedSide == null) c.accentFg else c.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedIconButton(
                resId = R.drawable.ic_ph_arrows_clockwise_regular,
                contentDescription = "Reset clock",
                onClick = { resetClocks() },
                tint = c.iconDefault,
                iconSize = 20.dp,
                touchSize = 40.dp,
                clickRotationDelta = 180f
            )
        }

        // Bottom Player Pad (upright)
        ClockPlayerPad(
            label = "PLAYER 1",
            timeMs = bottomMs,
            moves = bottomMoves,
            incrementSeconds = timeControl.incrementSeconds,
            isActive = activeTurn == ClockTurn.BOTTOM && !isPaused && flaggedSide == null,
            isPaused = activeTurn == ClockTurn.BOTTOM && isPaused && flaggedSide == null,
            isReady = activeTurn == ClockTurn.NONE && flaggedSide == null,
            isFlagged = flaggedSide == ClockTurn.BOTTOM,
            rotated = false,
            enabled = flaggedSide == null && !isPaused && (activeTurn == ClockTurn.NONE || activeTurn == ClockTurn.BOTTOM),
            onTap = {
                if (activeTurn == ClockTurn.BOTTOM) {
                    bottomMs += timeControl.incrementMillis
                    bottomMoves++
                }
                activeTurn = ClockTurn.TOP
                onTapFeedback()
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }

    if (showTimeSheet) {
        TimeControlSheet(
            selected = timeControl,
            onSelect = { tc ->
                resetClocks(tc)
                showTimeSheet = false
            },
            onDismiss = { showTimeSheet = false },
            showUnlimited = false
        )
    }
}

@Composable
private fun ClockPlayerPad(
    label: String,
    timeMs: Long,
    moves: Int,
    incrementSeconds: Int,
    isActive: Boolean,
    isPaused: Boolean,
    isReady: Boolean,
    isFlagged: Boolean,
    rotated: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val isLow = timeMs in 1L..30_000L
    val isDanger = isFlagged || (isActive && isLow)
    val padBg by animateColorAsState(
        targetValue = when {
            isDanger -> c.danger
            isActive -> c.accentBg
            else -> c.cardBg
        },
        animationSpec = tween(200),
        label = "otbPadBg"
    )
    val padFg by animateColorAsState(
        targetValue = when {
            isDanger -> Color.White
            isActive -> c.accentFg
            else -> c.textPrimary
        },
        animationSpec = tween(200),
        label = "otbPadFg"
    )
    val subFg by animateColorAsState(
        targetValue = when {
            isDanger -> Color.White.copy(alpha = 0.85f)
            isActive -> c.accentFg.copy(alpha = 0.72f)
            else -> c.textSecondary
        },
        animationSpec = tween(200),
        label = "otbPadSubFg"
    )
    val pillBg by animateColorAsState(
        targetValue = when {
            isDanger -> Color.White.copy(alpha = 0.16f)
            isActive -> c.accentFg.copy(alpha = 0.12f)
            else -> c.screenBg
        },
        animationSpec = tween(200),
        label = "otbPillBg"
    )
    val shape = RoundedCornerShape(28.dp)

    val statusText = when {
        isFlagged -> "TIME EXPIRED"
        isPaused -> "PAUSED"
        isActive && isLow -> "LOW TIME"
        isActive -> "RUNNING"
        isReady -> "TAP TO START"
        else -> label
    }

    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = if (rotated) 180f else 0f }
            .clip(shape)
            .background(padBg)
            .border(if (isActive || isFlagged) 1.5.dp else 1.dp, if (isActive || isFlagged) padBg else c.border, shape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .padding(20.dp)
    ) {
        // Top status pill
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.SemiBold,
                color = subFg
            )
        }

        // Giant tabular Swiss readout
        Text(
            text = formatOtbClock(timeMs),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 62.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Bold,
            color = padFg,
            modifier = Modifier.align(Alignment.Center)
        )

        // Bottom move & increment footer
        Row(
            modifier = Modifier.align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.8.sp,
                color = subFg
            )
            Text(
                text = "×",
                style = MaterialTheme.typography.labelSmall,
                color = subFg.copy(alpha = 0.6f)
            )
            Text(
                text = "Moves $moves",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                letterSpacing = 0.4.sp,
                color = subFg
            )
            if (incrementSeconds > 0) {
                Text(
                    text = "×",
                    style = MaterialTheme.typography.labelSmall,
                    color = subFg.copy(alpha = 0.6f)
                )
                Text(
                    text = "+${incrementSeconds}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    letterSpacing = 0.4.sp,
                    color = subFg
                )
            }
        }
    }
}

private fun formatOtbClock(ms: Long): String {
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
