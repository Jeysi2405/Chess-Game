package com.jeysi.chess.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.SidePreference
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.multiplayer.MultiplayerTransportType
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.AnimatedSideToggle
import com.jeysi.chess.ui.components.MinimalOutlinedSwitch
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.SmoothDecelEasing
import com.jeysi.chess.ui.components.TimeControlSheet
import com.jeysi.chess.ui.components.pressBounce
import com.jeysi.chess.ui.components.staggeredEntrance
import com.jeysi.chess.ui.components.tactilePressScale
import com.jeysi.chess.ui.theme.ChessTheme
import com.jeysi.chess.updater.UpdateState

@Composable
fun HomeScreen(
    uiState: ChessUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectSide: (SidePreference) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectTimeControl: (TimeControl) -> Unit,
    onToggleAutoFlip: (Boolean) -> Unit,
    onStartLocalGame: () -> Unit,
    onOpenOtherGames: () -> Unit,
    onResumeSavedGame: () -> Unit,
    onDismissSavedGame: () -> Unit,
    onOpenPuzzles: () -> Unit,
    onOpenMultiplayerLobby: (MultiplayerTransportType) -> Unit,
    onOpenMatchHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    val c = ChessTheme.colors
    val scrollState = rememberScrollState()
    val showHeaderDivider by remember { derivedStateOf { scrollState.value > 8 } }
    val headerDividerAlpha by animateFloatAsState(
        targetValue = if (showHeaderDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "homeHeaderDivider"
    )

    val hasUpdate = uiState.updateState is UpdateState.UpdateAvailable
    val isVsComputer = uiState.config.mode == GameMode.VS_AI
    var showTimeSheet by remember { mutableStateOf(false) }
    var showDifficultySheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = c.screenBg,
        contentColor = c.textPrimary,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.screenBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.75.dp, c.border, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_background),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription = "Chess logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(51.dp)
                            )
                        }
                        Text(
                            text = "Chess",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary
                        )
                    }

                    // Download icon with red dot indicator when an update is found
                    AnimatedVisibility(
                        visible = hasUpdate,
                        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.85f, animationSpec = tween(220)),
                        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.85f, animationSpec = tween(180))
                    ) {
                        Box(modifier = Modifier.padding(end = 6.dp)) {
                            AnimatedIconButton(
                                resId = R.drawable.ic_ph_download_simple_regular,
                                contentDescription = "Download update",
                                onClick = onOpenUpdate,
                                tint = c.iconActive,
                                iconSize = 18.dp,
                                touchSize = 38.dp,
                                outlined = true
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(c.danger)
                            )
                        }
                    }

                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_clock_counter_clockwise_regular,
                        contentDescription = "Match History",
                        onClick = onOpenMatchHistory,
                        tint = c.iconDefault,
                        iconSize = 21.dp,
                        touchSize = 40.dp,
                        clickRotationDelta = -30f
                    )

                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_gear_six_regular,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        tint = c.iconDefault,
                        iconSize = 21.dp,
                        touchSize = 40.dp,
                        clickRotationDelta = 60f
                    )
                }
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    val startInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onStartLocalGame,
                        interactionSource = startInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accentBg,
                            contentColor = c.accentFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .pressBounce(startInteraction),
                        shape = CircleShape
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_play_fill,
                            contentDescription = null,
                            tint = c.accentFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        AnimatedContent(
                            targetState = isVsComputer,
                            transitionSpec = {
                                fadeIn(tween(180, easing = SmoothDecelEasing))
                                    .togetherWith(fadeOut(tween(120)))
                            },
                            label = "startButtonLabel"
                        ) { vsComp ->
                            Text(
                                text = if (vsComp) "Play vs Computer" else "Start Pass & Play",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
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
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Auto-Saved Resume Game Card
            uiState.savedGameSummary?.let { saved ->
                val shape = RoundedCornerShape(20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(0)
                        .clip(shape)
                        .background(c.cardBg)
                        .border(1.25.dp, c.borderSelected.copy(alpha = 0.45f), shape)
                        .tactilePressScale(pressedScale = 0.985f, onClick = onResumeSavedGame)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(c.accentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_play_fill,
                            contentDescription = null,
                            tint = c.accentFg,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Resume Game",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        val turnLabel = if (saved.turn == PieceColor.WHITE) "White" else "Black"
                        Text(
                            text = "${saved.variant.displayName} × $turnLabel × Move ${saved.moveCount}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_x_regular,
                        contentDescription = "Discard saved game",
                        onClick = onDismissSavedGame,
                        tint = c.textMuted,
                        iconSize = 14.dp,
                        touchSize = 32.dp
                    )
                }
            }

            // Bento Mode Grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("PLAY")

                // Row 1: Primary Hero — vs Computer
                BentoModeHeroCard(
                    title = GameMode.VS_AI.title,
                    meta = "${uiState.config.aiDifficulty.displayName} × ${uiState.config.sidePreference.label} × ${uiState.config.timeControl.label}",
                    regularIcon = R.drawable.ic_ph_robot_regular,
                    filledIcon = R.drawable.ic_ph_robot_fill,
                    selected = isVsComputer,
                    onClick = { onSelectMode(GameMode.VS_AI) },
                    modifier = Modifier.staggeredEntrance(1)
                )

                // Row 2: Other Chess Game + Puzzles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .staggeredEntrance(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTileCard(
                        title = "Other Chess Game",
                        meta = "${ChessVariant.otherVariants.size} variants × Tools",
                        regularIcon = R.drawable.ic_ph_chess_pawn_regular,
                        filledIcon = R.drawable.ic_ph_chess_pawn_regular,
                        selected = false,
                        isNavigation = true,
                        onClick = onOpenOtherGames,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    BentoTileCard(
                        title = "Puzzles",
                        meta = "${uiState.solvedPuzzleIds.size}/${uiState.totalPuzzleCount} solved",
                        regularIcon = R.drawable.ic_ph_strategy_regular,
                        filledIcon = R.drawable.ic_ph_strategy_regular,
                        selected = false,
                        isNavigation = true,
                        progressFraction = (uiState.solvedPuzzleIds.size.toFloat() / uiState.totalPuzzleCount.coerceAtLeast(1)).coerceIn(0f, 1f),
                        onClick = onOpenPuzzles,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                // Row 3: Pass & Play + Multiplayer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .staggeredEntrance(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTileCard(
                        title = GameMode.PASS_AND_PLAY.title,
                        meta = if (uiState.autoFlipPassAndPlay) "2P × Auto-Flip" else "Local 2P",
                        regularIcon = R.drawable.ic_ph_users_regular,
                        filledIcon = R.drawable.ic_ph_users_fill,
                        selected = uiState.config.mode == GameMode.PASS_AND_PLAY,
                        isNavigation = false,
                        onClick = { onSelectMode(GameMode.PASS_AND_PLAY) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    BentoTileCard(
                        title = "Multiplayer",
                        meta = "Wi-Fi × Bluetooth",
                        regularIcon = R.drawable.ic_ph_broadcast_regular,
                        filledIcon = R.drawable.ic_ph_broadcast_fill,
                        selected = false,
                        isNavigation = true,
                        onClick = { onOpenMultiplayerLobby(uiState.lobbyTransport) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            // Match Setup Card
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("MATCH SETUP")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(4)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.cardBg)
                        .border(1.dp, c.border, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp)
                ) {
                    OptionRow(
                        label = "Time",
                        value = uiState.config.timeControl.shortSummary(),
                        onClick = { showTimeSheet = true }
                    )

                    AnimatedVisibility(
                        visible = isVsComputer,
                        enter = expandVertically(tween(240, easing = SmoothDecelEasing)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(200, easing = SmoothDecelEasing)) + fadeOut(tween(150))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                            OptionRow(
                                label = "Level",
                                value = uiState.config.aiDifficulty.displayName,
                                onClick = { showDifficultySheet = true }
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Side",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = c.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedSideToggle(
                                    selected = uiState.config.sidePreference,
                                    onSelect = onSelectSide
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isVsComputer,
                        enter = expandVertically(tween(240, easing = SmoothDecelEasing)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(200, easing = SmoothDecelEasing)) + fadeOut(tween(150))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleAutoFlip(!uiState.autoFlipPassAndPlay) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "Auto-Flip Board",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = "Rotate view automatically on each turn",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                MinimalOutlinedSwitch(
                                    checked = uiState.autoFlipPassAndPlay,
                                    onCheckedChange = onToggleAutoFlip
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }

    if (showTimeSheet) {
        TimeControlSheet(
            selected = uiState.config.timeControl,
            onSelect = onSelectTimeControl,
            onDismiss = { showTimeSheet = false }
        )
    }

    if (showDifficultySheet) {
        SmoothBottomSheet(
            title = "Computer Level",
            onDismiss = { showDifficultySheet = false }
        ) {
            val containerShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(containerShape)
                    .background(c.screenBg)
                    .border(1.dp, c.border, containerShape)
            ) {
                AiDifficulty.entries.forEachIndexed { idx, diff ->
                    val selected = uiState.config.aiDifficulty == diff
                    val rowBg by animateColorAsState(
                        targetValue = if (selected) c.cardSelectedBg else c.screenBg,
                        animationSpec = tween(180),
                        label = "aiLevelBg"
                    )
                    val meterBg by animateColorAsState(
                        targetValue = if (selected) c.accentBg else c.cardElevatedBg,
                        animationSpec = tween(180),
                        label = "aiMeterBg"
                    )
                    val barActiveColor by animateColorAsState(
                        targetValue = if (selected) c.accentFg else c.textPrimary,
                        animationSpec = tween(180),
                        label = "aiBarActive"
                    )
                    val barIdleColor by animateColorAsState(
                        targetValue = if (selected) c.accentFg.copy(alpha = 0.25f) else c.border,
                        animationSpec = tween(180),
                        label = "aiBarIdle"
                    )
                    val activeBars = idx + 1

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable {
                                onSelectDifficulty(diff)
                                showDifficultySheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Minimalist 4-bar strength indicator tile
                        Row(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(meterBg)
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val heights = listOf(0.36f, 0.56f, 0.78f, 1f)
                            heights.forEachIndexed { barIdx, frac ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(frac)
                                        .clip(CircleShape)
                                        .background(if (barIdx < activeBars) barActiveColor else barIdleColor)
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = diff.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = c.textPrimary
                            )
                            Text(
                                text = diff.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }

                        Spacer(Modifier.width(10.dp))
                        ModeSelectionIndicator(selected = selected)
                    }
                    if (idx < AiDifficulty.entries.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = c.divider,
                            modifier = Modifier.padding(start = 64.dp, end = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoModeHeroCard(
    title: String,
    meta: String,
    @DrawableRes regularIcon: Int,
    @DrawableRes filledIcon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.cardSelectedBg else c.cardBg,
        animationSpec = tween(180),
        label = "heroBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.borderSelected else c.border,
        animationSpec = tween(180),
        label = "heroBorder"
    )
    val iconTileBg by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.cardElevatedBg,
        animationSpec = tween(180),
        label = "heroIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) c.accentFg else c.iconDefault,
        animationSpec = tween(180),
        label = "heroIconTint"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(pressedScale = 0.985f, onClick = onClick)
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTileBg),
            contentAlignment = Alignment.Center
        ) {
            PhosphorIcon(
                resId = if (selected) filledIcon else regularIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) c.textPrimary else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        ModeSelectionIndicator(selected = selected)
    }
}

@Composable
private fun BentoTileCard(
    title: String,
    meta: String,
    @DrawableRes regularIcon: Int,
    @DrawableRes filledIcon: Int,
    selected: Boolean,
    isNavigation: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.cardSelectedBg else c.cardBg,
        animationSpec = tween(180),
        label = "tileBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.borderSelected else c.border,
        animationSpec = tween(180),
        label = "tileBorder"
    )
    val iconTileBg by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.cardElevatedBg,
        animationSpec = tween(180),
        label = "tileIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) c.accentFg else c.iconDefault,
        animationSpec = tween(180),
        label = "tileIconTint"
    )

    Column(
        modifier = modifier
            .tactilePressScale(pressedScale = 0.975f, onClick = onClick)
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTileBg),
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    resId = if (selected) filledIcon else regularIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (isNavigation) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_caret_right_regular,
                    contentDescription = null,
                    tint = c.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                ModeSelectionIndicator(selected = selected)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected || isNavigation) c.textPrimary else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progressFraction != null) {
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(c.border)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(c.accentBg)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSelectionIndicator(selected: Boolean) {
    val c = ChessTheme.colors
    val fill by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.screenBg,
        animationSpec = tween(180),
        label = "modeCheckFill"
    )
    val stroke by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.border,
        animationSpec = tween(180),
        label = "modeCheckStroke"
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
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ChessTheme.colors.textMuted,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
private fun OptionRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val c = ChessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = c.textSecondary
        )
        Spacer(Modifier.width(6.dp))
        PhosphorIcon(
            resId = R.drawable.ic_ph_caret_right_regular,
            contentDescription = null,
            tint = c.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}
