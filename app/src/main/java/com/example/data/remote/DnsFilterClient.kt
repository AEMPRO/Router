package com.example.data.remote

import com.example.data.model.ConnectionSettings
import com.example.data.model.DnsProvider
import com.example.data.model.TrackedApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class DnsAnalyticsSummary(
    val provider: DnsProvider,
    val totalQueries: Long,
    val blockedQueries: Long,
    val blockedServiceSlugs: Set<String>,
    val domainHitsByApp: Map<String, Long>,
)

/**
 * REST client for NextDNS (cloud HTTPS API) and AdGuard Home (local Control API).
 */
class DnsFilterClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(settings: ConnectionSettings): RouterResult<String> =
        withContext(Dispatchers.IO) {
            when (settings.dnsProvider) {
                DnsProvider.NONE -> RouterResult.Error("اختر مزود DNS أولاً (NextDNS أو AdGuard Home).")
                DnsProvider.NEXTDNS -> testNextDns(settings.nextDnsProfileId, settings.nextDnsApiKey)
                DnsProvider.ADGUARD_HOME -> testAdGuard(
                    settings.adGuardHost,
                    settings.adGuardUsername,
                    settings.adGuardPassword,
                )
            }
        }

    suspend fun setServiceBlocked(
        settings: ConnectionSettings,
        app: TrackedApp,
        blocked: Boolean,
    ): RouterResult<Unit> = withContext(Dispatchers.IO) {
        when (settings.dnsProvider) {
            DnsProvider.NONE -> RouterResult.Success(Unit)
            DnsProvider.NEXTDNS -> setNextDnsServiceBlocked(
                profileId = settings.nextDnsProfileId,
                apiKey = settings.nextDnsApiKey,
                serviceSlug = app.nextDnsSlug,
                blocked = blocked,
            )
            DnsProvider.ADGUARD_HOME -> setAdGuardServiceBlocked(
                host = settings.adGuardHost,
                username = settings.adGuardUsername,
                password = settings.adGuardPassword,
                serviceSlug = app.adGuardSlug,
                blocked = blocked,
            )
        }
    }

    suspend fun fetchAnalyticsSummary(settings: ConnectionSettings): RouterResult<DnsAnalyticsSummary> =
        withContext(Dispatchers.IO) {
            when (settings.dnsProvider) {
                DnsProvider.NONE -> RouterResult.Error("خدمة DNS غير مرتبطة.")
                DnsProvider.NEXTDNS -> fetchNextDnsAnalytics(settings.nextDnsProfileId, settings.nextDnsApiKey)
                DnsProvider.ADGUARD_HOME -> fetchAdGuardAnalytics(
                    settings.adGuardHost,
                    settings.adGuardUsername,
                    settings.adGuardPassword,
                )
            }
        }

    private fun testNextDns(profileId: String, apiKey: String): RouterResult<String> {
        if (profileId.isBlank() || apiKey.isBlank()) {
            return RouterResult.Error("أدخل معرّف ملف NextDNS ومفتاح API أولاً.")
        }
        return runCatching {
            val req = Request.Builder()
                .url("https://api.nextdns.io/profiles/${profileId.trim()}")
                .header("X-Api-Key", apiKey.trim())
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    RouterResult.Success("تم الاتصال بنجاح بخدمة NextDNS ($profileId).")
                } else if (resp.code == 401 || resp.code == 403) {
                    RouterResult.Error("مفتاح API غير صالح أو لا يملك صلاحية الوصول لهذا الملف.")
                } else {
                    RouterResult.Error("تعذر الوصول لملف NextDNS (رمز ${resp.code}).")
                }
            }
        }.getOrElse { ex ->
            RouterResult.Error("فشل الاتصال بـ NextDNS: ${ex.localizedMessage ?: "خطأ شبكة"}")
        }
    }

    private fun setNextDnsServiceBlocked(
        profileId: String,
        apiKey: String,
        serviceSlug: String,
        blocked: Boolean,
    ): RouterResult<Unit> {
        if (serviceSlug.isBlank()) return RouterResult.Success(Unit)
        if (profileId.isBlank() || apiKey.isBlank()) {
            return RouterResult.Error("أكمل إعدادات NextDNS في شاشة الإعدادات أولاً.")
        }
        return runCatching {
            val payload = JSONObject().put("active", blocked).toString()
            val req = Request.Builder()
                .url("https://api.nextdns.io/profiles/${profileId.trim()}/parentalcontrol/services/$serviceSlug")
                .header("X-Api-Key", apiKey.trim())
                .patch(payload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    RouterResult.Success(Unit)
                } else {
                    RouterResult.Error("فشل تحديث حظر التطبيق عبر NextDNS (رمز ${resp.code}).")
                }
            }
        }.getOrElse { ex ->
            RouterResult.Error("تعذر إرسال قاعدة الحظر لـ NextDNS: ${ex.localizedMessage ?: "خطأ شبكة"}")
        }
    }

    private fun fetchNextDnsAnalytics(profileId: String, apiKey: String): RouterResult<DnsAnalyticsSummary> {
        if (profileId.isBlank() || apiKey.isBlank()) {
            return RouterResult.Error("بيانات NextDNS غير مكتملة.")
        }
        return runCatching {
            val statusReq = Request.Builder()
                .url("https://api.nextdns.io/profiles/${profileId.trim()}/analytics/status?from=-1d")
                .header("X-Api-Key", apiKey.trim())
                .get()
                .build()

            var totalQueries = 0L
            var blockedQueries = 0L
            client.newCall(statusReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@runCatching RouterResult.Error("فشل قراءة إحصائيات NextDNS (رمز ${resp.code}).")
                }
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: JSONArray()
                for (i in 0 until data.length()) {
                    val obj = data.getJSONObject(i)
                    val queries = obj.optLong("queries", 0L)
                    totalQueries += queries
                    if (obj.optString("status") == "blocked") {
                        blockedQueries += queries
                    }
                }
            }

            val domainsReq = Request.Builder()
                .url("https://api.nextdns.io/profiles/${profileId.trim()}/analytics/domains?from=-1d&limit=50")
                .header("X-Api-Key", apiKey.trim())
                .get()
                .build()

            val hitsByApp = mutableMapOf<String, Long>()
            client.newCall(domainsReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: JSONArray()
                    for (i in 0 until data.length()) {
                        val obj = data.getJSONObject(i)
                        val domain = obj.optString("domain", "").lowercase()
                        val queries = obj.optLong("queries", 0L)
                        val matchedApp = TrackedApp.blockableApps.firstOrNull { app ->
                            app.domainHints.any { hint -> domain.contains(hint) }
                        } ?: TrackedApp.BROWSING
                        hitsByApp[matchedApp.id] = (hitsByApp[matchedApp.id] ?: 0L) + queries
                    }
                }
            }

            val servicesReq = Request.Builder()
                .url("https://api.nextdns.io/profiles/${profileId.trim()}/parentalcontrol/services")
                .header("X-Api-Key", apiKey.trim())
                .get()
                .build()

            val blockedSlugs = mutableSetOf<String>()
            client.newCall(servicesReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: JSONArray()
                    for (i in 0 until data.length()) {
                        val obj = data.getJSONObject(i)
                        if (obj.optBoolean("active", false)) {
                            blockedSlugs.add(obj.optString("id"))
                        }
                    }
                }
            }

            RouterResult.Success(
                DnsAnalyticsSummary(
                    provider = DnsProvider.NEXTDNS,
                    totalQueries = totalQueries,
                    blockedQueries = blockedQueries,
                    blockedServiceSlugs = blockedSlugs,
                    domainHitsByApp = hitsByApp,
                )
            )
        }.getOrElse { ex ->
            RouterResult.Error("خطأ قراءة بيانات NextDNS: ${ex.localizedMessage ?: "خطأ شبكة"}")
        }
    }

    private fun normalizeAdGuardHost(host: String): String {
        val clean = host.trim().trimEnd('/')
        return if (clean.startsWith("http://") || clean.startsWith("https://")) clean else "http://$clean"
    }

    private fun testAdGuard(host: String, username: String, password: String): RouterResult<String> {
        if (host.isBlank()) return RouterResult.Error("أدخل عنوان خادم AdGuard Home أولاً.")
        return runCatching {
            val url = "${normalizeAdGuardHost(host)}/control/status"
            val builder = Request.Builder().url(url).get()
            if (username.isNotBlank()) {
                builder.header("Authorization", Credentials.basic(username, password))
            }
            client.newCall(builder.build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    RouterResult.Success("تم الاتصال بنجاح بخادم AdGuard Home.")
                } else if (resp.code == 401 || resp.code == 403) {
                    RouterResult.Error("بيانات دخول AdGuard Home غير صحيحة.")
                } else {
                    RouterResult.Error("تعذر الوصول لخادم AdGuard Home (رمز ${resp.code}).")
                }
            }
        }.getOrElse { ex ->
            RouterResult.Error("فشل الاتصال بـ AdGuard Home: ${ex.localizedMessage ?: "خطأ شبكة"}")
        }
    }

    private fun setAdGuardServiceBlocked(
        host: String,
        username: String,
        password: String,
        serviceSlug: String,
        blocked: Boolean,
    ): RouterResult<Unit> {
        if (serviceSlug.isBlank()) return RouterResult.Success(Unit)
        if (host.isBlank()) return RouterResult.Error("أكمل عنوان خادم AdGuard Home أولاً.")
        return runCatching {
            val base = normalizeAdGuardHost(host)
            val authHeader = if (username.isNotBlank()) Credentials.basic(username, password) else null

            val getReq = Request.Builder().url("$base/control/blocked_services/get").apply {
                if (authHeader != null) header("Authorization", authHeader)
            }.get().build()

            val currentIds = mutableSetOf<String>()
            client.newCall(getReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty().trim()
                    if (body.startsWith("{")) {
                        val arr = JSONObject(body).optJSONArray("ids") ?: JSONArray()
                        for (i in 0 until arr.length()) currentIds.add(arr.getString(i))
                    } else if (body.startsWith("[")) {
                        val arr = JSONArray(body)
                        for (i in 0 until arr.length()) currentIds.add(arr.getString(i))
                    }
                }
            }

            if (blocked) currentIds.add(serviceSlug) else currentIds.remove(serviceSlug)

            val payload = JSONObject().put("ids", JSONArray(currentIds.toList())).toString()
            val setReq = Request.Builder()
                .url("$base/control/blocked_services/set")
                .apply { if (authHeader != null) header("Authorization", authHeader) }
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            client.newCall(setReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    RouterResult.Success(Unit)
                } else {
                    RouterResult.Error("فشل تحديث الخدمات المحظورة في AdGuard Home (رمز ${resp.code}).")
                }
            }
        }.getOrElse { ex ->
            RouterResult.Error("تعذر الاتصال بـ AdGuard Home: ${ex.localizedMessage ?: "خطأ شبكة"}")
        }
    }

    private fun fetchAdGuardAnalytics(
        host: String,
        username: String,
        password: String,
    ): RouterResult<DnsAnalyticsSummary> {
        if (host.isBlank()) return RouterResult.Error("عنوان AdGuard Home غير محدد.")
        return runCatching {
            val base = normalizeAdGuardHost(host)
            val authHeader = if (username.isNotBlank()) Credentials.basic(username, password) else null

            val statsReq = Request.Builder().url("$base/control/stats").apply {
                if (authHeader != null) header("Authorization", authHeader)
            }.get().build()

            var totalQueries = 0L
            var blockedQueries = 0L
            val hitsByApp = mutableMapOf<String, Long>()

            client.newCall(statsReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@runCatching RouterResult.Error("فشل جلب إحصائيات AdGuard (رمز ${resp.code}).")
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                totalQueries = json.optLong("num_dns_queries", 0L)
                blockedQueries = json.optLong("num_blocked_filtering", 0L)
                val topQueried = json.optJSONArray("top_queried_domains") ?: JSONArray()
                for (i in 0 until topQueried.length()) {
                    val item = topQueried.getJSONObject(i)
                    val keys = item.keys()
                    if (keys.hasNext()) {
                        val domain = keys.next().lowercase()
                        val count = item.optLong(domain, 0L)
                        val matched = TrackedApp.blockableApps.firstOrNull { app ->
                            app.domainHints.any { hint -> domain.contains(hint) }
                        } ?: TrackedApp.BROWSING
                        hitsByApp[matched.id] = (hitsByApp[matched.id] ?: 0L) + count
                    }
                }
            }

            val blockedReq = Request.Builder().url("$base/control/blocked_services/get").apply {
                if (authHeader != null) header("Authorization", authHeader)
            }.get().build()

            val blockedSlugs = mutableSetOf<String>()
            client.newCall(blockedReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty().trim()
                    val arr = if (body.startsWith("{")) {
                        JSONObject(body).optJSONArray("ids") ?: JSONArray()
                    } else if (body.startsWith("[")) {
                        JSONArray(body)
                    } else JSONArray()
                    for (i in 0 until arr.length()) blockedSlugs.add(arr.getString(i))
                }
            }

            RouterResult.Success(
                DnsAnalyticsSummary(
                    provider = DnsProvider.ADGUARD_HOME,
                    totalQueries = totalQueries,
                    blockedQueries = blockedQueries,
                    blockedServiceSlugs = blockedSlugs,
                    domainHitsByApp = hitsByApp,
                )
            )
        }.getOrElse { ex ->
            RouterResult.Error("خطأ قراءة بيانات AdGuard Home: ${ex.localizedMessage ?: "خطأ شبكة"}")
        }
    }
}
