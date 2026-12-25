package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.dotTextStyle
import kotlin.math.roundToInt

/** Space between neighbouring tiles: they read as one block, cut by thin black lines. */
val TileGap = 3.dp
val TileShape = RoundedCornerShape(16.dp)

/** Shape of one row in a list that looks like a single tile cut into rows. */
fun groupedRowShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 16.dp else 4.dp
    val bottom = if (index == count - 1) 16.dp else 4.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
fun NothingTile(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = TileShape, color = GraphiteCard, content = body)
    } else {
        Surface(modifier = modifier, shape = TileShape, color = GraphiteCard, content = body)
    }
}

/** Short uppercase caption in dot-matrix type. */
@Composable
fun DotLabel(text: String, modifier: Modifier = Modifier, color: Color = TextSecondary, size: Int = 16) {
    Text(
        text = text.uppercase(),
        style = dotTextStyle(size),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
        modifier = modifier.padding(start = 4.dp, top = 22.dp, bottom = 10.dp)
    )
}

/** Round option with a caption below. The chosen one turns white. */
@Composable
fun CircleOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circleSize: Dp = 52.dp,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .widthIn(min = 56.dp)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .clip(CircleShape)
                .background(if (selected) TextPrimary else GraphiteElevated)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (selected) OledBlack else TextSecondary,
                content = content
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimary else TextMuted,
            maxLines = 1
        )
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    container: Color = GraphiteCard
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (selected) TextPrimary else container,
            contentColor = if (selected) OledBlack else TextPrimary,
            disabledContainerColor = container,
            disabledContentColor = TextMuted
        ),
        modifier = modifier.size(size)
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(iconSize))
    }
}

/** The one red button of a screen. */
@Composable
fun RedPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = SignalAccent,
            contentColor = Color.White,
            disabledContainerColor = GraphiteCard,
            disabledContentColor = TextMuted
        ),
        modifier = modifier.heightIn(min = 52.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun nothingSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = OledBlack,
    checkedTrackColor = TextPrimary,
    checkedBorderColor = TextPrimary,
    uncheckedThumbColor = TextSecondary,
    uncheckedTrackColor = GraphiteElevated,
    uncheckedBorderColor = HairlineBorder
)

/** Level made of vertical strokes. Tap or drag to set it. */
@Composable
fun SegmentLevelBar(
    fraction: Float,
    enabled: Boolean,
    label: String,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    segments: Int = 20
) {
    val currentOnChange by rememberUpdatedState(onFractionChange)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                if (enabled) {
                    setProgress { target ->
                        currentOnChange(target.coerceIn(0f, 1f))
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    currentOnChange((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    currentOnChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val lit = (fraction * segments).roundToInt()
        val strokeWidth = 3.dp.toPx()
        val step = (size.width - strokeWidth) / (segments - 1)
        val strokeHeight = 22.dp.toPx()
        for (i in 0 until segments) {
            drawRoundRect(
                color = when {
                    i >= lit -> HairlineBorder
                    enabled -> TextPrimary
                    else -> TextMuted
                },
                topLeft = Offset(i * step, (size.height - strokeHeight) / 2f),
                size = Size(strokeWidth, strokeHeight),
                cornerRadius = CornerRadius(strokeWidth / 2f)
            )
        }
    }
}

/** In-app notification: a white card at the top, above every screen. */
@Composable
fun NothingSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = TextPrimary,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .testTag("app_notification")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(OledBlack),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(SignalAccent)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                DotLabel(text = "Sonora", color = HairlineBorder, size = 15)
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OledBlack,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Filled field without an outline, like the tiles around it. */
@Composable
fun nothingTextFieldColors(): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = GraphiteElevated,
    unfocusedContainerColor = GraphiteElevated,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    cursorColor = SignalAccent,
    focusedLabelColor = TextSecondary,
    unfocusedLabelColor = TextMuted,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
