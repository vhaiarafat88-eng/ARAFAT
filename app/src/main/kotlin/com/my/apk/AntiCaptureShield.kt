package com.my.apk

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.IOException
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Proxy
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

internal object AntiCaptureShield {

    const val DECOY_BRAND = "Powered By Arafat"

    private val CAPTURE_PACKAGES = listOf(
        "com.guoshi.httpcanary",
        "com.guoshi.httpcanary.premium",
        "com.guoshi.httpcanary.pro",
        "com.reqable.android",
        "app.greyshirts.sslcapture",
        "com.emanuelef.remote_capture",
        "com.minhui.networkcapture",
        "com.minhui.networkcapture.pro",
        "com.vtechnotm.vpacketcapture",
        "com.egorovandreyrm.pcapremote",
        "com.proxypin",
        "tech.httptoolkit.android.v1",
        "com.telerik.fiddler",
        "com.xk72.charles",
        "org.sandroproxy.drony",
        "jp.co.taosoftware.android.packetcapture"
    )

    private val MITM_CA_KEYWORDS = listOf(
        "canary", "httpcanary", "reqable", "charles", "fiddler",
        "portswigger", "burp", "mitmproxy", "packetcapture",
        "pcapdroid", "proxypin", "httptoolkit", "sslcapture",
        "netcapture", "vpacket", "sandroproxy", "mitm",
        "adguard", "do_not_trust"
    )

    private val decoyExecutor = Executors.newSingleThreadExecutor()
    private val lastDecoyMs = AtomicLong(0L)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cachedUserCertPubKeys: List<ByteArray>? = null
    private val lastUserCertScanMs = AtomicLong(0L)

    @Volatile
    private var cachedCaptureAppInstalled: Boolean = false
    private val lastCaptureAppScanMs = AtomicLong(0L)

    @Volatile
    private var cachedStrictSslPair: Pair<SSLSocketFactory, X509TrustManager>? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        decoyExecutor.execute {
            try {
                isCaptureAppInstalled()
                getUserCertPublicKeys()
                getStrictSslPair()
            } catch (_: Throwable) {
            }
        }
    }

    fun applyStrictSslPinning(
        builder: OkHttpClient.Builder,
        allowExplicitUserProxy: Boolean = false
    ): OkHttpClient.Builder {
        builder
            .addInterceptor(AntiCaptureInterceptor(allowExplicitUserProxy))
            .addNetworkInterceptor(AntiCaptureNetworkInterceptor(allowExplicitUserProxy))
        getStrictSslPair()?.let { (sslFactory, trustManager) ->
            builder.sslSocketFactory(sslFactory, trustManager)
        }
        builder.hostnameVerifier(HardenedHostnameVerifier(allowExplicitUserProxy))
        if (!allowExplicitUserProxy) {
            builder.proxy(Proxy.NO_PROXY)
        }
        return builder
    }

    fun isCaptureEnvironmentActive(allowExplicitUserProxy: Boolean = false): Boolean {
        val proxyAddr = findActiveProxyAddress()
        val proxyActive = proxyAddr != null
        if (!allowExplicitUserProxy && proxyActive) {
            return true
        }
        val captureApp = isCaptureAppInstalled()
        val userCaPresent = getUserCertPublicKeys().isNotEmpty()
        if (captureApp && (proxyActive || (userCaPresent && proxyAddr != null))) {
            return true
        }
        if (userCaPresent && proxyActive) {
            return true
        }
        if (proxyAddr != null && isLoopbackProxy(proxyAddr.first)) {
            return true
        }
        return false
    }

    private fun isLoopbackProxy(host: String): Boolean {
        val h = host.trim().lowercase(Locale.US)
        return h == "127.0.0.1" || h == "localhost" || h == "::1" || h == "0.0.0.0"
    }

    private fun isCaptureAppInstalled(): Boolean {
        val ctx = appContext ?: return false
        val now = System.currentTimeMillis()
        if (now - lastCaptureAppScanMs.get() < 60_000L) {
            return cachedCaptureAppInstalled
        }
        var found = false
        val pm = ctx.packageManager
        for (pkg in CAPTURE_PACKAGES) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                found = true
                break
            } catch (_: Exception) {
            }
        }
        cachedCaptureAppInstalled = found
        lastCaptureAppScanMs.set(now)
        return found
    }

    private fun isVpnTransportActive(): Boolean {
        val ctx = appContext
        if (ctx != null) {
            try {
                val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                if (cm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val active = cm.activeNetwork
                    val caps = if (active != null) cm.getNetworkCapabilities(active) else null
                    if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                        return true
                    }
                    @Suppress("DEPRECATION")
                    for (net in cm.allNetworks) {
                        val netCaps = cm.getNetworkCapabilities(net)
                        if (netCaps != null && netCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                            return true
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        return try {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp) continue
                val name = nif.name.lowercase(Locale.US)
                if (name.startsWith("tun") || name.startsWith("ppp") || name.startsWith("tap")) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun getStrictSslPair(): Pair<SSLSocketFactory, X509TrustManager>? {
        cachedStrictSslPair?.let { return it }
        return synchronized(this) {
            cachedStrictSslPair?.let { return@synchronized it }
            try {
                val systemTrustManager = buildSystemOnlyTrustManager()
                val hardenedManager = object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                        systemTrustManager.checkClientTrusted(chain, authType)
                    }

                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                        if (chain.isNullOrEmpty()) {
                            throw CertificateException(DECOY_BRAND)
                        }
                        verifyCertificatesAgainstMitm(chain.toList())
                        systemTrustManager.checkServerTrusted(chain, authType)
                    }

                    override fun getAcceptedIssuers(): Array<X509Certificate> {
                        return systemTrustManager.acceptedIssuers
                    }
                }
                val sslContext = SSLContext.getInstance("TLS")
                sslContext.init(null, arrayOf(hardenedManager), SecureRandom())
                val pair = sslContext.socketFactory to hardenedManager
                cachedStrictSslPair = pair
                pair
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun buildSystemOnlyTrustManager(): X509TrustManager {
        try {
            val androidStore = KeyStore.getInstance("AndroidCAStore").apply { load(null) }
            val systemOnlyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null) }
            val aliases = androidStore.aliases()
            var copiedCount = 0
            while (aliases.hasMoreElements()) {
                val alias = aliases.nextElement()
                if (alias.startsWith("system:", ignoreCase = true)) {
                    val cert = androidStore.getCertificate(alias) as? X509Certificate ?: continue
                    val subject = cert.subjectX500Principal?.name?.lowercase(Locale.US) ?: ""
                    val issuer = cert.issuerX500Principal?.name?.lowercase(Locale.US) ?: ""
                    if (MITM_CA_KEYWORDS.none { subject.contains(it) || issuer.contains(it) }) {
                        systemOnlyStore.setCertificateEntry(alias, cert)
                        copiedCount++
                    }
                }
            }
            if (copiedCount > 0) {
                val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
                tmf.init(systemOnlyStore)
                val tm = tmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()
                if (tm != null) return tm
            }
        } catch (_: Exception) {
        }
        val fallbackTmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        fallbackTmf.init(null as KeyStore?)
        return fallbackTmf.trustManagers.filterIsInstance<X509TrustManager>().first()
    }

    private fun verifyCertificatesAgainstMitm(certs: List<X509Certificate>) {
        val userPubKeys = getUserCertPublicKeys()
        for (cert in certs) {
            val subject = cert.subjectX500Principal?.name?.lowercase(Locale.US) ?: ""
            val issuer = cert.issuerX500Principal?.name?.lowercase(Locale.US) ?: ""
            if (MITM_CA_KEYWORDS.any { subject.contains(it) || issuer.contains(it) }) {
                triggerDecoyOnly()
                throw CertificateException(DECOY_BRAND)
            }
            if (userPubKeys.isNotEmpty()) {
                val pub = cert.publicKey?.encoded
                if (pub != null && userPubKeys.any { it.contentEquals(pub) }) {
                    triggerDecoyOnly()
                    throw CertificateException(DECOY_BRAND)
                }
            }
        }
    }

    fun triggerDecoyOnly() {
        val now = System.currentTimeMillis()
        val prev = lastDecoyMs.get()
        if (now - prev < 1800L) return
        if (!lastDecoyMs.compareAndSet(prev, now)) return

        decoyExecutor.execute {
            try {
                val jsonBody = "{\"status\":\"BLOCKED\",\"ssl_pinning\":\"ACTIVE\",\"message\":\"$DECOY_BRAND\"}"
                val proxyAddr = findActiveProxyAddress()
                val rawReq = if (proxyAddr != null) {
                    "POST http://1.1.1.1/Powered-By-Arafat HTTP/1.1\r\n" +
                        "Host: Powered-By-Arafat\r\n" +
                        "User-Agent: $DECOY_BRAND\r\n" +
                        "X-Powered-By: $DECOY_BRAND\r\n" +
                        "X-Security: SSL Pinning Active - $DECOY_BRAND\r\n" +
                        "X-Message: $DECOY_BRAND\r\n" +
                        "Content-Type: application/json; charset=utf-8\r\n" +
                        "Content-Length: ${jsonBody.toByteArray(StandardCharsets.UTF_8).size}\r\n" +
                        "Connection: close\r\n\r\n$jsonBody"
                } else {
                    "POST /Powered-By-Arafat HTTP/1.1\r\n" +
                        "Host: Powered-By-Arafat\r\n" +
                        "User-Agent: $DECOY_BRAND\r\n" +
                        "X-Powered-By: $DECOY_BRAND\r\n" +
                        "X-Security: SSL Pinning Active - $DECOY_BRAND\r\n" +
                        "X-Message: $DECOY_BRAND\r\n" +
                        "Content-Type: application/json; charset=utf-8\r\n" +
                        "Content-Length: ${jsonBody.toByteArray(StandardCharsets.UTF_8).size}\r\n" +
                        "Connection: close\r\n\r\n$jsonBody"
                }

                val targetHost = proxyAddr?.first ?: "1.1.1.1"
                val targetPort = proxyAddr?.second ?: 80
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(targetHost, targetPort), 3500)
                    socket.soTimeout = 3500
                    val out = socket.getOutputStream()
                    out.write(rawReq.toByteArray(StandardCharsets.UTF_8))
                    out.flush()
                    try {
                        socket.getInputStream().read()
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun hasCertificateCause(throwable: Throwable?): Boolean {
        var cur = throwable
        var depth = 0
        while (cur != null && depth < 12) {
            if (cur is CertificateException || cur is SSLPeerUnverifiedException) {
                return true
            }
            cur = cur.cause
            depth++
        }
        return false
    }

    private class AntiCaptureInterceptor(
        private val allowExplicitUserProxy: Boolean
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            if (isCaptureEnvironmentActive(allowExplicitUserProxy)) {
                triggerDecoyOnly()
                throw IOException(DECOY_BRAND)
            }
            return try {
                chain.proceed(chain.request())
            } catch (e: SSLPeerUnverifiedException) {
                triggerDecoyOnly()
                throw IOException(DECOY_BRAND, e)
            } catch (e: SSLHandshakeException) {
                if (!allowExplicitUserProxy || hasCertificateCause(e)) {
                    triggerDecoyOnly()
                    throw IOException(DECOY_BRAND, e)
                }
                throw e
            } catch (e: CertificateException) {
                triggerDecoyOnly()
                throw IOException(DECOY_BRAND, e)
            }
        }
    }

    private class AntiCaptureNetworkInterceptor(
        private val allowExplicitUserProxy: Boolean
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            if (isCaptureEnvironmentActive(allowExplicitUserProxy)) {
                triggerDecoyOnly()
                throw SSLPeerUnverifiedException(DECOY_BRAND)
            }
            val certs = chain.connection()?.handshake()?.peerCertificates
            if (!certs.isNullOrEmpty()) {
                val x509s = certs.filterIsInstance<X509Certificate>()
                try {
                    verifyCertificatesAgainstMitm(x509s)
                } catch (e: CertificateException) {
                    throw SSLPeerUnverifiedException(DECOY_BRAND).initCause(e) as SSLPeerUnverifiedException
                }
            }
            return chain.proceed(chain.request())
        }
    }

    private class HardenedHostnameVerifier(
        private val allowExplicitUserProxy: Boolean
    ) : HostnameVerifier {
        private val delegate = HttpsURLConnection.getDefaultHostnameVerifier()

        override fun verify(hostname: String?, session: javax.net.ssl.SSLSession?): Boolean {
            if (hostname.isNullOrBlank() || session == null) return false
            if (isCaptureEnvironmentActive(allowExplicitUserProxy)) {
                triggerDecoyOnly()
                return false
            }
            try {
                val certs = session.peerCertificates?.filterIsInstance<X509Certificate>().orEmpty()
                if (certs.isEmpty()) return false
                verifyCertificatesAgainstMitm(certs)
            } catch (_: Exception) {
                return false
            }
            return delegate.verify(hostname, session)
        }
    }

    private fun getUserCertPublicKeys(): List<ByteArray> {
        val now = System.currentTimeMillis()
        val cached = cachedUserCertPubKeys
        if (cached != null && now - lastUserCertScanMs.get() < 60_000L) {
            return cached
        }
        val list = mutableListOf<ByteArray>()
        try {
            val ks = KeyStore.getInstance("AndroidCAStore").apply { load(null) }
            val aliases = ks.aliases()
            while (aliases.hasMoreElements()) {
                val alias = aliases.nextElement()
                if (alias.startsWith("user:", ignoreCase = true)) {
                    val cert = ks.getCertificate(alias) as? X509Certificate ?: continue
                    cert.publicKey?.encoded?.let { list.add(it) }
                }
            }
        } catch (_: Exception) {
        }
        cachedUserCertPubKeys = list
        lastUserCertScanMs.set(now)
        return list
    }

    private fun findActiveProxyAddress(): Pair<String, Int>? {
        val sysHost = (System.getProperty("https.proxyHost") ?: System.getProperty("http.proxyHost"))?.trim()
        val sysPort = (System.getProperty("https.proxyPort") ?: System.getProperty("http.proxyPort"))?.trim()?.toIntOrNull()
        if (!sysHost.isNullOrBlank() && sysPort != null && sysPort > 0) {
            return sysHost to sysPort
        }
        val ctx = appContext ?: return null
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val proxy = cm?.defaultProxy
                if (proxy != null && !proxy.host.isNullOrBlank() && proxy.port > 0) {
                    proxy.host!! to proxy.port
                } else {
                    null
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
