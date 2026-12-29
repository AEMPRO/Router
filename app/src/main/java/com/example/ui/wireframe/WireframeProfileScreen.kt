package com.example.ui.wireframe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Videocam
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessStatus
import com.example.data.model.AlertType
import com.example.data.model.DeviceType
import com.example.data.model.Formatters
import com.example.data.model.TrackedApp
import com.example.ui.viewmodel.NetShieldUiState
import java.util.Locale

/**
 * Faithful implementation of `profile_53e4df77.html` wired to the primary managed device
 * (prefers tablet/blocked device, otherwise first device).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WireframeProfileScreen(
    uiState: NetShieldUiState,
    onToggleAppBlock: (mac: String, app: TrackedApp, blocked: Boolean) -> Unit,
    onUpdateProfile: (mac: String, name: String, type: DeviceType) -> Unit,
    onToggleTheme: () -> Unit,
    onStatusClick: () -> Unit,
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wf = rememberWfPalette()
    val profileDevice = remember(uiState.devices) {
        uiState.devices.firstOrNull { it.deviceType == DeviceType.TABLET }
            ?: uiState.devices.firstOrNull { it.blockedAppsCount > 0 }
            ?: uiState.devices.firstOrNull()
    }
    var showEditDialog by remember { mutableStateOf(false) }

    val dailyQuotaLabel = remember(profileDevice) {
        profileDevice?.dailyQuotaMb?.let { Formatters.formatData(it) } ?: "Unlimited"
    }
    val statusLabel = remember(profileDevice) {
        when (profileDevice?.accessStatus) {
            AccessStatus.ACTIVE, null -> "Active"
            AccessStatus.QUOTA_LOCKED -> "Locked"
            else -> "Paused"
        }
    }

    val ytHours = remember(profileDevice) {
        val mins = profileDevice?.appUsages?.firstOrNull { it.app == TrackedApp.YOUTUBE }?.dailyDurationMin ?: 0
        String.format(Locale.US, "%.1f hrs", mins / 60.0)
    }
    val ttHours = remember(profileDevice) {
        val mins = profileDevice?.appUsages?.firstOrNull { it.app == TrackedApp.TIKTOK }?.dailyDurationMin ?: 0
        String.format(Locale.US, "%.1f hrs", mins / 60.0)
    }
    val igHours = remember(profileDevice) {
        val mins = profileDevice?.appUsages?.firstOrNull { it.app == TrackedApp.INSTAGRAM }?.dailyDurationMin ?: 0
        String.format(Locale.US, "%.1f hrs", mins / 60.0)
    }

    val trackedRows = remember(profileDevice) {
        listOf(
            Triple(TrackedApp.YOUTUBE, "YouTube", "Streaming video service") to Icons.Outlined.PlayArrow,
            Triple(TrackedApp.TIKTOK, "TikTok", "Short-form video app") to Icons.Outlined.Videocam,
            Triple(TrackedApp.INSTAGRAM, "Instagram", "Social media and reels") to Icons.Outlined.PhotoCamera,
        )
    }

    val recentBlockAlerts = remember(uiState.alerts) {
        uiState.alerts
            .filter { it.alertType == AlertType.APP_BLOCKED || it.alertType == AlertType.BLOCK_APPLIED || it.alertType == AlertType.QUOTA_EXCEEDED_100 }
            .ifEmpty { uiState.alerts }
            .take(3)
    }

    val scheduleSummary = remember(profileDevice) {
        val rule = profileDevice?.schedules?.firstOrNull { it.isEnabled }
        if (rule != null) {
            "${Formatters.formatClockMinutes(rule.startMinutes)} - ${Formatters.formatClockMinutes(rule.endMinutes)}"
        } else {
            "08:00 AM - 09:00 PM"
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        WfTopHeader(
            title = "Profile",
            unreadAlertsCount = uiState.unreadAlertsCount,
            onToggleTheme = onToggleTheme,
            onStatusClick = onStatusClick,
            onAlertsClick = onAlertsClick,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("wf_profile_list"),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "detailheader") {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    WfCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(wf.muted),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "Profile avatar",
                                    tint = wf.mutedForeground,
                                    modifier = Modifier.size(29.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = profileDevice?.displayName ?: "Kids Tablet Profile",
                                            style = WfH2,
                                            color = wf.foreground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Managed under ZXHN H188A V1.0",
                                            style = WfBodySm,
                                            color = wf.mutedForeground,
                                            maxLines = 2,
                                        )
                                    }
                                    if (profileDevice != null) {
                                        WfDefaultButton(
                                            text = "Edit Profile",
                                            onClick = { showEditDialog = true },
                                            compact = true,
                                            tag = "wf_profile_edit_btn",
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    WfCountStat(
                                        value = (profileDevice?.blockedAppsCount ?: 0).toString(),
                                        label = "Apps",
                                    )
                                    WfCountStat(
                                        value = dailyQuotaLabel,
                                        label = "Quota",
                                    )
                                    WfCountStat(
                                        value = statusLabel,
                                        label = "Status",
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "statrow") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WfStatTile(
                            label = "Daily Consumption",
                            value = Formatters.formatData(profileDevice?.dailyUsedMb ?: 0.0),
                            compactNumber = true,
                            icon = Icons.Outlined.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                        WfStatTile(
                            label = "YouTube Usage",
                            value = ytHours,
                            compactNumber = true,
                            icon = Icons.Outlined.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WfStatTile(
                            label = "TikTok Usage",
                            value = ttHours,
                            compactNumber = true,
                            sparkPoints = listOf(0.74f, 0.82f, 0.54f, 0.66f, 0.38f, 0.46f, 0.26f),
                            icon = Icons.Outlined.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                        WfStatTile(
                            label = "Instagram Usage",
                            value = igHours,
                            compactNumber = true,
                            icon = Icons.Outlined.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item(key = "blocked_header") {
                Text(
                    text = "Blocked Applications",
                    style = WfH4,
                    color = wf.foreground,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            }

            items(trackedRows, key = { "wf_prof_app_${it.first.first.id}" }) { (info, icon) ->
                val (app, appTitle, appDesc) = info
                val isBlocked = profileDevice?.appUsages?.firstOrNull { it.app == app }?.isBlocked == true
                WfOutlinedListItem(
                    icon = icon,
                    title = appTitle,
                    badge = if (isBlocked) "Blocked" else "Allowed",
                    subtitle = appDesc,
                    meta = "Restricted 24/7 · ZXHN H188A V1.0",
                    trailing = {
                        WfSwitch(
                            checked = isBlocked,
                            onCheckedChange = { checked ->
                                profileDevice?.let { onToggleAppBlock(it.mac, app, checked) }
                            },
                            contentDescription = "Block $appTitle",
                            tag = "wf_profile_app_switch_${app.id}",
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (recentBlockAlerts.isNotEmpty()) {
                item(key = "activity_header") {
                    Text(
                        text = "Recent App Blocks",
                        style = WfH4,
                        color = wf.foreground,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(recentBlockAlerts, key = { "wf_act_${it.id}" }) { alert ->
                    WfOutlinedListItem(
                        icon = Icons.Outlined.LocalOffer,
                        title = alert.title,
                        badge = "Enforced",
                        subtitle = alert.message,
                        meta = "${Formatters.formatRelativeTime(alert.timestampEpochMs)} · ZXHN H188A V1.0",
                        trailing = {
                            WfSwitch(
                                checked = true,
                                onCheckedChange = {},
                                contentDescription = "Rule active",
                            )
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            item(key = "proplist") {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    WfCard(
                        contentPadding = 18.dp,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Profile Rules",
                            style = WfCardTitle,
                            color = wf.foreground,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        WfPropRow(label = "Daily Data Quota", value = "$dailyQuotaLabel per day")
                        HorizontalDivider(thickness = 1.dp, color = wf.border)
                        WfPropRow(label = "Access Schedule", value = scheduleSummary)
                        HorizontalDivider(thickness = 1.dp, color = wf.border)
                        WfPropRow(label = "Exceeded Quota Action", value = "Block Internet Access")
                    }
                }
            }
        }
    }

    if (showEditDialog && profileDevice != null) {
        WfEditDeviceDialog(
            device = profileDevice,
            onDismiss = { showEditDialog = false },
            onSave = { name, type ->
                onUpdateProfile(profileDevice.mac, name, type)
                showEditDialog = false
            },
        )
    }
}

@Composable
private fun WfCountStat(value: String, label: String) {
    val wf = rememberWfPalette()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = value,
            style = WfBodySm.copy(fontWeight = FontWeight.SemiBold),
            color = wf.foreground,
        )
        Text(
            text = label,
            style = WfBodySm,
            color = wf.mutedForeground,
        )
    }
}

@Composable
private fun WfPropRow(label: String, value: String) {
    val wf = rememberWfPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = WfBodySm,
            color = wf.mutedForeground,
            modifier = Modifier.weight(0.48f),
        )
        Text(
            text = value,
            style = WfBodySm.copy(fontWeight = FontWeight.Medium),
            color = wf.foreground,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.52f),
        )
    }
}
