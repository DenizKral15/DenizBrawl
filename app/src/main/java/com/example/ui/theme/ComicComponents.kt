package com.example.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ComicCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ArenaNavySurface,
    borderColor: Color = ArenaInk,
    shadowColor: Color = ArenaInk,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(shape)
                .background(shadowColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(borderWidth, borderColor, shape)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ComicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BrawlGold,
    bevelColor: Color = BrawlGoldShadow,
    contentColor: Color = ArenaInk,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null,
    height: Dp = 50.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (pressed && enabled) 3.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "comic_btn_press"
    )
    val shape = RoundedCornerShape(14.dp)
    val bgTop = if (enabled) containerColor else Color(0xFF5D6A8A)
    val bgBevel = if (enabled) bevelColor else Color(0xFF39435C)
    val fg = if (enabled) contentColor else Color(0xFFBAC5DE)

    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = taggedModifier
            .minimumInteractiveComponentSize()
            .heightIn(min = height)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Hard bottom comic drop/bevel
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 4.dp)
                .clip(shape)
                .background(ArenaInk)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 2.dp)
                .clip(shape)
                .background(bgBevel)
                .border(2.5.dp, ArenaInk, shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .offset(y = offsetY)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(bgTop.copy(alpha = 1f), bgTop)
                    )
                )
                .border(2.5.dp, ArenaInk, shape)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    color = fg,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ComicPillBadge(
    text: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .border(2.dp, ArenaInk, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(3.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ResourceChip(
    icon: ImageVector,
    iconTint: Color,
    amount: Long,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val mod = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    } else modifier

    Row(
        modifier = mod
            .clip(RoundedCornerShape(10.dp))
            .background(ArenaNavyDark)
            .border(2.dp, ArenaInk, RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = formatCompact(amount),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            maxLines = 1
        )
    }
}

@Composable
fun DiagonalArenaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(ArenaSkyTop, ArenaCobalt, ArenaCobaltDeep)
                )
            ),
        content = content
    )
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = title,
            color = BrawlGold,
            style = MaterialTheme.typography.headlineSmall
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = Color(0xFFD6E3FF),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

fun formatCompact(value: Long): String = when {
    value >= 1_000_000L -> String.format("%.1fM", value / 1_000_000.0)
    value >= 10_000L -> String.format("%.1fK", value / 1_000.0)
    else -> value.toString()
}
