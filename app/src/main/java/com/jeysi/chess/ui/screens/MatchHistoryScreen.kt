package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.R
import com.jeysi.chess.engine.MatchHistoryEntry
import com.jeysi.chess.engine.MoveRating
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.AnimatedSegmentedToggle
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.staggeredEntrance
import com.jeysi.chess.ui.components.tactilePressScale
import com.jeysi.chess.ui.theme.ChessTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    WINS("Wins"),
    DRAWS("Draws"),
    LOSSES("Losses")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchHistoryScreen(
    entries: List<MatchHistoryEntry>,
    onReplayEntry: (MatchHistoryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val listState = rememberLazyListState()
    val showHeaderDivider by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    val headerDividerAlpha by animateFloatAsState(
        targetValue = if (showHeaderDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "historyDivider"
    )

    var activeFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, activeFilter) {
        when (activeFilter) {
            HistoryFilter.ALL -> entries
            HistoryFilter.WINS -> entries.filter { it.outcomeLabel == "Win" || it.outcomeLabel == "White Won" }
            HistoryFilter.DRAWS -> entries.filter { it.outcomeLabel == "Draw" }
            HistoryFilter.LOSSES -> entries.filter { it.outcomeLabel == "Loss" || it.outcomeLabel == "Black Won" }
        }
    }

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
                                text = "Match History",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            if (entries.isNotEmpty()) {
                                Text(
                                    text = "${entries.size} ${if (entries.size == 1) "match" else "matches"} saved",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = c.textSecondary,
                                    letterSpacing = 0.2.sp
                                )
                            }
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
                        if (entries.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearConfirm = true },
                                shape = CircleShape,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text("Clear", color = c.danger, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = c.divider,
                    modifier = Modifier.alpha(headerDividerAlpha)
                )
            }
        }
    ) { innerPadding ->
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.cardBg)
                            .border(1.dp, c.border, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_list_bullets_regular,
                            contentDescription = null,
                            tint = c.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = "No matches yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Finished games are saved here automatically with results, openings, accuracy, and board replay.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "filter_bar") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedSegmentedToggle(
                            options = HistoryFilter.entries,
                            selected = activeFilter,
                            labelOf = { it.label },
                            onSelect = { activeFilter = it }
                        )
                    }
                }

                if (filteredEntries.isEmpty()) {
                    item(key = "empty_filter") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(c.cardBg)
                                .border(1.dp, c.border, RoundedCornerShape(20.dp))
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No ${activeFilter.label.lowercase()} recorded yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                    }
                } else {
                    itemsIndexed(filteredEntries, key = { _, e -> e.id }) { idx, entry ->
                        MatchHistoryCard(
                            entry = entry,
                            index = idx,
                            expanded = expandedId == entry.id,
                            onToggle = {
                                expandedId = if (expandedId == entry.id) null else entry.id
                            },
                            onReplay = { onReplayEntry(entry) },
                            onDelete = { onDeleteEntry(entry.id) }
                        )
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Clear Match History?") },
            text = { Text("Delete all ${entries.size} saved matches from this device?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    }
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchHistoryCard(
    entry: MatchHistoryEntry,
    index: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onReplay: () -> Unit,
    onDelete: () -> Unit
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val borderColor by animateColorAsState(
        targetValue = if (expanded) c.borderSelected.copy(alpha = 0.45f) else c.border,
        animationSpec = tween(180),
        label = "matchBorder"
    )
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(200),
        label = "matchChevron"
    )
    val outcomeTint = when (entry.outcomeLabel) {
        "Win" -> Color(0xFF22C55E)
        "Loss" -> c.danger
        "Draw" -> c.textSecondary
        else -> c.textPrimary
    }
    val outcomeLetter = when (entry.outcomeLabel) {
        "Win" -> "W"
        "Loss" -> "L"
        "Draw" -> "D"
        "White Won" -> "1–0"
        "Black Won" -> "0–1"
        else -> "—"
    }
    val dateText = remember(entry.timestampMillis) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(entry.timestampMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredEntrance(index.coerceAtMost(8), delayStepMs = 28)
            .clip(shape)
            .background(c.cardBg)
            .border(if (expanded) 1.25.dp else 1.dp, borderColor, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tactilePressScale(pressedScale = 0.985f, onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Crisp Outcome Tile
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(outcomeTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = outcomeLetter,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = outcomeTint
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${entry.whitePlayer} × ${entry.blackPlayer}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val metaParts = buildList {
                    add(entry.variant.displayName)
                    add("${entry.moveCount}m")
                    if (entry.reason.isNotBlank()) add(entry.reason)
                }.joinToString(" × ")
                Text(
                    text = metaParts,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subParts = buildList {
                    if (!entry.openingName.isNullOrBlank()) add(entry.openingName)
                    add(dateText)
                }.joinToString(" × ")
                Text(
                    text = subParts,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontSize = 10.sp,
                    letterSpacing = 0.sp,
                    color = c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = entry.result.replace("-", "–"),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                if (entry.accuracyPercent != null) {
                    Text(
                        text = "${entry.accuracyPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontSize = 10.sp,
                        letterSpacing = 0.sp,
                        color = c.textSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.cardElevatedBg)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            Spacer(Modifier.width(6.dp))
            PhosphorIcon(
                resId = R.drawable.ic_ph_caret_right_regular,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = c.textMuted,
                modifier = Modifier
                    .size(15.dp)
                    .rotate(chevronRot)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(200)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.screenBg.copy(alpha = 0.45f))
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (entry.sanMoves.isEmpty()) {
                        Text(
                            text = "No moves recorded",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                    } else {
                        val moveLine = remember(entry.sanMoves) {
                            entry.sanMoves.chunked(2).mapIndexed { idx, pair ->
                                val w = pair[0]
                                val b = pair.getOrNull(1)
                                if (b != null) "${idx + 1}. $w $b" else "${idx + 1}. $w"
                            }.joinToString("   ")
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.screenBg)
                                .border(0.75.dp, c.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = moveLine,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = c.textPrimary,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    if (entry.ratingCounts.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoveRating.entries.forEach { rating ->
                                val count = entry.ratingCounts[rating.name] ?: 0
                                if (count > 0) {
                                    val rc = Color(rating.colorHex)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(rc.copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "${rating.symbol} $count",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = rc
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (entry.sanMoves.isNotEmpty() || entry.uciMoves.isNotEmpty()) {
                            Button(
                                onClick = onReplay,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.accentBg,
                                    contentColor = c.accentFg
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                PhosphorIcon(
                                    resId = R.drawable.ic_ph_play_fill,
                                    contentDescription = null,
                                    tint = c.accentFg,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Replay on Board", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(onClick = onDelete, shape = CircleShape) {
                            Text("Remove", color = c.danger, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
