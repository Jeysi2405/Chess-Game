package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.R
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.AnimatedSegmentedToggle
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.pressBounce
import com.jeysi.chess.ui.components.staggeredEntrance
import com.jeysi.chess.ui.theme.ChessTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherGamesScreen(
    matchCount: Int,
    onStartVariantGame: (ChessVariant, GameMode) -> Unit,
    onOpenBoardEditor: () -> Unit,
    onOpenChessClock: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onBack: () -> Unit
) {
    val c = ChessTheme.colors
    val variantChoices = ChessVariant.otherVariants
    val modeChoices = listOf(GameMode.VS_AI, GameMode.PASS_AND_PLAY, GameMode.COMPUTER_VS_COMPUTER)
    var pickedVariant by remember { mutableStateOf(ChessVariant.CHESS960) }
    var pickedMode by remember { mutableStateOf(GameMode.VS_AI) }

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
                    Text(
                        text = "Other Chess Game",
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
                        touchSize = 44.dp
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
                val startInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { onStartVariantGame(pickedVariant, pickedMode) },
                    interactionSource = startInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBg,
                        contentColor = c.accentFg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .height(52.dp)
                        .pressBounce(startInteraction)
                ) {
                    Text(
                        text = "Start ${pickedVariant.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(
                modifier = Modifier.staggeredEntrance(0),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "OPPONENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    letterSpacing = 1.2.sp
                )
                AnimatedSegmentedToggle(
                    options = modeChoices,
                    selected = pickedMode,
                    labelOf = { it.title },
                    onSelect = { pickedMode = it }
                )
            }

            Column(
                modifier = Modifier.staggeredEntrance(1),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "CHESS VARIANTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    letterSpacing = 1.2.sp
                )
                val containerShape = RoundedCornerShape(20.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(containerShape)
                        .background(c.cardBg)
                        .border(1.dp, c.border, containerShape)
                ) {
                    variantChoices.forEachIndexed { idx, variant ->
                        val isSel = pickedVariant == variant
                        val rowBg by animateColorAsState(
                            targetValue = if (isSel) c.cardSelectedBg else c.cardBg,
                            animationSpec = tween(180),
                            label = "otherVariantBg"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .clickable { pickedVariant = variant }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = variant.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = variant.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            if (isSel) {
                                PhosphorIcon(
                                    resId = R.drawable.ic_ph_check_regular,
                                    contentDescription = null,
                                    tint = c.iconActive,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < variantChoices.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.staggeredEntrance(2),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "TOOLS",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    letterSpacing = 1.2.sp
                )
                val toolsShape = RoundedCornerShape(20.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(toolsShape)
                        .background(c.cardBg)
                        .border(1.dp, c.border, toolsShape)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenBoardEditor)
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_pencil_regular,
                            contentDescription = null,
                            tint = c.iconDefault,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Board Editor",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Build a custom position and play",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_caret_right_regular,
                            contentDescription = null,
                            tint = c.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenChessClock)
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_clock_counter_clockwise_regular,
                            contentDescription = null,
                            tint = c.iconDefault,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Chess Clock",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Two-player timer for physical boards",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_caret_right_regular,
                            contentDescription = null,
                            tint = c.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenMatchHistory)
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_list_bullets_regular,
                            contentDescription = null,
                            tint = c.iconDefault,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Match History",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                text = if (matchCount == 0) "No finished matches yet" else "$matchCount saved ${if (matchCount == 1) "match" else "matches"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_caret_right_regular,
                            contentDescription = null,
                            tint = c.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
