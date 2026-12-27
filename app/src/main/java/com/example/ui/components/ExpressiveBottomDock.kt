package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.NavTab
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings

@Composable
fun ExpressiveBottomDock(
    activeTab: NavTab,
    language: AppLanguage,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    // 5 distinct navigation tabs without text labels
    val dockItems = listOf(
        Triple(NavTab.TODAY, R.drawable.ic_dock_svg_today, Strings.tabToday(language)),
        Triple(NavTab.SCHEDULE, R.drawable.ic_dock_svg_schedule, Strings.tabSchedule(language)),
        Triple(NavTab.HOMEWORK, R.drawable.ic_dock_svg_homework, Strings.tabHomework(language)),
        Triple(NavTab.MY_CLASS, R.drawable.ic_dock_svg_class, AppL10nClass.tabMyClass(language)),
        Triple(NavTab.AI_ASSISTANT, R.drawable.ic_dock_svg_ai, "Hex AI")
    )

    Surface(
        modifier = modifier
            .height(50.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
            )
            .border(
                width = 1.2.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .testTag("expressive_bottom_dock"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockItems.forEach { (tab, svgResId, title) ->
                val isSelected = activeTab == tab || (tab == NavTab.SCHEDULE && activeTab == NavTab.WEEK)

                // Spring bouncy scale animation
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "dock_item_scale"
                )

                val iconOffsetY by animateDpAsState(
                    targetValue = if (isSelected) (-1).dp else 0.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "dock_icon_offset"
                )

                // Smooth color transitions
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "dock_pill_color"
                )

                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "dock_icon_color"
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .width(48.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, radius = 24.dp)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTabSelected(tab)
                        }
                        .testTag("dock_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = svgResId),
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier
                            .offset(y = iconOffsetY)
                            .size(22.dp)
                    )
                }
            }
        }
    }
}
