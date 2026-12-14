package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ActionOrangeBevel
import com.example.ui.theme.ActionOrangeLight
import com.example.ui.theme.ActionOrangePressed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueDark
import com.example.ui.theme.InfoBlueSoft
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.PureWhite

/**
 * Tactile 3D arcade-style primary orange button (#F97316) with subtle bevel lip and spring press.
 */
@Composable
fun YjPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val yjColors = LocalYjColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.97f
            isHovered -> 1.015f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "primary_button_scale"
    )
    val pressOffsetY by animateFloatAsState(
        targetValue = if (enabled && isPressed) 3f else 0f,
        animationSpec = tween(durationMillis = 80),
        label = "primary_button_press_y"
    )
    val topColor by animateColorAsState(
        targetValue = when {
            !enabled -> yjColors.buttonOrange.copy(alpha = 0.45f)
            isPressed -> ActionOrangePressed
            isHovered -> ActionOrangeLight
            else -> ActionOrangeLight
        },
        animationSpec = tween(durationMillis = 120),
        label = "primary_button_top"
    )
    val bottomColor = if (enabled) yjColors.buttonOrange else yjColors.buttonOrange.copy(alpha = 0.45f)
    val lipColor = if (enabled) ActionOrangeBevel else yjColors.buttonOrange.copy(alpha = 0.25f)
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(bottom = 4.dp)
            .drawBehind {
                val radiusPx = 14.dp.toPx()
                drawRoundRect(
                    color = lipColor,
                    topLeft = Offset(0f, 4.dp.toPx() - pressOffsetY),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
            .graphicsLayer {
                translationY = pressOffsetY
            }
            .shadow(
                elevation = if (isPressed || !enabled) 2.dp else 6.dp,
                shape = shape,
                ambientColor = ActionOrangeBevel.copy(alpha = 0.45f),
                spotColor = ActionOrangeBevel.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(1.dp, PureWhite.copy(alpha = 0.28f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = PureWhite),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides yjColors.buttonWhiteText
            ) {
                content()
            }
        }
    }
}

@Composable
fun YjOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val yjColors = LocalYjColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.97f
            isHovered -> 1.015f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "outlined_button_scale"
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isHovered || isPressed) yjColors.buttonOrange else yjColors.primaryBlueText.copy(alpha = 0.55f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PureWhite,
            contentColor = yjColors.primaryBlueText
        ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        content = content
    )
}

/**
 * Layered 3D elevated white card (#FFFFFF) with soft realistic shadow, subtle 3D bottom bevel,
 * and smooth spring press physics.
 */
@Composable
fun ThreeDCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val yjColors = LocalYjColors.current
    val cardBg = containerColor ?: yjColors.cardBackground
    val shape = RoundedCornerShape(22.dp)
    val bevelColor = yjColors.cardBevelEdge
    val borderColor = yjColors.cardBorder

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val isHovered by interactionSource.collectIsHoveredAsState()
        val scale by animateFloatAsState(
            targetValue = when {
                isPressed -> 0.985f
                isHovered -> 1.008f
                else -> 1f
            },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "card_scale"
        )
        val elevation by animateDpAsState(
            targetValue = if (isPressed) 3.dp else 9.dp,
            animationSpec = tween(durationMillis = 100),
            label = "card_elevation"
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .padding(bottom = 3.dp)
                .drawBehind {
                    val radiusPx = 22.dp.toPx()
                    drawRoundRect(
                        color = bevelColor,
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
        ) {
            Surface(
                onClick = onClick,
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = cardBg,
                shadowElevation = elevation,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(modifier = Modifier.padding(contentPadding), content = content)
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp)
                .drawBehind {
                    val radiusPx = 22.dp.toPx()
                    drawRoundRect(
                        color = bevelColor,
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = cardBg,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(modifier = Modifier.padding(contentPadding), content = content)
            }
        }
    }
}

/**
 * Compatibility wrapper delegating to ThreeDCard.
 */
@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ThreeDCard(modifier = modifier, onClick = onClick, content = content)
}

enum class Icon3DStyle {
    GREEN, BLUE, ORANGE, GOLD
}

/**
 * Lightweight 3D-styled glossy icon medallion drawn with Compose gradients & soft shadow.
 * Zero 3D rendering engine overhead — runs smoothly on budget devices.
 */
@Composable
fun ThreeDIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    style: Icon3DStyle = Icon3DStyle.BLUE,
    size: Dp = 46.dp,
    iconSize: Dp = 24.dp,
    isCircular: Boolean = false
) {
    val (topColor, bottomColor, bevelColor) = when (style) {
        Icon3DStyle.GREEN -> Triple(EmeraldGlow, EmeraldMain, EmeraldDeep)
        Icon3DStyle.BLUE -> Triple(InfoBlueSoft, InfoBlue, InfoBlueDark)
        Icon3DStyle.ORANGE -> Triple(ActionOrangeLight, Color(0xFFF97316), ActionOrangeBevel)
        Icon3DStyle.GOLD -> Triple(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFFB45309))
    }
    val shape = if (isCircular) CircleShape else RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(size)
            .padding(bottom = 2.dp)
            .drawBehind {
                if (isCircular) {
                    drawCircle(
                        color = bevelColor,
                        radius = this.size.minDimension / 2f,
                        center = Offset(this.size.width / 2f, this.size.height / 2f + 2.dp.toPx())
                    )
                } else {
                    val r = 14.dp.toPx()
                    drawRoundRect(
                        color = bevelColor,
                        topLeft = Offset(0f, 2.5.dp.toPx()),
                        size = this.size,
                        cornerRadius = CornerRadius(r, r)
                    )
                }
            }
            .shadow(4.dp, shape, ambientColor = bevelColor.copy(alpha = 0.4f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(topColor, bottomColor)))
            .border(1.dp, PureWhite.copy(alpha = 0.4f), shape),
        contentAlignment = Alignment.Center
    ) {
        // Subtle glossy upper sheen
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(size * 0.42f)
                .background(
                    Brush.verticalGradient(
                        listOf(PureWhite.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PureWhite,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun MetricTag(
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val yjColors = LocalYjColors.current
    val bg = if (highlighted) yjColors.buttonOrange else yjColors.lightBluePlate
    val fg = if (highlighted) PureWhite else yjColors.primaryBlueText
    val borderCol = if (highlighted) ActionOrangeBevel.copy(alpha = 0.35f) else yjColors.primaryBlueText.copy(alpha = 0.22f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun PrimaryTextPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val yjColors = LocalYjColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(yjColors.lightBluePlate)
            .border(1.dp, yjColors.primaryBlueText.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = yjColors.primaryBlueText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val yjColors = LocalYjColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .shadow(3.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(PureWhite)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = yjColors.primaryBlueText
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.onMainBgSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun ThreeDSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment"
) {
    val yjColors = LocalYjColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(PureWhite)
            .border(1.dp, yjColors.cardBorder, RoundedCornerShape(16.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) yjColors.buttonOrange else yjColors.lightBluePlate.copy(alpha = 0.6f),
                animationSpec = tween(160),
                label = "segment_bg_$idx"
            )
            val fg = if (selected) PureWhite else yjColors.primaryBlueText
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .clickable { onSelect(idx) }
                    .testTag("${testTagPrefix}_$idx")
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ActionBannerCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val yjColors = LocalYjColors.current
    ThreeDCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThreeDIconBadge(
                icon = icon,
                contentDescription = title,
                style = Icon3DStyle.ORANGE,
                size = 44.dp,
                iconSize = 22.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = yjColors.primaryBlueText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        YjPrimaryButton(
            onClick = onAction,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    testTag: String = "empty_state_action",
    onAction: (() -> Unit)? = null
) {
    val yjColors = LocalYjColors.current
    ThreeDCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThreeDIconBadge(
                icon = icon,
                contentDescription = title,
                style = Icon3DStyle.BLUE,
                size = 52.dp,
                iconSize = 26.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = yjColors.primaryBlueText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = yjColors.secondaryBlueText
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(12.dp))
                YjPrimaryButton(
                    onClick = onAction,
                    modifier = Modifier.testTag(testTag)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
