package com.cloudphonemanager

import java.net.URLDecoder
import java.net.URLEncoder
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
    private fun escape(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun unescape(value: String): String = URLDecoder.decode(value, "UTF-8")

    fun encode(items: List<CloudAccount>): String = items.joinToString("\n") { account ->
        listOf(
            account.id,
            account.slot.toString(),
            account.providerId,
            account.username,
            account.password,
            account.customPortal
        ).joinToString("|") { escape(it) }
    }

    fun decode(raw: String): List<CloudAccount> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            try {
                val fields = line.split("|")
                if (fields.size != 6) return@mapNotNull null
                val slot = unescape(fields[1]).toIntOrNull() ?: return@mapNotNull null
                if (slot !in 0 until 80) return@mapNotNull null
                CloudAccount(
                    id = unescape(fields[0]),
                    slot = slot,
                    providerId = unescape(fields[2]),
                    username = unescape(fields[3]),
                    password = unescape(fields[4]),
                    customPortal = unescape(fields[5])
                )
            } catch (_: Exception) {
                null
            }
        }.toList()
    }
}
