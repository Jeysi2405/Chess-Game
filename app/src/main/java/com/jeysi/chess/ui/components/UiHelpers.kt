package com.jeysi.chess.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeysi.chess.R
import com.jeysi.chess.engine.PieceColor
import kotlinx.coroutines.launch

/**
 * Tactile Phosphor icon button with smooth spring press compression and click rotation/pop animation.
 */
@Composable
fun AnimatedIconButton(
    @DrawableRes resId: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Dp = 21.dp,
    touchSize: Dp = 42.dp,
    clickRotationDelta: Float = 0f,
    outlined: Boolean = false
) {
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
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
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
        tint = MaterialTheme.colorScheme.onSurface,
        iconSize = 16.dp,
        touchSize = 36.dp,
        clickRotationDelta = 90f,
        outlined = true,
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "sheetAlpha"
    )
    val contentSlide by animateDpAsState(
        targetValue = if (entered) 0.dp else 18.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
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
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline)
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
fun AnimatedColorToggle(
    selected: PieceColor,
    onSelect: (PieceColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillWidth = 64.dp
    val totalWidth = pillWidth * 2 + 6.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (selected == PieceColor.WHITE) 0.dp else pillWidth,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "colorToggleSlide"
    )
    val whiteTextColor by animateColorAsState(
        targetValue = if (selected == PieceColor.WHITE) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "whiteLabelColor"
    )
    val blackTextColor by animateColorAsState(
        targetValue = if (selected == PieceColor.BLACK) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "blackLabelColor"
    )

    Box(
        modifier = modifier
            .width(totalWidth)
            .height(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(pillWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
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
