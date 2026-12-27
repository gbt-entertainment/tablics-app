package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.NavTab
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlowBorder

@Composable
fun TabletLeftDock(
    activeTab: NavTab,
    language: AppLanguage,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    // Dock Navigation items
    val mainItems = listOf(
        Triple(NavTab.TODAY, R.drawable.ic_dock_svg_today, Strings.tabToday(language)),
        Triple(NavTab.SCHEDULE, R.drawable.ic_dock_svg_schedule, Strings.tabSchedule(language)),
        Triple(NavTab.HOMEWORK, R.drawable.ic_dock_svg_homework, Strings.tabHomework(language)),
        Triple(NavTab.MY_CLASS, R.drawable.ic_dock_svg_class, AppL10nClass.tabMyClass(language)),
        Triple(NavTab.AI_ASSISTANT, R.drawable.ic_dock_svg_ai, "Hex AI")
    )

    // Animated dock width: 76.dp when collapsed, 224.dp when expanded
    val dockWidth by animateDpAsState(
        targetValue = if (isExpanded) 224.dp else 76.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tablet_dock_width"
    )

    Surface(
        modifier = modifier
            .width(dockWidth)
            .fillMaxHeight()
            .padding(top = 12.dp, bottom = 12.dp, start = 12.dp)
            .shadow(
                elevation = 16.dp,
                shape = BubbleShapes.Card,
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
            )
            .testTag("tablet_left_dock"),
        shape = BubbleShapes.Card,
        border = bubbleGlowBorder(alpha = 0.28f),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ==========================================
            // TOP HEADER: Tablics title or Logo only
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BubbleShapes.Inner)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true)
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleExpanded()
                    }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("tablet_dock_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isExpanded) Arrangement.Start else Arrangement.Center
            ) {
                // Tablics Official Brand Logo from photo (Blue document sheet with checkmark)
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(4.dp, CircleShape),
                    shape = CircleShape,
                    color = Color.White
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_tablics_1790962360175),
                        contentDescription = "Tablics Logo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                // If expanded, show the full "Tablics" text
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                    exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Row(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Tablics",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = Strings.tabSchedule(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = AppL10nCore.collapseDockDesc(language),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // ==========================================
            // MAIN NAVIGATION ITEMS
            // ==========================================
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                mainItems.forEach { (tab, svgResId, title) ->
                    val isSelected = activeTab == tab || (tab == NavTab.SCHEDULE && activeTab == NavTab.WEEK)

                    TabletDockItemRow(
                        tab = tab,
                        svgResId = svgResId,
                        title = title,
                        isSelected = isSelected,
                        isExpanded = isExpanded,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTabSelected(tab)
                        }
                    )
                }
            }

            // ==========================================
            // BOTTOM SETTINGS & TOGGLE EXPAND
            // ==========================================
            val isSettingsSelected = activeTab == NavTab.SETTINGS
            TabletDockItemRow(
                tab = NavTab.SETTINGS,
                iconVector = Icons.Default.Settings,
                title = Strings.tabSettings(language),
                isSelected = isSettingsSelected,
                isExpanded = isExpanded,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTabSelected(NavTab.SETTINGS)
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Expand/Collapse toggle button
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleExpanded()
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .testTag("toggle_dock_expanded_btn")
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.AutoMirrored.Filled.KeyboardArrowLeft
                    else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (isExpanded) AppL10nCore.collapse(language) else AppL10nCore.expand(language),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TabletDockItemRow(
    tab: NavTab,
    svgResId: Int? = null,
    iconVector: androidx.compose.ui.graphics.vector.ImageVector? = null,
    title: String,
    isSelected: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tablet_item_scale"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
        else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tablet_item_container"
    )

    val iconColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tablet_item_icon"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tablet_item_text"
    )

    Surface(
        onClick = onClick,
        shape = BubbleShapes.Pill,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .scale(scale)
            .testTag("tablet_dock_item_${tab.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isExpanded) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isExpanded) Arrangement.Start else Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                if (svgResId != null) {
                    Icon(
                        painter = painterResource(id = svgResId),
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 14.dp)
                )
            }
        }
    }
}
