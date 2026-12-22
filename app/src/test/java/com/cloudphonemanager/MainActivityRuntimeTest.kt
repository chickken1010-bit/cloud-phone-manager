package com.cloudphonemanager

import android.view.ViewGroup
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class MainActivityRuntimeTest {
    @Test fun dashboardStartsOnAndroid11Runtime() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        assertNotNull(content)
        assertTrue("Dashboard content should be attached", content.childCount > 0)
        activity.finish()
    }
}
