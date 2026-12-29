package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NetShieldThemeExt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BlockOptionsBottomSheet(
    deviceName: String,
    onDismiss: () -> Unit,
    onBlockPermanent: () -> Unit,
    onBlockTimed: (Int) -> Unit,
    onBlockPeriod: (Long, Long) -> Unit,
) {
    val status = NetShieldThemeExt.status
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember { mutableIntStateOf(1) } // 0 = permanent, 1 = timed, 2 = period
    var selectedDurationMin by remember { mutableIntStateOf(60) }
    var customMinutesText by remember { mutableStateOf("90") }
    var periodHoursOffset by remember { mutableIntStateOf(0) } // starts in N hours
    var periodLengthHours by remember { mutableIntStateOf(6) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "فصل الإنترنت عن $deviceName",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BlockModeCard(
                    title = "دائم",
                    icon = Icons.Rounded.Block,
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    modifier = Modifier.weight(1f).testTag("block_mode_permanent"),
                )
                BlockModeCard(
                    title = "مدة معينة",
                    icon = Icons.Rounded.Timer,
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    modifier = Modifier.weight(1f).testTag("block_mode_timed"),
                )
                BlockModeCard(
                    title = "فترة محددة",
                    icon = Icons.Rounded.DateRange,
                    selected = selectedMode == 2,
                    onClick = { selectedMode = 2 },
                    modifier = Modifier.weight(1f).testTag("block_mode_period"),
                )
            }

            when (selectedMode) {
                0 -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = status.dangerContainer,
                        border = BorderStroke(1.dp, status.danger.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = "سيبقى الإنترنت مقطوعاً عن هذا الجهاز بشكل دائم حتى تعيد تشغيله يدوياً من التطبيق.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
                1 -> {
                    Text(
                        text = "اختر مدة الفصل المؤقت:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(15 to "15 د", 30 to "30 د", 60 to "ساعة", 120 to "ساعتان", -1 to "مخصص")
                            .forEach { (mins, label) ->
                                FilterChip(
                                    selected = selectedDurationMin == mins,
                                    onClick = { selectedDurationMin = mins },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.secondary,
                                    ),
                                )
                            }
                    }
                    if (selectedDurationMin == -1) {
                        OutlinedTextField(
                            value = customMinutesText,
                            onValueChange = { customMinutesText = it.filter(Char::isDigit).take(4) },
                            label = { Text("المدة بالدقائق") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                2 -> {
                    Text(
                        text = "يبدأ الفصل بعد:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(0 to "الآن", 1 to "بعد ساعة", 2 to "بعد ساعتين").forEach { (h, label) ->
                            FilterChip(
                                selected = periodHoursOffset == h,
                                onClick = { periodHoursOffset = h },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary,
                                ),
                            )
                        }
                    }
                    Text(
                        text = "يستمر الفصل لمدة:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(3 to "3 ساعات", 6 to "6 ساعات", 12 to "12 ساعة", 24 to "يوم كامل").forEach { (h, label) ->
                            FilterChip(
                                selected = periodLengthHours == h,
                                onClick = { periodLengthHours = h },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary,
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("إلغاء")
                }
                Button(
                    onClick = {
                        when (selectedMode) {
                            0 -> onBlockPermanent()
                            1 -> {
                                val mins = if (selectedDurationMin == -1) {
                                    customMinutesText.toIntOrNull()?.coerceAtLeast(1) ?: 30
                                } else selectedDurationMin
                                onBlockTimed(mins)
                            }
                            2 -> {
                                val now = System.currentTimeMillis()
                                val start = now + periodHoursOffset * 3_600_000L
                                val end = start + periodLengthHours * 3_600_000L
                                onBlockPeriod(start, end)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("confirm_block_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = status.danger),
                ) {
                    Text("تطبيق الفصل", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BlockModeCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
