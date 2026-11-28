package com.noscroll.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.noscroll.app.data.SocialApp
import com.noscroll.app.data.StatsRepository
import com.noscroll.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StatsRepositoryTest {

    @Test
    fun countsResetAndFormat() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("noscroll_stats", Context.MODE_PRIVATE).edit().clear().commit()
        val repo = StatsRepository(context)

        repo.addVideo(SocialApp.YOUTUBE)
        repo.addSeconds(SocialApp.YOUTUBE, 65)
        repo.addBlock(SocialApp.YOUTUBE, "Limite video raggiunto")

        assertEquals(1, repo.get().today.videos)
        assertEquals(65L, repo.get().today.seconds)
        assertEquals(1, repo.get().today.blocked)
        assertEquals(1, repo.get().recentBlocks.size)
        assertEquals(1, repo.get().targetToday(SocialApp.YOUTUBE).videos)

        repo.resetToday()
        assertEquals(0, repo.get().today.videos)
        assertEquals(0L, repo.get().today.seconds)
        assertEquals(0, repo.get().today.blocked)
        assertEquals(0, repo.get().targetToday(SocialApp.YOUTUBE).videos)

        assertEquals("0m", Formatters.duration(0))
        assertEquals("1m", Formatters.duration(65))
        assertTrue(Formatters.duration(3600).contains("h"))
    }

    @Test
    fun countersAreIndependentPerSocial() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("noscroll_stats", Context.MODE_PRIVATE).edit().clear().commit()
        val repo = StatsRepository(context)

        repo.addVideo(SocialApp.YOUTUBE)
        repo.addVideo(SocialApp.YOUTUBE)
        repo.addVideo(SocialApp.TIKTOK)
        repo.addSeconds(SocialApp.TIKTOK, 30)

        assertEquals(3, repo.get().today.videos)
        assertEquals(2, repo.get().targetToday(SocialApp.YOUTUBE).videos)
        assertEquals(1, repo.get().targetToday(SocialApp.TIKTOK).videos)
        assertEquals(30L, repo.get().targetToday(SocialApp.TIKTOK).seconds)
        assertEquals(0L, repo.get().targetToday(SocialApp.INSTAGRAM).seconds)
    }
}
