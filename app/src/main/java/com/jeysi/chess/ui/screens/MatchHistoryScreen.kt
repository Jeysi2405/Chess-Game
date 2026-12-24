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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.R
import com.jeysi.chess.engine.MatchHistoryEntry
import com.jeysi.chess.engine.MoveRating
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.staggeredEntrance
import com.jeysi.chess.ui.components.tactilePressScale
import com.jeysi.chess.ui.theme.ChessTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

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
                            text = "Match History",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.textPrimary
                        )
                        if (entries.isNotEmpty()) {
                            Text(
                                text = "${entries.size} ${if (entries.size == 1) "match" else "matches"} saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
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
                        touchSize = 44.dp
                    )
                },
                actions = {
                    if (entries.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearConfirm = true },
                            shape = CircleShape
                        ) {
                            Text("Clear", color = c.danger)
                        }
                    }
                }
            )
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
                            .clip(CircleShape)
                            .background(c.cardBg)
                            .border(1.dp, c.border, CircleShape),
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
                        text = "Finished games are saved here automatically with results, openings, and move lists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(entries, key = { _, e -> e.id }) { idx, entry ->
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
    val shape = RoundedCornerShape(18.dp)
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
    val badgeColor = when (entry.outcomeLabel) {
        "Win" -> Color(0xFF22C55E)
        "Loss" -> c.danger
        "Draw" -> c.textSecondary
        else -> c.textPrimary
    }
    val dateText = remember(entry.timestampMillis) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(entry.timestampMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredEntrance(index.coerceAtMost(8), delayStepMs = 30)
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = entry.outcomeLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    Text(
                        text = entry.result.replace("-", " – "),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    if (entry.accuracyPercent != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.cardElevatedBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${entry.accuracyPercent}% acc",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.textSecondary
                            )
                        }
                    }
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted
                    )
                }

                Text(
                    text = "${entry.whitePlayer} × ${entry.blackPlayer}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val metaParts = buildList {
                    add(entry.variant.displayName)
                    add("${entry.moveCount} moves")
                    if (entry.reason.isNotBlank()) add(entry.reason)
                }.joinToString(" × ")
                Text(
                    text = metaParts,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!entry.openingName.isNullOrBlank()) {
                    Text(
                        text = entry.openingName,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))
            PhosphorIcon(
                resId = R.drawable.ic_ph_caret_right_regular,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = c.textMuted,
                modifier = Modifier
                    .size(16.dp)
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
                    .padding(bottom = 10.dp)
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        Text(
                            text = moveLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary,
                            lineHeight = 19.sp
                        )
                    }
                    if (entry.ratingCounts.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MoveRating.entries.forEach { rating ->
                                val count = entry.ratingCounts[rating.name] ?: 0
                                if (count > 0) {
                                    val rc = Color(rating.colorHex)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(rc.copy(alpha = 0.14f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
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
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp)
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
