package com.cloudphonemanager

import android.content.Context

class SyncPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("sync_groups", Context.MODE_PRIVATE)

    fun master(providerId: String): String? = prefs.getString("master_$providerId", null)
    fun enabled(providerId: String): Boolean = prefs.getBoolean("enabled_$providerId", false)

    fun save(providerId: String, masterId: String, enabled: Boolean) {
        prefs.edit()
            .putString("master_$providerId", masterId)
            .putBoolean("enabled_$providerId", enabled)
            .apply()
    }
}
