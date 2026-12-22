package com.cloudphonemanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudAccountCodecTest {
    @Test fun roundTripsUnicodeAndDelimiterCharacters() {
        val source = listOf(
            CloudAccount(
                id = "id|1",
                slot = 79,
                providerId = "vmos",
                username = "người dùng@example.com",
                password = "p@ss|word\nnext",
                customPortal = "https://example.com/a?x=1&y=2",
                padCode = "AC-测试-001"
            )
        )
        assertEquals(source, AccountCodec.decode(AccountCodec.encode(source)))
    }

    @Test fun readsLegacySixFieldAccountsWithoutPadCode() {
        val old = listOf("id", "2", "vsphone", "user", "pass", "").joinToString("|")
        val decoded = AccountCodec.decode(old)
        assertEquals(1, decoded.size)
        assertEquals(2, decoded.first().slot)
        assertEquals("", decoded.first().padCode)
    }

    @Test fun rejectsOutOfRangeSlotsAndMalformedRows() {
        val invalidSlot = listOf("id", "80", "vmos", "u", "p", "", "AC123").joinToString("|")
        assertTrue(AccountCodec.decode(invalidSlot + "\nnot-a-valid-row").isEmpty())
    }

    @Test fun providerIsolationDoesNotCrossBrands() {
        assertTrue(ProviderRegistry.sameProviderOnly("vmos", "vmos"))
        assertTrue(!ProviderRegistry.sameProviderOnly("vmos", "vsphone"))
    }
}
