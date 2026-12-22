package com.cloudphonemanager

data class ProviderInfo(val id: String, val title: String, val portal: String?)

object ProviderRegistry {
    val all = listOf(
        ProviderInfo("vmos", "VMOS Cloud", "https://cloud.vmoscloud.com/"),
        ProviderInfo("vsphone", "VSPhone", "https://cloud.vsphone.com/"),
        ProviderInfo("ugphone", "UGPhone", "https://www.ugphone.com/"),
        ProviderInfo("other", "Other provider", null)
    )

    fun byId(id: String): ProviderInfo = all.firstOrNull { it.id == id }
        ?: ProviderInfo("other", "Other provider", null)

    fun sameProviderOnly(masterProvider: String, candidateProvider: String): Boolean =
        masterProvider == candidateProvider
}
