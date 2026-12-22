package com.cloudphonemanager

import org.junit.Assert.*
import org.junit.Test

class ProviderPolicyTest {
    @Test fun syncNeverCrossesProviderBrands() {
        assertTrue(ProviderRegistry.sameProviderOnly("vmos", "vmos"))
        assertFalse(ProviderRegistry.sameProviderOnly("vmos", "vsphone"))
        assertFalse(ProviderRegistry.sameProviderOnly("ugphone", "other"))
    }

    @Test fun codecRoundTripsAccounts() {
        val input = listOf(CloudAccount(slot = 0, providerId = "vmos", username = "demo", password = "secret"))
        val output = AccountCodec.decode(AccountCodec.encode(input))
        assertEquals(input, output)
    }

    @Test fun rejectsSlotsOutsideInitialEighty() {
        val input = CloudAccount(slot = 79, providerId = "vsphone", username = "u", password = "p")
        assertEquals(79, AccountCodec.decode(AccountCodec.encode(listOf(input))).single().slot)
        val invalidJson = """[{"id":"x","slot":80,"providerId":"vmos","username":"u","password":"p"}]"""
        assertTrue(AccountCodec.decode(invalidJson).isEmpty())
    }
}
