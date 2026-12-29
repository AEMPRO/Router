package com.example.ui.breeze

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppDesignStyle
import com.example.data.model.AppMode
import com.example.data.model.AppThemeMode
import com.example.data.model.BreezeAccent
import com.example.data.model.ConnectionSettings
import com.example.data.model.DnsProvider
import com.example.ui.viewmodel.TestFeedback

@Composable
fun BreezeSettingsScreen(
    settings: ConnectionSettings,
    devicesCount: Int,
    feedback: TestFeedback,
    palette: BreezePalette,
    onSaveSettings: (ConnectionSettings) -> Unit,
    onSelectDesignStyle: (AppDesignStyle) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAccent: (BreezeAccent) -> Unit,
    onTestRouter: (ConnectionSettings) -> Unit,
    onTestDns: (ConnectionSettings) -> Unit,
    onOpenStatus: () -> Unit,
    onExportLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var firmwareCheckEnabled by remember { mutableStateOf(true) }
    var showDesignDialog by remember { mutableStateOf(false) }
    var showRouterDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("breeze_settings_scroll"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // 1. Management Logs
        item(key = "management_logs") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Management Logs", style = BreezeTitleLg, color = palette.ink)
                        BreezeCountBadge(count = devicesCount, palette = palette)
                    }
                    BreezePillButton(
                        text = "Export",
                        onClick = onExportLogs,
                        palette = palette,
                        leadingIcon = Icons.Outlined.Download,
                        variant = BreezeButtonVariant.SOFT_PRIMARY,
                        compact = true,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        BreezeLogToggleRow(
                            icon = Icons.Outlined.AdminPanelSettings,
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
                            barColor = palette.success,
                            palette = palette,
                            tag = "breeze_settings_superuser_switch",
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.line)
                        BreezeLogToggleRow(
                            icon = Icons.Outlined.SystemUpdate,
                            title = "Firmware Check",
                            subtitle = "ZXHN H188A V1.0 up to date",
                            checked = firmwareCheckEnabled,
                            onCheckedChange = { firmwareCheckEnabled = it },
                            barColor = palette.secondary,
                            palette = palette,
                            tag = "breeze_settings_firmware_switch",
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.line)
                        BreezeLogToggleRow(
                            icon = Icons.Outlined.Gavel,
                            title = "Quota Enforcements",
                            subtitle = "$devicesCount connected devices monitored",
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                onSaveSettings(settings.copy(notificationsEnabled = enabled))
                            },
                            barColor = palette.primary,
                            palette = palette,
                            tag = "breeze_settings_quota_switch",
                        )
                    }
                }
            }
        }

        // 2. System Preferences
        item(key = "system_preferences") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("System Preferences", style = BreezeTitleLg, color = palette.ink)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Design Style Picker
                        BreezePreferenceNavRow(
                            title = "Design Style",
                            subtitle = "Current: ${settings.designStyle.labelAr} · Switch UI theme",
                            badge = settings.designStyle.labelAr,
                            palette = palette,
                            onClick = { showDesignDialog = true },
                            tag = "breeze_pref_design_style",
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.line)

                        // Superuser Access
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRouterDialog = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Superuser Access", style = BreezeTitleMd, color = palette.ink)
                                    BreezeStatusPill(
                                        text = if (settings.mode == AppMode.LIVE) "Enabled" else "Preview",
                                        containerColor = if (settings.mode == AppMode.LIVE) palette.success else palette.secondarySoft,
                                        contentColor = if (settings.mode == AppMode.LIVE) palette.onSuccess else palette.onSecondarySoft,
                                    )
                                }
                                Text(
                                    text = "Admin user credentials for ${settings.routerHost}",
                                    style = BreezeLabelSm,
                                    color = palette.ink2,
                                )
                            }
                            BreezeSwitch(
                                checked = settings.mode == AppMode.LIVE,
                                onCheckedChange = { live ->
                                    onSaveSettings(settings.copy(mode = if (live) AppMode.LIVE else AppMode.PREVIEW))
                                },
                                palette = palette,
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = palette.line)

                        // Dual-Band Operation & DNS
                        BreezePreferenceNavRow(
                            title = "Dual-Band Operation",
                            subtitle = when (settings.dnsProvider) {
                                DnsProvider.NONE -> "5 GHz and 2.4 GHz online · Tap to configure DNS"
                                DnsProvider.NEXTDNS -> "NextDNS connected · Profile ${settings.nextDnsProfileId.ifBlank { "unconfigured" }}"
                                DnsProvider.ADGUARD_HOME -> "AdGuard Home · ${settings.adGuardHost}"
                            },
                            badge = null,
                            palette = palette,
                            onClick = { showDnsDialog = true },
                            tag = "breeze_pref_dns",
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.line)

                        // Firmware Version
                        BreezePreferenceNavRow(
                            title = "Firmware Version",
                            subtitle = "ZXHN H188A V1.0 software build",
                            badge = "V1.0",
                            palette = palette,
                            onClick = onOpenStatus,
                            tag = "breeze_pref_firmware",
                        )
                    }
                }
            }
        }

        // 3. Appearance & 8 Accent Color Presets
        item(key = "appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Appearance", style = BreezeTitleLg, color = palette.ink)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Dark Mode toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text("Dark Mode", style = BreezeTitleMd, color = palette.ink)
                                Text(
                                    text = "Switch between Light and Dark theme",
                                    style = BreezeLabelSm,
                                    color = palette.ink2,
                                )
                            }
                            BreezeSwitch(
                                checked = palette.isDark,
                                onCheckedChange = { dark ->
                                    onSelectThemeMode(if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT)
                                },
                                palette = palette,
                                tag = "breeze_settings_dark_switch",
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = palette.line)

                        // Accent Color Swatches (4x2 Grid of 8 presets)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Accent Color", style = BreezeTitleMd, color = palette.ink)
                                Text("8 presets", style = BreezeLabelSm, color = palette.ink2)
                            }
                            BreezeAccent.entries.chunked(4).forEach { rowAccents ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    rowAccents.forEach { accent ->
                                        val isSelected = settings.breezeAccent == accent
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .clickable(role = Role.Button) { onSelectAccent(accent) }
                                                .testTag("breeze_accent_${accent.name.lowercase()}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier
                                                                .border(2.dp, palette.ink, CircleShape)
                                                                .padding(4.dp)
                                                        } else {
                                                            Modifier.padding(2.dp)
                                                        }
                                                    )
                                                    .clip(CircleShape)
                                                    .background(Color(accent.swatchHex))
                                                    .then(
                                                        if (!isSelected) {
                                                            Modifier.border(1.dp, palette.line, CircleShape)
                                                        } else {
                                                            Modifier
                                                        }
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDesignDialog) {
        BreezeOptionPickerDialog(
            title = "Design Style",
            options = listOf(
                AppDesignStyle.DEFAULT to "الافتراضي — Original dark tech layout",
                AppDesignStyle.WIREFRAME to "wireframe — Minimalist monochrome UI",
                AppDesignStyle.BREEZE to "breeze — Vibrant Light/Dark with 8 accents",
            ),
            selected = settings.designStyle,
            palette = palette,
            onSelect = { style ->
                onSelectDesignStyle(style)
                showDesignDialog = false
            },
            onDismiss = { showDesignDialog = false },
        )
    }

    if (showRouterDialog) {
        BreezeRouterSettingsDialog(
            settings = settings,
            feedback = feedback,
            palette = palette,
            onSave = { updated ->
                onSaveSettings(updated)
                showRouterDialog = false
            },
            onTest = onTestRouter,
            onDismiss = { showRouterDialog = false },
        )
    }

    if (showDnsDialog) {
        BreezeDnsSettingsDialog(
            settings = settings,
            feedback = feedback,
            palette = palette,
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
private fun BreezeLogToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    barColor: Color,
    palette: BreezePalette,
    tag: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = BreezeTitleMd,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = BreezeLabelSm,
                        color = palette.ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            BreezeSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                palette = palette,
                tag = tag,
            )
        }
        BreezeProgressBar(
            fraction = if (checked) 1f else 0.15f,
            fillColor = barColor,
            trackColor = palette.surface2,
            height = 4.dp,
        )
    }
}

@Composable
private fun BreezePreferenceNavRow(
    title: String,
    subtitle: String,
    badge: String?,
    palette: BreezePalette,
    onClick: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = BreezeTitleMd, color = palette.ink)
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface2,
                    ) {
                        Text(
                            text = badge,
                            style = BreezeLabelSm,
                            color = palette.ink2,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = BreezeLabelSm,
                color = palette.ink2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = palette.ink2,
            modifier = Modifier.size(20.dp),
        )
    }
}
