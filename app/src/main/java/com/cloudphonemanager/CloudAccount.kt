package com.cloudphonemanager

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CloudAccount(
    val id: String = UUID.randomUUID().toString(),
    val slot: Int,
    val providerId: String,
    val username: String,
    val password: String,
    val customPortal: String = ""
)

object AccountCodec {
    fun encode(items: List<CloudAccount>): String {
        val array = JSONArray()
        items.forEach {
            array.put(JSONObject().apply {
                put("id", it.id)
                put("slot", it.slot)
                put("providerId", it.providerId)
                put("username", it.username)
                put("password", it.password)
                put("customPortal", it.customPortal)
            })
        }
        return array.toString()
    }

    fun decode(raw: String): List<CloudAccount> {
        val array = JSONArray(raw)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            CloudAccount(
                id = o.optString("id"),
                slot = o.optInt("slot"),
                providerId = o.optString("providerId"),
                username = o.optString("username"),
                password = o.optString("password"),
                customPortal = o.optString("customPortal")
            )
        }.filter { it.slot in 0 until 80 }
    }
}
