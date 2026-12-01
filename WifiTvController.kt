package com.omnicast.remote

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class DiscoveredWifiTv(
    val ip: String,
    val port: Int,
    val name: String,
    val codeBankId: String
)

data class VizioPairingChallenge(
    val ok: Boolean,
    val deviceId: String = "omnicast_android_55s4v1",
    val pairingReqToken: Long = 0L,
    val challengeType: Int = 1,
    val error: String? = null
)

data class VizioPairingResult(
    val ok: Boolean,
    val authToken: String? = null,
    val error: String? = null
)

data class StreamSearchResult(
    val ok: Boolean,
    val message: String
)

object WifiTvController {

    private val vizioPorts = setOf(7345, 9000)

    val vizioKeyMap: Map<String, Pair<Int, Int>> = mapOf(
        "Power" to (11 to 2),
        "PowerOn" to (11 to 1),
        "PowerOff" to (11 to 0),
        "VolumeUp" to (5 to 1),
        "VolumeDown" to (5 to 0),
        "VolumeMute" to (5 to 4),
        "ChannelUp" to (8 to 1),
        "ChannelDown" to (8 to 0),
        "Up" to (3 to 8),
        "Down" to (3 to 0),
        "Left" to (3 to 1),
        "Right" to (3 to 7),
        "Select" to (3 to 2),
        "Back" to (4 to 0),
        "Home" to (4 to 3),
        "Info" to (4 to 8),
        "Play" to (2 to 3),
        "Pause" to (2 to 2),
        "Rev" to (2 to 1),
        "Fwd" to (2 to 0),
        "InstantReplay" to (8 to 2),
        "InputHDMI1" to (7 to 1),
        "InputHDMI2" to (7 to 1),
        "InputHDMI3" to (7 to 1),
        "InputCycle" to (7 to 1),
        "ClosedCaptions" to (4 to 4),
        "PictureMode" to (6 to 0),
        "AudioMode" to (6 to 2),
        "Search" to (4 to 3),
        "Enter" to (3 to 2)
    )

    private val rokuAppFallback: Map<String, String> = mapOf(
        "AppNetflix" to "launch/12",
        "AppYouTube" to "launch/837",
        "AppPrime" to "launch/13",
        "AppDisney" to "launch/291097",
        "AppHulu" to "launch/2285",
        "AppTubi" to "launch/41468",
        "AppWatchFree" to "Home",
        "Search" to "Search",
        "Enter" to "Select"
    )

    fun isPrivateLanIpv4(ip: String): Boolean {
        val parts = ip.trim().split(".")
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        val a = octets[0]
        val b = octets[1]
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
    }

    /**
     * Scoped local-LAN SSLContext used strictly for verified RFC1918 Vizio SmartCast TVs
     * serving their built-in self-signed certificate on port 7345/9000.
     */
    private fun createLocalVizioSslContext(): SSLContext {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
    }

    private fun openVizioLanConnection(
        ip: String,
        port: Int,
        path: String,
        method: String,
        authToken: String? = null
    ): HttpsURLConnection? {
        if (!isPrivateLanIpv4(ip) || port !in vizioPorts) return null
        val url = URL("https://${ip.trim()}:$port$path")
        val sslContext = createLocalVizioSslContext()
        return (url.openConnection() as HttpsURLConnection).apply {
            sslSocketFactory = sslContext.socketFactory
            setHostnameVerifier { hostname, _ -> hostname == ip.trim() && isPrivateLanIpv4(hostname) }
            requestMethod = method
            connectTimeout = 2000
            readTimeout = 2000
            setRequestProperty("Accept", "application/json")
            if (!authToken.isNullOrBlank()) {
                setRequestProperty("AUTH", authToken.trim())
            }
            if (method == "PUT" || method == "POST") {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
    }

    suspend fun startVizioPairing(ip: String, port: Int = 7345): VizioPairingChallenge =
        withContext(Dispatchers.IO) {
            if (!isPrivateLanIpv4(ip)) {
                return@withContext VizioPairingChallenge(
                    ok = false,
                    error = "Enter a local Wi-Fi IP address (e.g. 192.168.1.50)."
                )
            }
            var conn: HttpsURLConnection? = null
            try {
                val deviceId = "omnicast_android_55s4v1"
                conn = openVizioLanConnection(ip, port, "/pairing/start", "PUT")
                    ?: return@withContext VizioPairingChallenge(ok = false, error = "Invalid SmartCast port.")
                val payload = JSONObject().apply {
                    put("DEVICE_ID", deviceId)
                    put("DEVICE_NAME", "OmniCast Remote")
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
                val json = JSONObject(raw)
                val item = json.optJSONObject("ITEM")
                val reqToken = item?.optLong("PAIRING_REQ_TOKEN", -1L) ?: -1L
                val challengeType = item?.optInt("CHALLENGE_TYPE", 1) ?: 1
                if (code in 200..299 && reqToken >= 0L) {
                    VizioPairingChallenge(
                        ok = true,
                        deviceId = deviceId,
                        pairingReqToken = reqToken,
                        challengeType = challengeType
                    )
                } else {
                    VizioPairingChallenge(
                        ok = false,
                        error = "TV rejected pairing start (HTTP $code). Verify TV is awake on Wi-Fi."
                    )
                }
            } catch (_: Exception) {
                VizioPairingChallenge(
                    ok = false,
                    error = "Could not reach Onn. 55S4V1 at $ip:$port. Ensure phone and TV share the same Wi-Fi."
                )
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun completeVizioPairing(
        ip: String,
        port: Int = 7345,
        deviceId: String,
        pairingReqToken: Long,
        challengeType: Int,
        pin: String
    ): VizioPairingResult = withContext(Dispatchers.IO) {
        val cleanPin = pin.trim()
        if (!cleanPin.matches(Regex("^\\d{4}$"))) {
            return@withContext VizioPairingResult(ok = false, error = "Enter the 4-digit PIN shown on your TV.")
        }
        var conn: HttpsURLConnection? = null
        try {
            conn = openVizioLanConnection(ip, port, "/pairing/pair", "PUT")
                ?: return@withContext VizioPairingResult(ok = false, error = "Invalid local TV address.")
            val payload = JSONObject().apply {
                put("DEVICE_ID", deviceId)
                put("CHALLENGE_TYPE", challengeType)
                put("RESPONSE_VALUE", cleanPin)
                put("PAIRING_REQ_TOKEN", pairingReqToken)
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText().orEmpty()
            val json = JSONObject(raw)
            val authToken = json.optJSONObject("ITEM")?.optString("AUTH_TOKEN").orEmpty()
            if (code in 200..299 && authToken.isNotBlank()) {
                VizioPairingResult(ok = true, authToken = authToken)
            } else {
                VizioPairingResult(ok = false, error = "PIN did not match or timed out. Request a new PIN.")
            }
        } catch (_: Exception) {
            VizioPairingResult(ok = false, error = "Pairing request failed over Wi-Fi.")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun discoverLocalTvs(context: Context, timeoutMs: Long = 2200L): List<DiscoveredWifiTv> =
        withContext(Dispatchers.IO) {
            val found = ConcurrentHashMap<String, DiscoveredWifiTv>()

            // 1. Discover Vizio / Onn. Powered by VIZIO TVs via mDNS (_viziocast._tcp.)
            val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            var discoveryListener: NsdManager.DiscoveryListener? = null
            if (nsdManager != null) {
                discoveryListener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String) = Unit
                    override fun onServiceFound(service: NsdServiceInfo) {
                        try {
                            @Suppress("DEPRECATION")
                            nsdManager.resolveService(
                                service,
                                object : NsdManager.ResolveListener {
                                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                                        @Suppress("DEPRECATION")
                                        val host = resolved.host?.hostAddress ?: return
                                        if (!isPrivateLanIpv4(host)) return
                                        val resolvedPort = if (resolved.port in vizioPorts) resolved.port else 7345
                                        found["$host:$resolvedPort"] = DiscoveredWifiTv(
                                            ip = host,
                                            port = resolvedPort,
                                            name = resolved.serviceName.ifBlank { "Onn. Powered by VIZIO ($host)" },
                                            codeBankId = "onn-vizio-os"
                                        )
                                    }
                                }
                            )
                        } catch (_: Exception) {
                            // ignore concurrent resolve error
                        }
                    }

                    override fun onServiceLost(service: NsdServiceInfo) = Unit
                    override fun onDiscoveryStopped(serviceType: String) = Unit
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                }
                try {
                    nsdManager.discoverServices("_viziocast._tcp.", NsdManager.PROTOCOL_DNS_SD, discoveryListener)
                } catch (_: Exception) {
                    discoveryListener = null
                }
            }

            // 2. Also scan SSDP for DIAL / Roku TVs on the same subnet
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply {
                    soTimeout = 900
                    broadcast = true
                }
                val queries = listOf(
                    "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 1\r\nST: urn:dial-multiscreen-org:service:dial:1\r\n\r\n",
                    "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 1\r\nST: roku:ecp\r\n\r\n"
                )
                val targetAddr = InetAddress.getByName("239.255.255.250")
                for (q in queries) {
                    val bytes = q.toByteArray()
                    socket.send(DatagramPacket(bytes, bytes.size, targetAddr, 1900))
                }

                val buffer = ByteArray(2048)
                val endAt = System.currentTimeMillis() + timeoutMs
                while (System.currentTimeMillis() < endAt) {
                    val response = DatagramPacket(buffer, buffer.size)
                    socket.receive(response)
                    val ip = response.address.hostAddress ?: continue
                    if (!isPrivateLanIpv4(ip)) continue
                    val payload = String(response.data, 0, response.length)
                    val isVizio = payload.contains("vizio", ignoreCase = true) ||
                        payload.contains("smartcast", ignoreCase = true)
                    val isRoku = payload.contains("roku", ignoreCase = true)
                    val port = if (isVizio) 7345 else 8060
                    val key = "$ip:$port"
                    if (!found.containsKey(key)) {
                        found[key] = DiscoveredWifiTv(
                            ip = ip,
                            port = port,
                            name = when {
                                isVizio -> "Onn. Powered by VIZIO ($ip)"
                                isRoku -> "Onn. / Roku Wi-Fi TV ($ip)"
                                else -> "Smart TV ($ip)"
                            },
                            codeBankId = when {
                                isVizio -> "onn-vizio-os"
                                isRoku -> "onn-roku-4k"
                                else -> "onn-google-tv"
                            }
                        )
                    }
                }
            } catch (_: Exception) {
                // Socket timeout ends SSDP scan
            } finally {
                socket?.close()
            }

            if (discoveryListener != null && nsdManager != null) {
                delay(250)
                try {
                    nsdManager.stopServiceDiscovery(discoveryListener)
                } catch (_: Exception) {
                    // ignore
                }
            }

            found.values.toList()
        }

    suspend fun sendCommand(
        ip: String,
        port: Int,
        actionKey: String,
        authToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isPrivateLanIpv4(ip)) return@withContext false

        if (port in vizioPorts) {
            var conn: HttpsURLConnection? = null
            try {
                val appSpec = OnnTvDatabase.vizioApps[actionKey]
                if (appSpec != null) {
                    conn = openVizioLanConnection(ip, port, "/app/launch", "PUT", authToken)
                        ?: return@withContext false
                    val body = JSONObject().apply {
                        put(
                            "VALUE",
                            JSONObject().apply {
                                put("NAME_SPACE", appSpec.nameSpace)
                                put("APP_ID", appSpec.appId)
                                put("MESSAGE", JSONObject.NULL)
                            }
                        )
                    }
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    return@withContext conn.responseCode in 200..299
                }

                val pair = vizioKeyMap[actionKey] ?: return@withContext false
                conn = openVizioLanConnection(ip, port, "/key_command/", "PUT", authToken)
                    ?: return@withContext false
                val keyObj = JSONObject().apply {
                    put("CODESET", pair.first)
                    put("CODE", pair.second)
                    put("ACTION", "KEYPRESS")
                }
                val body = JSONObject().apply {
                    put("KEYLIST", JSONArray().put(keyObj))
                }
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                return@withContext conn.responseCode in 200..299
            } catch (_: Exception) {
                return@withContext false
            } finally {
                conn?.disconnect()
            }
        }

        // Roku ECP fallback on port 8060
        var connection: HttpURLConnection? = null
        try {
            val mapped = rokuAppFallback[actionKey] ?: actionKey
            val safePath = if (mapped.startsWith("launch/")) mapped else "keypress/$mapped"
            val url = URL("http://${ip.trim()}:$port/$safePath")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 1200
                readTimeout = 1200
                doOutput = false
            }
            connection.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun sendText(
        ip: String,
        port: Int,
        text: String,
        authToken: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty() || !isPrivateLanIpv4(ip)) return@withContext false

        if (port in vizioPorts) {
            // Attempt Vizio SmartCast virtual keyboard / IME input endpoint if supported
            var conn: HttpsURLConnection? = null
            return@withContext try {
                conn = openVizioLanConnection(ip, port, "/ime/text", "PUT", authToken)
                    ?: return@withContext false
                val payload = JSONObject().apply { put("TEXT", clean) }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                conn.responseCode in 200..299
            } catch (_: Exception) {
                false
            } finally {
                conn?.disconnect()
            }
        }

        // Roku ECP character-by-character literal key injection
        var allOk = true
        for (ch in clean) {
            val encoded = URLEncoder.encode(ch.toString(), "UTF-8").replace("+", "%20")
            val ok = sendCommand(ip, port, "Lit_$encoded", authToken)
            if (!ok) allOk = false
            delay(45L)
        }
        allOk
    }

    suspend fun searchStream(
        ip: String,
        port: Int,
        query: String,
        appActionKey: String,
        authToken: String? = null
    ): StreamSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return@withContext StreamSearchResult(false, "Enter a search query first")
        }
        if (!isPrivateLanIpv4(ip)) {
            return@withContext StreamSearchResult(false, "Set a valid local Wi-Fi TV IP first")
        }

        if (port in vizioPorts) {
            // Vizio SmartCast: launch target streaming app (e.g. YouTube) and submit text if keyboard active
            val launched = if (appActionKey != "Search") {
                sendCommand(ip, port, appActionKey, authToken)
            } else {
                sendCommand(ip, port, "Home", authToken)
            }
            delay(500L)
            val typed = sendText(ip, port, cleanQuery, authToken)
            if (typed) {
                delay(180L)
                sendCommand(ip, port, "Select", authToken)
                return@withContext StreamSearchResult(true, "Searched \"$cleanQuery\" on TV")
            }
            return@withContext if (launched) {
                StreamSearchResult(true, "Opened app on SmartCast · open in-app search bar")
            } else {
                StreamSearchResult(false, "TV unreachable at $ip:$port (check Wi-Fi pairing)")
            }
        }

        // Roku ECP: launch target app or global Search, wait for focus, type characters, press Select
        val launchKey = if (appActionKey.isBlank()) "Search" else appActionKey
        val launched = sendCommand(ip, port, launchKey, authToken)
        delay(if (launchKey == "Search") 450L else 700L)
        val typed = sendText(ip, port, cleanQuery, authToken)
        delay(180L)
        val confirmed = sendCommand(ip, port, "Select", authToken)
        if (launched || typed || confirmed) {
            StreamSearchResult(true, "Sent \"$cleanQuery\" search to $ip:$port")
        } else {
            StreamSearchResult(false, "No response from $ip:$port")
        }
    }

    fun parseVoiceCommand(transcript: String): List<String> {
        val text = transcript.lowercase().trim()
        return when {
            text.contains("power off") || text.contains("turn off") -> listOf("PowerOff")
            text.contains("power on") || text.contains("turn on") -> listOf("PowerOn")
            text.contains("power") -> listOf("Power")
            text.contains("mute") -> listOf("VolumeMute")
            text.contains("volume up") || text.contains("louder") -> listOf("VolumeUp")
            text.contains("volume down") || text.contains("quieter") -> listOf("VolumeDown")
            text.contains("channel up") -> listOf("ChannelUp")
            text.contains("channel down") -> listOf("ChannelDown")
            text.contains("hdmi 1") -> listOf("InputHDMI1")
            text.contains("hdmi 2") -> listOf("InputHDMI2")
            text.contains("hdmi 3") || text.contains("earc") -> listOf("InputHDMI3")
            text.contains("input") || text.contains("source") -> listOf("InputCycle")
            text.contains("watchfree") || text.contains("watch free") -> listOf("AppWatchFree")
            text.contains("netflix") -> listOf("AppNetflix")
            text.contains("youtube") -> listOf("AppYouTube")
            text.contains("prime") -> listOf("AppPrime")
            text.contains("disney") -> listOf("AppDisney")
            text.contains("hulu") -> listOf("AppHulu")
            text.contains("tubi") -> listOf("AppTubi")
            text.contains("picture") || text.contains("dolby") -> listOf("PictureMode")
            text.contains("dts") || text.contains("audio") -> listOf("AudioMode")
            text.contains("caption") || text.contains("subtitle") -> listOf("ClosedCaptions")
            text.contains("menu") || text.contains("settings") -> listOf("Info")
            text.contains("home") -> listOf("Home")
            text.contains("back") -> listOf("Back")
            text.contains("play") || text.contains("pause") -> listOf("Play")
            else -> emptyList()
        }
    }
}
