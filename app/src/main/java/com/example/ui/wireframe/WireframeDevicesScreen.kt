package com.example.ui.wireframe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessStatus
import com.example.data.model.ConnectionBand
import com.example.data.model.DeviceType
import com.example.data.model.Formatters
import com.example.data.model.UsagePeriod
import com.example.ui.viewmodel.NetShieldUiState

/**
 * Faithful implementation of `devices_d55369b4.html` wired to live app state.
 */
@Composable
fun WireframeDevicesScreen(
    uiState: NetShieldUiState,
    onOpenDevice: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onStatusClick: () -> Unit,
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalDailyMb = uiState.devices.sumOf { it.dailyUsedMb }
    val totalBlockedApps = uiState.devices.sumOf { it.blockedAppsCount }
    val totalSchedules = uiState.devices.sumOf { d -> d.schedules.count { it.isEnabled } }

    Column(modifier = modifier.fillMaxSize()) {
        WfTopHeader(
            title = "Devices",
            unreadAlertsCount = uiState.unreadAlertsCount,
            onToggleTheme = onToggleTheme,
            onStatusClick = onStatusClick,
            onAlertsClick = onAlertsClick,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("wf_devices_list"),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "statrow") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WfStatTile(
                            label = "Online Devices",
                            value = uiState.onlineCount.toString(),
                            delta = "+${uiState.onlineCount.coerceAtMost(3)}",
                            icon = Icons.Outlined.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                        WfStatTile(
                            label = "Data Today",
                            value = Formatters.formatData(totalDailyMb),
                            compactNumber = true,
                            delta = "+15%",
                            icon = Icons.Outlined.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WfStatTile(
                            label = "Blocked Apps",
                            value = totalBlockedApps.toString(),
                            delta = if (totalBlockedApps == 0) "0" else "-$totalBlockedApps",
                            icon = Icons.Outlined.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                        WfStatTile(
                            label = "Schedules",
                            value = totalSchedules.toString(),
                            delta = if (totalSchedules > 0) "1" else "0",
                            icon = Icons.Outlined.CalendarMonth,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            items(uiState.devices, key = { it.mac }) { device ->
                val bandEn = when (device.band) {
                    ConnectionBand.WIFI_5G -> "5 GHz"
                    ConnectionBand.WIFI_24G -> "2.4 GHz"
                    ConnectionBand.LAN -> "Ethernet"
                }
                val typeEn = when (device.deviceType) {
                    DeviceType.SMARTPHONE -> "Mobile"
                    DeviceType.LAPTOP -> "Laptop"
                    DeviceType.SMART_TV -> "Smart Display"
                    DeviceType.TABLET -> "Tablet"
                    DeviceType.GAMING -> "Gaming Console"
                    DeviceType.IOT -> "Smart Device"
                }
                val statusEn = when {
                    device.isQuotaLocked -> "Quota Locked"
                    device.accessStatus == AccessStatus.ACTIVE -> if (device.isWarning80) "Quota Near" else "Active"
                    device.accessStatus == AccessStatus.BLOCKED_PERMANENT -> "Blocked"
                    device.accessStatus == AccessStatus.BLOCKED_TIMED -> "Paused"
                    device.accessStatus == AccessStatus.BLOCKED_PERIOD -> "Scheduled Block"
                    device.accessStatus == AccessStatus.OUTSIDE_SCHEDULE -> "Outside Schedule"
                    else -> "Active"
                }
                WfOutlinedListItem(
                    icon = wfDeviceIcon(device.deviceType),
                    title = device.displayName,
                    subtitle = "$typeEn · ${device.originalName}",
                    meta = "$bandEn · ${Formatters.formatData(device.usedMb(UsagePeriod.DAILY))} today · $statusEn",
                    onClick = { onOpenDevice(device.mac) },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("wf_device_row_${device.mac}"),
                )
            }
        }
    }
}
