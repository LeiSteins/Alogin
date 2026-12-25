package top.steins.autologin.network

import java.io.IOException
import java.net.Inet6Address
import java.net.InetAddress
import java.nio.charset.Charset
import kotlin.random.Random
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import top.steins.autologin.AppStrings
import top.steins.autologin.R
import top.steins.autologin.domain.model.LoginResult

private const val HOST = "lgn.bjut.edu.cn"
private const val PROGRAM = "o4OBee1755497815"
private const val PAGE = "cHAmjX1755497856"
private const val VERSION = "4.2.2"

private fun nonce() = Random.nextInt(1000, 10000).toString()

private fun parseLgn(body: String, callback: String): JSONObject? {
    val text = body.trim().removeSuffix(";").trim()
    if (!text.startsWith("$callback(") || !text.endsWith(")")) return null
    return try {
        JSONObject(text.substring(callback.length + 1, text.lastIndex))
    } catch (_: JSONException) {
        null
    }
}

private suspend fun readLgn(client: OkHttpClient, ipv6: Boolean = false): JSONObject? {
    val callback = if (ipv6) "dr1004" else "dr1002"
    val url = buildLoginUrl(
        "https", if (ipv6) "lgn6.bjut.edu.cn" else HOST, null,
        if (ipv6) "drcom/getipv6" else "drcom/chkstatus",
        listOf(
            "callback" to callback, "program_index" to PROGRAM, "page_index" to PAGE,
            "jsVersion" to if (ipv6) VERSION else "4.X", "v" to nonce(), "lang" to "zh"
        )
    )
    val request = Request.Builder().url(url)
        .header("Referer", "https://$HOST/a79.htm")
        .header("Cache-Control", "no-cache").build()
    client.executeCancellable(request).use { response ->
        if (!response.isSuccessful) return null
        val body = response.body?.bytes()?.toString(Charset.forName("GBK")) ?: return null
        return parseLgn(body, callback)
    }
}

internal suspend fun checkLgn(client: OkHttpClient): LoginRecheckResult = try {
    when (readLgn(client)?.opt("result")) {
        1 -> LoginRecheckResult.LoggedIn
        0 -> LoginRecheckResult.LoggedOut
        else -> LoginRecheckResult.Unknown
    }
} catch (_: IOException) {
    LoginRecheckResult.Unknown
}

private data class Addresses(val ipv4: String, val ipv6: String)

private fun validIpv6(raw: String): Boolean {
    if (raw.length !in 2..45 || ':' !in raw || raw.any { it !in "0123456789abcdefABCDEF:." }) return false
    val ip = try {
        InetAddress.getByName(raw)
    } catch (_: IOException) {
        return false
    }
    return ip is Inet6Address && !ip.isLoopbackAddress && !ip.isAnyLocalAddress &&
        !ip.isMulticastAddress && !ip.isLinkLocalAddress
}

internal suspend fun loginWithLgn(
    strings: AppStrings,
    client: OkHttpClient,
    username: String,
    password: String,
    isCurrent: () -> Boolean
): LoginResult {
    val direct = client.newBuilder().followRedirects(false).retryOnConnectionFailure(false).build()
    val unknown = LoginResult.Failure(strings.get(R.string.login_unknown_response))
    val missingIp = LoginResult.Failure(strings.get(R.string.login_no_valid_campus_ip))
    var addresses: Addresses? = null
    repeat(2) {
        requireCurrentLoginNetwork(isCurrent)
        val state = readLgn(direct) ?: return unknown
        requireCurrentLoginNetwork(isCurrent)
        when (state.opt("result")) {
            1 -> return LoginResult.AlreadyOnline
            0 -> Unit
            else -> return unknown
        }
        val ip = portalStatusIpv4(state) ?: return missingIp
        val v6 = readLgn(direct, ipv6 = true) ?: return missingIp
        requireCurrentLoginNetwork(isCurrent)
        val raw = v6.optString("ip").trim()
        if (v6.opt("result") != 1 || !validIpv6(raw)) return missingIp
        val current = Addresses(ip, raw)
        if (addresses != null && current != addresses) throw LoginNetworkChangedException()
        addresses = current
    }
    val ips = checkNotNull(addresses)
    val params = listOf(
        "callback" to "dr1005", "login_method" to "1", "user_account" to username,
        "user_password" to password, "wlan_user_ip" to ips.ipv4, "wlan_user_ipv6" to ips.ipv6,
        "wlan_user_mac" to "000000000000", "wlan_vlan_id" to "0", "wlan_ac_ip" to "",
        "wlan_ac_name" to "", "authex_enable" to "", "jsVersion" to VERSION,
        "login_ip_type" to "0", "terminal_type" to "1", "lang" to "zh-cn",
        "program_index" to PROGRAM, "page_index" to PAGE
    ).map { (key, value) -> key to SelfServiceParsing.xorEncode(value) } +
        listOf("encrypt" to "1", "v" to nonce(), "lang" to "zh")
    val request = Request.Builder()
        .url(buildLoginUrl("https", HOST, 802, "eportal/portal/login", params))
        .header("Referer", "https://$HOST/a79.htm")
        .header("Cache-Control", "no-store").build()
    requireCurrentLoginNetwork(isCurrent)
    direct.executeCancellable(request).use { response ->
        val body = response.body?.string().orEmpty()
        requireCurrentLoginNetwork(isCurrent)
        if (!response.isSuccessful) {
            return LoginResult.Failure(strings.get(R.string.login_service_http_error, response.code))
        }
        return when (parseLgn(body, "dr1005")?.opt("result")) {
            1 -> {
                val verified = checkLgn(direct)
                requireCurrentLoginNetwork(isCurrent)
                if (verified == LoginRecheckResult.LoggedIn) LoginResult.Success else unknown
            }
            0 -> when (val failure = LoginResponseParser.parse(body)) {
                LoginParseResult.AlreadyOnline -> LoginResult.AlreadyOnline
                is LoginParseResult.Failure ->
                    LoginResult.Failure(loginFailureMessage(strings, failure.serverMessage))
                else -> unknown
            }
            else -> unknown
        }
    }
}
