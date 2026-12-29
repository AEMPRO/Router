package com.example.data.repository

import com.example.data.local.AccessScheduleEntity
import com.example.data.local.AlertEventEntity
import com.example.data.local.DeviceAppUsageEntity
import com.example.data.local.DeviceEntity
import com.example.data.local.NetShieldDao
import com.example.data.local.SecurePrefsStore
import com.example.data.model.AccessStatus
import com.example.data.model.AlertEventUi
import com.example.data.model.AlertSeverity
import com.example.data.model.AlertType
import com.example.data.model.AppDesignStyle
import com.example.data.model.AppMode
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUsageItem
import com.example.data.model.BreezeAccent
import com.example.data.model.ConnectionBand
import com.example.data.model.ConnectionSettings
import com.example.data.model.DeviceType
import com.example.data.model.DeviceUiModel
import com.example.data.model.DnsProvider
import com.example.data.model.Formatters
import com.example.data.model.HistoryPoint
import com.example.data.model.QuotaPeriodType
import com.example.data.model.RouterConnectionStatus
import com.example.data.model.ScheduleRule
import com.example.data.model.TrackedApp
import com.example.data.model.UsagePeriod
import com.example.data.remote.DnsFilterClient
import com.example.data.remote.RouterResult
import com.example.data.remote.ZteRouterClient
import com.example.notifications.QuotaNotifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar

class NetworkRepository(
    private val dao: NetShieldDao,
    private val prefsStore: SecurePrefsStore,
    private val routerClient: ZteRouterClient,
    private val dnsClient: DnsFilterClient,
    private val notifier: QuotaNotifier,
) {
    val settingsFlow: Flow<ConnectionSettings> = prefsStore.settingsFlow

    private val _connectionStatus = MutableStateFlow(
        RouterConnectionStatus(
            isConnected = true,
            isDnsConnected = false,
            message = "وضع المعاينة التفاعلي جاهز للتجربة",
            dnsMessage = "اربط NextDNS أو AdGuard من الإعدادات للتفعيل الحقيقي",
            lastSyncEpochMs = System.currentTimeMillis(),
        )
    )
    val connectionStatus: StateFlow<RouterConnectionStatus> = _connectionStatus.asStateFlow()

    val devicesFlow: Flow<List<DeviceUiModel>> = combine(
        dao.observeDevices(),
        dao.observeAllAppUsage(),
        dao.observeAllSchedules(),
    ) { devices, apps, schedules ->
        val appsByMac = apps.groupBy { it.mac }
        val schedulesByMac = schedules.groupBy { it.mac }
        devices.map { entity ->
            entity.toUiModel(
                appEntities = appsByMac[entity.mac].orEmpty(),
                scheduleEntities = schedulesByMac[entity.mac].orEmpty(),
            )
        }
    }

    fun observeDevice(mac: String): Flow<DeviceUiModel?> = combine(
        dao.observeDevice(mac),
        dao.observeAppUsageForDevice(mac),
        dao.observeSchedulesForDevice(mac),
    ) { entity, apps, schedules ->
        entity?.toUiModel(apps, schedules)
    }

    fun observeHistory(period: UsagePeriod): Flow<List<HistoryPoint>> =
        dao.observeHistory(period.name).map { list ->
            list.map { HistoryPoint(label = it.label, totalMb = it.totalMb) }
        }

    val alertsFlow: Flow<List<AlertEventUi>> = dao.observeAlerts().map { list ->
        list.map { entity ->
            AlertEventUi(
                id = entity.id,
                deviceMac = entity.deviceMac,
                deviceName = entity.deviceName,
                alertType = runCatching { AlertType.valueOf(entity.alertType) }.getOrDefault(AlertType.CONNECTION_STATUS),
                severity = runCatching { AlertSeverity.valueOf(entity.severity) }.getOrDefault(AlertSeverity.INFO),
                title = entity.title,
                message = entity.message,
                timestampEpochMs = entity.timestampEpochMs,
                isRead = entity.isRead,
            )
        }
    }

    suspend fun ensureSeeded() {
        if (dao.countDevices() == 0) {
            dao.upsertDevices(PreviewDataSeeder.seedDevices())
            dao.upsertAppUsages(PreviewDataSeeder.seedAppUsages())
            dao.insertSchedules(PreviewDataSeeder.seedSchedules())
            dao.insertHistory(PreviewDataSeeder.seedHistory())
            dao.insertAlerts(PreviewDataSeeder.seedAlerts())
        }
    }

    suspend fun refreshAll(): String {
        val settings = prefsStore.getSettings()
        if (settings.mode == AppMode.PREVIEW) {
            checkExpiredTimedBlocks()
            _connectionStatus.value = RouterConnectionStatus(
                isConnected = true,
                isLoading = false,
                isDnsConnected = false,
                message = "تم تحديث بيانات المعاينة بنجاح",
                dnsMessage = if (settings.dnsProvider == DnsProvider.NONE) {
                    "وضع المعاينة يحاكي حظر التطبيقات عبر DNS"
                } else {
                    "تم حفظ إعدادات ${settings.dnsProvider.labelAr}"
                },
                lastSyncEpochMs = System.currentTimeMillis(),
            )
            return "تم تحديث البيانات (وضع المعاينة)"
        }

        _connectionStatus.value = _connectionStatus.value.copy(isLoading = true)
        val routerRes = routerClient.fetchConnectedDevices(
            host = settings.routerHost,
            username = settings.routerUsername,
            password = settings.routerPassword,
        )

        var routerOk = false
        var routerMsg: String
        when (routerRes) {
            is RouterResult.Error -> {
                routerMsg = routerRes.messageAr
            }
            is RouterResult.Success -> {
                routerOk = true
                val existing = dao.getAllDevicesOnce().associateBy { it.mac }
                val now = System.currentTimeMillis()
                val merged = routerRes.data.map { host ->
                    val prev = existing[host.mac]
                    prev?.copy(
                        originalName = host.name,
                        ipAddress = host.ipAddress,
                        band = host.band.name,
                        isOnline = host.isOnline,
                        lastSeenEpochMs = now,
                    ) ?: DeviceEntity(
                        mac = host.mac,
                        originalName = host.name,
                        deviceType = host.deviceType.name,
                        ipAddress = host.ipAddress,
                        band = host.band.name,
                        signalPercent = 85,
                        isOnline = host.isOnline,
                        accessStatus = AccessStatus.ACTIVE.name,
                        dailyUsedMb = 0.0,
                        weeklyUsedMb = 0.0,
                        monthlyUsedMb = 0.0,
                        dailyDurationMin = 0,
                        weeklyDurationMin = 0,
                        monthlyDurationMin = 0,
                        lastSeenEpochMs = now,
                    )
                }
                if (merged.isNotEmpty()) {
                    dao.upsertDevices(merged)
                }
                routerMsg = "تم جلب ${routerRes.data.size} جهاز من الراوتر بنجاح"
            }
        }

        var dnsOk = false
        var dnsMsg = "خدمة DNS غير مرتبطة"
        if (settings.dnsProvider != DnsProvider.NONE) {
            when (val dnsRes = dnsClient.fetchAnalyticsSummary(settings)) {
                is RouterResult.Error -> dnsMsg = dnsRes.messageAr
                is RouterResult.Success -> {
                    dnsOk = true
                    dnsMsg = "${settings.dnsProvider.labelAr}: ${dnsRes.data.totalQueries} طلب (${dnsRes.data.blockedQueries} محظور)"
                    // Sync global blocked status flags for known services
                    val devices = dao.getAllDevicesOnce()
                    val updates = mutableListOf<DeviceAppUsageEntity>()
                    devices.forEach { d ->
                        TrackedApp.blockableApps.forEach { app ->
                            val slug = if (settings.dnsProvider == DnsProvider.NEXTDNS) app.nextDnsSlug else app.adGuardSlug
                            val existingUsage = dao.getAppUsage(d.mac, app.id)
                            val isBlocked = dnsRes.data.blockedServiceSlugs.contains(slug)
                            if (existingUsage != null && existingUsage.isBlocked != isBlocked) {
                                updates.add(existingUsage.copy(isBlocked = isBlocked))
                            }
                        }
                    }
                    if (updates.isNotEmpty()) dao.upsertAppUsages(updates)
                }
            }
        }

        checkExpiredTimedBlocks()

        _connectionStatus.value = RouterConnectionStatus(
            isConnected = routerOk,
            isLoading = false,
            isDnsConnected = dnsOk,
            message = routerMsg,
            dnsMessage = dnsMsg,
            lastSyncEpochMs = System.currentTimeMillis(),
        )
        return routerMsg
    }

    suspend fun testRouterConnection(settings: ConnectionSettings): RouterResult<String> {
        return routerClient.testLogin(settings.routerHost, settings.routerUsername, settings.routerPassword)
    }

    suspend fun testDnsConnection(settings: ConnectionSettings): RouterResult<String> {
        return dnsClient.testConnection(settings)
    }

    suspend fun saveSettings(settings: ConnectionSettings) {
        prefsStore.saveSettings(settings)
        if (settings.mode == AppMode.PREVIEW) {
            _connectionStatus.value = _connectionStatus.value.copy(
                isConnected = true,
                message = "تم التفعيل في وضع المعاينة للتجربة",
            )
        }
    }

    suspend fun switchMode(mode: AppMode) {
        prefsStore.setMode(mode)
        refreshAll()
    }

    suspend fun setDesignStyle(style: AppDesignStyle) {
        prefsStore.setDesignStyle(style)
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        prefsStore.setThemeMode(mode)
    }

    suspend fun setBreezeAccent(accent: BreezeAccent) {
        prefsStore.setBreezeAccent(accent)
    }

    suspend fun updateDeviceProfile(mac: String, customName: String, deviceType: DeviceType) {
        val current = dao.getDeviceByMac(mac) ?: return
        dao.updateDevice(current.copy(customName = customName.trim(), deviceType = deviceType.name))
    }

    suspend fun setDeviceBlocked(
        mac: String,
        status: AccessStatus,
        startEpochMs: Long? = null,
        untilEpochMs: Long? = null,
    ): String {
        val device = dao.getDeviceByMac(mac) ?: return "لم يتم العثور على الجهاز"
        val settings = prefsStore.getSettings()
        val shouldBlock = status != AccessStatus.ACTIVE

        if (settings.mode == AppMode.LIVE) {
            val res = routerClient.setMacBlocked(
                host = settings.routerHost,
                username = settings.routerUsername,
                password = settings.routerPassword,
                mac = mac,
                deviceName = device.customName.ifBlank { device.originalName },
                blocked = shouldBlock,
            )
            if (res is RouterResult.Error) return res.messageAr
        }

        val updated = device.copy(
            accessStatus = status.name,
            isOnline = !shouldBlock,
            blockStartEpochMs = startEpochMs,
            blockUntilEpochMs = untilEpochMs,
            // Manual restore clears the hard quota lock flag so the device can reconnect
            isQuotaLocked = if (status == AccessStatus.ACTIVE) false else device.isQuotaLocked,
            lockedReasonPeriod = if (status == AccessStatus.ACTIVE) null else device.lockedReasonPeriod,
        )
        dao.updateDevice(updated)

        val displayName = device.customName.ifBlank { device.originalName }
        val (alertType, title, message) = when (status) {
            AccessStatus.ACTIVE -> Triple(
                AlertType.MANUAL_RESTORE,
                "إعادة تشغيل الإنترنت — $displayName",
                "تم فتح الاتصال يدوياً للجهاز بنجاح.",
            )
            AccessStatus.BLOCKED_PERMANENT -> Triple(
                AlertType.BLOCK_APPLIED,
                "فصل دائم — $displayName",
                "تم حظر الإنترنت عن الجهاز حتى تعيد تفعيله يدوياً.",
            )
            AccessStatus.BLOCKED_TIMED -> Triple(
                AlertType.BLOCK_APPLIED,
                "فصل مؤقت — $displayName",
                "تم فصل الجهاز مؤقتاً وسيتوقف الحظر عند انتهاء المؤقت.",
            )
            AccessStatus.BLOCKED_PERIOD -> Triple(
                AlertType.BLOCK_APPLIED,
                "فصل لفترة محددة — $displayName",
                "تم جدولة فصل الإنترنت عن الجهاز خلال الفترة المختارة.",
            )
            else -> Triple(
                AlertType.BLOCK_APPLIED,
                "تحديث حالة — $displayName",
                "الحالة الجديدة: ${status.labelAr}",
            )
        }
        dao.insertAlert(
            AlertEventEntity(
                deviceMac = mac,
                deviceName = displayName,
                alertType = alertType.name,
                severity = AlertSeverity.INFO.name,
                title = title,
                message = message,
                timestampEpochMs = System.currentTimeMillis(),
            )
        )
        return title
    }

    suspend fun toggleAppBlock(mac: String, app: TrackedApp, blocked: Boolean): String {
        val device = dao.getDeviceByMac(mac) ?: return "لم يتم العثور على الجهاز"
        val settings = prefsStore.getSettings()
        if (settings.mode == AppMode.LIVE && settings.dnsProvider != DnsProvider.NONE) {
            val res = dnsClient.setServiceBlocked(settings, app, blocked)
            if (res is RouterResult.Error) return res.messageAr
        }

        val current = dao.getAppUsage(mac, app.id)
        val updated = current?.copy(isBlocked = blocked) ?: DeviceAppUsageEntity(
            mac = mac,
            appId = app.id,
            dailyUsedMb = 0.0,
            weeklyUsedMb = 0.0,
            monthlyUsedMb = 0.0,
            dailyDurationMin = 0,
            weeklyDurationMin = 0,
            monthlyDurationMin = 0,
            isBlocked = blocked,
        )
        dao.upsertAppUsage(updated)

        val displayName = device.customName.ifBlank { device.originalName }
        val actionLabel = if (blocked) "تم حظر ${app.labelAr}" else "تم إلغاء حظر ${app.labelAr}"
        dao.insertAlert(
            AlertEventEntity(
                deviceMac = mac,
                deviceName = displayName,
                alertType = AlertType.APP_BLOCKED.name,
                severity = AlertSeverity.INFO.name,
                title = "$actionLabel — $displayName",
                message = if (settings.mode == AppMode.LIVE && settings.dnsProvider != DnsProvider.NONE) {
                    "تم تطبيق القاعدة عبر ${settings.dnsProvider.labelAr}."
                } else {
                    "تم حفظ القاعدة محلياً (وضع المعاينة)."
                },
                timestampEpochMs = System.currentTimeMillis(),
            )
        )
        return "$actionLabel بنجاح"
    }

    suspend fun addSchedule(
        mac: String,
        daysMask: Int,
        startMinutes: Int,
        endMinutes: Int,
        label: String,
    ) {
        dao.insertSchedule(
            AccessScheduleEntity(
                mac = mac,
                daysMask = daysMask,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                label = label.trim().ifBlank { "فترة تشغيل" },
                isEnabled = true,
            )
        )
    }

    suspend fun toggleSchedule(rule: ScheduleRule, enabled: Boolean) {
        dao.updateSchedule(
            AccessScheduleEntity(
                id = rule.id,
                mac = rule.mac,
                daysMask = rule.daysMask,
                startMinutes = rule.startMinutes,
                endMinutes = rule.endMinutes,
                label = rule.label,
                isEnabled = enabled,
            )
        )
    }

    suspend fun deleteSchedule(id: Long) {
        dao.deleteSchedule(id)
    }

    suspend fun updateQuotas(
        mac: String,
        dailyQuotaMb: Double?,
        weeklyQuotaMb: Double?,
        monthlyQuotaMb: Double?,
    ): String {
        val device = dao.getDeviceByMac(mac) ?: return "لم يتم العثور على الجهاز"
        val updated = device.copy(
            dailyQuotaMb = dailyQuotaMb?.takeIf { it > 0.0 },
            weeklyQuotaMb = weeklyQuotaMb?.takeIf { it > 0.0 },
            monthlyQuotaMb = monthlyQuotaMb?.takeIf { it > 0.0 },
        )
        // If user increased quota above current usage and device was locked for that reason, unlock cleanly
        val stillExceeds = isExceedingAnyQuota(updated)
        val finalDevice = if (updated.isQuotaLocked && !stillExceeds) {
            updated.copy(
                isQuotaLocked = false,
                lockedReasonPeriod = null,
                accessStatus = AccessStatus.ACTIVE.name,
                isOnline = true,
            )
        } else {
            updated
        }
        dao.updateDevice(finalDevice)
        evaluateQuotasForDevice(finalDevice)

        return if (device.isQuotaLocked && !finalDevice.isQuotaLocked) {
            "تم رفع الحصة وإعادة فتح الإنترنت للجهاز"
        } else {
            "تم تحديث حصص البيانات بنجاح"
        }
    }

    suspend fun increaseQuota(mac: String, period: QuotaPeriodType, addMb: Double): String {
        val device = dao.getDeviceByMac(mac) ?: return "لم يتم العثور على الجهاز"
        val updated = when (period) {
            QuotaPeriodType.DAILY -> device.copy(
                dailyQuotaMb = (device.dailyQuotaMb ?: device.dailyUsedMb) + addMb,
                warned80Daily = false,
            )
            QuotaPeriodType.WEEKLY -> device.copy(
                weeklyQuotaMb = (device.weeklyQuotaMb ?: device.weeklyUsedMb) + addMb,
                warned80Weekly = false,
            )
            QuotaPeriodType.MONTHLY -> device.copy(
                monthlyQuotaMb = (device.monthlyQuotaMb ?: device.monthlyUsedMb) + addMb,
                warned80Monthly = false,
            )
        }
        return updateQuotas(
            mac = mac,
            dailyQuotaMb = updated.dailyQuotaMb,
            weeklyQuotaMb = updated.weeklyQuotaMb,
            monthlyQuotaMb = updated.monthlyQuotaMb,
        )
    }

    suspend fun resetUsage(mac: String, period: QuotaPeriodType): String {
        val device = dao.getDeviceByMac(mac) ?: return "لم يتم العثور على الجهاز"
        val reset = when (period) {
            QuotaPeriodType.DAILY -> device.copy(
                dailyUsedMb = 0.0,
                dailyDurationMin = 0,
                warned80Daily = false,
            )
            QuotaPeriodType.WEEKLY -> device.copy(
                weeklyUsedMb = 0.0,
                weeklyDurationMin = 0,
                warned80Weekly = false,
            )
            QuotaPeriodType.MONTHLY -> device.copy(
                monthlyUsedMb = 0.0,
                monthlyDurationMin = 0,
                warned80Monthly = false,
            )
        }
        val shouldUnlock = reset.isQuotaLocked && !isExceedingAnyQuota(reset)
        dao.updateDevice(
            if (shouldUnlock) {
                reset.copy(
                    isQuotaLocked = false,
                    lockedReasonPeriod = null,
                    accessStatus = AccessStatus.ACTIVE.name,
                    isOnline = true,
                )
            } else reset
        )
        return "تم تصفير الاستهلاك ${period.labelAr}"
    }

    /**
     * Used in Preview Mode (or manual testing) to simulate additional consumption on a device
     * and verify the 80% warning alert + 100% hard-lock disconnect automatically.
     */
    suspend fun simulateAdditionalUsage(mac: String, addMb: Double): String {
        val device = dao.getDeviceByMac(mac) ?: return "لم يتم العثور على الجهاز"
        if (device.accessStatus != AccessStatus.ACTIVE.name) {
            return "الجهاز مفصول حالياً ولا يمكن زيادة استهلاكه."
        }
        val updated = device.copy(
            dailyUsedMb = device.dailyUsedMb + addMb,
            weeklyUsedMb = device.weeklyUsedMb + addMb,
            monthlyUsedMb = device.monthlyUsedMb + addMb,
            dailyDurationMin = device.dailyDurationMin + (addMb / 18.0).toInt().coerceAtLeast(1),
            weeklyDurationMin = device.weeklyDurationMin + (addMb / 18.0).toInt().coerceAtLeast(1),
            monthlyDurationMin = device.monthlyDurationMin + (addMb / 18.0).toInt().coerceAtLeast(1),
            lastSeenEpochMs = System.currentTimeMillis(),
        )
        dao.updateDevice(updated)

        // Distribute simulated usage to YouTube so charts reflect changes immediately
        val yt = dao.getAppUsage(mac, TrackedApp.YOUTUBE.id)
        if (yt != null) {
            dao.upsertAppUsage(
                yt.copy(
                    dailyUsedMb = yt.dailyUsedMb + addMb * 0.65,
                    weeklyUsedMb = yt.weeklyUsedMb + addMb * 0.65,
                    monthlyUsedMb = yt.monthlyUsedMb + addMb * 0.65,
                )
            )
        }
        val afterQuota = evaluateQuotasForDevice(updated)
        return when {
            afterQuota.isQuotaLocked -> "تجاوز الجهاز 100% — تم فصله تلقائياً وإرسال إشعار!"
            afterQuota.warned80Daily && !device.warned80Daily -> "بلغ الجهاز 80% من الحصة — تم إرسال تنبيه!"
            else -> "تمت إضافة ${Formatters.formatData(addMb)} لاستهلاك الجهاز."
        }
    }

    suspend fun evaluateQuotasForDevice(device: DeviceEntity): DeviceEntity {
        val settings = prefsStore.getSettings()
        val displayName = device.customName.ifBlank { device.originalName }
        var current = device

        val checks = listOf(
            Triple(QuotaPeriodType.DAILY, current.dailyUsedMb, current.dailyQuotaMb),
            Triple(QuotaPeriodType.WEEKLY, current.weeklyUsedMb, current.weeklyQuotaMb),
            Triple(QuotaPeriodType.MONTHLY, current.monthlyUsedMb, current.monthlyQuotaMb),
        )

        for ((period, used, quota) in checks) {
            if (quota == null || quota <= 0.0) continue
            val ratio = used / quota

            if (ratio >= 1.0 && !current.isQuotaLocked) {
                current = current.copy(
                    isQuotaLocked = true,
                    lockedReasonPeriod = period.name,
                    accessStatus = AccessStatus.QUOTA_LOCKED.name,
                    isOnline = false,
                    warned80Daily = if (period == QuotaPeriodType.DAILY) true else current.warned80Daily,
                    warned80Weekly = if (period == QuotaPeriodType.WEEKLY) true else current.warned80Weekly,
                    warned80Monthly = if (period == QuotaPeriodType.MONTHLY) true else current.warned80Monthly,
                )
                dao.updateDevice(current)
                if (settings.mode == AppMode.LIVE) {
                    routerClient.setMacBlocked(
                        settings.routerHost,
                        settings.routerUsername,
                        settings.routerPassword,
                        current.mac,
                        displayName,
                        blocked = true,
                    )
                }
                val title = "تم فصل $displayName (تجاوز 100%)"
                val msg = "تجاوز الجهاز الحصة ال${period.labelAr} (${Formatters.formatData(used)} / ${Formatters.formatData(quota)}). لن يعود الإنترنت إلا بعد فتحه أو زيادة الحصة من التطبيق."
                dao.insertAlert(
                    AlertEventEntity(
                        deviceMac = current.mac,
                        deviceName = displayName,
                        alertType = AlertType.QUOTA_EXCEEDED_100.name,
                        severity = AlertSeverity.CRITICAL.name,
                        title = title,
                        message = msg,
                        timestampEpochMs = System.currentTimeMillis(),
                    )
                )
                if (settings.notificationsEnabled) {
                    notifier.sendQuotaAlert(current.mac.hashCode() + 100, title, msg, isCritical = true)
                }
                break
            } else if (ratio >= 0.8 && ratio < 1.0) {
                val alreadyWarned = when (period) {
                    QuotaPeriodType.DAILY -> current.warned80Daily
                    QuotaPeriodType.WEEKLY -> current.warned80Weekly
                    QuotaPeriodType.MONTHLY -> current.warned80Monthly
                }
                if (!alreadyWarned) {
                    current = when (period) {
                        QuotaPeriodType.DAILY -> current.copy(warned80Daily = true)
                        QuotaPeriodType.WEEKLY -> current.copy(warned80Weekly = true)
                        QuotaPeriodType.MONTHLY -> current.copy(warned80Monthly = true)
                    }
                    dao.updateDevice(current)
                    val pct = (ratio * 100).toInt()
                    val title = "تنبيه $pct% — $displayName"
                    val msg = "وصل الجهاز إلى $pct% من الحصة ال${period.labelAr} (${Formatters.formatData(used)} / ${Formatters.formatData(quota)}). سيتم الفصل تلقائياً عند 100%."
                    dao.insertAlert(
                        AlertEventEntity(
                            deviceMac = current.mac,
                            deviceName = displayName,
                            alertType = AlertType.QUOTA_WARNING_80.name,
                            severity = AlertSeverity.WARNING.name,
                            title = title,
                            message = msg,
                            timestampEpochMs = System.currentTimeMillis(),
                        )
                    )
                    if (settings.notificationsEnabled) {
                        notifier.sendQuotaAlert(current.mac.hashCode() + 80, title, msg, isCritical = false)
                    }
                }
            }
        }
        return current
    }

    suspend fun checkExpiredTimedBlocks() {
        val now = System.currentTimeMillis()
        val settings = prefsStore.getSettings()
        val devices = dao.getAllDevicesOnce()

        for (device in devices) {
            if (device.isQuotaLocked) continue // Hard lock NEVER auto-unlocks!
            val status = runCatching { AccessStatus.valueOf(device.accessStatus) }.getOrDefault(AccessStatus.ACTIVE)
            if ((status == AccessStatus.BLOCKED_TIMED || status == AccessStatus.BLOCKED_PERIOD) &&
                device.blockUntilEpochMs != null &&
                now >= device.blockUntilEpochMs
            ) {
                if (settings.mode == AppMode.LIVE) {
                    routerClient.setMacBlocked(
                        settings.routerHost,
                        settings.routerUsername,
                        settings.routerPassword,
                        device.mac,
                        device.customName.ifBlank { device.originalName },
                        blocked = false,
                    )
                }
                dao.updateDevice(
                    device.copy(
                        accessStatus = AccessStatus.ACTIVE.name,
                        isOnline = true,
                        blockStartEpochMs = null,
                        blockUntilEpochMs = null,
                    )
                )
                val name = device.customName.ifBlank { device.originalName }
                dao.insertAlert(
                    AlertEventEntity(
                        deviceMac = device.mac,
                        deviceName = name,
                        alertType = AlertType.TIMER_EXPIRED.name,
                        severity = AlertSeverity.INFO.name,
                        title = "انتهى وقت الفصل — $name",
                        message = "تمت إعادة الاتصال بالجهاز تلقائياً بعد انتهاء المدة المحددة.",
                        timestampEpochMs = now,
                    )
                )
                if (settings.notificationsEnabled) {
                    notifier.sendControlAlert(device.mac.hashCode() + 200, "انتهى وقت الفصل", "عاد الإنترنت للجهاز: $name")
                }
            }
        }
    }

    suspend fun pauseAllActiveDevices(): Int {
        val devices = dao.getAllDevicesOnce()
        var count = 0
        devices.forEach { d ->
            if (d.accessStatus == AccessStatus.ACTIVE.name) {
                setDeviceBlocked(
                    mac = d.mac,
                    status = AccessStatus.BLOCKED_TIMED,
                    startEpochMs = System.currentTimeMillis(),
                    untilEpochMs = System.currentTimeMillis() + 30 * 60_000L,
                )
                count++
            }
        }
        return count
    }

    suspend fun markAllAlertsRead() {
        dao.markAllAlertsRead()
    }

    private fun isExceedingAnyQuota(device: DeviceEntity): Boolean {
        val daily = device.dailyQuotaMb?.let { it > 0 && device.dailyUsedMb >= it } ?: false
        val weekly = device.weeklyQuotaMb?.let { it > 0 && device.weeklyUsedMb >= it } ?: false
        val monthly = device.monthlyQuotaMb?.let { it > 0 && device.monthlyUsedMb >= it } ?: false
        return daily || weekly || monthly
    }

    fun isNowInsideSchedule(rules: List<ScheduleRule>): Boolean {
        val enabledRules = rules.filter { it.isEnabled }
        if (enabledRules.isEmpty()) return true
        val cal = Calendar.getInstance()
        val dayBitIndex = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return enabledRules.any { rule ->
            val dayMatch = (rule.daysMask and (1 shl dayBitIndex)) != 0
            if (!dayMatch) return@any false
            if (rule.startMinutes <= rule.endMinutes) {
                nowMin in rule.startMinutes..rule.endMinutes
            } else {
                nowMin >= rule.startMinutes || nowMin <= rule.endMinutes
            }
        }
    }

    private fun DeviceEntity.toUiModel(
        appEntities: List<DeviceAppUsageEntity>,
        scheduleEntities: List<AccessScheduleEntity>,
    ): DeviceUiModel {
        val mappedApps = appEntities.map {
            AppUsageItem(
                app = TrackedApp.fromId(it.appId),
                dailyUsedMb = it.dailyUsedMb,
                weeklyUsedMb = it.weeklyUsedMb,
                monthlyUsedMb = it.monthlyUsedMb,
                dailyDurationMin = it.dailyDurationMin,
                weeklyDurationMin = it.weeklyDurationMin,
                monthlyDurationMin = it.monthlyDurationMin,
                isBlocked = it.isBlocked,
            )
        }.sortedByDescending { it.monthlyUsedMb }

        // Ensure all blockable apps are always listed in the device detail control panel
        val presentIds = mappedApps.map { it.app.id }.toSet()
        val missing = TrackedApp.blockableApps.filter { it.id !in presentIds }.map { app ->
            AppUsageItem(
                app = app,
                dailyUsedMb = 0.0,
                weeklyUsedMb = 0.0,
                monthlyUsedMb = 0.0,
                dailyDurationMin = 0,
                weeklyDurationMin = 0,
                monthlyDurationMin = 0,
                isBlocked = false,
            )
        }

        val mappedSchedules = scheduleEntities.map {
            ScheduleRule(
                id = it.id,
                mac = it.mac,
                daysMask = it.daysMask,
                startMinutes = it.startMinutes,
                endMinutes = it.endMinutes,
                label = it.label,
                isEnabled = it.isEnabled,
            )
        }

        return DeviceUiModel(
            mac = mac,
            originalName = originalName,
            customName = customName,
            deviceType = runCatching { DeviceType.valueOf(deviceType) }.getOrDefault(DeviceType.SMARTPHONE),
            ipAddress = ipAddress,
            band = runCatching { ConnectionBand.valueOf(band) }.getOrDefault(ConnectionBand.WIFI_24G),
            signalPercent = signalPercent,
            isOnline = isOnline,
            accessStatus = runCatching { AccessStatus.valueOf(accessStatus) }.getOrDefault(AccessStatus.ACTIVE),
            blockStartEpochMs = blockStartEpochMs,
            blockUntilEpochMs = blockUntilEpochMs,
            dailyUsedMb = dailyUsedMb,
            weeklyUsedMb = weeklyUsedMb,
            monthlyUsedMb = monthlyUsedMb,
            dailyDurationMin = dailyDurationMin,
            weeklyDurationMin = weeklyDurationMin,
            monthlyDurationMin = monthlyDurationMin,
            dailyQuotaMb = dailyQuotaMb,
            weeklyQuotaMb = weeklyQuotaMb,
            monthlyQuotaMb = monthlyQuotaMb,
            isQuotaLocked = isQuotaLocked,
            lockedReasonPeriod = lockedReasonPeriod?.let { runCatching { QuotaPeriodType.valueOf(it) }.getOrNull() },
            warned80Daily = warned80Daily,
            warned80Weekly = warned80Weekly,
            warned80Monthly = warned80Monthly,
            lastSeenEpochMs = lastSeenEpochMs,
            appUsages = mappedApps + missing,
            schedules = mappedSchedules,
        )
    }
}
