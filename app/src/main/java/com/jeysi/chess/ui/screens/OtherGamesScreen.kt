package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val scrollState = rememberScrollState()
    val showHeaderDivider by remember { derivedStateOf { scrollState.value > 8 } }
    val headerDividerAlpha by animateFloatAsState(
        targetValue = if (showHeaderDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "otherGamesDivider"
    )

    val variantChoices = ChessVariant.otherVariants
    val modeChoices = listOf(GameMode.VS_AI, GameMode.PASS_AND_PLAY, GameMode.COMPUTER_VS_COMPUTER)
    var pickedVariant by remember { mutableStateOf(ChessVariant.CHESS960) }
    var pickedMode by remember { mutableStateOf(GameMode.VS_AI) }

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
                                text = "Other Chess Game",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "${variantChoices.size} variants × 3 tools",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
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
                    }
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = c.divider,
                    modifier = Modifier.alpha(headerDividerAlpha)
                )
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
                        .height(54.dp)
                        .pressBounce(startInteraction)
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_play_fill,
                        contentDescription = null,
                        tint = c.accentFg,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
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
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier.staggeredEntrance(0),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OtherGamesSectionHeader("OPPONENT")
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
                OtherGamesSectionHeader("CHESS VARIANTS")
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
                        val badgeBg by animateColorAsState(
                            targetValue = if (isSel) c.accentBg else c.cardElevatedBg,
                            animationSpec = tween(180),
                            label = "variantBadgeBg"
                        )
                        val badgeFg by animateColorAsState(
                            targetValue = if (isSel) c.accentFg else c.iconDefault,
                            animationSpec = tween(180),
                            label = "variantBadgeFg"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .clickable { pickedVariant = variant }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                PhosphorIcon(
                                    resId = variantIcon(variant),
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = variant.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = variant.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            VariantRadioCircle(selected = isSel)
                        }
                        if (idx < variantChoices.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = c.divider,
                                modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.staggeredEntrance(2),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OtherGamesSectionHeader("TOOLS")
                val toolsShape = RoundedCornerShape(20.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(toolsShape)
                        .background(c.cardBg)
                        .border(1.dp, c.border, toolsShape)
                ) {
                    OtherGamesToolRow(
                        iconRes = R.drawable.ic_ph_pencil_regular,
                        title = "Board Editor",
                        subtitle = "Build a custom position and play",
                        onClick = onOpenBoardEditor
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = c.divider,
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                    )
                    OtherGamesToolRow(
                        iconRes = R.drawable.ic_ph_clock_counter_clockwise_regular,
                        title = "Chess Clock",
                        subtitle = "Two-player timer for physical boards",
                        onClick = onOpenChessClock
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = c.divider,
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                    )
                    OtherGamesToolRow(
                        iconRes = R.drawable.ic_ph_list_bullets_regular,
                        title = "Match History",
                        subtitle = if (matchCount == 0) "No finished matches yet" else "$matchCount saved ${if (matchCount == 1) "match" else "matches"}",
                        trailingBadge = if (matchCount > 0) matchCount.toString() else null,
                        onClick = onOpenMatchHistory
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@DrawableRes
private fun variantIcon(variant: ChessVariant): Int = when (variant) {
    ChessVariant.CHESS960 -> R.drawable.ic_ph_arrows_clockwise_regular
    ChessVariant.CRAZYHOUSE -> R.drawable.ic_ph_chess_knight_regular
    ChessVariant.KING_OF_THE_HILL -> R.drawable.ic_ph_crown_fill
    ChessVariant.THREE_CHECK -> R.drawable.ic_ph_trophy_fill
    ChessVariant.ATOMIC -> R.drawable.ic_ph_broadcast_regular
    ChessVariant.HORDE -> R.drawable.ic_ph_users_regular
    ChessVariant.FOG_OF_WAR -> R.drawable.ic_ph_moon_fill
    ChessVariant.SUICIDE -> R.drawable.ic_ph_flag_regular
    ChessVariant.LOSERS -> R.drawable.ic_ph_chess_pawn_regular
    ChessVariant.STANDARD -> R.drawable.ic_ph_chess_pawn_regular
}

@Composable
private fun OtherGamesSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ChessTheme.colors.textMuted,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
private fun VariantRadioCircle(selected: Boolean) {
    val c = ChessTheme.colors
    val fill by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.screenBg,
        animationSpec = tween(160),
        label = "varRadioFill"
    )
    val stroke by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.border,
        animationSpec = tween(160),
        label = "varRadioStroke"
    )
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.25.dp, stroke, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            PhosphorIcon(
                resId = R.drawable.ic_ph_check_regular,
                contentDescription = "Selected",
                tint = c.accentFg,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun OtherGamesToolRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingBadge: String? = null
) {
    val c = ChessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.cardElevatedBg),
            contentAlignment = Alignment.Center
        ) {
            PhosphorIcon(
                resId = iconRes,
                contentDescription = null,
                tint = c.iconDefault,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingBadge != null) {
            Text(
                text = trailingBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = c.textSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.cardElevatedBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        PhosphorIcon(
            resId = R.drawable.ic_ph_caret_right_regular,
            contentDescription = null,
            tint = c.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}
