package com.igor.atalhos

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationBadgeTest {

    private val ctx = ApplicationProvider.getApplicationContext<Application>()

    @Before
    fun reset() {
        NotificationBadges.clear(ctx)
        NotificationBadges.setEnabled(ctx, true)
    }

    @Test
    fun ongoingAndForegroundNotificationsAreIgnored() {
        val counts = NotificationCounter.countByPackage(
            listOf(
                NotifInfo(pkg = "com.spotify.music", isOngoing = true),
                NotifInfo(pkg = "com.whatsapp", isOngoing = true),
                NotifInfo(pkg = "com.whatsapp", isOngoing = false),
                NotifInfo(pkg = "com.whatsapp", isOngoing = false),
            ),
            ignorePkg = "com.igor.atalhos",
        )
        assertEquals(mapOf("com.whatsapp" to 2), counts)
    }

    @Test
    fun groupedNotificationsDoNotDoubleCountSummaryAndChildren() {
        val counts = NotificationCounter.countByPackage(
            listOf(
                // Resumo do grupo + 3 mensagens filhas -> deve contar 3 (não 4).
                NotifInfo(pkg = "com.whatsapp", groupKey = "wa_msgs", isGroupSummary = true, number = 3),
                NotifInfo(pkg = "com.whatsapp", groupKey = "wa_msgs", isGroupSummary = false),
                NotifInfo(pkg = "com.whatsapp", groupKey = "wa_msgs", isGroupSummary = false),
                NotifInfo(pkg = "com.whatsapp", groupKey = "wa_msgs", isGroupSummary = false),
                // Apenas resumo sem filhos -> usa notification.number (4).
                NotifInfo(pkg = "com.instagram.android", groupKey = "ig_dm", isGroupSummary = true, number = 4),
                // Apenas resumo sem filhos e number=0 -> conta 1.
                NotifInfo(pkg = "com.google.android.gm", groupKey = "mail", isGroupSummary = true, number = 0),
                // Próprio app -> ignorado.
                NotifInfo(pkg = "com.igor.atalhos", isOngoing = false),
            ),
            ignorePkg = "com.igor.atalhos",
        )
        assertEquals(
            mapOf(
                "com.whatsapp" to 3,
                "com.instagram.android" to 4,
                "com.google.android.gm" to 1,
            ),
            counts,
        )
    }

    @Test
    fun zeroCountReturnsOriginalBitmapUntouched() {
        val icon = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        icon.eraseColor(Color.TRANSPARENT)
        icon.setPixel(64, 64, Color.WHITE)

        val before = IntArray(128 * 128).also { icon.getPixels(it, 0, 128, 0, 0, 128, 128) }
        val lockOut = NotificationBadgeRenderer.overlay(icon, 0, home = false)
        val homeOut = NotificationBadgeRenderer.overlay(icon, 0, home = true)

        assertSame(icon, lockOut)
        assertSame(icon, homeOut)
        val after = IntArray(128 * 128).also { lockOut.getPixels(it, 0, 128, 0, 0, 128, 128) }
        assertArrayEquals(before, after)
    }

    @Test
    fun positiveCountOverlaysBadgeInTopRightCornerForLockAndHome() {
        val icon = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        icon.eraseColor(Color.TRANSPARENT)
        // Ícone centralizado (sem pixels no canto superior direito).
        for (y in 40..88) for (x in 40..88) icon.setPixel(x, y, Color.WHITE)

        val lockBadged = NotificationBadgeRenderer.overlay(icon, 5, home = false)
        val homeBadged = NotificationBadgeRenderer.overlay(icon, 12, home = true)

        assertNotEquals(icon, lockBadged)
        assertNotEquals(icon, homeBadged)

        // Canto superior direito deve conter pixels visíveis do selo.
        var lockBadgePixels = 0
        var homeRedPixels = 0
        for (y in 0..52) {
            for (x in 70..127) {
                val lp = lockBadged.getPixel(x, y)
                if (Color.alpha(lp) > 200 && Color.red(lp) > 240) lockBadgePixels++
                val hp = homeBadged.getPixel(x, y)
                if (Color.alpha(hp) > 200 && Color.red(hp) > 180 && Color.green(hp) < 90) homeRedPixels++
            }
        }
        assertTrue("Selo de bloqueio deve desenhar pílula branca nítida (pixels=$lockBadgePixels)", lockBadgePixels > 300)
        assertTrue("Selo da tela inicial deve desenhar pílula vermelha (pixels=$homeRedPixels)", homeRedPixels > 300)
        assertEquals("99+", NotificationBadgeRenderer.formatCount(145))
        assertEquals("99", NotificationBadgeRenderer.formatCount(99))
    }

    @Test
    fun toggleDisablesBadgeCountCleanly() {
        NotificationBadges.saveCounts(ctx, mapOf("com.whatsapp" to 7))
        assertEquals(7, NotificationBadges.badgeCount(ctx, "com.whatsapp"))

        NotificationBadges.setEnabled(ctx, false)
        assertEquals(0, NotificationBadges.badgeCount(ctx, "com.whatsapp"))

        NotificationBadges.setEnabled(ctx, true)
        assertEquals(7, NotificationBadges.badgeCount(ctx, "com.whatsapp"))
    }
}
