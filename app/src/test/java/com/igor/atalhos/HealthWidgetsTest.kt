package com.igor.atalhos

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class HealthWidgetsTest {
    private val ctx = ApplicationProvider.getApplicationContext<Application>()

    @Test fun prefsRoundTripAndGoalsWork() {
        HealthPrefs.setStepGoal(ctx, 10000)
        HealthPrefs.setHydrationGoalMl(ctx, 2500)
        val snap = HealthSnapshot(
            steps = 7540L,
            stepGoal = 10000,
            heartRateBpm = 72,
            heartRateTimeMs = 1735470000000L,
            activeCaloriesKcal = 480,
            totalCaloriesKcal = 1850,
            distanceKm = 5.4,
            sleepTotalMinutes = 444,
            sleepLightMinutes = 230,
            sleepDeepMinutes = 100,
            sleepRemMinutes = 114,
            hydrationMl = 1500,
            hydrationGoalMl = 2500,
            spo2Percent = 98,
            respiratoryRate = 15,
            bpSystolic = 120,
            bpDiastolic = 80,
            bodyTempC = 36.6,
            lastSyncedMs = 1735471000000L,
            hasAnyPermission = true,
            grantedCount = 12,
            totalCount = 12,
            sdkAvailability = HealthSdkAvailability.AVAILABLE,
        )
        HealthPrefs.saveSnapshot(ctx, snap)
        val loaded = HealthPrefs.loadSnapshot(ctx)
        assertEquals(7540L, loaded.steps)
        assertEquals(10000, loaded.stepGoal)
        assertEquals(72, loaded.heartRateBpm)
        assertEquals(480, loaded.displayCaloriesKcal)
        assertEquals(444, loaded.sleepTotalMinutes)
        assertEquals(1500, loaded.hydrationMl)
        assertEquals(2500, loaded.hydrationGoalMl)
        assertEquals(98, loaded.spo2Percent)
        assertEquals(15, loaded.respiratoryRate)
        assertEquals(120, loaded.bpSystolic)
        assertEquals(80, loaded.bpDiastolic)
        assertEquals(36.6, loaded.bodyTempC ?: 0.0, 0.01)
        assertTrue(loaded.hasAnyPermission)
        assertTrue(HealthPrefs.liveSyncEnabled(ctx))
        HealthPrefs.setLiveSyncEnabled(ctx, false)
        assertEquals(false, HealthPrefs.liveSyncEnabled(ctx))
        HealthPrefs.setLiveSyncEnabled(ctx, true)
        assertTrue(HealthPrefs.liveSyncEnabled(ctx))
    }

    @Test fun allEightHealthWidgetsRenderConnectedAndDisconnected() {
        val connected = HealthSnapshot(
            steps = 6420L,
            stepGoal = 8000,
            heartRateBpm = 72,
            heartRateTimeMs = System.currentTimeMillis(),
            activeCaloriesKcal = 420,
            distanceKm = 4.8,
            sleepTotalMinutes = 444,
            sleepLightMinutes = 230,
            sleepDeepMinutes = 100,
            sleepRemMinutes = 114,
            hydrationMl = 1400,
            hydrationGoalMl = 2000,
            spo2Percent = 98,
            respiratoryRate = 15,
            bpSystolic = 118,
            bpDiastolic = 76,
            bodyTempC = 36.5,
            hasAnyPermission = true,
        )
        val disconnected = HealthSnapshot(hasAnyPermission = false)

        for (type in HealthWidgetType.entries) {
            assertNotNull(HealthWidgetRenderer.render(ctx, 101, type, connected))
            assertNotNull(HealthWidgetRenderer.render(ctx, 102, type, disconnected))
            assertTrue(HealthWidgetRenderer.summaryLineFor(type, connected).isNotBlank())
        }
    }

    @Test fun progressGraphicsAndFormatting() {
        val ring = HealthWidgetRenderer.drawProgressRing(0.75f)
        assertEquals(144, ring.width)
        assertEquals(144, ring.height)
        val bar = HealthWidgetRenderer.drawProgressBar(0.6f)
        assertEquals(320, bar.width)
        assertEquals(16, bar.height)
        assertEquals("7h 24m", HealthWidgetRenderer.formatDuration(444))
        assertEquals("6,4k", HealthWidgetRenderer.formatCompactSteps(6420))
    }
}
