package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode
import com.example.model.WeatherConditionType
import com.example.ui.strings.LocalAppStrings
import kotlin.math.roundToInt

enum class SidebarSection(val route: String) {
    HOME("home"),
    SEARCH("search"),
    SETTINGS("settings"),
}

@Composable
fun LiquidGlassSidebarDrawer(
    isOpen: Boolean,
    selectedSection: SidebarSection,
    themeMode: ThemeMode,
    isCloudSignedIn: Boolean,
    userName: String?,
    onSelectSection: (SidebarSection) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openProgress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "glass_drawer_progress",
    )

    if (openProgress <= 0.01f && !isOpen) return

    Box(modifier = modifier.fillMaxSize()) {
        // Translucent atmospheric scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(openProgress * 0.45f)
                .background(Color(0xFF040A16))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
        )

        val panelWidth = 292.dp
        LiquidGlassPanel(
            selectedSection = selectedSection,
            themeMode = themeMode,
            isCloudSignedIn = isCloudSignedIn,
            userName = userName,
            showCloseButton = true,
            onSelectSection = {
                onSelectSection(it)
                onDismiss()
            },
            onClose = onDismiss,
            modifier = Modifier
                .width(panelWidth)
                .fillMaxHeight()
                .offset {
                    val widthPx = panelWidth.toPx()
                    IntOffset((-widthPx * (1f - openProgress)).roundToInt(), 0)
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
        )
    }
}

@Composable
fun LiquidGlassPanel(
    selectedSection: SidebarSection,
    themeMode: ThemeMode,
    isCloudSignedIn: Boolean,
    userName: String?,
    showCloseButton: Boolean,
    onSelectSection: (SidebarSection) -> Unit,
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val primary = MaterialTheme.colorScheme.primary
    val glassGradient = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1E2D4A).copy(alpha = 0.80f),
                Color(0xFF132038).copy(alpha = 0.72f),
                Color(0xFF0E172A).copy(alpha = 0.84f),
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.82f),
                Color(0xFFEAF2FF).copy(alpha = 0.72f),
                Color(0xFFDCEBFF).copy(alpha = 0.78f),
            )
        )
    }

    val specularHighlight = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.34f else 0.90f),
            primary.copy(alpha = 0.25f),
            Color.White.copy(alpha = if (isDark) 0.12f else 0.45f),
        )
    )

    val textColor = if (isDark) Color.White else Color(0xFF0E1B2E)
    val mutedTextColor = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF394B66)

    Box(
        modifier = modifier
            .shadow(
                elevation = 24.dp,
                shape = RoundedCornerShape(32.dp),
                ambientColor = primary.copy(alpha = 0.30f),
                spotColor = Color.Black.copy(alpha = 0.35f),
            )
            .clip(RoundedCornerShape(32.dp))
            .background(glassGradient)
    ) {
        // Inner refractive specular sheen overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.10f else 0.42f),
                            Color.Transparent,
                        )
                    )
                )
        )

        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(32.dp),
            color = Color.Transparent,
            border = BorderStroke(1.3.dp, specularHighlight),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    // Header brand row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                AnimatedWeatherIcon(
                                    condition = WeatherConditionType.PARTLY_CLOUDY_DAY,
                                    animationsEnabled = true,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = strings.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = textColor,
                                )
                                Text(
                                    text = if (isCloudSignedIn) strings.cloudSyncBadge else strings.localModeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedTextColor,
                                )
                            }
                        }

                        if (showCloseButton) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("sidebar_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.back,
                                    tint = textColor,
                                )
                            }
                        }
                    }

                    // Animated Liquid Glass Pill Navigation Items (strictly 3 sections)
                    val items = listOf(
                        Triple(SidebarSection.HOME, strings.navHome, Icons.Rounded.Home to Icons.Outlined.Home),
                        Triple(SidebarSection.SEARCH, strings.navSearch, Icons.Rounded.Search to Icons.Outlined.Search),
                        Triple(SidebarSection.SETTINGS, strings.navSettings, Icons.Rounded.Settings to Icons.Outlined.Settings),
                    )
                    val selectedIndex = items.indexOfFirst { it.first == selectedSection }.coerceAtLeast(0)
                    val itemHeight = 56.dp
                    val itemGap = 8.dp
                    val pillOffset by animateDpAsState(
                        targetValue = (itemHeight + itemGap) * selectedIndex,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
                        label = "liquid_pill_offset",
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Floating Liquid Glass Active Pill
                        Box(
                            modifier = Modifier
                                .offset(y = pillOffset)
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            primary.copy(alpha = if (isDark) 0.36f else 0.22f),
                                            Color.White.copy(alpha = if (isDark) 0.14f else 0.58f),
                                        )
                                    )
                                )
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    Color.White.copy(alpha = if (isDark) 0.28f else 0.80f),
                                ),
                            ) {}
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(itemGap)) {
                            items.forEach { (section, label, icons) ->
                                val isSelected = section == selectedSection
                                LiquidGlassNavItem(
                                    label = label,
                                    icon = if (isSelected) icons.first else icons.second,
                                    selected = isSelected,
                                    textColor = textColor,
                                    mutedColor = mutedTextColor,
                                    primaryColor = primary,
                                    onClick = { onSelectSection(section) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(itemHeight)
                                        .testTag("sidebar_item_${section.route}"),
                                )
                            }
                        }
                    }
                }

                // Bottom frosted status badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = if (isDark) 0.08f else 0.45f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (isDark) 0.14f else 0.65f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isCloudSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userName?.takeIf { it.isNotBlank() } ?: strings.notSignedInTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = textColor,
                                maxLines = 1,
                            )
                            Text(
                                text = if (isCloudSignedIn) strings.cloudSyncBadge else strings.localModeBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedTextColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    textColor: Color,
    mutedColor: Color,
    primaryColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) textColor else mutedColor,
        label = "nav_item_color",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) primaryColor else mutedColor,
        label = "nav_icon_color",
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = label,
            style = if (selected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = contentColor,
        )
        Spacer(modifier = Modifier.weight(1f))
    }
}
