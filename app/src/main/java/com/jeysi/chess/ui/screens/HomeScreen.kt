package com.jeysi.chess.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.AiDifficulty
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.GameMode
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.model.TimeControlCategory
import com.jeysi.chess.multiplayer.MultiplayerTransportType
import com.jeysi.chess.ui.components.AnimatedColorToggle
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothBottomSheet
import com.jeysi.chess.updater.UpdateState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: ChessUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectColor: (PieceColor) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectTimeControl: (TimeControl) -> Unit,
    onStartLocalGame: () -> Unit,
    onOpenMultiplayerLobby: (MultiplayerTransportType) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    val hasUpdate = uiState.updateState is UpdateState.UpdateAvailable
    var showTimeSheet by remember { mutableStateOf(false) }
    var showDifficultySheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            val ctaLabel = when (uiState.config.mode) {
                GameMode.VS_AI, GameMode.PASS_AND_PLAY -> "Start Game"
                GameMode.HOTSPOT_MULTIPLAYER, GameMode.BLUETOOTH_MULTIPLAYER -> "Open Lobby"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = {
                        when (uiState.config.mode) {
                            GameMode.VS_AI, GameMode.PASS_AND_PLAY -> onStartLocalGame()
                            GameMode.HOTSPOT_MULTIPLAYER ->
                                onOpenMultiplayerLobby(MultiplayerTransportType.HOTSPOT_WIFI)
                            GameMode.BLUETOOTH_MULTIPLAYER ->
                                onOpenMultiplayerLobby(MultiplayerTransportType.BLUETOOTH)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = CircleShape
                ) {
                    Text(
                        text = ctaLabel,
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
                .statusBarsPadding()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Minimal Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chess",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                // Download icon with red dot indicator when an update is found
                AnimatedVisibility(
                    visible = hasUpdate,
                    enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.85f, animationSpec = tween(220)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.85f, animationSpec = tween(180))
                ) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable(onClick = onOpenUpdate),
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            resId = R.drawable.ic_ph_download_simple_regular,
                            contentDescription = "Download update",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                    }
                }

                IconButton(onClick = onOpenSettings) {
                    PhosphorIcon(
                        resId = R.drawable.ic_ph_gear_six_regular,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Bento Grid for Chess Modes
            SectionLabel("MODE")
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoHeroCard(
                    title = GameMode.VS_AI.title,
                    meta = "${uiState.config.aiDifficulty.displayName} · ${if (uiState.config.playerColor == PieceColor.WHITE) "White" else "Black"}",
                    regularIcon = R.drawable.ic_ph_robot_regular,
                    filledIcon = R.drawable.ic_ph_robot_fill,
                    selected = uiState.config.mode == GameMode.VS_AI,
                    onClick = { onSelectMode(GameMode.VS_AI) }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTallCard(
                        title = GameMode.PASS_AND_PLAY.title,
                        meta = "Local 2P",
                        regularIcon = R.drawable.ic_ph_users_regular,
                        filledIcon = R.drawable.ic_ph_users_fill,
                        selected = uiState.config.mode == GameMode.PASS_AND_PLAY,
                        onClick = { onSelectMode(GameMode.PASS_AND_PLAY) },
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BentoCompactCard(
                            title = GameMode.HOTSPOT_MULTIPLAYER.title,
                            regularIcon = R.drawable.ic_ph_broadcast_regular,
                            filledIcon = R.drawable.ic_ph_broadcast_fill,
                            selected = uiState.config.mode == GameMode.HOTSPOT_MULTIPLAYER,
                            onClick = { onSelectMode(GameMode.HOTSPOT_MULTIPLAYER) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        BentoCompactCard(
                            title = GameMode.BLUETOOTH_MULTIPLAYER.title,
                            regularIcon = R.drawable.ic_ph_bluetooth_regular,
                            filledIcon = R.drawable.ic_ph_bluetooth_fill,
                            selected = uiState.config.mode == GameMode.BLUETOOTH_MULTIPLAYER,
                            onClick = { onSelectMode(GameMode.BLUETOOTH_MULTIPLAYER) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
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
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp)
            ) {
                OptionRow(
                    label = "Time",
                    value = uiState.config.timeControl.shortSummary(),
                    onClick = { showTimeSheet = true }
                )

                if (uiState.config.mode == GameMode.VS_AI) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    OptionRow(
                        label = "Level",
                        value = uiState.config.aiDifficulty.displayName,
                        onClick = { showDifficultySheet = true }
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Side",
                            style = MaterialTheme.typography.bodyLarge,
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

    // Time Control Bottom Sheet (with smooth open + outlined X)
    if (showTimeSheet) {
        SmoothBottomSheet(
            title = "Time Control",
            onDismiss = { showTimeSheet = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TimeControlCategory.entries.forEach { category ->
                    val items = TimeControl.presets.filter { it.category == category }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel(category.label.uppercase())
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items.forEach { tc ->
                                val selected = uiState.config.timeControl.id == tc.id
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            CircleShape
                                        )
                                        .clickable {
                                            onSelectTimeControl(tc)
                                            showTimeSheet = false
                                        }
                                ) {
                                    Text(
                                        text = tc.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // AI Level Bottom Sheet (unified single outline around all choices + smooth animations)
    if (showDifficultySheet) {
        SmoothBottomSheet(
            title = "AI Level",
            onDismiss = { showDifficultySheet = false }
        ) {
            val containerShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(containerShape)
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, MaterialTheme.colorScheme.outline, containerShape)
            ) {
                AiDifficulty.entries.forEachIndexed { idx, diff ->
                    val selected = uiState.config.aiDifficulty == diff
                    val rowBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.background
                        },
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
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = diff.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            PhosphorIcon(
                                resId = R.drawable.ic_ph_check_regular,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < AiDifficulty.entries.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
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
    val shape = RoundedCornerShape(22.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "bentoBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "bentoBorder"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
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
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.background
                    )
                    .border(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.sp
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "bentoBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "bentoBorder"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        PhosphorIcon(
            resId = if (selected) filledIcon else regularIcon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BentoCompactCard(
    title: String,
    @DrawableRes regularIcon: Int,
    @DrawableRes filledIcon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "compactBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "compactBorder"
    )

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PhosphorIcon(
            resId = if (selected) filledIcon else regularIcon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.sp
    )
}

@Composable
private fun OptionRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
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
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(6.dp))
        PhosphorIcon(
            resId = R.drawable.ic_ph_caret_right_regular,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val shape = RoundedCornerShape(12.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = tween(180),
        label = "swatchBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
                .then(
                    if (selected) {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(7.dp))
                    } else {
                        Modifier
                    }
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
