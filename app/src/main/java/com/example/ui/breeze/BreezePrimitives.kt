package com.example.ui.breeze

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TabletMac
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BreezeAccent
import com.example.data.model.DeviceType
import com.example.ui.theme.BreezeDarkBackground
import com.example.ui.theme.BreezeDarkDanger
import com.example.ui.theme.BreezeDarkInk
import com.example.ui.theme.BreezeDarkInk2
import com.example.ui.theme.BreezeDarkLine
import com.example.ui.theme.BreezeDarkOnDanger
import com.example.ui.theme.BreezeDarkOnSecondary
import com.example.ui.theme.BreezeDarkOnSecondarySoft
import com.example.ui.theme.BreezeDarkOnSuccess
import com.example.ui.theme.BreezeDarkOnTertiarySoft
import com.example.ui.theme.BreezeDarkOnWarning
import com.example.ui.theme.BreezeDarkSecondary
import com.example.ui.theme.BreezeDarkSecondarySoft
import com.example.ui.theme.BreezeDarkSuccess
import com.example.ui.theme.BreezeDarkSurface
import com.example.ui.theme.BreezeDarkSurface2
import com.example.ui.theme.BreezeDarkTertiary
import com.example.ui.theme.BreezeDarkTertiarySoft
import com.example.ui.theme.BreezeDarkWarning
import com.example.ui.theme.BreezeLightBackground
import com.example.ui.theme.BreezeLightDanger
import com.example.ui.theme.BreezeLightInk
import com.example.ui.theme.BreezeLightInk2
import com.example.ui.theme.BreezeLightLine
import com.example.ui.theme.BreezeLightOnDanger
import com.example.ui.theme.BreezeLightOnSecondary
import com.example.ui.theme.BreezeLightOnSecondarySoft
import com.example.ui.theme.BreezeLightOnSuccess
import com.example.ui.theme.BreezeLightOnTertiarySoft
import com.example.ui.theme.BreezeLightOnWarning
import com.example.ui.theme.BreezeLightSecondary
import com.example.ui.theme.BreezeLightSecondarySoft
import com.example.ui.theme.BreezeLightSuccess
import com.example.ui.theme.BreezeLightSurface
import com.example.ui.theme.BreezeLightSurface2
import com.example.ui.theme.BreezeLightTertiary
import com.example.ui.theme.BreezeLightTertiarySoft
import com.example.ui.theme.BreezeLightWarning
import com.example.ui.theme.FigtreeFontFamily
import com.example.ui.theme.NetShieldThemeExt
import com.example.ui.theme.breezeAccentColors

@Immutable
data class BreezePalette(
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val onPrimarySoft: Color,
    val primaryText: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondarySoft: Color,
    val onSecondarySoft: Color,
    val tertiary: Color,
    val tertiarySoft: Color,
    val onTertiarySoft: Color,
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val ink2: Color,
    val line: Color,
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
    val danger: Color,
    val onDanger: Color,
    val isDark: Boolean,
)

@Composable
fun rememberBreezePalette(accent: BreezeAccent = BreezeAccent.ORANGE): BreezePalette {
    val isDark = NetShieldThemeExt.tokens.isDark
    val cs = MaterialTheme.colorScheme
    return remember(accent, isDark, cs) {
        val a = breezeAccentColors(accent)
        if (isDark) {
            BreezePalette(
                primary = a.darkPrimary,
                onPrimary = a.darkOnPrimary,
                primarySoft = a.darkPrimarySoft,
                onPrimarySoft = a.darkOnPrimarySoft,
                primaryText = a.darkPrimaryText,
                secondary = BreezeDarkSecondary,
                onSecondary = BreezeDarkOnSecondary,
                secondarySoft = BreezeDarkSecondarySoft,
                onSecondarySoft = BreezeDarkOnSecondarySoft,
                tertiary = BreezeDarkTertiary,
                tertiarySoft = BreezeDarkTertiarySoft,
                onTertiarySoft = BreezeDarkOnTertiarySoft,
                background = BreezeDarkBackground,
                surface = BreezeDarkSurface,
                surface2 = BreezeDarkSurface2,
                ink = BreezeDarkInk,
                ink2 = BreezeDarkInk2,
                line = BreezeDarkLine,
                success = BreezeDarkSuccess,
                onSuccess = BreezeDarkOnSuccess,
                warning = BreezeDarkWarning,
                onWarning = BreezeDarkOnWarning,
                danger = BreezeDarkDanger,
                onDanger = BreezeDarkOnDanger,
                isDark = true,
            )
        } else {
            BreezePalette(
                primary = a.lightPrimary,
                onPrimary = a.lightOnPrimary,
                primarySoft = a.lightPrimarySoft,
                onPrimarySoft = a.lightOnPrimarySoft,
                primaryText = a.lightOnPrimarySoft,
                secondary = BreezeLightSecondary,
                onSecondary = BreezeLightOnSecondary,
                secondarySoft = BreezeLightSecondarySoft,
                onSecondarySoft = BreezeLightOnSecondarySoft,
                tertiary = BreezeLightTertiary,
                tertiarySoft = BreezeLightTertiarySoft,
                onTertiarySoft = BreezeLightOnTertiarySoft,
                background = BreezeLightBackground,
                surface = BreezeLightSurface,
                surface2 = BreezeLightSurface2,
                ink = BreezeLightInk,
                ink2 = BreezeLightInk2,
                line = BreezeLightLine,
                success = BreezeLightSuccess,
                onSuccess = BreezeLightOnSuccess,
                warning = BreezeLightWarning,
                onWarning = BreezeLightOnWarning,
                danger = BreezeLightDanger,
                onDanger = BreezeLightOnDanger,
                isDark = false,
            )
        }
    }
}

// Typography tokens matching the Breeze HTML specification
val BreezeDisplayMobile = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 30.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.4).sp,
)

val BreezeHeadlineLg = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.3).sp,
    fontFeatureSettings = "tnum",
)

val BreezeHeadlineMd = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.2).sp,
    fontFeatureSettings = "tnum",
)

val BreezeTitleLg = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = (-0.1).sp,
    fontFeatureSettings = "tnum",
)

val BreezeTitleMd = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    fontFeatureSettings = "tnum",
)

val BreezeBodyMd = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
)

val BreezeLabelLg = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 18.sp,
    fontFeatureSettings = "tnum",
)

val BreezeLabelMd = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp,
    fontFeatureSettings = "tnum",
)

val BreezeLabelSm = TextStyle(
    fontFamily = FigtreeFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.2.sp,
    fontFeatureSettings = "tnum",
)

enum class BreezeTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DEVICES(0, "Devices", Icons.Filled.Devices, Icons.Outlined.Devices, "breeze_nav_devices"),
    SCHEDULES(1, "Schedules", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "breeze_nav_schedules"),
    USAGE(2, "Usage", Icons.Filled.BarChart, Icons.Outlined.BarChart, "breeze_nav_usage"),
    PROFILE(3, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "breeze_nav_profile"),
    SETTINGS(4, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "breeze_nav_settings"),
}

fun breezeDeviceIcon(type: DeviceType): ImageVector = when (type) {
    DeviceType.SMARTPHONE -> Icons.Outlined.Smartphone
    DeviceType.LAPTOP -> Icons.Outlined.LaptopMac
    DeviceType.SMART_TV -> Icons.Outlined.Tv
    DeviceType.TABLET -> Icons.Outlined.TabletMac
    DeviceType.GAMING -> Icons.Outlined.SportsEsports
    DeviceType.IOT -> Icons.Outlined.Memory
}

/** Unified sticky top app bar for Breeze (with back button on Device Details). */
@Composable
fun BreezeTopBar(
    title: String,
    subtitle: String = "ZXHN H188A",
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    isRouterConnected: Boolean = true,
    unreadAlertsCount: Int = 0,
    onToggleTheme: () -> Unit,
    onStatusClick: () -> Unit,
    onAlertsClick: () -> Unit,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (showBack) {
                    BreezeCircleIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to Devices",
                        onClick = onBack,
                        palette = palette,
                        tag = "breeze_header_back",
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = BreezeDisplayMobile,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = BreezeLabelMd,
                        color = palette.ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BreezeCircleIconButton(
                    icon = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Toggle Light or Dark mode",
                    onClick = onToggleTheme,
                    palette = palette,
                    tag = "breeze_header_theme_toggle",
                )
                BreezeCircleIconButton(
                    icon = Icons.Outlined.Router,
                    contentDescription = "Status",
                    onClick = onStatusClick,
                    palette = palette,
                    dotColor = if (isRouterConnected) palette.success else palette.danger,
                    tag = "breeze_header_status",
                )
                BreezeCircleIconButton(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = "Alerts",
                    onClick = onAlertsClick,
                    palette = palette,
                    dotColor = if (unreadAlertsCount > 0) palette.danger else null,
                    tag = "breeze_header_alerts",
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.line)
    }
}

@Composable
fun BreezeCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    surfaceColor: Color = palette.surface,
    iconTint: Color = palette.ink,
    visualSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tag: String = "",
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(surfaceColor)
                .border(1.dp, palette.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

@Composable
fun BreezeBottomNavBar(
    selectedTabProvider: () -> Int,
    onSelectTab: (Int) -> Unit,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
) {
    val selectedIdx by remember(selectedTabProvider) {
        derivedStateOf { selectedTabProvider() }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface),
    ) {
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BreezeTab.entries.forEach { tab ->
                val selected = selectedIdx == tab.index
                val tint = if (selected) palette.primaryText else palette.ink2
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelectTab(tab.index) },
                        )
                        .testTag(tab.testTag)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = tab.label,
                        style = BreezeLabelSm.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun BreezeCard(
    palette: BreezePalette,
    modifier: Modifier = Modifier,
    containerColor: Color = palette.surface,
    contentPadding: Dp = 16.dp,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(12.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, palette.line),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}

@Composable
fun BreezeProgressBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
) {
    val safe = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor),
    ) {
        if (safe > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(safe)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(fillColor),
            )
        }
    }
}

@Composable
fun BreezeStatTile(
    label: String,
    value: String,
    delta: String,
    deltaColor: Color,
    captionLeft: String,
    captionRight: String,
    progress: Float,
    barColor: Color,
    sparkPoints: List<Float>,
    sparkColor: Color,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
) {
    BreezeCard(
        palette = palette,
        modifier = modifier,
        contentPadding = 14.dp,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = BreezeLabelMd,
                color = palette.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = delta,
                style = BreezeLabelSm,
                color = deltaColor,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = value,
                style = BreezeHeadlineMd,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 4.dp),
            )
            BreezeSparkline(
                points = sparkPoints,
                strokeColor = sparkColor,
                modifier = Modifier.width(42.dp).height(18.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = captionLeft,
                    style = BreezeLabelSm,
                    color = palette.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                )
                Text(
                    text = captionRight,
                    style = BreezeLabelSm,
                    color = palette.ink2,
                    maxLines = 1,
                )
            }
            BreezeProgressBar(
                fraction = progress,
                fillColor = barColor,
                trackColor = palette.surface2,
            )
        }
    }
}

@Composable
fun BreezeSparkline(
    points: List<Float>,
    strokeColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val pad = 2.dp.toPx()
        val usableW = (w - pad * 2f).coerceAtLeast(1f)
        val usableH = (h - pad * 2f).coerceAtLeast(1f)
        val step = usableW / (points.size - 1)
        val path = Path()
        points.forEachIndexed { idx, v ->
            val x = pad + idx * step
            val y = pad + usableH * (1f - v.coerceIn(0f, 1f))
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun BreezePillButton(
    text: String,
    onClick: () -> Unit,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    variant: BreezeButtonVariant = BreezeButtonVariant.PRIMARY,
    compact: Boolean = false,
    tag: String = "",
) {
    val bgColor = when (variant) {
        BreezeButtonVariant.PRIMARY -> palette.primary
        BreezeButtonVariant.SOFT_PRIMARY -> palette.primarySoft
        BreezeButtonVariant.SECONDARY -> palette.surface2
    }
    val fgColor = when (variant) {
        BreezeButtonVariant.PRIMARY -> palette.onPrimary
        BreezeButtonVariant.SOFT_PRIMARY -> palette.onPrimarySoft
        BreezeButtonVariant.SECONDARY -> palette.ink
    }
    val iconColor = when (variant) {
        BreezeButtonVariant.PRIMARY -> palette.onPrimary
        BreezeButtonVariant.SOFT_PRIMARY -> palette.primaryText
        BreezeButtonVariant.SECONDARY -> palette.ink
    }
    val border = if (variant == BreezeButtonVariant.SECONDARY) BorderStroke(1.dp, palette.line) else null

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = border,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = if (compact) 36.dp else 44.dp)
                .padding(horizontal = if (compact) 14.dp else 16.dp, vertical = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = text,
                style = if (compact) BreezeLabelMd else BreezeLabelLg,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

enum class BreezeButtonVariant { PRIMARY, SOFT_PRIMARY, SECONDARY }

@Composable
fun BreezeFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
    tag: String = "",
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) palette.primarySoft else palette.surface2,
        border = BorderStroke(1.dp, if (selected) palette.primary else palette.line),
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = BreezeLabelMd,
                color = if (selected) palette.onPrimarySoft else palette.ink,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun BreezeStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        tonalElevation = 0.dp,
    ) {
        Text(
            text = text,
            style = BreezeLabelSm,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun BreezeCountBadge(
    count: Int,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = palette.surface2,
        tonalElevation = 0.dp,
    ) {
        Text(
            text = count.toString(),
            style = BreezeLabelMd,
            color = palette.ink,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

/** Pill switch matching Breeze (`w-12 h-7` track, `w-5 h-5` thumb) inside a 48dp touch target. */
@Composable
fun BreezeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: BreezePalette,
    modifier: Modifier = Modifier,
    tag: String = "",
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.primary else palette.surface2,
        animationSpec = tween(140),
        label = "breeze_switch_track",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) palette.onPrimary else palette.ink2,
        animationSpec = tween(140),
        label = "breeze_switch_thumb_color",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = tween(140),
        label = "breeze_switch_thumb",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(width = 52.dp, height = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .then(
                    if (!checked) Modifier.border(1.dp, palette.line, RoundedCornerShape(999.dp))
                    else Modifier
                )
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}
