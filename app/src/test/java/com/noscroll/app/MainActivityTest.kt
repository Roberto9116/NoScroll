package com.noscroll.app

import androidx.test.core.app.ActivityScenario
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityTest {

    @Test
    fun launchesWithoutCrash() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // The Compose tree is created by the activity; arriving here means no immediate crash.
        }
    }
}
