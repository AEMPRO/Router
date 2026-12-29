package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ChartBrowsing
import com.example.ui.theme.ChartFacebook
import com.example.ui.theme.ChartGaming
import com.example.ui.theme.ChartInstagram
import com.example.ui.theme.ChartNetflix
import com.example.ui.theme.ChartSnapchat
import com.example.ui.theme.ChartTikTok
import com.example.ui.theme.ChartYouTube
import java.util.Locale

enum class AppMode(val labelAr: String) {
    PREVIEW("وضع المعاينة"),
    LIVE("اتصال حقيقي"),
}

enum class DnsProvider(val labelAr: String) {
    NONE("غير مرتبط"),
    NEXTDNS("NextDNS"),
    ADGUARD_HOME("AdGuard Home"),
}

enum class AppDesignStyle(val labelAr: String, val descriptionAr: String) {
    DEFAULT("الافتراضي", "التصميم الداكن التقني الحالي"),
    WIREFRAME("wireframe", "تصميم أحادي اللون بحدود دقيقة وخط Outfit"),
    BREEZE("breeze", "تصميم عصري بوضع نهاري/ليلي و8 ألوان مميزة"),
}

enum class BreezeAccent(val key: String, val label: String, val swatchHex: Long) {
    ORANGE("accent-orange", "Orange", 0xFFF44C26),
    AMBER("accent-amber", "Amber", 0xFFFFC900),
    GREEN("accent-green", "Green", 0xFF10B956),
    BLUE("accent-blue", "Blue", 0xFF1677F2),
    NAVY("accent-navy", "Navy", 0xFF003893),
    PURPLE("accent-purple", "Purple", 0xFF7C4DFF),
    PINK("accent-pink", "Pink", 0xFFF01E6E),
    CHARCOAL("accent-charcoal", "Charcoal", 0xFF111214),
}

enum class AppThemeMode(val labelAr: String) {
    DARK("داكن"),
    LIGHT("فاتح"),
    SYSTEM("تلقائي"),
}

enum class DeviceType(val labelAr: String) {
    SMARTPHONE("هاتف ذكي"),
    LAPTOP("لابتوب"),
    SMART_TV("تلفاز ذكي"),
    TABLET("جهاز لوحي"),
    GAMING("جهاز ألعاب"),
    IOT("جهاز ذكي"),
}

enum class ConnectionBand(val labelAr: String) {
    WIFI_5G("5GHz"),
    WIFI_24G("2.4GHz"),
    LAN("كابل LAN"),
}

enum class AccessStatus(val labelAr: String) {
    ACTIVE("متصل"),
    BLOCKED_PERMANENT("فصل دائم"),
    BLOCKED_TIMED("فصل مؤقت"),
    BLOCKED_PERIOD("فصل لفترة"),
    QUOTA_LOCKED("مقفول للحصة"),
    OUTSIDE_SCHEDULE("خارج الجدول"),
}

enum class UsagePeriod(val labelAr: String) {
    DAILY("يومي"),
    WEEKLY("أسبوعي"),
    MONTHLY("شهري"),
}

enum class QuotaPeriodType(val labelAr: String) {
    DAILY("يومية"),
    WEEKLY("أسبوعية"),
    MONTHLY("شهرية"),
}

enum class AlertSeverity {
    INFO,
    WARNING,
    CRITICAL,
}

enum class AlertType {
    QUOTA_WARNING_80,
    QUOTA_EXCEEDED_100,
    MANUAL_RESTORE,
    BLOCK_APPLIED,
    TIMER_EXPIRED,
    APP_BLOCKED,
    CONNECTION_STATUS,
}

enum class TrackedApp(
    val id: String,
    val labelAr: String,
    val nextDnsSlug: String,
    val adGuardSlug: String,
    val color: Color,
    val domainHints: List<String>,
) {
    YOUTUBE("youtube", "يوتيوب", "youtube", "youtube", ChartYouTube, listOf("youtube.com", "googlevideo.com", "youtu.be")),
    TIKTOK("tiktok", "تيك توك", "tiktok", "tiktok", ChartTikTok, listOf("tiktok.com", "tiktokcdn.com", "byteoversea.com")),
    INSTAGRAM("instagram", "إنستجرام", "instagram", "instagram", ChartInstagram, listOf("instagram.com", "cdninstagram.com")),
    FACEBOOK("facebook", "فيسبوك", "facebook", "facebook", ChartFacebook, listOf("facebook.com", "fbcdn.net")),
    NETFLIX("netflix", "نتفليكس", "netflix", "netflix", ChartNetflix, listOf("netflix.com", "nflxvideo.net")),
    SNAPCHAT("snapchat", "سناب شات", "snapchat", "snapchat", ChartSnapchat, listOf("snapchat.com", "sc-cdn.net")),
    GAMING("gaming", "الألعاب (PUBG/Roblox)", "roblox", "roblox", ChartGaming, listOf("pubgmobile.com", "roblox.com", "epicgames.com")),
    BROWSING("browsing", "تصفح وخدمات أخرى", "", "", ChartBrowsing, emptyList());

    companion object {
        fun fromId(id: String): TrackedApp = entries.firstOrNull { it.id == id } ?: BROWSING
        val blockableApps: List<TrackedApp> = entries.filter { it != BROWSING }
    }
}

data class ConnectionSettings(
    val mode: AppMode = AppMode.PREVIEW,
    val routerHost: String = "192.168.1.1",
    val routerUsername: String = "admin",
    val routerPassword: String = "",
    val dnsProvider: DnsProvider = DnsProvider.NONE,
    val nextDnsProfileId: String = "",
    val nextDnsApiKey: String = "",
    val adGuardHost: String = "http://192.168.1.10:3000",
    val adGuardUsername: String = "admin",
    val adGuardPassword: String = "",
    val notificationsEnabled: Boolean = true,
    val designStyle: AppDesignStyle = AppDesignStyle.DEFAULT,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val breezeAccent: BreezeAccent = BreezeAccent.ORANGE,
)

data class RouterConnectionStatus(
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val routerModel: String = "ZTE ZXHN H188A",
    val message: String = "",
    val dnsMessage: String = "",
    val isDnsConnected: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
)

data class DeviceUiModel(
    val mac: String,
    val originalName: String,
    val customName: String,
    val deviceType: DeviceType,
    val ipAddress: String,
    val band: ConnectionBand,
    val signalPercent: Int,
    val isOnline: Boolean,
    val accessStatus: AccessStatus,
    val blockStartEpochMs: Long?,
    val blockUntilEpochMs: Long?,
    val dailyUsedMb: Double,
    val weeklyUsedMb: Double,
    val monthlyUsedMb: Double,
    val dailyDurationMin: Int,
    val weeklyDurationMin: Int,
    val monthlyDurationMin: Int,
    val dailyQuotaMb: Double?,
    val weeklyQuotaMb: Double?,
    val monthlyQuotaMb: Double?,
    val isQuotaLocked: Boolean,
    val lockedReasonPeriod: QuotaPeriodType?,
    val warned80Daily: Boolean,
    val warned80Weekly: Boolean,
    val warned80Monthly: Boolean,
    val lastSeenEpochMs: Long,
    val appUsages: List<AppUsageItem> = emptyList(),
    val schedules: List<ScheduleRule> = emptyList(),
) {
    val displayName: String
        get() = customName.ifBlank { originalName }

    fun usedMb(period: UsagePeriod): Double = when (period) {
        UsagePeriod.DAILY -> dailyUsedMb
        UsagePeriod.WEEKLY -> weeklyUsedMb
        UsagePeriod.MONTHLY -> monthlyUsedMb
    }

    fun durationMin(period: UsagePeriod): Int = when (period) {
        UsagePeriod.DAILY -> dailyDurationMin
        UsagePeriod.WEEKLY -> weeklyDurationMin
        UsagePeriod.MONTHLY -> monthlyDurationMin
    }

    fun quotaMb(period: UsagePeriod): Double? = when (period) {
        UsagePeriod.DAILY -> dailyQuotaMb
        UsagePeriod.WEEKLY -> weeklyQuotaMb
        UsagePeriod.MONTHLY -> monthlyQuotaMb
    }

    fun quotaRatio(period: UsagePeriod): Float? {
        val quota = quotaMb(period) ?: return null
        if (quota <= 0.0) return null
        return (usedMb(period) / quota).toFloat().coerceAtLeast(0f)
    }

    val highestQuotaRatio: Float
        get() = listOfNotNull(
            quotaRatio(UsagePeriod.DAILY),
            quotaRatio(UsagePeriod.WEEKLY),
            quotaRatio(UsagePeriod.MONTHLY),
        ).maxOrNull() ?: 0f

    val isWarning80: Boolean
        get() = !isQuotaLocked && highestQuotaRatio in 0.8f..0.9999f

    val isBlocked: Boolean
        get() = accessStatus != AccessStatus.ACTIVE

    val blockedAppsCount: Int
        get() = appUsages.count { it.isBlocked }
}

data class AppUsageItem(
    val app: TrackedApp,
    val dailyUsedMb: Double,
    val weeklyUsedMb: Double,
    val monthlyUsedMb: Double,
    val dailyDurationMin: Int,
    val weeklyDurationMin: Int,
    val monthlyDurationMin: Int,
    val isBlocked: Boolean,
) {
    fun usedMb(period: UsagePeriod): Double = when (period) {
        UsagePeriod.DAILY -> dailyUsedMb
        UsagePeriod.WEEKLY -> weeklyUsedMb
        UsagePeriod.MONTHLY -> monthlyUsedMb
    }

    fun durationMin(period: UsagePeriod): Int = when (period) {
        UsagePeriod.DAILY -> dailyDurationMin
        UsagePeriod.WEEKLY -> weeklyDurationMin
        UsagePeriod.MONTHLY -> monthlyDurationMin
    }
}

data class ScheduleRule(
    val id: Long = 0,
    val mac: String,
    val daysMask: Int, // bit 0 = Sat .. bit 6 = Fri (or Calendar day order helper below)
    val startMinutes: Int, // 0..1439
    val endMinutes: Int, // 0..1439
    val label: String,
    val isEnabled: Boolean,
)

data class HistoryPoint(
    val label: String,
    val totalMb: Double,
)

data class AlertEventUi(
    val id: Long,
    val deviceMac: String,
    val deviceName: String,
    val alertType: AlertType,
    val severity: AlertSeverity,
    val title: String,
    val message: String,
    val timestampEpochMs: Long,
    val isRead: Boolean,
)

object Formatters {
    fun formatData(mb: Double): String {
        return if (mb >= 1024.0) {
            String.format(Locale.US, "%.2f GB", mb / 1024.0)
        } else if (mb >= 10.0) {
            String.format(Locale.US, "%.0f MB", mb)
        } else {
            String.format(Locale.US, "%.1f MB", mb)
        }
    }

    fun formatDurationMinutes(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours == 0 -> "${mins} د"
            mins == 0 -> "${hours} س"
            else -> "${hours} س ${mins} د"
        }
    }

    fun formatClockMinutes(minutes: Int): String {
        val clamped = ((minutes % 1440) + 1440) % 1440
        val h24 = clamped / 60
        val m = clamped % 60
        val suffix = if (h24 < 12) "ص" else "م"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%02d:%02d %s", h12, m, suffix)
    }

    fun formatCountdown(remainingMs: Long): String {
        if (remainingMs <= 0L) return "00:00"
        val totalSec = remainingMs / 1000L
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diffMin = ((nowMs - timestampMs) / 60_000L).coerceAtLeast(0)
        return when {
            diffMin < 1 -> "الآن"
            diffMin < 60 -> "منذ $diffMin د"
            diffMin < 1440 -> "منذ ${diffMin / 60} س"
            else -> "منذ ${diffMin / 1440} يوم"
        }
    }

    val dayLabelsShort: List<String> = listOf("سبت", "أحد", "إثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة")

    fun formatDaysMask(mask: Int): String {
        if (mask == 0b1111111) return "كل يوم"
        if (mask == 0b0111110) return "الأحد - الخميس"
        if (mask == 0b1000001) return "عطلة نهاية الأسبوع"
        val selected = dayLabelsShort.indices.filter { (mask and (1 shl it)) != 0 }
        return if (selected.isEmpty()) "بدون أيام" else selected.joinToString("، ") { dayLabelsShort[it] }
    }
}
