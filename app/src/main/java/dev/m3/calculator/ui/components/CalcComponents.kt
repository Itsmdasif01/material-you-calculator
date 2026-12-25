package dev.m3.calculator.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.m3.calculator.ui.theme.JakartaUiFont
import dev.m3.calculator.ui.theme.LocalCalcPalette

/**
 * Unified Material 3 Switch with clear visible pill track in both ON and OFF states,
 * crisp outline when OFF, solid accent when ON, and check icon inside thumb when ON.
 */
@Composable
fun CalcSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val pal = LocalCalcPalette.current
    val haptics = LocalHapticFeedback.current
    Switch(
        checked = checked,
        onCheckedChange = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(it)
        },
        modifier = if (compact) modifier.scale(0.84f) else modifier,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = pal.accent,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        } else null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = pal.accentText,
            checkedTrackColor = pal.accent,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = pal.mutedText,
            uncheckedTrackColor = pal.surfaceChip,
            uncheckedBorderColor = if (pal.isLight) Color(0xFF6B5B53) else pal.mutedText.copy(alpha = 0.65f)
        )
    )
}

/**
 * Pure 1:1 full-round circular keypad key with tactile top rim, spring scale press physics,
 * optional Expressive shape morph (only when user enables it in Settings), haptics, and sound.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CircularCalcKey(
    size: Dp,
    containerColor: Color,
    contentColor: Color,
    contentDesc: String,
    hapticsEnabled: Boolean,
    reduceMotion: Boolean,
    expressivePress: Boolean,
    onSound: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val pal = LocalCalcPalette.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale = if (reduceMotion) {
        1f
    } else {
        val animScale by animateFloatAsState(
            targetValue = if (pressed) 0.94f else 1f,
            animationSpec = if (pressed) {
                androidx.compose.animation.core.tween(durationMillis = 60)
            } else {
                spring(dampingRatio = 0.85f, stiffness = 950f)
            },
            label = "keyScale"
        )
        animScale
    }

    val shape = if (expressivePress && !reduceMotion) {
        val corner by animateDpAsState(
            targetValue = if (pressed) size * 0.28f else size / 2f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 800f),
            label = "keyCorner"
        )
        RoundedCornerShape(corner)
    } else {
        CircleShape
    }

    val rimBorder = remember(pal.keyRim) { BorderStroke(0.75.dp, pal.keyRim) }
    val rippleInd = remember(contentColor) { ripple(color = contentColor.copy(alpha = 0.2f)) }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(containerColor, shape)
            .border(rimBorder, shape)
            .semantics { contentDescription = contentDesc }
            .combinedClickable(
                interactionSource = interaction,
                indication = rippleInd,
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSound()
                    onClick()
                },
                onLongClick = onLongClick?.let { long ->
                    {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        long()
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun PillChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    val pal = LocalCalcPalette.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) pal.accent else pal.surfaceChip,
        contentColor = if (active) pal.accentText else pal.mutedText,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .size(width = Dp.Unspecified, height = height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JakartaUiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalCalcPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = pal.surfaceElevated,
        border = BorderStroke(1.dp, pal.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}
