package com.cloudphonemanager

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class VmosApiClient(private val credentials: ApiCredentials) {
    companion object {
        private const val BASE = "https://api.vmoscloud.com"
        private const val PREFIX = "/vcpcloud/api/padApi"
    }

    private fun sign(timestamp: String, path: String, body: String): String {
        val source = credentials.secretKey + timestamp + path + body
        return MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun post(path: String, body: JSONObject): JSONObject {
        val bodyText = body.toString()
        val timestamp = (System.currentTimeMillis() / 1000L).toString()
        val connection = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Access-Key", credentials.accessKey)
            setRequestProperty("X-Timestamp", timestamp)
            setRequestProperty("X-Sign", sign(timestamp, path, bodyText))
        }
        try {
            connection.outputStream.use { it.write(bodyText.toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val response = stream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            if (connection.responseCode !in 200..299 || json.optInt("code") != 200) {
                throw IllegalStateException(json.optString("msg", "VMOS API error (HTTP " + connection.responseCode + ")"))
            }
            return json
        } finally { connection.disconnect() }
    }

    fun listDevices(): List<VmosDevice> {
        val result = post("$PREFIX/userPadList", JSONObject().put("rows", 500))
        val data = result.optJSONArray("data") ?: JSONArray()
        return (0 until data.length()).mapNotNull { i ->
            val item = data.optJSONObject(i) ?: return@mapNotNull null
            val code = item.optString("padCode")
            if (code.isBlank()) null else VmosDevice(
                padCode = code,
                name = item.optString("padName", code),
                status = item.optInt("cvmStatus", -1),
                equipmentId = item.optLong("equipmentId", -1L)
            )
        }
    }

    fun inputText(padCodes: List<String>, text: String): JSONObject {
        require(padCodes.isNotEmpty()) { "Chưa chọn thiết bị VMOS" }
        require(text.isNotEmpty()) { "Nội dung không được để trống" }
        return post("$PREFIX/inputText", JSONObject()
            .put("padCodes", JSONArray(padCodes.distinct()))
            .put("text", text))
    }

    fun simulateTouch(padCodes: List<String>, width: Int, height: Int, positions: JSONArray): JSONObject {
        require(padCodes.isNotEmpty()) { "Chưa chọn cloud phone VMOS có padCode" }
        return post("$PREFIX/simulateTouch", JSONObject()
            .put("padCodes", JSONArray(padCodes.distinct()))
            .put("width", width.coerceIn(1, 10000))
            .put("height", height.coerceIn(1, 10000))
            .put("positions", positions))
    }

    fun installApk(padCodes: List<String>, url: String, packageName: String): JSONObject {
        require(url.startsWith("https://", true)) { "Link APK phải dùng HTTPS" }
        require(url.endsWith(".apk", true) || url.contains(".apk?", true)) { "Link phải trỏ trực tiếp tới file .apk" }
        require(packageName.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))) { "Package name không hợp lệ" }
        require(padCodes.isNotEmpty()) { "Chưa có thiết bị VMOS được liên kết" }
        return post("$PREFIX/uploadFileV3", JSONObject()
            .put("padCodes", JSONArray(padCodes.distinct()))
            .put("url", url)
            .put("autoInstall", 1)
            .put("packageName", packageName)
            .put("isAuthorization", false))
    }

    fun getSessionToken(): String {
        val path = "$PREFIX/getSessionToken"
        val query = "expireSeconds=3600&deviceKey=cloud-phone-manager-android"
        val timestamp = (System.currentTimeMillis() / 1000L).toString()
        val connection = (URL("$BASE$path?$query").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("X-Access-Key", credentials.accessKey)
            setRequestProperty("X-Timestamp", timestamp)
            setRequestProperty("X-Sign", sign(timestamp, path, query))
        }
        try {
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val json = JSONObject(stream.bufferedReader().use { it.readText() })
            if (connection.responseCode !in 200..299 || json.optInt("code") != 200) {
                throw IllegalStateException(json.optString("msg", "VMOS session token request failed"))
            }
            return json.optJSONObject("data")?.optString("token").orEmpty()
                .also { require(it.isNotBlank()) { "VMOS không có session token điều khiển nhóm" } }
        } finally { connection.disconnect() }
    }

    fun getSdkToken(padCode: String): String {
        val result = post("$PREFIX/stsTokenByPadCode", JSONObject().put("padCode", padCode))
        return result.optJSONObject("data")?.optString("token").orEmpty()
            .also { require(it.isNotBlank()) { "VMOS không trả về SDK token" } }
    }
}

data class VmosDevice(val padCode: String, val name: String, val status: Int, val equipmentId: Long)
