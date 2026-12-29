package com.example.data.remote

import com.example.data.model.ConnectionBand
import com.example.data.model.DeviceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class LiveRouterHost(
    val mac: String,
    val name: String,
    val ipAddress: String,
    val band: ConnectionBand,
    val deviceType: DeviceType,
    val isOnline: Boolean,
)

sealed class RouterResult<out T> {
    data class Success<T>(val data: T) : RouterResult<T>()
    data class Error(val messageAr: String) : RouterResult<Nothing>()
}

/**
 * Authenticated local HTTP client for ZTE ZXHN H188A WebUI.
 * Uses the router's standard login challenge token + SHA-256 password hash flow.
 */
class ZteRouterClient {

    private val cookieStore = mutableMapOf<String, MutableList<Cookie>>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                val list = cookieStore.getOrPut(url.host) { mutableListOf() }
                cookies.forEach { newCookie ->
                    list.removeAll { it.name == newCookie.name }
                    list.add(newCookie)
                }
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                return cookieStore[url.host]?.toList().orEmpty()
            }
        })
        .build()

    private fun baseUrl(host: String): String {
        val clean = host.trim().trimEnd('/')
        return if (clean.startsWith("http://") || clean.startsWith("https://")) clean else "http://$clean"
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun testLogin(host: String, username: String, password: String): RouterResult<String> =
        withContext(Dispatchers.IO) {
            if (host.isBlank() || username.isBlank() || password.isBlank()) {
                return@withContext RouterResult.Error("يرجى إدخال عنوان الراوتر واسم المستخدم وكلمة المرور.")
            }
            when (val auth = login(host, username, password)) {
                is RouterResult.Error -> auth
                is RouterResult.Success -> RouterResult.Success("تم الاتصال بنجاح براوتر ZTE ZXHN H188A.")
            }
        }

    suspend fun login(host: String, username: String, password: String): RouterResult<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                cookieStore.clear()
                val base = baseUrl(host)

                // Step 1: Request login challenge token from standard authenticated login endpoint
                val tokenReq = Request.Builder()
                    .url("$base/?_type=loginData&_tag=login_token")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .get()
                    .build()

                val tokenBody = client.newCall(tokenReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext RouterResult.Error("تعذر الوصول لصفحة دخول الراوتر (رمز ${resp.code}).")
                    }
                    resp.body?.string().orEmpty()
                }

                val tokenMatch = Regex("<ajax_response_xml_root>(.*?)</ajax_response_xml_root>")
                    .find(tokenBody)
                val token = tokenMatch?.groupValues?.get(1)?.trim()
                    ?: Regex("\"login_token\"\\s*:\\s*\"([^\"]+)\"").find(tokenBody)?.groupValues?.get(1)
                    ?: ""

                if (token.isBlank()) {
                    return@withContext RouterResult.Error("لم يُرجع الراوتر رمز الجلسة المتوقع. تحقق من عنوان IP أو إصدار السوفتوير.")
                }

                // Step 2: Submit SHA-256 hashed password + challenge token
                val hashedPassword = sha256Hex(password + token)
                val form = FormBody.Builder()
                    .add("action", "login")
                    .add("Username", username)
                    .add("Password", hashedPassword)
                    .add("Frm_Logintoken", token)
                    .build()

                val loginReq = Request.Builder()
                    .url("$base/?_type=loginData&_tag=login_entry")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Referer", "$base/")
                    .post(form)
                    .build()

                val loginBody = client.newCall(loginReq).execute().use { resp ->
                    resp.body?.string().orEmpty()
                }

                if (loginBody.contains("\"login_need_refresh\":true") ||
                    loginBody.contains("loginErrMsg") && loginBody.contains("invalid", ignoreCase = true) ||
                    loginBody.contains("\"login_error\":")
                ) {
                    return@withContext RouterResult.Error("اسم المستخدم أو كلمة مرور الراوتر غير صحيحة.")
                }

                if (loginBody.contains("login_max_err", ignoreCase = true)) {
                    return@withContext RouterResult.Error("تم تجاوز محاولات الدخول. انتظر دقيقة وحاول مرة أخرى.")
                }

                RouterResult.Success(token)
            }.getOrElse { ex ->
                RouterResult.Error("تعذر الاتصال بالراوتر (${host}): تأكد أنك متصل بنفس شبكة الواي فاي. (${ex.localizedMessage ?: "خطأ شبكة"})")
            }
        }

    suspend fun fetchConnectedDevices(
        host: String,
        username: String,
        password: String,
    ): RouterResult<List<LiveRouterHost>> = withContext(Dispatchers.IO) {
        when (val loginRes = login(host, username, password)) {
            is RouterResult.Error -> return@withContext loginRes
            is RouterResult.Success -> Unit
        }

        runCatching {
            val base = baseUrl(host)
            val hostsReq = Request.Builder()
                .url("$base/?_type=menuData&_tag=accessdev_homepage_lua.lua")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", "$base/")
                .get()
                .build()

            val body = client.newCall(hostsReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext RouterResult.Error("فشل جلب قائمة الأجهزة المتصلة من الراوتر (رمز ${resp.code}).")
                }
                resp.body?.string().orEmpty()
            }

            val parsed = parseAccessDevXml(body)
            RouterResult.Success(parsed)
        }.getOrElse { ex ->
            RouterResult.Error("حدث خطأ أثناء قراءة الأجهزة من الراوتر: ${ex.localizedMessage ?: "خطأ غير معروف"}")
        }
    }

    suspend fun setMacBlocked(
        host: String,
        username: String,
        password: String,
        mac: String,
        deviceName: String,
        blocked: Boolean,
    ): RouterResult<Unit> = withContext(Dispatchers.IO) {
        when (val loginRes = login(host, username, password)) {
            is RouterResult.Error -> return@withContext loginRes
            is RouterResult.Success -> Unit
        }

        runCatching {
            val base = baseUrl(host)
            val action = if (blocked) "Apply" else "Delete"
            val form = FormBody.Builder()
                .add("IF_ACTION", action)
                .add("_InstID", if (blocked) "-1" else mac)
                .add("Name", deviceName.take(24))
                .add("MACAddress", mac.uppercase())
                .add("Enable", if (blocked) "1" else "0")
                .add("Mode", "Discard")
                .build()

            val req = Request.Builder()
                .url("$base/?_type=menuData&_tag=wlan_macfilter_lua.lua")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", "$base/")
                .post(form)
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext RouterResult.Error("لم يقبل الراوتر تعديل قاعدة الحظر للجهاز ($mac). رمز ${resp.code}")
                }
            }
            RouterResult.Success(Unit)
        }.getOrElse { ex ->
            RouterResult.Error("تعذر إرسال أمر الحظر للراوتر: ${ex.localizedMessage ?: "خطأ اتصال"}")
        }
    }

    private fun parseAccessDevXml(xml: String): List<LiveRouterHost> {
        val instances = Regex("<Instance>(.*?)</Instance>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
        val hosts = mutableListOf<LiveRouterHost>()

        for (match in instances) {
            val block = match.groupValues[1]
            val mac = extractParam(block, "MACAddress") ?: continue
            if (mac.length < 12) continue
            val name = extractParam(block, "HostName").orEmpty().ifBlank { "جهاز متصل" }
            val ip = extractParam(block, "IPAddress").orEmpty().ifBlank { "—" }
            val iface = extractParam(block, "AliasName").orEmpty()
                .ifBlank { extractParam(block, "InterfaceType").orEmpty() }
            val active = extractParam(block, "Active")
            val band = when {
                iface.contains("5G", ignoreCase = true) || iface.contains("SSID5", ignoreCase = true) -> ConnectionBand.WIFI_5G
                iface.contains("LAN", ignoreCase = true) || iface.contains("ETH", ignoreCase = true) -> ConnectionBand.LAN
                else -> ConnectionBand.WIFI_24G
            }
            hosts.add(
                LiveRouterHost(
                    mac = mac.uppercase(),
                    name = name,
                    ipAddress = ip,
                    band = band,
                    deviceType = guessDeviceType(name),
                    isOnline = active == null || active == "1" || active.equals("true", ignoreCase = true),
                )
            )
        }
        return hosts.distinctBy { it.mac }
    }

    private fun extractParam(block: String, key: String): String? {
        val pattern = Regex("<ParaName>$key</ParaName>\\s*<ParaValue>(.*?)</ParaValue>", RegexOption.DOT_MATCHES_ALL)
        return pattern.find(block)?.groupValues?.get(1)?.trim()
    }

    private fun guessDeviceType(hostName: String): DeviceType {
        val lower = hostName.lowercase()
        return when {
            lower.contains("tv") || lower.contains("lg") || lower.contains("bravia") || lower.contains("tizen") -> DeviceType.SMART_TV
            lower.contains("laptop") || lower.contains("macbook") || lower.contains("pc") || lower.contains("desktop") || lower.contains("dell") || lower.contains("hp") -> DeviceType.LAPTOP
            lower.contains("ipad") || lower.contains("tab") || lower.contains("tablet") -> DeviceType.TABLET
            lower.contains("ps4") || lower.contains("ps5") || lower.contains("playstation") || lower.contains("xbox") || lower.contains("nintendo") -> DeviceType.GAMING
            lower.contains("cam") || lower.contains("bulb") || lower.contains("echo") || lower.contains("esp") || lower.contains("iot") -> DeviceType.IOT
            else -> DeviceType.SMARTPHONE
        }
    }
}
