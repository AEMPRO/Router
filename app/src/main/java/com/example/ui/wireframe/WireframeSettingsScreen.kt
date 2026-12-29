package com.example.ui.wireframe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppDesignStyle
import com.example.data.model.AppMode
import com.example.data.model.AppThemeMode
import com.example.data.model.ConnectionSettings
import com.example.data.model.DnsProvider
import com.example.ui.viewmodel.TestFeedback

/**
 * Faithful implementation of `settings_c5a533b6.html`, keeping the flat hairline-separated
 * top switch rows and grouped "System Preferences" card — including live Design Style & Theme
 * Mode switchers so users can return to Default or toggle Dark/Light anytime.
 */
@Composable
fun WireframeSettingsScreen(
    settings: ConnectionSettings,
    devicesCount: Int,
    unreadAlertsCount: Int,
    feedback: TestFeedback,
    onSaveSettings: (ConnectionSettings) -> Unit,
    onSelectDesignStyle: (AppDesignStyle) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onTestRouter: (ConnectionSettings) -> Unit,
    onTestDns: (ConnectionSettings) -> Unit,
    onToggleTheme: () -> Unit,
    onStatusClick: () -> Unit,
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wf = rememberWfPalette()
    var firmwareCheckEnabled by remember { mutableStateOf(false) }
    var showDesignDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showRouterDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        WfTopHeader(
            title = "Settings",
            unreadAlertsCount = unreadAlertsCount,
            onToggleTheme = onToggleTheme,
            onStatusClick = onStatusClick,
            onAlertsClick = onAlertsClick,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("wf_settings_scroll"),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "top_switches") {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    WfFlatSwitchRow(
                        icon = Icons.Outlined.Shield,
                        title = "Superuser Login",
                        subtitle = if (settings.mode == AppMode.LIVE) {
                            "Admin session initiated from ${settings.routerHost}"
                        } else {
                            "Preview mode active (${settings.routerHost})"
                        },
                        checked = settings.mode == AppMode.LIVE,
                        onCheckedChange = { live ->
                            onSaveSettings(settings.copy(mode = if (live) AppMode.LIVE else AppMode.PREVIEW))
                        },
                        tag = "wf_settings_superuser_switch",
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = wf.border,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    WfFlatSwitchRow(
                        icon = Icons.Outlined.Memory,
                        title = "Firmware Check",
                        subtitle = "ZXHN H188A V1.0 up to date",
                        checked = firmwareCheckEnabled,
                        onCheckedChange = { firmwareCheckEnabled = it },
                        tag = "wf_settings_firmware_switch",
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = wf.border,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    WfFlatSwitchRow(
                        icon = Icons.Outlined.Tune,
                        title = "Quota Enforcements",
                        subtitle = "$devicesCount connected devices monitored",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onSaveSettings(settings.copy(notificationsEnabled = enabled))
                        },
                        tag = "wf_settings_quota_switch",
                    )
                }
            }

            item(key = "system_preferences") {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                    WfCard(
                        contentPadding = 18.dp,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "System Preferences",
                            style = WfCardTitle,
                            color = wf.foreground,
                        )
                        Spacer(modifier = Modifier.height(2.dp))

                        WfPreferenceRow(
                            icon = Icons.Outlined.Palette,
                            label = "Design Style",
                            description = "Switch between Default, wireframe, and breeze UI",
                            value = settings.designStyle.labelAr,
                            onClick = { showDesignDialog = true },
                            tag = "wf_pref_design_style",
                        )
                        HorizontalDivider(thickness = 1.dp, color = wf.border)

                        WfPreferenceRow(
                            icon = Icons.Outlined.Settings,
                            label = "Color Mode",
                            description = "Dark, Light, or follow system appearance",
                            value = when (settings.themeMode) {
                                AppThemeMode.DARK -> "Dark"
                                AppThemeMode.LIGHT -> "Light"
                                AppThemeMode.SYSTEM -> "System"
                            },
                            onClick = { showThemeDialog = true },
                            tag = "wf_pref_theme_mode",
                        )
                        HorizontalDivider(thickness = 1.dp, color = wf.border)

                        WfPreferenceRow(
                            icon = Icons.Outlined.Settings,
                            label = "Superuser Access",
                            description = "Admin user credentials for ${settings.routerHost}",
                            value = if (settings.mode == AppMode.LIVE) "Enabled" else "Preview",
                            onClick = { showRouterDialog = true },
                            tag = "wf_pref_router",
                        )
                        HorizontalDivider(thickness = 1.dp, color = wf.border)

                        WfPreferenceRow(
                            icon = Icons.Outlined.Settings,
                            label = "Dual-Band Operation",
                            description = "DNS provider & network status: Optimal",
                            value = when (settings.dnsProvider) {
                                DnsProvider.NONE -> "5 GHz & 2.4 GHz"
                                DnsProvider.NEXTDNS -> "NextDNS"
                                DnsProvider.ADGUARD_HOME -> "AdGuard"
                            },
                            onClick = { showDnsDialog = true },
                            tag = "wf_pref_dns",
                        )
                        HorizontalDivider(thickness = 1.dp, color = wf.border)

                        WfPreferenceRow(
                            icon = Icons.Outlined.Settings,
                            label = "Firmware Version",
                            description = "ZXHN H188A V1.0 software build",
                            value = "V1.0",
                            onClick = onStatusClick,
                            tag = "wf_pref_firmware",
                        )
                    }
                }
            }
        }
    }

    if (showDesignDialog) {
        WfOptionPickerDialog(
            title = "Design Style",
            options = listOf(
                AppDesignStyle.DEFAULT to "الافتراضي — Original dark tech layout",
                AppDesignStyle.WIREFRAME to "wireframe — Minimalist monochrome UI",
                AppDesignStyle.BREEZE to "breeze — Vibrant Light/Dark with 8 accents",
            ),
            selected = settings.designStyle,
            onSelect = { style ->
                onSelectDesignStyle(style)
                showDesignDialog = false
            },
            onDismiss = { showDesignDialog = false },
        )
    }

    if (showThemeDialog) {
        WfOptionPickerDialog(
            title = "Color Mode",
            options = listOf(
                AppThemeMode.DARK to "Dark (#0A0A0A)",
                AppThemeMode.LIGHT to "Light (#FFFFFF)",
                AppThemeMode.SYSTEM to "System Default",
            ),
            selected = settings.themeMode,
            onSelect = { mode ->
                onSelectThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showRouterDialog) {
        WfRouterSettingsDialog(
            settings = settings,
            feedback = feedback,
            onSave = { updated ->
                onSaveSettings(updated)
                showRouterDialog = false
            },
            onTest = onTestRouter,
            onDismiss = { showRouterDialog = false },
        )
    }

    if (showDnsDialog) {
        WfDnsSettingsDialog(
            settings = settings,
            feedback = feedback,
            onSave = { updated ->
                onSaveSettings(updated)
                showDnsDialog = false
            },
            onTest = onTestDns,
            onDismiss = { showDnsDialog = false },
        )
    }
}

@Composable
private fun WfFlatSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    val wf = rememberWfPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        WfIconTile(icon = icon)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = WfBodySm.copy(fontWeight = FontWeight.Medium),
                color = wf.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = WfBodySm,
                color = wf.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        WfSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = title,
            tag = tag,
        )
    }
}

@Composable
private fun WfPreferenceRow(
    icon: ImageVector,
    label: String,
    description: String,
    value: String,
    onClick: () -> Unit,
    tag: String,
) {
    val wf = rememberWfPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = wf.mutedForeground,
            modifier = Modifier.size(16.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = WfLabelSm,
                color = wf.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = description,
                style = WfXs,
                color = wf.mutedForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = WfLabelSm.copy(fontWeight = FontWeight.Normal),
                color = wf.mutedForeground,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = wf.mutedForeground,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
