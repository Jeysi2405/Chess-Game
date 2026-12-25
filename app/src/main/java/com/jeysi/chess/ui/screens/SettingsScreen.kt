package com.jeysi.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.BuildConfig
import com.jeysi.chess.ChessUiState
import com.jeysi.chess.R
import com.jeysi.chess.engine.Piece
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import com.jeysi.chess.model.AnimationSpeed
import com.jeysi.chess.model.AppThemeMode
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.model.ComputerPace
import com.jeysi.chess.model.MoveInputMode
import com.jeysi.chess.model.PieceStyle
import com.jeysi.chess.model.SoundPack
import com.jeysi.chess.ui.components.AnimatedSegmentedToggle
import com.jeysi.chess.ui.components.ChessPieceGraphic
import com.jeysi.chess.ui.components.MinimalOutlinedSwitch
import com.jeysi.chess.ui.components.OutlineCloseButton
import com.jeysi.chess.ui.components.PhosphorIcon
import com.jeysi.chess.ui.components.SmoothDecelEasing
import com.jeysi.chess.ui.theme.ChessTheme
import com.jeysi.chess.updater.UpdateState
import kotlinx.coroutines.delay

private enum class SettingsSection {
    BOARD_THEME,
    PIECES_3D,
    PIECES_2D,
    DISPLAY,
    GAMEPLAY,
    AUDIO,
    STATS
}

@Composable
fun SettingsFullScreen(
    uiState: ChessUiState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectTheme: (BoardTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleCoordinates: (Boolean) -> Unit,
    onToggleLegalHints: (Boolean) -> Unit,
    onToggleLastMove: (Boolean) -> Unit,
    onToggleAnimatePieces: (Boolean) -> Unit,
    onToggleAutoFlip: (Boolean) -> Unit,
    onToggleMoveHistory: (Boolean) -> Unit,
    onToggleCapturedPieces: (Boolean) -> Unit,
    onToggleKeepAwake: (Boolean) -> Unit,
    onToggleAutoQueen: (Boolean) -> Unit,
    onToggleEvalBar: (Boolean) -> Unit,
    onToggleCheckHighlight: (Boolean) -> Unit,
    onToggleConfirmMoves: (Boolean) -> Unit,
    onSelectMoveInput: (MoveInputMode) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeed) -> Unit,
    onSelectComputerPace: (ComputerPace) -> Unit,
    onToggleLowTimeAlert: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSelectSoundPack: (SoundPack) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSpokenMoves: (Boolean) -> Unit,
    onResetPuzzles: () -> Unit,
    onResetStats: () -> Unit,
    onResetSettings: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenLegal: () -> Unit,
    onCheckUpdates: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val c = ChessTheme.colors
    val scrollState = rememberScrollState()
    val showHeaderDivider by remember { derivedStateOf { scrollState.value > 8 } }
    val headerDividerAlpha by animateFloatAsState(
        targetValue = if (showHeaderDivider) 1f else 0f,
        animationSpec = tween(160),
        label = "settingsHeaderDivider"
    )

    var expandedSection by remember { mutableStateOf<SettingsSection?>(null) }
    var showResetPuzzlesConfirm by remember { mutableStateOf(false) }
    var showResetStatsConfirm by remember { mutableStateOf(false) }
    var showResetSettingsConfirm by remember { mutableStateOf(false) }
    val groupOffsets = remember { mutableStateMapOf<SettingsSection, Int>() }
    val rowOffsets = remember { mutableStateMapOf<SettingsSection, Int>() }
    val styles3d = remember { PieceStyle.entries.filter { it.is3D } }
    val styles2d = remember { PieceStyle.entries.filter { !it.is3D } }

    LaunchedEffect(expandedSection) {
        val target = expandedSection ?: return@LaunchedEffect
        delay(140)
        val groupY = groupOffsets[target] ?: 0
        val rowY = rowOffsets[target] ?: 0
        scrollState.animateScrollTo((groupY + rowY - 12).coerceAtLeast(0))
    }

    val isChecking = uiState.updateState is UpdateState.Checking
    val hasUpdate = uiState.updateState is UpdateState.UpdateAvailable
    val spinAngle = if (isChecking) {
        val infiniteTransition = rememberInfiniteTransition(label = "updateSpin")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spinAngle"
        )
        animated
    } else {
        0f
    }

    val enabledDisplayCount = listOf(
        uiState.showCoordinates,
        uiState.showLegalHints,
        uiState.showLastMove,
        uiState.animatePieces,
        uiState.autoFlipPassAndPlay,
        uiState.showMoveHistory,
        uiState.showCapturedPieces,
        uiState.keepScreenAwake,
        uiState.autoQueenPromotion,
        uiState.showEvalBar,
        uiState.showCheckHighlight
    ).count { it }

    val enabledAudioCount = listOf(
        uiState.soundEnabled,
        uiState.hapticsEnabled,
        uiState.spokenMovesEnabled,
        uiState.lowTimeAlert
    ).count { it }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = c.screenBg,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                OutlineCloseButton(onClick = onClose)
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = c.divider,
                modifier = Modifier.alpha(headerDividerAlpha)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Live Board Preview (crisp square board)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SettingsGroupHeader("PREVIEW")
                        Text(
                            text = "${uiState.boardTheme.displayName} × ${uiState.pieceStyle.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                            letterSpacing = 0.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SettingsBoardPreview(
                        boardTheme = uiState.boardTheme,
                        pieceStyle = uiState.pieceStyle,
                        showCoordinates = uiState.showCoordinates,
                        showLegalHints = uiState.showLegalHints,
                        showLastMove = uiState.showLastMove
                    )
                }

                // 2. Appearance
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsGroupHeader("APPEARANCE")
                    AnimatedSegmentedToggle(
                        options = AppThemeMode.entries,
                        selected = uiState.themeMode,
                        labelOf = { it.label },
                        iconOf = { mode, isSel ->
                            when (mode) {
                                AppThemeMode.AUTO -> if (isSel) R.drawable.ic_ph_circle_half_fill else R.drawable.ic_ph_circle_half_regular
                                AppThemeMode.LIGHT -> if (isSel) R.drawable.ic_ph_sun_fill else R.drawable.ic_ph_sun_regular
                                AppThemeMode.DARK -> if (isSel) R.drawable.ic_ph_moon_fill else R.drawable.ic_ph_moon_regular
                            }
                        },
                        onSelect = onSelectThemeMode
                    )
                }

                // 3. Board & Pieces (single unified grouped card)
                Column(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val y = coords.positionInParent().y.toInt()
                        groupOffsets[SettingsSection.BOARD_THEME] = y
                        groupOffsets[SettingsSection.PIECES_3D] = y
                        groupOffsets[SettingsSection.PIECES_2D] = y
                    },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsGroupHeader("BOARD & PIECES")
                    SettingsCardGroup {
                        SettingsAccordionRow(
                            title = "Board Theme",
                            subtitle = uiState.boardTheme.displayName,
                            expanded = expandedSection == SettingsSection.BOARD_THEME,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsSection.BOARD_THEME) null else SettingsSection.BOARD_THEME
                            },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowOffsets[SettingsSection.BOARD_THEME] = coords.positionInParent().y.toInt()
                            },
                            leadingSlot = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .border(0.75.dp, c.border, RoundedCornerShape(9.dp))
                                ) {
                                    Column(Modifier.fillMaxSize()) {
                                        Row(Modifier.weight(1f)) {
                                            Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.lightSquare))
                                            Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.darkSquare))
                                        }
                                        Row(Modifier.weight(1f)) {
                                            Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.darkSquare))
                                            Box(Modifier.weight(1f).fillMaxSize().background(uiState.boardTheme.lightSquare))
                                        }
                                    }
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BoardTheme.entries.chunked(3).forEach { rowThemes ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        rowThemes.forEach { theme ->
                                            ThemeSwatchCard(
                                                theme = theme,
                                                selected = uiState.boardTheme == theme,
                                                onClick = { onSelectTheme(theme) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsInsetDivider()

                        val active3dStyle = if (uiState.pieceStyle.is3D) uiState.pieceStyle else PieceStyle.STAUNTY
                        SettingsAccordionRow(
                            title = "3D Pieces",
                            subtitle = if (uiState.pieceStyle.is3D) uiState.pieceStyle.displayName else "${styles3d.size} sets",
                            expanded = expandedSection == SettingsSection.PIECES_3D,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsSection.PIECES_3D) null else SettingsSection.PIECES_3D
                            },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowOffsets[SettingsSection.PIECES_3D] = coords.positionInParent().y.toInt()
                            },
                            leadingSlot = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(uiState.boardTheme.darkSquare),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ChessPieceGraphic(
                                        piece = Piece(PieceType.KNIGHT, PieceColor.WHITE),
                                        style = active3dStyle,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                styles3d.chunked(3).forEach { rowStyles ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        rowStyles.forEach { style ->
                                            PieceStyleSwatch(
                                                style = style,
                                                boardTheme = uiState.boardTheme,
                                                selected = uiState.pieceStyle == style,
                                                onClick = { onSelectPieceStyle(style) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowStyles.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        SettingsInsetDivider()

                        val active2dStyle = if (!uiState.pieceStyle.is3D) uiState.pieceStyle else PieceStyle.CBURNETT
                        SettingsAccordionRow(
                            title = "2D Pieces",
                            subtitle = if (!uiState.pieceStyle.is3D) uiState.pieceStyle.displayName else "${styles2d.size} sets",
                            expanded = expandedSection == SettingsSection.PIECES_2D,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsSection.PIECES_2D) null else SettingsSection.PIECES_2D
                            },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowOffsets[SettingsSection.PIECES_2D] = coords.positionInParent().y.toInt()
                            },
                            leadingSlot = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(uiState.boardTheme.lightSquare),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ChessPieceGraphic(
                                        piece = Piece(PieceType.QUEEN, PieceColor.BLACK),
                                        style = active2dStyle,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                styles2d.chunked(3).forEach { rowStyles ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        rowStyles.forEach { style ->
                                            PieceStyleSwatch(
                                                style = style,
                                                boardTheme = uiState.boardTheme,
                                                selected = uiState.pieceStyle == style,
                                                onClick = { onSelectPieceStyle(style) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowStyles.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Gameplay & Audio (single unified grouped card with perfectly aligned icon slots)
                Column(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val y = coords.positionInParent().y.toInt()
                        groupOffsets[SettingsSection.DISPLAY] = y
                        groupOffsets[SettingsSection.GAMEPLAY] = y
                        groupOffsets[SettingsSection.AUDIO] = y
                    },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsGroupHeader("GAMEPLAY")
                    SettingsCardGroup {
                        SettingsAccordionRow(
                            title = "Display Options",
                            subtitle = "$enabledDisplayCount of 11 on",
                            expanded = expandedSection == SettingsSection.DISPLAY,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsSection.DISPLAY) null else SettingsSection.DISPLAY
                            },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowOffsets[SettingsSection.DISPLAY] = coords.positionInParent().y.toInt()
                            },
                            leadingSlot = {
                                SettingsIconBadge(resId = R.drawable.ic_ph_gear_six_regular)
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                SettingsSubHeader("BOARD")
                                SettingsSwitchRow(
                                    title = "Coordinates",
                                    checked = uiState.showCoordinates,
                                    onCheckedChange = onToggleCoordinates
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Legal Move Dots",
                                    checked = uiState.showLegalHints,
                                    onCheckedChange = onToggleLegalHints
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Last Move Highlight",
                                    checked = uiState.showLastMove,
                                    onCheckedChange = onToggleLastMove
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Check Highlight",
                                    subtitle = "Red glow on checked King",
                                    checked = uiState.showCheckHighlight,
                                    onCheckedChange = onToggleCheckHighlight
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Piece Animations",
                                    subtitle = "Smooth move glide",
                                    checked = uiState.animatePieces,
                                    onCheckedChange = onToggleAnimatePieces
                                )

                                Spacer(Modifier.height(6.dp))
                                SettingsSubHeader("PLAY")
                                SettingsSwitchRow(
                                    title = "Live Eval Bar",
                                    subtitle = "Show position advantage above board",
                                    checked = uiState.showEvalBar,
                                    onCheckedChange = onToggleEvalBar
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Move History Bar",
                                    checked = uiState.showMoveHistory,
                                    onCheckedChange = onToggleMoveHistory
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Captured Pieces & Score",
                                    checked = uiState.showCapturedPieces,
                                    onCheckedChange = onToggleCapturedPieces
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Auto-Flip Board",
                                    subtitle = "Rotate each turn in Pass & Play",
                                    checked = uiState.autoFlipPassAndPlay,
                                    onCheckedChange = onToggleAutoFlip
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Auto-Queen Promotion",
                                    subtitle = "Promote pawns straight to Queen",
                                    checked = uiState.autoQueenPromotion,
                                    onCheckedChange = onToggleAutoQueen
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Keep Screen Awake",
                                    subtitle = "Prevent sleep while playing",
                                    checked = uiState.keepScreenAwake,
                                    onCheckedChange = onToggleKeepAwake
                                )
                            }
                        }

                        SettingsInsetDivider()

                        SettingsAccordionRow(
                            title = "Controls & Gameplay",
                            subtitle = "${uiState.moveInputMode.label} × ${uiState.computerPace.label}",
                            expanded = expandedSection == SettingsSection.GAMEPLAY,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsSection.GAMEPLAY) null else SettingsSection.GAMEPLAY
                            },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowOffsets[SettingsSection.GAMEPLAY] = coords.positionInParent().y.toInt()
                            },
                            leadingSlot = {
                                SettingsIconBadge(resId = R.drawable.ic_ph_game_controller_regular)
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsSwitchRow(
                                    title = "Confirm Moves",
                                    subtitle = "Tap Confirm before committing a move",
                                    checked = uiState.confirmMoves,
                                    onCheckedChange = onToggleConfirmMoves
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSegmentedControlRow(
                                    label = "Move Input",
                                    options = MoveInputMode.entries,
                                    selected = uiState.moveInputMode,
                                    labelOf = { it.label },
                                    onSelect = onSelectMoveInput
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSegmentedControlRow(
                                    label = "Animation Speed",
                                    options = AnimationSpeed.entries,
                                    selected = uiState.animationSpeed,
                                    labelOf = { it.label },
                                    onSelect = onSelectAnimationSpeed
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSegmentedControlRow(
                                    label = "Computer Pace",
                                    options = ComputerPace.entries,
                                    selected = uiState.computerPace,
                                    labelOf = { it.label },
                                    onSelect = onSelectComputerPace
                                )
                                Spacer(Modifier.height(2.dp))
                            }
                        }

                        SettingsInsetDivider()

                        SettingsAccordionRow(
                            title = "Sound & Haptics",
                            subtitle = "${uiState.soundPack.displayName} × $enabledAudioCount/4",
                            expanded = expandedSection == SettingsSection.AUDIO,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsSection.AUDIO) null else SettingsSection.AUDIO
                            },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowOffsets[SettingsSection.AUDIO] = coords.positionInParent().y.toInt()
                            },
                            leadingSlot = {
                                SettingsIconBadge(resId = R.drawable.ic_ph_broadcast_regular)
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                SettingsSwitchRow(
                                    title = "Sound Effects",
                                    subtitle = "Play sound on moves, captures & check",
                                    checked = uiState.soundEnabled,
                                    onCheckedChange = onToggleSound
                                )
                                AnimatedVisibility(
                                    visible = uiState.soundEnabled,
                                    enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "SOUND THEME (TAP TO PREVIEW)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = c.textMuted,
                                            letterSpacing = 0.8.sp
                                        )
                                        SoundPack.entries.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pair.forEach { pack ->
                                                    val isSel = uiState.soundPack == pack
                                                    val chipBg by animateColorAsState(
                                                        targetValue = if (isSel) c.cardSelectedBg else c.screenBg,
                                                        animationSpec = tween(160),
                                                        label = "soundPackBg"
                                                    )
                                                    val chipBorder by animateColorAsState(
                                                        targetValue = if (isSel) c.borderSelected else c.border,
                                                        animationSpec = tween(160),
                                                        label = "soundPackBorder"
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(chipBg)
                                                            .border(
                                                                width = if (isSel) 1.5.dp else 1.dp,
                                                                color = chipBorder,
                                                                shape = RoundedCornerShape(12.dp)
                                                            )
                                                            .clickable { onSelectSoundPack(pack) }
                                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                                        ) {
                                                            Text(
                                                                text = pack.displayName,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                                                color = c.textPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = pack.subtitle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontSize = 10.sp,
                                                                color = c.textSecondary,
                                                                letterSpacing = 0.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (isSel) {
                                                            Spacer(Modifier.width(4.dp))
                                                            PhosphorIcon(
                                                                resId = R.drawable.ic_ph_check_regular,
                                                                contentDescription = null,
                                                                tint = c.iconActive,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Haptic Feedback",
                                    subtitle = "Subtle vibration on moves & check",
                                    checked = uiState.hapticsEnabled,
                                    onCheckedChange = onToggleHaptics
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Low-Time Alert",
                                    subtitle = "Alert when clock drops below 30s",
                                    checked = uiState.lowTimeAlert,
                                    onCheckedChange = onToggleLowTimeAlert
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                SettingsSwitchRow(
                                    title = "Spoken Moves",
                                    subtitle = "Announce moves aloud",
                                    checked = uiState.spokenMovesEnabled,
                                    onCheckedChange = onToggleSpokenMoves
                                )
                            }
                        }
                    }
                }

                // 5. Progress (Stats & Streaks)
                Column(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        groupOffsets[SettingsSection.STATS] = coords.positionInParent().y.toInt()
                    },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsGroupHeader("PROGRESS")
                    SettingsCardGroup {
                        SettingsAccordionRow(
                            title = "Stats & Streaks",
                            subtitle = "${uiState.stats.wins}W × ${uiState.stats.draws}D × ${uiState.stats.losses}L",
                            expanded = expandedSection == SettingsSection.STATS,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsSection.STATS) null else SettingsSection.STATS
                            },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                rowOffsets[SettingsSection.STATS] = coords.positionInParent().y.toInt()
                            },
                            leadingSlot = {
                                SettingsIconBadge(resId = R.drawable.ic_ph_chart_bar_regular)
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(c.screenBg)
                                        .border(0.75.dp, c.border, RoundedCornerShape(14.dp))
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatPillCell("GAMES", uiState.stats.gamesPlayed, Modifier.weight(1f))
                                    StatPillCell("WINS", uiState.stats.wins, Modifier.weight(1f))
                                    StatPillCell("DRAWS", uiState.stats.draws, Modifier.weight(1f))
                                    StatPillCell("LOSSES", uiState.stats.losses, Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Win Streak",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = c.textPrimary
                                        )
                                        Text(
                                            text = "Current ${uiState.stats.currentStreak} × Best ${uiState.stats.bestStreak}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = c.textSecondary
                                        )
                                    }
                                    if (uiState.stats.gamesPlayed > 0) {
                                        TextButton(
                                            onClick = { showResetStatsConfirm = true },
                                            shape = CircleShape
                                        ) {
                                            Text("Reset", color = c.danger)
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenMatchHistory)
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Match History",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = c.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${uiState.matchHistory.size} saved",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = c.textSecondary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    PhosphorIcon(
                                        resId = R.drawable.ic_ph_caret_right_regular,
                                        contentDescription = null,
                                        tint = c.textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. App & Updates
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsGroupHeader("APP")
                    SettingsCardGroup {
                        SettingsActionRow(
                            title = "Changelog",
                            iconRes = R.drawable.ic_ph_list_bullets_regular,
                            onClick = onOpenChangelog
                        )
                        SettingsInsetDivider()
                        SettingsActionRow(
                            title = "Legal",
                            iconRes = R.drawable.ic_ph_info_regular,
                            onClick = onOpenLegal
                        )
                        SettingsInsetDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isChecking, onClick = onCheckUpdates)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (hasUpdate) c.cardSelectedBg else c.cardElevatedBg),
                                contentAlignment = Alignment.Center
                            ) {
                                PhosphorIcon(
                                    resId = if (hasUpdate) {
                                        R.drawable.ic_ph_download_simple_regular
                                    } else {
                                        R.drawable.ic_ph_arrows_clockwise_regular
                                    },
                                    contentDescription = null,
                                    tint = if (isChecking || hasUpdate) c.iconActive else c.iconDefault,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .rotate(if (isChecking) spinAngle else 0f)
                                )
                                if (hasUpdate) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(c.danger)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = when {
                                    isChecking -> "Checking for Updates"
                                    hasUpdate -> "Update Available"
                                    else -> "Check for Updates"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.textSecondary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.cardElevatedBg)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // 7. Separate Reset Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsGroupHeader("RESET")
                    SettingsCardGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showResetPuzzlesConfirm = true }
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reset Puzzle Progress",
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${uiState.solvedPuzzleIds.size}/${uiState.totalPuzzleCount}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = c.textSecondary
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = c.divider,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showResetSettingsConfirm = true }
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reset Default Settings",
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.danger,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showResetPuzzlesConfirm) {
        AlertDialog(
            onDismissRequest = { showResetPuzzlesConfirm = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Reset Puzzle Progress?") },
            text = { Text("Clear all solved puzzle checkmarks so you can replay them from scratch?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBg, contentColor = c.accentFg),
                    onClick = {
                        showResetPuzzlesConfirm = false
                        onResetPuzzles()
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { showResetPuzzlesConfirm = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    if (showResetStatsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetStatsConfirm = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Reset Stats & Streaks?") },
            text = { Text("Clear your recorded wins, draws, losses, and win streak counters?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                    onClick = {
                        showResetStatsConfirm = false
                        onResetStats()
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { showResetStatsConfirm = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    if (showResetSettingsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSettingsConfirm = false },
            containerColor = c.cardBg,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Reset Default Settings?") },
            text = { Text("Restore Appearance, Board Theme, Pieces, Display, Controls, and Sound settings to defaults?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                    onClick = {
                        showResetSettingsConfirm = false
                        onResetSettings()
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(shape = CircleShape, onClick = { showResetSettingsConfirm = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ChessTheme.colors.textMuted,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
private fun SettingsSubHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        color = ChessTheme.colors.textMuted,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun SettingsCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.cardBg)
            .border(1.dp, c.border, shape),
        content = content
    )
}

@Composable
private fun SettingsInsetDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = ChessTheme.colors.divider,
        modifier = Modifier.padding(start = 60.dp, end = 16.dp)
    )
}

@Composable
private fun SettingsIconBadge(
    @DrawableRes resId: Int,
    tint: Color = ChessTheme.colors.iconDefault
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(ChessTheme.colors.cardElevatedBg),
        contentAlignment = Alignment.Center
    ) {
        PhosphorIcon(
            resId = resId,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit
) {
    val c = ChessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(resId = iconRes)
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        PhosphorIcon(
            resId = R.drawable.ic_ph_caret_right_regular,
            contentDescription = null,
            tint = c.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingsAccordionRow(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    leadingSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = ChessTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "accordionChevron"
    )
    val rowBg by animateColorAsState(
        targetValue = if (expanded) c.cardSelectedBg.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(220, easing = SmoothDecelEasing),
        label = "accordionRowBg"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingSlot()
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            PhosphorIcon(
                resId = R.drawable.ic_ph_caret_right_regular,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = if (expanded) c.textPrimary else c.textMuted,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(280, easing = SmoothDecelEasing)) + fadeIn(tween(220, easing = SmoothDecelEasing)),
            exit = shrinkVertically(tween(220, easing = SmoothDecelEasing)) + fadeOut(tween(150))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.screenBg.copy(alpha = 0.42f))
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                content()
            }
        }
    }
}

@Composable
private fun <T> SettingsSegmentedControlRow(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = ChessTheme.colors.textPrimary
        )
        AnimatedSegmentedToggle(
            options = options,
            selected = selected,
            labelOf = labelOf,
            onSelect = onSelect
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    val c = ChessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        MinimalOutlinedSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun StatPillCell(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val animatedVal by animateIntAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 360),
        label = "statRoll"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = animatedVal.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = c.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = c.textMuted,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun SettingsBoardPreview(
    boardTheme: BoardTheme,
    pieceStyle: PieceStyle,
    showCoordinates: Boolean,
    showLegalHints: Boolean,
    showLastMove: Boolean
) {
    val c = ChessTheme.colors
    val previewRows = remember {
        listOf(
            listOf(
                Piece(PieceType.ROOK, PieceColor.BLACK),
                Piece(PieceType.KNIGHT, PieceColor.BLACK),
                Piece(PieceType.QUEEN, PieceColor.BLACK),
                Piece(PieceType.KING, PieceColor.BLACK)
            ),
            listOf(
                Piece(PieceType.PAWN, PieceColor.WHITE),
                null,
                Piece(PieceType.BISHOP, PieceColor.WHITE),
                Piece(PieceType.KING, PieceColor.WHITE)
            )
        )
    }
    val files = listOf("a", "b", "c", "d")
    val ranks = listOf("2", "1")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RectangleShape)
            .border(1.dp, c.border, RectangleShape)
    ) {
        previewRows.forEachIndexed { r, rowPieces ->
            Row(modifier = Modifier.fillMaxWidth().height(70.dp)) {
                rowPieces.forEachIndexed { col, piece ->
                    val isLight = (r + col) % 2 == 0
                    val isLastMoveSq = showLastMove && r == 1 && col == 2
                    val sqColor by animateColorAsState(
                        targetValue = when {
                            isLastMoveSq -> boardTheme.lastMoveLight
                            isLight -> boardTheme.lightSquare
                            else -> boardTheme.darkSquare
                        },
                        animationSpec = tween(220),
                        label = "previewSq"
                    )
                    val coordColor = if (isLight) boardTheme.darkSquare else boardTheme.lightSquare

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(sqColor)
                            .then(
                                if (isLastMoveSq) {
                                    Modifier.border(1.5.dp, boardTheme.lastMoveAccent.copy(alpha = 0.72f), RectangleShape)
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (piece != null) {
                            ChessPieceGraphic(
                                piece = piece,
                                style = pieceStyle,
                                modifier = Modifier.size(54.dp)
                            )
                        } else if (showLegalHints) {
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(coordColor.copy(alpha = 0.55f))
                            )
                        }

                        if (showCoordinates && col == 0) {
                            Text(
                                text = ranks[r],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = coordColor,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 4.dp, top = 2.dp)
                            )
                        }
                        if (showCoordinates && r == 1) {
                            Text(
                                text = files[col],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = coordColor,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 4.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
            }
        }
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
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = if (selected) 1.5.dp else 0.75.dp,
                    color = if (selected) c.borderSelected else c.border,
                    shape = RoundedCornerShape(8.dp)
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PieceStyleSwatch(
    style: PieceStyle,
    boardTheme: BoardTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) c.cardSelectedBg else Color.Transparent,
        animationSpec = tween(180),
        label = "pieceStyleBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) c.textPrimary else c.textSecondary,
        animationSpec = tween(180),
        label = "pieceStyleLabel"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = if (selected) 1.5.dp else 0.75.dp,
                    color = if (selected) c.borderSelected else c.border,
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(boardTheme.darkSquare),
                contentAlignment = Alignment.Center
            ) {
                ChessPieceGraphic(
                    piece = Piece(PieceType.KING, PieceColor.WHITE),
                    style = style,
                    modifier = Modifier.size(27.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(boardTheme.lightSquare),
                contentAlignment = Alignment.Center
            ) {
                ChessPieceGraphic(
                    piece = Piece(PieceType.KNIGHT, PieceColor.BLACK),
                    style = style,
                    modifier = Modifier.size(27.dp)
                )
            }
        }
        Text(
            text = style.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = labelColor,
            letterSpacing = 0.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
