package com.cloudphonemanager

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class VsphoneApiClient(private val credentials: ApiCredentials) {
    companion object {
        private const val BASE = "https://api.vsphone.com"
        private const val PREFIX = "/vsphone/api/padApi"
    }

    private fun sign(timestamp: String, path: String, body: String): String {
        val source = credentials.secretKey + timestamp + path + body
        return MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun post(path: String, body: JSONObject): JSONObject {
        val wire = body.toString()
        val timestamp = (System.currentTimeMillis() / 1000L).toString()
        val connection = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Access-Key", credentials.accessKey)
            setRequestProperty("X-Timestamp", timestamp)
            setRequestProperty("X-Sign", sign(timestamp, path, wire))
        }
        try {
            connection.outputStream.use { it.write(wire.toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val result = JSONObject(stream.bufferedReader().use { it.readText() })
            if (connection.responseCode !in 200..299 || result.optInt("code") != 200) {
                throw IllegalStateException(result.optString("msg", "VSPhone API error"))
            }
            return result
        } finally { connection.disconnect() }
    }

    fun listDevices(): List<VmosDevice> {
        val result = post("$PREFIX/userPadList", JSONObject().put("rows", 500))
        val data = result.optJSONArray("data") ?: JSONArray()
        return (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            val code = item.optString("padCode")
            if (code.isBlank()) null else VmosDevice(
                padCode = code,
                name = item.optString("padName", code),
                status = item.optInt("cvmStatus", -1),
                equipmentId = item.optLong("equipmentId", -1L)
            )
        }
    }

    fun getSdkToken(): String {
        val path = "$PREFIX/stsToken"
        val timestamp = (System.currentTimeMillis() / 1000L).toString()
        val connection = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("X-Access-Key", credentials.accessKey)
            setRequestProperty("X-Timestamp", timestamp)
            setRequestProperty("X-Sign", sign(timestamp, path, ""))
        }
        try {
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val result = JSONObject(stream.bufferedReader().use { it.readText() })
            if (connection.responseCode !in 200..299 || result.optInt("code") != 200) {
                throw IllegalStateException(result.optString("msg", "VSPhone SDK token request failed"))
            }
            return result.optJSONObject("data")?.optString("token").orEmpty()
                .also { require(it.isNotBlank()) { "VSPhone không trả về account SDK token" } }
        } finally { connection.disconnect() }
    }

    fun getSdkToken(padCode: String): String {
        val result = post("$PREFIX/stsTokenByPadCode", JSONObject().put("padCode", padCode))
        return result.optJSONObject("data")?.optString("token").orEmpty()
            .also { require(it.isNotBlank()) { "VSPhone không trả về SDK token" } }
    }

    fun inputText(padCodes: List<String>, text: String): JSONObject {
        require(padCodes.isNotEmpty()) { "Chưa chọn thiết bị VSPhone" }
        require(text.isNotEmpty()) { "Nội dung không được để trống" }
        return post("$PREFIX/inputText", JSONObject()
            .put("padCodes", JSONArray(padCodes.distinct()))
            .put("text", text))
    }

    fun simulateTouch(padCodes: List<String>, width: Int, height: Int, positions: JSONArray): JSONObject {
        require(padCodes.isNotEmpty()) { "Chưa chọn thiết bị VSPhone có padCode" }
        return post("$PREFIX/simulateTouch", JSONObject()
            .put("padCodes", JSONArray(padCodes.distinct()))
            .put("width", width.coerceIn(1, 10000))
            .put("height", height.coerceIn(1, 10000))
            .put("pointCount", 1)
            .put("positions", positions))
    }

    fun installApk(padCodes: List<String>, url: String, packageName: String): JSONObject {
        require(url.startsWith("https://", true)) { "Link APK phải dùng HTTPS" }
        require(url.endsWith(".apk", true) || url.contains(".apk?", true)) { "Link phải trỏ trực tiếp tới file .apk" }
        require(packageName.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))) { "Package name không hợp lệ" }
        require(padCodes.isNotEmpty()) { "Chưa chọn thiết bị VSPhone" }
        return post("$PREFIX/uploadFileV3", JSONObject()
            .put("padCodes", JSONArray(padCodes.distinct()))
            .put("url", url)
            .put("autoInstall", 1)
            .put("packageName", packageName)
            .put("isAuthorization", false))
    }
}
