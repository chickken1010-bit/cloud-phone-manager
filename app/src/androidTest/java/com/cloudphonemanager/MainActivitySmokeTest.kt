package com.cloudphonemanager

import android.view.ViewGroup
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @Test fun dashboardLaunchesOnAndroidRuntime() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val content = activity.findViewById<ViewGroup>(android.R.id.content)
                assertTrue("Dashboard content should be attached", content.childCount > 0)
            }
        }
    }

    @Test fun encryptedAccountStoreRoundTripsOnDevice() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val store = SecureAccountStore(activity)
                val account = CloudAccount(
                    slot = 0,
                    providerId = "vmos",
                    username = "smoke-test",
                    password = "not-a-real-password"
                )
                store.save(listOf(account))
                assertEquals(listOf(account), store.load())
                store.save(emptyList())
            }
        }
    }
}
