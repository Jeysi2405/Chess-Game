package com.jeysi.chess.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.ChessVariant
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.multiplayer.MultiplayerTransportType
import com.jeysi.chess.ui.components.AnimatedColorToggle
import com.jeysi.chess.ui.components.AnimatedIconButton
import com.jeysi.chess.ui.components.AnimatedSegmentedToggle
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.ui.components.TimeControlSheet
import com.jeysi.chess.ui.theme.ChessTheme
import com.jeysi.chess.updater.UpdateState

@Composable
fun HomeScreen(
    uiState: ChessUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectColor: (PieceColor) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectTimeControl: (TimeControl) -> Unit,
    onStartLocalGame: () -> Unit,
    onStartVariantGame: (ChessVariant, GameMode) -> Unit,
    onResumeSavedGame: () -> Unit,
    onDismissSavedGame: () -> Unit,
    onOpenPuzzles: () -> Unit,
    onOpenBoardEditor: () -> Unit,
    onOpenMultiplayerLobby: (MultiplayerTransportType) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    val c = ChessTheme.colors
    val hasUpdate = uiState.updateState is UpdateState.UpdateAvailable
    var showTimeSheet by remember { mutableStateOf(false) }
    var showDifficultySheet by remember { mutableStateOf(false) }
    var showOtherGamesSheet by remember { mutableStateOf(false) }
    var pickedVariant by remember { mutableStateOf(ChessVariant.CRAZYHOUSE) }
    var pickedVariantMode by remember { mutableStateOf(GameMode.VS_AI) }

    Scaffold(
        containerColor = c.screenBg,
        contentColor = c.textPrimary,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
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
                            iconSize = 19.dp,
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
                    resId = R.drawable.ic_ph_gear_six_regular,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    tint = c.iconDefault,
                    iconSize = 22.dp,
                    touchSize = 42.dp,
                    clickRotationDelta = 60f
                )
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = onStartLocalGame,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBg,
                        contentColor = c.accentFg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = CircleShape
                ) {
                    Text(
                        text = "Start Game",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Auto-Saved Resume Game Card
            uiState.savedGameSummary?.let { saved ->
                val shape = RoundedCornerShape(20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clip(shape)
                        .background(c.cardSelectedBg)
                        .border(1.25.dp, c.borderSelected.copy(alpha = 0.55f), shape)
                        .clickable(onClick = onResumeSavedGame)
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_play_fill,
                        contentDescription = null,
                        tint = c.iconActive,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resume Game",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        val turnLabel = if (saved.turn == PieceColor.WHITE) "White" else "Black"
                        Text(
                            text = "${saved.variant.displayName} × $turnLabel × Move ${saved.moveCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                    AnimatedIconButton(
                        resId = R.drawable.ic_ph_x_regular,
                        contentDescription = "Discard saved game",
                        onClick = onDismissSavedGame,
                        tint = c.textMuted,
                        iconSize = 14.dp,
                        touchSize = 30.dp
                    )
                }
            }

            // Bento Grid for Chess Modes
            SectionLabel("MODE")
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoHeroCard(
                    title = GameMode.VS_AI.title,
                    meta = "${uiState.config.aiDifficulty.displayName} × ${if (uiState.config.playerColor == PieceColor.WHITE) "White" else "Black"}",
                    regularIcon = R.drawable.ic_ph_robot_regular,
                    filledIcon = R.drawable.ic_ph_robot_fill,
                    selected = uiState.config.mode == GameMode.VS_AI,
                    onClick = { onSelectMode(GameMode.VS_AI) }
                )

                // Other Chess Game + Built-in Puzzles row right under vs Computer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTallCard(
                        title = "Other Chess Game",
                        meta = "${ChessVariant.otherVariants.size} variants",
                        regularIcon = R.drawable.ic_ph_chess_pawn_regular,
                        filledIcon = R.drawable.ic_ph_chess_pawn_regular,
                        selected = false,
                        showTrailingCaret = true,
                        onClick = { showOtherGamesSheet = true },
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                    )

                    BentoTallCard(
                        title = "Puzzles",
                        meta = "${uiState.solvedPuzzleIds.size}/20 solved",
                        regularIcon = R.drawable.ic_ph_strategy_regular,
                        filledIcon = R.drawable.ic_ph_strategy_regular,
                        selected = false,
                        showTrailingCaret = true,
                        onClick = onOpenPuzzles,
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTallCard(
                        title = GameMode.PASS_AND_PLAY.title,
                        meta = "Local 2P",
                        regularIcon = R.drawable.ic_ph_users_regular,
                        filledIcon = R.drawable.ic_ph_users_fill,
                        selected = uiState.config.mode == GameMode.PASS_AND_PLAY,
                        showTrailingCaret = false,
                        onClick = { onSelectMode(GameMode.PASS_AND_PLAY) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    BentoTallCard(
                        title = "Multiplayer",
                        meta = "Wi-Fi × Bluetooth",
                        regularIcon = R.drawable.ic_ph_broadcast_regular,
                        filledIcon = R.drawable.ic_ph_broadcast_fill,
                        selected = false,
                        showTrailingCaret = true,
                        onClick = { onOpenMultiplayerLobby(uiState.lobbyTransport) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Match Options
            SectionLabel("MATCH")
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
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

                if (uiState.config.mode == GameMode.VS_AI) {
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
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Side",
                            style = MaterialTheme.typography.bodyLarge,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedColorToggle(
                            selected = uiState.config.playerColor,
                            onSelect = onSelectColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showOtherGamesSheet) {
        val variantChoices = ChessVariant.otherVariants
        val modeChoices = listOf(GameMode.VS_AI, GameMode.PASS_AND_PLAY, GameMode.COMPUTER_VS_COMPUTER)
        SmoothBottomSheet(
            title = "Other Chess Game",
            onDismiss = { showOtherGamesSheet = false }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val containerShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(containerShape)
                        .background(c.screenBg)
                        .border(1.dp, c.border, containerShape)
                ) {
                    variantChoices.forEachIndexed { idx, variant ->
                        val isSel = pickedVariant == variant
                        val rowBg by animateColorAsState(
                            targetValue = if (isSel) c.cardSelectedBg else c.screenBg,
                            animationSpec = tween(180),
                            label = "variantRowBg"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .clickable { pickedVariant = variant }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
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

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("OPPONENT")
                    AnimatedSegmentedToggle(
                        options = modeChoices,
                        selected = pickedVariantMode,
                        labelOf = { it.title },
                        onSelect = { pickedVariantMode = it }
                    )
                }

                Button(
                    onClick = {
                        showOtherGamesSheet = false
                        onStartVariantGame(pickedVariant, pickedVariantMode)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBg,
                        contentColor = c.accentFg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Start ${pickedVariant.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        showOtherGamesSheet = false
                        onOpenBoardEditor()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, c.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_pencil_regular,
                        contentDescription = null,
                        tint = c.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Board Editor (Custom Position)", fontWeight = FontWeight.Medium)
                }
            }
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
            val containerShape = RoundedCornerShape(18.dp)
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable {
                                onSelectDifficulty(diff)
                                showDifficultySheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                        if (selected) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_check_regular,
                                contentDescription = null,
                                tint = c.iconActive,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < AiDifficulty.entries.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoActionRowCard(
    title: String,
    meta: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, c.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PhosphorIcon(
            resId = iconRes,
            contentDescription = null,
            tint = c.iconDefault,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            Text(
                text = meta,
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

@Composable
private fun BentoHeroCard(
    title: String,
    meta: String,
    @DrawableRes regularIcon: Int,
    @DrawableRes filledIcon: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.cardSelectedBg else c.cardBg,
        animationSpec = tween(200),
        label = "bentoBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.borderSelected else c.border,
        animationSpec = tween(200),
        label = "bentoBorder"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PhosphorIcon(
                resId = if (selected) filledIcon else regularIcon,
                contentDescription = null,
                tint = if (selected) c.iconActive else c.iconDefault,
                modifier = Modifier.size(24.dp)
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) c.accentBg else c.screenBg)
                    .border(1.dp, if (selected) c.accentBg else c.border, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) c.accentFg else c.textSecondary,
                    letterSpacing = 0.sp
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) c.textPrimary else c.textSecondary
        )
    }
}

@Composable
private fun BentoTallCard(
    title: String,
    meta: String,
    @DrawableRes regularIcon: Int,
    @DrawableRes filledIcon: Int,
    selected: Boolean,
    showTrailingCaret: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.cardSelectedBg else c.cardBg,
        animationSpec = tween(200),
        label = "bentoBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.borderSelected else c.border,
        animationSpec = tween(200),
        label = "bentoBorder"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PhosphorIcon(
                resId = if (selected) filledIcon else regularIcon,
                contentDescription = null,
                tint = if (selected) c.iconActive else c.iconDefault,
                modifier = Modifier.size(24.dp)
            )
            if (showTrailingCaret) {
                PhosphorIcon(
                    resId = R.drawable.ic_ph_caret_right_regular,
                    contentDescription = null,
                    tint = c.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected || showTrailingCaret) c.textPrimary else c.textSecondary
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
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
        letterSpacing = 1.sp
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
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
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

@Composable
fun ThemeSwatchCard(
    theme: BoardTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.cardSelectedBg else Color.Transparent,
        animationSpec = tween(180),
        label = "swatchBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) c.textPrimary else c.textSecondary,
        animationSpec = tween(180),
        label = "swatchLabel"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(7.dp))
                .border(
                    width = if (selected) 1.5.dp else 0.75.dp,
                    color = if (selected) c.borderSelected else c.border,
                    shape = RoundedCornerShape(7.dp)
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f)) {
                    Box(Modifier.weight(1f).fillMaxSize().background(theme.lightSquare))
                    Box(Modifier.weight(1f).fillMaxSize().background(theme.darkSquare))
                }
                Row(Modifier.weight(1f)) {
                    Box(Modifier.weight(1f).fillMaxSize().background(theme.darkSquare))
                    Box(Modifier.weight(1f).fillMaxSize().background(theme.lightSquare))
                }
            }
        }
        Text(
            text = theme.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = labelColor,
            letterSpacing = 0.sp,
            maxLines = 1
        )
    }
}
