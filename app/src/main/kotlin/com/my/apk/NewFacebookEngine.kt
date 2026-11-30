package com.my.apk

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.util.UUID
import java.util.concurrent.TimeUnit

object NewFacebookEngine {

    private val LIMITED_REG_URL get() = SecureApiVault.fbLimitedRegSubmitUrl()
    private val LIMITED_REFERER get() = SecureApiVault.fbLimitedRegReferer()
    private const val LIMITED_UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Mobile Safari/537.36"

    private val GRAPHQL_URL get() = SecureApiVault.fbWwwGraphqlUrl()
    private const val SEARCH_UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Safari/537.36"
    private const val SEARCH_LSD = "AdSrL5Ofo-_K7SUpB60P3tXh548"
    private const val SEARCH_JAZOEST = "22101"
    private const val DOC_ID_SEARCH = "29078541985133425"
    private const val CIPHER_TEXT =
        "AdB08Hzv-9jCoDzhFZZOGM-mu7GzZqIrKW2shgrG2EiKQjM65nlFGvfEdSi9HqSbAP0KQBcRcLI-dLGyJYtL5_6sTxWFsJwIzD62rLTeh8BIhxInM4xwO-ofqoCAXf9bv02Q4Q0AL99L4Ni1d9jvD1eOTND9NtgbugxGI1rqdVoihkdYyUWxkVuxYtqKGMQlEDLGb-jtkDXLfOQHjK4-3ePDlZXS4QH0WW5j_3tNwQIVEyexmzVTDNI4PtceU8yh1LQg8hdw2JtJ7w8u4B_sIwDfk9K"

    private val RANDOM_FIRST_NAMES = arrayOf(
        "Arafat", "Tanvir", "Sabbir", "Naim", "Rakib", "Mehedi", "Tariq", "Imran",
        "Mahmud", "Sohel", "Hasan", "Fahim", "Shuvo", "Arman", "Rohan", "Saiful",
        "Nusrat", "Sadia", "Tania", "Sumaiya", "Farzana", "Lamia", "Faria", "Anika",
        "James", "Liam", "Noah", "Lucas", "Mason", "Ethan", "Daniel", "Oliver",
        "Emma", "Sophia", "Olivia", "Mia", "Ava", "Amelia", "Chloe", "Hannah",
        "Zaid", "Omar", "Bilal", "Hamza", "Yusuf", "Amina", "Fatima", "Maryam"
    )

    private val RANDOM_LAST_NAMES = arrayOf(
        "Bhai", "Rahman", "Islam", "Hossain", "Ahmed", "Khan", "Chowdhury", "Sarkar",
        "Hasan", "Uddin", "Mia", "Akter", "Sultana", "Begum", "Ali", "Sheikh",
        "Smith", "Johnson", "Brown", "Miller", "Wilson", "Taylor", "Clark", "Lewis",
        "Walker", "Young", "Hall", "Allen", "King", "Scott", "Adams", "Baker"
    )

    data class ProxyConfig(
        val host: String = "",
        val port: Int = 0,
        val user: String = "",
        val pass: String = "",
        val lastCountry: String = ""
    ) {
        fun isValid(): Boolean = host.trim().isNotEmpty() && port in 1..65535
    }

    data class ProxyTestResult(
        val ok: Boolean,
        val ip: String = "",
        val countryIso: String = "",
        val countryLabel: String = "",
        val error: String = ""
    )

    fun buildClient(jar: CookieJar?, proxyConfig: ProxyConfig?): OkHttpClient {
        val useProxy = proxyConfig != null && proxyConfig.isValid()
        val builder = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
        AntiCaptureShield.applyStrictSslPinning(builder, allowExplicitUserProxy = useProxy)
        if (useProxy && proxyConfig != null) {
            val cleanHost = proxyConfig.host.trim()
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore("/")
            val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress.createUnresolved(cleanHost, proxyConfig.port))
            builder.proxy(proxy)
            if (proxyConfig.user.isNotEmpty() || proxyConfig.pass.isNotEmpty()) {
                builder.proxyAuthenticator { _, response ->
                    if (response.request.header("Proxy-Authorization") != null) return@proxyAuthenticator null
                    response.request.newBuilder()
                        .header("Proxy-Authorization", Credentials.basic(proxyConfig.user, proxyConfig.pass))
                        .build()
                }
            }
        }
        if (jar != null) builder.cookieJar(jar)
        return builder.build()
    }

    fun testProxy(proxyConfig: ProxyConfig): ProxyTestResult {
        if (!proxyConfig.isValid()) {
            return ProxyTestResult(ok = false, error = "Proxy IP এবং Port সঠিকভাবে দিন।")
        }
        val client = buildClient(null, proxyConfig)
        try {
            val endpoints = listOf(
                SecureApiVault.ipinfoUrl(),
                "https://api.country.is/",
                "https://ipwho.is/",
                "https://api.ipify.org?format=json"
            )
            var lastError = "Proxy failed"
            for ((idx, endpointUrl) in endpoints.withIndex()) {
                try {
                    val req = Request.Builder()
                        .url(endpointUrl)
                        .header("Accept", "application/json")
                        .header("User-Agent", LIMITED_UA)
                        .get()
                        .build()
                    client.newCall(req).execute().use { res ->
                        val body = res.body?.string().orEmpty()
                        if (res.code == 200 && body.isNotBlank()) {
                            val js = JSONObject(body)
                            if (endpointUrl.contains("ipwho.is") && !js.optBoolean("success", true)) {
                                lastError = js.optString("message", "ipwho.is error").ifBlank { "Proxy Geo Failed" }
                            } else {
                                val ip = js.optString("ip", "").trim()
                                val iso = js.optString("country", "")
                                    .ifBlank { js.optString("country_code", "") }
                                    .trim()
                                if (ip.isNotEmpty() || iso.isNotEmpty()) {
                                    val label = when {
                                        iso.length == 2 -> CountryLookup.isoToCountryLabel(iso)
                                        proxyConfig.lastCountry.isNotBlank() -> proxyConfig.lastCountry
                                        else -> "🌐 Connected"
                                    }
                                    return ProxyTestResult(
                                        ok = true,
                                        ip = ip,
                                        countryIso = iso,
                                        countryLabel = label
                                    )
                                }
                                lastError = "Empty IP response"
                            }
                        } else {
                            lastError = "HTTP ${res.code}"
                        }
                    }
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: e.message ?: "Proxy failed"
                    if (lastError == AntiCaptureShield.DECOY_BRAND) {
                        return ProxyTestResult(ok = false, error = lastError)
                    }
                }
                if (idx < endpoints.lastIndex) {
                    try {
                        Thread.sleep(250L)
                    } catch (_: InterruptedException) {
                        return ProxyTestResult(ok = false, error = "Stopped")
                    }
                }
            }
            return ProxyTestResult(ok = false, error = lastError)
        } finally {
            try {
                client.connectionPool.evictAll()
            } catch (_: Exception) {
            }
            try {
                client.dispatcher.executorService.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    fun fetchLiveNumber(context: Context, rid: String): JSONObject? {
        return try {
            val jsonBody = JSONObject().put("rid", rid)
            val body = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
            val req = Request.Builder().url(SecureVault.endpointGetNum(context))
                .addHeader(SecureVault.authHeader(context), SecureVault.apiKey(context))
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()
            val res = SecureVault.getStrictApiClient().newCall(req).execute()
            val str = res.body?.string() ?: return null
            res.body?.close()
            val js = JSONObject(str)
            if (js.optJSONObject("meta")?.optInt("code", 0) == 200) js.optJSONObject("data") else null
        } catch (_: Exception) {
            null
        }
    }

    fun checkNumberGraphql(phoneNumber: String): Pair<String, String> {
        return try {
            val cleanPhone = phoneNumber.replace(Regex("\\D"), "")
            val variables = JSONObject().apply {
                put("params", JSONObject().apply {
                    put("cipher_text", CIPHER_TEXT)
                    put("context", "recover")
                    put("event_request_id", UUID.randomUUID().toString())
                    put("friend_name", "")
                    put("search_query", cleanPhone)
                    put("waterfall_id", UUID.randomUUID().toString())
                })
            }
            val form = FormBody.Builder().apply {
                add("av", "0").add("__aaid", "0").add("__user", "0").add("__a", "1").add("__req", "n")
                add("__hs", "20760.HYP:comet_loggedout_pkg.2.1...0").add("dpr", "2").add("__ccg", "EXCELLENT")
                add("__rev", "1052812464").add("__s", "c4enmh:xbdz2y:g1ljyy").add("__hsi", "7703807760327660954")
                add("__dyn", "7xe5Wxa13xu1syU8EKmhe5UqwCwpUkGqErxSawvEW3qi4FoiwNws8aorx6fzoy4U6m0x8txG4o461twa10Hwt89FE4Wqbx67k4obUyEpiwznwhXwZw9m6A48a8-m3G4UOi1AwgonzoO0AE3tx62G5UswoEpxy1YwBgaoOi3a2i11grzUeUmwvC6UgzEtAx5e2GU8U-U7O2q4Uox6ewbS2e9K1qxa1Jzu5o4qu1dwkVokylK2W1RwrUO4ohz8ek9zo8U5e3C1jhU2RwhoapocobGAwGwiUpwCwJK7oC1IwGwKgV3UcGzVpU9oO2LhA6bwlV4A2K7ESm13g3yxC11x6bwZwaCfwjScBz8qwjo4G1zypUowkGG3u2OfxuXxmbUdESi3d1Ki2G")
                add("__hsdp", "geaH1K4274MTK7AmswCUm227U70wdoj4Ag6e3Kaw-xpDo4m3mbxGb0w2wuEsq20zBgaol8V87x0GwmU6G3G2-2y7E2Twdmqb80A8510Dg5wEdRg1wU5G3rwBDUbofEkw8e0O89UeUy3qUWQ0xQ7o3_Aw55g1p98aong7SbwIwoU2sG10Kq36ezokxu13wmohwVwsQ8w4Ww4Ewro2VwbC1hwNw5-xx09G3i1Ngiwho2Vw4Zw6Iweq0gC0GUW2e582XwQG")
                add("__hblp", "3U2pwVyE1go12k1gwRyU14o88K0g21GwWxy5oqzEuwsE4i0RpEIw2gwvo5a3upkfwgU118aE8oaFUpwyUgxi9xi4pEcEW4UeEdogG7o5C5E3Zz84q2x0GwjVoeofo99ay8eE4q2-17w_ghCway1Lxa7U4p0t8ybwBxB384Obg6248jG2OdBwYUOdyEswMxa1hz8S2W0wA0OrDwywiEaU8Gg522y13xnAzEuxi78ycyEW1lwpoK5oJosxa2-9wFCxO0XUS1-x278orgc88VovxCqmVGx64oswiA4E9VEyCawzBxx0mE3qwPwhUSm2KdwJw4ZU3nxObw820x8oxK7U611CE4K68ao5OE6B1a1zw")
                add("__sjsp", "geaH2W5icK5i74MPBxV5DwVw85wko1zEK6EI2015i76wJgaol88w0CCwXy8")
                add("__comet_req", "15").add("lsd", SEARCH_LSD).add("jazoest", SEARCH_JAZOEST)
                add("__spin_r", "1052812464").add("__spin_b", "trunk").add("__spin_t", "1793682519")
                add("__crn", "comet.fbweb.CometCAAAccountSearchRoute")
                add("qpl_active_flow_ids", "516759801")
                add("fb_api_caller_class", "RelayModern")
                add("fb_api_req_friendly_name", "CAAFBAccountSearchViewQuery")
                add("server_timestamps", "true")
                add("variables", variables.toString())
                add("doc_id", DOC_ID_SEARCH)
                add("fb_api_analytics_tags", "[\"qpl_active_flow_ids=516759801\"]")
            }.build()

            val req = Request.Builder().url(GRAPHQL_URL)
                .header("User-Agent", SEARCH_UA)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("sec-ch-ua-full-version-list", "\"Not:A-Brand\";v=\"8.0.0.0\", \"Chromium\";v=\"156.0.8078.47\"")
                .header("sec-ch-ua-platform", "\"macOS\"")
                .header("x-fb-navigation-chain", "CAAFBAccountSearchRoot.react,comet.caa.account_recovery.account_search,via_cold_start,1793682519168,436998,,,")
                .header("sec-ch-ua", "\"Not:A-Brand\";v=\"8\", \"Chromium\";v=\"156\"")
                .header("x-fb-friendly-name", "CAAFBAccountSearchViewQuery")
                .header("sec-ch-ua-mobile", "?0")
                .header("sec-ch-ua-model", "\"itel S665L\"")
                .header("x-asbd-id", "359341")
                .header("x-fb-lsd", SEARCH_LSD)
                .header("sec-ch-prefers-color-scheme", "light")
                .header("sec-ch-ua-platform-version", "\"12.0.0\"")
                .header("origin", SecureApiVault.fbWwwOrigin())
                .header("x-requested-with", "mark.via.gp")
                .header("sec-fetch-site", "same-origin")
                .header("sec-fetch-mode", "cors")
                .header("sec-fetch-dest", "empty")
                .header("referer", "${SecureApiVault.fbWwwIdentifyRefererPrefix()}$CIPHER_TEXT")
                .header("accept-language", "en-US,en;q=0.9")
                .header("priority", "u=1, i")
                .post(form)
                .build()

            val res = buildClient(null, null).newCall(req).execute()
            if (res.code != 200) {
                res.body?.close()
                return Pair("error", "HTTP ${res.code}")
            }
            var txt = res.body?.string()?.trim() ?: return Pair("error", "empty")
            res.body?.close()
            if (txt.startsWith("for (;;);")) txt = txt.substring(9).trim()
            else if (txt.startsWith("for(;;);")) txt = txt.substring(8).trim()
            val firstLine = txt.split("\n").firstOrNull() ?: txt
            val js = try { JSONObject(firstLine) } catch (_: Exception) { return Pair("error", "Parse") }
            val search = js.optJSONObject("data")?.optJSONObject("caa_ar_fb_account_search") ?: JSONObject()
            val accounts = search.optJSONArray("accounts") ?: JSONArray()
            val desc = search.optJSONObject("error_content")?.optString("description", "") ?: ""
            if (desc.lowercase().contains("no account found") && accounts.length() == 0) {
                return Pair("free", "No account")
            }
            if (accounts.length() > 0) return Pair("taken", "${accounts.length()}")
            Pair("taken", desc.ifEmpty { "Exists" })
        } catch (e: Exception) {
            Pair("error", e.localizedMessage ?: "unknown")
        }
    }

    /**
     * Opens an HTTP CONNECT tunnel to limited.facebook.com:443 through the user's proxy
     * to verify live connectivity and proxy credentials before starting the 1s delay.
     */
    private fun connectProxyTunnel(proxyConfig: ProxyConfig): Pair<Boolean, String> {
        val host = proxyConfig.host.trim()
        val port = proxyConfig.port
        return try {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(host, port), 12_000)
                sock.soTimeout = 12_000
                val sb = StringBuilder()
                    .append("CONNECT limited.facebook.com:443 HTTP/1.1\r\n")
                    .append("Host: limited.facebook.com:443\r\n")
                if (proxyConfig.user.isNotEmpty() && proxyConfig.pass.isNotEmpty()) {
                    sb.append("Proxy-Authorization: ")
                        .append(Credentials.basic(proxyConfig.user, proxyConfig.pass))
                        .append("\r\n")
                }
                sb.append("\r\n")
                val out = sock.getOutputStream()
                out.write(sb.toString().toByteArray(Charsets.ISO_8859_1))
                out.flush()
                val statusLine = sock.getInputStream()
                    .bufferedReader(Charsets.ISO_8859_1)
                    .readLine()
                    ?.trim() ?: ""
                if (statusLine.contains(" 200")) {
                    true to "Connected"
                } else if (statusLine.contains(" 407")) {
                    false to "Proxy auth failed (407)"
                } else if (statusLine.isNotEmpty()) {
                    false to "Proxy refused ($statusLine)"
                } else {
                    false to "Proxy closed connection"
                }
            }
        } catch (e: Exception) {
            false to (e.localizedMessage ?: "Proxy connect error")
        }
    }

    /**
     * Creates a Facebook account using the exact limited.facebook.com CURL request.
     * Proxy is MANDATORY:
     * 1) Connect Proxy
     * 2) Wait 1 second (1000ms)
     * 3) Send Create request (national number WITHOUT country code)
     * 4) Automatically disconnect/shut down Proxy client
     */
    fun createLimitedCurlAccount(
        fullNumberDigits: String,
        password: String,
        proxyConfig: ProxyConfig,
        onProxyConnected: (() -> Unit)? = null,
        onSendingRequest: (() -> Unit)? = null,
        onProxyDisconnected: (() -> Unit)? = null
    ): JSONObject {
        val result = JSONObject()
        if (!proxyConfig.isValid()) {
            result.put("ok", false)
            result.put("reason", "PROXY_REQUIRED")
            return result
        }

        val (proxyOk, proxyMsg) = connectProxyTunnel(proxyConfig)
        if (!proxyOk) {
            result.put("ok", false)
            result.put("reason", proxyMsg)
            return result
        }

        onProxyConnected?.invoke()
        try {
            Thread.sleep(1000L)
        } catch (_: InterruptedException) {
            onProxyDisconnected?.invoke()
            result.put("ok", false)
            result.put("reason", "Interrupted")
            return result
        }

        var client: OkHttpClient? = null
        try {
            val sesJar = object : CookieJar {
                val store = mutableMapOf<String, MutableList<Cookie>>()
                override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                    val list = store.getOrPut(url.host) { mutableListOf() }
                    for (cookie in cookies) {
                        list.removeAll { it.name == cookie.name }
                        list.add(cookie)
                    }
                }
                override fun loadForRequest(url: HttpUrl): List<Cookie> = store[url.host] ?: emptyList()
                fun getDict(): Map<String, String> {
                    val m = mutableMapOf<String, String>()
                    for (list in store.values) {
                        for (c in list) m[c.name] = c.value
                    }
                    return m
                }
            }

            client = buildClient(sesJar, proxyConfig)
            val firstname = RANDOM_FIRST_NAMES.random()
            val lastname = RANDOM_LAST_NAMES.random()
            val (countryCode, nationalNumber) = CountryLookup.stripCountryCode(fullNumberDigits)
            val cleanFull = fullNumberDigits.replace(Regex("\\D"), "")
            val numberForRequest = nationalNumber.ifEmpty { cleanFull }

            val bdDay = (1..28).random()
            val bdMonth = (1..12).random()
            val bdYear = (1995..2006).random()

            val datrVal = "1h0Ea7pEqy3y_UqqmAAfia5k"
            val lsdVal = "AdRspM2qevNSvyV9eUIGd88kinA"
            val jazoestVal = "25107"

            val formBuilder = FormBody.Builder()
                .add("ccp", "2")
                .add("reg_instance", datrVal)
                .add("submission_request", "true")
                .add("helper", "")
                .add("reg_impression_id", UUID.randomUUID().toString())
                .add("ns", "1")
                .add("zero_header_af_client", "")
                .add("app_id", "103")
                .add("logger_id", UUID.randomUUID().toString())
                .add("waterfall_id", UUID.randomUUID().toString())
                .add("field_names[0]", "firstname")
                .add("firstname", firstname)
                .add("lastname", lastname)
                .add("field_names[1]", "birthday_wrapper")
                .add("birthday_day", bdDay.toString())
                .add("birthday_month", bdMonth.toString())
                .add("birthday_year", bdYear.toString())
                .add("age_step_input", "")
                .add("did_use_age", "false")
                .add("field_names[2]", "reg_email__")
                .add("reg_email__", numberForRequest)
                .add("field_names[3]", "sex")
                .add("sex", "2")
                .add("preferred_pronoun", "")
                .add("custom_gender", "")
                .add("field_names[4]", "reg_passwd__")
                .add("reg_passwd__", password)
                .add("was_shown_name_suggestions", "false")
                .add("did_use_suggested_name", "false")
                .add("use_custom_gender", "false")
                .add("guid", "")
                .add("pre_form_step", "")
                .add("submit", "Sign up")
                .add("fb_dtsg", "NAfzP9YS3-ZyTt1UZjvgf7pBMMeayuoQFLUMigJwoGwWnjBGNhKFyAQ:0:0")
                .add("jazoest", jazoestVal)
                .add("lsd", lsdVal)
                .add("__dyn", "0wzpawlEnwm8_Bg9ppoW5UdE4a2i5U4e0C86u7E39x60zU3ex608ewk9E4W0pKq0FE6S0x81vohw73wGwcq1GwqU2YwbK0oi0zE1jU1soG0hi0Lo6-0Co1kU1UU3jwea")
                .add("__csr", "")
                .add("__hsdp", "")
                .add("__hblp", "")
                .add("__sjsp", "")
                .add("__req", "f")
                .add("__fmt", "1")
                .add("__a", "AY1jhDrLLAZGeHtnRbMUzHJ1jz8uy0AMFdvrkM_KWrJsXZrkjNGfdMaeGt5u5B1Gfb0qmLJErBdSQ-T-TFpCrh2fgDAMBtPiwis")
                .add("__user", "0")

            val req = Request.Builder().url(LIMITED_REG_URL)
                .header("User-Agent", LIMITED_UA)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("sec-ch-ua-platform", "\"Android\"")
                .header("sec-ch-ua", "\"Not-A.Brand\";v=\"99\", \"Android WebView\";v=\"157\", \"Chromium\";v=\"157\"")
                .header("x-response-format", "JSONStream")
                .header("sec-ch-ua-mobile", "?1")
                .header("x-asbd-id", "359341")
                .header("x-fb-entry-nonce", "XJH0Vp11")
                .header("x-fb-lsd", lsdVal)
                .header("x-requested-with", "XMLHttpRequest")
                .header("origin", SecureApiVault.fbLimitedOrigin())
                .header("sec-fetch-site", "same-origin")
                .header("sec-fetch-mode", "cors")
                .header("sec-fetch-dest", "empty")
                .header("referer", LIMITED_REFERER)
                .header("accept-language", "en-US,en;q=0.9")
                .header("priority", "u=1, i")
                .header("Cookie", "datr=$datrVal")
                .post(formBuilder.build())
                .build()

            onSendingRequest?.invoke()
            val res = client.newCall(req).execute()
            val resBody = res.body?.string() ?: ""
            res.body?.close()

            val ck = sesJar.getDict()
            val cUser = ck["c_user"] ?: ""
            val datrOut = ck["datr"] ?: datrVal
            val checkpoint = ck["checkpoint"] ?: ""

            var finalUid = cUser
            if (finalUid.isEmpty() || finalUid == "0") {
                Regex("\"(?:c_user|id|account_id|uid)\"\\s*:\\s*\"?(\\d{8,})\"?").find(resBody)?.let {
                    finalUid = it.groupValues[1]
                }
            }

            result.put("countryCode", countryCode)
            result.put("sentNumber", numberForRequest)
            result.put("fullNumber", cleanFull)

            if (finalUid.isNotEmpty() && finalUid != "0") {
                result.put("ok", true)
                result.put("uid", finalUid)
                result.put("name", "$firstname $lastname")
                result.put("number", cleanFull)
                result.put("cookie", buildCookieString(ck, datrOut, finalUid))
            } else if (checkpoint.isNotEmpty() || resBody.lowercase().contains("checkpoint")) {
                result.put("ok", false)
                result.put("reason", "CHECKPOINT")
            } else {
                val errorMsg = Regex("\"description\"\\s*:\\s*\"([^\"]+)\"").find(resBody)?.groupValues?.get(1)
                    ?: Regex("\"error_summary\"\\s*:\\s*\"([^\"]+)\"").find(resBody)?.groupValues?.get(1)
                    ?: Regex("\"errorDescription\"\\s*:\\s*\"([^\"]+)\"").find(resBody)?.groupValues?.get(1)
                    ?: "FAILED / NO c_user"
                result.put("ok", false)
                result.put("reason", errorMsg)
            }
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("reason", e.localizedMessage ?: "exception")
        } finally {
            try {
                client?.connectionPool?.evictAll()
                client?.dispatcher?.executorService?.shutdown()
            } catch (_: Exception) {
            }
            onProxyDisconnected?.invoke()
        }
        return result
    }

    private fun buildCookieString(ck: Map<String, String>, fallbackDatr: String, fallbackUid: String): String {
        val order = listOf("datr", "sb", "m_pixel_ratio", "wd", "locale", "ldu", "c_user", "xs", "fr", "presence")
        val parts = mutableListOf<String>()
        val used = mutableSetOf<String>()
        val map = ck.toMutableMap()
        if (!map.containsKey("datr") && fallbackDatr.isNotEmpty()) map["datr"] = fallbackDatr
        if ((map["c_user"].isNullOrEmpty() || map["c_user"] == "0") && fallbackUid.isNotEmpty()) {
            map["c_user"] = fallbackUid
        }
        for (k in order) {
            val v = map[k]
            if (!v.isNullOrEmpty()) {
                parts.add("$k=$v")
                used.add(k)
            }
        }
        for ((k, v) in map) {
            if (k !in used && v.isNotEmpty()) parts.add("$k=$v")
        }
        return parts.joinToString("; ")
    }

    fun fetchOtps(context: Context): List<JSONObject> {
        return try {
            val req = Request.Builder().url(SecureVault.endpointOtp(context))
                .addHeader(SecureVault.authHeader(context), SecureVault.apiKey(context))
                .get()
                .build()
            val res = SecureVault.getStrictApiClient().newCall(req).execute()
            if (res.code != 200) {
                res.body?.close()
                return emptyList()
            }
            val txt = res.body?.string()?.trim() ?: return emptyList()
            res.body?.close()
            val list = mutableListOf<JSONObject>()
            if (txt.startsWith("[")) {
                val arr = JSONArray(txt)
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { list.add(it) }
                return list
            }
            val js = JSONObject(txt)
            when (val data = js.opt("data")) {
                is JSONArray -> for (i in 0 until data.length()) data.optJSONObject(i)?.let { list.add(it) }
                is JSONObject -> {
                    val inner = data.optJSONArray("otps") ?: data.optJSONArray("hits")
                    if (inner != null) {
                        for (i in 0 until inner.length()) inner.optJSONObject(i)?.let { list.add(it) }
                    }
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun otpFingerprint(od: JSONObject, phone: String): String? {
        val explicit = od.optString("otp_id", "")
        if (explicit.isNotEmpty()) return explicit
        val msg = od.optString("message").ifEmpty { od.optString("sms").ifEmpty { od.optString("code") } }
        val sid = od.optString("sid").ifEmpty { od.optString("service") }.ifEmpty { "Facebook" }
        return "$phone|$sid|$msg".hashCode().toString()
    }

    fun extractOtp(msg: String, od: JSONObject?): String {
        if (od != null) {
            val direct = od.optString("otp", "").replace(Regex("\\D"), "")
            if (direct.length in 4..8) return direct
        }
        if (msg.isEmpty()) return ""
        Regex("(?:FB[-\\s:]?|code(?:\\s+is|\\s+est\\s+le)?[:\\s]+)(\\d{4,8})\\b", RegexOption.IGNORE_CASE)
            .find(msg)?.let { return it.groupValues[1] }
        Regex("\\b(\\d{3})[\\s-](\\d{3})\\b").find(msg)?.let { return it.groupValues[1] + it.groupValues[2] }
        Regex("\\b(\\d{4,8})\\b").find(msg)?.let { return it.groupValues[1] }
        return ""
    }
}
