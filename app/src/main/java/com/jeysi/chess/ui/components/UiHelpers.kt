package com.jeysi.chess.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.chess.R
import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.model.ProfileAvatar
import com.jeysi.chess.model.SidePreference
import com.jeysi.chess.model.TimeControl
import com.jeysi.chess.model.TimeControlCategory
import com.jeysi.chess.ui.theme.ChessTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared silky deceleration easing curve used across screen transitions, sheets, and accordions.
 */
val SmoothDecelEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Tactile Phosphor icon button with smooth spring press compression and click rotation/pop animation.
 */
@Composable
fun AnimatedIconButton(
    @DrawableRes resId: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ChessTheme.colors.iconDefault,
    iconSize: Dp = 21.dp,
    touchSize: Dp = 42.dp,
    clickRotationDelta: Float = 0f,
    outlined: Boolean = false
) {
    val c = ChessTheme.colors
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "iconPressScale"
    )
    val clickPop = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }

    Box(
        modifier = modifier
            .size(touchSize)
            .graphicsLayer {
                val s = pressScale * clickPop.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .then(
                if (outlined) {
                    Modifier
                        .background(c.cardBg)
                        .border(1.dp, c.border, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                scope.launch {
                    clickPop.snapTo(0.84f)
                    clickPop.animateTo(
                        1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                    )
                }
                if (clickRotationDelta != 0f) {
                    scope.launch {
                        rotation.animateTo(
                            rotation.value + clickRotationDelta,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                }
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        PhosphorIcon(
            resId = resId,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { rotationZ = rotation.value }
        )
    }
}

@Composable
fun OutlineCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedIconButton(
        resId = R.drawable.ic_ph_x_regular,
        contentDescription = "Close",
        onClick = onClick,
        tint = ChessTheme.colors.textPrimary,
        iconSize = 18.dp,
        touchSize = 38.dp,
        clickRotationDelta = 90f,
        outlined = false,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmoothBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = ChessTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 250, easing = SmoothDecelEasing),
        label = "sheetAlpha"
    )
    val contentSlide by animateDpAsState(
        targetValue = if (entered) 0.dp else 16.dp,
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sheetSlide"
    )

    val dismissSmoothly: () -> Unit = {
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.cardBg,
        contentColor = c.textPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(c.border)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .graphicsLayer { translationY = contentSlide.toPx() }
                .alpha(contentAlpha)
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (headerAction != null) {
                    headerAction()
                    Spacer(Modifier.width(10.dp))
                }
                OutlineCloseButton(onClick = dismissSmoothly)
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun AnimatedSideToggle(
    selected: SidePreference,
    onSelect: (SidePreference) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val options = SidePreference.entries
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val pillWidth = 60.dp
    val totalWidth = pillWidth * options.size + 6.dp
    val thumbOffset by animateDpAsState(
        targetValue = pillWidth * selectedIndex,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sideToggleSlide"
    )

    Box(
        modifier = modifier
            .width(totalWidth)
            .height(34.dp)
            .clip(CircleShape)
            .background(c.toggleTrackBg)
            .border(1.dp, c.border, CircleShape)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(pillWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(c.accentBg)
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEach { option ->
                val isSel = option == selected
                val labelColor by animateColorAsState(
                    targetValue = if (isSel) c.accentFg else c.textSecondary,
                    animationSpec = tween(180),
                    label = "sideLabelColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileAvatarBadge(
    avatar: ProfileAvatar,
    sizeDp: Dp,
    modifier: Modifier = Modifier
) {
    val iconRes = when (avatar) {
        ProfileAvatar.CLASSIC -> R.drawable.ic_ph_user_fill
        ProfileAvatar.EMERALD -> R.drawable.ic_ph_chess_pawn_regular
        ProfileAvatar.ROYAL -> R.drawable.ic_ph_crown_fill
        ProfileAvatar.GOLD -> R.drawable.ic_ph_trophy_fill
        ProfileAvatar.CRIMSON -> R.drawable.ic_ph_strategy_regular
        ProfileAvatar.VIOLET -> R.drawable.ic_ph_chess_knight_regular
        ProfileAvatar.TEAL -> R.drawable.ic_ph_game_controller_regular
        ProfileAvatar.ROSE -> R.drawable.ic_ph_robot_fill
    }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color(avatar.bgHex)),
        contentAlignment = Alignment.Center
    ) {
        PhosphorIcon(
            resId = iconRes,
            contentDescription = avatar.label,
            tint = Color(avatar.fgHex),
            modifier = Modifier.size(sizeDp * 0.52f)
        )
    }
}

@Composable
fun AnimatedColorToggle(
    selected: PieceColor,
    onSelect: (PieceColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val pillWidth = 64.dp
    val totalWidth = pillWidth * 2 + 6.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (selected == PieceColor.WHITE) 0.dp else pillWidth,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "colorToggleSlide"
    )
    val whiteTextColor by animateColorAsState(
        targetValue = if (selected == PieceColor.WHITE) c.accentFg else c.textSecondary,
        animationSpec = tween(180),
        label = "whiteLabelColor"
    )
    val blackTextColor by animateColorAsState(
        targetValue = if (selected == PieceColor.BLACK) c.accentFg else c.textSecondary,
        animationSpec = tween(180),
        label = "blackLabelColor"
    )

    Box(
        modifier = modifier
            .width(totalWidth)
            .height(34.dp)
            .clip(CircleShape)
            .background(c.toggleTrackBg)
            .border(1.dp, c.border, CircleShape)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(pillWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(c.accentBg)
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(PieceColor.WHITE) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "White",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected == PieceColor.WHITE) FontWeight.SemiBold else FontWeight.Medium,
                    color = whiteTextColor
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(PieceColor.BLACK) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Black",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected == PieceColor.BLACK) FontWeight.SemiBold else FontWeight.Medium,
                    color = blackTextColor
                )
            }
        }
    }
}

@Composable
fun <T> AnimatedSegmentedToggle(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    iconOf: ((option: T, isSelected: Boolean) -> Int)? = null
) {
    val c = ChessTheme.colors
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(CircleShape)
            .background(c.toggleTrackBg)
            .border(1.dp, c.border, CircleShape)
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
            label = "segmentedSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(c.accentBg)
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEach { option ->
                val isSel = option == selected
                val labelColor by animateColorAsState(
                    targetValue = if (isSel) c.accentFg else c.textSecondary,
                    animationSpec = tween(180),
                    label = "segLabelColor"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(option) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (iconOf != null) {
                        PhosphorIcon(
                            resId = iconOf(option, isSel),
                            contentDescription = null,
                            tint = labelColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor
                    )
                }
            }
        }
    }
}

private enum class TimeSheetTab(val label: String) {
    PRESETS("Presets"),
    CUSTOM("Custom")
}

@Composable
fun TimeControlSheet(
    selected: TimeControl,
    onSelect: (TimeControl) -> Unit,
    onDismiss: () -> Unit,
    showUnlimited: Boolean = true
) {
    val c = ChessTheme.colors
    var activeTab by remember(selected.id) {
        mutableStateOf(if (selected.isCustom) TimeSheetTab.CUSTOM else TimeSheetTab.PRESETS)
    }
    var customMinutes by remember(selected.id) {
        mutableIntStateOf(if (selected.isUnlimited) 10 else selected.initialMinutes.coerceIn(1, 180))
    }
    var customIncrement by remember(selected.id) {
        mutableIntStateOf(selected.incrementSeconds.coerceIn(0, 60))
    }

    SmoothBottomSheet(
        title = "Time Control",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedSegmentedToggle(
                options = TimeSheetTab.entries,
                selected = activeTab,
                labelOf = { it.label },
                onSelect = { activeTab = it }
            )

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                label = "timeSheetTab"
            ) { tab ->
                if (tab == TimeSheetTab.PRESETS) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val timedCategories = listOf(
                            TimeControlCategory.BULLET,
                            TimeControlCategory.BLITZ,
                            TimeControlCategory.RAPID
                        )
                        timedCategories.forEach { category ->
                            val items = TimeControl.presets.filter { it.category == category }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = category.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textMuted,
                                    letterSpacing = 1.1.sp,
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items.forEach { tc ->
                                        val isSel = selected.id == tc.id
                                        val tileBg by animateColorAsState(
                                            targetValue = if (isSel) c.accentBg else c.screenBg,
                                            animationSpec = tween(160),
                                            label = "tcBg"
                                        )
                                        val tileBorder by animateColorAsState(
                                            targetValue = if (isSel) c.accentBg else c.border,
                                            animationSpec = tween(160),
                                            label = "tcBorder"
                                        )
                                        val primaryFg by animateColorAsState(
                                            targetValue = if (isSel) c.accentFg else c.textPrimary,
                                            animationSpec = tween(160),
                                            label = "tcFg"
                                        )
                                        val secondaryFg by animateColorAsState(
                                            targetValue = if (isSel) c.accentFg.copy(alpha = 0.72f) else c.textSecondary,
                                            animationSpec = tween(160),
                                            label = "tcSub"
                                        )
                                        val subText = if (tc.incrementSeconds > 0) {
                                            "${tc.initialMinutes}m × +${tc.incrementSeconds}s"
                                        } else {
                                            "${tc.initialMinutes} min"
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .tactilePressScale(pressedScale = 0.96f) {
                                                    onSelect(tc)
                                                    onDismiss()
                                                }
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tileBg)
                                                .border(if (isSel) 1.5.dp else 1.dp, tileBorder, RoundedCornerShape(16.dp))
                                                .padding(vertical = 12.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tc.label,
                                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = primaryFg
                                            )
                                            Text(
                                                text = subText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                fontSize = 10.sp,
                                                letterSpacing = 0.sp,
                                                color = secondaryFg
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showUnlimited) {
                            val unlimited = TimeControl.presets.first { it.isUnlimited }
                            val isSel = selected.id == unlimited.id
                            val rowBg by animateColorAsState(
                                targetValue = if (isSel) c.cardSelectedBg else c.screenBg,
                                animationSpec = tween(160),
                                label = "unlimitedBg"
                            )
                            val rowBorder by animateColorAsState(
                                targetValue = if (isSel) c.borderSelected else c.border,
                                animationSpec = tween(160),
                                label = "unlimitedBorder"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactilePressScale(pressedScale = 0.985f) {
                                        onSelect(unlimited)
                                        onDismiss()
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rowBg)
                                    .border(if (isSel) 1.5.dp else 1.dp, rowBorder, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "Unlimited",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = "No clock × Play at your own pace",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                SheetCheckCircle(selected = isSel)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Crisp centered custom readout
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(c.screenBg)
                                .border(1.dp, c.border, RoundedCornerShape(18.dp))
                                .padding(vertical = 18.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${customMinutes}+${customIncrement}",
                                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            val incCaption = if (customIncrement == 0) "No increment" else "+$customIncrement sec per move"
                            Text(
                                text = "$customMinutes min per side × $incCaption",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = c.textSecondary
                            )
                        }

                        // Unified stepper card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(c.screenBg)
                                .border(1.dp, c.border, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            CustomTimeStepperRow(
                                label = "Minutes per side",
                                valueText = "$customMinutes min",
                                canDecrease = customMinutes > 1,
                                canIncrease = customMinutes < 180,
                                onDecrease = {
                                    val step = when {
                                        customMinutes > 60 -> 10
                                        customMinutes > 20 -> 5
                                        else -> 1
                                    }
                                    customMinutes = (customMinutes - step).coerceAtLeast(1)
                                },
                                onIncrease = {
                                    val step = when {
                                        customMinutes >= 60 -> 10
                                        customMinutes >= 20 -> 5
                                        else -> 1
                                    }
                                    customMinutes = (customMinutes + step).coerceAtMost(180)
                                }
                            )

                            HorizontalDivider(thickness = 0.5.dp, color = c.divider)

                            CustomTimeStepperRow(
                                label = "Increment per move",
                                valueText = "+${customIncrement} sec",
                                canDecrease = customIncrement > 0,
                                canIncrease = customIncrement < 60,
                                onDecrease = {
                                    val step = if (customIncrement > 15) 5 else 1
                                    customIncrement = (customIncrement - step).coerceAtLeast(0)
                                },
                                onIncrease = {
                                    val step = if (customIncrement >= 15) 5 else 1
                                    customIncrement = (customIncrement + step).coerceAtMost(60)
                                }
                            )
                        }

                        val applyInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                onSelect(TimeControl.custom(customMinutes, customIncrement))
                                onDismiss()
                            },
                            interactionSource = applyInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accentBg,
                                contentColor = c.accentFg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .pressBounce(applyInteraction)
                        ) {
                            Text(
                                text = "Apply ${customMinutes}+${customIncrement}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetCheckCircle(selected: Boolean) {
    val c = ChessTheme.colors
    val fill by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.cardBg,
        animationSpec = tween(160),
        label = "sheetCheckFill"
    )
    val stroke by animateColorAsState(
        targetValue = if (selected) c.accentBg else c.border,
        animationSpec = tween(160),
        label = "sheetCheckStroke"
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
private fun CustomTimeStepperRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    val c = ChessTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = c.textSecondary
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperCircleButton(
                symbol = "−",
                enabled = canDecrease,
                onClick = onDecrease
            )
            StepperCircleButton(
                symbol = "+",
                enabled = canIncrease,
                onClick = onIncrease
            )
        }
    }
}

@Composable
private fun StepperCircleButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val c = ChessTheme.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .alpha(if (enabled) 1f else 0.32f)
            .clip(CircleShape)
            .background(c.cardBg)
            .border(1.dp, c.border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = c.textPrimary
        )
    }
}

/**
 * Tactile spring press-down + bounce-back clickable modifier (no default ripple).
 */
fun Modifier.tactilePressScale(
    pressedScale: Float = 0.97f,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium),
        label = "tactilePressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Press-bounce transform paired with an existing Material Button's [interactionSource].
 */
fun Modifier.pressBounce(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium),
        label = "pressBounce"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Minimal Pill Switch with Check/Dash:
 * Sleek pill track with a crisp sliding thumb that stretches smoothly on press
 * and displays a tiny checkmark when ON or a clean horizontal dash when OFF.
 */
@Composable
fun MinimalOutlinedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ChessTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val trackBg by animateColorAsState(
        targetValue = if (checked) c.accentBg else c.toggleTrackBg,
        animationSpec = tween(durationMillis = 210),
        label = "pillSwitchTrackBg"
    )
    val trackBorder by animateColorAsState(
        targetValue = if (checked) c.accentBg else c.border,
        animationSpec = tween(durationMillis = 210),
        label = "pillSwitchTrackBorder"
    )
    val thumbBg by animateColorAsState(
        targetValue = if (checked) c.accentFg else c.cardBg,
        animationSpec = tween(durationMillis = 210),
        label = "pillSwitchThumbBg"
    )
    val glyphColor by animateColorAsState(
        targetValue = if (checked) c.accentBg else c.textMuted,
        animationSpec = tween(durationMillis = 210),
        label = "pillSwitchGlyphColor"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 210),
        label = "pillSwitchCheckProgress"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "pillSwitchOffset"
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed) 26.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "pillSwitchStretch"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackBg)
            .border(1.dp, trackBorder, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = if (pressed && checked) thumbOffset - 4.dp else thumbOffset)
                .width(thumbWidth)
                .height(22.dp)
                .clip(CircleShape)
                .background(thumbBg),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(10.dp)) {
                val strokeW = size.minDimension * 0.20f
                val w = size.width
                val h = size.height
                val p = checkProgress
                // Morph cleanly from horizontal dash (p=0) to crisp checkmark (p=1)
                val x1 = w * (0.18f - 0.04f * p)
                val y1 = h * (0.50f + 0.04f * p)
                val x2 = w * (0.50f - 0.10f * p)
                val y2 = h * (0.50f + 0.28f * p)
                val x3 = w * (0.82f + 0.06f * p)
                val y3 = h * (0.50f - 0.26f * p)
                drawLine(
                    color = glyphColor,
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = glyphColor,
                    start = Offset(x2, y2),
                    end = Offset(x3, y3),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Gentle one-shot staggered fade + slide-up entrance animation via GPU graphicsLayer.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    delayStepMs: Int = 34,
    offsetYDp: Float = 12f
): Modifier = composed {
    val progress = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { offsetYDp.dp.toPx() }
    LaunchedEffect(Unit) {
        val waitMs = (index.coerceIn(0, 10) * delayStepMs).toLong()
        if (waitMs > 0L) delay(waitMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = SmoothDecelEasing)
        )
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}
