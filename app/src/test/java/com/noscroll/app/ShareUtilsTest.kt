package com.noscroll.app

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.noscroll.app.util.ShareUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShareUtilsTest {

    @Test
    fun messageShareOpensChooser() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        ShareUtils.shareMessage(app)
        val started = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull(started)
        assertEquals(Intent.ACTION_CHOOSER, started.action)
    }
}
